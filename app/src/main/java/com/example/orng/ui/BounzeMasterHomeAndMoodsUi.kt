package com.example.orng.ui
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.orng.online.ConnectedServicePlaylist
import com.example.orng.online.YouTubeCatalogService
import com.example.orng.online.YtAlbumItem
import com.example.orng.online.YtMusicItem
import com.example.ui.theme.LocalOrngTokens
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class BounzeMoodTileSpec(
    val id: String,
    val title: String,
    val query: String,
    val bgColor: Color,
    val iconKey: String
)

val bounzeAll28MoodTiles: List<BounzeMoodTileSpec> = listOf(
    BounzeMoodTileSpec("energy", "Energy", "upbeat high energy pop dance hits", Color(0xFF1BBF22), "BOLT"),
    BounzeMoodTileSpec("relax", "Relax", "relaxing calm acoustic chill music", Color(0xFF1EB0F6), "ZEN"),
    BounzeMoodTileSpec("feeling_blue", "Feeling Blue", "melancholic emotional sad ballad songs", Color(0xFF3950D8), "TORNADO"),
    BounzeMoodTileSpec("feel_good", "Feel Good", "feel good happy sunny indie pop", Color(0xFFF6A800), "SPARK"),
    BounzeMoodTileSpec("focus", "Focus", "deep focus study instrumental lofi beats", Color(0xFFE57800), "TARGET"),
    BounzeMoodTileSpec("heartbreak", "Heartbreak", "heartbreak breakup emotional ballads", Color(0xFFD9261C), "BROKEN_HEART"),
    BounzeMoodTileSpec("love", "Love", "romantic love songs r&b pop", Color(0xFFEB2F96), "HEART"),
    BounzeMoodTileSpec("after_hours", "After Hours", "late night midnight r&b synthwave", Color(0xFF7B1FA2), "MOON"),
    BounzeMoodTileSpec("alone_time", "Alone Time", "introspective indie dreamy bedroom pop", Color(0xFF287D9C), "RIPPLE"),
    BounzeMoodTileSpec("chill", "Chill", "chill vibes smooth lofi r&b", Color(0xFF00838F), "WAVES"),
    BounzeMoodTileSpec("commuting", "Commuting", "drive commute road trip pop hits", Color(0xFF2E7D32), "ROAD"),
    BounzeMoodTileSpec("cooking", "Eating & Cooking", "kitchen jazz soul groove acoustic", Color(0xFFBF5700), "BOWL"),
    BounzeMoodTileSpec("evening", "Evening", "sunset golden hour indie soul", Color(0xFF5E35B1), "SUNSET"),
    BounzeMoodTileSpec("fitness", "Fitness", "workout gym cardio power beats", Color(0xFFC62828), "PULSE"),
    BounzeMoodTileSpec("gaming", "Gaming", "gaming electronic phonk synth bass", Color(0xFF15803D), "SQUARES"),
    BounzeMoodTileSpec("home", "Home", "cozy home indie folk coffee shop", Color(0xFF0F766E), "HOUSE"),
    BounzeMoodTileSpec("morning", "Morning", "morning coffee upbeat acoustic pop", Color(0xFFEA8A00), "SUNRISE"),
    BounzeMoodTileSpec("motivation", "Motivation", "motivational anthems power pop rock", Color(0xFFD81B4C), "CHEVRONS"),
    BounzeMoodTileSpec("outdoors", "Outdoors", "outdoors nature folk acoustic indie", Color(0xFF558B2F), "MOUNTAIN"),
    BounzeMoodTileSpec("party", "Party", "party club dance floor hits", Color(0xFFC2185B), "STARS"),
    BounzeMoodTileSpec("sleep", "Sleep", "sleep ambient piano soft rain music", Color(0xFF4338CA), "SLEEP"),
    BounzeMoodTileSpec("social", "Social", "friends dinner hangout groovy pop", Color(0xFFDB2777), "VENN"),
    BounzeMoodTileSpec("sports", "Sports", "sports stadium hype hip hop rock", Color(0xFF1D4ED8), "BALL"),
    BounzeMoodTileSpec("summer", "Summertime Sounds", "summer beach tropical pop hits", Color(0xFFF58200), "SUN"),
    BounzeMoodTileSpec("holiday", "Holiday", "holiday festive winter acoustic classics", Color(0xFFB91C1C), "SNOW"),
    BounzeMoodTileSpec("weekend", "Weekend", "weekend feel good dance funk disco", Color(0xFF7E22CE), "DISC"),
    BounzeMoodTileSpec("wellbeing", "Wellbeing", "mindfulness meditation calm ambient", Color(0xFF16A36E), "LOTUS"),
    BounzeMoodTileSpec("work", "Work", "productive work focus electronic ambient", Color(0xFF2563EB), "LAPTOP")
)

