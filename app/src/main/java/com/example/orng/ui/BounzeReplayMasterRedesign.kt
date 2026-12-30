@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.example.orng.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.abs

object BounzeReplayPacing {
    const val INTRO_SLIDE_MS: Long = 9_200L
    const val STAT_SLIDE_MS: Long = 9_800L
    const val TOP_LIST_SLIDE_MS: Long = 10_600L
    const val FINALE_SLIDE_MS: Long = 60_000L
    const val WORD_SWAP_MS: Long = 2_400L
}

enum class ReplayPosterEdition(val label: String) {
    VINYL_ZINE("VINYL ZINE"),
    CARTOON_POP("CARTOON POP"),
    HOLO_TCG("HOLO TCG"),
    ZINE_RECEIPT("ZINE RECEIPT"),
    AUDIO_DNA("AUDIO DNA")
}

data class ReplayVisualPalette(
    val editionLabel: String,
    val canvasBg: Color,
    val cardSurface: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val inkOnBg: Color,
    val marqueeText: String
)

data class ReplayListeningPersona(
    val archetypeTitle: String,
    val badgeCode: String,
    val wittyMascotQuote: String,
    val rotatingHeadlines: List<String>,
    val auraTag: String
)

data class ReplayCollectorSummaryData(
    val editionTitle: String,
    val periodSubtitle: String,
    val totalMinutes: Long,
    val totalPlays: Int,
    val uniqueArtistsCount: Int,
    val topGenre: String,
    val topTracks: List<Pair<String, String>>,
    val topArtists: List<Pair<String, String>>,
    val avgBpm: Int = 104,
    val hiResPercent: Int = 100,
    val peakHourLabel: String = "LATE NIGHT",
    val streakDays: Int = 7,
    val seedHash: Int = 0
)

object BounzeReplayCreativeBrain {

    private val slideWorlds = listOf(
        ReplayVisualPalette(
            editionLabel = "ACID OBSIDIAN",
            canvasBg = Color(0xFF0A0B10),
            cardSurface = Color(0xFF151824),
            primaryAccent = Color(0xFFCCFF00),
            secondaryAccent = Color(0xFFFF4F9A),
            tertiaryAccent = Color(0xFF5CE1FF),
            inkOnBg = Color(0xFFFAF7F0),
            marqueeText = "BOUNZEBACK | ZERO SKIPS | PURE DECIBELS | CERTIFIED ROTATION | "
        ),
        ReplayVisualPalette(
            editionLabel = "SOLAR RISO",
            canvasBg = Color(0xFFF6EFE2),
            cardSurface = Color(0xFFFFFFFF),
            primaryAccent = Color(0xFFFF5A1F),
            secondaryAccent = Color(0xFF2357FF),
            tertiaryAccent = Color(0xFFFFD447),
            inkOnBg = Color(0xFF0A0A0E),
            marqueeText = "BOUNZEBACK | LOUD & UNFILTERED | MAIN CHARACTER TAPE | ALL HITS | "
        ),
        ReplayVisualPalette(
            editionLabel = "CYBER VELVET",
            canvasBg = Color(0xFF120B21),
            cardSurface = Color(0xFF201538),
            primaryAccent = Color(0xFF5CE1FF),
            secondaryAccent = Color(0xFFFF5C9E),
            tertiaryAccent = Color(0xFFCCFF00),
            inkOnBg = Color(0xFFF9F7FF),
            marqueeText = "NIGHT OWL PULSE | SYNTH & SOUL | NONSTOP LOOP | BOUNZE! ARCHIVE | "
        ),
        ReplayVisualPalette(
            editionLabel = "HYPER MAGENTA",
            canvasBg = Color(0xFF1C0A15),
            cardSurface = Color(0xFF2F1224),
            primaryAccent = Color(0xFFFF5C9E),
            secondaryAccent = Color(0xFFCCFF00),
            tertiaryAccent = Color(0xFFFFD447),
            inkOnBg = Color(0xFFFFF6FA),
            marqueeText = "HEAVY ROTATION | PULSE CERTIFIED | NO BAD TRACKS | BOUNZE! DECK | "
        ),
        ReplayVisualPalette(
            editionLabel = "EMERALD GOLD",
            canvasBg = Color(0xFF0D1512),
            cardSurface = Color(0xFF17241E),
            primaryAccent = Color(0xFFFFD447),
            secondaryAccent = Color(0xFF6EF5B5),
            tertiaryAccent = Color(0xFFFF6B57),
            inkOnBg = Color(0xFFF5FAF7),
            marqueeText = "AUDIOPHILE TAPE   HI-RES ARCHIVE   TOP ROTATION   BOUNZE! STUDIO   "
        ),
        ReplayVisualPalette(
            editionLabel = "ELECTRIC COBALT",
            canvasBg = Color(0xFF0C142B),
            cardSurface = Color(0xFF162247),
            primaryAccent = Color(0xFFCCFF00),
            secondaryAccent = Color(0xFF5CE1FF),
            tertiaryAccent = Color(0xFFFF7A45),
            inkOnBg = Color(0xFFF4F7FF),
            marqueeText = "SONIC HALL OF FAME | 24-BIT LOSSLESS | BOUNZE! COLLECTOR | "
        )
    )

