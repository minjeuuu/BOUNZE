package com.music.bitchord.data.bounze

import com.music.bitchord.data.model.HomeShelf
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * Unified bridge connecting BOUNZE!'s FULL 1,714-line [BounzeArchivalDiscographyEngine],
 * 238-line [ArtistIdentityGuard], and 502-line [BounzeAlbumTracklistCompleter]
 * directly into BOUNZE!'s Artist & Album DetailPage pipeline.
 *
 * Recovers COMPLETE discographies (albums, EPs, singles, OSTs, regional CN/TW/HK/KR/JP/US,
 * NetEase CN, MusicBrainz, Wiki Archive) for R1SE, UNINE, NINE PERCENT, JESC, Eurovision,
 * and every artist, plus physical CD-Only bonus tracks (ENHYPEN Highway 1009, SEVENTEEN
 * Meaning of Meeting, TREASURE MMM Rock Ver., and live MusicBrainz CD media tracks).
 */
object BounzeDiscographyEnricher {

    private data class KnownCdBonus(
        val artistKey: String,
        val albumFragments: List<String>,
        val title: String,
        val artistDisplay: String,
        val durationText: String,
    )

    private val KNOWN_CD_BONUSES = listOf(
        KnownCdBonus(
            artistKey = "enhypen",
            albumFragments = listOf("romanceuntold", "romancedaydream"),
            title = "Highway 1009 (CD Only)",
            artistDisplay = "ENHYPEN",
            durationText = "3:29",
        ),
        KnownCdBonus(
            artistKey = "seventeen",
            albumFragments = listOf("spillthefeels", "17isrighthere", "seventeenthheaven", "fml"),
            title = "Meaning of Meeting (CD Only)",
            artistDisplay = "SEVENTEEN",
            durationText = "3:36",
        ),
        KnownCdBonus(
            artistKey = "treasure",
            albumFragments = listOf("thefirststeptreasureeffect", "treasureeffect"),
            title = "MMM (Rock Ver.) (CD Only)",
            artistDisplay = "TREASURE",
            durationText = "3:30",
        ),
    )

    suspend fun enrichAlbumTracklist(
        albumTitle: String,
        artistSubtitle: String,
        albumArtworkUrl: String?,
        existingSongs: List<Song>,
    ): List<Song> = withContext(Dispatchers.IO) {
        if (albumTitle.isBlank()) return@withContext existingSongs
        val cleanArtist = artistSubtitle.substringBefore("•").substringBefore("·").trim()
        val albumItem = YtAlbumItem(
            browseId = "bounze_alb_${norm(albumTitle)}",
            title = albumTitle,
            artist = cleanArtist,
            thumbnailUrl = albumArtworkUrl.orEmpty(),
        )
        val existingYt = existingSongs.map { s ->
            YtMusicItem(
                videoId = s.videoId,
                title = s.title,
                artist = s.artist,
                album = albumTitle,
                durationSec = parseDurationToSec(s.durationText),
                thumbnailUrl = s.thumbnailUrl.orEmpty(),
            )
        }

        // Run full 502-line BounzeAlbumTracklistCompleter (iTunes US/KR/JP + MusicBrainz CD media!)
        val completed = withTimeoutOrNull(4_800L) {
            runCatching {
                BounzeAlbumTracklistCompleter.completeTracklistWithCdOnly(albumItem, existingYt)
            }.getOrNull()
        } ?: existingYt

        val existingByVid = existingSongs.associateBy { it.videoId }
        val result = completed.map { item ->
            existingByVid[item.videoId] ?: Song(
                videoId = if (item.videoId.startsWith("search_")) "bounze_${item.videoId}" else item.videoId,
                title = if (BounzeAlbumTracklistCompleter.isCdOnlyTrack(item) && !item.title.contains("CD Only", true)) {
                    "${item.title} (CD Only)"
                } else {
                    item.title
                },
                artist = item.artist.ifBlank { cleanArtist },
                albumName = albumTitle,
                thumbnailUrl = item.thumbnailUrl.ifBlank { albumArtworkUrl },
                durationText = formatSec(item.durationSec),
                sourceQuality = if (BounzeAlbumTracklistCompleter.isCdOnlyTrack(item)) "CD ONLY" else null,
            )
        }.toMutableList()

        // Ensure curated iconic CD-Only exclusives are always included
        val artistNorm = norm(cleanArtist)
        val albumNorm = norm(albumTitle)
        val seenKeys = result.map { norm(it.title) }.toMutableSet()
        for (bonus in KNOWN_CD_BONUSES) {
            if (artistNorm.contains(bonus.artistKey) &&
                bonus.albumFragments.any { albumNorm.contains(it) }
            ) {
                val baseKey = norm(bonus.title.replace("(CD Only)", "", ignoreCase = true))
                if (seenKeys.none { it.contains(baseKey) || baseKey.contains(it) }) {
                    seenKeys.add(baseKey)
                    result.add(
                        Song(
                            videoId = "bounze_cdonly:${bonus.artistKey}:$baseKey",
                            title = bonus.title,
                            artist = bonus.artistDisplay,
                            albumName = albumTitle,
                            thumbnailUrl = albumArtworkUrl,
                            durationText = bonus.durationText,
                            sourceQuality = "CD ONLY",
                        ),
                    )
                }
            }
        }
        result
    }

