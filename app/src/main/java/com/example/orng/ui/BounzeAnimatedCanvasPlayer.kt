package com.example.orng.ui
import androidx.media3.common.MimeTypes
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory

import android.graphics.Matrix
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

/**
 * Hardware-decoded, muted, infinite-looping Apple Music animated canvas / motion-cover player.
 * Uses TextureView (so rounded corners, LazyColumn scrolling & scrim overlays composite cleanly),
 * disables audio focus (never interrupts active music playback), and crossfades smoothly only
 * after the first frame renders (zero black flash).
 */
@Composable
fun BounzeAnimatedCanvasPlayer(
    hlsUrl: String,
    isPlaying: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cleanUrl = hlsUrl.trim()
    if (!cleanUrl.startsWith("http")) return

    val context = LocalContext.current
    var firstFrameReady by remember(cleanUrl) { mutableStateOf(false) }
    var failed by remember(cleanUrl) { mutableStateOf(false) }
    var videoW by remember(cleanUrl) { mutableIntStateOf(0) }
    var videoH by remember(cleanUrl) { mutableIntStateOf(0) }
    var textureRef by remember(cleanUrl) { mutableStateOf<TextureView?>(null) }

    fun applyCenterCrop(tv: TextureView, vw: Int, vh: Int) {
        val viewW = tv.width.toFloat()
        val viewH = tv.height.toFloat()
        if (viewW <= 0f || viewH <= 0f || vw <= 0 || vh <= 0) return
        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH
        var scaleX = 1f
        var scaleY = 1f
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
        } else {
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix().apply {
            setScale(scaleX, scaleY, viewW * 0.5f, viewH * 0.5f)
        }
        tv.setTransform(matrix)
    }

    val exoPlayer = remember(cleanUrl) {
        runCatching {
            val httpFactory = DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Macintosh; Intel Mac OS X 14_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15")
                .setDefaultRequestProperties(
                    mapOf(
                        "Referer" to "https://music.apple.com/",
                        "Origin" to "https://music.apple.com"
                    )
                )
                .setAllowCrossProtocolRedirects(true)
                .setConnectTimeoutMs(8_000)
                .setReadTimeoutMs(10_000)
            val mediaSourceFactory = DefaultMediaSourceFactory(context.applicationContext)
                .setDataSourceFactory(httpFactory)
            val itemBuilder = MediaItem.Builder().setUri(cleanUrl)
            if (cleanUrl.contains(".m3u8", ignoreCase = true)) {
                itemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
            }
            ExoPlayer.Builder(context.applicationContext)
                .setMediaSourceFactory(mediaSourceFactory)
                .build()
                .apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(C.USAGE_MEDIA)
                            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                            .build(),
                        false // Never request audio focus so music never pauses
                    )
                    volume = 0f
                    repeatMode = Player.REPEAT_MODE_ONE
                    playWhenReady = isPlaying
                    setMediaItem(itemBuilder.build())
                    prepare()
                }
        }.getOrNull()
    }

    if (exoPlayer == null || failed) return

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                firstFrameReady = true
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoW = videoSize.width
                    videoH = videoSize.height
                    textureRef?.let { applyCenterCrop(it, videoW, videoH) }
                }
            }

            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                failed = true
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            runCatching {
                exoPlayer.removeListener(listener)
                exoPlayer.clearVideoTextureView(textureRef)
                exoPlayer.release()
            }
        }
    }

    LaunchedEffect(exoPlayer, isPlaying) {
        runCatching {
            exoPlayer.playWhenReady = isPlaying
            if (isPlaying) exoPlayer.play() else exoPlayer.pause()
        }
    }

    val canvasAlpha by animateFloatAsState(
        targetValue = if (firstFrameReady) 1f else 0.01f,
        animationSpec = tween(durationMillis = 480),
        label = "bounze_motion_canvas_fade"
    )

    Box(modifier = modifier.alpha(canvasAlpha)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isOpaque = false
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                        if (v is TextureView && videoW > 0 && videoH > 0) {
                            applyCenterCrop(v, videoW, videoH)
                        }
                    }
                    textureRef = this
                    exoPlayer.setVideoTextureView(this)
                }
            },
            update = { tv ->
                if (textureRef !== tv) {
                    textureRef = tv
                    exoPlayer.setVideoTextureView(tv)
                }
                if (videoW > 0 && videoH > 0) {
                    applyCenterCrop(tv, videoW, videoH)
                }
            }
        )
    }
}
