package com.example.bounze.core.integration

import java.util.concurrent.ConcurrentHashMap

enum class TvProtocolMode {
    AUTO,
    FORCE_HLS,
    FORCE_DASH,
    FORCE_PROGRESSIVE,
    FORCE_RTSP_FFMPEG
}

enum class TvHeaderProfile {
    PLAYLIST_OPT,
    DESKTOP_CHROME,
    VLC_PLAYER,
    BROADCASTER_ORIGIN
}

enum class TvErrorKind {
    TIMEOUT,
    HTTP_403_401,
    HTTP_451_GEO_BLOCKED,
    HTTP_404_410_DNS,
    BEHIND_LIVE_WINDOW,
    HLS_DISCONTINUITY,
    DECODER_INIT_ERROR,
    AUDIO_ONLY_BLACK_SCREEN,
    UNKNOWN
}

data class TvChannelWorkingProfile(
    val channelId: String,
    val protocolMode: TvProtocolMode = TvProtocolMode.AUTO,
    val headerProfile: TvHeaderProfile = TvHeaderProfile.PLAYLIST_OPT,
    val forceHttp11: Boolean = false,
    val forceIpv4: Boolean = false,
    val relaxedTls: Boolean = false,
    val useSoftwareFfmpegDecoder: Boolean = false,
    val useTextureView: Boolean = false,
    val activeMirrorIndex: Int = 0
)

data class TvRecoveryAction(
    val nextProfile: TvChannelWorkingProfile,
    val statusTicker: String,
    val shouldSeekLiveEdge: Boolean = false,
    val exhaustedAllSteps: Boolean = false,
    val userErrorMessage: String? = null
)

object BounzeLiveTvRecoveryEngine {

    private const val OFFLINE_CACHE_TTL_MS = 30L * 60L * 1000L
    private val winningProfiles = ConcurrentHashMap<String, TvChannelWorkingProfile>()
    private val offlineHealthCache = ConcurrentHashMap<String, Long>()

    fun getInitialProfile(channelId: String): TvChannelWorkingProfile =
        winningProfiles[channelId] ?: TvChannelWorkingProfile(channelId = channelId)

    fun recordWinningProfile(profile: TvChannelWorkingProfile) {
        winningProfiles[profile.channelId] = profile
        offlineHealthCache.remove(profile.channelId)
    }

    fun markTemporarilyOffline(channelId: String, nowMs: Long = System.currentTimeMillis()) {
        offlineHealthCache[channelId] = nowMs + OFFLINE_CACHE_TTL_MS
    }

    fun isFlaggedOffline(channelId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = offlineHealthCache[channelId] ?: return false
        if (nowMs >= until) {
            offlineHealthCache.remove(channelId)
            return false
        }
        return true
    }

    fun classifyHttpStatus(statusCode: Int): TvErrorKind = when (statusCode) {
        401, 403 -> TvErrorKind.HTTP_403_401
        451 -> TvErrorKind.HTTP_451_GEO_BLOCKED
        404, 410 -> TvErrorKind.HTTP_404_410_DNS
        408, 504 -> TvErrorKind.TIMEOUT
        else -> TvErrorKind.UNKNOWN
    }

