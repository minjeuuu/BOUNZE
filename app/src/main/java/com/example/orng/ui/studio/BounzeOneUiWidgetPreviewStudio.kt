package com.example.orng.ui.studio

import android.graphics.Bitmap
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.orng.PlaybackUiState
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class OneUiWallpaperPreset(
    val id: String,
    val label: String,
    val topColor: Color,
    val midColor: Color,
    val bottomColor: Color,
    val orbA: Color,
    val orbB: Color,
    val isDark: Boolean
)

private val oneUiWallpapers = listOf(
    OneUiWallpaperPreset(
        id = "ONEUI_GLASS",
        label = "One UI Midnight",
        topColor = Color(0xFF0A1124),
        midColor = Color(0xFF132145),
        bottomColor = Color(0xFF090C18),
        orbA = Color(0xFF38BDF8),
        orbB = Color(0xFFA78BFA),
        isDark = true
    ),
    OneUiWallpaperPreset(
        id = "ONEUI_MINT",
        label = "Ceramic Mint",
        topColor = Color(0xFFD8F3EC),
        midColor = Color(0xFFBEE7DF),
        bottomColor = Color(0xFFE7EFFA),
        orbA = Color(0xFF14B8A6),
        orbB = Color(0xFF60A5FA),
        isDark = false
    ),
    OneUiWallpaperPreset(
        id = "ONEUI_SUNSET",
        label = "Editorial Dusk",
        topColor = Color(0xFF28122E),
        midColor = Color(0xFF5B1F47),
        bottomColor = Color(0xFF170B1E),
        orbA = Color(0xFFFF6B9E),
        orbB = Color(0xFFFFB86C),
        isDark = true
    ),
    OneUiWallpaperPreset(
        id = "ONEUI_PAPER",
        label = "Studio Cream",
        topColor = Color(0xFFF6F1E6),
        midColor = Color(0xFFEDE6D6),
        bottomColor = Color(0xFFE2DDD1),
        orbA = Color(0xFF2563EB),
        orbB = Color(0xFFCCFF00),
        isDark = false
    ),
    OneUiWallpaperPreset(
        id = "ONEUI_TITANIUM",
        label = "Titanium Graphite",
        topColor = Color(0xFF16181F),
        midColor = Color(0xFF232734),
        bottomColor = Color(0xFF0D0F14),
        orbA = Color(0xFF94A3B8),
        orbB = Color(0xFF38BDF8),
        isDark = true
    )
)

/**
 * Interactive Samsung One UI 7 / 8 Galaxy Phone Simulator for BOUNZE! Widget Studio.
 * Lets users inspect ANY of the 36 home screen widgets directly inside a realistic
 * One UI Home Screen (with status bar, clock, squircle app icons, Google/Samsung search bar,
 * and frosted One UI dock) OR toggle to a One UI Lock Screen + Now Bar pill live preview!
 */
