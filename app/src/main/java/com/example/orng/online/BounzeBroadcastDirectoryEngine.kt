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

enum class TvDemuxerOverride(val label: String) {
    AUTO("Auto Detect"),
    FORCE_HLS("Force HLS"),
    FORCE_DASH("Force DASH"),
    FORCE_PROGRESSIVE("Force MPEG-TS / Progressive"),
    FORCE_RTSP("Force RTSP / FFmpeg")
}

data class TvRecoveryStep(
    val stepIndex: Int,
    val demuxer: TvDemuxerOverride,
    val userAgent: String,
    val referer: String,
    val preferSoftwareDecoder: Boolean,
    val statusLabel: String
)

object BounzeBroadcastDirectoryEngine {

    private const val UA = "BOUNZE/1.1.0 (Android; https://github.com/minjeuuu/BOUNZE)"
    private const val CHROME_UA = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    private const val VLC_UA = "VLC/3.0.20 LibVLC/3.0.20"
    private const val OFFLINE_TTL_MS = 30L * 60L * 1000L

    private val offlineStreamCache = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val winningProfileCache = java.util.concurrent.ConcurrentHashMap<String, TvRecoveryStep>()

    fun markStreamOffline(streamUrl: String) {
        if (streamUrl.isNotBlank()) offlineStreamCache[streamUrl.trim()] = System.currentTimeMillis()
    }

    fun isStreamTemporarilyOffline(streamUrl: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val ts = offlineStreamCache[streamUrl.trim()] ?: return false
        if (nowMs - ts > OFFLINE_TTL_MS) {
            offlineStreamCache.remove(streamUrl.trim())
            return false
        }
        return true
    }

    fun recordWinningTvProfile(channelId: String, step: TvRecoveryStep) {
        if (channelId.isNotBlank()) winningProfileCache[channelId] = step
    }

    fun buildTvRecoveryLadder(channelId: String, streamUrl: String, customUa: String = "", customReferer: String = ""): List<TvRecoveryStep> {
        val saved = winningProfileCache[channelId]
        val origin = runCatching {
            val u = URL(streamUrl)
            "${u.protocol}://${u.host}/"
        }.getOrDefault("")
        val primaryUa = customUa.ifBlank { UA }
        val ladder = listOf(
            TvRecoveryStep(0, TvDemuxerOverride.AUTO, primaryUa, customReferer, false, "Connecting"),
            TvRecoveryStep(1, TvDemuxerOverride.FORCE_HLS, CHROME_UA, customReferer.ifBlank { origin }, false, "Trying HLS"),
            TvRecoveryStep(2, TvDemuxerOverride.FORCE_DASH, CHROME_UA, origin, false, "Trying DASH"),
            TvRecoveryStep(3, TvDemuxerOverride.FORCE_PROGRESSIVE, VLC_UA, origin, true, "Trying MPEG-TS"),
            TvRecoveryStep(4, TvDemuxerOverride.FORCE_RTSP, VLC_UA, "", true, "Switching Software Decoder")
        )
        return if (saved != null) listOf(saved) + ladder.filterNot { it.stepIndex == saved.stepIndex } else ladder
    }

    data class ResolvedTvEndpoint(
        val finalUrl: String,
        val contentType: String,
        val recommendedDemuxer: TvDemuxerOverride,
        val redirectHops: Int
    )

    fun inferDemuxerForUrlAndMime(url: String, contentType: String): TvDemuxerOverride {
        val u = url.lowercase(Locale.US)
        val ct = contentType.lowercase(Locale.US)
        return when {
            u.startsWith("rtsp://") -> TvDemuxerOverride.FORCE_RTSP
            ct.contains("mpegurl") || ct.contains("vnd.apple.mpegurl") || u.contains(".m3u8") -> TvDemuxerOverride.FORCE_HLS
            ct.contains("dash+xml") || u.contains(".mpd") -> TvDemuxerOverride.FORCE_DASH
            ct.contains("mp2t") || ct.contains("video/mp4") || u.endsWith(".ts") || u.endsWith(".flv") -> TvDemuxerOverride.FORCE_PROGRESSIVE
            // .io broadcast hosts & extensionless IPTV streams default to HLS probe first
            u.contains(".io/") || !u.substringAfterLast('/').contains('.') -> TvDemuxerOverride.FORCE_HLS
            else -> TvDemuxerOverride.AUTO
        }
    }

