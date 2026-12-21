package com.music.bitchord.data.bounze

data class YtArtistItem(
    val browseId: String,
    val name: String,
    val subscribersText: String = "",
    val thumbnailUrl: String = "",
)

data class YtAlbumItem(
    val browseId: String,
    val playlistId: String = "",
    val title: String,
    val artist: String,
    val year: String = "",
    val thumbnailUrl: String = "",
    val trackCountHint: Int = 0,
    val releaseType: String = "Album",
    val releaseDateIso: String = "",
)

data class YtMusicItem(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String = "BOUNZE!",
    val durationSec: Long = 0L,
    val thumbnailUrl: String = "",
    val viewsText: String = "",
    val isVideo: Boolean = false,
)

data class YtAlbumDetails(
    val album: YtAlbumItem,
    val tracks: List<YtMusicItem>,
    val musicVideos: List<YtMusicItem>,
    val description: String = "",
)
