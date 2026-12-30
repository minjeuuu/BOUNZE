package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.ui.BounzeFullBleedDialog
import com.example.ui.theme.LocalOrngTokens

/**
 * Interactive Hand-Drawn Neo-Editorial Brutalist Arrow Guides & 12-Stop Feature Tour for BOUNZE!.
 */
object BounzeInteractiveArrowGuidesCatalog {

    private const val PREF = "bounze_arrow_guides_prefs"

    data class ArrowGuideStep(
        val id: String,
        val badge: String,
        val title: String,
        val body: String,
        val tip: String,
        val accent: Color,
        val arrowDirection: String, // DOWN_LEFT, DOWN_RIGHT, UP_RIGHT, UP_CENTER
    )

    val all12Steps: List<ArrowGuideStep> = listOf(
        ArrowGuideStep("library_shelves", "01 / LIBRARY", "Local-First 3D Shelves", "Your Home Library displays local FLAC, ALAC, WAV, DSD, and MP3 tracks in physical 3D shelves, folders, and playlists.", "Pull down or tap Scan anytime to refresh new albums safely.", Color(0xFFCCFF00), "DOWN_LEFT"),
        ArrowGuideStep("stage_styles", "02 / NOW PLAYING", "34+ Hardware Stages & 64 Art Boards", "Switch Now Playing between Photoreal Vinyl, Reel-to-Reel Tape Deck, Morphing Glow, Cassette, CD Discman, MiniDisc, iPod Classic, CRT, and Neo-Brutal Art.", "Rotate your phone into landscape for an automatic 2-pane Studio view.", Color(0xFFFF9DE2), "UP_CENTER"),
        ArrowGuideStep("triline_lyrics", "03 / LYRICS", "Syllable Glow Tri-Line Lyrics", "Read original script, accurate phonetic romanization, and translation across 1,406 world languages with live syllable glow sweep.", "Long-press any line to build a shareable Lyric Story Card.", Color(0xFF7CD4FF), "UP_RIGHT"),
        ArrowGuideStep("karaoke_dsp", "04 / AUDIO RACK", "2048-pt STFT Karaoke & 60+ AutoEQ", "Attenuate lead vocals in real time, dial Bass/Treble rotary knobs, load 60+ calibrated headphone AutoEQ profiles, or attach Global EQ.", "Inspect live bit-depth, LUFS, and USB DAC output in Signal Path.", Color(0xFFFFD84D), "DOWN_RIGHT"),
        ArrowGuideStep("music_hub", "05 / HUB", "Editorial Music & Video Hub", "Open the Hub from Explore for Jump Back In grids, 18-Country Charts, Mood Chips, official white artist wordmarks, and Other Versions.", "Switch cleanly between Official Studio Audio and Music Video in place.", Color(0xFF8CFF9B), "UP_CENTER"),
        ArrowGuideStep("broadcast_globe", "06 / GLOBE", "3D Broadcast Globe, TV & FLAC Radio", "Spin the 3D Earth globe to tune live FM radio, lossless FLAC stations, SomaFM, NTS, and 63+ global IPTV/FAST TV directories.", "Identify songs airing live on radio with 1-tap synced lyrics.", Color(0xFFC7B8FF), "DOWN_LEFT"),
        ArrowGuideStep("auto_mashup", "07 / MASHUP", "Auto-Mashup Harmonic Workstation", "Pick any two songs to lock BPM and Camelot key automatically, then edit every section's Vocal deck, Beat deck, bars, and transitions.", "Export custom stems or render a 48 kHz stereo WAV mixdown.", Color(0xFFFF76B8), "UP_RIGHT"),
        ArrowGuideStep("offline_packs", "08 / WEBDAV NAS", "WebDAV & Home NAS Streaming", "Connect Nextcloud, Synology, QNAP, or home WebDAV servers to stream FLAC/DSD libraries with automatic sidecar .lrc lyrics.", "Supports saved server profiles and byte-range seeking.", Color(0xFF00F5B8), "DOWN_RIGHT"),
        ArrowGuideStep("open_aux", "09 / SOCIAL", "Open Aux & Ricochet P2P", "Host synchronized listening rooms with friends, assign Multi-Device Speaker Array channels, or beam lossless packs via Ricochet.", "Share rich links directly through minjeuuu.github.io/BOUNZE/share.html.", Color(0xFFCCFF00), "UP_CENTER"),
        ArrowGuideStep("arcade_15", "10 / ARCADE", "15 Touch-First BOUNZE! Arcade Games", "Play BOUNZE! Circle Pop, MeloBeat, Block Drop, Bass Break, Tap Deck, Vinyl 2048, Groove Stack, Cable Snake, and Music Trivia.", "Rhythm games lock straight to the BPM of your active song.", Color(0xFFFF8A65), "DOWN_LEFT"),
        ArrowGuideStep("smart_mascots", "11 / WIDGETS", "Home Widgets & Custom App Icons", "Pin custom Neo-Brutalist home screen widgets and pick your favorite app icon press right from Settings.", "Try the App Icon Forge for 3D Cube, B-Note, and Vinyl icon presses.", Color(0xFFFFD84D), "UP_RIGHT"),
        ArrowGuideStep("power_backup", "12 / PRO TOOLS", "Media Toolbox, USB DAC & Backup", "Access built-in DL-FLAC, DL-4K, QR Studio, WebDAV NAS streaming, Floating Shazam Bubble, and full .bounze JSON backups.", "Made by Matthew Corpuz. Enjoy BOUNZE!", Color(0xFF7CD4FF), "UP_CENTER"),
    )