    fun paletteForSlide(slideIndex: Int, seedHash: Int = 0): ReplayVisualPalette {
        return slideWorlds[abs(slideIndex + seedHash) % slideWorlds.size]
    }

    fun paletteFor(editionTitle: String, seedHash: Int): ReplayVisualPalette {
        val key = editionTitle.lowercase()
        val base = when {
            "week" in key -> 3
            "month" in key -> 0
            "mid" in key || "quarter" in key -> 2
            "all" in key -> 4
            "year" in key || "wrapped" in key -> 1
            else -> abs(seedHash) % slideWorlds.size
        }
        return slideWorlds[(base + abs(seedHash) % 2) % slideWorlds.size]
    }

    fun analyzePersona(data: ReplayCollectorSummaryData): ReplayListeningPersona {
        val topArtist = data.topArtists.firstOrNull()?.first?.ifBlank { "Your #1 Artist" } ?: "Your #1 Artist"
        val secondArtist = data.topArtists.getOrNull(1)?.first?.ifBlank { "your runner-up" } ?: "your runner-up"
        val topTrack = data.topTracks.firstOrNull()?.first?.ifBlank { "that #1 anthem" } ?: "that #1 anthem"
        val topTrackPlays = data.topTracks.firstOrNull()?.second?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        val distinctTrackEst = maxOf(data.topTracks.size, (data.totalPlays / 3).coerceAtLeast(1))
        val avgPlaysPerTrack = if (distinctTrackEst > 0) data.totalPlays.toFloat() / distinctTrackEst.toFloat() else 0f
        val artistDiversity = if (data.totalPlays > 0) data.uniqueArtistsCount.toFloat() / data.totalPlays.toFloat() else 0f
        val avgMinPerPlay = if (data.totalPlays > 0) data.totalMinutes.toFloat() / data.totalPlays.toFloat() else 3.2f
        val peak = data.peakHourLabel.lowercase()
        val period = data.editionTitle.lowercase()

        val catalog = listOf(
            // 0: Ultra high-minute audiophile marathoner
            ReplayListeningPersona(
                archetypeTitle = "THE SONIC ARCHITECT",
                badgeCode = "TIER S+ | AUDIOPHILE",
                wittyMascotQuote = "$topArtist owes you royalties. ${data.totalMinutes} mins on full blast is legendary.",
                rotatingHeadlines = listOf("UNSTOPPABLE.", "PURE DECIBELS.", "HALL OF FAME."),
                auraTag = "HIGH VOLTAGE"
            ),
            // 1: Late-night / midnight peak listener
            ReplayListeningPersona(
                archetypeTitle = "MIDNIGHT FREQUENCY",
                badgeCode = "AFTER-HOURS | NOCTURNE",
                wittyMascotQuote = "Headphones glowing past midnight with $topArtist on the deck.",
                rotatingHeadlines = listOf("AFTER HOURS.", "NEON STATIC.", "NIGHT SIGNAL."),
                auraTag = "NOCTURNE PULSE"
            ),
            // 2: Early morning / dawn commuter
            ReplayListeningPersona(
                archetypeTitle = "DAWN SIGNAL RUNNER",
                badgeCode = "SUNRISE | FIRST PLAY",
                wittyMascotQuote = "Before the city even wakes up, \"$topTrack\" is already spinning.",
                rotatingHeadlines = listOf("FIRST LIGHT.", "FRESH PRESS.", "WIDE AWAKE."),
                auraTag = "SOLAR BEAT"
            ),
            // 3: Obsessive single-track repeater
            ReplayListeningPersona(
                archetypeTitle = "THE LOOP ALCHEMIST",
                badgeCode = "REPEAT LOCK | ZERO SKIPS",
                wittyMascotQuote = "You spun \"$topTrack\" like it was paying rent. Zero skips allowed.",
                rotatingHeadlines = listOf("ZERO SKIPS.", "ON REPEAT.", "HOOK LOCKED."),
                auraTag = "INFINITE LOOP"
            ),
            // 4: Wide explorer across many artists
            ReplayListeningPersona(
                archetypeTitle = "THE GENRE VOYAGER",
                badgeCode = "CURATOR | ${data.uniqueArtistsCount} ARTISTS",
                wittyMascotQuote = "Stamped across ${data.uniqueArtistsCount} artists from $topArtist to $secondArtist.",
                rotatingHeadlines = listOf("BORDERLESS.", "CURATED.", "ALWAYS FRESH."),
                auraTag = "WORLD CURATOR"
            ),
            // 5: Long-form / full-album purist
            ReplayListeningPersona(
                archetypeTitle = "THE ALBUM PURIST",
                badgeCode = "SIDE A TO B | FULL PLAY",
                wittyMascotQuote = "Track-by-track discipline. You let every outro breathe with $topArtist.",
                rotatingHeadlines = listOf("FRONT TO BACK.", "PURE VINYL.", "NO SHUFFLE."),
                auraTag = "ANALOG SOUL"
            ),
            // 6: Deep discography devotee
            ReplayListeningPersona(
                archetypeTitle = "DISCOGRAPHY DEVOTEE",
                badgeCode = "VAULT | DEEP CUTS",
                wittyMascotQuote = "Not just the singles. You live in $topArtist's B-sides and hidden gems.",
                rotatingHeadlines = listOf("DEEP CUTS.", "TRUE STAN.", "ARCHIVIST."),
                auraTag = "CRATE DIGGER"
            ),
            // 7: High-tempo hook addict
            ReplayListeningPersona(
                archetypeTitle = "THE HOOK ADDICT",
                badgeCode = "CHORUS CHASER | PEAK",
                wittyMascotQuote = "Once \"$topTrack\" hits the bridge, the volume knob goes straight to 11.",
                rotatingHeadlines = listOf("MAX VOLUME.", "INSTANT HIT.", "ALL CHORUS."),
                auraTag = "MAIN CHARACTER"
            ),
            // 8: Weekly sprinter
            ReplayListeningPersona(
                archetypeTitle = "THE VELOCITY SPRINTER",
                badgeCode = "7-DAY SURGE | LIVE",
                wittyMascotQuote = "Fast rotation, zero filler. ${data.totalPlays} plays packed into one tight streak.",
                rotatingHeadlines = listOf("FAST LANE.", "HIGH TEMPO.", "NONSTOP."),
                auraTag = "HYPER DRIVE"
            ),
            // 9: Monthly mood curator
            ReplayListeningPersona(
                archetypeTitle = "THE MOOD SCULPTOR",
                badgeCode = "ERA CURATOR | MONTHLY",
                wittyMascotQuote = "Every chapter this month had $topArtist scoring the soundtrack.",
                rotatingHeadlines = listOf("CINEMATIC.", "ERA LOCKED.", "PURE MOOD."),
                auraTag = "VELVET AURA"
            ),
            // 10: Superfan prime
            ReplayListeningPersona(
                archetypeTitle = "SUPERFAN PRIME",
                badgeCode = "TOP 1% | FRONT ROW",
                wittyMascotQuote = "If $topArtist drops a surprise demo at 3 AM, you are already queued up.",
                rotatingHeadlines = listOf("FRONT ROW.", "DAY ONE.", "ENCORE READY."),
                auraTag = "LIGHTSTICK WAVE"
            ),
            // 11: Velvet repeater
            ReplayListeningPersona(
                archetypeTitle = "THE VELVET REPEATER",
                badgeCode = "BOUNZE! COLLECTOR",
                wittyMascotQuote = "All killer, no filler. $topArtist owns your headphones right now.",
                rotatingHeadlines = listOf("ALL KILLER.", "PURE VIBE.", "CERTIFIED."),
                auraTag = "GOLDEN EAR"
            ),
            // 12: Lyric scholar
            ReplayListeningPersona(
                archetypeTitle = "THE LYRIC SCHOLAR",
                badgeCode = "WORD FOR WORD | SYNC",
                wittyMascotQuote = "Every syllable of \"$topTrack\" memorized down to the millisecond.",
                rotatingHeadlines = listOf("EVERY WORD.", "KARAOKE PRO.", "SYNCED IN."),
                auraTag = "POET FREQUENCY"
            ),
            // 13: Global radio / broadcast tuner
            ReplayListeningPersona(
                archetypeTitle = "THE GLOBAL TUNER",
                badgeCode = "SIGNAL | MULTI-REGION",
                wittyMascotQuote = "Crossing borders effortlessly between $topArtist and $secondArtist.",
                rotatingHeadlines = listOf("WORLDWIDE.", "OPEN SIGNAL.", "NO BORDERS."),
                auraTag = "SATELLITE"
            ),
            // 14: Bass & rhythm chaser
            ReplayListeningPersona(
                archetypeTitle = "THE BASS CHASER",
                badgeCode = "SUB-HZ | HEAVY GROOVE",
                wittyMascotQuote = "Built for low-end punch. Your queue shakes the floor from track one.",
                rotatingHeadlines = listOf("SUB BASS.", "HEAVY HIT.", "FEEL THE KICK."),
                auraTag = "BASSLINE"
            ),
            // 15: Melody collector
            ReplayListeningPersona(
                archetypeTitle = "THE MELODY ARCHIVIST",
                badgeCode = "VAULT | TIMELESS",
                wittyMascotQuote = "Hand-picked keepers only. Your library reads like a museum exhibit.",
                rotatingHeadlines = listOf("TIMELESS.", "CURATED.", "KEEPERS ONLY."),
                auraTag = "ARCHIVE GOLD"
            )
        )

        val pickedIndex = when {
            data.totalMinutes >= 15_000L -> 0
            "night" in peak || "late" in peak || "midnight" in peak -> 1
            "morning" in peak || "dawn" in peak || "early" in peak -> 2
            topTrackPlays >= 18 || avgPlaysPerTrack >= 4.5f -> 3
            data.uniqueArtistsCount >= 22 || artistDiversity >= 0.42f -> 4
            avgMinPerPlay >= 4.2f -> 5
            data.totalPlays >= 40 && data.uniqueArtistsCount <= 12 -> 6
            topTrackPlays >= 8 -> 7
            "week" in period -> 8 + (abs(data.seedHash) % 4)
            "month" in period -> 9 + (abs(data.seedHash) % 5)
            "quarter" in period || "mid" in period -> 10 + (abs(data.seedHash) % 5)
            else -> abs(data.seedHash + data.totalPlays + data.uniqueArtistsCount * 7) % catalog.size
        }
        return catalog[pickedIndex.coerceIn(0, catalog.lastIndex)]
    }
}