    suspend fun enrichArtistSections(
        artistName: String,
        artistArtUrl: String?,
        existingSections: List<HomeShelf>,
        existingSongs: List<Song>,
    ): Pair<List<HomeShelf>, List<Song>> = withContext(Dispatchers.IO) {
        val cleanName = artistName.trim()
        if (cleanName.length < 2) return@withContext existingSections to existingSongs

        val seedTitles = (existingSongs.map { it.title } +
            existingSections.flatMap { it.items.map { i -> i.title } }).toSet()

        // Run FULL 1,714-line BounzeArchivalDiscographyEngine (NetEase CN + MusicBrainz + Regional iTunes CN/TW/HK/KR/JP/US + Wiki Archive!)
        val bundle = withTimeoutOrNull(5_500L) {
            runCatching {
                BounzeArchivalDiscographyEngine.fetchArtistCompleteArchivalDiscography(
                    artistName = cleanName,
                    seedReleaseTitles = seedTitles,
                )
            }.getOrNull()
        } ?: return@withContext existingSections to existingSongs

        fun YtAlbumItem.toShelfItem(): ShelfItem {
            val classified = classifyReleaseKind(title, releaseType, trackCountHint)
            val sub = listOf(classified, year).filter { it.isNotBlank() }.joinToString(" • ")
            val encodedId = if (browseId.startsWith("archive_") || browseId.startsWith("curated_alb_") ||
                browseId.startsWith("ne_alb_") || browseId.startsWith("it_alb_") ||
                browseId.startsWith("mb_rg_") || browseId.startsWith("wiki_alb_") || browseId.startsWith("wb_alb_")
            ) {
                "bounze_archive:$browseId|$title|$artist|${thumbnailUrl.ifBlank { artistArtUrl.orEmpty() }}"
            } else {
                browseId
            }
            return ShelfItem(
                title = title,
                subtitle = sub.ifBlank { artist },
                thumbnailUrl = thumbnailUrl.ifBlank { artistArtUrl },
                videoId = null,
                browseId = encodedId,
            )
        }

        // Strict Same-Name Artist Collision Guard: block releases/songs belonging to a
        // different artist who happens to share the same display name.
        val validAliases = (bundle.verifiedAliases + cleanName).map { norm(it) }.filter { it.length >= 2 }.toSet()
        fun belongsToTargetArtist(candidateArtist: String, candidateTitle: String): Boolean {
            if (candidateArtist.isBlank()) return true
            val normCand = norm(candidateArtist)
            if (normCand.isBlank()) return true
            if (validAliases.any { a -> normCand == a || normCand.contains(a) || a.contains(normCand) }) {
                return true
            }
            // Also check ArtistIdentityGuard for homonym collisions (e.g. different script/group)
            return ArtistIdentityGuard.matchesArtistSafely(
                expectedArtist = cleanName,
                candidateArtist = candidateArtist,
                expectedAliases = bundle.verifiedAliases,
                candidateTitle = candidateTitle,
            )
        }

        // Separate ALL releases strictly into Albums (7+ tracks), EPs (4-6 tracks),
        // Singles (1-3 tracks), and Archival & Compilations by track count & release type.
        val allRecovered = (bundle.albums + bundle.singlesAndEps)
            .filter { belongsToTargetArtist(it.artist, it.title) }
            .distinctBy { norm(it.title) }

        val archivalAlbums = allRecovered
            .filter { classifyReleaseKind(it.title, it.releaseType, it.trackCountHint) == "Album" }
            .map { it.toShelfItem() }
        val archivalEps = allRecovered
            .filter { classifyReleaseKind(it.title, it.releaseType, it.trackCountHint) == "EP" }
            .map { it.toShelfItem() }
        val archivalSingles = allRecovered
            .filter { classifyReleaseKind(it.title, it.releaseType, it.trackCountHint) == "Single" }
            .map { it.toShelfItem() }
        val archivalExtra = bundle.archivalAndCompilations
            .filter { belongsToTargetArtist(it.artist, it.title) }
            .map { it.toShelfItem() }

        // Also re-classify existing artist shelves so EPs and Singles are cleanly separated
        val existingEpsFromMixed = mutableListOf<ShelfItem>()
        val existingSinglesFromMixed = mutableListOf<ShelfItem>()
        val existingAlbumsFromMixed = mutableListOf<ShelfItem>()

        val updatedSections = mutableListOf<HomeShelf>()
        for (shelf in existingSections) {
            val low = shelf.title.lowercase(Locale.ROOT)
            val cleanItems = shelf.items.filter { item ->
                val artistPart = item.subtitle.substringBefore("•").substringBefore("·").trim()
                if (artistPart.equals("Album", true) || artistPart.equals("EP", true) ||
                    artistPart.equals("Single", true) || artistPart.all { it.isDigit() }
                ) {
                    true
                } else {
                    belongsToTargetArtist(artistPart, item.title)
                }
            }
            when {
                low.contains("single") && low.contains("ep") -> {
                    for (item in cleanItems) {
                        val kind = classifyShelfItemKind(item.title, item.subtitle)
                        when (kind) {
                            "Album" -> existingAlbumsFromMixed.add(item)
                            "EP" -> existingEpsFromMixed.add(item)
                            else -> existingSinglesFromMixed.add(item)
                        }
                    }
                }
                low.contains("album") -> {
                    val have = cleanItems.map { norm(it.title) }.toMutableSet()
                    val extras = (existingAlbumsFromMixed + archivalAlbums).filter {
                        norm(it.title).let { k -> k.length >= 2 && have.add(k) }
                    }
                    updatedSections.add(shelf.copy(title = "Albums", items = cleanItems + extras))
                }
                low == "eps" || low == "ep" -> {
                    val have = cleanItems.map { norm(it.title) }.toMutableSet()
                    val extras = (existingEpsFromMixed + archivalEps).filter {
                        norm(it.title).let { k -> k.length >= 2 && have.add(k) }
                    }
                    updatedSections.add(shelf.copy(title = "EPs", items = cleanItems + extras))
                }
                low.contains("single") -> {
                    val have = cleanItems.map { norm(it.title) }.toMutableSet()
                    val extras = (existingSinglesFromMixed + archivalSingles).filter {
                        norm(it.title).let { k -> k.length >= 2 && have.add(k) }
                    }
                    updatedSections.add(shelf.copy(title = "Singles", items = cleanItems + extras))
                }
                else -> updatedSections.add(shelf.copy(items = cleanItems))
            }
        }

        val combinedAlbums = (existingAlbumsFromMixed + archivalAlbums).distinctBy { norm(it.title) }
        val combinedEps = (existingEpsFromMixed + archivalEps).distinctBy { norm(it.title) }
        val combinedSingles = (existingSinglesFromMixed + archivalSingles).distinctBy { norm(it.title) }

        if (combinedAlbums.isNotEmpty() && updatedSections.none { it.title.equals("Albums", true) }) {
            updatedSections.add(HomeShelf(title = "Albums", items = combinedAlbums))
        }
        if (combinedEps.isNotEmpty() && updatedSections.none { it.title.equals("EPs", true) }) {
            updatedSections.add(HomeShelf(title = "EPs", items = combinedEps))
        }
        if (combinedSingles.isNotEmpty() && updatedSections.none { it.title.equals("Singles", true) }) {
            updatedSections.add(HomeShelf(title = "Singles", items = combinedSingles))
        }
        if (archivalExtra.isNotEmpty()) {
            updatedSections.add(HomeShelf(title = "Archival & Compilations", items = archivalExtra))
        }

        // Guard existing & recovered songs against same-name different-artist collisions
        val guardedExisting = existingSongs.filter { s -> belongsToTargetArtist(s.artist, s.title) }
            .ifEmpty { existingSongs }
        val mergedSongs = guardedExisting.toMutableList()
        val haveSongs = guardedExisting.map { norm(it.title) }.toMutableSet()
        for (tr in bundle.unreleasedTracks) {
            if (!belongsToTargetArtist(tr.artist, tr.title)) continue
            val k = norm(tr.title)
            if (k.length >= 2 && haveSongs.add(k)) {
                mergedSongs.add(
                    Song(
                        videoId = if (tr.videoId.startsWith("search_") || tr.videoId.startsWith("archive_")) {
                            "bounze_${tr.videoId}"
                        } else {
                            "bounze_archival:${norm(cleanName)}:$k"
                        },
                        title = tr.title,
                        artist = tr.artist.ifBlank { cleanName },
                        albumName = tr.album.takeIf { it.isNotBlank() },
                        thumbnailUrl = tr.thumbnailUrl.ifBlank { artistArtUrl },
                        durationText = formatSec(tr.durationSec),
                        sourceQuality = "ARCHIVE",
                    ),
                )
            }
        }

        updatedSections to mergedSongs
    }