data class BounzeExploreGenreCard(
    val title: String,
    val query: String,
    val accentBg: Color,
    val tagline: String
)

val bounzeExploreMoodAndGenreCards: List<BounzeExploreGenreCard> = listOf(
    BounzeExploreGenreCard("Chill", "coffee shop blend chill indie", Color(0xFF9FB8D9), "Coffee Shop Blend"),
    BounzeExploreGenreCard("Commute", "feel good drive pop hits", Color(0xFFD9C38C), "Feel-Good Drive"),
    BounzeExploreGenreCard("Energize", "pump up pop dance workout", Color(0xFFD4C96A), "Pump-Up Pop"),
    BounzeExploreGenreCard("Feel good", "sunshine indie pop hits", Color(0xFF8CC48B), "Sunshine Indie"),
    BounzeExploreGenreCard("Focus", "lofi loft study beats", Color(0xFF8E95A5), "Lofi Loft"),
    BounzeExploreGenreCard("Gaming", "gaming electronic bass mix", Color(0xFF6B8E9B), "Arcade Synth"),
    BounzeExploreGenreCard("Dance & electronic", "electronic dance club hits", Color(0xFF4DD0E1), "Club & House"),
    BounzeExploreGenreCard("Decades", "90s 2000s greatest hits", Color(0xFF69F0AE), "Timeless Classics"),
    BounzeExploreGenreCard("Folk & acoustic", "indie folk acoustic sessions", Color(0xFF00C853), "Unplugged"),
    BounzeExploreGenreCard("Hip-hop", "hip hop rap top tracks", Color(0xFFEF5350), "Top Bars"),
    BounzeExploreGenreCard("Indie & alternative", "indie alternative rock pop", Color(0xFFB0BEC5), "Alt Essentials"),
    BounzeExploreGenreCard("J-Pop", "jpop japanese pop hits", Color(0xFFF48FB1), "Tokyo Hits"),
    BounzeExploreGenreCard("Jazz", "smooth jazz lounge", Color(0xFF80CBC4), "Late Lounge"),
    BounzeExploreGenreCard("K-Pop", "kpop top hits korea", Color(0xFFAB47BC), "K-Rising"),
    BounzeExploreGenreCard("Latin", "latin pop reggaeton hits", Color(0xFFEC407A), "Ritmo Global"),
    BounzeExploreGenreCard("Mandopop", "mandopop cpop hits", Color(0xFFFF7043), "C-Pop Waves"),
    BounzeExploreGenreCard("OPM", "opm philippines top songs", Color(0xFFFFCA28), "Pinoy Hits"),
    BounzeExploreGenreCard("Pop", "global pop chart hits", Color(0xFFCE93D8), "Chart Toppers"),
    BounzeExploreGenreCard("R&B & soul", "r&b neo soul smooth hits", Color(0xFF9C27B0), "Velvet Grooves"),
    BounzeExploreGenreCard("Rock", "modern rock classic anthems", Color(0xFFFF5252), "Loud Guitars"),
    BounzeExploreGenreCard("Soundtracks", "movie anime ost soundtracks", Color(0xFF26C6DA), "Cinema & OST")
)

/**
 * Clean Custom Geometric Line-Art Vector Icons for all 28 Mood Cards (ZERO emojis!).
 */