@Composable
fun BounzeReplayGrandFinaleSlide(
    summary: ReplayCollectorSummaryData,
    onSaveAutoPlaylist: () -> Unit,
    onSavePosterImage: (ReplayPosterEdition) -> Unit,
    onExportStoryVideo: (ReplayPosterEdition) -> Unit,
    onShareStory: (ReplayPosterEdition) -> Unit,
    modifier: Modifier = Modifier,
    displayFont: FontFamily = FontFamily.SansSerif,
    monoFont: FontFamily = FontFamily.Monospace
) {
    var selectedStyleIdx by remember { mutableIntStateOf(0) }
    val selectedStyle = ReplayPosterEdition.entries[selectedStyleIdx]
    val palette = remember(summary.editionTitle, summary.seedHash, selectedStyleIdx) {
        BounzeReplayCreativeBrain.paletteForSlide(selectedStyleIdx, summary.seedHash)
    }
    val persona = remember(summary) { BounzeReplayCreativeBrain.analyzePersona(summary) }
    val hardInk = Color(0xFF09090D)

    var headlineIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(persona.rotatingHeadlines) {
        while (true) {
            delay(BounzeReplayPacing.WORD_SWAP_MS)
            headlineIdx = (headlineIdx + 1) % persona.rotatingHeadlines.size
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvasBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 22.dp.toPx()
            val dotColor = palette.primaryAccent.copy(alpha = 0.08f)
            var y = 0f
            while (y < size.height) {
                var x = 0f
                while (x < size.width) {
                    drawCircle(dotColor, 2.dp.toPx(), Offset(x, y))
                    x += step
                }
                y += step
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .fillMaxWidth()
                    .rotate(-1.4f)
                    .background(palette.primaryAccent)
                    .border(2.5.dp, hardInk)
                    .padding(vertical = 6.dp)
            ) {
                Text(
                    text = palette.marqueeText + palette.marqueeText,
                    color = hardInk,
                    fontFamily = monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE, velocity = 60.dp),
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${summary.editionTitle.uppercase()} | COLLECTOR POSTER",
                            color = palette.primaryAccent,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            letterSpacing = 1.0.sp
                        )
                        AnimatedContent(
                            targetState = persona.rotatingHeadlines[headlineIdx],
                            transitionSpec = {
                                (slideInVertically { it / 2 } + fadeIn(tween(240))) togetherWith
                                    (slideOutVertically { -it / 2 } + fadeOut(tween(200)))
                            },
                            label = "finaleHeadlineSwap"
                        ) { headline ->
                            Text(
                                text = headline,
                                color = palette.inkOnBg,
                                fontFamily = displayFont,
                                fontWeight = FontWeight.Black,
                                fontSize = 30.sp,
                                letterSpacing = (-0.8).sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.secondaryAccent)
                            .border(2.2.dp, hardInk, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${selectedStyleIdx + 1}/5",
                            color = hardInk,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ReplayPosterEdition.entries.forEachIndexed { idx, style ->
                        val active = idx == selectedStyleIdx
                        BounzeBrutalKeyButton(
                            label = style.label,
                            isActive = active,
                            activeFill = palette.primaryAccent,
                            inactiveFill = palette.cardSurface,
                            borderInk = hardInk,
                            shadowOffset = 2.5.dp,
                            cornerRadius = 8.dp,
                            fontFamily = monoFont,
                            onClick = { selectedStyleIdx = idx }
                        )
                    }
                }

                ReplayFullBleedPosterPreview(
                    edition = selectedStyle,
                    summary = summary,
                    persona = persona,
                    palette = palette,
                    displayFont = displayFont,
                    monoFont = monoFont
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeBrutalKeyButton(
                        label = "SAVE PNG",
                        icon = Icons.Rounded.Download,
                        isActive = true,
                        activeFill = palette.primaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = { onSavePosterImage(selectedStyle) },
                        modifier = Modifier.weight(1f)
                    )
                    BounzeBrutalKeyButton(
                        label = "IG STORY",
                        icon = Icons.Rounded.Share,
                        isActive = true,
                        activeFill = palette.secondaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = { onShareStory(selectedStyle) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BounzeBrutalKeyButton(
                        label = "SAVE PLAYLIST",
                        icon = Icons.Rounded.LibraryMusic,
                        isActive = false,
                        inactiveFill = palette.cardSurface,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = onSaveAutoPlaylist,
                        modifier = Modifier.weight(1f)
                    )
                    BounzeBrutalKeyButton(
                        label = "EXPORT REEL",
                        icon = Icons.Rounded.Movie,
                        isActive = true,
                        activeFill = palette.tertiaryAccent,
                        borderInk = hardInk,
                        fontFamily = monoFont,
                        onClick = { onExportStoryVideo(selectedStyle) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplayFullBleedPosterPreview(
    edition: ReplayPosterEdition,
    summary: ReplayCollectorSummaryData,
    persona: ReplayListeningPersona,
    palette: ReplayVisualPalette,
    displayFont: FontFamily,
    monoFont: FontFamily
) {
    val hardInk = Color(0xFF09090D)
    val surfaceBg = when (edition) {
        ReplayPosterEdition.VINYL_ZINE -> Color(0xFFF7F2E8)
        ReplayPosterEdition.CARTOON_POP -> Color(0xFFFFD84D)
        ReplayPosterEdition.HOLO_TCG -> Color(0xFF121024)
        ReplayPosterEdition.ZINE_RECEIPT -> Color(0xFFFAF8F2)
        ReplayPosterEdition.AUDIO_DNA -> Color(0xFF0B0E16)
    }
    val surfaceInk = if (surfaceBg.luminance() > 0.45f) hardInk else Color(0xFFFAF7F0)
    val accentA = palette.primaryAccent
    val accentB = palette.secondaryAccent
    val accentC = palette.tertiaryAccent
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 5.dp, bottom = 5.dp)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = 5.dp, y = 5.dp)
                .clip(shape)
                .background(hardInk)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(surfaceBg)
                .border(3.dp, hardInk, shape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accentA)
                            .border(2.dp, hardInk, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "BOUNZE! ${edition.label}",
                            color = hardInk,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = summary.editionTitle.uppercase(),
                        color = surfaceInk,
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 22.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false,
                    )
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(accentA)
                        .border(2.2.dp, hardInk, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(36.dp)) {
                        val w = size.width; val h = size.height
                        drawOval(hardInk, Offset(w * 0.22f, h * 0.26f), Size(w * 0.18f, h * 0.24f))
                        val wink = Path().apply {
                            moveTo(w * 0.58f, h * 0.30f)
                            lineTo(w * 0.76f, h * 0.38f)
                            lineTo(w * 0.58f, h * 0.46f)
                        }
                        drawPath(wink, hardInk, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        val smile = Path().apply {
                            moveTo(w * 0.28f, h * 0.60f)
                            quadraticTo(w * 0.50f, h * 0.84f, w * 0.72f, h * 0.60f)
                            close()
                        }
                        drawPath(smile, hardInk)
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (surfaceBg.luminance() > 0.45f) Color.White else Color(0xFF1A1E2E))
                    .border(2.2.dp, hardInk, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${persona.archetypeTitle}  |  ${persona.badgeCode}",
                        color = if (surfaceBg.luminance() > 0.45f) hardInk else accentA,
                        fontFamily = monoFont,
                        fontWeight = FontWeight.Black,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "\"${persona.wittyMascotQuote}\"",
                        color = surfaceInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniStatStamp("MINUTES", summary.totalMinutes.toString(), accentA, hardInk, monoFont, Modifier.weight(1f))
                MiniStatStamp("AVG BPM", "${summary.avgBpm}", accentB, hardInk, monoFont, Modifier.weight(1f))
                MiniStatStamp("HI-RES", "${summary.hiResPercent}%", accentC, hardInk, monoFont, Modifier.weight(1f))
            }

            val tracks = summary.topTracks.take(5).ifEmpty { listOf("Start Listening" to "BOUNZE!") }
            val artists = summary.topArtists.take(5).ifEmpty { listOf("Your Favorite Artist" to "1x") }

            when (edition) {
                ReplayPosterEdition.AUDIO_DNA -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF141926))
                            .border(2.2.dp, hardInk, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "SONIC SPECTRUM SIGNATURE | ${summary.topGenre.uppercase()}",
                            color = accentA,
                            fontFamily = monoFont,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            val heights = listOf(0.45f, 0.85f, 0.62f, 1.0f, 0.78f, 0.55f, 0.92f, 0.70f, 0.88f, 0.48f, 0.76f, 0.60f)
                            val cols = listOf(accentA, accentB, accentC)
                            heights.forEachIndexed { idx, frac ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height((64f * frac).dp)
                                        .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                        .background(cols[idx % cols.size])
                                        .border(1.6.dp, hardInk, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                )
                            }
                        }
                        tracks.take(3).forEachIndexed { idx, (t, a) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("0${idx + 1}", color = accentA, fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                                Spacer(Modifier.width(8.dp))
                                Text("$t | $a", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosterRosterBox("TOP TRACKS", accentA, surfaceBg, surfaceInk, hardInk, tracks, monoFont, Modifier.weight(1f))
                        PosterRosterBox("TOP ARTISTS", accentB, surfaceBg, surfaceInk, hardInk, artists, monoFont, Modifier.weight(1f))
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (surfaceBg.luminance() > 0.45f) Color.White else Color(0xFF171B2A))
                    .border(2.dp, hardInk, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("BOUNZE! OFFICIAL PRESSING", color = surfaceInk, fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 9.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                    Text("${summary.periodSubtitle.uppercase()} | ${persona.auraTag}", color = surfaceInk.copy(alpha = 0.72f), fontFamily = monoFont, fontWeight = FontWeight.Bold, fontSize = 8.5.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(3, 1, 2, 4, 1, 3, 2, 1, 4, 2, 1, 3).forEach { w ->
                        Box(Modifier.width(w.dp).height(22.dp).background(surfaceInk))
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatStamp(
    label: String,
    value: String,
    fill: Color,
    ink: Color,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(fill)
            .border(2.2.dp, ink, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp)
    ) {
        Text(label, color = ink.copy(alpha = 0.8f), fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp)
        Text(value, color = ink, fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
    }
}

@Composable
private fun PosterRosterBox(
    header: String,
    badgeColor: Color,
    parentBg: Color,
    ink: Color,
    hardInk: Color,
    items: List<Pair<String, String>>,
    monoFont: FontFamily,
    modifier: Modifier = Modifier
) {
    val boxBg = if (parentBg.luminance() > 0.45f) Color.White else Color(0xFF171B2A)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(boxBg)
            .border(2.2.dp, hardInk, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(badgeColor)
                .border(1.5.dp, hardInk, RoundedCornerShape(5.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(header, color = hardInk, fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp)
        }
        items.forEachIndexed { idx, (primary, secondary) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${idx + 1}", color = if (boxBg.luminance() > 0.45f) hardInk else badgeColor, fontFamily = monoFont, fontWeight = FontWeight.Black, fontSize = 11.sp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(primary, color = ink, fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    if (secondary.isNotBlank()) {
                        Text(secondary, color = ink.copy(alpha = 0.65f), fontFamily = monoFont, fontSize = 8.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
                    }
                }
            }
        }
    }
}
