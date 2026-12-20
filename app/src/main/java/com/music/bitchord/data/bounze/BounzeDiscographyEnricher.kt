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
 * directly into ReChord's Artist & Album DetailPage pipeline.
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
            val sub = listOf(releaseType, year).filter { it.isNotBlank() }.joinToString(" • ")
            return ShelfItem(
                title = title,
                subtitle = sub.ifBlank { artist },
                thumbnailUrl = thumbnailUrl.ifBlank { artistArtUrl },
                videoId = null,
                browseId = if (browseId.startsWith("archive_")) "bounze_archive:$browseId|$title|$artist|${thumbnailUrl.ifBlank { artistArtUrl.orEmpty() }}" else browseId,
            )
        }

        val archivalAlbums = bundle.albums.map { it.toShelfItem() }
        val archivalSingles = bundle.singlesAndEps.map { it.toShelfItem() }
        val archivalExtra = bundle.archivalAndCompilations.map { it.toShelfItem() }

        val updatedSections = existingSections.map { shelf ->
            val low = shelf.title.lowercase(Locale.ROOT)
            when {
                low.contains("album") && archivalAlbums.isNotEmpty() -> {
                    val have = shelf.items.map { norm(it.title) }.toMutableSet()
                    val extras = archivalAlbums.filter { norm(it.title).let { k -> k.length >= 2 && have.add(k) } }
                    if (extras.isEmpty()) shelf else shelf.copy(items = shelf.items + extras)
                }
                (low.contains("single") || low.contains("ep")) && archivalSingles.isNotEmpty() -> {
                    val have = shelf.items.map { norm(it.title) }.toMutableSet()
                    val extras = archivalSingles.filter { norm(it.title).let { k -> k.length >= 2 && have.add(k) } }
                    if (extras.isEmpty()) shelf else shelf.copy(items = shelf.items + extras)
                }
                else -> shelf
            }
        }.toMutableList()

        if (archivalAlbums.isNotEmpty() && updatedSections.none { it.title.contains("album", true) }) {
            updatedSections.add(HomeShelf(title = "Albums", items = archivalAlbums))
        }
        if (archivalSingles.isNotEmpty() && updatedSections.none { it.title.contains("single", true) }) {
            updatedSections.add(HomeShelf(title = "Singles & EPs", items = archivalSingles))
        }
        if (archivalExtra.isNotEmpty()) {
            updatedSections.add(HomeShelf(title = "Archival & Compilations", items = archivalExtra))
        }

        // Merge recovered archival & regional tracks into the artist's playable songs
        val mergedSongs = existingSongs.toMutableList()
        val haveSongs = existingSongs.map { norm(it.title) }.toMutableSet()
        for (tr in bundle.unreleasedTracks) {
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
