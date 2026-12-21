package com.example.orng.online

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Reconciles partial YouTube Music album browse results against official iTunes/Apple Music
 * album tracklists (US/KR/JP storefronts) and MusicBrainz physical CD releases so:
 * 1. Albums never display incomplete tracklists when YouTube drops regional tracks.
 * 2. Physical CD-Only bonus & hidden tracks (e.g. SEVENTEEN CD-only tracks) are surfaced
 *    with a dedicated `CD ONLY` badge and play seamlessly via BOUNZE's multi-source resolver.
 */
object BounzeAlbumTracklistCompleter {

    private const val MB_UA = "BOUNZE/1.1.0 (https://github.com/minjeuuu/BOUNZE)"
    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private data class CanonicalTrack(
        val title: String,
        val artist: String,
        val durationSec: Long,
        val discNumber: Int,
        val trackNumber: Int,
        val artworkUrl: String = "",
        val sourceKey: String = ""
    )

    private data class MbTracklists(
        val digitalTracks: List<CanonicalTrack> = emptyList(),
        val cdTracks: List<CanonicalTrack> = emptyList(),
        val releaseId: String = ""
    )

    private val completedCache = ConcurrentHashMap<String, List<YtMusicItem>>()

    fun isCdOnlyTrack(item: YtMusicItem): Boolean {
        val vid = item.videoId.lowercase(Locale.US)
        val ttl = item.title.lowercase(Locale.US)
        return vid.startsWith("search_cdonly_") ||
            ttl.contains("cd only") ||
            ttl.contains("cd-only") ||
            ttl.contains("cd ver")
    }

