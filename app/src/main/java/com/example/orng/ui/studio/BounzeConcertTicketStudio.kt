package com.example.orng.ui.studio

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.orng.data.TrackEntity
import com.example.ui.theme.LocalOrngTokens
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Custom perforated Concert Ticket Shape with serrated top/bottom edges
 * and semicircular tear-off punch notches along the stub seam.
 */
class BounzePerforatedTicketShape(
    private val cornerRadius: Dp = 18.dp,
    private val notchRadius: Dp = 12.dp,
    private val stubFractionFromTop: Float = 0.72f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { cornerRadius.toPx() }
        val nr = with(density) { notchRadius.toPx() }
        val notchY = size.height * stubFractionFromTop
        val path = Path().apply {
            moveTo(r, 0f)
            lineTo(size.width - r, 0f)
            arcTo(Rect(size.width - 2 * r, 0f, size.width, 2 * r), -90f, 90f, false)
            lineTo(size.width, notchY - nr)
            arcTo(Rect(size.width - nr, notchY - nr, size.width + nr, notchY + nr), -90f, -180f, false)
            lineTo(size.width, size.height - r)
            arcTo(Rect(size.width - 2 * r, size.height - 2 * r, size.width, size.height), 0f, 90f, false)
            lineTo(r, size.height)
            arcTo(Rect(0f, size.height - 2 * r, 2 * r, size.height), 90f, 90f, false)
            lineTo(0f, notchY + nr)
            arcTo(Rect(-nr, notchY - nr, nr, notchY + nr), 90f, -180f, false)
            lineTo(0f, r)
            arcTo(Rect(0f, 0f, 2 * r, 2 * r), 180f, 90f, false)
            close()
        }
        return Outline.Generic(path)
    }
}

private data class TicketColorway(
    val name: String,
    val paperBg: Color,
    val ink: Color,
    val inkMuted: Color,
    val accent: Color,
    val stubBg: Color,
)

private val BounzeTicketColorways = listOf(
    TicketColorway("ACID PRESS", Color(0xFFFAF7EE), Color(0xFF111114), Color(0xFF475569), Color(0xFFCCFF00), Color(0xFFF0ECDF)),
    TicketColorway("MIDNIGHT VIP", Color(0xFF131620), Color(0xFFFAF9F6), Color(0xFF94A3B8), Color(0xFFCCFF00), Color(0xFF1B1F2E)),
    TicketColorway("VELVET ROSE", Color(0xFFFFF0F7), Color(0xFF1A0F18), Color(0xFF6B3A5A), Color(0xFFFF48B0), Color(0xFFFBE0EE)),
    TicketColorway("AMBER STAGE", Color(0xFF1E1710), Color(0xFFFEF3C7), Color(0xFFD6B982), Color(0xFFFFD84D), Color(0xFF2B2116)),
    TicketColorway("ARCTIC FOIL", Color(0xFFF0F9FF), Color(0xFF0F172A), Color(0xFF475569), Color(0xFF38BDF8), Color(0xFFE0F2FE)),
    TicketColorway("OBSIDIAN GOLD", Color(0xFF0D0E12), Color(0xFFF8FAFC), Color(0xFFA1A1AA), Color(0xFFF59E0B), Color(0xFF171920)),
)

/**
 * Interactive 3D-Tiltable Collectible Concert Ticket & Audio Pass Studio.
 * Displays the playing track or listening session as a tactile concert pass with
 * holographic foil glint, perforated stub, live audio specs, deterministic barcode, and 1080p PNG export.
 */
