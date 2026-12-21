package com.example.orng.online

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.zip.GZIPInputStream

/**
 * Universal Live TV Multi-Stage Self-Healing Recovery Engine & On-Demand EPGShare01 XMLTV Engine.
 *
 * Implements:
 *  - Multi-hop HTTP/HTTPS redirect resolution for `.io` broadcast domains, cleartext HTTP,
 *    and extensionless IPTV endpoints
 *  - 5-Stage Silent Protocol & Demuxer Escalation Ladder:
 *      AUTO -> FORCE_HLS -> FORCE_DASH -> PROGRESSIVE_TS -> RTSP_FFMPEG
 *  - User-Agent & Referer Rotation (`#EXTVLCOPT` -> Desktop Chrome -> VLC -> Broadcaster Origin)
 *  - 30-Minute Offline Mirror Health Quarantine Cache (skipped automatically on CH+/CH- zapping)
 *  - Per-Channel Winning Playback Profile Persistence in SharedPreferences
 *  - Exhaustive Live TV Error Matrix Classification (Geo-Blocked 451, Auth 403/401, Timeout,
 *    BehindLiveWindow, Corrupt TS/HLS Discontinuity, Black-Screen Audio-Only, Decoder Fallback)
 *  - On-Demand Per-Country EPGShare01 XMLTV GZIP Guide Parser (`epg_ripper_{CC}1.xml.gz`)
 */
object BounzeBroadcastTvRecoveryEngine {

    private const val PREFS_NAME = "bounze_tv_winning_profiles_v1"
    private const val OFFLINE_QUARANTINE_MS = 30L * 60L * 1000L

    enum class TvDemuxerStrategy(val id: String, val tickerLabel: String) {
        AUTO("auto", "Connecting"),
        FORCE_HLS("hls", "Trying HLS"),
        FORCE_DASH("dash", "Trying DASH"),
        PROGRESSIVE_TS("ts", "Trying MPEG-TS"),
        RTSP_FFMPEG("ffmpeg", "Trying FFmpeg Demuxer"),
    }

    enum class TvRecoveryErrorKind(val badge: String, val userActionLabel: String) {
        TIMEOUT("Stream Timeout", "Try Lower Bitrate"),
        AUTH_403("Header Restricted", "Rotate Broadcaster Header"),
        GEO_BLOCKED_451("Geo-Restricted", "Try Next Mirror"),
        OFFLINE_404("Channel Offline", "Next Working Channel"),
        BEHIND_LIVE_WINDOW("Live Edge Drift", "Resync Live Edge"),
        HLS_DISCONTINUITY("Stream Stall", "Reload Manifest"),
        BLACK_SCREEN("Video Surface Stall", "Switch Software Decoder"),
        UNKNOWN("Playback Interrupted", "Retry Stream"),
    }

    data class TvHeaderProfile(
        val label: String,
        val userAgent: String,
        val referer: String = "",
    )

    data class TvWinningProfile(
        val channelKey: String,
        val resolvedUrl: String,
        val strategy: TvDemuxerStrategy,
        val userAgent: String,
        val referer: String,
        val preferSoftwareVideo: Boolean = false,
        val savedAtMs: Long = System.currentTimeMillis(),
    )

    data class TvRecoveryAttempt(
        val attemptIndex: Int,
        val resolvedUrl: String,
        val strategy: TvDemuxerStrategy,
        val headers: TvHeaderProfile,
        val preferSoftwareVideo: Boolean,
        val tickerStatus: String,
    )

    private val offlineQuarantineUntilMs = ConcurrentHashMap<String, Long>()

    fun isMirrorQuarantinedOffline(streamUrl: String): Boolean {
        val until = offlineQuarantineUntilMs[streamUrl] ?: return false
        if (System.currentTimeMillis() >= until) {
            offlineQuarantineUntilMs.remove(streamUrl)
            return false
        }
        return true
    }

    fun markMirrorOfflineFor30Min(streamUrl: String) {
        offlineQuarantineUntilMs[streamUrl] = System.currentTimeMillis() + OFFLINE_QUARANTINE_MS
    }

    fun clearOfflineQuarantine(streamUrl: String) {
        offlineQuarantineUntilMs.remove(streamUrl)
    }

