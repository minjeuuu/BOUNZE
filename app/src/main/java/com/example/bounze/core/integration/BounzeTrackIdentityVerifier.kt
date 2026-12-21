package com.example.bounze.core.integration

import kotlin.math.abs

enum class StreamMediaType {
    OFFICIAL_AUDIO_ATV,
    OFFICIAL_MUSIC_VIDEO_OMV,
    OFFICIAL_PERFORMANCE_VIDEO,
    OFFICIAL_VISUALIZER,
    UNOFFICIAL_OR_LIVE_UGC
}

enum class ReleaseEditionType {
    SINGLE,
    EP,
    STUDIO_ALBUM,
    DELUXE_EDITION,
    COMPILATION,
    LIVE_OR_BROADCAST,
    UNRELEASED_DEMO
}

data class TrackIdentityRequest(
    val title: String,
    val artist: String,
    val artistAliases: Set<String> = emptySet(),
    val albumTitle: String? = null,
    val chosenCoverUrl: String? = null,
    val chosenEdition: ReleaseEditionType = ReleaseEditionType.STUDIO_ALBUM,
    val expectedDurationMs: Long? = null,
    val isrc: String? = null,
    val mbid: String? = null,
    val requestedMediaType: StreamMediaType = StreamMediaType.OFFICIAL_AUDIO_ATV
)

data class TrackMatchCandidate(
    val id: String,
    val title: String,
    val artist: String,
    val albumTitle: String? = null,
    val coverUrl: String? = null,
    val edition: ReleaseEditionType = ReleaseEditionType.STUDIO_ALBUM,
    val durationMs: Long? = null,
    val isrc: String? = null,
    val mbid: String? = null,
    val mediaType: StreamMediaType = StreamMediaType.OFFICIAL_AUDIO_ATV,
    val originalFirstReleaseYear: Int? = null,
    val providerName: String = ""
)

data class TrackMatchDecision(
    val candidate: TrackMatchCandidate,
    val confidencePercent: Int,
    val accepted: Boolean,
    val resolvedCoverUrl: String?,
    val rejectionReason: String? = null
)

data class ReleaseChronologyEntry(
    val title: String,
    val originalFirstReleaseDateIso: String,
    val platformReReleaseDateIso: String? = null
)

object BounzeTrackIdentityVerifier {

    private val versionMarkers = setOf(
        "acoustic", "instrumental", "live", "remix", "sped", "slowed", "nightcore", "karaoke", "demo"
    )

    private val splitNonWord = Regex("""[^\p{L}\p{N}]+""")

    fun tokenizeNormalized(raw: String): List<String> {
        val clean = BounzeLyricsSanitizerAndDecoders.normalizeQueryText(raw).lowercase()
        return clean.split(splitNonWord).filter { it.isNotBlank() }
    }