    /**
     * Resolves multi-hop HTTP/HTTPS redirect chains (301/302/303/307/308), .io broadcast gateways,
     * cleartext HTTP feeds, and unresolved extensionless IPTV endpoints to their final media URL & demuxer.
     */
    suspend fun resolveLiveTvRedirectChain(
        rawUrl: String,
        userAgent: String = CHROME_UA,
        maxHops: Int = 6
    ): ResolvedTvEndpoint = withContext(Dispatchers.IO) {
        var current = rawUrl.trim()
        var hops = 0
        var lastMime = ""
        while (hops < maxHops && (current.startsWith("http://", true) || current.startsWith("https://", true))) {
            val stepResult = runCatching {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 4000
                    readTimeout = 4000
                    setRequestProperty("User-Agent", userAgent)
                }
                try {
                    val code = conn.responseCode
                    lastMime = conn.contentType.orEmpty()
                    val loc = conn.getHeaderField("Location")?.trim().orEmpty()
                    if (code in setOf(301, 302, 303, 307, 308) && loc.isNotBlank()) {
                        URL(URL(current), loc).toString()
                    } else null
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
            if (stepResult.isNullOrBlank() || stepResult == current) break
            current = stepResult
            hops++
        }
        ResolvedTvEndpoint(
            finalUrl = current,
            contentType = lastMime,
            recommendedDemuxer = inferDemuxerForUrlAndMime(current, lastMime),
            redirectHops = hops
        )
    }

    private val dvrScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var dvrJob: Job? = null

    private val _dvrState = MutableStateFlow(RadioDvrState())
    val dvrState: StateFlow<RadioDvrState> = _dvrState.asStateFlow()

    val globePins: List<GlobeCountryPin> = listOf(
        GlobeCountryPin("AD", "Andorra", 42.5462, 1.6016, 0xFFCCFF00),
        GlobeCountryPin("AE", "United Arab Emirates", 23.4241, 53.8478, 0xFF7CD4FF),
        GlobeCountryPin("AF", "Afghanistan", 33.9391, 67.7100, 0xFFFF9DE2),
        GlobeCountryPin("AG", "Antigua and Barbuda", 17.0608, -61.7964, 0xFFFFD84D),
        GlobeCountryPin("AI", "Anguilla", 18.2206, -63.0686, 0xFFFF6B6B),
        GlobeCountryPin("AL", "Albania", 41.1533, 20.1683, 0xFFCCFF00),
        GlobeCountryPin("AM", "Armenia", 40.0691, 45.0382, 0xFF7CD4FF),
        GlobeCountryPin("AO", "Angola", -11.2027, 17.8739, 0xFFFF9DE2),
        GlobeCountryPin("AQ", "Antarctica", -75.2510, -0.0714, 0xFFFFD84D),
        GlobeCountryPin("AR", "Argentina", -38.4161, -63.6167, 0xFFFF6B6B),
        GlobeCountryPin("AS", "American Samoa", -14.2710, -170.1322, 0xFFCCFF00),
        GlobeCountryPin("AT", "Austria", 47.5162, 14.5501, 0xFF7CD4FF),
        GlobeCountryPin("AU", "Australia", -25.2744, 133.7751, 0xFFFF9DE2),
        GlobeCountryPin("AW", "Aruba", 12.5211, -69.9683, 0xFFFFD84D),
        GlobeCountryPin("AX", "Aland Islands", 60.1785, 19.9156, 0xFFFF6B6B),
        GlobeCountryPin("AZ", "Azerbaijan", 40.1431, 47.5769, 0xFFCCFF00),
        GlobeCountryPin("BA", "Bosnia and Herzegovina", 43.9159, 17.6791, 0xFF7CD4FF),
        GlobeCountryPin("BB", "Barbados", 13.1939, -59.5432, 0xFFFF9DE2),
        GlobeCountryPin("BD", "Bangladesh", 23.6850, 90.3563, 0xFFFFD84D),
        GlobeCountryPin("BE", "Belgium", 50.5039, 4.4699, 0xFFFF6B6B),
        GlobeCountryPin("BF", "Burkina Faso", 12.2383, -1.5616, 0xFFCCFF00),
        GlobeCountryPin("BG", "Bulgaria", 42.7339, 25.4858, 0xFF7CD4FF),
        GlobeCountryPin("BH", "Bahrain", 25.9304, 50.6378, 0xFFFF9DE2),
        GlobeCountryPin("BI", "Burundi", -3.3731, 29.9189, 0xFFFFD84D),
        GlobeCountryPin("BJ", "Benin", 9.3077, 2.3158, 0xFFFF6B6B),
        GlobeCountryPin("BL", "Saint Barthelemy", 17.9000, -62.8333, 0xFFCCFF00),
        GlobeCountryPin("BM", "Bermuda", 32.3214, -64.7574, 0xFF7CD4FF),
        GlobeCountryPin("BN", "Brunei", 4.5353, 114.7277, 0xFFFF9DE2),
        GlobeCountryPin("BO", "Bolivia", -16.2902, -63.5887, 0xFFFFD84D),
        GlobeCountryPin("BQ", "Bonaire", 12.1784, -68.2385, 0xFFFF6B6B),
        GlobeCountryPin("BR", "Brazil", -14.2350, -51.9253, 0xFFCCFF00),
        GlobeCountryPin("BS", "Bahamas", 25.0343, -77.3963, 0xFF7CD4FF),
        GlobeCountryPin("BT", "Bhutan", 27.5142, 90.4336, 0xFFFF9DE2),
        GlobeCountryPin("BW", "Botswana", -22.3285, 24.6849, 0xFFFFD84D),
        GlobeCountryPin("BY", "Belarus", 53.7098, 27.9534, 0xFFFF6B6B),
        GlobeCountryPin("BZ", "Belize", 17.1899, -88.4976, 0xFFCCFF00),
        GlobeCountryPin("CA", "Canada", 56.1304, -106.3468, 0xFF7CD4FF),
        GlobeCountryPin("CC", "Cocos Islands", -12.1642, 96.8710, 0xFFFF9DE2),
        GlobeCountryPin("CD", "DR Congo", -4.0383, 21.7587, 0xFFFFD84D),
        GlobeCountryPin("CF", "Central African Republic", 6.6111, 20.9394, 0xFFFF6B6B),
        GlobeCountryPin("CG", "Republic of the Congo", -0.2280, 15.8277, 0xFFCCFF00),
        GlobeCountryPin("CH", "Switzerland", 46.8182, 8.2275, 0xFF7CD4FF),
        GlobeCountryPin("CI", "Cote d'Ivoire", 7.5400, -5.5471, 0xFFFF9DE2),
        GlobeCountryPin("CK", "Cook Islands", -21.2367, -159.7777, 0xFFFFD84D),
        GlobeCountryPin("CL", "Chile", -35.6751, -71.5430, 0xFFFF6B6B),
        GlobeCountryPin("CM", "Cameroon", 7.3697, 12.3547, 0xFFCCFF00),
        GlobeCountryPin("CN", "China", 35.8617, 104.1954, 0xFF7CD4FF),
        GlobeCountryPin("CO", "Colombia", 4.5709, -74.2973, 0xFFFF9DE2),
        GlobeCountryPin("CR", "Costa Rica", 9.7489, -83.7534, 0xFFFFD84D),
        GlobeCountryPin("CU", "Cuba", 21.5218, -77.7812, 0xFFFF6B6B),
        GlobeCountryPin("CV", "Cape Verde", 16.0021, -24.0132, 0xFFCCFF00),
        GlobeCountryPin("CW", "Curacao", 12.1696, -68.9900, 0xFF7CD4FF),
        GlobeCountryPin("CX", "Christmas Island", -10.4475, 105.6904, 0xFFFF9DE2),
        GlobeCountryPin("CY", "Cyprus", 35.1264, 33.4299, 0xFFFFD84D),
        GlobeCountryPin("CZ", "Czechia", 49.8175, 15.4730, 0xFFFF6B6B),
        GlobeCountryPin("DE", "Germany", 51.1657, 10.4515, 0xFFCCFF00),
        GlobeCountryPin("DJ", "Djibouti", 11.8251, 42.5903, 0xFF7CD4FF),
        GlobeCountryPin("DK", "Denmark", 56.2639, 9.5018, 0xFFFF9DE2),
        GlobeCountryPin("DM", "Dominica", 15.4150, -61.3710, 0xFFFFD84D),
        GlobeCountryPin("DO", "Dominican Republic", 18.7357, -70.1627, 0xFFFF6B6B),
        GlobeCountryPin("DZ", "Algeria", 28.0339, 1.6596, 0xFFCCFF00),
        GlobeCountryPin("EC", "Ecuador", -1.8312, -78.1834, 0xFF7CD4FF),
        GlobeCountryPin("EE", "Estonia", 58.5953, 25.0136, 0xFFFF9DE2),
        GlobeCountryPin("EG", "Egypt", 26.8206, 30.8025, 0xFFFFD84D),
        GlobeCountryPin("EH", "Western Sahara", 24.2155, -12.8858, 0xFFFF6B6B),
        GlobeCountryPin("ER", "Eritrea", 15.1794, 39.7823, 0xFFCCFF00),
        GlobeCountryPin("ES", "Spain", 40.4637, -3.7492, 0xFF7CD4FF),
        GlobeCountryPin("ET", "Ethiopia", 9.1450, 40.4897, 0xFFFF9DE2),
        GlobeCountryPin("FI", "Finland", 61.9241, 25.7482, 0xFFFFD84D),
        GlobeCountryPin("FJ", "Fiji", -17.7134, 178.0650, 0xFFFF6B6B),
        GlobeCountryPin("FK", "Falkland Islands", -51.7963, -59.5236, 0xFFCCFF00),
        GlobeCountryPin("FM", "Micronesia", 7.4256, 150.5508, 0xFF7CD4FF),
        GlobeCountryPin("FO", "Faroe Islands", 61.8926, -6.9118, 0xFFFF9DE2),
        GlobeCountryPin("FR", "France", 46.2276, 2.2137, 0xFFFFD84D),
        GlobeCountryPin("GA", "Gabon", -0.8037, 11.6094, 0xFFFF6B6B),
        GlobeCountryPin("GB", "United Kingdom", 55.3781, -3.4360, 0xFFCCFF00),
        GlobeCountryPin("GD", "Grenada", 12.2628, -61.6042, 0xFF7CD4FF),
        GlobeCountryPin("GE", "Georgia", 42.3154, 43.3569, 0xFFFF9DE2),
        GlobeCountryPin("GF", "French Guiana", 3.9339, -53.1258, 0xFFFFD84D),
        GlobeCountryPin("GG", "Guernsey", 49.4657, -2.5853, 0xFFFF6B6B),
        GlobeCountryPin("GH", "Ghana", 7.9465, -1.0232, 0xFFCCFF00),
        GlobeCountryPin("GI", "Gibraltar", 36.1377, -5.3454, 0xFF7CD4FF),
        GlobeCountryPin("GL", "Greenland", 71.7069, -42.6043, 0xFFFF9DE2),
        GlobeCountryPin("GM", "Gambia", 13.4432, -15.3101, 0xFFFFD84D),
        GlobeCountryPin("GN", "Guinea", 9.9456, -9.6966, 0xFFFF6B6B),
        GlobeCountryPin("GP", "Guadeloupe", 16.9960, -62.0676, 0xFFCCFF00),
        GlobeCountryPin("GQ", "Equatorial Guinea", 1.6508, 10.2679, 0xFF7CD4FF),
        GlobeCountryPin("GR", "Greece", 39.0742, 21.8243, 0xFFFF9DE2),
        GlobeCountryPin("GS", "South Georgia", -54.4296, -36.5879, 0xFFFFD84D),
        GlobeCountryPin("GT", "Guatemala", 15.7835, -90.2308, 0xFFFF6B6B),
        GlobeCountryPin("GU", "Guam", 13.4443, 144.7937, 0xFFCCFF00),
        GlobeCountryPin("GW", "Guinea-Bissau", 11.8037, -15.1804, 0xFF7CD4FF),
        GlobeCountryPin("GY", "Guyana", 4.8604, -58.9302, 0xFFFF9DE2),
        GlobeCountryPin("HK", "Hong Kong", 22.3193, 114.1694, 0xFFFFD84D),
        GlobeCountryPin("HN", "Honduras", 15.2000, -86.2419, 0xFFFF6B6B),
        GlobeCountryPin("HR", "Croatia", 45.1000, 15.2000, 0xFFCCFF00),
        GlobeCountryPin("HT", "Haiti", 18.9712, -72.2852, 0xFF7CD4FF),
        GlobeCountryPin("HU", "Hungary", 47.1625, 19.5033, 0xFFFF9DE2),
        GlobeCountryPin("ID", "Indonesia", -0.7893, 113.9213, 0xFFFFD84D),
        GlobeCountryPin("IE", "Ireland", 53.4129, -8.2439, 0xFFFF6B6B),
        GlobeCountryPin("IL", "Israel", 31.0461, 34.8516, 0xFFCCFF00),
        GlobeCountryPin("IM", "Isle of Man", 54.2361, -4.5481, 0xFF7CD4FF),
        GlobeCountryPin("IN", "India", 20.5937, 78.9629, 0xFFFF9DE2),
        GlobeCountryPin("IO", "British Indian Ocean", -6.3432, 71.8765, 0xFFFFD84D),
        GlobeCountryPin("IQ", "Iraq", 33.2232, 43.6793, 0xFFFF6B6B),
        GlobeCountryPin("IR", "Iran", 32.4279, 53.6880, 0xFFCCFF00),
        GlobeCountryPin("IS", "Iceland", 64.9631, -19.0208, 0xFF7CD4FF),
        GlobeCountryPin("IT", "Italy", 41.8719, 12.5674, 0xFFFF9DE2),
        GlobeCountryPin("JE", "Jersey", 49.2144, -2.1312, 0xFFFFD84D),
        GlobeCountryPin("JM", "Jamaica", 18.1096, -77.2975, 0xFFFF6B6B),
        GlobeCountryPin("JO", "Jordan", 30.5852, 36.2384, 0xFFCCFF00),
        GlobeCountryPin("JP", "Japan", 36.2048, 138.2529, 0xFF7CD4FF),
        GlobeCountryPin("KE", "Kenya", -0.0236, 37.9062, 0xFFFF9DE2),
        GlobeCountryPin("KG", "Kyrgyzstan", 41.2044, 74.7661, 0xFFFFD84D),
        GlobeCountryPin("KH", "Cambodia", 12.5657, 104.9910, 0xFFFF6B6B),
        GlobeCountryPin("KI", "Kiribati", -3.3704, -168.7340, 0xFFCCFF00),
        GlobeCountryPin("KM", "Comoros", -11.8750, 43.8722, 0xFF7CD4FF),
        GlobeCountryPin("KN", "Saint Kitts and Nevis", 17.3578, -62.7830, 0xFFFF9DE2),
        GlobeCountryPin("KP", "North Korea", 40.3399, 127.5101, 0xFFFFD84D),
        GlobeCountryPin("KR", "South Korea", 35.9078, 127.7669, 0xFFFF6B6B),
        GlobeCountryPin("KW", "Kuwait", 29.3117, 47.4818, 0xFFCCFF00),
        GlobeCountryPin("KY", "Cayman Islands", 19.5135, -80.5670, 0xFF7CD4FF),
        GlobeCountryPin("KZ", "Kazakhstan", 48.0196, 66.9237, 0xFFFF9DE2),
        GlobeCountryPin("LA", "Laos", 19.8563, 102.4955, 0xFFFFD84D),
        GlobeCountryPin("LB", "Lebanon", 33.8547, 35.8623, 0xFFFF6B6B),
        GlobeCountryPin("LC", "Saint Lucia", 13.9094, -60.9789, 0xFFCCFF00),
        GlobeCountryPin("LI", "Liechtenstein", 47.1660, 9.5554, 0xFF7CD4FF),
        GlobeCountryPin("LK", "Sri Lanka", 7.8731, 80.7718, 0xFFFF9DE2),
        GlobeCountryPin("LR", "Liberia", 6.4281, -9.4295, 0xFFFFD84D),
        GlobeCountryPin("LS", "Lesotho", -29.6100, 28.2336, 0xFFFF6B6B),
        GlobeCountryPin("LT", "Lithuania", 55.1694, 23.8813, 0xFFCCFF00),
        GlobeCountryPin("LU", "Luxembourg", 49.8153, 6.1296, 0xFF7CD4FF),
        GlobeCountryPin("LV", "Latvia", 56.8796, 24.6032, 0xFFFF9DE2),
        GlobeCountryPin("LY", "Libya", 26.3351, 17.2283, 0xFFFFD84D),
        GlobeCountryPin("MA", "Morocco", 31.7917, -7.0926, 0xFFFF6B6B),
        GlobeCountryPin("MC", "Monaco", 43.7503, 7.4128, 0xFFCCFF00),
        GlobeCountryPin("MD", "Moldova", 47.4116, 28.3699, 0xFF7CD4FF),
        GlobeCountryPin("ME", "Montenegro", 42.7087, 19.3744, 0xFFFF9DE2),
        GlobeCountryPin("MF", "Saint Martin", 18.0708, -63.0501, 0xFFFFD84D),
        GlobeCountryPin("MG", "Madagascar", -18.7669, 46.8691, 0xFFFF6B6B),
        GlobeCountryPin("MH", "Marshall Islands", 7.1315, 171.1845, 0xFFCCFF00),
        GlobeCountryPin("MK", "North Macedonia", 41.6086, 21.7453, 0xFF7CD4FF),
        GlobeCountryPin("ML", "Mali", 17.5707, -3.9962, 0xFFFF9DE2),
        GlobeCountryPin("MM", "Myanmar", 21.9162, 95.9560, 0xFFFFD84D),
        GlobeCountryPin("MN", "Mongolia", 46.8625, 103.8467, 0xFFFF6B6B),
        GlobeCountryPin("MO", "Macau", 22.1987, 113.5439, 0xFFCCFF00),
        GlobeCountryPin("MP", "Northern Mariana Islands", 17.3308, 145.3847, 0xFF7CD4FF),
        GlobeCountryPin("MQ", "Martinique", 14.6415, -61.0242, 0xFFFF9DE2),
        GlobeCountryPin("MR", "Mauritania", 21.0079, -10.9408, 0xFFFFD84D),
        GlobeCountryPin("MS", "Montserrat", 16.7425, -62.1874, 0xFFFF6B6B),
        GlobeCountryPin("MT", "Malta", 35.9375, 14.3754, 0xFFCCFF00),
        GlobeCountryPin("MU", "Mauritius", -20.3484, 57.5522, 0xFF7CD4FF),
        GlobeCountryPin("MV", "Maldives", 3.2028, 73.2207, 0xFFFF9DE2),
        GlobeCountryPin("MW", "Malawi", -13.2543, 34.3015, 0xFFFFD84D),
        GlobeCountryPin("MX", "Mexico", 23.6345, -102.5528, 0xFFFF6B6B),
        GlobeCountryPin("MY", "Malaysia", 4.2105, 101.9758, 0xFFCCFF00),
        GlobeCountryPin("MZ", "Mozambique", -18.6657, 35.5296, 0xFF7CD4FF),
        GlobeCountryPin("NA", "Namibia", -22.9576, 18.4904, 0xFFFF9DE2),
        GlobeCountryPin("NC", "New Caledonia", -20.9043, 165.6180, 0xFFFFD84D),
        GlobeCountryPin("NE", "Niger", 17.6078, 8.0817, 0xFFFF6B6B),
        GlobeCountryPin("NF", "Norfolk Island", -29.0408, 167.9547, 0xFFCCFF00),
        GlobeCountryPin("NG", "Nigeria", 9.0820, 8.6753, 0xFF7CD4FF),
        GlobeCountryPin("NI", "Nicaragua", 12.8654, -85.2072, 0xFFFF9DE2),
        GlobeCountryPin("NL", "Netherlands", 52.1326, 5.2913, 0xFFFFD84D),
        GlobeCountryPin("NO", "Norway", 60.4720, 8.4689, 0xFFFF6B6B),
        GlobeCountryPin("NP", "Nepal", 28.3949, 84.1240, 0xFFCCFF00),
        GlobeCountryPin("NR", "Nauru", -0.5228, 166.9315, 0xFF7CD4FF),
        GlobeCountryPin("NU", "Niue", -19.0544, -169.8672, 0xFFFF9DE2),
        GlobeCountryPin("NZ", "New Zealand", -40.9006, 174.8860, 0xFFFFD84D),
        GlobeCountryPin("OM", "Oman", 21.5126, 55.9233, 0xFFFF6B6B),
        GlobeCountryPin("PA", "Panama", 8.5380, -80.7821, 0xFFCCFF00),
        GlobeCountryPin("PE", "Peru", -9.1900, -75.0152, 0xFF7CD4FF),
        GlobeCountryPin("PF", "French Polynesia", -17.6797, -149.4068, 0xFFFF9DE2),
        GlobeCountryPin("PG", "Papua New Guinea", -6.3150, 143.9555, 0xFFFFD84D),
        GlobeCountryPin("PH", "Philippines", 12.8797, 121.7740, 0xFFFF6B6B),
        GlobeCountryPin("PK", "Pakistan", 30.3753, 69.3451, 0xFFCCFF00),
        GlobeCountryPin("PL", "Poland", 51.9194, 19.1451, 0xFF7CD4FF),
        GlobeCountryPin("PM", "Saint Pierre and Miquelon", 46.9419, -56.2711, 0xFFFF9DE2),
        GlobeCountryPin("PN", "Pitcairn Islands", -24.7036, -127.4393, 0xFFFFD84D),
        GlobeCountryPin("PR", "Puerto Rico", 18.2208, -66.5901, 0xFFFF6B6B),
        GlobeCountryPin("PS", "Palestine", 31.9522, 35.2332, 0xFFCCFF00),
        GlobeCountryPin("PT", "Portugal", 39.3999, -8.2245, 0xFF7CD4FF),
        GlobeCountryPin("PW", "Palau", 7.5150, 134.5825, 0xFFFF9DE2),
        GlobeCountryPin("PY", "Paraguay", -23.4425, -58.4438, 0xFFFFD84D),
        GlobeCountryPin("QA", "Qatar", 25.3548, 51.1839, 0xFFFF6B6B),
        GlobeCountryPin("RE", "Reunion", -21.1151, 55.5364, 0xFFCCFF00),
        GlobeCountryPin("RO", "Romania", 45.9432, 24.9668, 0xFF7CD4FF),
        GlobeCountryPin("RS", "Serbia", 44.0165, 21.0059, 0xFFFF9DE2),
        GlobeCountryPin("RU", "Russia", 61.5240, 105.3188, 0xFFFFD84D),
        GlobeCountryPin("RW", "Rwanda", -1.9403, 29.8739, 0xFFFF6B6B),
        GlobeCountryPin("SA", "Saudi Arabia", 23.8859, 45.0792, 0xFFCCFF00),
        GlobeCountryPin("SB", "Solomon Islands", -9.6457, 160.1562, 0xFF7CD4FF),
        GlobeCountryPin("SC", "Seychelles", -4.6796, 55.4920, 0xFFFF9DE2),
        GlobeCountryPin("SD", "Sudan", 12.8628, 30.2176, 0xFFFFD84D),
        GlobeCountryPin("SE", "Sweden", 60.1282, 18.6435, 0xFFFF6B6B),
        GlobeCountryPin("SG", "Singapore", 1.3521, 103.8198, 0xFFCCFF00),
        GlobeCountryPin("SH", "Saint Helena", -15.9650, -5.7089, 0xFF7CD4FF),
        GlobeCountryPin("SI", "Slovenia", 46.1512, 14.9955, 0xFFFF9DE2),
        GlobeCountryPin("SJ", "Svalbard", 77.5536, 23.6703, 0xFFFFD84D),
        GlobeCountryPin("SK", "Slovakia", 48.6690, 19.6990, 0xFFFF6B6B),
        GlobeCountryPin("SL", "Sierra Leone", 8.4606, -11.7799, 0xFFCCFF00),
        GlobeCountryPin("SM", "San Marino", 43.9424, 12.4578, 0xFF7CD4FF),
        GlobeCountryPin("SN", "Senegal", 14.4974, -14.4524, 0xFFFF9DE2),
        GlobeCountryPin("SO", "Somalia", 5.1521, 46.1996, 0xFFFFD84D),
        GlobeCountryPin("SR", "Suriname", 3.9193, -56.0278, 0xFFFF6B6B),
        GlobeCountryPin("SS", "South Sudan", 6.8770, 31.3070, 0xFFCCFF00),
        GlobeCountryPin("ST", "Sao Tome and Principe", 0.1864, 6.6131, 0xFF7CD4FF),
        GlobeCountryPin("SV", "El Salvador", 13.7942, -88.8965, 0xFFFF9DE2),
        GlobeCountryPin("SX", "Sint Maarten", 18.0425, -63.0548, 0xFFFFD84D),
        GlobeCountryPin("SY", "Syria", 34.8021, 38.9968, 0xFFFF6B6B),
        GlobeCountryPin("SZ", "Eswatini", -26.5225, 31.4659, 0xFFCCFF00),
        GlobeCountryPin("TC", "Turks and Caicos", 21.6940, -71.7979, 0xFF7CD4FF),
        GlobeCountryPin("TD", "Chad", 15.4542, 18.7322, 0xFFFF9DE2),
        GlobeCountryPin("TF", "French Southern Territories", -49.2804, 69.3486, 0xFFFFD84D),
        GlobeCountryPin("TG", "Togo", 8.6195, 0.8248, 0xFFFF6B6B),
        GlobeCountryPin("TH", "Thailand", 15.8700, 100.9925, 0xFFCCFF00),
        GlobeCountryPin("TJ", "Tajikistan", 38.8610, 71.2761, 0xFF7CD4FF),
        GlobeCountryPin("TK", "Tokelau", -8.9674, -171.8559, 0xFFFF9DE2),
        GlobeCountryPin("TL", "Timor-Leste", -8.8742, 125.7275, 0xFFFFD84D),
        GlobeCountryPin("TM", "Turkmenistan", 38.9697, 59.5563, 0xFFFF6B6B),
        GlobeCountryPin("TN", "Tunisia", 33.8869, 9.5375, 0xFFCCFF00),
        GlobeCountryPin("TO", "Tonga", -21.1790, -175.1982, 0xFF7CD4FF),
        GlobeCountryPin("TR", "Turkey", 38.9637, 35.2433, 0xFFFF9DE2),
        GlobeCountryPin("TT", "Trinidad and Tobago", 10.6918, -61.2225, 0xFFFFD84D),
        GlobeCountryPin("TV", "Tuvalu", -7.1095, 177.6493, 0xFFFF6B6B),
        GlobeCountryPin("TW", "Taiwan", 23.6978, 120.9605, 0xFFCCFF00),
        GlobeCountryPin("TZ", "Tanzania", -6.3690, 34.8888, 0xFF7CD4FF),
        GlobeCountryPin("UA", "Ukraine", 48.3794, 31.1656, 0xFFFF9DE2),
        GlobeCountryPin("UG", "Uganda", 1.3733, 32.2903, 0xFFFFD84D),
        GlobeCountryPin("US", "United States", 39.8283, -98.5795, 0xFFFF6B6B),
        GlobeCountryPin("UY", "Uruguay", -32.5228, -55.7658, 0xFFCCFF00),
        GlobeCountryPin("UZ", "Uzbekistan", 41.3775, 64.5853, 0xFF7CD4FF),
        GlobeCountryPin("VA", "Vatican City", 41.9029, 12.4534, 0xFFFF9DE2),
        GlobeCountryPin("VC", "Saint Vincent", 12.9843, -61.2872, 0xFFFFD84D),
        GlobeCountryPin("VE", "Venezuela", 6.4238, -66.5897, 0xFFFF6B6B),
        GlobeCountryPin("VG", "British Virgin Islands", 18.4207, -64.6400, 0xFFCCFF00),
        GlobeCountryPin("VI", "U.S. Virgin Islands", 18.3358, -64.8963, 0xFF7CD4FF),
        GlobeCountryPin("VN", "Vietnam", 14.0583, 108.2772, 0xFFFF9DE2),
        GlobeCountryPin("VU", "Vanuatu", -15.3767, 166.9592, 0xFFFFD84D),
        GlobeCountryPin("WF", "Wallis and Futuna", -13.7688, -177.1561, 0xFFFF6B6B),
        GlobeCountryPin("WS", "Samoa", -13.7590, -172.1046, 0xFFCCFF00),
        GlobeCountryPin("XK", "Kosovo", 42.6026, 20.9030, 0xFF7CD4FF),
        GlobeCountryPin("YE", "Yemen", 15.5527, 48.5164, 0xFFFF9DE2),
        GlobeCountryPin("YT", "Mayotte", -12.8275, 45.1662, 0xFFFFD84D),
        GlobeCountryPin("ZA", "South Africa", -30.5595, 22.9375, 0xFFFF6B6B),
        GlobeCountryPin("ZM", "Zambia", -13.1339, 27.8493, 0xFFCCFF00),
        GlobeCountryPin("ZW", "Zimbabwe", -19.0154, 29.1549, 0xFF7CD4FF)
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
                ) + parseM3uPlaylist(
                    url = "https://iptv-org.github.io/iptv/categories/music.m3u",
                    fallbackCountry = ccUpper,
                    providerName = "IPTV-org Music"
                )
            }
            val freeTvJob = async {
                val slug = countrySlug(cc)
                if (slug != cc || cc in setOf("us", "gb", "ph", "jp", "kr", "fr", "de", "it", "es", "ca", "au", "br", "mx", "in", "cn", "tw", "hk", "sg", "my", "th", "vn", "id", "nl", "se", "no", "pl", "tr")) {
                    parseM3uPlaylist(
                        url = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlists/playlist_$slug.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Free-TV"
                    )
                } else emptyList()
            }
            val fastJob = async {
                val baseFast = if (cc in setOf("us", "gb", "ca", "au", "de", "fr", "es", "it", "br", "mx")) {
                    parseM3uPlaylist(
                        url = "https://i.mjh.nz/PlutoTV/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Pluto FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/SamsungTVPlus/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Samsung FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/Plex/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Plex FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/Roku/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Roku FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/Tubi/$cc.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Tubi FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/Stirr/all.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "Stirr FAST"
                    ) + parseM3uPlaylist(
                        url = "https://i.mjh.nz/PBS/all.m3u8",
                        fallbackCountry = ccUpper,
                        providerName = "PBS FAST"
                    )
                } else emptyList()
                val buddyChewFast = parseM3uPlaylist(
                    url = "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/plex_all.m3u",
                    fallbackCountry = ccUpper,
                    providerName = "FastChannels Plex"
                ) + parseM3uPlaylist(
                    url = "https://raw.githubusercontent.com/BuddyChewChew/app-m3u-generator/main/playlists/xumo_all.m3u",
                    fallbackCountry = ccUpper,
                    providerName = "Xumo FAST"
                )
                val superDirFeeds = BounzeGlobalBroadcastSuperDirectory.tvDirectoryFeeds
                    .filter { it.regionOrCategory.equals(ccUpper, ignoreCase = true) || it.regionOrCategory == "MUSIC" }
                    .take(3)
                    .flatMap { feed ->
                        parseM3uPlaylist(
                            url = feed.playlistUrl,
                            fallbackCountry = ccUpper,
                            providerName = feed.title
                        )
                    }
                baseFast + buddyChewFast + superDirFeeds
            }

