package com.example.orng.system

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

/**
 * Pure-Kotlin UPnP/DLNA SSDP Discovery, SOAP AVTransport Renderer Control & Local LAN Range Media Proxy.
 *
 * Allows casting local FLAC/MP3/WAV tracks or live streams directly to DLNA Smart TVs, Sonos,
 * Kodi, Denon/Marantz/Yamaha AVRs, and Hi-Fi network streamers over Wi-Fi without requiring Google Play Services.
 */
object BounzeCastAndDlnaDiscoveryEngine {

    data class DlnaDevice(
        val udn: String,
        val friendlyName: String,
        val manufacturer: String,
        val locationUrl: String,
        val avTransportControlUrl: String,
        val renderingControlUrl: String,
    )

    private const val SSDP_ADDR = "239.255.255.250"
    private const val SSDP_PORT = 1900

    /** Broadcasts an SSDP M-SEARCH on the local LAN and parses matching UPnP MediaRenderer devices. */
    suspend fun discoverDlnaRenderers(timeoutMs: Int = 2800): List<DlnaDevice> = withContext(Dispatchers.IO) {
        val locations = linkedSetOf<String>()
        val probe = buildString {
            append("M-SEARCH * HTTP/1.1\r\n")
            append("HOST: $SSDP_ADDR:$SSDP_PORT\r\n")
            append("MAN: \"ssdp:discover\"\r\n")
            append("MX: 2\r\n")
            append("ST: urn:schemas-upnp-org:device:MediaRenderer:1\r\n\r\n")
        }.toByteArray(Charsets.UTF_8)

        runCatching {
            DatagramSocket().use { sock ->
                sock.soTimeout = 750
                val group = InetAddress.getByName(SSDP_ADDR)
                sock.send(DatagramPacket(probe, probe.size, group, SSDP_PORT))
                val deadline = System.currentTimeMillis() + timeoutMs
                val buf = ByteArray(4096)
                while (System.currentTimeMillis() < deadline) {
                    val pkt = DatagramPacket(buf, buf.size)
                    try {
                        sock.receive(pkt)
                        val resp = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                        val loc = Regex("""(?im)^LOCATION:\s*(\S+)""").find(resp)?.groupValues?.getOrNull(1)?.trim()
                        if (!loc.isNullOrBlank()) locations.add(loc)
                    } catch (_: Exception) {
                        // Read timeout tick
                    }
                }
            }
        }

        locations.mapNotNull { loc -> parseDeviceDescription(loc) }
    }