    fun markCompleted(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().putBoolean("tour_done", true).apply()
    }
}

@Composable
fun BounzeInteractiveArrowGuidesDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val tokens = LocalOrngTokens.current
    var stepIdx by remember { mutableIntStateOf(0) }
    val step = BounzeInteractiveArrowGuidesCatalog.all12Steps[stepIdx]

    BounzeFullBleedDialog(onDismissRequest = onDismiss, lightStatusBarIcons = false) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD90A0C12))
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(18.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                // Hand-drawn curved Neo-Brutalist Vector Arrow Graphic
                Canvas(modifier = Modifier.size(width = 140.dp, height = 74.dp)) {
                    val w = size.width
                    val h = size.height
                    val p = Path().apply {
                        when (step.arrowDirection) {
                            "DOWN_LEFT" -> {
                                moveTo(w * 0.80f, h * 0.14f)
                                quadraticTo(w * 0.35f, h * 0.12f, w * 0.22f, h * 0.82f)
                            }
                            "DOWN_RIGHT" -> {
                                moveTo(w * 0.20f, h * 0.14f)
                                quadraticTo(w * 0.65f, h * 0.12f, w * 0.78f, h * 0.82f)
                            }
                            "UP_RIGHT" -> {
                                moveTo(w * 0.20f, h * 0.82f)
                                quadraticTo(w * 0.55f, h * 0.78f, w * 0.80f, h * 0.18f)
                            }
                            else -> {
                                moveTo(w * 0.50f, h * 0.86f)
                                quadraticTo(w * 0.36f, h * 0.45f, w * 0.50f, h * 0.14f)
                            }
                        }
                    }
                    drawPath(p, step.accent, style = Stroke(width = 8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    // Arrowhead tip
                    val tip = when (step.arrowDirection) {
                        "DOWN_LEFT" -> Offset(w * 0.22f, h * 0.82f)
                        "DOWN_RIGHT" -> Offset(w * 0.78f, h * 0.82f)
                        "UP_RIGHT" -> Offset(w * 0.80f, h * 0.18f)
                        else -> Offset(w * 0.50f, h * 0.14f)
                    }
                    drawCircle(step.accent, 9f, tip)
                    drawCircle(Color(0xFF111114), 4f, tip)
                }

                // Editorial Coach Card
                Box(modifier = Modifier.fillMaxWidth().padding(end = 5.dp, bottom = 5.dp)) {
                    Box(Modifier.matchParentSize().offset(x = 5.dp, y = 5.dp).clip(RoundedCornerShape(22.dp)).background(step.accent))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xFF151824))
                            .border(2.6.dp, Color.White, RoundedCornerShape(22.dp))
                            .padding(20.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(step.accent)
                                    .border(1.5.dp, Color(0xFF111114), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text(step.badge, color = Color(0xFF111114), fontFamily = tokens.monoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Black)
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF23283A)).clickable {
                                    BounzeInteractiveArrowGuidesCatalog.markCompleted(context)
                                    onDismiss()
                                },
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(17.dp))
                            }
                        }

                        Text(step.title, color = Color.White, fontFamily = tokens.displayFont, fontSize = 23.sp, fontWeight = FontWeight.Black)
                        Text(step.body, color = Color(0xFFE2E8F0), fontSize = 14.sp, lineHeight = 20.sp)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E2334))
                                .border(1.4.dp, step.accent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(11.dp),
                        ) {
                            Text("PRO TIP: ${step.tip}", color = step.accent, fontFamily = tokens.monoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                        }

                        Spacer(Modifier.height(4.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (stepIdx > 0) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(0.6f)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF23283A))
                                        .clickable { stepIdx-- },
                                ) {
                                    Text("PREV", color = Color.White, fontFamily = tokens.monoFont, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(step.accent)
                                    .border(2.dp, Color(0xFF111114), RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (stepIdx < BounzeInteractiveArrowGuidesCatalog.all12Steps.lastIndex) {
                                            stepIdx++
                                        } else {
                                            BounzeInteractiveArrowGuidesCatalog.markCompleted(context)
                                            onDismiss()
                                        }
                                    },
                            ) {
                                Text(
                                    text = if (stepIdx < BounzeInteractiveArrowGuidesCatalog.all12Steps.lastIndex) "NEXT GUIDE (${stepIdx + 2}/12)" else "FINISH TOUR",
                                    color = Color(0xFF111114),
                                    fontFamily = tokens.monoFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
