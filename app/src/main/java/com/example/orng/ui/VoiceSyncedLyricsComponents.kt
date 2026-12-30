package com.example.orng.ui
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.text.TextStyle

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.orng.audio.AudioAnalysisBus
import com.example.orng.lyrics.LiveVocalSyncSnapshot
import com.example.orng.lyrics.LiveVocalSyncTracker
import com.example.orng.lyrics.LyricLine
import com.example.orng.lyrics.ParsedLyrics
import com.example.orng.lyrics.TimedLyricLinePlan
import com.example.orng.lyrics.VocalSyncLyricsEngine
import com.example.orng.lyrics.VoiceSyncGranularity
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun rememberLiveVocalSyncState(
    activeLineIndex: Int,
    activeLine: LyricLine?,
    nextLineStartMs: Long,
    positionMs: Long,
    isPlaying: Boolean,
    voiceSyncEnabled: Boolean,
    parsedLyrics: ParsedLyrics? = null,
    allowAutoGlobalOffset: Boolean = false
): Pair<TimedLyricLinePlan?, LiveVocalSyncSnapshot> {
    val trackResetKey = parsedLyrics?.lines?.firstOrNull()?.text.orEmpty() + "_" + (parsedLyrics?.lines?.size ?: 0)
    val tracker = remember(trackResetKey) { LiveVocalSyncTracker() }
    val latestPositionMs by rememberUpdatedState(positionMs)
    val latestIsPlaying by rememberUpdatedState(isPlaying)
    val latestParsed by rememberUpdatedState(parsedLyrics)

    val plan = remember(activeLineIndex, activeLine?.timestampMs, activeLine?.text, nextLineStartMs) {
        if (activeLine == null || activeLineIndex < 0) null
        else VocalSyncLyricsEngine.buildLinePlan(activeLineIndex, activeLine, nextLineStartMs)
    }
    val latestPlan by rememberUpdatedState(plan)

    var snapshot by remember(trackResetKey) { mutableStateOf(LiveVocalSyncSnapshot()) }

    LaunchedEffect(trackResetKey, voiceSyncEnabled) {
        while (isActive) {
            val currentPlan = latestPlan
            val currentParsed = latestParsed
            if (currentPlan == null && currentParsed == null) {
                snapshot = LiveVocalSyncSnapshot()
                delay(90L)
                continue
            }
            val playingNow = latestIsPlaying
            snapshot = tracker.step(
                plan = currentPlan,
                positionMs = latestPositionMs,
                telemetry = AudioAnalysisBus.telemetry.value,
                isPlaying = playingNow,
                voiceSyncEnabled = voiceSyncEnabled,
                parsedLyrics = currentParsed,
                allowAutoGlobalOffset = allowAutoGlobalOffset
            )
            delay(if (playingNow) 16L else 85L)
        }
    }

    return plan to snapshot
}