    fun verifyCandidate(request: TrackIdentityRequest, candidate: TrackMatchCandidate): TrackMatchDecision {
        if (request.requestedMediaType == StreamMediaType.OFFICIAL_AUDIO_ATV &&
            candidate.mediaType != StreamMediaType.OFFICIAL_AUDIO_ATV
        ) {
            return TrackMatchDecision(candidate, 0, false, request.chosenCoverUrl, "Media type mismatch")
        }

        if (!request.isrc.isNullOrBlank() && !candidate.isrc.isNullOrBlank() &&
            request.isrc.equals(candidate.isrc, ignoreCase = true)
        ) {
            val cover = resolveLockedCoverUrl(request, candidate)
            return TrackMatchDecision(candidate, 100, true, cover)
        }

        if (!request.mbid.isNullOrBlank() && !candidate.mbid.isNullOrBlank() &&
            request.mbid.equals(candidate.mbid, ignoreCase = true)
        ) {
            val cover = resolveLockedCoverUrl(request, candidate)
            return TrackMatchDecision(candidate, 99, true, cover)
        }

        val reqTokens = tokenizeNormalized(request.title)
        val candTokens = tokenizeNormalized(candidate.title)
        if (reqTokens.isEmpty() || candTokens.isEmpty()) {
            return TrackMatchDecision(candidate, 0, false, request.chosenCoverUrl, "Empty title tokens")
        }

        if (reqTokens.size != candTokens.size) {
            val reqSet = reqTokens.toSet()
            val candSet = candTokens.toSet()
            val extraTokens = (candSet - reqSet) + (reqSet - candSet)
            if (extraTokens.isNotEmpty()) {
                return TrackMatchDecision(candidate, 25, false, request.chosenCoverUrl, "Token collision blocked")
            }
        }

        if (reqTokens != candTokens) {
            return TrackMatchDecision(candidate, 30, false, request.chosenCoverUrl, "Exact title token mismatch")
        }

        val reqVersionWords = request.title.lowercase().split(splitNonWord).filter { it in versionMarkers }.toSet()
        val candVersionWords = candidate.title.lowercase().split(splitNonWord).filter { it in versionMarkers }.toSet()
        if (reqVersionWords != candVersionWords) {
            return TrackMatchDecision(candidate, 20, false, request.chosenCoverUrl, "Version integrity mismatch")
        }

        val allowedArtists = (request.artistAliases + request.artist)
            .map { tokenizeNormalized(it).joinToString(" ") }
            .filter { it.isNotBlank() }
            .toSet()
        val candArtistNorm = tokenizeNormalized(candidate.artist).joinToString(" ")
        val artistMatches = allowedArtists.any { known ->
            candArtistNorm == known || candArtistNorm.contains(known) || known.contains(candArtistNorm)
        }
        if (!artistMatches) {
            return TrackMatchDecision(candidate, 15, false, request.chosenCoverUrl, "Artist verification failed")
        }

        var score = 88
        if (request.expectedDurationMs != null && candidate.durationMs != null) {
            val deltaMs = abs(request.expectedDurationMs - candidate.durationMs)
            if (deltaMs > 3000L) {
                return TrackMatchDecision(candidate, 35, false, request.chosenCoverUrl, "Duration tolerance exceeded")
            }
            score = if (deltaMs <= 1000L) 98 else 93
        }

        val lockedCover = resolveLockedCoverUrl(request, candidate)
        return TrackMatchDecision(candidate, score, true, lockedCover)
    }

    fun resolveLockedCoverUrl(request: TrackIdentityRequest, candidate: TrackMatchCandidate): String? {
        if (!request.chosenCoverUrl.isNullOrBlank()) {
            return BounzeProviderCatalog.upgradeArtworkUrl(request.chosenCoverUrl)
        }
        if (request.chosenEdition != ReleaseEditionType.COMPILATION && candidate.edition == ReleaseEditionType.COMPILATION) {
            return null
        }
        return candidate.coverUrl?.let { BounzeProviderCatalog.upgradeArtworkUrl(it) }
    }

    fun sortDiscographyNewestToOldest(entries: List<ReleaseChronologyEntry>): List<ReleaseChronologyEntry> =
        entries.sortedByDescending { it.originalFirstReleaseDateIso }

    fun selectRegionalRecoveryStack(artist: String, title: String, script: DetectedScript): List<String> {
        val combined = "$artist $title".lowercase()
        return when {
            combined.contains("jesc") || combined.contains("eurovision") || combined.contains("tu primo grande amore") ->
                listOf("discogs", "eurovisionworld", "fourlyrics", "diggiloo", "lyricstranslate", "fandom_jesc", "wayback_cdx", "musicbrainz")
            combined.contains("r1se") || script == DetectedScript.CHINESE_SIMPLIFIED_CN || script == DetectedScript.CHINESE_TRADITIONAL_TW ->
                listOf("qq_music", "kugou", "kuwo", "netease", "migu", "fandom_cpop", "namuwiki_moegirl", "douban_music", "bilibili_subtitles")
            combined.contains("naniwa danshi") || combined.contains("hikaru genji") || script == DetectedScript.JAPANESE ->
                listOf("petitlyrics", "utaten_utanet", "lyrical_nonsense", "itunes_artwork", "netease", "qq_music", "discogs", "musicbrainz")
            script == DetectedScript.KOREAN_HANGUL ->
                listOf("melon_genie_flo", "bugs_music", "alsong", "color_coded_lyrics", "fandom_kpop", "netease", "namuwiki_moegirl")
            else ->
                listOf("musicbrainz", "discogs", "genius", "internet_archive", "wayback_cdx", "google_sheets_tracker")
        }
    }
}