    /**
     * Resolves multi-hop HTTP/HTTPS redirect chains (including `.io` live redirectors,
     * cleartext HTTP feeds, and extensionless IPTV routes) and detects true Content-Type
     * so ExoPlayer picks the exact demuxer on the first shot.
     */
    suspend fun resolveRedirectChainAndSniffStrategy(
        rawUrl: String,
        customUserAgent: String = "",
        customReferer: String = "",
    ): Pair<String, TvDemuxerStrategy> = withContext(Dispatchers.IO) {
        var current = rawUrl.trim()
        if (!current.startsWith("http://") && !current.startsWith("https://")) {
            val strat = if (current.startsWith("rtsp://", ignoreCase = true)) {
                TvDemuxerStrategy.RTSP_FFMPEG
            } else {
                TvDemuxerStrategy.AUTO
            }
            return@withContext current to strat
        }

        val ua = customUserAgent.ifBlank {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        }
        var contentType = ""
        runCatching {
            var hops = 0
            while (hops < 6) {
                val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    requestMethod = "HEAD"
                    connectTimeout = 4500
                    readTimeout = 4500
                    setRequestProperty("User-Agent", ua)
                    if (customReferer.isNotBlank()) setRequestProperty("Referer", customReferer)
                }
                var code = -1
                var loc: String? = null
                try {
                    code = conn.responseCode
                    contentType = conn.contentType.orEmpty().lowercase(Locale.US)
                    loc = conn.getHeaderField("Location")
                } finally {
                    conn.disconnect()
                }
                if (code in 300..399 && !loc.isNullOrBlank()) {
                    current = URL(URL(current), loc).toString()
                    hops++
                    continue
                }
                break
            }
        }