@Composable
fun VocalSyncStatusStrip(
    voiceSyncEnabled: Boolean,
    granularity: VoiceSyncGranularity,
    snapshot: LiveVocalSyncSnapshot,
    onToggleVoiceSync: () -> Unit,
    onCycleGranularity: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val activeGlow by animateColorAsState(
        targetValue = if (voiceSyncEnabled && snapshot.isVoiceActive) Color(0xFFCCFF00) else Color(0xFF282B3A),
        animationSpec = tween(140),
        label = "vocal_lock_glow"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF14151E))
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (voiceSyncEnabled) Color(0xFFCCFF00) else Color(0xFF252836))
                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                .bouncyClick {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onToggleVoiceSync()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (voiceSyncEnabled) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                contentDescription = "Voice Sync",
                tint = if (voiceSyncEnabled) Color(0xFF111111) else Color(0xFF94A3B8),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (voiceSyncEnabled) "VOICE SYNC" else "SYNC OFF",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = if (voiceSyncEnabled) Color(0xFF111111) else Color(0xFF94A3B8)
            )
        }

        Canvas(
            modifier = Modifier
                .width(34.dp)
                .height(18.dp)
        ) {
            val energy = if (voiceSyncEnabled) snapshot.vocalEnergy else 0f
            val weights = floatArrayOf(0.45f, 0.85f, 1.0f, 0.78f, 0.52f)
            val gap = 2.dp.toPx()
            val bw = ((size.width - gap * 4) / 5f).coerceAtLeast(2f)
            for (i in 0..4) {
                val hFrac = (0.18f + energy * weights[i] * 1.45f).coerceIn(0.18f, 1f)
                val bh = size.height * hFrac
                drawRoundRect(
                    color = if (snapshot.isVoiceActive && voiceSyncEnabled) activeGlow else Color(0xFF475569),
                    topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                    size = Size(bw, bh),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                )
            }
        }

        Text(
            text = if (voiceSyncEnabled) {
                val sign = if (snapshot.autoDriftMs >= 0L) "+" else ""
                "LOCK ${sign}${snapshot.autoDriftMs}ms"
            } else {
                "MANUAL CLOCK"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            ),
            color = if (snapshot.isVoiceActive && voiceSyncEnabled) Color(0xFFCCFF00) else Color(0xFFCBD5E1),
            modifier = Modifier.weight(1f)
        )

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF7CD4FF))
                .border(1.5.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
                .bouncyClick {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCycleGranularity()
                }
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = "Granularity",
                tint = Color(0xFF111111),
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = granularity.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = tokens.monoFont,
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = Color(0xFF111111)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoiceSyncedSyllableLine(
    plan: TimedLyricLinePlan?,
    fallbackText: String,
    snapshot: LiveVocalSyncSnapshot,
    granularity: VoiceSyncGranularity,
    isActiveLine: Boolean,
    isPassedLine: Boolean,
    fontSize: TextUnit,
    activeColor: Color,
    sungColor: Color,
    upcomingColor: Color,
    activePillBg: Color = Color(0xFFCCFF00),
    activePillInk: Color = Color(0xFF111111),
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current

    if (!isActiveLine || plan == null || plan.words.isEmpty() || granularity == VoiceSyncGranularity.LINE) {
        Text(
            text = fallbackText,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = tokens.displayFont,
                fontWeight = if (isActiveLine) FontWeight.Black else FontWeight.Bold,
                fontSize = fontSize,
                lineHeight = fontSize * 1.24f
            ),
            color = when {
                isActiveLine -> activeColor
                isPassedLine -> sungColor
                else -> upcomingColor
            },
            textAlign = textAlign,
            modifier = modifier.fillMaxWidth()
        )
        return
    }

    val progress = snapshot.voiceAdjustedProgress.coerceIn(0f, 1f)
    val rowHoriz = when (textAlign) {
        TextAlign.Center -> Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
        TextAlign.End, TextAlign.Right -> Arrangement.spacedBy(7.dp, Alignment.End)
        else -> Arrangement.spacedBy(7.dp, Alignment.Start)
    }

    // Silky 60fps Kinetic Word Engine:
    // - Keeps every whole word 100% intact (ZERO mid-word splits or text reflow jitter!)
    // - Active word smoothly spring-lifts & scales via GPU graphicsLayer
    // - Sweeps a liquid left-to-right gradient across the active word as syllables are sung!
    FlowRow(
        horizontalArrangement = rowHoriz,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        var flatSylCounter = 0
        plan.words.forEach { word ->
            val wordStartFlat = flatSylCounter
            val wordEndFlat = wordStartFlat + word.syllables.size - 1
            flatSylCounter += word.syllables.size

            val wordStartFrac = word.syllables.firstOrNull()?.startFrac ?: 0f
            val wordEndFrac = word.endFrac.coerceAtLeast(wordStartFrac + 0.005f)

            val wordIsActive = word.wordIndex == snapshot.activeWordIndex ||
                (snapshot.activeSyllableIndex in wordStartFlat..wordEndFlat)
            val wordIsSung = !wordIsActive && (
                (snapshot.activeWordIndex > word.wordIndex) ||
                    progress >= wordEndFrac
                )

            // Compute exact 0f..1f left-to-right fill inside the currently sung word
            val targetFill = when {
                wordIsSung -> 1f
                wordIsActive -> {
                    val sylCount = word.syllables.size.coerceAtLeast(1)
                    if (snapshot.activeSyllableIndex in wordStartFlat..wordEndFlat) {
                        val localIdx = (snapshot.activeSyllableIndex - wordStartFlat).coerceIn(0, sylCount - 1)
                        val curFill = snapshot.activeSyllableFill.coerceIn(0.15f, 1f)
                        ((localIdx + curFill) / sylCount.toFloat()).coerceIn(0.05f, 1f)
                    } else {
                        ((progress - wordStartFrac) / (wordEndFrac - wordStartFrac)).coerceIn(0.08f, 1f)
                    }
                }
                else -> 0f
            }

            val smoothScale by animateFloatAsState(
                targetValue = when {
                    wordIsActive -> 1.08f
                    wordIsSung -> 1.0f
                    else -> 0.985f
                },
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
                label = "kw_scale_${word.wordIndex}"
            )
            val smoothLiftPx by animateFloatAsState(
                targetValue = if (wordIsActive) -5.5f else 0f,
                animationSpec = spring(dampingRatio = 0.64f, stiffness = 340f),
                label = "kw_lift_${word.wordIndex}"
            )
            val smoothFill by animateFloatAsState(
                targetValue = targetFill,
                animationSpec = tween(durationMillis = if (wordIsActive) 65 else 140),
                label = "kw_fill_${word.wordIndex}"
            )

            val dimUpcoming = upcomingColor.copy(alpha = 0.42f)
            val litStart = if (wordIsActive) activePillInk else sungColor
            val wordStyle = when {
                wordIsSung -> TextStyle(
                    fontFamily = tokens.displayFont,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.24f,
                    fontWeight = FontWeight.ExtraBold,
                    color = sungColor
                )
                wordIsActive -> {
                    val stopA = (smoothFill - 0.06f).coerceIn(0.001f, 0.96f)
                    val stopB = (smoothFill + 0.14f).coerceIn(stopA + 0.01f, 1f)
                    TextStyle(
                        fontFamily = tokens.displayFont,
                        fontSize = fontSize,
                        lineHeight = fontSize * 1.24f,
                        fontWeight = FontWeight.Black,
                        brush = Brush.horizontalGradient(
                            0.0f to litStart,
                            stopA to litStart,
                            stopB to dimUpcoming,
                            1.0f to dimUpcoming
                        )
                    )
                }
                else -> TextStyle(
                    fontFamily = tokens.displayFont,
                    fontSize = fontSize,
                    lineHeight = fontSize * 1.24f,
                    fontWeight = FontWeight.Bold,
                    color = dimUpcoming
                )
            }

            val wordBoxMod = Modifier
                .graphicsLayer {
                    scaleX = smoothScale
                    scaleY = smoothScale
                    translationY = smoothLiftPx
                    transformOrigin = TransformOrigin(0.5f, 0.72f)
                }
                .then(
                    if (wordIsActive && activePillBg != Color.Transparent) {
                        Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(activePillBg.copy(alpha = 0.92f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    } else {
                        Modifier
                    }
                )

            Box(modifier = wordBoxMod) {
                Text(
                    text = word.text,
                    style = wordStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