    /**
     * Classifies a release accurately by track count & explicit tags:
     * - Single: 1 to 3 tracks (or explicit Single tag)
     * - EP: 4 to 6 tracks (or explicit EP / Mini Album tag)
     * - Album: 7+ tracks (or explicit Album / LP / Live Album tag)
     */
    private fun classifyReleaseKind(title: String, releaseType: String, trackCountHint: Int): String {
        val tLow = title.lowercase(Locale.ROOT)
        val rLow = releaseType.lowercase(Locale.ROOT)
        if (trackCountHint >= 7) return "Album"
        if (trackCountHint in 4..6) return "EP"
        if (trackCountHint in 1..3) {
            if (rLow.contains("ep") || tLow.contains(" ep") || tLow.contains("mini album")) return "EP"
            return "Single"
        }
        return when {
            rLow.contains("ep") || rLow.contains("mini") || tLow.endsWith(" - ep") || tLow.contains("mini album") -> "EP"
            rLow.contains("single") || tLow.endsWith(" - single") -> "Single"
            rLow.contains("album") || rLow.contains("lp") || rLow.contains("live") -> "Album"
            else -> "Single"
        }
    }

    private fun classifyShelfItemKind(title: String, subtitle: String): String {
        val sLow = subtitle.lowercase(Locale.ROOT)
        val tLow = title.lowercase(Locale.ROOT)
        return when {
            sLow.contains("ep") || sLow.contains("mini") || tLow.endsWith(" - ep") || tLow.contains("mini album") -> "EP"
            sLow.contains("album") || sLow.contains("lp") -> "Album"
            else -> "Single"
        }
    }