        val low = current.lowercase(Locale.US)
        val strategy = when {
            low.contains(".m3u8") || contentType.contains("mpegurl") || contentType.contains("vnd.apple") -> TvDemuxerStrategy.FORCE_HLS
            low.contains(".mpd") || contentType.contains("dash+xml") -> TvDemuxerStrategy.FORCE_DASH
            low.contains(".ts") || contentType.contains("mp2t") || contentType.contains("video/mpeg") -> TvDemuxerStrategy.PROGRESSIVE_TS
            low.endsWith(".io") || low.contains(".io/") -> TvDemuxerStrategy.FORCE_HLS
            else -> TvDemuxerStrategy.AUTO
        }
        current to strategy
    }

    /**
     * Builds the ordered silent escalation ladder for a broadcast channel before any error banner
     * is ever displayed to the user.
     */
    fun buildEscalationLadder(
        resolvedUrl: String,
        initialStrategy: TvDemuxerStrategy,
        channelUserAgent: String = "",
        channelReferer: String = "",
        alternateMirrorUrls: List<String> = emptyList(),
    ): List<TvRecoveryAttempt> {
        val originReferer = runCatching {
            val u = URL(resolvedUrl)
            "${u.protocol}://${u.host}/"
        }.getOrDefault("")

        val headers = listOfNotNull(
            if (channelUserAgent.isNotBlank() || channelReferer.isNotBlank()) {
                TvHeaderProfile("EXTVLCOPT", channelUserAgent.ifBlank { "VLC/3.0.20 LibVLC/3.0.20" }, channelReferer)
            } else null,
            TvHeaderProfile(
                "Desktop Chrome",
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                originReferer,
            ),
            TvHeaderProfile("VLC Broadcast", "VLC/3.0.20 LibVLC/3.0.20", originReferer),
            TvHeaderProfile("ExoPlayer Native", "BOUNZE/1.3.0 (Android TV)", ""),
        )

        val attempts = mutableListOf<TvRecoveryAttempt>()
        val orderedStrategies = listOf(
            initialStrategy,
            TvDemuxerStrategy.FORCE_HLS,
            TvDemuxerStrategy.FORCE_DASH,
            TvDemuxerStrategy.PROGRESSIVE_TS,
            TvDemuxerStrategy.RTSP_FFMPEG,
        ).distinct()

        var idx = 0
        // Pass 1: Demuxer escalation on primary URL
        orderedStrategies.forEach { strat ->
            attempts.add(
                TvRecoveryAttempt(
                    attemptIndex = idx++,
                    resolvedUrl = resolvedUrl,
                    strategy = strat,
                    headers = headers.first(),
                    preferSoftwareVideo = strat == TvDemuxerStrategy.RTSP_FFMPEG,
                    tickerStatus = strat.tickerLabel,
                ),
            )
        }
        // Pass 2: Header/UA/Referer rotation + Software FFmpeg Video Failover
        headers.drop(1).forEach { hdr ->
            attempts.add(
                TvRecoveryAttempt(
                    attemptIndex = idx++,
                    resolvedUrl = resolvedUrl,
                    strategy = TvDemuxerStrategy.FORCE_HLS,
                    headers = hdr,
                    preferSoftwareVideo = true,
                    tickerStatus = "Reconnecting (${hdr.label})",
                ),
            )
        }
        // Pass 3: Alternate CDN Mirrors (skipping any 30-min quarantined mirrors)
        alternateMirrorUrls
            .filter { it.isNotBlank() && it != resolvedUrl && !isMirrorQuarantinedOffline(it) }
            .forEachIndexed { mIdx, mirror ->
                attempts.add(
                    TvRecoveryAttempt(
                        attemptIndex = idx++,
                        resolvedUrl = mirror,
                        strategy = TvDemuxerStrategy.AUTO,
                        headers = headers.first(),
                        preferSoftwareVideo = false,
                        tickerStatus = "Switching mirror ${mIdx + 2}",
                    ),
                )
            }
        return attempts
    }

    fun classifyPlaybackError(httpCode: Int, message: String): TvRecoveryErrorKind {
        val m = message.lowercase(Locale.US)
        return when {
            httpCode == 451 || m.contains("geo") || m.contains("country") -> TvRecoveryErrorKind.GEO_BLOCKED_451
            httpCode == 401 || httpCode == 403 || m.contains("forbidden") -> TvRecoveryErrorKind.AUTH_403
            httpCode == 404 || httpCode == 410 || m.contains("unknownhost") -> TvRecoveryErrorKind.OFFLINE_404
            m.contains("behindlivewindow") -> TvRecoveryErrorKind.BEHIND_LIVE_WINDOW
            m.contains("timeout") || m.contains("timed out") -> TvRecoveryErrorKind.TIMEOUT
            m.contains("discontinuity") || m.contains("playliststuck") -> TvRecoveryErrorKind.HLS_DISCONTINUITY
            m.contains("mediacodec") || m.contains("decoder") -> TvRecoveryErrorKind.BLACK_SCREEN
            else -> TvRecoveryErrorKind.UNKNOWN
        }
    }

    fun saveWinningProfile(context: Context, profile: TvWinningProfile) {
        val json = JSONObject().apply {
            put("url", profile.resolvedUrl)
            put("strat", profile.strategy.id)
            put("ua", profile.userAgent)
            put("ref", profile.referer)
            put("sw", profile.preferSoftwareVideo)
            put("ts", profile.savedAtMs)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(profile.channelKey, json.toString())
            .apply()
    }

    fun loadWinningProfile(context: Context, channelKey: String): TvWinningProfile? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(channelKey, null) ?: return null
        return runCatching {
            val jo = JSONObject(raw)
            val strat = TvDemuxerStrategy.values().firstOrNull { it.id == jo.optString("strat") } ?: TvDemuxerStrategy.AUTO
            TvWinningProfile(
                channelKey = channelKey,
                resolvedUrl = jo.optString("url"),
                strategy = strat,
                userAgent = jo.optString("ua"),
                referer = jo.optString("ref"),
                preferSoftwareVideo = jo.optBoolean("sw", false),
                savedAtMs = jo.optLong("ts", 0L),
            )
        }.getOrNull()
    }

    // =========================================================================
    // ON-DEMAND PER-COUNTRY EPGSHARE01 XMLTV GZIP GUIDE FETCHER
    // =========================================================================

    data class EpgProgramEntry(
        val channelId: String,
        val title: String,
        val startUtcRaw: String,
        val stopUtcRaw: String,
        val description: String,
    )

    private val epgCountryCache = ConcurrentHashMap<String, List<EpgProgramEntry>>()

    /**
     * Fetches on-demand per-country EPGShare01 XMLTV GZIP (`epg_ripper_{CC}1.xml.gz`)
     * without downloading 200 MB all-country dumps.
     */
    suspend fun fetchPerCountryEpgShare01Guide(countryCode2: String, limitEntries: Int = 250): List<EpgProgramEntry> =
        withContext(Dispatchers.IO) {
            val cc = countryCode2.trim().uppercase(Locale.US).take(2)
            if (cc.length != 2) return@withContext emptyList()
            epgCountryCache[cc]?.let { return@withContext it }

            val url = "https://epgshare01.online/epgshare01/epg_ripper_${cc}1.xml.gz"
            val parsed = runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 6000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", BounzeUltimateMusicAndLyricsProvidersHub.BOUNZE_USER_AGENT)
                }
                try {
                    if (conn.responseCode !in 200..299) return@runCatching emptyList()
                    val xml = GZIPInputStream(conn.inputStream).bufferedReader().use { reader ->
                        val sb = StringBuilder()
                        val buf = CharArray(8192)
                        var total = 0
                        while (total < 1_500_000) {
                            val n = reader.read(buf)
                            if (n <= 0) break
                            sb.append(buf, 0, n)
                            total += n
                        }
                        sb.toString()
                    }
                    parseXmltvProgrammes(xml, limitEntries)
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(emptyList())

            if (parsed.isNotEmpty()) epgCountryCache[cc] = parsed
            parsed
        }

    private fun parseXmltvProgrammes(xml: String, limit: Int): List<EpgProgramEntry> {
        val out = ArrayList<EpgProgramEntry>(minOf(limit, 128))
        val progRx = Regex("""<programme\s+start="([^"]+)"\s+stop="([^"]+)"\s+channel="([^"]+)"[^>]*>(.*?)</programme>""", RegexOption.DOT_MATCHES_ALL)
        val titleRx = Regex("""<title[^>]*>(.*?)</title>""")
        val descRx = Regex("""<desc[^>]*>(.*?)</desc>""")
        for (m in progRx.findAll(xml)) {
            if (out.size >= limit) break
            val inner = m.groupValues[4]
            val title = titleRx.find(inner)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")?.trim().orEmpty()
            if (title.isBlank()) continue
            val desc = descRx.find(inner)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")?.trim().orEmpty()
            out.add(
                EpgProgramEntry(
                    channelId = m.groupValues[3],
                    title = title,
                    startUtcRaw = m.groupValues[1],
                    stopUtcRaw = m.groupValues[2],
                    description = desc,
                ),
            )
        }
        return out
    }
}