            val combined = (iptvOrgJob.await() + freeTvJob.await() + fastJob.await())
                .filter {
                    val u = it.streamUrl.trim()
                    (u.startsWith("http://", true) || u.startsWith("https://", true) || u.startsWith("rtsp://", true)) &&
                        !isStreamTemporarilyOffline(u)
                }
                .distinctBy { it.streamUrl.trim() }
                .sortedBy { it.name.lowercase(Locale.US) }

            combined
        }
    }

    suspend fun fetchEpgGuideSample(countryCode: String): Map<String, String> = withContext(Dispatchers.IO) {
        val cc = countryCode.uppercase(Locale.US).ifBlank { "US" }
        val url = BounzeGlobalBroadcastSuperDirectory.epgShare01UrlForCountry(cc)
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
        "br" -> "brazil"
        "mx" -> "mexico"
        "in" -> "india"
        "cn" -> "china"
        "tw" -> "taiwan"
        "hk" -> "hong_kong"
        "sg" -> "singapore"
        "my" -> "malaysia"
        "th" -> "thailand"
        "vn" -> "vietnam"
        "id" -> "indonesia"
        "nl" -> "netherlands"
        "se" -> "sweden"
        "no" -> "norway"
        "pl" -> "poland"
        "tr" -> "turkey"
        else -> cc
    }

    // --- 2. Global Radio Super-Directory (100% Live API Directory Providers: Radio Browser, Radio Garden, SomaFM, Icecast YP, Radio Paradise API, Radio France API) ---

    suspend fun fetchLiveRadioForCountry(countryCode: String, limit: Int = 120): List<GlobalRadioStation> = withContext(Dispatchers.IO) {
        val cc = countryCode.uppercase(Locale.US).ifBlank { "US" }
        coroutineScope {
            val rbJob = async { fetchRadioBrowserByCountry(cc, limit) }
            val rgJob = async { fetchRadioGardenByCountry(cc, 40) }
            val somaJob = async { if (cc == "US" || cc == "ALL") fetchSomaFmChannels() else emptyList() }
            val rpJob = async { if (cc == "US" || cc == "ALL") fetchRadioParadiseDirectory() else emptyList() }
            val rfJob = async { if (cc == "FR" || cc == "ALL") fetchRadioFranceDirectory() else emptyList() }
            val icecastJob = async { if (cc == "ALL" || cc == "US") fetchIcecastDirectory(36) else emptyList() }
            val ntsJob = async {
                if (cc == "GB" || cc == "UK" || cc == "ALL") {
                    BounzeGlobalBroadcastSuperDirectory.fetchNtsLiveChannels().map { entry ->
                        GlobalRadioStation(
                            id = entry.id,
                            name = if (entry.nowPlayingHint.isNotBlank()) "${entry.name} (${entry.nowPlayingHint})" else entry.name,
                            countryCode = "GB",
                            countryName = "United Kingdom",
                            city = "London",
                            streamUrl = entry.streamUrl,
                            faviconUrl = entry.artworkUrl,
                            tags = "${entry.genre}, ${entry.codec}",
                            bitrateKbps = entry.bitrateKbps,
                            latitude = 51.5074,
                            longitude = -0.1278,
                            sourceProvider = entry.sourceDirectory,
                            nowPlayingHint = entry.nowPlayingHint
                        )
                    }
                } else emptyList()
            }
            val flacRadioJob = async {
                if (cc == "ALL" || cc == "US" || cc == "GB" || cc == "DE" || cc == "FR") {
                    BounzeGlobalBroadcastSuperDirectory.fetchLosslessFlacRadioStations(24).map { entry ->
                        GlobalRadioStation(
                            id = entry.id,
                            name = "${entry.name} [FLAC]",
                            countryCode = entry.countryCode.ifBlank { cc },
                            countryName = entry.countryCode.ifBlank { cc },
                            city = "",
                            streamUrl = entry.streamUrl,
                            faviconUrl = entry.artworkUrl,
                            tags = "${entry.genre.ifBlank { "Lossless" }}, FLAC",
                            bitrateKbps = entry.bitrateKbps,
                            latitude = 0.0,
                            longitude = 0.0,
                            sourceProvider = entry.sourceDirectory,
                            nowPlayingHint = entry.nowPlayingHint
                        )
                    }
                } else emptyList()
            }
            (rbJob.await() + rgJob.await() + somaJob.await() + rpJob.await() + rfJob.await() + icecastJob.await() + ntsJob.await() + flacRadioJob.await())
                .filter { it.streamUrl.startsWith("http://", true) || it.streamUrl.startsWith("https://", true) }
                .distinctBy { it.streamUrl.trim() }
                .sortedBy { it.name.lowercase(Locale.US) }
        }
    }

    private fun fetchRadioParadiseDirectory(): List<GlobalRadioStation> {
        val txt = httpGetText("https://api.radioparadise.com/api/list_chan", 3200) ?: return emptyList()
        val arr = runCatching { JSONArray(txt) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<GlobalRadioStation>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val title = o.optString("title").trim()
            val chan = o.optInt("chan", i)
            val stream = o.optString("stream_url").ifBlank {
                when (chan) {
                    0 -> "https://stream.radioparadise.com/flac"
                    1 -> "https://stream.radioparadise.com/mellow-flac"
                    2 -> "https://stream.radioparadise.com/rock-flac"
                    3 -> "https://stream.radioparadise.com/global-flac"
                    else -> ""
                }
            }
            if (title.isBlank() || stream.isBlank()) continue
            out.add(
                GlobalRadioStation(
                    id = "rp_chan_$chan",
                    name = "Radio Paradise: $title (FLAC)",
                    countryCode = "US",
                    countryName = "United States",
                    city = "Paradise, CA",
                    streamUrl = stream,
                    tags = "lossless,flac,radioparadise",
                    bitrateKbps = 1411,
                    latitude = 39.7596,
                    longitude = -121.6219,
                    sourceProvider = "Radio Paradise API"
                )
            )
        }
        return out
    }

    private fun fetchRadioFranceDirectory(): List<GlobalRadioStation> {
        val txt = httpGetText("https://www.radiofrance.fr/api/v2.0/stations", 3200) ?: return emptyList()
        val root = runCatching { JSONObject(txt) }.getOrNull() ?: return emptyList()
        val items = root.optJSONArray("stations") ?: root.optJSONArray("items") ?: return emptyList()
        val out = mutableListOf<GlobalRadioStation>()
        for (i in 0 until items.length()) {
            val st = items.optJSONObject(i) ?: continue
            val title = st.optString("name").ifBlank { st.optString("title") }.trim()
            val stream = st.optString("liveStream").ifBlank {
                st.optJSONObject("streams")?.optString("hifi").orEmpty()
            }.trim()
            if (title.isBlank() || !stream.startsWith("http")) continue
            out.add(
                GlobalRadioStation(
                    id = "rf_${st.optString("id").ifBlank { title.hashCode().toString() }}",
                    name = title,
                    countryCode = "FR",
                    countryName = "France",
                    city = "Paris",
                    streamUrl = stream,
                    tags = "hifi,aac,france,public-radio",
                    bitrateKbps = 192,
                    latitude = 48.8566,
                    longitude = 2.3522,
                    sourceProvider = "Radio France API"
                )
            )
        }
        return out
    }

    private fun fetchRadioGardenByCountry(countryCode: String, maxItems: Int): List<GlobalRadioStation> {
        val pin = globePins.firstOrNull { it.countryCode.equals(countryCode, ignoreCase = true) } ?: return emptyList()
        val searchTxt = httpGetText("https://radio.garden/api/search?q=${enc(pin.countryName)}", 3200) ?: return emptyList()
        val hits = runCatching {
            JSONObject(searchTxt).optJSONObject("hits")?.optJSONArray("hits")
        }.getOrNull() ?: return emptyList()
        val out = mutableListOf<GlobalRadioStation>()
        for (i in 0 until hits.length()) {
            if (out.size >= maxItems) break
            val src = hits.optJSONObject(i)?.optJSONObject("_source") ?: continue
            if (src.optString("type") != "channel") continue
            val page = src.optJSONObject("page") ?: continue
            val urlPath = page.optString("url").trim()
            val chanId = urlPath.substringAfterLast("/", "").trim()
            val title = page.optString("title").trim()
            if (chanId.isBlank() || title.isBlank()) continue
            out.add(
                GlobalRadioStation(
                    id = "rg_$chanId",
                    name = title,
                    countryCode = countryCode,
                    countryName = page.optString("country").ifBlank { pin.countryName },
                    city = page.optString("place"),
                    streamUrl = "https://radio.garden/api/ara/content/listen/$chanId/channel.mp3",
                    tags = "Radio Garden",
                    bitrateKbps = 128,
                    latitude = pin.latDeg,
                    longitude = pin.lonDeg,
                    sourceProvider = "Radio Garden"
                )
            )
        }
        return out
    }

    private fun fetchIcecastDirectory(maxItems: Int): List<GlobalRadioStation> {
        val xml = httpGetText("https://dir.xiph.org/yp.xml", 3800) ?: return emptyList()
        val entryRe = Regex("""<entry>([\s\S]*?)</entry>""")
        val nameRe = Regex("""<server_name>(.*?)</server_name>""")
        val urlRe = Regex("""<listen_url>(.*?)</listen_url>""")
        val genreRe = Regex("""<genre>(.*?)</genre>""")
        val brRe = Regex("""<bitrate>(\d+)</bitrate>""")
        val out = mutableListOf<GlobalRadioStation>()
        for (m in entryRe.findAll(xml)) {
            if (out.size >= maxItems) break
            val block = m.groupValues[1]
            val stream = urlRe.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            val name = nameRe.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (stream.isBlank() || name.isBlank()) continue
            out.add(
                GlobalRadioStation(
                    id = "ice_${stream.hashCode()}",
                    name = name,
                    countryCode = "US",
                    countryName = "Worldwide",
                    streamUrl = stream,
                    tags = genreRe.find(block)?.groupValues?.getOrNull(1).orEmpty(),
                    bitrateKbps = brRe.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 128,
                    sourceProvider = "Icecast YP"
                )
            )
        }
        return out
    }

    private fun fetchRadioBrowserByCountry(countryCode: String, limit: Int): List<GlobalRadioStation> {
        val hosts = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info",
            "https://at1.api.radio-browser.info",
            "https://fi1.api.radio-browser.info",
            "https://fr1.api.radio-browser.info",
            "https://all.api.radio-browser.info"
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