    suspend fun fetchArchivalAlbumTracks(
        encodedBrowseId: String,
        fallbackTitle: String,
        fallbackArtist: String,
        fallbackArt: String?,
    ): List<Song> = withContext(Dispatchers.IO) {
        val raw = encodedBrowseId.removePrefix("bounze_archive:")
        val parts = raw.split("|")
        val archiveId = parts.getOrNull(0).orEmpty()
        val title = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: fallbackTitle
        val artist = parts.getOrNull(2)?.takeIf { it.isNotBlank() } ?: fallbackArtist
        val art = parts.getOrNull(3)?.takeIf { it.isNotBlank() } ?: fallbackArt.orEmpty()

        val album = YtAlbumItem(
            browseId = archiveId,
            title = title,
            artist = artist,
            thumbnailUrl = art,
        )
        val details = runCatching {
            BounzeArchivalDiscographyEngine.fetchArchivalAlbumDetails(album)
        }.getOrNull() ?: return@withContext emptyList()

        details.tracks.mapIndexed { idx, tr ->
            Song(
                videoId = if (tr.videoId.startsWith("search_") || tr.videoId.startsWith("archive_")) {
                    "bounze_${tr.videoId}"
                } else {
                    "bounze_archival:${norm(artist)}:${norm(tr.title)}_$idx"
                },
                title = tr.title,
                artist = tr.artist.ifBlank { artist },
                albumName = title,
                thumbnailUrl = tr.thumbnailUrl.ifBlank { art.ifBlank { null } },
                durationText = formatSec(tr.durationSec),
                sourceQuality = "ARCHIVE",
            )
        }
    }

    suspend fun fetchItunesCollectionTracks(
        storefront: String,
        collectionId: String,
        albumTitle: String,
        artistSubtitle: String,
        fallbackArt: String?,
    ): List<Song> = fetchArchivalAlbumTracks(
        encodedBrowseId = "bounze_archive:archive_itunes_${storefront}_$collectionId|$albumTitle|$artistSubtitle|${fallbackArt.orEmpty()}",
        fallbackTitle = albumTitle,
        fallbackArtist = artistSubtitle,
        fallbackArt = fallbackArt,
    )

    private fun parseDurationToSec(dur: String?): Long {
        val parts = dur?.trim()?.split(":") ?: return 0L
        if (parts.size != 2) return 0L
        val m = parts[0].toLongOrNull() ?: return 0L
        val s = parts[1].toLongOrNull() ?: return 0L
        return m * 60L + s
    }

    private fun formatSec(sec: Long): String? {
        if (sec <= 0L) return null
        return String.format(Locale.ROOT, "%d:%02d", sec / 60L, sec % 60L)
    }

    private fun norm(s: String): String =
        java.text.Normalizer.normalize(s.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
            .filter { it.isLetterOrDigit() }
}