    private fun parseDeviceDescription(locationUrl: String): DlnaDevice? = runCatching {
        val xml = URL(locationUrl).openConnection().apply {
            connectTimeout = 3000
            readTimeout = 3500
        }.getInputStream().bufferedReader().use { it.readText() }

        val friendly = Regex("""<friendlyName>(.*?)</friendlyName>""", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty().ifBlank { "DLNA Speaker" }
        val manufacturer = Regex("""<manufacturer>(.*?)</manufacturer>""", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty()
        val udn = Regex("""<UDN>(.*?)</UDN>""", RegexOption.DOT_MATCHES_ALL)
            .find(xml)?.groupValues?.getOrNull(1)?.trim().orEmpty().ifBlank { locationUrl }

        val base = URL(locationUrl)
        val baseOrigin = "${base.protocol}://${base.host}${if (base.port > 0) ":${base.port}" else ""}"

        fun findControlUrl(serviceTypeToken: String): String {
            val block = Regex("""<service>(.*?)</service>""", RegexOption.DOT_MATCHES_ALL)
                .findAll(xml)
                .firstOrNull { it.value.contains(serviceTypeToken, ignoreCase = true) }
                ?.value ?: return ""
            val ctrl = Regex("""<controlURL>(.*?)</controlURL>""").find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            return when {
                ctrl.startsWith("http") -> ctrl
                ctrl.startsWith("/") -> "$baseOrigin$ctrl"
                ctrl.isNotBlank() -> "$baseOrigin/$ctrl"
                else -> ""
            }
        }

        val avCtrl = findControlUrl("AVTransport")
        if (avCtrl.isBlank()) return null
        DlnaDevice(
            udn = udn,
            friendlyName = friendly,
            manufacturer = manufacturer,
            locationUrl = locationUrl,
            avTransportControlUrl = avCtrl,
            renderingControlUrl = findControlUrl("RenderingControl"),
        )
    }.getOrNull()

    /** Sends SetAVTransportURI + Play SOAP commands to a discovered DLNA renderer. */
    suspend fun castStreamToDevice(
        device: DlnaDevice,
        mediaUrl: String,
        title: String,
        artist: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val escUrl = xmlEsc(mediaUrl)
        val didl = xmlEsc(
            """<DIDL-Lite xmlns="urn:schemas-upnp-org:metadata-1-0/DIDL-Lite/" xmlns:dc="http://purl.org/dc/elements/1.1/" xmlns:upnp="urn:schemas-upnp-org:metadata-1-0/upnp/"><item id="0" parentID="-1" restricted="1"><dc:title>${xmlEsc(title)}</dc:title><dc:creator>${xmlEsc(artist)}</dc:creator><upnp:class>object.item.audioItem.musicTrack</upnp:class><res protocolInfo="http-get:*:audio/mpeg:*">$escUrl</res></item></DIDL-Lite>""",
        )
        val setBody = """<?xml version="1.0" encoding="utf-8"?><s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:SetAVTransportURI xmlns:u="urn:schemas-upnp-org:service:AVTransport:1"><InstanceID>0</InstanceID><CurrentURI>$escUrl</CurrentURI><CurrentURIMetaData>$didl</CurrentURIMetaData></u:SetAVTransportURI></s:Body></s:Envelope>"""
        val playBody = """<?xml version="1.0" encoding="utf-8"?><s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:Play xmlns:u="urn:schemas-upnp-org:service:AVTransport:1"><InstanceID>0</InstanceID><Speed>1</Speed></u:Play></s:Body></s:Envelope>"""
        val ok1 = postSoap(device.avTransportControlUrl, "urn:schemas-upnp-org:service:AVTransport:1#SetAVTransportURI", setBody)
        if (!ok1) return@withContext false
        postSoap(device.avTransportControlUrl, "urn:schemas-upnp-org:service:AVTransport:1#Play", playBody)
    }

    suspend fun pauseDevice(device: DlnaDevice): Boolean = withContext(Dispatchers.IO) {
        val body = """<?xml version="1.0" encoding="utf-8"?><s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:Pause xmlns:u="urn:schemas-upnp-org:service:AVTransport:1"><InstanceID>0</InstanceID></u:Pause></s:Body></s:Envelope>"""
        postSoap(device.avTransportControlUrl, "urn:schemas-upnp-org:service:AVTransport:1#Pause", body)
    }

    suspend fun setDeviceVolume(device: DlnaDevice, percent: Int): Boolean = withContext(Dispatchers.IO) {
        if (device.renderingControlUrl.isBlank()) return@withContext false
        val clamped = percent.coerceIn(0, 100)
        val body = """<?xml version="1.0" encoding="utf-8"?><s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/"><s:Body><u:SetVolume xmlns:u="urn:schemas-upnp-org:service:RenderingControl:1"><InstanceID>0</InstanceID><Channel>Master</Channel><DesiredVolume>$clamped</DesiredVolume></u:SetVolume></s:Body></s:Envelope>"""
        postSoap(device.renderingControlUrl, "urn:schemas-upnp-org:service:RenderingControl:1#SetVolume", body)
    }

    private fun postSoap(urlStr: String, soapAction: String, xmlBody: String): Boolean = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 4500
            readTimeout = 4500
            doOutput = true
            setRequestProperty("Content-Type", "text/xml; charset=\"utf-8\"")
            setRequestProperty("SOAPACTION", "\"$soapAction\"")
        }
        try {
            conn.outputStream.use { it.write(xmlBody.toByteArray(Charsets.UTF_8)) }
            conn.responseCode in 200..299
        } finally {
            conn.disconnect()
        }
    }.getOrDefault(false)