    fun nextRecoveryStep(
        current: TvChannelWorkingProfile,
        errorKind: TvErrorKind,
        totalMirrors: Int,
        attemptIndex: Int
    ): TvRecoveryAction {
        if (errorKind == TvErrorKind.BEHIND_LIVE_WINDOW) {
            return TvRecoveryAction(current, "Syncing live edge", shouldSeekLiveEdge = true)
        }
        if (errorKind == TvErrorKind.DECODER_INIT_ERROR && !current.useSoftwareFfmpegDecoder) {
            return TvRecoveryAction(current.copy(useSoftwareFfmpegDecoder = true), "Switching to software decoder")
        }
        if (errorKind == TvErrorKind.AUDIO_ONLY_BLACK_SCREEN) {
            if (!current.useTextureView) {
                return TvRecoveryAction(current.copy(useTextureView = true), "Switching video surface")
            }
            if (!current.useSoftwareFfmpegDecoder) {
                return TvRecoveryAction(current.copy(useSoftwareFfmpegDecoder = true), "Switching to software video")
            }
        }
        if (errorKind == TvErrorKind.HTTP_403_401) {
            val nextHeader = when (current.headerProfile) {
                TvHeaderProfile.PLAYLIST_OPT -> TvHeaderProfile.DESKTOP_CHROME
                TvHeaderProfile.DESKTOP_CHROME -> TvHeaderProfile.VLC_PLAYER
                TvHeaderProfile.VLC_PLAYER -> TvHeaderProfile.BROADCASTER_ORIGIN
                TvHeaderProfile.BROADCASTER_ORIGIN -> null
            }
            if (nextHeader != null) {
                return TvRecoveryAction(current.copy(headerProfile = nextHeader), "Reconnecting")
            }
        }
        if (errorKind == TvErrorKind.HTTP_451_GEO_BLOCKED) {
            if (current.activeMirrorIndex + 1 < totalMirrors) {
                return TvRecoveryAction(
                    current.copy(activeMirrorIndex = current.activeMirrorIndex + 1),
                    "Switching mirror"
                )
            }
            return TvRecoveryAction(
                current,
                "Geo-Restricted",
                exhaustedAllSteps = true,
                userErrorMessage = "Stream is geo-restricted. Try Next Mirror or Next Channel."
            )
        }

        val nextProto = when (current.protocolMode) {
            TvProtocolMode.AUTO -> TvProtocolMode.FORCE_HLS
            TvProtocolMode.FORCE_HLS -> TvProtocolMode.FORCE_DASH
            TvProtocolMode.FORCE_DASH -> TvProtocolMode.FORCE_PROGRESSIVE
            TvProtocolMode.FORCE_PROGRESSIVE -> TvProtocolMode.FORCE_RTSP_FFMPEG
            TvProtocolMode.FORCE_RTSP_FFMPEG -> null
        }
        if (nextProto != null && attemptIndex < 4) {
            val ticker = if (nextProto == TvProtocolMode.FORCE_HLS) "Trying HLS" else "Reconnecting"
            return TvRecoveryAction(current.copy(protocolMode = nextProto), ticker)
        }

        if (!current.forceHttp11 || !current.forceIpv4) {
            return TvRecoveryAction(
                current.copy(forceHttp11 = true, forceIpv4 = true),
                "Reconnecting over HTTP/1.1"
            )
        }

        if (current.activeMirrorIndex + 1 < totalMirrors) {
            return TvRecoveryAction(
                TvChannelWorkingProfile(
                    channelId = current.channelId,
                    activeMirrorIndex = current.activeMirrorIndex + 1
                ),
                "Switching mirror"
            )
        }

        markTemporarilyOffline(current.channelId)
        val msg = when (errorKind) {
            TvErrorKind.TIMEOUT -> "Stream timed out. Tap Reload."
            TvErrorKind.HTTP_404_410_DNS -> "Broadcast offline. Tap Next Channel."
            else -> "Unable to play stream. Tap Reload or Switch Mirror."
        }
        return TvRecoveryAction(current, "Offline", exhaustedAllSteps = true, userErrorMessage = msg)
    }

    fun headerMapFor(profile: TvHeaderProfile, customUserAgent: String? = null, customReferer: String? = null): Map<String, String> =
        when (profile) {
            TvHeaderProfile.PLAYLIST_OPT -> buildMap {
                put("User-Agent", customUserAgent ?: "Bounze/1.1.0 (Android)")
                if (!customReferer.isNullOrBlank()) put("Referer", customReferer)
            }
            TvHeaderProfile.DESKTOP_CHROME -> mapOf(
                "User-Agent" to "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
            )
            TvHeaderProfile.VLC_PLAYER -> mapOf(
                "User-Agent" to "VLC/3.0.21 LibVLC/3.0.21"
            )
            TvHeaderProfile.BROADCASTER_ORIGIN -> buildMap {
                put("User-Agent", "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Mobile Safari/537.36")
                if (!customReferer.isNullOrBlank()) {
                    put("Referer", customReferer)
                    put("Origin", customReferer.trimEnd('/'))
                }
            }
        }
}
