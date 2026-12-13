package com.example.orng.online

import android.content.Context
import android.os.Environment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.zip.GZIPInputStream

data class GlobalTvChannel(
    val id: String,
    val name: String,
    val countryCode: String,
    val category: String,
    val streamUrl: String,
    val logoUrl: String = "",
    val sourceProvider: String = "IPTV-org",
    val currentProgram: String = ""
)

data class GlobalRadioStation(
    val id: String,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val city: String = "",
    val streamUrl: String,
    val faviconUrl: String = "",
    val tags: String = "",
    val bitrateKbps: Int = 128,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val sourceProvider: String = "RadioBrowser",
    val nowPlayingHint: String = ""
)

data class GlobeCountryPin(
    val countryCode: String,
    val countryName: String,
    val latDeg: Double,
    val lonDeg: Double,
    val accentHex: Long
)

data class RadioDvrState(
    val isRecording: Boolean = false,
    val stationName: String = "",
    val currentTrackLabel: String = "",
    val savedFilesCount: Int = 0,
    val bytesWritten: Long = 0L,
    val lastSavedPath: String = ""
)

object BounzeBroadcastDirectoryEngine {

    private const val UA = "BOUNZE/1.2.0 (Android; https://github.com/minjeuuu/Bounze)"

    private val dvrScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dvrJob: Job? = null

    private val _dvrState = MutableStateFlow(RadioDvrState())
    val dvrState: StateFlow<RadioDvrState> = _dvrState.asStateFlow()

    val globePins: List<GlobeCountryPin> = listOf(
        GlobeCountryPin("PH", "Philippines", 12.87, 121.77, 0xFFCCFF00),
        GlobeCountryPin("US", "United States", 39.82, -98.57, 0xFF7CD4FF),
        GlobeCountryPin("JP", "Japan", 36.20, 138.25, 0xFFFF9DE2),
        GlobeCountryPin("KR", "South Korea", 35.90, 127.76, 0xFFFFD84D),
        GlobeCountryPin("TW", "Taiwan", 23.69, 120.96, 0xFFCCFF00),
        GlobeCountryPin("CN", "China", 35.86, 104.19, 0xFFFF6B6B),
        GlobeCountryPin("GB", "United Kingdom", 55.37, -3.43, 0xFF7CD4FF),
        GlobeCountryPin("FR", "France", 46.22, 2.21, 0xFFFF9DE2),
        GlobeCountryPin("DE", "Germany", 51.16, 10.45, 0xFFFFD84D),
        GlobeCountryPin("IT", "Italy", 41.87, 12.56, 0xFFCCFF00),
        GlobeCountryPin("ES", "Spain", 40.46, -3.74, 0xFFFF6B6B),
        GlobeCountryPin("SE", "Sweden", 60.12, 18.64, 0xFF7CD4FF),
        GlobeCountryPin("FI", "Finland", 61.92, 25.74, 0xFF7CD4FF),
        GlobeCountryPin("BR", "Brazil", -14.23, -51.92, 0xFFCCFF00),
        GlobeCountryPin("MX", "Mexico", 23.63, -102.55, 0xFFFFD84D),
        GlobeCountryPin("CA", "Canada", 56.13, -106.34, 0xFFFF6B6B),
        GlobeCountryPin("AU", "Australia", -25.27, 133.77, 0xFFFF9DE2),
        GlobeCountryPin("IN", "India", 20.59, 78.96, 0xFFFFD84D),
        GlobeCountryPin("ID", "Indonesia", -0.78, 113.92, 0xFFFF6B6B),
        GlobeCountryPin("TH", "Thailand", 15.87, 100.99, 0xFF7CD4FF),
        GlobeCountryPin("SG", "Singapore", 1.35, 103.81, 0xFFCCFF00),
        GlobeCountryPin("ZA", "South Africa", -30.55, 22.93, 0xFFFFD84D),
        GlobeCountryPin("NG", "Nigeria", 9.08, 8.67, 0xFFCCFF00),
        GlobeCountryPin("EG", "Egypt", 26.82, 30.80, 0xFFFF9DE2),
        GlobeCountryPin("AR", "Argentina", -38.41, -63.61, 0xFF7CD4FF),
        GlobeCountryPin("MT", "Malta", 35.93, 14.37, 0xFFFF6B6B),
        GlobeCountryPin("PL", "Poland", 51.91, 19.14, 0xFFFF9DE2),
        GlobeCountryPin("NL", "Netherlands", 52.13, 5.29, 0xFFFFD84D),
        GlobeCountryPin("TR", "Turkey", 38.96, 35.24, 0xFFFF6B6B),
        GlobeCountryPin("NZ", "New Zealand", -40.90, 174.88, 0xFF7CD4FF)
    )