@Composable
fun BounzeMoodVectorGlyph(iconKey: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val sw = (size.minDimension * 0.042f).coerceIn(2.2f, 4.6f)
        val stroke = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val col = Color.White

        when (iconKey) {
            "BOLT" -> {
                val p = Path().apply {
                    moveTo(w * 0.58f, h * 0.14f); lineTo(w * 0.28f, h * 0.52f); lineTo(w * 0.50f, h * 0.52f)
                    lineTo(w * 0.40f, h * 0.86f); lineTo(w * 0.74f, h * 0.44f); lineTo(w * 0.52f, h * 0.44f); close()
                }
                drawPath(p, col, style = stroke)
            }
            "ZEN" -> {
                drawOval(col, Offset(w * 0.34f, h * 0.18f), Size(w * 0.32f, h * 0.17f), style = stroke)
                drawOval(col, Offset(w * 0.25f, h * 0.39f), Size(w * 0.50f, h * 0.20f), style = stroke)
                drawOval(col, Offset(w * 0.18f, h * 0.63f), Size(w * 0.64f, h * 0.20f), style = stroke)
            }
            "TORNADO" -> {
                for (i in 0..4) {
                    val widthF = 0.64f - i * 0.12f
                    val y = h * (0.20f + i * 0.14f)
                    val xOff = (w - w * widthF) * 0.5f + (if (i % 2 == 0) -4f else 4f)
                    drawOval(col, Offset(xOff, y), Size(w * widthF, h * 0.11f), style = stroke)
                }
            }
            "SPARK" -> {
                val p = Path().apply {
                    moveTo(cx, h * 0.14f); quadraticTo(cx, cy, w * 0.86f, cy)
                    quadraticTo(cx, cy, cx, h * 0.86f); quadraticTo(cx, cy, w * 0.14f, cy)
                    quadraticTo(cx, cy, cx, h * 0.14f); close()
                }
                drawPath(p, col, style = stroke)
            }
            "TARGET" -> {
                drawCircle(col, w * 0.36f, Offset(cx, cy), style = stroke)
                drawCircle(col, w * 0.24f, Offset(cx, cy), style = stroke)
                drawCircle(col, w * 0.11f, Offset(cx, cy), style = stroke)
            }
            "BROKEN_HEART", "HEART" -> {
                val p = Path().apply {
                    moveTo(cx, h * 0.82f)
                    cubicTo(w * 0.10f, h * 0.54f, w * 0.12f, h * 0.16f, cx, h * 0.34f)
                    cubicTo(w * 0.88f, h * 0.16f, w * 0.90f, h * 0.54f, cx, h * 0.82f)
                    close()
                }
                val st = if (iconKey == "BROKEN_HEART") {
                    Stroke(width = sw, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                } else stroke
                drawPath(p, col, style = st)
            }
            "MOON" -> {
                val p = Path().apply {
                    moveTo(w * 0.56f, h * 0.18f)
                    cubicTo(w * 0.22f, h * 0.24f, w * 0.22f, h * 0.78f, w * 0.62f, h * 0.80f)
                    cubicTo(w * 0.42f, h * 0.66f, w * 0.44f, h * 0.34f, w * 0.56f, h * 0.18f)
                    close()
                }
                drawPath(p, col, style = stroke)
            }
            "RIPPLE" -> {
                drawOval(col, Offset(w * 0.14f, h * 0.36f), Size(w * 0.72f, h * 0.28f), style = stroke)
                drawOval(col, Offset(w * 0.28f, h * 0.42f), Size(w * 0.44f, h * 0.16f), style = stroke)
            }
            "WAVES" -> {
                for (r in 0..2) {
                    val y = h * (0.32f + r * 0.18f)
                    val p = Path().apply {
                        moveTo(w * 0.14f, y)
                        quadraticTo(w * 0.32f, y - h * 0.09f, cx, y)
                        quadraticTo(w * 0.68f, y + h * 0.09f, w * 0.86f, y)
                    }
                    drawPath(p, col, style = stroke)
                }
            }
            "ROAD" -> {
                drawLine(col, Offset(w * 0.14f, h * 0.24f), Offset(w * 0.86f, h * 0.24f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(col, Offset(w * 0.38f, h * 0.24f), Offset(w * 0.18f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(col, Offset(w * 0.62f, h * 0.24f), Offset(w * 0.82f, h * 0.84f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(col, Offset(cx, h * 0.34f), Offset(cx, h * 0.78f), strokeWidth = sw * 0.85f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 12f)))
            }
            "BOWL" -> {
                drawArc(col, 0f, 180f, false, Offset(w * 0.18f, h * 0.36f), Size(w * 0.64f, h * 0.46f), style = stroke)
                drawLine(col, Offset(w * 0.18f, h * 0.59f), Offset(w * 0.82f, h * 0.59f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(col, Offset(w * 0.42f, h * 0.22f), Offset(w * 0.46f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
                drawLine(col, Offset(w * 0.58f, h * 0.20f), Offset(w * 0.54f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            "SQUARES" -> {
                drawRect(col, Offset(w * 0.18f, h * 0.18f), Size(w * 0.64f, h * 0.64f), style = stroke)
                drawRect(col, Offset(w * 0.32f, h * 0.32f), Size(w * 0.36f, h * 0.36f), style = stroke)
            }
            "HOUSE" -> {
                val p = Path().apply {
                    moveTo(w * 0.18f, h * 0.48f); lineTo(cx, h * 0.20f); lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.82f, h * 0.82f); lineTo(w * 0.18f, h * 0.82f); close()
                }
                drawPath(p, col, style = stroke)
            }
            "SUNRISE", "SUNSET" -> {
                drawLine(col, Offset(w * 0.14f, h * 0.66f), Offset(w * 0.86f, h * 0.66f), strokeWidth = sw, cap = StrokeCap.Round)
                drawArc(col, 180f, 180f, false, Offset(w * 0.28f, h * 0.44f), Size(w * 0.44f, h * 0.44f), style = stroke)
                for (i in 0..4) {
                    val rad = (200f + i * 35f) * PI / 180.0
                    drawLine(col, Offset(cx + (w * 0.28f * cos(rad)).toFloat(), h * 0.66f + (w * 0.28f * sin(rad)).toFloat()), Offset(cx + (w * 0.38f * cos(rad)).toFloat(), h * 0.66f + (w * 0.38f * sin(rad)).toFloat()), strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            "CHEVRONS" -> {
                for (r in 0..1) {
                    val y = h * (0.44f + r * 0.22f)
                    val p = Path().apply { moveTo(w * 0.26f, y); lineTo(cx, y - h * 0.16f); lineTo(w * 0.74f, y) }
                    drawPath(p, col, style = stroke)
                }
            }
            "MOUNTAIN" -> {
                val p = Path().apply {
                    moveTo(w * 0.14f, h * 0.78f); lineTo(w * 0.44f, h * 0.32f); lineTo(w * 0.62f, h * 0.58f)
                    lineTo(w * 0.72f, h * 0.44f); lineTo(w * 0.86f, h * 0.78f); close()
                }
                drawPath(p, col, style = stroke)
                drawCircle(col, w * 0.08f, Offset(w * 0.74f, h * 0.26f), style = stroke)
            }
            "SLEEP" -> {
                drawArc(col, 0f, 180f, false, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.34f), style = stroke)
                for (i in -1..1) {
                    drawLine(col, Offset(cx + i * w * 0.16f, h * 0.62f), Offset(cx + i * w * 0.20f, h * 0.74f), strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            "VENN" -> {
                drawCircle(col, w * 0.26f, Offset(w * 0.39f, cy), style = stroke)
                drawCircle(col, w * 0.26f, Offset(w * 0.61f, cy), style = stroke)
            }
            "SUN" -> {
                drawCircle(col, w * 0.20f, Offset(cx, cy), style = stroke)
                for (k in 0 until 8) {
                    val rad = k * 45.0 * PI / 180.0
                    drawLine(col, Offset(cx + (w * 0.27f * cos(rad)).toFloat(), cy + (w * 0.27f * sin(rad)).toFloat()), Offset(cx + (w * 0.38f * cos(rad)).toFloat(), cy + (w * 0.38f * sin(rad)).toFloat()), strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            "SNOW" -> {
                for (k in 0 until 3) {
                    val rad = k * 60.0 * PI / 180.0
                    val dx = (w * 0.34f * cos(rad)).toFloat()
                    val dy = (w * 0.34f * sin(rad)).toFloat()
                    drawLine(col, Offset(cx - dx, cy - dy), Offset(cx + dx, cy + dy), strokeWidth = sw, cap = StrokeCap.Round)
                }
            }
            "DISC" -> {
                drawCircle(col, w * 0.36f, Offset(cx, cy), style = stroke)
                drawCircle(col, w * 0.22f, Offset(cx, cy), style = stroke)
                drawCircle(col, w * 0.08f, Offset(cx, cy), style = stroke)
            }
            "LAPTOP" -> {
                drawRoundRect(col, Offset(w * 0.22f, h * 0.26f), Size(w * 0.56f, h * 0.38f), CornerRadius(6f, 6f), style = stroke)
                drawLine(col, Offset(w * 0.14f, h * 0.72f), Offset(w * 0.86f, h * 0.72f), strokeWidth = sw, cap = StrokeCap.Round)
            }
            else -> {
                drawCircle(col, w * 0.32f, Offset(cx, cy), style = stroke)
                drawArc(col, 30f, 120f, false, Offset(w * 0.16f, h * 0.16f), Size(w * 0.68f, h * 0.68f), style = stroke)
            }
        }
    }
}

@Composable
fun BounzeSwitchAccountDialog(
    accountLabel: String,
    connectedCount: Int,
    onAddAccount: () -> Unit,
    onManageAccounts: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val handle = accountLabel.ifBlank { "BOUNZE Listener" }

    BounzeFullBleedDialog(
        onDismissRequest = onDismiss,
        lightStatusBarIcons = false
    ) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99090A0F))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false, onClick = {})
                    .padding(end = 4.dp, bottom = 4.dp)
            ) {
                Box(Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(22.dp)).background(Color(0xFF0A0B0F)))
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(tokens.palette.surface)
                        .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                        .padding(18.dp)
                ) {
                    Text("Switch account", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 21.sp, fontWeight = FontWeight.Black)

                    // Active Account Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFCCFF00))
                            .border(2.dp, Color(0xFF111114), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF111114))) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color(0xFFCCFF00), modifier = Modifier.size(22.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(handle, color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            Text("$connectedCount connected platform(s)", color = Color(0xFF282B36), fontSize = 12.sp)
                        }
                        Icon(Icons.Rounded.Check, contentDescription = "Active", tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
                    }

                    HorizontalDivider(color = tokens.palette.borderColor.copy(alpha = 0.22f))

                    listOf(
                        Triple(Icons.Rounded.Add, "Add account", onAddAccount),
                        Triple(Icons.Rounded.Person, "Manage accounts & platforms", onManageAccounts),
                        Triple(Icons.Rounded.Settings, "Import playlists & sync", onManageAccounts)
                    ).forEach { (ic, lbl, act) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onDismiss(); act() }
                                .padding(horizontal = 6.dp, vertical = 10.dp)
                        ) {
                            Icon(ic, contentDescription = null, tint = tokens.palette.ink, modifier = Modifier.size(22.dp))
                            Text(lbl, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeHomeFeaturedEditorialCarousel(
    continueTrack: YtMusicItem?,
    newReleaseAlbum: YtAlbumItem?,
    topArtistName: String,
    topArtistPicks: List<YtMusicItem>,
    quickPickTrack: YtMusicItem?,
    onOpenNowPlaying: () -> Unit,
    onPlayTrack: (YtMusicItem) -> Unit,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onPlayTopArtistPicks: () -> Unit
) {
    val tokens = LocalOrngTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Featured",
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 23.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (continueTrack != null) {
                item(key = "feat_continue") {
                    FeaturedEditorialHeroCard(
                        eyebrow = "Continue Listening",
                        title = continueTrack.title,
                        subtitle = continueTrack.artist,
                        buttonLabel = "Now Playing",
                        artworkUrl = YouTubeCatalogService.upgradeArtworkUrl(continueTrack.thumbnailUrl, 900),
                        accentBg = Color(0xFF1A1D26),
                        onClick = { onPlayTrack(continueTrack); onOpenNowPlaying() }
                    )
                }
            }
            if (newReleaseAlbum != null) {
                item(key = "feat_release") {
                    FeaturedEditorialHeroCard(
                        eyebrow = "New from ${newReleaseAlbum.artist}",
                        title = newReleaseAlbum.title,
                        subtitle = newReleaseAlbum.year.ifBlank { "Release" },
                        buttonLabel = "Open Release",
                        artworkUrl = YouTubeCatalogService.upgradeArtworkUrl(newReleaseAlbum.thumbnailUrl, 900),
                        accentBg = Color(0xFF21352B),
                        onClick = { onOpenAlbum(newReleaseAlbum) }
                    )
                }
            }
            if (topArtistName.isNotBlank() && topArtistPicks.isNotEmpty()) {
                item(key = "feat_picks") {
                    FeaturedEditorialHeroCard(
                        eyebrow = "Featuring $topArtistName",
                        title = "More like $topArtistName",
                        subtitle = "${topArtistPicks.size} curated tracks",
                        buttonLabel = "Play Picks",
                        artworkUrl = YouTubeCatalogService.upgradeArtworkUrl(topArtistPicks.first().thumbnailUrl, 900),
                        accentBg = Color(0xFF1AA327),
                        onClick = onPlayTopArtistPicks
                    )
                }
            }
            if (quickPickTrack != null) {
                item(key = "feat_quick") {
                    FeaturedEditorialHeroCard(
                        eyebrow = "Quick Pick",
                        title = quickPickTrack.title,
                        subtitle = quickPickTrack.artist,
                        buttonLabel = "Play",
                        artworkUrl = YouTubeCatalogService.upgradeArtworkUrl(quickPickTrack.thumbnailUrl, 900),
                        accentBg = Color(0xFF28203E),
                        onClick = { onPlayTrack(quickPickTrack) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedEditorialHeroCard(
    eyebrow: String,
    title: String,
    subtitle: String,
    buttonLabel: String,
    artworkUrl: String,
    accentBg: Color,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .width(302.dp)
            .height(378.dp)
            .padding(end = 4.dp, bottom = 4.dp)
    ) {
        Box(Modifier.matchParentSize().offset(x = 4.dp, y = 4.dp).clip(RoundedCornerShape(22.dp)).background(tokens.shadowColor))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(accentBg)
                .border(2.4.dp, tokens.palette.borderColor, RoundedCornerShape(22.dp))
                .clickable(onClick = onClick)
        ) {
            if (artworkUrl.startsWith("http")) {
                AsyncImage(
                    model = artworkUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.48f to Color(0x280A0B0F),
                            0.78f to Color(0xCC0D0F16),
                            1.00f to Color(0xF50B0D14)
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(eyebrow, color = tokens.palette.accent, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                Text(title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                Text(subtitle, color = Color(0xFFCBD5E1), fontFamily = tokens.bodyFont, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(tokens.palette.accent)
                        .border(1.6.dp, tokens.palette.borderColor, CircleShape)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(buttonLabel, color = tokens.palette.onAccent, fontFamily = tokens.displayFont, fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun BounzeDenseFourRowTrackPager(
    title: String,
    tracks: List<YtMusicItem>,
    onPlayTrack: (YtMusicItem, List<YtMusicItem>) -> Unit,
    onMoreTrack: (YtMusicItem) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (tracks.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = tokens.palette.ink,
            fontFamily = tokens.displayFont,
            fontSize = 22.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            itemsIndexed(tracks.chunked(4), key = { idx, ch -> "d4_${title}_${idx}_${ch.first().videoId}_${ch.first().title}" }) { _, col ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(304.dp)) {
                    col.forEachIndexed { rowIdx, tr ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onPlayTrack(tr, tracks) }
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(tokens.palette.surface2)
                                    .border(1.4.dp, tokens.palette.borderColor.copy(alpha = 0.7f), RoundedCornerShape(9.dp))
                            ) {
                                val img = YouTubeCatalogService.upgradeArtworkUrl(tr.thumbnailUrl, 300)
                                if (img.startsWith("http")) {
                                    AsyncImage(model = img, contentDescription = tr.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                } else {
                                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = tokens.palette.inkMuted)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(tr.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(tr.artist, color = tokens.palette.inkMuted, fontFamily = tokens.bodyFont, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More",
                                tint = tokens.palette.inkMuted,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onMoreTrack(tr) }
                            )
                        }
                        if (rowIdx < col.lastIndex) {
                            HorizontalDivider(
                                color = tokens.palette.borderColor.copy(alpha = 0.14f),
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(start = 62.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeFindYourMoodRail(
    onShowAllMoods: () -> Unit,
    onSelectMood: (BounzeMoodTileSpec) -> Unit
) {
    val tokens = LocalOrngTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            Text("Find Your Mood", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black)
            Text(
                text = "Show all",
                color = tokens.palette.inkMuted,
                fontFamily = tokens.bodyFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onShowAllMoods)
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(bounzeAll28MoodTiles.take(10), key = { "mood_rail_${it.id}" }) { mood ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(154.dp).clickable { onSelectMood(mood) }) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(16.dp)).background(tokens.shadowColor))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(mood.bgColor)
                                .border(2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                        ) {
                            BounzeMoodVectorGlyph(iconKey = mood.iconKey, modifier = Modifier.size(96.dp))
                        }
                    }
                    Text(mood.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun BounzeAll28MoodsFullscreenDialog(
    onSelectMood: (BounzeMoodTileSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            val botIns = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(tokens.palette.surface)
                            .border(2.dp, tokens.palette.borderColor, CircleShape)
                            .clickable(onClick = onDismiss)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                    }
                    Text("Find Your Mood", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 24.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = botIns + 28.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(bounzeAll28MoodTiles.chunked(2), key = { "mgrid_${it.first().id}" }) { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { mood ->
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f).clickable { onDismiss(); onSelectMood(mood) }
                                ) {
                                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(18.dp)).background(tokens.shadowColor))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(18.dp))
                                                .background(mood.bgColor)
                                                .border(2.2.dp, Color(0xFF111114), RoundedCornerShape(18.dp))
                                        ) {
                                            BounzeMoodVectorGlyph(iconKey = mood.iconKey, modifier = Modifier.size(104.dp))
                                        }
                                    }
                                    Text(mood.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
fun BounzeExploreDrillDownDialog(
    newReleases: List<YtAlbumItem>,
    onOpenAlbum: (YtAlbumItem) -> Unit,
    onSelectGenre: (BounzeExploreGenreCard) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            val topIns = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val botIns = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                contentPadding = PaddingValues(top = topIns + 4.dp, bottom = botIns + 36.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "exp_dd_hdr") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.borderColor, CircleShape)
                                .clickable(onClick = onDismiss)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                        }
                        Text("Explore", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 32.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (newReleases.isNotEmpty()) {
                    item(key = "exp_dd_newrel") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("New releases", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 20.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 18.dp))
                            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(newReleases.take(16), key = { "ednr_${it.browseId}_${it.title}" }) { alb ->
                                    Column(modifier = Modifier.width(148.dp).clickable { onDismiss(); onOpenAlbum(alb) }) {
                                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(tokens.palette.surface2).border(2.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))) {
                                            val img = YouTubeCatalogService.upgradeArtworkUrl(alb.thumbnailUrl, 600)
                                            if (img.startsWith("http")) AsyncImage(model = img, contentDescription = alb.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(alb.title, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                        Text(alb.artist, color = tokens.palette.inkMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }

                items(bounzeExploreMoodAndGenreCards.chunked(2), key = { "eg_${it.first().title}" }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                        row.forEach { card ->
                            Box(modifier = Modifier.weight(1f).height(112.dp).padding(end = 3.dp, bottom = 3.dp)) {
                                Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(16.dp)).background(tokens.shadowColor))
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(card.accentBg)
                                        .border(2.dp, Color(0xFF111114), RoundedCornerShape(16.dp))
                                        .clickable { onDismiss(); onSelectGenre(card) }
                                ) {
                                    Box(modifier = Modifier.weight(0.46f).fillMaxHeight().padding(10.dp)) {
                                        Text(card.title, color = Color(0xFF111114), fontFamily = tokens.displayFont, fontSize = 14.5.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Box(
                                        contentAlignment = Alignment.BottomEnd,
                                        modifier = Modifier
                                            .weight(0.54f)
                                            .fillMaxHeight()
                                            .background(Color(0x33111114))
                                            .padding(10.dp)
                                    ) {
                                        Text(card.tagline, color = Color.White, fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeRadioDrillDownDialog(
    topArtists: List<String>,
    onStartStation: (stationTitle: String, query: String) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val stations = remember(topArtists) {
        val personal = topArtists.take(6).mapIndexed { idx, name ->
            val cols = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFE66D), Color(0xFFA7F3D0), Color(0xFFC7B8FF))
            Triple("$name Radio", "Non-stop mix inspired by $name", cols[idx % cols.size]) to "$name similar artists radio mix"
        }
        val curated = listOf(
            Triple("Global Hits Radio", "Top trending tracks right now", Color(0xFFCCFF00)) to "top global pop hits radio",
            Triple("Late Night Chill Radio", "Smooth midnight R&B and lofi", Color(0xFF7CD4FF)) to "late night chill r&b mix",
            Triple("K-Pop & Asian Wave", "Non-stop K-Pop, J-Pop & C-Pop", Color(0xFFFF9DE2)) to "kpop jpop cpop hits mix",
            Triple("Feel-Good Indie FM", "Sunny acoustic & indie pop", Color(0xFFFFE66D)) to "feel good indie pop mix"
        )
        personal + curated
    }

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        OrngBackdrop(modifier = Modifier.fillMaxSize()) {
            val topIns = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val botIns = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            LazyColumn(
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = topIns + 8.dp, bottom = botIns + 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item(key = "rad_hdr") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(40.dp).clip(CircleShape).background(tokens.palette.surface).border(2.dp, tokens.palette.borderColor, CircleShape).clickable(onClick = onDismiss)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = tokens.palette.ink)
                        }
                        Text("Radio", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 28.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    }
                }
                items(stations, key = { "rad_${it.first.first}" }) { (meta, query) ->
                    val (stTitle, stSub, col) = meta
                    Box(modifier = Modifier.fillMaxWidth().padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(16.dp)).background(tokens.shadowColor))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                                .clickable { onDismiss(); onStartStation(stTitle, query) }
                                .padding(14.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(col).border(1.8.dp, Color(0xFF111114), RoundedCornerShape(12.dp))) {
                                Icon(Icons.Rounded.Radio, contentDescription = null, tint = Color(0xFF111114), modifier = Modifier.size(24.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(stTitle, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                                Text(stSub, color = tokens.palette.inkMuted, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFCCFF00)).border(1.6.dp, Color(0xFF111114), CircleShape)) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play Radio", tint = Color(0xFF111114), modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BounzeMixedForYouSection(
    tracks: List<YtMusicItem>,
    onPlayMix: (List<YtMusicItem>) -> Unit
) {
    val tokens = LocalOrngTokens.current
    if (tracks.isEmpty()) return

    val mixes = remember(tracks) {
        val chunks = tracks.chunked(4).take(6)
        chunks.mapIndexed { idx, list ->
            val num = String.format(Locale.US, "%02d", idx + 1)
            val title = if (idx == 0) "My Supermix" else "My Mix $num"
            val artists = list.map { it.artist }.distinct().take(3).joinToString(", ")
            val cols = listOf(Color(0xFFCCFF00), Color(0xFF7CD4FF), Color(0xFFFF9DE2), Color(0xFFFFE66D), Color(0xFFA7F3D0), Color(0xFFC7B8FF))
            Triple(title, artists, cols[idx % cols.size]) to list
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text("Mixed for you", color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 22.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 20.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            itemsIndexed(mixes, key = { idx, pair -> "mfy_${idx}_${pair.first.first}" }) { idx, (meta, list) ->
                val (mTitle, mArtists, badgeCol) = meta
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.width(156.dp).clickable { onPlayMix(list) }) {
                    Box(modifier = Modifier.fillMaxWidth().aspectRatio(1f).padding(end = 3.dp, bottom = 3.dp)) {
                        Box(Modifier.matchParentSize().offset(x = 3.dp, y = 3.dp).clip(RoundedCornerShape(16.dp)).background(tokens.shadowColor))
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(tokens.palette.surface2)
                                .border(2.dp, tokens.palette.borderColor, RoundedCornerShape(16.dp))
                        ) {
                            val art = YouTubeCatalogService.upgradeArtworkUrl(list.firstOrNull()?.thumbnailUrl.orEmpty(), 600)
                            if (art.startsWith("http")) {
                                AsyncImage(model = art, contentDescription = mTitle, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .background(Color(0xE811131A))
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Text(mTitle, color = Color.White, fontFamily = tokens.displayFont, fontSize = 13.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                    Text(String.format(Locale.US, "%02d", idx + 1), color = badgeCol, fontFamily = tokens.monoFont, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                    Text(mTitle, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(mArtists, color = tokens.palette.inkMuted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                }
            }
        }
    }
}

@Composable
fun BounzeHomeQuickNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .padding(end = 2.dp, bottom = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 2.dp, y = 2.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.shadowColor)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.palette.surface)
                .border(1.8.dp, tokens.palette.borderColor, RoundedCornerShape(14.dp))
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tokens.palette.accent)
                    .border(1.4.dp, tokens.palette.borderColor, RoundedCornerShape(9.dp))
            ) {
                Icon(icon, contentDescription = null, tint = tokens.palette.onAccent, modifier = Modifier.size(18.dp))
            }
            Text(label, color = tokens.palette.ink, fontFamily = tokens.displayFont, fontSize = 16.sp, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = tokens.palette.inkMuted, modifier = Modifier.size(21.dp))
        }
    }
}
