package com.music.bitchord.ui.bounze

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.Song
import com.music.bitchord.data.settings.AppSettings
import com.music.bitchord.data.settings.BounzeFontPairing
import com.music.bitchord.data.settings.BounzePalette
import com.music.bitchord.data.settings.NowPlayingLayout
import com.music.bitchord.ui.player.BounzeSeekbarRouter
import com.music.bitchord.ui.player.BounzeSeekbarStyle
import com.music.bitchord.ui.player.nowPlayingLayoutLabel
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import com.music.bitchord.ui.theme.buildBounzeTokens
import com.music.bitchord.widget.MediaWidgetWide
import kotlin.math.sin

/**
 * BOUNZE! Neo-Editorial Brutalism Studio:
 * Live switcher for all 9 WCAG-verified BOUNZE! palettes, Neo-Brutalism framing,
 * redesigned Stage Styles (Vinyl, Tape Deck, Poster, Picture LP, CD Jewel, Walkman,
 * Neo-Brutal Art, Live Audio Visualizers), and Karaoke vocal removal toggle.
 */
@Composable
fun BounzeStudioScreen(
    currentSong: Song?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val activePalette by AppSettings.bounzePalette.collectAsStateWithLifecycle()
    val neobrutal by AppSettings.bounzeNeobrutalism.collectAsStateWithLifecycle()
    val activeFontPairing by AppSettings.bounzeFontPairing.collectAsStateWithLifecycle()
    val triLineLyrics by AppSettings.triLineLyricsEnabled.collectAsStateWithLifecycle()
    val activeLayout by AppSettings.nowPlayingLayout.collectAsStateWithLifecycle()
    val activeSeekbarId by AppSettings.bounzeSeekbarStyle.collectAsStateWithLifecycle()
    var seekbarDemoProgress by remember { mutableFloatStateOf(0.58f) }
    val karaokeMode by AppSettings.karaokeVocalRemoval.collectAsStateWithLifecycle()

    var selectedStagePreview by remember { mutableIntStateOf(0) }
    var selectedMascotIndex by remember { mutableIntStateOf(0) }
    var selectedVisualizerIndex by remember { mutableIntStateOf(0) }
    val allMoods = remember { BounzyMood.entries }
    val allVisualizers = remember { VisualizerRegistry.geometries }
    val spin by rememberInfiniteTransition(label = "stageSpin").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7500, easing = LinearEasing), RepeatMode.Restart),
        label = "spin",
    )
    val wavePhase by rememberInfiniteTransition(label = "vizWave").animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "wave",
    )

    val stageCards = listOf(
        "Picture-Disc LP" to NowPlayingLayout.VINYL,
        "Classic Vinyl" to NowPlayingLayout.VINYL,
        "Tape Deck Pro" to NowPlayingLayout.TAPE_DECK,
        "Editorial Poster" to NowPlayingLayout.POSTER,
        "CD Jewel Discman" to NowPlayingLayout.DEFAULT,
        "Clear Walkman" to NowPlayingLayout.TAPE_DECK,
        "Neo-Brutal Art" to NowPlayingLayout.POSTER,
        "Live Spectrum Lab" to NowPlayingLayout.DEFAULT,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "BOUNZE! STUDIO",
                        color = tokens.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "Palettes, bundled fonts, 34 stages, mascots & Tri-Line lyrics",
                        color = tokens.mutedInk,
                        fontSize = 12.sp,
                    )
                }
                BounzeBNoteMark(modifier = Modifier.size(42.dp))
            }
        }

        // Neo-Brutalism, Tri-Line Lyrics & Karaoke quick switches
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 12.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Neo-Editorial Brutalism", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Solid matte slabs, crisp borders & tactile offset shadows", color = tokens.mutedInk, fontSize = 11.sp)
                    }
                    Switch(checked = neobrutal, onCheckedChange = AppSettings::setBounzeNeobrutalism)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tri-Line Lyrics Stack", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Original line, romanization & translation stacked together", color = tokens.mutedInk, fontSize = 11.sp)
                    }
                    Switch(checked = triLineLyrics, onCheckedChange = AppSettings::setTriLineLyricsEnabled)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Karaoke Instrumental Focus", color = tokens.ink, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text("Phase-coherent vocal suppression for sing-along sessions", color = tokens.mutedInk, fontSize = 11.sp)
                    }
                    Switch(checked = karaokeMode, onCheckedChange = AppSettings::setKaraokeVocalRemoval)
                }
            }
        }

        // 9 Custom Bundled BOUNZE! Font Pairings
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("TYPOGRAPHY PAIRINGS (28 BUNDLED FONTS)", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BounzeFontPairing.entries.forEach { pairing ->
                        val active = activeFontPairing == pairing
                        val bg = if (active) tokens.accent else tokens.card
                        val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = { AppSettings.setBounzeFontPairing(pairing) },
                            background = bg,
                            borderColor = if (active) Color(0xFF0E0E12) else tokens.border,
                            shadowOffset = 3.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Text(
                                text = pairing.label,
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
        }

        // 60+ Animated Bounzy Mascot Stage Preview
        item {
            val activeMood = allMoods[selectedMascotIndex % allMoods.size]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(background = tokens.card, borderColor = tokens.border, cornerRadius = 12.dp)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ANIMATED BOUNZY CAST (${allMoods.size} MOODS)", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        Text(
                            text = activeMood.name.replace('_', ' '),
                            color = tokens.mutedInk,
                            fontSize = 11.sp,
                        )
                    }
                    BounzeMascotCanvas(
                        mood = activeMood,
                        accentColor = tokens.accent,
                        secondaryColor = tokens.accentSecondary,
                        forceLightRim = tokens.isDark,
                        beatPulse = (sin(wavePhase) * 0.5f + 0.5f),
                        modifier = Modifier.size(72.dp),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allMoods.forEachIndexed { idx, mood ->
                        val sel = idx == selectedMascotIndex
                        val bg = if (sel) tokens.accent else tokens.cardElevated
                        val fg = BounzeContrastGuard.ensureReadable(if (sel) tokens.onAccent else tokens.ink, bg)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(bg)
                                .border(1.5.dp, if (sel) Color(0xFF0E0E12) else tokens.border, RoundedCornerShape(8.dp))
                                .clickable { selectedMascotIndex = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = mood.name.replace('_', ' '),
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        }

        // 9 Curated BOUNZE! Palettes
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text("BOUNZE! COLOR PALETTES", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BounzePalette.entries.forEach { pal ->
                        val preview = buildBounzeTokens(
                            palette = pal,
                            darkTheme = pal.isDarkDefault,
                            amoled = pal == BounzePalette.AMOLED_INK,
                            neobrutalism = true,
                        )
                        val selected = activePalette == pal
                        BounzeBrutalCard(
                            onClick = { AppSettings.setBounzePalette(pal) },
                            background = preview.card,
                            borderColor = if (selected) preview.accent else preview.border,
                            shadowOffset = 4.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.width(136.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(preview.accent).border(1.5.dp, preview.ink, CircleShape))
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(preview.accentSecondary).border(1.5.dp, preview.ink, CircleShape))
                                    Box(Modifier.size(20.dp).clip(CircleShape).background(preview.canvas).border(1.5.dp, preview.ink, CircleShape))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = pal.label,
                                        color = preview.ink,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = preview.accent, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Redesigned BOUNZE! & BOUNZE! Realistic Stage Styles + Live Visualizer Preview
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text("STAGES & REAL-TIME VISUALIZERS", color = tokens.ink, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }

                // Live interactive stage preview frame
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .bounzeBrutalSurface(
                            background = Color(0xFF0E1016),
                            borderColor = tokens.accent,
                            shadowOffset = 5.dp,
                            cornerRadius = 14.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val stageName = stageCards[selectedStagePreview].first
                    when (selectedStagePreview) {
                        0, 1 -> {
                            // Ultra-realistic circular Picture-Disc LP / 180g Vinyl with micro-grooves & metallic tonearm
                            Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .rotate(spin)
                                        .clip(CircleShape)
                                        .background(Color(0xFF141418))
                                        .border(3.dp, tokens.accent, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (currentSong?.thumbnailUrl != null && selectedStagePreview == 0) {
                                        AsyncImage(
                                            model = currentSong.thumbnailUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        )
                                    }
                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                        val c = Offset(size.width / 2f, size.height / 2f)
                                        for (step in 1..6) {
                                            drawCircle(
                                                Color.White.copy(alpha = 0.14f),
                                                radius = size.minDimension * (0.18f + step * 0.052f),
                                                center = c,
                                                style = Stroke(1f),
                                            )
                                        }
                                        drawCircle(tokens.accent, radius = size.minDimension * 0.14f, center = c)
                                        drawCircle(Color.Black, radius = size.minDimension * 0.045f, center = c)
                                    }
                                }
                            }
                        }
                        2, 5 -> {
                            // Tactile Cassette Tape Deck / Clear Walkman reels
                            Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                                drawRoundRect(
                                    color = if (selectedStagePreview == 5) Color(0xFF1E293B) else Color(0xFF1A1B22),
                                    cornerRadius = CornerRadius(18f, 18f),
                                )
                                drawRoundRect(
                                    color = tokens.accent,
                                    cornerRadius = CornerRadius(18f, 18f),
                                    style = Stroke(4f),
                                )
                                val r = size.minDimension * 0.18f
                                val leftC = Offset(size.width * 0.30f, size.height * 0.52f)
                                val rightC = Offset(size.width * 0.70f, size.height * 0.52f)
                                listOf(leftC, rightC).forEach { c ->
                                    drawCircle(Color(0xFF090A0D), r * 1.45f, c)
                                    drawCircle(tokens.accent, r, c, style = Stroke(3.5f))
                                    for (spoke in 0..5) {
                                        val a = Math.toRadians((spin + spoke * 60f).toDouble())
                                        drawLine(
                                            Color.White,
                                            c,
                                            Offset(c.x + (kotlin.math.cos(a) * r).toFloat(), c.y + (kotlin.math.sin(a) * r).toFloat()),
                                            strokeWidth = 3f,
                                        )
                                    }
                                }
                            }
                        }
                        7 -> {
                            // Real-Time 28-bar Neobrutalist FFT Spectrum Visualizer
                            Canvas(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                                val bars = 24
                                val barW = (size.width / bars) * 0.68f
                                val gap = (size.width / bars) * 0.32f
                                for (i in 0 until bars) {
                                    val amp = ((sin(wavePhase + i * 0.45f) + 1f) * 0.38f + 0.18f).coerceIn(0.15f, 0.96f)
                                    val bh = size.height * amp
                                    val x = i * (barW + gap)
                                    drawRoundRect(
                                        color = if (i % 3 == 0) tokens.accent else tokens.accentSecondary,
                                        topLeft = Offset(x, size.height - bh),
                                        size = Size(barW, bh),
                                        cornerRadius = CornerRadius(4f, 4f),
                                    )
                                }
                            }
                        }
                        else -> {
                            // Editorial Poster / CD Jewel / Neo-Brutal Art stage
                            Row(
                                modifier = Modifier.fillMaxSize().padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(132.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(tokens.accent)
                                        .border(3.dp, Color.White, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (currentSong?.thumbnailUrl != null) {
                                        AsyncImage(
                                            model = currentSong.thumbnailUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        BounzeMascotCanvas(
                                            mood = BounzyMood.LISTENING_VIBE,
                                            accentColor = tokens.accent,
                                            secondaryColor = tokens.accentSecondary,
                                            modifier = Modifier.size(92.dp),
                                        )
                                    }
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(stageName.uppercase(), color = tokens.accent, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                    Text(
                                        text = currentSong?.title ?: "BOUNZE! Hi-Res Audio",
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp,
                                        maxLines = 2,
                                    )
                                    Text(
                                        text = currentSong?.artist ?: "Neo-Editorial Brutalism Stage",
                                        color = Color(0xFFB4B8C4),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Bottom-right active label pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(tokens.accent)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stageName,
                            color = tokens.onAccent,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                        )
                    }
                }

                // All 34 Now Playing Stage Styles (immediately applies live!)
                Text(
                    text = "ALL ${NowPlayingLayout.entries.size} NOW PLAYING STAGES",
                    color = tokens.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NowPlayingLayout.entries.forEachIndexed { idx, layout ->
                        val active = activeLayout == layout
                        val bg = if (active) tokens.accent else tokens.card
                        val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = {
                                selectedStagePreview = idx % stageCards.size
                                AppSettings.setNowPlayingLayout(layout)
                            },
                            background = bg,
                            borderColor = if (active) Color(0xFF0E0E12) else tokens.border,
                            shadowOffset = 3.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Text(
                                text = nowPlayingLayoutLabel(layout),
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }

                Text(
                    text = "Active Now Playing Stage: ${nowPlayingLayoutLabel(activeLayout)}",
                    color = tokens.mutedInk,
                    fontSize = 11.sp,
                )

                // Live 16-Style BOUNZE! Custom Seekbar Studio
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "CUSTOM SEEKBAR STYLES (${BounzeSeekbarStyle.entries.size} LIVE SCRUBBERS)",
                    color = tokens.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounzeBrutalSurface(
                            background = tokens.card,
                            borderColor = tokens.accent,
                            shadowOffset = 3.dp,
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val activeSeekbar = BounzeSeekbarStyle.fromId(activeSeekbarId)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = activeSeekbar.label,
                                color = tokens.ink,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = activeSeekbar.tagline,
                                color = tokens.mutedInk,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BounzeSeekbarRouter(
                            styleId = activeSeekbarId,
                            progress = seekbarDemoProgress,
                            isPlaying = true,
                            accent = tokens.accent,
                            ink = tokens.ink,
                            onScrub = { seekbarDemoProgress = it },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BounzeSeekbarStyle.entries.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            pair.forEach { sb ->
                                val active = activeSeekbarId == sb.id
                                val bg = if (active) tokens.accent else tokens.cardElevated
                                val fg = BounzeContrastGuard.ensureReadable(
                                    if (active) Color(0xFF0E0E12) else tokens.ink,
                                    bg,
                                )
                                BounzeBrutalCard(
                                    onClick = { AppSettings.setBounzeSeekbarStyle(sb.id) },
                                    background = bg,
                                    borderColor = if (active) Color(0xFF0E0E12) else tokens.border,
                                    shadowOffset = 2.dp,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = sb.label,
                                        color = fg,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    )
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Live 32-Style BOUNZE! Visualizer Lab
                val activeGeom = allVisualizers[selectedVisualizerIndex % allVisualizers.size]
                val syntheticBins = List(32) { i ->
                    ((sin(wavePhase * 1.4f + i * 0.42f) + 1f) * 0.42f + 0.14f).coerceIn(0.1f, 0.98f)
                }
                val liveTelemetry = AudioTelemetry(
                    fftBins = syntheticBins,
                    waveform = syntheticBins.map { (it - 0.5f) * 1.8f },
                    leftVu = (sin(wavePhase) * 0.35f + 0.55f).coerceIn(0.1f, 1f),
                    rightVu = (sin(wavePhase + 0.7f) * 0.35f + 0.55f).coerceIn(0.1f, 1f),
                    bassEnergy = syntheticBins.take(6).average().toFloat(),
                    midEnergy = syntheticBins.drop(6).take(12).average().toFloat(),
                    trebleEnergy = syntheticBins.drop(18).average().toFloat(),
                    overallEnergy = syntheticBins.average().toFloat(),
                    beatPulse = (sin(wavePhase * 2f) * 0.5f + 0.5f),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "LIVE VISUALIZER LAB (${allVisualizers.size} NEO-BRUTAL VISUALIZERS)",
                    color = tokens.ink,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .bounzeBrutalSurface(
                            background = Color(0xFF0C0D12),
                            borderColor = tokens.accent,
                            shadowOffset = 4.dp,
                            cornerRadius = 14.dp,
                        ),
                ) {
                    VisualizerCanvas(
                        config = VisualizerConfig(geometryId = activeGeom.id),
                        telemetry = liveTelemetry,
                        isPlaying = true,
                        reducedMotion = false,
                        bpm = 122,
                        trackTitle = currentSong?.title ?: "BOUNZE!",
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allVisualizers.forEachIndexed { idx, geom ->
                        val active = idx == selectedVisualizerIndex
                        val bg = if (active) tokens.accent else tokens.card
                        val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = { selectedVisualizerIndex = idx },
                            background = bg,
                            borderColor = if (active) Color(0xFF0E0E12) else tokens.border,
                            shadowOffset = 3.dp,
                            cornerRadius = 8.dp,
                        ) {
                            Text(
                                text = geom.name,
                                color = fg,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                BounzeBrutalCard(
                    onClick = { AppSettings.resetOnboarding() },
                    background = tokens.accentSecondary,
                    borderColor = Color(0xFF111114),
                    shadowOffset = 4.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "LAUNCH 9-STEP BOUNZE! WALKTHROUGH",
                            color = BounzeContrastGuard.ensureReadable(Color(0xFF111114), tokens.accentSecondary),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                val studioCtx = LocalContext.current
                BounzeBrutalCard(
                    onClick = {
                        BounzeCoachMarkStore.resetAll(studioCtx)
                        Toast.makeText(studioCtx, "Interactive Arrow Guides reset! Return to Home to view.", Toast.LENGTH_SHORT).show()
                    },
                    background = tokens.accent,
                    borderColor = Color(0xFF111114),
                    shadowOffset = 4.dp,
                    cornerRadius = 10.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "REPLAY INTERACTIVE ARROW GUIDES",
                            color = tokens.onAccent,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Completely redesigned BOUNZE! Widget Studio:
 * Shows crisp, zero-distortion interactive previews of BOUNZE! home-screen widgets
 * (Neo-Brutal Deck, Vinyl Turntable, Cassette Tape, Bounzy Companion, Lyric Poster)
 * with 1-tap direct home-screen pinning on Android O+.
 */
@Composable
fun BounzeWidgetStudioScreen(
    currentSong: Song?,
    isPlaying: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    val context = LocalContext.current
    var selectedStyle by remember { mutableIntStateOf(0) }

    val styles = listOf(
        "Neo-Brutal Deck" to "Crisp 2dp borders, live cover art & transport",
        "Spinning Vinyl" to "1:1 circular picture-disc LP on your home screen",
        "Cassette Deck" to "Dual-reel analog cassette with track stamp",
        "Bounzy Companion" to "Animated Bounzy mascot synced with live playback",
        "Editorial Lyric Poster" to "Bold high-contrast Tri-Line typography card",
        "Oversized Picture LP" to "Edge-to-edge pressed record disc widget",
        "CD Jewel Case" to "Clear polycarbonate disc spine & tray card",
        "Clear Walkman" to "Translucent portable cassette window widget",
        "Click-Wheel Classic" to "Retro metallic wheel & LCD display deck",
        "Boombox Stereo" to "Twin-woofer boombox speaker strip",
        "MiniDisc Caddy" to "90s metallic shutter disc mini-player",
        "Swiss Print Grid" to "Asymmetric Swiss typographic music tile",
        "Halftone Risograph" to "Print-dot halftone album poster widget",
        "Acid Lime Slab" to "High-contrast lime ink bar with big controls",
        "Cream Paper Card" to "Warm editorial off-white card with hard shadow",
        "AMOLED Pitch Pill" to "Zero-glow pure black OLED transport pill",
        "Twin Analog VU" to "Dual warm backlit studio decibel needles",
        "Live Spectrum Bars" to "Real-time equalizer bars under cover art",
        "CRT Oscilloscope" to "Phosphor green Lissajous audio wave widget",
        "Dot Matrix OLED" to "Retro amber/green pixel scrolling ticker",
        "DJ Bounzy Decks" to "Bounzy on twin spinning turntables",
        "Crown Bounzy Recap" to "Daily listening minutes & streak badge",
        "Chill Bounzy Lounge" to "Headphone-vibing mascot compact square",
        "Tri-Line Lyrics Card" to "Original + Romanization + Translation tile",
        "Karaoke Booth Tile" to "Quick vocal-focus toggle & sing-along card",
        "3D Globe Tuner" to "1-tap World Radio & Live TV launcher tile",
        "World Radio Dial" to "Analog FM frequency strip for global stations",
        "3D Record Spine" to "Physical vinyl shelf spine quick-play strip",
        "Photocard Sleeve" to "Collector photocard frame with corner glint",
        "Instant Polaroid" to "Classic film print border with track stamp",
        "Hi-Fi VHS Slipcase" to "Retro video-tape spine album card",
        "Handheld Cartridge" to "Arcade audio pak cartridge mini-widget",
        "Studio Mastering Rack" to "19-inch rack faceplate with sample-rate badge",
        "Fidelity Score Gauge" to "Live 100-point Audio Signal Path widget",
        "USB DAC Status Deck" to "Bit-perfect hardware sample-rate indicator",
        "Bounceback Weekly" to "Top song & minutes listening card",
        "Open Aux Room Card" to "Live synchronized party room quick-join tile",
        "Ricochet P2P Beam" to "1-tap offline track & album beaming tile",
        "Kinetic Type Banner" to "Giant scrolling artist & track typography",
        "Neon Jukebox Arch" to "Cathedral arch jukebox glowing title strip",
        "Liner Notes Spread" to "Two-column open album booklet widget",
        "Iconic B-Note Mini" to "Ultra-compact B-note play/pause launcher",
    )

    fun pinWidgetToHome() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, MediaWidgetWide::class.java)
            if (mgr.isRequestPinAppWidgetSupported) {
                mgr.requestPinAppWidget(provider, null, null)
                return
            }
        }
        Toast.makeText(context, "Long-press your home screen and add the BOUNZE! widget.", Toast.LENGTH_LONG).show()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(tokens.canvas),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WIDGET STUDIO",
                        color = tokens.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "Zero-distortion Neo-Brutalist home widgets",
                        color = tokens.mutedInk,
                        fontSize = 12.sp,
                    )
                }
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(32.dp))
            }
        }

        // Live Widget Preview Canvas
        item {
            val songTitle = currentSong?.title ?: "Midnight Groove"
            val songArtist = currentSong?.artist ?: "BOUNZE! Hi-Res Studio"
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(
                        background = Brush.linearGradient(listOf(tokens.card, tokens.cardElevated)).let { tokens.card },
                        borderColor = tokens.accent,
                        shadowOffset = 5.dp,
                        cornerRadius = 16.dp,
                    )
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left visual slot adapts across all 42 widget styles
                    when (selectedStyle % 4) {
                        1 -> Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF101014))
                                .border(2.5.dp, tokens.accent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (currentSong?.thumbnailUrl != null) {
                                AsyncImage(
                                    model = currentSong.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                                )
                            }
                            Box(Modifier.size(16.dp).clip(CircleShape).background(tokens.accent).border(2.dp, Color.Black, CircleShape))
                        }
                        3 -> {
                            val moods = remember { BounzyMood.entries }
                            BounzeMascotCanvas(
                                mood = moods[selectedStyle % moods.size],
                                accentColor = tokens.accent,
                                secondaryColor = tokens.accentSecondary,
                                forceLightRim = tokens.isDark,
                                modifier = Modifier.size(76.dp),
                            )
                        }
                        else -> Box(
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(tokens.accent)
                                .border(2.dp, Color(0xFF0E0E12), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (currentSong?.thumbnailUrl != null) {
                                AsyncImage(
                                    model = currentSong.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                BounzeBNoteMark(modifier = Modifier.size(48.dp))
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "BOUNZE! - ${styles[selectedStyle].first.uppercase()}",
                            color = tokens.accent,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                        )
                        Text(
                            text = songTitle,
                            color = tokens.ink,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = songArtist,
                            color = tokens.mutedInk,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(22.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.accent)
                                    .border(1.5.dp, Color(0xFF0E0E12), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = tokens.onAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Icon(Icons.Rounded.SkipNext, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Widget style cards
        items(styles.size) { idx ->
            val (title, subtitle) = styles[idx]
            val active = selectedStyle == idx
            BounzeBrutalCard(
                onClick = { selectedStyle = idx },
                background = if (active) tokens.cardElevated else tokens.card,
                borderColor = if (active) tokens.accent else tokens.border,
                shadowOffset = 3.dp,
                cornerRadius = 10.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, color = tokens.ink, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        Text(subtitle, color = tokens.mutedInk, fontSize = 12.sp)
                    }
                    if (active) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = tokens.accent)
                    }
                }
            }
        }

        // 1-tap pin button
        item {
            BounzeBrutalCard(
                onClick = ::pinWidgetToHome,
                background = tokens.accent,
                borderColor = Color(0xFF0E0E12),
                shadowOffset = 4.dp,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.AddToHomeScreen, contentDescription = null, tint = tokens.onAccent)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "PIN BOUNZE! WIDGET TO HOME SCREEN",
                        color = tokens.onAccent,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                    )
                }
            }
        }
    }
}