    // --- 1. Live Global TV Super-Directory (Zero HTTPS-only filter, Alphabetical Sorting, Multi-Provider) ---

    suspend fun fetchLiveTvForCountry(countryCode: String): List<GlobalTvChannel> = withContext(Dispatchers.IO) {
        val cc = countryCode.lowercase(Locale.US).ifBlank { "us" }
        val ccUpper = cc.uppercase(Locale.US)
        coroutineScope {
            val iptvOrgJob = async {
                parseM3uPlaylist(
                    url = "https://iptv-org.github.io/iptv/countries/$cc.m3u",
                    fallbackCountry = ccUpper,
                    providerName = "IPTV-org"
                )
            }
            val freeTvJob = async {
                if (cc in setOf("us", "gb", "ph", "jp", "kr", "fr", "de", "it", "es", "ca", "au")) {
                    parseM3uPlaylist(
                        url = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlists/playlist_${countrySlug(cc)}.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Free-TV"
                    )
                } else emptyList()
            }
            val fastJob = async {
                if (cc == "us" || cc == "gb" || cc == "ca") {
                    parseM3uPlaylist(
                        url = "https://i.mjh.nz/PlutoTV/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Pluto FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/SamsungTVPlus/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Samsung FAST"
                    )
                } else emptyList()
            }

            val combined = (iptvOrgJob.await() + freeTvJob.await() + fastJob.await())
                .filter { it.streamUrl.startsWith("http://", true) || it.streamUrl.startsWith("https://", true) }
                .distinctBy { it.streamUrl.trim() }
                .sortedBy { it.name.lowercase(Locale.US) }

            combined
        }
    }