    private fun xmlEsc(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    /** Lightweight HTTP Byte-Range LAN Media Proxy Server for casting local device audio files to DLNA TVs/Speakers. */
    @Volatile private var proxyServer: ServerSocket? = null
    @Volatile private var servedFile: File? = null

    fun startLocalFileProxy(file: File): String? = runCatching {
        servedFile = file
        val srv = proxyServer ?: ServerSocket(0).also { server ->
            proxyServer = server
            thread(isDaemon = true, name = "bounze-dlna-proxy") {
                while (!server.isClosed) {
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    thread(isDaemon = true) { handleHttpRangeClient(client) }
                }
            }
        }
        val lanIp = findLanIpv4() ?: "127.0.0.1"
        "http://$lanIp:${srv.localPort}/stream.${file.extension.lowercase(Locale.US).ifBlank { "mp3" }}"
    }.getOrNull()

    fun stopLocalFileProxy() {
        runCatching { proxyServer?.close() }
        proxyServer = null
        servedFile = null
    }

    private fun handleHttpRangeClient(sock: Socket) {
        runCatching {
            sock.use { s ->
                val f = servedFile ?: return
                val reader = s.getInputStream().bufferedReader()
                var rangeHeader: String? = null
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Range:", ignoreCase = true)) {
                        rangeHeader = line.substringAfter(":").trim()
                    }
                }
                val total = f.length()
                var start = 0L
                var end = (total - 1L).coerceAtLeast(0L)
                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    val parts = rangeHeader.removePrefix("bytes=").split("-")
                    start = parts.getOrNull(0)?.toLongOrNull()?.coerceIn(0L, end) ?: 0L
                    end = parts.getOrNull(1)?.toLongOrNull()?.coerceIn(start, end) ?: end
                }
                val len = (end - start + 1L).coerceAtLeast(0L)
                val mime = when (f.extension.lowercase(Locale.US)) {
                    "flac" -> "audio/flac"
                    "wav" -> "audio/wav"
                    "m4a", "aac" -> "audio/mp4"
                    "ogg", "opus" -> "audio/ogg"
                    else -> "audio/mpeg"
                }
                val os = s.getOutputStream()
                val status = if (rangeHeader != null) "206 Partial Content" else "200 OK"
                val hdr = buildString {
                    append("HTTP/1.1 $status\r\n")
                    append("Content-Type: $mime\r\n")
                    append("Accept-Ranges: bytes\r\n")
                    append("Content-Length: $len\r\n")
                    if (rangeHeader != null) append("Content-Range: bytes $start-$end/$total\r\n")
                    append("Connection: close\r\n\r\n")
                }
                os.write(hdr.toByteArray(Charsets.UTF_8))
                RandomAccessFile(f, "r").use { raf ->
                    raf.seek(start)
                    val buf = ByteArray(16384)
                    var rem = len
                    while (rem > 0L) {
                        val read = raf.read(buf, 0, minOf(buf.size.toLong(), rem).toInt())
                        if (read <= 0) break
                        os.write(buf, 0, read)
                        rem -= read
                    }
                }
                os.flush()
            }
        }
    }

    private fun findLanIpv4(): String? = runCatching {
        NetworkInterface.getNetworkInterfaces().toList()
            .filter { it.isUp && !it.isLoopback }
            .flatMap { it.inetAddresses.toList() }
            .firstOrNull { it is Inet4Address && !it.isLoopbackAddress }
            ?.hostAddress
    }.getOrNull()
}