@Composable
fun BounzeConcertTicketStudioDialog(
    track: TrackEntity?,
    listenerName: String = "BOUNZE LISTENER",
    totalPlaysHint: Int = 1,
    onDismiss: () -> Unit,
    onShowToast: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var themeIdx by remember { mutableIntStateOf(0) }
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val animTiltX by animateFloatAsState(tiltX, spring(dampingRatio = 0.65f, stiffness = 240f), label = "ticket_tx")
    val animTiltY by animateFloatAsState(tiltY, spring(dampingRatio = 0.65f, stiffness = 240f), label = "ticket_ty")

    val cw = BounzeTicketColorways[themeIdx % BounzeTicketColorways.size]
    val title = track?.title?.ifBlank { "Live Studio Session" } ?: "Live Studio Session"
    val artist = track?.artist?.ifBlank { "BOUNZE! Audio" } ?: "BOUNZE! Audio"
    val album = track?.album?.ifBlank { "Master Edition" } ?: "Master Edition"
    val serialSeed = "${track?.id ?: title}|$artist"
    val serialCode = remember(serialSeed) {
        val h = abs(serialSeed.hashCode())
        String.format(Locale.US, "BNZ-%04d-%03X", h % 10000, (h ushr 8) and 0xFFF)
    }
    val dateStamp = remember {
        SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date()).uppercase(Locale.US)
    }
    val seatCode = remember(serialSeed) {
        val row = ('A' + (abs(serialSeed.hashCode()) % 18))
        val seat = (abs(serialSeed.hashCode() / 7) % 36) + 1
        "SEC 01 | ROW $row | SEAT $seat"
    }
    val specLine = remember(track) {
        if (track == null) "24-BIT | 48.0 KHZ | LOSSLESS"
        else "${track.codec.ifBlank { "PCM" }.uppercase(Locale.US)} | ${track.bitDepth}-BIT | ${(track.sampleRateHz / 1000f)} KHZ | ${track.bpm} BPM"
    }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xC8090A0F))
                .statusBarsPadding()
                .navigationBarsPadding()
                .clickable(onClick = onDismiss)
                .padding(14.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
                    .verticalScroll(rememberScrollState()),
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFCCFF00))
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(10.dp)),
                        ) {
                            Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                        }
                        Column {
                            Text("BOUNZE! AUDIO PASS", color = Color.White, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                            Text("DRAG TO TILT | COLLECTIBLE CONCERT TICKET", color = Color(0xFF94A3B8), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E2230))
                            .border(1.8.dp, Color(0xFF475569), CircleShape)
                            .clickable(onClick = onDismiss),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }

                // 3D Tiltable Perforated Ticket Card
                val ticketShape = remember { BounzePerforatedTicketShape() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(472.dp)
                        .graphicsLayer {
                            rotationX = animTiltX
                            rotationY = animTiltY
                            cameraDistance = 14f * density
                        }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragEnd = { tiltX = 0f; tiltY = 0f },
                                onDragCancel = { tiltX = 0f; tiltY = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    tiltY = (tiltY + dragAmount.x * 0.08f).coerceIn(-16f, 16f)
                                    tiltX = (tiltX - dragAmount.y * 0.08f).coerceIn(-14f, 14f)
                                },
                            )
                        }
                        .clip(ticketShape)
                        .background(cw.paperBg)
                        .border(2.8.dp, Color(0xFF111114), ticketShape),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top 72%: Concert Pass Main Body
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.72f)
                                .padding(16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(cw.accent)
                                        .border(1.6.dp, Color(0xFF111114), RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Text("ADMIT ONE | VIP SOUND", color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.sp, fontWeight = FontWeight.Black)
                                }
                                Text(dateStamp, color = cw.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }

                            // Cover Art + Holographic Foil Corner Seal
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(2.2.dp, cw.ink, RoundedCornerShape(12.dp)),
                            ) {
                                LayoutArtwork(track?.artUri, Modifier.fillMaxSize())
                                // Dynamic holographic tilt glare
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = (0.08f + abs(animTiltY) * 0.015f).coerceAtMost(0.32f)),
                                                    cw.accent.copy(alpha = 0.14f),
                                                    Color.Transparent,
                                                ),
                                                start = Offset(animTiltY * 14f, 0f),
                                                end = Offset(420f + animTiltY * 14f, 320f),
                                            ),
                                        ),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xDC111114))
                                        .border(1.2.dp, cw.accent, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 7.dp, vertical = 3.dp),
                                ) {
                                    Text("PLAYS: ${totalPlaysHint.coerceAtLeast(1)}", color = cw.accent, fontFamily = tokens.monoFont, fontSize = 8.5.sp, fontWeight = FontWeight.Black)
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = title.uppercase(Locale.US),
                                    color = cw.ink,
                                    fontFamily = tokens.displayFont,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = "$artist | $album",
                                    color = cw.inkMuted,
                                    fontFamily = tokens.bodyFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Text(
                                    text = specLine,
                                    color = cw.inkMuted,
                                    fontFamily = tokens.monoFont,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                            }
                        }

                        // Dashed Perforation Seam
                        Canvas(modifier = Modifier.fillMaxWidth().height(2.dp).padding(horizontal = 16.dp)) {
                            drawLine(
                                color = cw.ink.copy(alpha = 0.35f),
                                start = Offset(0f, 1f),
                                end = Offset(size.width, 1f),
                                strokeWidth = 2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                            )
                        }

                        // Bottom 28%: Tear-Off Stub + Real Deterministic Barcode
                        Column(
                            verticalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.28f)
                                .background(cw.stubBg)
                                .padding(horizontal = 18.dp, vertical = 12.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(seatCode, color = cw.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                Text(listenerName.uppercase(Locale.US).take(18), color = cw.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                            }

                            // Crisp Vector Barcode
                            Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                                val bits = serialSeed.hashCode().toLong() * 2654435761L
                                val bars = 46
                                val barUnit = size.width / bars
                                for (i in 0 until bars) {
                                    val v = ((bits ushr (i % 32)) xor (i.toLong() * 31L)) and 3L
                                    if (v != 0L) {
                                        val bw = if (v == 3L) barUnit * 0.85f else barUnit * 0.45f
                                        drawRect(
                                            color = cw.ink,
                                            topLeft = Offset(i * barUnit, 0f),
                                            size = Size(bw, size.height),
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(serialCode, color = cw.ink, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                                Text("BOUNZE! LIVE", color = cw.inkMuted, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }
                }

                // Ticket Colorway Selector Strip
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                ) {
                    BounzeTicketColorways.forEachIndexed { idx, item ->
                        val active = idx == themeIdx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0xFFCCFF00) else Color(0xFF1E2230))
                                .border(2.dp, if (active) Color(0xFF111114) else Color(0xFF3E4559), RoundedCornerShape(10.dp))
                                .clickable { themeIdx = idx }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = item.name,
                                color = if (active) Color(0xFF111114) else Color(0xFFFAF9F6),
                                fontFamily = tokens.monoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }

                // Export & Share Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFCCFF00))
                        .border(2.4.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                        .clickable {
                            val ok = exportAndShareTicketPng(context, title, artist, album, specLine, seatCode, serialCode, dateStamp, cw)
                            onShowToast(if (ok) "Audio Pass ready to share!" else "Could not export pass image.")
                        }
                        .padding(vertical = 13.dp),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(18.dp))
                    Text("EXPORT & SHARE TICKET PNG", color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

private fun exportAndShareTicketPng(
    context: Context,
    title: String,
    artist: String,
    album: String,
    specLine: String,
    seatCode: String,
    serialCode: String,
    dateStamp: String,
    cw: TicketColorway,
): Boolean = runCatching {
    val w = 1080
    val h = 1620
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(cw.paperBg.toArgb())

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111114")
        style = Paint.Style.STROKE
        strokeWidth = 14f
    }
    c.drawRoundRect(RectF(40f, 40f, w - 40f, h - 40f), 42f, 42f, borderPaint)

    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cw.accent.toArgb() }
    c.drawRoundRect(RectF(90f, 96f, 520f, 174f), 20f, 20f, accentPaint)

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#111114")
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 34f
    }
    c.drawText("ADMIT ONE | BOUNZE!", 118f, 148f, labelPaint)

    val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cw.ink.toArgb()
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textSize = 68f
    }
    c.drawText(title.take(24), 90f, 840f, inkPaint)

    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cw.inkMuted.toArgb()
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        textSize = 42f
    }
    c.drawText("$artist | $album".take(36), 90f, 916f, subPaint)

    val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = cw.ink.toArgb()
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = 32f
    }
    c.drawText(specLine, 90f, 990f, monoPaint)
    c.drawText("$dateStamp  |  $seatCode", 90f, 1240f, monoPaint)
    c.drawText(serialCode, 90f, 1490f, monoPaint)

    // Barcode bars
    val barPaint = Paint().apply { color = cw.ink.toArgb() }
    val hash = serialCode.hashCode().toLong() * 2654435761L
    for (i in 0 until 52) {
        val v = ((hash ushr (i % 32)) xor (i.toLong() * 19L)) and 3L
        if (v != 0L) {
            val x = 90f + i * 17.2f
            val bw = if (v == 3L) 12f else 6f
            c.drawRect(x, 1290f, x + bw, 1430f, barPaint)
        }
    }

    val dir = File(context.cacheDir, "shared_tickets").apply { mkdirs() }
    val outFile = File(dir, "bounze_pass_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }
    bmp.recycle()

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "$title by $artist | BOUNZE! Audio Pass")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(Intent.createChooser(intent, "Share BOUNZE! Audio Pass").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
}.getOrDefault(false)