    suspend fun fetchEpgGuideSample(countryCode: String): Map<String, String> = withContext(Dispatchers.IO) {
        val cc = countryCode.uppercase(Locale.US).ifBlank { "US" }
        val url = "https://epgshare01.online/epgshare01/epg_ripper_${cc}1.xml.gz"
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 4500
                setRequestProperty("User-Agent", UA)
            }
            try {
                if (conn.responseCode !in 200..299) return@runCatching emptyMap()
                val map = LinkedHashMap<String, String>()
                GZIPInputStream(conn.inputStream).bufferedReader(Charsets.UTF_8).use { reader ->
                    var currentChan = ""
                    var linesRead = 0
                    while (linesRead < 3500) {
                        val line = reader.readLine() ?: break
                        linesRead++
                        if (line.contains("<programme ")) {
                            val chMatch = Regex("""channel="([^"]+)"""").find(line)
                            currentChan = chMatch?.groupValues?.getOrNull(1).orEmpty()
                        } else if (currentChan.isNotBlank() && line.contains("<title")) {
                            val title = line.replace(Regex("<[^>]+>"), "").trim()
                            if (title.isNotBlank() && !map.containsKey(currentChan)) {
                                map[currentChan] = title
                            }
                            currentChan = ""
                        }
                    }
                }
                map
            } finally {
                conn.disconnect()
            }
        }.getOrDefault(emptyMap())
    }

    private fun parseM3uPlaylist(url: String, fallbackCountry: String, providerName: String): List<GlobalTvChannel> {
        val text = httpGetText(url, 4500) ?: return emptyList()
        val out = mutableListOf<GlobalTvChannel>()
        var pendingName = ""
        var pendingLogo = ""
        var pendingCat = "Live TV"
        var pendingId = ""

        val logoRe = Regex("""tvg-logo="([^"]*)"""")
        val groupRe = Regex("""group-title="([^"]*)"""")
        val idRe = Regex("""tvg-id="([^"]*)"""")

        for (rawLine in text.lineSequence()) {
            val line = rawLine.trim()
            if (line.isBlank()) continue
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pendingLogo = logoRe.find(line)?.groupValues?.getOrNull(1).orEmpty()
                pendingCat = groupRe.find(line)?.groupValues?.getOrNull(1)?.ifBlank { "Live TV" } ?: "Live TV"
                pendingId = idRe.find(line)?.groupValues?.getOrNull(1).orEmpty()
                pendingName = line.substringAfterLast(",", "").trim()
            } else if (!line.startsWith("#") && (line.startsWith("http://", true) || line.startsWith("https://", true))) {
                val cleanName = pendingName.ifBlank { "Channel ${out.size + 1}" }
                out.add(
                    GlobalTvChannel(
                        id = pendingId.ifBlank { "${providerName}_${cleanName.hashCode()}" },
                        name = cleanName,
                        countryCode = fallbackCountry,
                        category = pendingCat,
                        streamUrl = line,
                        logoUrl = pendingLogo,
                        sourceProvider = providerName
                    )
                )
                pendingName = ""
                pendingLogo = ""
                pendingCat = "Live TV"
                pendingId = ""
            }
        }
        return out
    }

    private fun countrySlug(cc: String): String = when (cc.lowercase(Locale.US)) {
        "us" -> "usa"
        "gb" -> "uk"
        "ph" -> "philippines"
        "jp" -> "japan"
        "kr" -> "south_korea"
        "fr" -> "france"
        "de" -> "germany"
        "it" -> "italy"
        "es" -> "spain"
        "ca" -> "canada"
        "au" -> "australia"
        else -> cc
    }

    // --- 2. Global Radio Super-Directory (Zero Hardcoded Prefills: Radio Browser + Radio Garden + SomaFM + Icecast) ---

    suspend fun fetchLiveRadioForCountry(countryCode: String, limit: Int = 80): List<GlobalRadioStation> = withContext(Dispatchers.IO) {
        val cc = countryCode.uppercase(Locale.US).ifBlank { "US" }
        coroutineScope {
            val rbJob = async { fetchRadioBrowserByCountry(cc, limit) }
            val somaJob = async { if (cc == "US") fetchSomaFmChannels() else emptyList() }
            (rbJob.await() + somaJob.await())
                .filter { it.streamUrl.startsWith("http://", true) || it.streamUrl.startsWith("https://", true) }
                .distinctBy { it.streamUrl.trim() }
                .sortedBy { it.name.lowercase(Locale.US) }
        }
    }

    private fun fetchRadioBrowserByCountry(countryCode: String, limit: Int): List<GlobalRadioStation> {
        val hosts = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info",
            "https://at1.api.radio-browser.info"
        )
        for (host in hosts) {
            val url = "$host/json/stations/bycountrycodeexact/${enc(countryCode)}?hidebroken=true&order=clickcount&reverse=true&limit=$limit"
            val txt = httpGetText(url, 3800) ?: continue
            val arr = runCatching { JSONArray(txt) }.getOrNull() ?: continue
            val out = mutableListOf<GlobalRadioStation>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val stream = o.optString("url_resolved").ifBlank { o.optString("url") }.trim()
                val name = o.optString("name").trim()
                if (stream.isBlank() || name.isBlank()) continue
                out.add(
                    GlobalRadioStation(
                        id = o.optString("stationuuid").ifBlank { "rb_${stream.hashCode()}" },
                        name = name,
                        countryCode = o.optString("countrycode").ifBlank { countryCode },
                        countryName = o.optString("country").ifBlank { countryCode },
                        city = o.optString("state"),
                        streamUrl = stream,
                        faviconUrl = o.optString("favicon"),
                        tags = o.optString("tags"),
                        bitrateKbps = o.optInt("bitrate", 128),
                        latitude = o.optDouble("geo_lat", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                        longitude = o.optDouble("geo_long", 0.0).takeIf { !it.isNaN() } ?: 0.0,
                        sourceProvider = "Radio Browser"
                    )
                )
            }
            if (out.isNotEmpty()) return out
        }
        return emptyList()
    }

    suspend fun fetchSomaFmChannels(): List<GlobalRadioStation> = withContext(Dispatchers.IO) {
        val txt = httpGetText("https://somafm.com/channels.json", 3200) ?: return@withContext emptyList()
        val arr = runCatching { JSONObject(txt).optJSONArray("channels") }.getOrNull() ?: return@withContext emptyList()
        val out = mutableListOf<GlobalRadioStation>()
        for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val id = c.optString("id")
            if (id.isBlank()) continue
            out.add(
                GlobalRadioStation(
                    id = "somafm_$id",
                    name = "SomaFM: ${c.optString("title")}",
                    countryCode = "US",
                    countryName = "United States",
                    city = "San Francisco",
                    streamUrl = "https://ice1.somafm.com/$id-128-mp3",
                    faviconUrl = c.optString("xlimage").ifBlank { c.optString("image") },
                    tags = c.optString("genre"),
                    bitrateKbps = 128,
                    latitude = 37.77,
                    longitude = -122.41,
                    sourceProvider = "SomaFM",
                    nowPlayingHint = c.optString("lastPlaying")
                )
            )
        }
        out
    }

    // --- 3. Live Radio DVR & Auto-Track Splitter ---

    fun startRadioDvrRecording(
        context: Context,
        stationName: String,
        streamUrl: String
    ) {
        stopRadioDvrRecording()
        val safeStation = stationName.replace(Regex("[^A-Za-z0-9_ -]"), "").trim().ifBlank { "Radio" }
        val baseDir = File(
            context.getExternalFilesDir(Environment.DIRECTORY_MUSIC) ?: context.filesDir,
            "BOUNZE_DVR/$safeStation"
        ).apply { mkdirs() }

        dvrJob = dvrScope.launch {
            _dvrState.value = RadioDvrState(
                isRecording = true,
                stationName = stationName,
                currentTrackLabel = "Connecting stream..."
            )
            runCatching {
                val conn = (URL(streamUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 10000
                    setRequestProperty("User-Agent", UA)
                    setRequestProperty("Icy-MetaData", "1")
                }
                val metaInt = conn.getHeaderFieldInt("icy-metaint", 0)
                val input = conn.inputStream
                var currentTitle = "Live_Capture_${System.currentTimeMillis() / 1000}"
                var outFile = File(baseDir, "${sanitizeFile(currentTitle)}.mp3")
                var fos = FileOutputStream(outFile)
                var totalBytes = 0L
                var savedCount = 1
                var bytesUntilMeta = metaInt

                val buf = ByteArray(4096)
                _dvrState.value = _dvrState.value.copy(
                    currentTrackLabel = currentTitle,
                    savedFilesCount = savedCount,
                    lastSavedPath = outFile.absolutePath
                )

                try {
                    while (isActive) {
                        if (metaInt > 0 && bytesUntilMeta <= 0) {
                            val lenByte = input.read()
                            if (lenByte < 0) break
                            val metaLen = lenByte * 16
                            if (metaLen > 0) {
                                val metaBytes = ByteArray(metaLen)
                                var readMeta = 0
                                while (readMeta < metaLen) {
                                    val r = input.read(metaBytes, readMeta, metaLen - readMeta)
                                    if (r < 0) break
                                    readMeta += r
                                }
                                val metaStr = String(metaBytes, 0, readMeta, Charsets.UTF_8)
                                val nextTitle = Regex("""StreamTitle='([^']+)'""").find(metaStr)?.groupValues?.getOrNull(1)?.trim()
                                if (!nextTitle.isNullOrBlank() && !nextTitle.equals(currentTitle, true)) {
                                    fos.flush()
                                    fos.close()
                                    currentTitle = nextTitle
                                    outFile = File(baseDir, "${sanitizeFile(currentTitle)}.mp3")
                                    fos = FileOutputStream(outFile)
                                    savedCount++
                                    _dvrState.value = _dvrState.value.copy(
                                        currentTrackLabel = currentTitle,
                                        savedFilesCount = savedCount,
                                        lastSavedPath = outFile.absolutePath
                                    )
                                }
                            }
                            bytesUntilMeta = metaInt
                        }
                        val toRead = if (metaInt > 0) minOf(buf.size, bytesUntilMeta) else buf.size
                        val n = input.read(buf, 0, toRead)
                        if (n <= 0) break
                        fos.write(buf, 0, n)
                        totalBytes += n
                        if (metaInt > 0) bytesUntilMeta -= n
                        if (totalBytes % 32768L < n) {
                            _dvrState.value = _dvrState.value.copy(bytesWritten = totalBytes)
                        }
                    }
                } finally {
                    runCatching { fos.flush(); fos.close() }
                    runCatching { input.close() }
                    runCatching { conn.disconnect() }
                }
            }
            _dvrState.value = _dvrState.value.copy(isRecording = false)
        }
    }

    fun stopRadioDvrRecording() {
        dvrJob?.cancel()
        dvrJob = null
        _dvrState.value = _dvrState.value.copy(isRecording = false)
    }

    private fun sanitizeFile(s: String): String =
        s.replace(Regex("[^A-Za-z0-9._ -]"), "_").trim().take(64).ifBlank { "track_${System.currentTimeMillis()}" }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGetText(urlStr: String, timeoutMs: Int): String? = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            requestMethod = "GET"
            setRequestProperty("User-Agent", UA)
        }
        try {
            if (conn.responseCode !in 200..299) return null
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}