@Composable
fun BounzeOneUiWidgetPreviewStudio(
    widgetTitle: String,
    widgetGridSize: String,
    playback: PlaybackUiState,
    activeLyricLine: String,
    widgetPreviewContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    var previewMode by remember { mutableStateOf("HOME") } // HOME or LOCK
    var selectedWallpaperId by remember { mutableStateOf("ONEUI_GLASS") }
    var clockTime by remember { mutableStateOf(SimpleDateFormat("h:mm", Locale.US).format(Date())) }
    var dateStamp by remember { mutableStateOf(SimpleDateFormat("EEE, MMM d", Locale.US).format(Date())) }

    LaunchedEffect(Unit) {
        while (true) {
            clockTime = SimpleDateFormat("h:mm", Locale.US).format(Date())
            dateStamp = SimpleDateFormat("EEE, MMM d", Locale.US).format(Date())
            delay(30_000L)
        }
    }

    val wallpaper = remember(selectedWallpaperId) {
        oneUiWallpapers.firstOrNull { it.id == selectedWallpaperId } ?: oneUiWallpapers.first()
    }
    val statusInk = if (wallpaper.isDark) Color(0xFFF8FAFC) else Color(0xFF12151E)
    val track = playback.currentTrack

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // Mode & Wallpaper Switcher Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("HOME" to "One UI Home", "LOCK" to "Lock & Now Bar").forEach { (id, label) ->
                    val active = previewMode == id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) tokens.palette.accent else tokens.palette.surface2)
                            .border(
                                1.5.dp,
                                if (active) tokens.palette.borderColor else tokens.palette.borderColor.copy(alpha = 0.4f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                previewMode = id
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (active) tokens.palette.onAccent else tokens.palette.ink,
                            fontFamily = tokens.monoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Text(
                text = widgetGridSize,
                color = tokens.palette.inkMuted,
                fontFamily = tokens.monoFont,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black
            )
        }

        // Wallpaper Swatches Row
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            oneUiWallpapers.forEach { wp ->
                val selected = wp.id == selectedWallpaperId
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) tokens.palette.surface else tokens.palette.surface2.copy(alpha = 0.7f))
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) tokens.palette.accent else tokens.palette.borderColor.copy(alpha = 0.35f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            selectedWallpaperId = wp.id
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(wp.topColor, wp.orbA, wp.orbB)))
                            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                    )
                    Text(
                        text = wp.label,
                        color = tokens.palette.ink,
                        fontFamily = tokens.bodyFont,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Realistic Galaxy Titanium Frame + One UI 7/8 Screen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(34.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF475569), Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF334155))
                    )
                )
                .padding(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(29.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(wallpaper.topColor, wallpaper.midColor, wallpaper.bottomColor)
                        )
                    )
            ) {
                // Ambient One UI organic light mesh blobs
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(wallpaper.orbA.copy(alpha = 0.34f), Color.Transparent),
                            center = Offset(size.width * 0.2f, size.height * 0.22f),
                            radius = size.width * 0.65f
                        ),
                        radius = size.width * 0.65f,
                        center = Offset(size.width * 0.2f, size.height * 0.22f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(wallpaper.orbB.copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.72f),
                            radius = size.width * 0.68f
                        ),
                        radius = size.width * 0.68f,
                        center = Offset(size.width * 0.85f, size.height * 0.72f)
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // One UI 7/8 Status Bar + Punch-Hole Camera
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = clockTime,
                            color = statusInk,
                            fontFamily = tokens.bodyFont,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        // Center Galaxy Infinity-O camera cutout
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF07090F))
                                .border(1.dp, Color(0xFF334155), CircleShape)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "5G",
                                color = statusInk,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = statusInk,
                                modifier = Modifier.size(12.dp)
                            )
                            // One UI 7 rounded pill battery badge
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(statusInk.copy(alpha = 0.22f))
                                    .border(1.dp, statusInk.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "94",
                                    color = statusInk,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = previewMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "one_ui_mode_switch"
                    ) { mode ->
                        if (mode == "HOME") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // One UI Weather & Date Glance Pill
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = dateStamp,
                                            color = statusInk,
                                            fontFamily = tokens.displayFont,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = widgetTitle,
                                            color = statusInk.copy(alpha = 0.72f),
                                            fontFamily = tokens.bodyFont,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(statusInk.copy(alpha = 0.12f))
                                            .padding(horizontal = 9.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WbSunny,
                                            contentDescription = null,
                                            tint = Color(0xFFFBBF24),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "26°",
                                            color = statusInk,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // 1:1 LIVE BOUNZE! WIDGET SLOT
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    widgetPreviewContent()
                                }

                                // One UI Squircle App Icons Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    OneUiSquircleAppIcon("BOUNZE!", Icons.Rounded.MusicNote, Color(0xFF181B26), Color(0xFF38BDF8), statusInk)
                                    OneUiSquircleAppIcon("Radio", Icons.Rounded.Radio, Color(0xFFFF6B57), Color.White, statusInk)
                                    OneUiSquircleAppIcon("Equalizer", Icons.Rounded.Equalizer, Color(0xFF7C3AED), Color.White, statusInk)
                                    OneUiSquircleAppIcon("Explore", Icons.Rounded.Explore, Color(0xFF10B981), Color.White, statusInk)
                                }

                                // One UI Page Indicator Dots
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(statusInk.copy(alpha = 0.35f)))
                                    Box(Modifier.width(12.dp).height(5.dp).clip(CircleShape).background(statusInk))
                                    Box(Modifier.size(5.dp).clip(CircleShape).background(statusInk.copy(alpha = 0.35f)))
                                }

                                // Frosted One UI Bottom Dock
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .background(
                                            if (wallpaper.isDark) Color.White.copy(alpha = 0.11f)
                                            else Color.White.copy(alpha = 0.56f)
                                        )
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = if (wallpaper.isDark) 0.18f else 0.72f),
                                            RoundedCornerShape(22.dp)
                                        )
                                        .padding(vertical = 8.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    OneUiDockIcon(Icons.Rounded.Phone, Color(0xFF22C55E))
                                    OneUiDockIcon(Icons.Rounded.ChatBubble, Color(0xFF3B82F6))
                                    OneUiDockIcon(Icons.Rounded.Album, Color(0xFF111827), Color(0xFFCCFF00))
                                    OneUiDockIcon(Icons.Rounded.CameraAlt, Color(0xFFEF4444))
                                }
                            }
                        } else {
                            // SAMSUNG ONE UI 7 / 8 LOCK SCREEN + LIVE NOW BAR PREVIEW!
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = statusInk.copy(alpha = 0.75f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = clockTime,
                                    color = statusInk,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 48.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = (-1.5).sp
                                )
                                Text(
                                    text = dateStamp,
                                    color = statusInk.copy(alpha = 0.82f),
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                // Lock Screen Widget Placement
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    widgetPreviewContent()
                                }

                                // Live Synced Lyric Whisper on Lock Screen
                                if (activeLyricLine.isNotBlank()) {
                                    Text(
                                        text = activeLyricLine.substringBefore("|||").trim(),
                                        color = statusInk.copy(alpha = 0.85f),
                                        fontFamily = tokens.bodyFont,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        softWrap = false,
                                    )
                                }

                                // Authentic One UI 7 / 8 Bottom "Now Bar" Pill
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth(0.92f)
                                        .clip(CircleShape)
                                        .background(
                                            if (wallpaper.isDark) Color(0xCC111622)
                                            else Color(0xE8FFFFFF)
                                        )
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = if (wallpaper.isDark) 0.22f else 0.85f),
                                            CircleShape
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1F2937))
                                    ) {
                                        if (!track?.artUri.isNullOrBlank()) {
                                            AsyncImage(
                                                model = track?.artUri,
                                                contentDescription = null,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.GraphicEq,
                                                contentDescription = null,
                                                tint = Color(0xFF38BDF8),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track?.title?.ifBlank { "Midnight Velvet" } ?: "Midnight Velvet",
                                            color = if (wallpaper.isDark) Color.White else Color(0xFF111827),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                        Text(
                                            text = track?.artist?.ifBlank { "BOUNZE Studio" } ?: "BOUNZE Studio",
                                            color = if (wallpaper.isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            softWrap = false,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = null,
                                        tint = if (wallpaper.isDark) Color.White else Color(0xFF111827),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Icon(
                                        imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (wallpaper.isDark) Color(0xFF38BDF8) else Color(0xFF2563EB),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = if (wallpaper.isDark) Color.White else Color(0xFF111827),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom One UI Gesture Handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(96.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(statusInk.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
private fun OneUiSquircleAppIcon(
    label: String,
    icon: ImageVector,
    bg: Color,
    tint: Color,
    labelColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(bg)
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = label,
            color = labelColor,
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun OneUiDockIcon(
    icon: ImageVector,
    bg: Color,
    tint: Color = Color.White
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(bg)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}