    fun cleanTitleForDisplay(rawTitle: String): String {
        return rawTitle
            .replace(Regex("""\s*[\(\[]\s*cd[\s-]*only(?:\s+track)?\s*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
    }

    fun stripWikipediaAndWikiCrud(raw: String): String {
        if (raw.isBlank()) return ""
        val cleaned = raw
            .replace(
                Regex(
                    """(?is)(?:\r?\n|\s)*(?:from\s+wikipedia\b|retrieved\s+from\b|recovered\s+from\b|archival\s+edition\s+recovered\b|archival\s+tracklist\s+recovered\b|regional\s+storefront\s+edition\b|official\s+single\s*/\s*ost\s+release\s+recovered\b|description\s+provided\s+by\s+wikipedia\b|source\s*:\s*wikipedia\b|under\s+creative\s+commons\b|creative\s+commons\s+attribution\b|cc-by-sa\b|provided\s+to\s+youtube\s+by\b|auto-generated\s+by\s+youtube\b|read\s+more\s+on\s+last\.fm\b).*$"""
                ),
                ""
            )
            .replace(Regex("""\(\s*https?://[^\s)]+\s*\)"""), "")
            .replace(Regex("""\[\d+]"""), "")
            .replace(Regex("""\[citation needed]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()
        return cleaned
    }

    suspend fun completeTracklistWithCdOnly(
        album: YtAlbumItem,
        existingTracks: List<YtMusicItem>,
        isVerifiedBrowseSource: Boolean = false
    ): List<YtMusicItem> = withContext(Dispatchers.IO) {
        val artist = album.artist.replace(" - Topic", "", ignoreCase = true).trim()
        val title = album.title.trim()
        if (title.isBlank()) return@withContext existingTracks

        val cacheKey = "v3|${artist.lowercase(Locale.US)}|${title.lowercase(Locale.US)}|${existingTracks.size}|$isVerifiedBrowseSource"
        completedCache[cacheKey]?.let { return@withContext it }

        val result = withTimeoutOrNull(4_500L) {
            coroutineScope {
                val itunesDef = async { runCatching { fetchItunesAlbumTracks(artist, title) }.getOrDefault(emptyList()) }
                val mbDef = async { runCatching { fetchMusicBrainzAlbumTracks(artist, title) }.getOrDefault(MbTracklists()) }

                val itunesTracks = itunesDef.await()
                val mbData = mbDef.await()

                mergeCanonicalAndCdOnly(
                    album = album,
                    artist = artist,
                    existing = existingTracks,
                    itunesTracks = itunesTracks,
                    mbData = mbData,
                    isVerifiedBrowseSource = isVerifiedBrowseSource
                )
            }
        } ?: existingTracks

        if (completedCache.size > 96) completedCache.clear()
        completedCache[cacheKey] = result
        result
    }

    private fun mergeCanonicalAndCdOnly(
        album: YtAlbumItem,
        artist: String,
        existing: List<YtMusicItem>,
        itunesTracks: List<CanonicalTrack>,
        mbData: MbTracklists,
        isVerifiedBrowseSource: Boolean
    ): List<YtMusicItem> {
        val fallbackArt = album.thumbnailUrl
        val usedExisting = BooleanArray(existing.size)

        fun findMatchingExisting(canonTitle: String): YtMusicItem? {
            val cExact = normExactWithQualifiers(canonTitle)
            val cLoose = normLoose(canonTitle)
            if (cLoose.isBlank()) return null

            // Pass 1: exact normalized match (preserves version tags like Korean ver. vs original)
            for (i in existing.indices) {
                if (usedExisting[i]) continue
                if (normExactWithQualifiers(existing[i].title) == cExact) {
                    usedExisting[i] = true
                    return existing[i]
                }
            }
            // Pass 2: loose title match if version qualifiers don't conflict
            for (i in existing.indices) {
                if (usedExisting[i]) continue
                val eLoose = normLoose(existing[i].title)
                if (eLoose == cLoose && versionSignature(existing[i].title) == versionSignature(canonTitle)) {
                    usedExisting[i] = true
                    return existing[i]
                }
            }
            // Pass 3: substring match for minor subtitle differences
            for (i in existing.indices) {
                if (usedExisting[i]) continue
                val eLoose = normLoose(existing[i].title)
                if (eLoose.length >= 4 && cLoose.length >= 4 &&
                    (eLoose.contains(cLoose) || cLoose.contains(eLoose)) &&
                    versionSignature(existing[i].title) == versionSignature(canonTitle)
                ) {
                    usedExisting[i] = true
                    return existing[i]
                }
            }
            return null
        }

        // Choose canonical digital tracklist: prefer iTunes when it has more tracks or cleanly validates existing tracks
        val canonicalDigital: List<CanonicalTrack> = when {
            itunesTracks.isNotEmpty() && (!isVerifiedBrowseSource || 
                existing.isEmpty() ||
                    itunesTracks.size > existing.size ||
                    overlapRatio(existing.map { it.title }, itunesTracks.map { it.title }) >= 0.45f
                ) -> itunesTracks
            mbData.digitalTracks.size > existing.size &&
                (existing.isEmpty() || overlapRatio(existing.map { it.title }, mbData.digitalTracks.map { it.title }) >= 0.45f) -> mbData.digitalTracks
            mbData.cdTracks.size > existing.size &&
                (existing.isEmpty() || overlapRatio(existing.map { it.title }, mbData.cdTracks.map { it.title }) >= 0.45f) -> mbData.cdTracks
            else -> emptyList()
        }

        val merged = mutableListOf<YtMusicItem>()
        val seenTitleKeys = mutableSetOf<String>()

        if (canonicalDigital.isNotEmpty()) {
            canonicalDigital.forEachIndexed { idx, ct ->
                val matched = findMatchingExisting(ct.title)
                val item = if (matched != null) {
                    matched.copy(
                        album = album.title,
                        durationSec = if (matched.durationSec > 0L) matched.durationSec else ct.durationSec,
                        thumbnailUrl = matched.thumbnailUrl.ifBlank { ct.artworkUrl.ifBlank { fallbackArt } },
                        isVideo = false
                    )
                } else {
                    val isExplicitCd = ct.title.contains("cd only", true) || ct.title.contains("cd-only", true)
                    val prefix = if (isExplicitCd) "search_cdonly_" else "search_alb_"
                    YtMusicItem(
                        videoId = "$prefix${ct.sourceKey.ifBlank { album.title.hashCode().toString() }}_$idx",
                        title = cleanTitleForDisplay(ct.title),
                        artist = ct.artist.ifBlank { artist },
                        album = album.title,
                        durationSec = ct.durationSec,
                        thumbnailUrl = ct.artworkUrl.ifBlank { fallbackArt },
                        isVideo = false
                    )
                }
                val tk = "${normLoose(item.title)}|${versionSignature(item.title)}"
                if (seenTitleKeys.add(tk)) {
                    merged.add(item)
                }
            }
            // Only keep extra existing tracks when they came from an authentic YouTube/Deezer album page (never loose song search fallback!)
            if (isVerifiedBrowseSource) {
                for (i in existing.indices) {
                    if (usedExisting[i]) continue
                    val ex = existing[i]
                    val tk = "${normLoose(ex.title)}|${versionSignature(ex.title)}"
                    if (seenTitleKeys.add(tk)) {
                        merged.add(ex.copy(album = album.title, isVideo = false))
                    }
                }
            }
        } else {
            existing.forEach { ex ->
                val tk = "${normLoose(ex.title)}|${versionSignature(ex.title)}"
                if (seenTitleKeys.add(tk)) {
                    merged.add(ex.copy(album = album.title, isVideo = false))
                }
            }
        }

        // Append physical CD-Only bonus & hidden tracks from MusicBrainz CD media
        if (mbData.cdTracks.isNotEmpty() && merged.isNotEmpty()) {
            val cdOverlap = overlapRatio(merged.map { it.title }, mbData.cdTracks.map { it.title })
            if (cdOverlap >= 0.35f) {
                val digitalTitleSet = (
                    merged.map { "${normLoose(it.title)}|${versionSignature(it.title)}" } +
                        itunesTracks.map { "${normLoose(it.title)}|${versionSignature(it.title)}" } +
                        mbData.digitalTracks.map { "${normLoose(it.title)}|${versionSignature(it.title)}" }
                    ).toSet()

                var cdAdded = 0
                mbData.cdTracks.forEachIndexed { idx, cdTr ->
                    if (cdAdded >= 6) return@forEachIndexed
                    val rawLow = cdTr.title.lowercase(Locale.US)
                    // Skip non-music CD talk/commentary/video tracks
                    if (rawLow.contains("voice message") || rawLow.contains("commentary") ||
                        rawLow.contains("making film") || rawLow.contains("teaser") ||
                        rawLow.contains("music video") || rawLow.contains("off vocal") ||
                        rawLow.contains("karaoke")
                    ) return@forEachIndexed

                    val key = "${normLoose(cdTr.title)}|${versionSignature(cdTr.title)}"
                    val looseOnly = normLoose(cdTr.title)
                    val alreadyPresent = key in digitalTitleSet ||
                        merged.any { normLoose(it.title) == looseOnly && versionSignature(it.title) == versionSignature(cdTr.title) }

                    if (!alreadyPresent && looseOnly.length >= 2) {
                        merged.add(
                            YtMusicItem(
                                videoId = "search_cdonly_${mbData.releaseId.ifBlank { album.title.hashCode().toString() }}_$idx",
                                title = cleanTitleForDisplay(cdTr.title),
                                artist = cdTr.artist.ifBlank { artist },
                                album = album.title,
                                durationSec = cdTr.durationSec,
                                thumbnailUrl = fallbackArt,
                                isVideo = false
                            )
                        )
                        seenTitleKeys.add(key)
                        cdAdded++
                    }
                }
            }
        }

        return merged
    }

    private fun fetchItunesAlbumTracks(artist: String, albumTitle: String): List<CanonicalTrack> {
        val cleanAlb = stripAlbumDecorators(albumTitle)
        val normAlb = normLoose(cleanAlb)
        val normArt = normLoose(artist)
        if (normAlb.isBlank()) return emptyList()

        // Try US storefront first, then KR and JP for regional K-pop/J-pop releases
        val storefronts = listOf("US", "JP", "KR", "GB")
        for (country in storefronts) {
            val term = enc("$artist $cleanAlb".trim())
            val searchBody = httpGet("https://itunes.apple.com/search?term=$term&entity=album&country=$country&limit=10", BROWSER_UA)
                ?: continue
            val results = runCatching { JSONObject(searchBody).optJSONArray("results") }.getOrNull() ?: continue

            var bestCollectionId = 0L
            var bestScore = -1
            var bestArt = ""

            for (i in 0 until results.length()) {
                val r = results.optJSONObject(i) ?: continue
                val colId = r.optLong("collectionId", 0L)
                if (colId <= 0L) continue
                val colName = stripAlbumDecorators(r.optString("collectionName"))
                val colArtist = r.optString("artistName")
                val trackCnt = r.optInt("trackCount", 0)
                if (trackCnt <= 0) continue

                val nCol = normLoose(colName)
                val nArt = normLoose(colArtist)
                val albMatch = when {
                    nCol == normAlb -> 120
                    nCol.contains(normAlb) || normAlb.contains(nCol) -> 80
                    else -> 0
                }
                if (albMatch == 0) continue

                val artMatch = when {
                    normArt.isBlank() -> 40
                    nArt == normArt -> 120
                    nArt.contains(normArt) || normArt.contains(nArt) -> 85
                    else -> -100
                }
                if (artMatch < 0) continue

                val score = albMatch + artMatch + trackCnt.coerceAtMost(30)
                if (score > bestScore) {
                    bestScore = score
                    bestCollectionId = colId
                    bestArt = r.optString("artworkUrl100").replace(Regex("""/\d+x\d+[^/]*$"""), "/1400x1400bb.jpg")
                }
            }

            if (bestCollectionId > 0L) {
                val lookupBody = httpGet(
                    "https://itunes.apple.com/lookup?id=$bestCollectionId&entity=song&country=$country&limit=200",
                    BROWSER_UA
                ) ?: continue
                val lArr = runCatching { JSONObject(lookupBody).optJSONArray("results") }.getOrNull() ?: continue
                val out = mutableListOf<CanonicalTrack>()
                for (i in 0 until lArr.length()) {
                    val t = lArr.optJSONObject(i) ?: continue
                    if (!t.optString("wrapperType").equals("track", ignoreCase = true)) continue
                    val kind = t.optString("kind")
                    if (kind.isNotBlank() && !kind.equals("song", ignoreCase = true)) continue
                    val tName = t.optString("trackName").trim()
                    if (tName.isBlank()) continue
                    val tArt = t.optString("artistName").trim().ifBlank { artist }
                    val durSec = (t.optLong("trackTimeMillis", 0L) / 1000L).coerceAtLeast(0L)
                    val disc = t.optInt("discNumber", 1).coerceAtLeast(1)
                    val num = t.optInt("trackNumber", out.size + 1).coerceAtLeast(1)
                    val img = t.optString("artworkUrl100").replace(Regex("""/\d+x\d+[^/]*$"""), "/1400x1400bb.jpg").ifBlank { bestArt }
                    out.add(CanonicalTrack(tName, tArt, durSec, disc, num, img, bestCollectionId.toString()))
                }
                if (out.isNotEmpty()) {
                    return out.sortedWith(compareBy<CanonicalTrack> { it.discNumber }.thenBy { it.trackNumber })
                }
            }
        }
        return emptyList()
    }

    private fun fetchMusicBrainzAlbumTracks(artist: String, albumTitle: String): MbTracklists {
        val cleanAlb = stripAlbumDecorators(albumTitle)
        val normAlb = normLoose(cleanAlb)
        val normArt = normLoose(artist)
        if (normAlb.isBlank()) return MbTracklists()

        val q = if (artist.isNotBlank()) "releasegroup:\"$cleanAlb\" AND artist:\"$artist\"" else "releasegroup:\"$cleanAlb\""
        val rgBody = httpGet("https://musicbrainz.org/ws/2/release-group/?query=${enc(q)}&limit=5&fmt=json", MB_UA)
            ?: return MbTracklists()
        val rgs = runCatching { JSONObject(rgBody).optJSONArray("release-groups") }.getOrNull() ?: return MbTracklists()

        var bestRgId = ""
        for (i in 0 until rgs.length()) {
            val rg = rgs.optJSONObject(i) ?: continue
            val rgTitle = normLoose(stripAlbumDecorators(rg.optString("title")))
            val acArr = rg.optJSONArray("artist-credit")
            val rgArtist = if (acArr != null && acArr.length() > 0) {
                (0 until acArr.length()).mapNotNull { acArr.optJSONObject(it)?.optString("name") }.joinToString(" ")
            } else ""
            val nRgArt = normLoose(rgArtist)
            val titleOk = rgTitle == normAlb || rgTitle.contains(normAlb) || normAlb.contains(rgTitle)
            val artistOk = normArt.isBlank() || nRgArt.contains(normArt) || normArt.contains(nRgArt)
            if (titleOk && artistOk) {
                bestRgId = rg.optString("id")
                break
            }
        }
        if (bestRgId.isBlank()) return MbTracklists()

        val relBody = httpGet("https://musicbrainz.org/ws/2/release/?release-group=$bestRgId&inc=recordings+media&limit=20&fmt=json", MB_UA)
            ?: return MbTracklists()
        val rels = runCatching { JSONObject(relBody).optJSONArray("releases") }.getOrNull() ?: return MbTracklists()

        var bestDigital = emptyList<CanonicalTrack>()
        var bestCd = emptyList<CanonicalTrack>()
        var bestCdReleaseId = ""

        for (i in 0 until rels.length()) {
            val rel = rels.optJSONObject(i) ?: continue
            val relId = rel.optString("id")
            val mediaArr = rel.optJSONArray("media") ?: continue

            val relDigital = mutableListOf<CanonicalTrack>()
            val relCd = mutableListOf<CanonicalTrack>()

            for (mIdx in 0 until mediaArr.length()) {
                val med = mediaArr.optJSONObject(mIdx) ?: continue
                val fmt = med.optString("format").lowercase(Locale.US)
                // Strictly skip DVD / Blu-ray / Video bonus discs so MVs don't enter audio tracklist
                if (fmt.contains("dvd") || fmt.contains("blu-ray") || fmt.contains("vcd") || fmt.contains("video")) continue

                val isCd = fmt.contains("cd")
                val isDigital = fmt.contains("digital")
                val tracksArr = med.optJSONArray("tracks") ?: continue
                val discNum = med.optInt("position", mIdx + 1)

                for (tIdx in 0 until tracksArr.length()) {
                    val tr = tracksArr.optJSONObject(tIdx) ?: continue
                    val tTitle = tr.optString("title").trim()
                        .ifBlank { tr.optJSONObject("recording")?.optString("title").orEmpty().trim() }
                    if (tTitle.isBlank()) continue
                    val lenMs = tr.optLong("length", 0L).takeIf { it > 0L }
                        ?: tr.optJSONObject("recording")?.optLong("length", 0L) ?: 0L
                    val pos = tr.optInt("position", tIdx + 1)
                    val ct = CanonicalTrack(
                        title = tTitle,
                        artist = artist,
                        durationSec = (lenMs / 1000L).coerceAtLeast(0L),
                        discNumber = discNum,
                        trackNumber = pos,
                        sourceKey = relId
                    )
                    if (isCd) relCd.add(ct)
                    if (isDigital) relDigital.add(ct)
                }
            }

            if (relDigital.size > bestDigital.size && relDigital.size <= 45) {
                bestDigital = relDigital
            }
            if (relCd.size > bestCd.size && relCd.size <= 45) {
                bestCd = relCd
                bestCdReleaseId = relId
            }
        }

        return MbTracklists(digitalTracks = bestDigital, cdTracks = bestCd, releaseId = bestCdReleaseId)
    }

    private fun stripAlbumDecorators(raw: String): String = raw
        .replace(Regex("""\s*[-–—]\s*(EP|Single|Mini Album|Special Edition|Deluxe Edition|Repackage)\s*$""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*[\(\[]\s*(EP|Single|Deluxe|Expanded|Special Edition|Japanese Ver\.?|Korean Ver\.?)\s*[\)\]]""", RegexOption.IGNORE_CASE), "")
        .trim()

    private fun normLoose(raw: String): String = raw
        .lowercase(Locale.ROOT)
        .replace(Regex("""\([^)]*\)|\[[^]]*]"""), " ")
        .replace(Regex("""[^\p{L}\p{N}]+"""), "")
        .trim()

    private fun normExactWithQualifiers(raw: String): String = raw
        .lowercase(Locale.ROOT)
        .replace(Regex("""[^\p{L}\p{N}]+"""), "")
        .trim()

    private fun versionSignature(raw: String): String {
        val low = raw.lowercase(Locale.US)
        return buildList {
            if (low.contains("korean ver") || low.contains("kr ver")) add("kr")
            if (low.contains("japanese ver") || low.contains("jp ver")) add("jp")
            if (low.contains("english ver") || low.contains("eng ver")) add("en")
            if (low.contains("chinese ver") || low.contains("cn ver")) add("cn")
            if (low.contains("instrumental") || low.contains("inst.")) add("inst")
            if (low.contains("remix")) add("remix")
            if (low.contains("acoustic")) add("acoustic")
            if (low.contains("live")) add("live")
        }.joinToString("_")
    }

    private fun overlapRatio(aTitles: List<String>, bTitles: List<String>): Float {
        if (aTitles.isEmpty() || bTitles.isEmpty()) return 0f
        val setB = bTitles.map { normLoose(it) }.filter { it.isNotBlank() }.toSet()
        val hits = aTitles.count { normLoose(it) in setB }
        return hits.toFloat() / aTitles.size.toFloat()
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun httpGet(urlStr: String, ua: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 3_500
                readTimeout = 4_500
                setRequestProperty("User-Agent", ua)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                BufferedReader(InputStreamReader(conn.inputStream)).use { it.readText() }
            } else null
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }
}
