package com.example.orng.audio

import com.example.orng.data.TrackEntity
import java.util.Locale

/**
 * Android Auto / Automotive OS Browse Tree, Safe Driving Catalog & Live Car Lyrics Projection Engine.
 *
 * Structures the user's BOUNZE! library into glanceable, distraction-free Automotive MediaBrowser
 * nodes (Quick Picks, Recently Played, All Tracks, Albums, Artists, Playlists, Offline Studio Packs)
 * with capped display strings and single-line active lyric projection for Android Auto head units.
 */
object BounzeAndroidAutoAndCarCatalogBridge {

    const val ROOT_ID = "bounze_auto_root"
    const val TAB_HOME = "bounze_auto_home"
    const val TAB_RECENT = "bounze_auto_recent"
    const val TAB_ALBUMS = "bounze_auto_albums"
    const val TAB_ARTISTS = "bounze_auto_artists"
    const val TAB_TRACKS = "bounze_auto_tracks"

    data class CarBrowseNode(
        val mediaId: String,
        val title: String,
        val subtitle: String,
        val artworkUri: String = "",
        val isPlayable: Boolean = false,
        val isBrowsable: Boolean = true,
        val trackId: String? = null,
    )

    fun buildRootTabs(tracks: List<TrackEntity>): List<CarBrowseNode> = listOf(
        CarBrowseNode(TAB_HOME, "Quick Picks", "${tracks.size} tracks ready"),
        CarBrowseNode(TAB_RECENT, "Recently Played", "Resume your road session"),
        CarBrowseNode(TAB_ALBUMS, "Albums", "${tracks.map { it.album }.distinct().size} albums"),
        CarBrowseNode(TAB_ARTISTS, "Artists", "${tracks.map { it.artist }.distinct().size} artists"),
        CarBrowseNode(TAB_TRACKS, "All Songs", "Shuffle or browse library"),
    )

    fun buildChildrenForNode(parentId: String, tracks: List<TrackEntity>): List<CarBrowseNode> {
        return when {
            parentId == ROOT_ID -> buildRootTabs(tracks)
            parentId == TAB_HOME -> tracks
                .sortedByDescending { it.playCount }
                .take(40)
                .map { it.toPlayableCarNode() }
            parentId == TAB_RECENT -> tracks
                .sortedByDescending { it.lastPlayedAt }
                .take(40)
                .map { it.toPlayableCarNode() }
            parentId == TAB_TRACKS -> tracks
                .sortedBy { it.title.lowercase(Locale.US) }
                .take(120)
                .map { it.toPlayableCarNode() }
            parentId == TAB_ALBUMS -> tracks
                .groupBy { it.album.ifBlank { "Singles" } }
                .entries
                .sortedBy { it.key.lowercase(Locale.US) }
                .take(80)
                .map { (alb, list) ->
                    CarBrowseNode(
                        mediaId = "album::$alb",
                        title = alb.take(48),
                        subtitle = "${list.firstOrNull()?.artist.orEmpty()} | ${list.size} tracks",
                        artworkUri = list.firstOrNull()?.artUri.orEmpty(),
                        isPlayable = false,
                        isBrowsable = true,
                    )
                }
            parentId == TAB_ARTISTS -> tracks
                .groupBy { it.artist.ifBlank { "Unknown Artist" } }
                .entries
                .sortedBy { it.key.lowercase(Locale.US) }
                .take(80)
                .map { (art, list) ->
                    CarBrowseNode(
                        mediaId = "artist::$art",
                        title = art.take(48),
                        subtitle = "${list.size} tracks in library",
                        artworkUri = list.firstOrNull()?.artUri.orEmpty(),
                        isPlayable = false,
                        isBrowsable = true,
                    )
                }
            parentId.startsWith("album::") -> {
                val alb = parentId.removePrefix("album::")
                tracks.filter { it.album.ifBlank { "Singles" } == alb }.map { it.toPlayableCarNode() }
            }
            parentId.startsWith("artist::") -> {
                val art = parentId.removePrefix("artist::")
                tracks.filter { it.artist.ifBlank { "Unknown Artist" } == art }.map { it.toPlayableCarNode() }
            }
            else -> emptyList()
        }
    }

    /** Formats a safe, glanceable single-line subtitle for Android Auto now-playing metadata. */
    fun formatCarGlanceSubtitle(artist: String, activeLyricLine: String): String {
        val cleanLyric = activeLyricLine.trim().replace(Regex("\\s+"), " ")
        return if (cleanLyric.isNotBlank()) cleanLyric.take(64) else artist.ifBlank { "BOUNZE! Audio" }
    }

    private fun TrackEntity.toPlayableCarNode(): CarBrowseNode = CarBrowseNode(
        mediaId = "track::$id",
        title = title.ifBlank { "Untitled Track" }.take(52),
        subtitle = artist.ifBlank { "Unknown Artist" }.take(44),
        artworkUri = artUri.orEmpty(),
        isPlayable = true,
        isBrowsable = false,
        trackId = id,
    )
}
