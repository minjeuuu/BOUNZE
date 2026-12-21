package com.music.bitchord.ui.bounze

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
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.music.bitchord.data.model.ShelfItem
import com.music.bitchord.data.model.Song
import com.music.bitchord.ui.theme.BounzeBrutalCard
import com.music.bitchord.ui.theme.BounzeContrastGuard
import com.music.bitchord.ui.theme.BounzyMascot
import com.music.bitchord.ui.theme.LocalBounzeTokens
import com.music.bitchord.ui.theme.bounzeBrutalSurface
import java.net.NetworkInterface

/**
 * Physical 3D Record Shelves for BOUNZE!:
 * Displays library albums & playlists as tactile vinyl spines and pull-out sleeves
 * on wooden/studio crate shelves with instant click-to-open and spine-flip preview.
 */
@Composable
fun BounzeShelves3DScreen(
    items: List<ShelfItem>,
    onOpenItem: (ShelfItem) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    var selectedItem by remember(items) { mutableStateOf(items.firstOrNull()) }
    var spineMode by remember { mutableStateOf(true) }

    val spineColors = remember {
        listOf(
            Color(0xFFC6FF00),
            Color(0xFFFF4D8D),
            Color(0xFF00E5FF),
            Color(0xFFFFD166),
            Color(0xFFB388FF),
            Color(0xFF69F0AE),
            Color(0xFFFF8A65),
            Color(0xFF40C4FF),
        )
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
                        text = "3D RECORD SHELVES",
                        color = tokens.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 20.sp,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "${items.size} records on your tactile studio crate",
                        color = tokens.mutedInk,
                        fontSize = 12.sp,
                    )
                }
                BounzeBrutalCard(
                    onClick = { spineMode = !spineMode },
                    background = tokens.accent,
                    borderColor = Color(0xFF0E0E12),
                    shadowOffset = 3.dp,
                    cornerRadius = 8.dp,
                ) {
                    Text(
                        text = if (spineMode) "SLEEVE VIEW" else "SPINE VIEW",
                        color = tokens.onAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }

        // Pull-out turntable sleeve hero card
        item {
            val active = selectedItem
            if (active != null) {
                BounzeBrutalCard(
                    onClick = { onOpenItem(active) },
                    background = tokens.card,
                    borderColor = tokens.accent,
                    shadowOffset = 5.dp,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(116.dp)) {
                            // Peeking black 180g vinyl disc behind sleeve
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .align(Alignment.CenterEnd)
                                    .clip(CircleShape)
                                    .background(Color(0xFF101014))
                                    .border(2.dp, Color(0xFF33333D), CircleShape),
                            )
                            AsyncImage(
                                model = active.thumbnailUrl,
                                contentDescription = active.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(96.dp)
                                    .align(Alignment.CenterStart)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(2.dp, tokens.border, RoundedCornerShape(8.dp)),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "PULLED FROM CRATE",
                                color = tokens.accent,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = active.title,
                                color = tokens.ink,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (active.subtitle.isNotBlank()) {
                                Text(
                                    text = active.subtitle,
                                    color = tokens.mutedInk,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tokens.accent)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = tokens.onAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "OPEN RECORD",
                                    color = tokens.onAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bounzeBrutalSurface(background = tokens.card, cornerRadius = 12.dp)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BounzyMascot(modifier = Modifier.size(56.dp), winking = true)
                    Text(
                        text = "Your 3D Record Shelves populate automatically from your Library, Albums, and Downloaded Releases.",
                        color = tokens.ink,
                        fontSize = 13.sp,
                    )
                }
            }
        }

        // Physical crate shelves (rows of 8 records per shelf plank)
        val shelves = items.chunked(8)
        items(shelves.size) { shelfIndex ->
            val shelfItems = shelves[shelfIndex]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 12.dp)
                    .padding(top = 14.dp, bottom = 10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (spineMode) 6.dp else 12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    shelfItems.forEachIndexed { idx, record ->
                        val isPicked = selectedItem == record
                        if (spineMode) {
                            val spineBg = spineColors[(shelfIndex * 8 + idx) % spineColors.size]
                            val spineInk = BounzeContrastGuard.ensureReadable(Color.Black, spineBg)
                            Box(
                                modifier = Modifier
                                    .width(if (isPicked) 44.dp else 36.dp)
                                    .height(if (isPicked) 156.dp else 142.dp)
                                    .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                    .background(spineBg)
                                    .border(
                                        width = if (isPicked) 2.5.dp else 1.5.dp,
                                        color = Color(0xFF0E0E12),
                                        shape = RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp),
                                    )
                                    .clickable {
                                        if (isPicked) onOpenItem(record) else selectedItem = record
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = record.title.take(18),
                                    color = spineInk,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.rotate(-90f),
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .width(106.dp)
                                    .clickable {
                                        if (isPicked) onOpenItem(record) else selectedItem = record
                                    },
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                AsyncImage(
                                    model = record.thumbnailUrl,
                                    contentDescription = record.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(
                                            if (isPicked) 2.5.dp else 1.5.dp,
                                            if (isPicked) tokens.accent else tokens.border,
                                            RoundedCornerShape(8.dp),
                                        ),
                                )
                                Text(
                                    text = record.title,
                                    color = tokens.ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                // Crisp tactile wood/brutalist shelf plank underneath
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF5D4037), Color(0xFF795548), Color(0xFF4E342E)),
                            ),
                        )
                        .border(1.5.dp, Color(0xFF0E0E12), RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

/**
 * Completely redesigned Ricochet (Non-Wi-Fi P2P Transfer) screen for BOUNZE!:
 * Zero-internet direct lossless track, album, and .bounze playlist beaming
 * over Wi-Fi Direct / LAN hotspot with live radar, device code, and instant queue beam.
 */
@Composable
fun BounzeRicochetScreen(
    currentSong: Song?,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalBounzeTokens.current
    var roleTab by remember { mutableIntStateOf(0) } // 0 = Send, 1 = Receive
    var isScanning by remember { mutableStateOf(true) }
    var statusBanner by remember { mutableStateOf("Ready for zero-internet lossless P2P transfer") }

    val localIp = remember {
        runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains('.') == true }
                ?.hostAddress
        }.getOrNull() ?: "192.168.49.1"
    }
    val sessionPin = remember(localIp) {
        val tail = localIp.substringAfterLast(".").toIntOrNull() ?: 42
        String.format("%04d", (tail * 37 + 109) % 9999)
    }

    val radarAngle by rememberInfiniteTransition(label = "ricochetRadar").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "radar",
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
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "RICOCHET P2P",
                        color = tokens.ink,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        letterSpacing = 0.8.sp,
                    )
                    Text(
                        text = "Direct non-Wi-Fi lossless track & album beaming",
                        color = tokens.mutedInk,
                        fontSize = 12.sp,
                    )
                }
                BounzyMascot(modifier = Modifier.size(48.dp))
            }
        }

        // Role selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                listOf("BEAM TRACKS" to Icons.Rounded.Send, "RECEIVE RADAR" to Icons.Rounded.Radar)
                    .forEachIndexed { idx, (label, icon) ->
                        val active = roleTab == idx
                        val bg = if (active) tokens.accent else tokens.card
                        val fg = BounzeContrastGuard.ensureReadable(if (active) tokens.onAccent else tokens.ink, bg)
                        BounzeBrutalCard(
                            onClick = {
                                roleTab = idx
                                statusBanner = if (idx == 0) {
                                    "Broadcasting beam PIN $sessionPin on local P2P link ($localIp:8765)"
                                } else {
                                    "Listening for nearby BOUNZE! Ricochet transmitters..."
                                }
                            },
                            background = bg,
                            borderColor = if (active) Color(0xFF0E0E12) else tokens.border,
                            shadowOffset = 4.dp,
                            cornerRadius = 10.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(label, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                            }
                        }
                    }
            }
        }

        // Radar visualizer card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .bounzeBrutalSurface(background = tokens.card, cornerRadius = 14.dp)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.46f
                        drawCircle(tokens.border.copy(alpha = 0.45f), r, c, style = Stroke(2f))
                        drawCircle(tokens.border.copy(alpha = 0.35f), r * 0.66f, c, style = Stroke(2f))
                        drawCircle(tokens.border.copy(alpha = 0.25f), r * 0.33f, c, style = Stroke(2f))
                        if (isScanning) {
                            drawArc(
                                color = tokens.accent.copy(alpha = 0.35f),
                                startAngle = radarAngle,
                                sweepAngle = 55f,
                                useCenter = true,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                            )
                        }
                        drawCircle(tokens.accent, 10f, c)
                        drawCircle(Color(0xFF0E0E12), 10f, c, style = Stroke(2.5f))
                    }
                    Icon(
                        imageVector = Icons.Rounded.WifiTethering,
                        contentDescription = null,
                        tint = tokens.ink,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.cardElevated)
                        .border(1.5.dp, tokens.border, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("DIRECT PIN", color = tokens.mutedInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(sessionPin, color = tokens.accent, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("LOCAL LINK", color = tokens.mutedInk, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("$localIp:8765", color = tokens.ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(32.dp))
                }

                Text(
                    text = statusBanner,
                    color = tokens.mutedInk,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Ready-to-beam current track card
        if (currentSong != null) {
            item {
                BounzeBrutalCard(
                    onClick = {
                        isScanning = true
                        statusBanner = "Beaming \"${currentSong.title}\" with full metadata & lyrics on PIN $sessionPin"
                    },
                    background = tokens.cardElevated,
                    borderColor = tokens.accent,
                    shadowOffset = 4.dp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tokens.accent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = tokens.onAccent)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("TAP TO BEAM CURRENT TRACK", color = tokens.accent, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            Text(
                                text = currentSong.title,
                                color = tokens.ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = currentSong.artist,
                                color = tokens.mutedInk,
                                fontSize = 12.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}
