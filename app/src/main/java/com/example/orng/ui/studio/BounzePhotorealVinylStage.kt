/*
 * Studio photorealistic vinyl pressing & direct-drive turntable engine for BOUNZE!.
 * Licensed under the GNU General Public License v3.0 (see LICENSE and NOTICE).
 */
package com.example.orng.ui.studio

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

// Keep the latest phases on the UI thread when the player leaves composition for Appearance.
private val lastRecordPhases = object : LinkedHashMap<String, Float>(8, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Float>?): Boolean = size > 8
}

private const val RECORD_WIDTH_FRACTION = 0.703f
private const val RECORD_HEIGHT_FRACTION = 0.446f
private const val VINYL_SPIN_33_DEG_PER_SEC = 28.0f
private const val VINYL_SPIN_45_DEG_PER_SEC = 37.8f
private const val TONEARM_REST_PROGRESS = -0.085f
private const val TONEARM_GROOVE_BANDS = 24
private const val WAX_BITMAP_SIZE = 640

// =================================================================================================
// DIRECT-DRIVE TURNTABLE & S-CURVE TONEARM KINEMATIC GEOMETRY
// =================================================================================================

internal class RecordGeometry(
    val bounds: Size,
    mountTopInset: Int = 0,
    maxDiscBottom: Float? = null,
    val landscape: Boolean = false,
    /** Keeps all of a portrait disc and its arm on screen, for previews. */
    val wholeDisc: Boolean = false,
) {
    private val beside = (landscape && wholeDisc) || (!landscape && wholeDisc)
    val radius = if (landscape) {
        if (wholeDisc) minOf(bounds.height * 0.46f, bounds.width * 0.392f)
        else minOf(bounds.height * 0.54f, bounds.width * 0.60f)
    } else {
        val widthFraction = if (wholeDisc) 0.392f else RECORD_WIDTH_FRACTION
        val base = minOf(bounds.width * widthFraction, bounds.height * RECORD_HEIGHT_FRACTION)
        if (maxDiscBottom != null && maxDiscBottom > 0f) minOf(base, maxDiscBottom / 2f) else base
    }
    val unit = radius / RECORD_WIDTH_FRACTION
    val reach = (radius * if (landscape || wholeDisc) 1.24f else 1.39f).coerceAtLeast(1f)
    val outer = radius * 0.952f
    val inner = radius * 0.565f
    val platterOuterRadius = radius * 1.056f
    val strobeRingMidRadius = radius * 1.031f
    val center: Offset
    val pivot: Offset

    init {
        if (beside) {
            center = Offset(
                (radius * 1.06f + bounds.width * 0.022f).coerceAtMost(bounds.width * 0.50f),
                if (landscape) bounds.height * 0.50f else (radius * 1.07f).coerceAtMost(bounds.height * 0.54f),
            )
            pivot = Offset(
                (center.x + radius * 1.13f).coerceAtMost(bounds.width - unit * 0.095f),
                (center.y - radius * 0.62f).coerceAtLeast(unit * 0.135f),
            )
        } else if (landscape) {
            // Portrait-style cropped close-up disc in landscape with the natural
            // 1.24x tonearm reach anchored in the top-right corner of the vinyl pane.
            pivot = Offset(
                bounds.width * 0.89f,
                maxOf(bounds.height * 0.14f, mountTopInset + unit * 0.088f).coerceAtMost(bounds.height * 0.35f),
            )
            val centerY = bounds.height * 0.50f
            val vertical = centerY - pivot.y
            val maxDistance = (reach + inner - radius * 0.02f).coerceAtLeast(0f)
            val maxHorizontal = sqrt((maxDistance * maxDistance - vertical * vertical).coerceAtLeast(0f))
            center = Offset(maxOf(bounds.width * 0.16f, pivot.x - maxHorizontal), centerY)
        } else {
            pivot = Offset(
                bounds.width * 0.895f,
                maxOf(bounds.width * 0.125f, mountTopInset + unit * 0.088f).coerceAtMost(radius * 1.6f),
            )
            val vertical = radius - pivot.y
            val maxDistance = (reach + inner - radius * 0.02f).coerceAtLeast(0f)
            val maxHorizontal = sqrt((maxDistance * maxDistance - vertical * vertical).coerceAtLeast(0f))
            center = Offset(maxOf(bounds.width * 0.163f, pivot.x - maxHorizontal), radius)
        }
    }

    private val distance = (center - pivot).getDistance()
    private val towardCenter = atan2(center.y - pivot.y, center.x - pivot.x)

    fun angle(progress: Float): Float {
        val groove = outer + (inner - outer) * progress.coerceIn(-0.11f, 1.03f)
        val cosine = (reach * reach + distance * distance - groove * groove) /
            (2f * reach * distance).coerceAtLeast(1f)
        return towardCenter - acos(cosine.coerceIn(-1f, 1f))
    }

    fun tip(progress: Float): Offset = polar(pivot, reach, angle(progress))

    fun fraction(angle: Float, allowRestZone: Boolean = false): Float {
        val minAngle = angle(if (allowRestZone) TONEARM_REST_PROGRESS else 0f)
        val maxAngle = angle(1f)
        val lo = minOf(minAngle, maxAngle)
        val hi = maxOf(minAngle, maxAngle)
        val clampedAngle = angle.coerceIn(lo, hi)
        val point = polar(pivot, reach, clampedAngle)
        val raw = (outer - (point - center).getDistance()) / (outer - inner).coerceAtLeast(1f)
        return if (allowRestZone) raw.coerceIn(TONEARM_REST_PROGRESS, 1f) else raw.coerceIn(0f, 1f)
    }

    /** Center of the mechanical hydraulic cueing lever pivot beside the gimbal collar. */
    fun cueLeverPivot(): Offset = pivot + Offset(unit * 0.044f, unit * 0.098f)

    /** Center of the machined anti-skate rotary dial adjacent to the gimbal base. */
    fun antiSkateDialCenter(): Offset = pivot + Offset(-unit * 0.048f, unit * 0.088f)

    /** Position of the armrest cradle latch where the tonearm parks at rest. */
    fun armRestCradleCenter(): Offset = polar(pivot, reach * 0.44f, angle(TONEARM_REST_PROGRESS))

    /** Position of the optical strobe pilot lamp bezel at lower-left platter perimeter. */
    fun strobeLampPosition(): Offset {
        val lampAngleDeg = if (landscape) 142f else 136f
        val rad = lampAngleDeg * (PI / 180.0).toFloat()
        return polar(center, platterOuterRadius + unit * 0.030f, rad)
    }

    /**
     * Computes clean non-overlapping bounds on the plinth deck for the engraved
     * machined BOUNZE! nameplate badge.
     */
    fun hardwareBadgeRect(): Rect {
        val w = (bounds.width * if (landscape) 0.25f else 0.34f)
            .coerceIn(96f, 168f)
            .coerceAtMost(bounds.width * 0.44f)
        val h = (w * 0.305f).coerceIn(30f, 48f)
        val margin = (unit * 0.038f).coerceIn(10f, 20f)
        // Place cleanly at bottom-right plinth apron (below tonearm travel) when space allows,
        // otherwise top-left or bottom-left corner away from disc center.
        val rightX = (bounds.width - w - margin).coerceAtLeast(margin)
        val bottomY = (bounds.height - h - margin).coerceAtLeast(margin)
        val candidateBottomRight = Rect(Offset(rightX, bottomY), Size(w, h))
        val discDistBR = (candidateBottomRight.center - center).getDistance()
        if (discDistBR > radius * 0.88f || wholeDisc) {
            return candidateBottomRight
        }
        return Rect(Offset(margin, bottomY), Size(w, h))
    }

    /**
     * Ergonomic hit test along the headshell, finger lift, bayonet collar, and lower S-bend shaft
     * so dragging the metallic tonearm feels immediate and natural on touchscreens.
     */
    fun hitTestTonearm(point: Offset, progress: Float, tolerancePx: Float): Boolean {
        val tipPos = tip(progress)
        val armVec = tipPos - pivot
        // Cover lower shaft + locking collar + headshell + finger lift (0.48..1.06 of reach)
        val grabStart = pivot + armVec * 0.48f
        val grabEnd = pivot + armVec * 1.05f
        val seg = grabEnd - grabStart
        val segLenSq = (seg.x * seg.x + seg.y * seg.y).coerceAtLeast(1f)
        val rel = point - grabStart
        val proj = ((rel.x * seg.x + rel.y * seg.y) / segLenSq).coerceIn(0f, 1f)
        val closest = grabStart + seg * proj
        val distToArm = (point - closest).getDistance()
        val distToHead = (point - tipPos).getDistance()
        val headHalo = maxOf(tolerancePx * 1.85f, unit * 0.145f)
        val shaftHalo = maxOf(tolerancePx * 1.25f, unit * 0.088f)
        return distToHead <= headHalo || distToArm <= shaftHalo
    }

    fun hitTestCueLever(point: Offset, tolerancePx: Float): Boolean {
        val cueCenter = cueLeverPivot() + Offset(unit * 0.015f, unit * 0.008f)
        val hitR = maxOf(tolerancePx * 1.15f, unit * 0.070f)
        return (point - cueCenter).getDistance() <= hitR
    }

    fun hitTestHardwareBadge(point: Offset): Boolean {
        val rect = hardwareBadgeRect()
        return rect.inflate(8f).contains(point)
    }
}

private fun polar(center: Offset, radius: Float, radians: Float): Offset =
    center + Offset(cos(radians) * radius, sin(radians) * radius)

private fun degrees(radians: Float): Float = radians * (180f / PI.toFloat())

private fun shortestAngleDelta(fromRad: Float, toRad: Float): Float {
    val raw = toRad - fromRad
    return atan2(sin(raw), cos(raw))
}

// =================================================================================================
// MAIN TURNTABLE STAGE COMPOSABLE (100% BACKWARD-COMPATIBLE SIGNATURE)
// =================================================================================================

@Composable
fun VinylArtwork(
    artwork: Any?,
    isPlaying: Boolean,
    shown: () -> Float,
    modifier: Modifier,
    onScrub: ((Float) -> Unit)? = null,
    onFinish: () -> Unit = {},
    onCancel: () -> Unit = {},
    trackKey: String = "",
    palette: Color = LocalPlayerAccent.current,
    appearance: VinylAppearance? = null,
    moving: () -> Float = { 0f },
    showArm: Boolean = true,
    landscape: Boolean = false,
    wholeDisc: Boolean = landscape,
    onSeekFraction: ((Float) -> Unit)? = null,
    durationMs: Long = 0L,
    showHardwareBadge: Boolean = true,
    showStrobeRim: Boolean = true,
    rpmMode: Int = 33,
    onRpmToggle: ((Int) -> Unit)? = null,
) {
    val saved by BounzeHardwareStageSettings.vinylAppearance.collectAsState()
    val style = appearance ?: saved
    val reduced by BounzeHardwareStageSettings.reduceAnimation.collectAsState()
    val blurReduced by BounzeHardwareStageSettings.reduceDynamicBlur.collectAsState()
    val scope = rememberCoroutineScope()

    var seeking by remember { mutableStateOf(false) }
    var localCueLifted by remember(trackKey) { mutableStateOf(false) }
    var activeRpm by remember(rpmMode) { mutableIntStateOf(if (rpmMode == 45) 45 else 33) }
    var localDragOverride by remember(trackKey) { mutableStateOf<Float?>(null) }
    val needleDropImpulse = remember(trackKey) { Animatable(0f) }

    val externalSeekCallback: ((Float) -> Unit)? = remember(onScrub, onSeekFraction) {
        if (onScrub == null && onSeekFraction == null) null
        else { frac ->
            onScrub?.invoke(frac)
            onSeekFraction?.invoke(frac)
        }
    }

    val effectiveShown: () -> Float = {
        localDragOverride ?: shown()
    }

    val handleNeedleDrop: () -> Unit = {
        scope.launch {
            needleDropImpulse.snapTo(1f)
            needleDropImpulse.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
    }

    val handleToggleRpm: () -> Unit = {
        val next = if (activeRpm == 33) 45 else 33
        activeRpm = next
        onRpmToggle?.invoke(next)
    }

    // If no external seek callback is wired, smoothly settle a manual drag back to live shown()
    // after the user finishes inspecting/dropping the stylus so the tonearm never appears frozen.
    LaunchedEffect(seeking, localDragOverride, externalSeekCallback) {
        if (!seeking && localDragOverride != null && externalSeekCallback == null) {
            delay(1_800L)
            val startVal = localDragOverride ?: return@LaunchedEffect
            val targetVal = shown().coerceIn(0f, 1f)
            if (abs(startVal - targetVal) > 0.004f) {
                val settle = Animatable(startVal)
                settle.animateTo(
                    targetValue = targetVal,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 240f),
                ) {
                    localDragOverride = value
                }
            }
            localDragOverride = null
        }
    }

    Box(modifier) {
        VinylDisc(
            artwork = artwork,
            trackKey = trackKey,
            style = style,
            palette = palette,
            spin = isPlaying && !reduced && !localCueLifted,
            shown = effectiveShown,
            seeking = { seeking },
            modifier = Modifier.fillMaxSize(),
            coastOnPause = true,
            landscape = landscape,
            wholeDisc = wholeDisc,
            rpmMode = activeRpm,
            showStrobeRim = showStrobeRim,
            showHardwareBadge = showHardwareBadge,
            needleDropImpulse = { needleDropImpulse.value },
            armLifted = { localCueLifted || seeking },
            onToggleRpm = if (!showArm) handleToggleRpm else null,
        )
        if (showArm) {
            VinylTonearm(
                shown = effectiveShown,
                onScrub = { frac ->
                    localDragOverride = frac
                    externalSeekCallback?.invoke(frac.coerceIn(0f, 1f))
                },
                onFinish = {
                    val dropped = localDragOverride
                    if (dropped != null && dropped < -0.02f) {
                        localCueLifted = true
                    } else if (localCueLifted) {
                        localCueLifted = false
                    }
                    if (externalSeekCallback != null) {
                        if (dropped != null) {
                            externalSeekCallback.invoke(dropped.coerceIn(0f, 1f))
                        }
                        localDragOverride = null
                    }
                    handleNeedleDrop()
                    onFinish()
                },
                onCancel = {
                    localDragOverride = null
                    onCancel()
                },
                onSeeking = { seeking = it },
                reduced = reduced,
                blurReduced = blurReduced,
                moving = moving,
                modifier = Modifier.fillMaxSize(),
                durationMs = durationMs,
                trackKey = trackKey,
                isPlaying = isPlaying && !localCueLifted,
                landscape = landscape,
                wholeDisc = wholeDisc,
                onSeekFraction = onSeekFraction,
                cueLifted = localCueLifted,
                onToggleCue = {
                    localCueLifted = !localCueLifted
                    if (!localCueLifted) handleNeedleDrop()
                },
                onNeedleDrop = handleNeedleDrop,
                rpmMode = activeRpm,
                showHardwareBadge = showHardwareBadge,
                onToggleRpm = handleToggleRpm,
            )
        }
    }
}

// =================================================================================================
// OFF-THREAD PROCEDURAL WAX PRESSING CACHE (16 AUTHENTIC FINISHES)
// =================================================================================================

private data class WaxBitmapKey(
    val finish: VinylFinish,
    val albumKey: String,
    val baseValue: ULong,
    val tintValue: ULong,
    val darkTintValue: ULong,
    val accentValue: ULong,
    val hasArtwork: Boolean,
)

private val waxBitmapCache = object : LinkedHashMap<WaxBitmapKey, ImageBitmap>(10, 0.75f, true) {
    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<WaxBitmapKey, ImageBitmap>?): Boolean = size > 10
}

private fun getCachedWaxBitmap(key: WaxBitmapKey): ImageBitmap? = synchronized(waxBitmapCache) {
    waxBitmapCache[key]
}

private fun bakeVinylWaxBitmap(
    key: WaxBitmapKey,
    base: Color,
    tint: Color,
    darkTint: Color,
    accent: Color,
): ImageBitmap {
    getCachedWaxBitmap(key)?.let { return it }
    val size = WAX_BITMAP_SIZE
    val bitmap = ImageBitmap(size, size)
    val canvas = ComposeCanvas(bitmap)
    val r = size / 2f
    val center = Offset(r, r)
    val cache = buildVinylWaxCache(key.finish, key.albumKey, r, center, base, tint, darkTint, accent)
    val discClip = Path().apply { addOval(Rect(Offset.Zero, Size(size.toFloat(), size.toFloat()))) }
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = canvas,
        size = Size(size.toFloat(), size.toFloat()),
    ) {
        clipPath(discClip) {
            drawVinylWax(key.finish, r, center, base, tint, darkTint, accent, key.hasArtwork, cache)
        }
    }
    synchronized(waxBitmapCache) {
        waxBitmapCache[key] = bitmap
    }
    return bitmap
}

fun prebakeVinylWax(
    style: VinylAppearance,
    albumKey: String,
    palette: Color,
    hasArtwork: Boolean,
) {
    if (style.finish.isRadiallySymmetric()) return
    if (style.finish == VinylFinish.PICTURE_DISC && hasArtwork) return
    val colors = resolveVinylColors(style, palette)
    val key = WaxBitmapKey(
        finish = style.finish,
        albumKey = albumKey,
        baseValue = colors.base.value,
        tintValue = colors.tint.value,
        darkTintValue = colors.darkTint.value,
        accentValue = colors.accent.value,
        hasArtwork = style.finish == VinylFinish.PICTURE_DISC && hasArtwork,
    )
    if (getCachedWaxBitmap(key) != null) return
    bakeVinylWaxBitmap(key, colors.base, colors.tint, colors.darkTint, colors.accent)
}

private fun VinylFinish.isRadiallySymmetric(): Boolean = when (this) {
    VinylFinish.PLAIN,
    VinylFinish.TRANSLUCENT,
    VinylFinish.COLOR_IN_COLOR,
    VinylFinish.METALLIC,
    VinylFinish.GOLD_RECORD -> true
    else -> false
}

// =================================================================================================
// DIRECT-DRIVE PLATTER, STROBE RIM (33⅓ / 45 RPM) & REALISTIC ANGULAR INERTIA ENGINE
// =================================================================================================

@Composable
fun VinylDisc(
    artwork: Any?,
    trackKey: String,
    style: VinylAppearance,
    palette: Color,
    spin: Boolean,
    shown: () -> Float,
    seeking: () -> Boolean,
    modifier: Modifier,
    albumKey: String = trackKey,
    labelPlacement: ((LayoutCoordinates, () -> Float) -> Unit)? = null,
    coastOnPause: Boolean = false,
    coverAlpha: () -> Float = { 1f },
    mountTopInset: Int = 0,
    maxDiscBottom: Float? = null,
    landscape: Boolean = false,
    dropElevation: () -> Float = { 0f },
    wholeDisc: Boolean = false,
    /** Set in the Tape Deck layout: draw this song's tape instead of a record. */
    tapeDeck: StudioTapeSong? = null,
    /** In the Tape Deck layout: whether this is the playing song's reel set (it plays the reload). */
    tapeDeckCurrent: Boolean = false,
    rpmMode: Int = 33,
    showStrobeRim: Boolean = true,
    showHardwareBadge: Boolean = true,
    needleDropImpulse: () -> Float = { 0f },
    armLifted: () -> Boolean = { false },
    onToggleRpm: (() -> Unit)? = null,
) {
    if (tapeDeck != null) {
        TapeDeck(
            tapeDeck, artwork, trackKey, palette, spin, shown, seeking, modifier, labelPlacement,
            coastOnPause, coverAlpha, mountTopInset, maxDiscBottom, landscape, dropElevation, wholeDisc,
            tapeDeckCurrent,
        )
        return
    }
    var rotation by remember(trackKey) { mutableFloatStateOf(lastRecordPhases[trackKey] ?: 0f) }
    var angularVelocity by remember(trackKey) {
        mutableFloatStateOf(
            if (spin) (if (rpmMode == 45) VINYL_SPIN_45_DEG_PER_SEC else VINYL_SPIN_33_DEG_PER_SEC) else 0f,
        )
    }
    val foreground = rememberIsForeground()
    val coverAngle: () -> Float = remember(trackKey) { { rotation } }
    val latestSpin by rememberUpdatedState(spin)
    val latestCoast by rememberUpdatedState(coastOnPause)
    val latestRpm by rememberUpdatedState(rpmMode)
    val latestDropImpulse by rememberUpdatedState(needleDropImpulse)
    val latestArmLifted by rememberUpdatedState(armLifted)
    val latestOnToggleRpm by rememberUpdatedState(onToggleRpm)
    val view = LocalView.current
    val measurer = rememberTextMeasurer()

    DisposableEffect(trackKey) {
        onDispose { lastRecordPhases[trackKey] = rotation }
    }

    // Authentic direct-drive high-torque motor spin-up & heavy aluminum platter inertia coast-down.
    LaunchedEffect(spin, coastOnPause, foreground, trackKey, rpmMode) {
        if (!foreground) {
            angularVelocity = if (latestSpin) {
                if (latestRpm == 45) VINYL_SPIN_45_DEG_PER_SEC else VINYL_SPIN_33_DEG_PER_SEC
            } else 0f
            return@LaunchedEffect
        }
        if (!latestSpin && !latestCoast && angularVelocity <= 0.05f) {
            angularVelocity = 0f
            return@LaunchedEffect
        }
        var previousFrame = withInfiniteAnimationFrameNanos { it }
        while (latestSpin || angularVelocity > 0.08f) {
            val frame = withInfiniteAnimationFrameNanos { it }
            val dt = ((frame - previousFrame) / 1_000_000_000f).coerceIn(0f, 0.05f)
            previousFrame = frame

            val baseTargetOmega = if (latestRpm == 45) VINYL_SPIN_45_DEG_PER_SEC else VINYL_SPIN_33_DEG_PER_SEC
            // Slight stylus-drag torque dip during needle landing that quartz servo immediately corrects.
            val dropDrag = latestDropImpulse().coerceIn(0f, 1f) * 4.8f
            val targetOmega = if (latestSpin) (baseTargetOmega - dropDrag).coerceAtLeast(6f) else 0f

            if (latestSpin) {
                // High-torque direct-drive exponential approach (~0.24s lock time)
                val torqueGain = 1f - exp(-8.5f * dt)
                angularVelocity += (targetOmega - angularVelocity) * torqueGain
            } else if (latestCoast) {
                // Heavy die-cast aluminum platter viscous bearing decay + dry friction stop
                val frictionDecay = exp(-2.75f * dt)
                angularVelocity = (angularVelocity * frictionDecay - 3.2f * dt).coerceAtLeast(0f)
            } else {
                angularVelocity = 0f
            }

            if (angularVelocity > 0.01f) {
                rotation = (rotation + angularVelocity * dt) % 360f
            }
        }
        angularVelocity = 0f
    }

    val picture = style.finish == VinylFinish.PICTURE_DISC
    val staticPlatter = style.finish.isRadiallySymmetric()
    val colors = resolveVinylColors(style, palette)
    val base = colors.base
    val tint = colors.tint
    val darkTint = colors.darkTint
    val accentColor = colors.accent
    val density = LocalDensity.current
    val stableSeed = remember(trackKey) { albumKey }

    // Flatten textured/patterned wax into a single 640x640 ImageBitmap off the UI thread so
    // rotating a textured vinyl draws 1 single GPU quad (zero vector DisplayList replay!).
    val waxKey = remember(style.finish, stableSeed, base, tint, darkTint, accentColor, picture && artwork != null) {
        if (staticPlatter || (picture && artwork != null)) null else WaxBitmapKey(
            finish = style.finish,
            albumKey = stableSeed,
            baseValue = base.value,
            tintValue = tint.value,
            darkTintValue = darkTint.value,
            accentValue = accentColor.value,
            hasArtwork = picture && artwork != null,
        )
    }
    val cachedNow = waxKey?.let { getCachedWaxBitmap(it) }
    var bakedWax by remember(trackKey) { mutableStateOf(cachedNow) }
    if (cachedNow != null && bakedWax !== cachedNow) {
        bakedWax = cachedNow
    }
    LaunchedEffect(waxKey) {
        val key = waxKey ?: return@LaunchedEffect
        val existing = getCachedWaxBitmap(key)
        if (existing != null) {
            bakedWax = existing
            return@LaunchedEffect
        }
        bakedWax = withContext(Dispatchers.Default) {
            bakeVinylWaxBitmap(key, base, tint, darkTint, accentColor)
        }
    }

    val strobeLampIntensity by animateFloatAsState(
        targetValue = if (spin || angularVelocity > 1.5f) 1f else 0.24f,
        animationSpec = tween(280),
        label = "strobeLampIntensity",
    )

    val badgeTapModifier = if (onToggleRpm != null && showHardwareBadge) {
        Modifier.pointerInput(mountTopInset, maxDiscBottom, landscape, wholeDisc) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val bounds = Size(size.width.toFloat(), size.height.toFloat())
                if (bounds.isEmpty()) return@awaitEachGesture
                val g = RecordGeometry(bounds, mountTopInset, maxDiscBottom, landscape, wholeDisc)
                if (!g.hitTestHardwareBadge(down.position)) return@awaitEachGesture
                down.consume()
                var moved = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop * 1.5f) {
                        moved = true
                    }
                    if (!ch.pressed) {
                        if (!moved) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnToggleRpm?.invoke()
                        }
                        break
                    }
                    ch.consume()
                }
            }
        }
    } else {
        Modifier
    }

    BoxWithConstraints(modifier.then(badgeTapModifier)) {
        val geometry = with(density) {
            RecordGeometry(Size(maxWidth.toPx(), maxHeight.toPx()), mountTopInset, maxDiscBottom, landscape, wholeDisc)
        }
        val radius = with(density) { geometry.radius.toDp() }
        val left = with(density) { (geometry.center.x - geometry.radius).toDp() }
        val top = with(density) { (geometry.center.y - geometry.radius).toDp() }
        val at = Modifier.offset(x = left, y = top)
            .wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(radius * 2)
        val label = radius * 0.516f

        // Layer 1: Machined Die-Cast Aluminum Direct-Drive Strobe Platter Rim + Quartz Pilot Lamp +
        // Recessed Plinth Shadow + Engraved BOUNZE! Chassis Badge.
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val g = RecordGeometry(size, mountTopInset, maxDiscBottom, landscape, wholeDisc)
                val baseShadowAt = g.center + Offset(g.radius * 0.024f, g.radius * 0.056f)
                val baseOuter = (g.platterOuterRadius * 1.15f).coerceAtLeast(1f)
                val restShadow = Brush.radialGradient(
                    0.82f to Color.Black.copy(alpha = 0.72f),
                    0.92f to Color.Black.copy(alpha = 0.22f),
                    1f to Color.Transparent,
                    center = baseShadowAt,
                    radius = baseOuter,
                )
                val platterBevelBrush = Brush.sweepGradient(
                    0.00f to Color(0xFF474E5A),
                    0.15f to Color(0xFF8B94A2),
                    0.28f to Color(0xFFD6DCE6),
                    0.42f to Color(0xFF4E5562),
                    0.56f to Color(0xFF232730),
                    0.72f to Color(0xFF6B7380),
                    0.84f to Color(0xFFB8C0CC),
                    0.94f to Color(0xFF3E444F),
                    1.00f to Color(0xFF474E5A),
                    center = g.center,
                )
                val platterWellBrush = Brush.radialGradient(
                    0.86f to Color(0xFF0E1015),
                    0.95f to Color(0xFF1E222B),
                    1.00f to Color(0xFF08090C),
                    center = g.center,
                    radius = (g.platterOuterRadius * 1.03f).coerceAtLeast(1f),
                )
                val lampPos = g.strobeLampPosition()
                val lampGlowRadius = (g.radius * 0.24f).coerceAtLeast(1f)
                val badgeRect = g.hardwareBadgeRect()
                val brandTextStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = (badgeRect.height * 0.34f / density.density).coerceIn(8.5f, 12.5f).sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp,
                )
                val serialTextStyle = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = (badgeRect.height * 0.19f / density.density).coerceIn(5.8f, 7.6f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                )
                val brandMeasured = measurer.measure("BOUNZE!", brandTextStyle)
                val serialMeasured33 = measurer.measure("SL-BZ1 // 33\u2153 RPM", serialTextStyle)
                val serialMeasured45 = measurer.measure("SL-BZ1 // 45 RPM", serialTextStyle)

                onDrawBehind {
                    if (g.radius <= 0f) return@onDrawBehind

                    // Dynamic drop shadow underneath the platter & disc
                    val elev = dropElevation().coerceIn(0f, 1f)
                    if (elev <= 0.001f) {
                        drawCircle(restShadow, baseOuter, baseShadowAt)
                    } else {
                        val shiftX = g.radius * 0.042f * elev
                        val shiftY = g.radius * 0.075f * elev
                        val scaleFactor = 1f + 0.09f * elev
                        val shadowAlpha = (1f - 0.32f * elev).coerceIn(0.45f, 1f)
                        translate(shiftX, shiftY) {
                            scale(scaleFactor, scaleFactor, pivot = baseShadowAt) {
                                drawCircle(restShadow, baseOuter, baseShadowAt, alpha = shadowAlpha)
                            }
                        }
                    }

                    // Machined Die-Cast Aluminum Platter Skirt + Dual-Row Strobe Dots (33⅓ & 45 RPM)
                    if (showStrobeRim) {
                        drawTurntableStrobePlatterRim(
                            center = g.center,
                            discRadius = g.radius,
                            platterOuter = g.platterOuterRadius,
                            rotationDeg = rotation,
                            rpmMode = rpmMode,
                            lampPos = lampPos,
                            lampGlowRadius = lampGlowRadius,
                            lampIntensity = strobeLampIntensity,
                            platterBevelBrush = platterBevelBrush,
                            platterWellBrush = platterWellBrush,
                        )
                    }

                    // Subtle recessed engraved BOUNZE! machined hardware nameplate on turntable plinth
                    if (showHardwareBadge && size.minDimension >= 120.dp.toPx()) {
                        drawBounzeTurntableChassisBadge(
                            rect = badgeRect,
                            brandLayout = brandMeasured,
                            serialLayout = if (rpmMode == 45) serialMeasured45 else serialMeasured33,
                            quartzLocked = spin && !latestArmLifted(),
                            rpm45 = rpmMode == 45,
                        )
                    }
                }
            },
        )

        // Layer 2: Unbounded disc-sized container (2*radius x 2*radius) holding vinyl wax, grooves,
        // center paper label, and stainless spindle.
        Box(
            at.graphicsLayer {
                val elev = dropElevation().coerceIn(0f, 1f)
                if (elev > 0.0005f) {
                    translationY = -elev * 36.dp.toPx()
                    val s = 1f + elev * 0.05f
                    scaleX = s
                    scaleY = s
                }
            },
        ) {
            val pictureCover = picture && artwork != null
            if (pictureCover) {
                Box(
                    Modifier.fillMaxSize().then(
                        if (labelPlacement == null) Modifier else Modifier.onGloballyPositioned {
                            labelPlacement(it, coverAngle)
                        },
                    ),
                ) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = rotation
                        alpha = coverAlpha()
                    }) {
                        LayoutArtwork(artwork, Modifier.fillMaxSize().clip(CircleShape))
                    }
                }
            }
            if (staticPlatter) {
                // Radially symmetric finishes: wax + grooves flattened into ONE static Offscreen layer.
                Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                    Box(Modifier.fillMaxSize().drawWithCache {
                        val r = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val cache = buildVinylWaxCache(style.finish, stableSeed, r, center, base, tint, darkTint, accentColor)
                        val grooveCache = buildGrooveOverlayCache(center, r.coerceAtLeast(1f), 1.2.dp.toPx(), 2.2.dp.toPx())
                        val gapStrokePx = 1.dp.toPx()
                        val sheenStrokePx = 1.3.dp.toPx()
                        val finish = style.finish
                        val hasArt = artwork != null
                        val discClip = Path().apply {
                            if (r > 0f) addOval(Rect(center - Offset(r, r), Size(r * 2f, r * 2f)))
                        }
                        onDrawBehind {
                            if (r <= 0f) return@onDrawBehind
                            clipPath(discClip) {
                                drawVinylWax(finish, r, center, base, tint, darkTint, accentColor, hasArt, cache)
                            }
                            drawGrooveOverlay(center, r, false, grooveCache, gapStrokePx, sheenStrokePx)
                        }
                    })
                }
            } else {
                // Patterned/textured finishes: rotate ONE flat 640x640 ImageBitmap quad!
                if (!pictureCover) {
                    Box(Modifier.fillMaxSize().graphicsLayer { rotationZ = rotation }) {
                        Canvas(Modifier.fillMaxSize()) {
                            val bmp = bakedWax
                            if (bmp != null) {
                                drawImage(
                                    image = bmp,
                                    dstSize = IntSize(
                                        size.width.roundToInt().coerceAtLeast(1),
                                        size.height.roundToInt().coerceAtLeast(1),
                                    ),
                                )
                            } else {
                                val r = size.minDimension / 2f
                                if (r > 0f) drawCircle(base, r, Offset(size.width / 2f, size.height / 2f))
                            }
                        }
                    }
                }
                // Static grooves in ONE disc-sized Offscreen layer above the rotating flat wax image.
                Box(Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
                    Box(Modifier.fillMaxSize().drawWithCache {
                        val r = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val grooveCache = buildGrooveOverlayCache(center, r.coerceAtLeast(1f), 1.2.dp.toPx(), 2.2.dp.toPx())
                        val gapStrokePx = 1.dp.toPx()
                        val sheenStrokePx = 1.3.dp.toPx()
                        val isPicture = pictureCover
                        onDrawBehind {
                            if (r <= 0f) return@onDrawBehind
                            drawGrooveOverlay(center, r, isPicture, grooveCache, gapStrokePx, sheenStrokePx)
                        }
                    })
                }
            }
            if (!pictureCover) {
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(label * 2)
                        .then(
                            if (labelPlacement == null) Modifier else Modifier.onGloballyPositioned {
                                labelPlacement(it, coverAngle)
                            },
                        ),
                ) {
                    Box(Modifier.fillMaxSize().graphicsLayer {
                        rotationZ = rotation
                        alpha = coverAlpha()
                    }) {
                        LayoutArtwork(artwork, Modifier.fillMaxSize().clip(CircleShape))
                    }
                    // Pressed paper label ring bevel + machined brushed stainless center spindle post
                    Canvas(Modifier.fillMaxSize()) {
                        val lr = size.minDimension / 2f
                        val lc = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(Color.Black.copy(alpha = 0.30f), lr - 0.8f, lc, style = Stroke(1.8f))
                        drawCircle(Color.White.copy(alpha = 0.16f), lr * 0.94f, lc, style = Stroke(1f))
                        // Inner paper press ridge
                        drawCircle(Color.Black.copy(alpha = 0.18f), lr * 0.34f, lc, style = Stroke(1.2f))
                        // Machined steel turntable spindle hole & tapered chrome tip
                        val spindleR = (lr * 0.115f).coerceIn(3.5f, 8.5f)
                        drawCircle(Color(0xFF0A0C10), spindleR * 1.28f, lc)
                        drawCircle(
                            Brush.radialGradient(
                                listOf(Color(0xFFF8FAFC), Color(0xFFBCC4D0), Color(0xFF47505E)),
                                center = lc - Offset(spindleR * 0.3f, spindleR * 0.3f),
                                radius = (spindleR * 1.3f).coerceAtLeast(1f),
                            ),
                            spindleR,
                            lc,
                        )
                        drawCircle(Color.White.copy(alpha = 0.85f), spindleR * 0.28f, lc - Offset(spindleR * 0.26f, spindleR * 0.26f))
                    }
                }
            } else {
                // Machined spindle post centered over Picture Disc
                Canvas(Modifier.align(Alignment.Center).size(20.dp)) {
                    val lc = Offset(size.width / 2f, size.height / 2f)
                    val spindleR = 4.6.dp.toPx()
                    drawCircle(Color(0xFF0A0C10), spindleR * 1.35f, lc)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFFF8FAFC), Color(0xFFAEB7C4), Color(0xFF424A57)),
                            center = lc - Offset(spindleR * 0.3f, spindleR * 0.3f),
                            radius = (spindleR * 1.3f).coerceAtLeast(1f),
                        ),
                        spindleR,
                        lc,
                    )
                }
            }
        }

        // Layer 3: Lightweight dynamic needle-tip groove highlight arc + tactile needle-drop shimmer.
        Box(Modifier.fillMaxSize().drawWithCache {
            val g = RecordGeometry(size, mountTopInset, maxDiscBottom, landscape, wholeDisc)
            val c = g.center
            val idleLight = Brush.sweepGradient(
                0f to Color.Transparent,
                0.034f to Color.White.copy(alpha = 0.16f),
                0.073f to Color.Transparent,
                1f to Color.Transparent,
                center = c,
            )
            val seekingLight = Brush.sweepGradient(
                0f to Color.Transparent,
                0.034f to Color(0xFFCCFF00).copy(alpha = 0.56f),
                0.073f to Color.Transparent,
                1f to Color.Transparent,
                center = c,
            )
            val idleStroke = Stroke(1.dp.toPx())
            val seekingStroke = Stroke(2.2.dp.toPx())
            onDrawBehind {
                if (g.radius <= 0f) return@onDrawBehind
                if (dropElevation() > 0.05f) return@onDrawBehind
                val rawP = shown()
                if (rawP < -0.01f) return@onDrawBehind
                val p = rawP.coerceIn(0f, 1f)
                val tip = g.tip(p)
                val activeRadius = (tip - c).getDistance()
                val tipAngle = degrees(atan2(tip.y - c.y, tip.x - c.x))
                val isSeeking = seeking()
                val light = if (isSeeking) seekingLight else idleLight
                rotate(tipAngle - 12f, c) {
                    drawArc(
                        light,
                        0f,
                        26f,
                        false,
                        c - Offset(activeRadius, activeRadius),
                        Size(activeRadius * 2, activeRadius * 2),
                        style = if (isSeeking) seekingStroke else idleStroke,
                    )
                }
                // Warm diamond stylus landing spark glint upon needle drop
                val dropPulse = needleDropImpulse().coerceIn(0f, 1f)
                if (dropPulse > 0.02f) {
                    val glintR = (4.dp.toPx() + (1f - dropPulse) * 14.dp.toPx()).coerceAtLeast(1f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                Color(0xFFFFF7D6).copy(alpha = 0.65f * dropPulse),
                                Color(0xFFCCFF00).copy(alpha = 0.25f * dropPulse),
                                Color.Transparent,
                            ),
                            center = tip,
                            radius = glintR,
                        ),
                        glintR,
                        tip,
                    )
                }
            }
        })
    }
}

// =================================================================================================
// MACHINED DIRECT-DRIVE STROBE PLATTER RIM (33⅓ & 45 RPM) + ENGRAVED BOUNZE! CHASSIS BADGE
// =================================================================================================

private fun DrawScope.drawTurntableStrobePlatterRim(
    center: Offset,
    discRadius: Float,
    platterOuter: Float,
    rotationDeg: Float,
    rpmMode: Int,
    lampPos: Offset,
    lampGlowRadius: Float,
    lampIntensity: Float,
    platterBevelBrush: Brush,
    platterWellBrush: Brush,
) {
    val skirtThickness = (platterOuter - discRadius).coerceAtLeast(2.dp.toPx())
    val midR = discRadius + skirtThickness * 0.50f

    // Recessed plinth well perimeter groove
    drawCircle(platterWellBrush, platterOuter + 2.2.dp.toPx(), center)
    // Die-cast sloped aluminum platter bevel skirt
    drawCircle(platterBevelBrush, midR, center, style = Stroke(width = skirtThickness))
    // Crisp dark machined step between outer aluminum chamfer and inner matte slipmat bed
    drawCircle(
        Color(0xFF0C0E13).copy(alpha = 0.86f),
        discRadius + skirtThickness * 0.14f,
        center,
        style = Stroke(width = (skirtThickness * 0.22f).coerceAtLeast(1.2f)),
    )
    // Specular outer rim chamfer catchlight
    drawCircle(
        Color.White.copy(alpha = 0.22f),
        platterOuter - 0.8f,
        center,
        style = Stroke(width = 1.1f),
    )

    // Dual concentric rows of precision machined elliptical strobe dots:
    // Outer band = 72 dots (33⅓ RPM quartz lock), Inner band = 54 finer dots (45 RPM)
    val outerDotBandR = discRadius + skirtThickness * 0.66f
    val innerDotBandR = discRadius + skirtThickness * 0.34f
    val primaryDotR = (skirtThickness * 0.145f).coerceIn(1.1f, 3.0f)
    val secondaryDotR = (skirtThickness * 0.095f).coerceIn(0.8f, 2.0f)

    val outerActive = rpmMode != 45
    val rotRad = rotationDeg * (PI / 180.0).toFloat()

    // Outer 72-dot 33⅓ RPM ring
    val count33 = 72
    val step33 = (2.0 * PI / count33).toFloat()
    for (i in 0 until count33) {
        val theta = rotRad + i * step33
        val pos = polar(center, outerDotBandR, theta)
        val distToLamp = (pos - lampPos).getDistance()
        val lampFactor = (1f - distToLamp / (lampGlowRadius * 1.45f)).coerceIn(0f, 1f) * lampIntensity
        val dotColor = if (lampFactor > 0.04f) {
            lerp(
                Color(0xFFBFC8D6).copy(alpha = if (outerActive) 0.72f else 0.42f),
                Color(0xFFFFA84D),
                (lampFactor * if (outerActive) 0.92f else 0.55f).coerceIn(0f, 1f),
            )
        } else {
            Color(0xFFBAC3D1).copy(alpha = if (outerActive) 0.66f else 0.36f)
        }
        drawCircle(Color(0xFF101319).copy(alpha = 0.65f), primaryDotR * 1.18f, pos + Offset(0.5f, 0.7f))
        drawCircle(dotColor, primaryDotR, pos)
    }

    // Inner 54-dot 45 RPM ring
    val count45 = 54
    val step45 = (2.0 * PI / count45).toFloat()
    for (i in 0 until count45) {
        val theta = rotRad + i * step45
        val pos = polar(center, innerDotBandR, theta)
        val distToLamp = (pos - lampPos).getDistance()
        val lampFactor = (1f - distToLamp / (lampGlowRadius * 1.35f)).coerceIn(0f, 1f) * lampIntensity
        val dotColor = if (lampFactor > 0.04f) {
            lerp(
                Color(0xFF9AA4B4).copy(alpha = if (!outerActive) 0.74f else 0.36f),
                Color(0xFFFFB84D),
                (lampFactor * if (!outerActive) 0.95f else 0.45f).coerceIn(0f, 1f),
            )
        } else {
            Color(0xFF959FAE).copy(alpha = if (!outerActive) 0.64f else 0.30f)
        }
        drawCircle(dotColor, secondaryDotR, pos)
    }

    // Optical neon-amber quartz strobe pilot lamp housing at lower-left platter edge
    val housingR = (skirtThickness * 0.68f).coerceIn(5.dp.toPx(), 10.dp.toPx())
    val lampOnScreen = lampPos.x in -housingR..(size.width + housingR) &&
        lampPos.y in -housingR..(size.height + housingR)
    if (lampOnScreen) {
        // Warm optical glow cast onto the strobe rim dots
        drawCircle(
            Brush.radialGradient(
                listOf(
                    Color(0xFFFF6B2C).copy(alpha = 0.38f * lampIntensity),
                    Color(0xFFFF9F43).copy(alpha = 0.14f * lampIntensity),
                    Color.Transparent,
                ),
                center = lampPos,
                radius = lampGlowRadius,
            ),
            lampGlowRadius,
            lampPos,
        )
        // Machined dark-anodized strobe turret cylinder
        drawCircle(Color(0xFF0A0C10), housingR * 1.12f, lampPos + Offset(1f, 1.8f))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFF474E5B), Color(0xFF21252E), Color(0xFF101318)),
                center = lampPos - Offset(housingR * 0.25f, housingR * 0.25f),
                radius = (housingR * 1.2f).coerceAtLeast(1f),
            ),
            housingR,
            lampPos,
        )
        drawCircle(Color.White.copy(alpha = 0.16f), housingR * 0.92f, lampPos, style = Stroke(0.9f))
        // Recessed crimson-amber prism lens facing platter center
        val towardPlatter = atan2(center.y - lampPos.y, center.x - lampPos.x)
        val lensPos = polar(lampPos, housingR * 0.32f, towardPlatter)
        drawCircle(
            Color(0xFFFF5A1F).copy(alpha = 0.35f + 0.65f * lampIntensity),
            housingR * 0.32f,
            lensPos,
        )
        drawCircle(
            Color(0xFFFFE7C2).copy(alpha = 0.85f * lampIntensity),
            housingR * 0.13f,
            lensPos,
        )
    }
}

/**
 * Renders a recessed milled anodized-aluminum nameplate badge directly onto the turntable plinth
 * with genuine 3-pass debossed laser engraving (`BOUNZE!` + `SL-BZ1 // 33⅓ RPM`), brushed grain,
 * twin micro-rivets, and a recessed quartz-lock pilot jewel.
 */
private fun DrawScope.drawBounzeTurntableChassisBadge(
    rect: Rect,
    brandLayout: androidx.compose.ui.text.TextLayoutResult,
    serialLayout: androidx.compose.ui.text.TextLayoutResult,
    quartzLocked: Boolean,
    rpm45: Boolean,
) {
    val corner = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
    val pocket = rect.inflate(1.4.dp.toPx())

    // 1. Milled plinth recess pocket (top dark shadow lip, bottom catchlight bevel)
    drawRoundRect(
        color = Color(0xFF07080B).copy(alpha = 0.78f),
        topLeft = pocket.topLeft,
        size = pocket.size,
        cornerRadius = CornerRadius(5.5.dp.toPx(), 5.5.dp.toPx()),
    )
    drawLine(
        color = Color.White.copy(alpha = 0.14f),
        start = Offset(pocket.left + 5.dp.toPx(), pocket.bottom),
        end = Offset(pocket.right - 5.dp.toPx(), pocket.bottom),
        strokeWidth = 1f,
    )

    // 2. Machined brushed titanium-graphite badge plate
    drawRoundRect(
        brush = Brush.linearGradient(
            0.00f to Color(0xFF282C35),
            0.35f to Color(0xFF1D2028),
            0.70f to Color(0xFF15181F),
            1.00f to Color(0xFF242831),
            start = rect.topLeft,
            end = rect.bottomRight,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
    )

    // 3. Subtle horizontal brushed metal micro-hairlines inside the plate
    val lineCount = 5
    for (i in 1..lineCount) {
        val ly = rect.top + rect.height * (i / (lineCount + 1f))
        drawLine(
            color = Color.White.copy(alpha = if (i % 2 == 0) 0.045f else 0.025f),
            start = Offset(rect.left + 3.dp.toPx(), ly),
            end = Offset(rect.right - 3.dp.toPx(), ly),
            strokeWidth = 0.75f,
        )
    }

    // 4. Crisp top chamfer specular highlight & hairline metallic border
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.05f), Color.Black.copy(alpha = 0.45f)),
            startY = rect.top,
            endY = rect.bottom,
        ),
        topLeft = rect.topLeft,
        size = rect.size,
        cornerRadius = corner,
        style = Stroke(width = 1.dp.toPx()),
    )

    // 5. Miniature slotted stainless steel mounting rivets on left & right flanks
    val rivetInset = 5.5.dp.toPx()
    val rivetR = 1.8.dp.toPx()
    listOf(
        Offset(rect.left + rivetInset, rect.center.y),
        Offset(rect.right - rivetInset, rect.center.y),
    ).forEach { rv ->
        drawCircle(Color(0xFF0A0C10), rivetR * 1.25f, rv)
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFDDE3EC), Color(0xFF6B7380)),
                center = rv - Offset(0.5f, 0.5f),
                radius = (rivetR * 1.3f).coerceAtLeast(1f),
            ),
            rivetR,
            rv,
        )
        drawLine(Color(0xFF1A1E26), rv - Offset(rivetR * 0.65f, 0f), rv + Offset(rivetR * 0.65f, 0f), 0.9f)
    }

    // 6. Three-pass debossed laser engraving for "BOUNZE!" wordmark
    val innerCenterX = rect.center.x - 4.dp.toPx()
    val brandTopLeft = Offset(
        innerCenterX - brandLayout.size.width * 0.5f,
        rect.top + rect.height * 0.14f,
    )
    // Bottom-right specular edge catchlight
    drawText(
        textLayoutResult = brandLayout,
        color = Color.White.copy(alpha = 0.22f),
        topLeft = brandTopLeft + Offset(0.75f, 0.95f),
    )
    // Top-left recessed engraving shadow
    drawText(
        textLayoutResult = brandLayout,
        color = Color.Black.copy(alpha = 0.78f),
        topLeft = brandTopLeft - Offset(0.65f, 0.75f),
    )
    // Core satin-etched titanium ink
    drawText(
        textLayoutResult = brandLayout,
        color = Color(0xFFDCE2EC).copy(alpha = 0.90f),
        topLeft = brandTopLeft,
    )

    // 7. Micro-etched model serial & quartz speed readout ("SL-BZ1 // 33⅓ RPM")
    val serialTopLeft = Offset(
        innerCenterX - serialLayout.size.width * 0.5f,
        rect.bottom - serialLayout.size.height - rect.height * 0.13f,
    )
    drawText(
        textLayoutResult = serialLayout,
        color = Color.Black.copy(alpha = 0.65f),
        topLeft = serialTopLeft - Offset(0.4f, 0.5f),
    )
    drawText(
        textLayoutResult = serialLayout,
        color = if (rpm45) Color(0xFFFFB84D).copy(alpha = 0.88f) else Color(0xFF9AA4B4).copy(alpha = 0.86f),
        topLeft = serialTopLeft,
    )

    // 8. Recessed quartz-lock micro pilot LED jewel (right side of engraving)
    val ledCenter = Offset(rect.right - 13.5.dp.toPx(), rect.top + rect.height * 0.36f)
    val ledR = 2.1.dp.toPx()
    val ledCol = when {
        !quartzLocked -> Color(0xFF3E4552)
        rpm45 -> Color(0xFFFF9F43)
        else -> Color(0xFFCCFF00)
    }
    if (quartzLocked) {
        drawCircle(
            Brush.radialGradient(
                listOf(ledCol.copy(alpha = 0.45f), Color.Transparent),
                center = ledCenter,
                radius = ledR * 3.2f,
            ),
            ledR * 3.2f,
            ledCenter,
        )
    }
    drawCircle(Color(0xFF0A0C10), ledR * 1.25f, ledCenter)
    drawCircle(ledCol, ledR, ledCenter)
    drawCircle(Color.White.copy(alpha = 0.55f), ledR * 0.35f, ledCenter - Offset(ledR * 0.25f, ledR * 0.25f))
}

// =================================================================================================
// WAX COLOR RESOLUTION & PROCEDURAL VINYL PRESSING RENDERER (16 FINISHES)
// =================================================================================================

private data class VinylColors(val base: Color, val tint: Color, val darkTint: Color, val accent: Color)

private fun resolveVinylColors(style: VinylAppearance, palette: Color): VinylColors {
    if (style.finish == VinylFinish.GOLD_RECORD) {
        val goldBase = Color(0xFFC8A042)
        val goldTint = Color(0xFFF7E29C)
        val goldDark = Color(0xFF6B4E12)
        val goldAccent = Color(0xFFE6C367)
        return VinylColors(goldBase, goldTint, goldDark, goldAccent)
    }
    val picture = style.finish == VinylFinish.PICTURE_DISC
    val colorMode = if (picture) VinylColorMode.BLACK else style.colorMode
    val raw = when (colorMode) {
        VinylColorMode.BLACK -> Color(0xFF17181A)
        VinylColorMode.ALBUM -> palette
        VinylColorMode.CUSTOM -> Color(style.customColor)
    }
    val neutral = colorMode == VinylColorMode.BLACK || raw == Color.Unspecified || raw == Color.White
    val base = if (neutral) Color(0xFF17181A) else {
        lerp(raw.copy(alpha = 1f), Color(0xFF141416), if (raw.luminance() > 0.55f) 0.34f else 0.16f)
    }
    val customTint = style.secondaryColor.takeIf { colorMode == VinylColorMode.CUSTOM }
    val tint = customTint?.let { Color(it) } ?: lerp(base, Color.White, if (neutral) 0.44f else 0.60f)
    val darkTint = lerp(base, Color.Black, 0.72f)
    val accent = customTint?.let { Color(it) } ?: lerp(tint, Color(0xFFE7D3A3), if (neutral) 0.25f else 0.15f)
    return VinylColors(base, tint, darkTint, accent)
}

private class VinylWaxCache(
    val swirlPaths: List<Path>,
    val spots: List<Pair<Offset, Float>>,
    val haze: List<Brush>,
)

private fun buildVinylWaxCache(
    finish: VinylFinish,
    seedKey: String,
    r: Float,
    center: Offset,
    base: Color,
    tint: Color,
    darkTint: Color,
    accent: Color,
): VinylWaxCache {
    val random = Random(seedKey.hashCode() xor finish.ordinal * 73)
    val swirlPaths = if (finish == VinylFinish.MARBLED || finish == VinylFinish.SWIRL) {
        List(if (finish == VinylFinish.SWIRL) 14 else 22) { i ->
            val marble = finish == VinylFinish.MARBLED
            val phase = random.nextFloat() * 6.283f
            val offset = (i - 10) * r * (0.082f + random.nextFloat() * 0.036f)
            val amplitude = r * (0.06f + random.nextFloat() * 0.16f)
            val start = phase * 0.36f + offset / r.coerceAtLeast(1f)
            val points = List(65) { step ->
                val t = step / 64f
                if (marble) {
                    val x = (t * 2.55f - 1.275f) * r
                    val y = offset + sin(t * 7.5f + phase) * amplitude +
                        sin(t * 18f + phase * 1.6f) * amplitude * 0.28f
                    val angle = 0.52f + (i % 3) * 0.08f
                    center + Offset(x * cos(angle) - y * sin(angle), x * sin(angle) + y * cos(angle))
                } else {
                    val distance = r * (0.24f + t * 0.90f) +
                        sin(t * 8.5f + phase) * amplitude * 0.24f
                    polar(center, distance, start + t * (3.5f + sin(phase) * 1.0f))
                }
            }
            Path().apply {
                moveTo(points.first().x, points.first().y)
                for (step in 1 until points.lastIndex) {
                    val point = points[step]
                    val middle = (point + points[step + 1]) * 0.5f
                    quadraticTo(point.x, point.y, middle.x, middle.y)
                }
                lineTo(points.last().x, points.last().y)
            }
        }
    } else emptyList()
    val spotCount = when (finish) {
        VinylFinish.GLITTER, VinylFinish.GALAXY -> 150
        VinylFinish.SPLATTER -> 110
        VinylFinish.SHIMMER -> 85
        else -> 0
    }
    val spots = List(spotCount) {
        val radial = r * (0.48f + 0.54f * random.nextFloat())
        polar(center, radial, random.nextFloat() * 6.283f) to (0.14f + random.nextFloat())
    }
    val hazeCount = if (finish == VinylFinish.SMOKED || finish == VinylFinish.GALAXY) 11 else 0
    val haze = List(hazeCount) { i ->
        val pt = polar(center, r * (0.58f + random.nextFloat() * 0.34f), random.nextFloat() * 6.283f)
        val ink = when {
            finish == VinylFinish.SMOKED -> if (i % 3 == 0) lerp(darkTint, Color.Black, 0.35f) else darkTint
            i % 3 == 0 -> tint
            i % 3 == 1 -> lerp(tint, Color(0xFF8D57BD), 0.58f)
            else -> lerp(accent, Color(0xFF4792B8), 0.48f)
        }
        Brush.radialGradient(
            listOf(ink.copy(alpha = if (finish == VinylFinish.SMOKED) 0.72f else 0.78f), ink.copy(alpha = 0f)),
            pt,
            (r * (0.36f + (i % 3) * 0.08f)).coerceAtLeast(1f),
        )
    }
    return VinylWaxCache(swirlPaths, spots, haze)
}

private fun DrawScope.drawVinylWax(
    finish: VinylFinish,
    r: Float,
    center: Offset,
    base: Color,
    tint: Color,
    darkTint: Color,
    accent: Color,
    hasArtwork: Boolean,
    cache: VinylWaxCache,
) {
    val baseFill = when (finish) {
        VinylFinish.TRANSLUCENT -> base.copy(alpha = 0.42f)
        VinylFinish.SMOKED -> base.copy(alpha = 0.62f)
        VinylFinish.GLITTER -> base.copy(alpha = 0.78f)
        VinylFinish.PICTURE_DISC -> if (hasArtwork) Color.Transparent else base
        else -> base
    }
    drawCircle(baseFill, r, center)
    when (finish) {
        VinylFinish.TRANSLUCENT, VinylFinish.SMOKED -> {
            drawCircle(
                Brush.radialGradient(
                    0.44f to base.copy(alpha = 0.82f),
                    0.56f to tint.copy(alpha = 0.44f),
                    0.82f to Color.Transparent,
                    0.96f to tint.copy(alpha = 0.46f),
                    1f to base.copy(alpha = 0.78f),
                    center = center,
                    radius = r,
                ),
                r,
                center,
            )
            if (finish == VinylFinish.SMOKED) {
                for (cloud in cache.haze) drawRect(cloud)
            }
        }
        VinylFinish.MARBLED, VinylFinish.SWIRL -> {
            for ((i, path) in cache.swirlPaths.withIndex()) {
                val ink = when (i % 3) {
                    0 -> darkTint
                    1 -> tint
                    else -> lerp(tint, accent, 0.5f)
                }
                val width = if (finish == VinylFinish.MARBLED) 0.008f else 0.034f
                val band = r * width * (1 + i % 4)
                drawPath(path, ink.copy(alpha = 0.14f), style = Stroke(band * 2.5f, cap = StrokeCap.Round))
                drawPath(path, ink.copy(alpha = 0.34f + (i % 3) * 0.11f), style = Stroke(band, cap = StrokeCap.Round))
            }
        }
        VinylFinish.GALAXY -> {
            drawCircle(darkTint, r, center)
            for (cloud in cache.haze) drawRect(cloud)
            for ((point, amount) in cache.spots) {
                val starColor = if (amount > 0.85f) lerp(tint, Color.White, 0.75f) else Color.White
                drawCircle(starColor.copy(alpha = (0.58f * amount).coerceAtMost(0.9f)), r * 0.0036f * amount, point)
            }
        }
        VinylFinish.SPLATTER, VinylFinish.GLITTER -> {
            val glitter = finish == VinylFinish.GLITTER
            for ((point, amount) in cache.spots) {
                if (glitter) {
                    val sparkle = lerp(tint, Color.White, 0.72f).copy(alpha = (amount * 0.85f).coerceAtMost(0.95f))
                    val fleck = r * 0.0065f * amount
                    drawCircle(sparkle, fleck, point)
                    if (amount > 0.82f) {
                        drawCircle(Color.White.copy(alpha = 0.75f), fleck * 0.45f, point)
                    }
                } else {
                    val ink = when {
                        amount > 0.75f -> tint
                        amount > 0.45f -> accent
                        else -> darkTint
                    }
                    val angle = atan2(point.y - center.y, point.x - center.x)
                    val end = polar(point, r * 0.105f * amount * amount, angle + (amount - 0.6f) * 0.55f)
                    drawLine(ink.copy(alpha = 0.18f), point, end, r * 0.034f * amount, StrokeCap.Round)
                    drawLine(ink.copy(alpha = 0.82f), point, end, r * 0.014f * amount, StrokeCap.Round)
                    drawCircle(ink.copy(alpha = 0.72f), r * 0.015f * amount, point)
                }
            }
        }
        VinylFinish.SPLIT -> {
            drawArc(lerp(base, tint, 0.90f), 21f, 180f, true, topLeft = center - Offset(r, r), size = Size(r * 2f, r * 2f))
            val seamRad = 21f * (PI / 180f).toFloat()
            val seamA = polar(center, r, seamRad)
            val seamB = polar(center, r, seamRad + PI.toFloat())
            drawLine(lerp(base, tint, 0.5f).copy(alpha = 0.45f), seamA, seamB, r * 0.025f)
        }
        VinylFinish.COLOR_IN_COLOR -> {
            drawCircle(
                Brush.radialGradient(
                    0.56f to tint.copy(alpha = 0.92f),
                    0.67f to tint.copy(alpha = 0.78f),
                    0.74f to lerp(tint, base, 0.5f).copy(alpha = 0.35f),
                    0.80f to Color.Transparent,
                    center = center,
                    radius = r,
                ),
                r,
                center,
            )
        }
        VinylFinish.SHIMMER, VinylFinish.METALLIC -> {
            val strong = finish == VinylFinish.METALLIC
            drawCircle(
                if (strong) Brush.sweepGradient(
                    0f to darkTint, 0.12f to tint, 0.22f to lerp(tint, Color.White, 0.35f), 0.30f to base,
                    0.42f to darkTint, 0.60f to tint, 0.72f to lerp(tint, Color.White, 0.3f), 0.82f to base,
                    1f to darkTint, center = center,
                ) else Brush.linearGradient(
                    listOf(
                        darkTint,
                        tint.copy(alpha = 0.22f),
                        lerp(tint, Color.White, 0.28f).copy(alpha = 0.76f),
                        base.copy(alpha = 0.52f),
                        accent.copy(alpha = 0.46f),
                    ),
                    start = center + Offset(-r, r),
                    end = center + Offset(r, -r),
                ),
                r,
                center,
            )
            if (!strong) for ((point, amount) in cache.spots) {
                drawCircle(Color.White.copy(alpha = 0.24f * amount), r * 0.005f * amount, point)
            }
        }
        VinylFinish.PINWHEEL -> {
            val wedges = 12
            val sweep = 360f / wedges
            val topLeft = center - Offset(r, r)
            val box = Size(r * 2f, r * 2f)
            for (i in 0 until wedges) {
                val wedgeColor = if (i % 2 == 0) base else lerp(base, tint, 0.88f)
                drawArc(wedgeColor, i * sweep, sweep + 0.6f, true, topLeft = topLeft, size = box)
            }
        }
        VinylFinish.TRI_COLOR -> {
            val topLeft = center - Offset(r, r)
            val box = Size(r * 2f, r * 2f)
            val c1 = base
            val c2 = lerp(base, tint, 0.86f)
            val c3 = lerp(darkTint, accent, 0.58f)
            drawArc(c1, -30f, 120.8f, true, topLeft = topLeft, size = box)
            drawArc(c2, 90f, 120.8f, true, topLeft = topLeft, size = box)
            drawArc(c3, 210f, 120.8f, true, topLeft = topLeft, size = box)
        }
        VinylFinish.GOLD_RECORD -> {
            drawCircle(
                Brush.sweepGradient(
                    0.00f to darkTint,
                    0.11f to base,
                    0.22f to tint,
                    0.31f to Color(0xFFFFF4C8),
                    0.41f to base,
                    0.52f to darkTint,
                    0.64f to base,
                    0.75f to tint,
                    0.83f to Color(0xFFFFF0B8),
                    0.92f to base,
                    1.00f to darkTint,
                    center = center,
                ),
                r,
                center,
            )
        }
        VinylFinish.PICTURE_DISC -> {
            drawCircle(Color.White.copy(alpha = 0.12f), r * 0.985f, center, style = Stroke(r * 0.03f))
        }
        VinylFinish.PLAIN -> Unit
    }
}

private class GrooveOverlayCache(
    val sheen: Brush,
    val bands: Brush,
    val fine: Brush,
    val rimSheen: Brush,
)

private fun buildGrooveOverlayCache(center: Offset, radius: Float, finePeriodPx: Float, bandWidthPx: Float): GrooveOverlayCache {
    val sheen = Brush.sweepGradient(
        0.00f to Color.Transparent,
        0.10f to Color.Black.copy(alpha = 0.24f),
        0.22f to Color.Transparent,
        0.34f to Color.White.copy(alpha = 0.20f),
        0.44f to Color.Transparent,
        0.64f to Color.Black.copy(alpha = 0.18f),
        0.82f to Color.White.copy(alpha = 0.16f),
        0.92f to Color.Transparent,
        1.00f to Color.Transparent,
        center = center,
    )
    val rimSheen = Brush.sweepGradient(
        0.00f to Color.White.copy(alpha = 0.04f),
        0.32f to Color.White.copy(alpha = 0.28f),
        0.50f to Color.White.copy(alpha = 0.04f),
        0.82f to Color.White.copy(alpha = 0.22f),
        1.00f to Color.White.copy(alpha = 0.04f),
        center = center,
    )
    val from = 0.56f
    val to = 0.968f
    val count = ((to - from) * radius / bandWidthPx.coerceAtLeast(1f)).toInt().coerceIn(10, 96)
    val stops = ArrayList<Pair<Float, Color>>(count + 3)
    stops += 0f to Color.Transparent
    for (i in 0..count) {
        val slow = 0.5f + 0.5f * sin(i * 0.29f + 1.5f * sin(i * 0.07f))
        val dark = (0.04f + 0.16f * slow).coerceAtMost(0.28f)
        stops += (from + (to - from) * i / count) to Color.Black.copy(alpha = dark)
    }
    stops += 1f to Color.Transparent
    val bands = Brush.radialGradient(*stops.toTypedArray(), center = center, radius = radius)
    val fine = Brush.radialGradient(
        0f to Color.Transparent,
        0.52f to Color.Black.copy(alpha = 0.16f),
        1f to Color.Transparent,
        center = center,
        radius = finePeriodPx.coerceAtLeast(1.8f),
        tileMode = TileMode.Repeated,
    )
    return GrooveOverlayCache(sheen, bands, fine, rimSheen)
}

private fun DrawScope.drawGrooveOverlay(
    c: Offset,
    r: Float,
    pictureCover: Boolean,
    cache: GrooveOverlayCache,
    gapStrokePx: Float = 1.dp.toPx(),
    sheenStrokePx: Float = 1.3.dp.toPx(),
) {
    val grooveAlpha = if (pictureCover) 0.58f else 1f
    val band = Stroke(r * 0.415f)
    drawCircle(cache.sheen, r * 0.755f, c, alpha = grooveAlpha, style = band)
    drawCircle(cache.bands, r * 0.755f, c, alpha = grooveAlpha, style = band)
    drawCircle(cache.fine, r * 0.755f, c, alpha = grooveAlpha, style = band)
    val gapStroke = Stroke(gapStrokePx)
    val sheenStroke = Stroke(sheenStrokePx)
    for (i in 0..5) {
        val gap = 0.585f + i * 0.064f
        drawCircle(Color.Black.copy(alpha = 0.30f * grooveAlpha), r * gap, c, style = gapStroke)
        drawCircle(cache.sheen, r * (gap + 0.004f), c, alpha = grooveAlpha, style = sheenStroke)
    }
    // Lead-out runout groove deadwax sheen band
    drawCircle(Color.Black.copy(alpha = 0.42f * grooveAlpha), r * 0.534f, c, style = Stroke(r * 0.042f))
    // Outer raised bead lip
    drawCircle(Color.Black.copy(alpha = 0.72f), r * 0.992f, c, style = Stroke(r * 0.015f))
    drawCircle(cache.rimSheen, r * 0.985f, c, style = Stroke(r * 0.014f))
}

/** Mini circular vinyl preview used in the revamped Vinyl Appearance Studio. */
@Composable
fun VinylFinishSwatch(
    appearance: VinylAppearance,
    palette: Color,
    artwork: Any?,
    modifier: Modifier = Modifier,
) {
    val colors = resolveVinylColors(appearance, palette)
    val picture = appearance.finish == VinylFinish.PICTURE_DISC && artwork != null
    Box(modifier.graphicsLayer { shape = CircleShape; clip = true }, contentAlignment = Alignment.Center) {
        if (picture) {
            LayoutArtwork(artwork, Modifier.fillMaxSize())
        }
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            val c = Offset(size.width / 2f, size.height / 2f)
            if (r <= 0f) return@Canvas
            val wax = buildVinylWaxCache(
                appearance.finish,
                "swatch",
                r,
                c,
                colors.base,
                colors.tint,
                colors.darkTint,
                colors.accent,
            )
            drawVinylWax(appearance.finish, r, c, colors.base, colors.tint, colors.darkTint, colors.accent, picture, wax)
            val grooves = buildGrooveOverlayCache(c, r, 1.8f, 3.5f)
            drawGrooveOverlay(c, r, picture, grooves)
            if (!picture) {
                val labelR = r * 0.42f
                drawCircle(lerp(palette, Color(0xFF2B2D33), 0.35f), labelR, c)
                drawCircle(Color.Black.copy(alpha = 0.3f), labelR, c, style = Stroke(1f))
            }
        }
    }
}

// =================================================================================================
// INTERACTIVE GIMBALLED S-CURVED TONEARM, HYDRAULIC CUEING LEVER & HAPTIC NEEDLE-DROP ENGINE
// =================================================================================================

private class TonearmPose(var progress: Float, var lift: Float = 0f)

@Composable
fun VinylTonearm(
    shown: () -> Float,
    onScrub: ((Float) -> Unit)?,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    onSeeking: (Boolean) -> Unit,
    reduced: Boolean,
    blurReduced: Boolean,
    moving: () -> Float,
    modifier: Modifier,
    durationMs: Long = 0L,
    trackKey: String? = null,
    mountTopInset: Int = 0,
    maxDiscBottom: Float? = null,
    isPlaying: Boolean = true,
    landscape: Boolean = false,
    recordLanded: Boolean = true,
    onNeedleSeated: (Boolean) -> Unit = {},
    wholeDisc: Boolean = false,
    /** Set in the Tape Deck layout: scrub across the tape window instead of drawing an arm. */
    tapeDeck: Boolean = false,
    onSeekFraction: ((Float) -> Unit)? = null,
    cueLifted: Boolean = false,
    onToggleCue: (() -> Unit)? = null,
    onNeedleDrop: (() -> Unit)? = null,
    rpmMode: Int = 33,
    showHardwareBadge: Boolean = true,
    onToggleRpm: (() -> Unit)? = null,
) {
    if (tapeDeck) {
        TapeDeckScrubber(
            shown, onScrub, onFinish, onCancel, onSeeking, reduced, modifier, durationMs, mountTopInset, maxDiscBottom,
            landscape, recordLanded, onNeedleSeated, wholeDisc,
        )
        return
    }
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val timeStyle = MaterialTheme.typography.labelMedium.copy(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Black,
    )
    val headMarkStyle = remember {
        TextStyle(
            fontFamily = FontFamily.Monospace,
            fontSize = 5.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
        )
    }
    val headMarkMeasured = remember(measurer, headMarkStyle) {
        measurer.measure("BOUNZE", headMarkStyle)
    }

    var seeking by remember { mutableStateOf(false) }
    var internalDragFraction by remember(trackKey) { mutableStateOf<Float?>(null) }
    var lastHapticBand by remember { mutableIntStateOf(-1) }
    val needleBounce = remember { Animatable(0f) }

    val lift by animateFloatAsState(
        targetValue = when {
            seeking -> 1f
            cueLifted -> 0.86f
            else -> 0f
        },
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.72f, stiffness = 360f),
        label = "tonearmLift",
    )
    val pauseLift by animateFloatAsState(
        targetValue = if (!isPlaying && !seeking && !cueLifted) 0.38f else 0f,
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "tonearmPauseLift",
    )
    val cueLeverRotation by animateFloatAsState(
        targetValue = when {
            seeking -> 1f
            cueLifted -> 1f
            !isPlaying -> 0.58f
            else -> 0f
        },
        animationSpec = if (reduced) snap() else spring(dampingRatio = 0.68f, stiffness = 280f),
        label = "cueLeverRotation",
    )
    val seekArcAlpha by animateFloatAsState(
        targetValue = if (seeking) 1f else 0f,
        animationSpec = if (reduced) snap() else tween(200),
        label = "tonearmSeekArc",
    )
    val peekAlpha = remember { Animatable(0f) }
    LaunchedEffect(trackKey, durationMs > 0L, reduced, onScrub != null || onSeekFraction != null) {
        if (reduced || durationMs <= 0L || (onScrub == null && onSeekFraction == null) || trackKey == null) {
            peekAlpha.snapTo(0f)
            return@LaunchedEffect
        }
        peekAlpha.animateTo(1f, tween(260))
        delay(2_600L)
        peekAlpha.animateTo(0f, tween(520))
    }

    val lastDrawn = remember { TonearmPose(shown()) }
    val start = remember { TonearmPose(shown()) }
    val trip = remember { Animatable(if (recordLanded || reduced) 1f else 0.2f) }
    val duration by rememberUpdatedState(durationMs)
    val reportSeated by rememberUpdatedState(onNeedleSeated)
    val latestShown by rememberUpdatedState(shown)
    val latestOnScrub by rememberUpdatedState(onScrub)
    val latestOnSeekFraction by rememberUpdatedState(onSeekFraction)
    val latestOnFinish by rememberUpdatedState(onFinish)
    val latestOnCancel by rememberUpdatedState(onCancel)
    val latestOnSeeking by rememberUpdatedState(onSeeking)
    val latestOnToggleCue by rememberUpdatedState(onToggleCue)
    val latestOnNeedleDrop by rememberUpdatedState(onNeedleDrop)
    val latestOnToggleRpm by rememberUpdatedState(onToggleRpm)

    var traveling by remember { mutableStateOf(!recordLanded && !reduced) }
    LaunchedEffect(recordLanded, seeking, reduced) {
        if (reduced || seeking) {
            traveling = false
            trip.snapTo(1f)
            reportSeated(true)
        } else if (!recordLanded) {
            reportSeated(false)
            if (trip.value > 0.2f) {
                start.progress = lastDrawn.progress
                start.lift = lastDrawn.lift
                trip.snapTo(0f)
                traveling = true
                trip.animateTo(0.2f, tween(80, easing = LinearEasing))
            } else {
                traveling = true
            }
        } else if (traveling || trip.value < 1f) {
            if (trip.value < 0.2f) {
                val remMs = (((0.2f - trip.value) / 0.2f) * 70f).roundToInt().coerceAtLeast(16)
                trip.animateTo(0.2f, tween(remMs, easing = LinearEasing))
            }
            withTimeoutOrNull(250) { snapshotFlow { duration }.first { it > 0L } }
            trip.animateTo(0.8f, tween(180, easing = FastOutSlowInEasing))
            trip.animateTo(1f, tween(85, easing = LinearEasing))
            traveling = false
            reportSeated(true)
        } else {
            reportSeated(true)
        }
    }

    val armPosition: () -> Float = {
        val manual = internalDragFraction
        when {
            manual != null -> manual
            seeking || reduced -> latestShown()
            traveling -> {
                val p = trip.value
                when {
                    p < 0.2f -> {
                        val clearT = (p / 0.2f).coerceIn(0f, 1f)
                        start.progress + (TONEARM_REST_PROGRESS - start.progress) * clearT
                    }
                    p < 0.8f -> {
                        val glideT = ((p - 0.2f) / 0.6f).coerceIn(0f, 1f)
                        TONEARM_REST_PROGRESS + (latestShown() - TONEARM_REST_PROGRESS) * glideT
                    }
                    else -> latestShown()
                }
            }
            !recordLanded -> lastDrawn.progress
            else -> latestShown()
        }
    }

    // Direct interactive pointerInput drag engine:
    // - Drag the gimballed S-curved tonearm & headshell across grooves with angular tracking + haptic ticks
    // - Tap the hydraulic cue lever to lift/drop the tonearm
    // - Tap the engraved BOUNZE! plinth nameplate to switch 33⅓ / 45 RPM quartz lock!
    val interactiveTonearmGesture = Modifier.pointerInput(mountTopInset, maxDiscBottom, landscape, wholeDisc, showHardwareBadge) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val bounds = Size(size.width.toFloat(), size.height.toFloat())
            if (bounds.isEmpty()) return@awaitEachGesture
            val g = RecordGeometry(bounds, mountTopInset, maxDiscBottom, landscape, wholeDisc)
            val tolerancePx = 26.dp.toPx()
            val initialProgress = armPosition()

            // 1. Check hydraulic cue lever tap
            if (latestOnToggleCue != null && g.hitTestCueLever(down.position, tolerancePx)) {
                down.consume()
                var movedTooFar = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop * 1.5f) {
                        movedTooFar = true
                    }
                    if (!ch.pressed) {
                        if (!movedTooFar) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnToggleCue?.invoke()
                        }
                        break
                    }
                    ch.consume()
                }
                return@awaitEachGesture
            }

            // 2. Check engraved BOUNZE! plinth nameplate tap (toggles 33⅓ / 45 RPM!)
            if (showHardwareBadge && latestOnToggleRpm != null && g.hitTestHardwareBadge(down.position)) {
                down.consume()
                var movedTooFar = false
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop * 1.5f) {
                        movedTooFar = true
                    }
                    if (!ch.pressed) {
                        if (!movedTooFar) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            latestOnToggleRpm?.invoke()
                        }
                        break
                    }
                    ch.consume()
                }
                return@awaitEachGesture
            }

            // 3. Check S-curved tonearm / headshell / finger-lift grab & drag
            if (!g.hitTestTonearm(down.position, initialProgress, tolerancePx)) {
                return@awaitEachGesture
            }
            down.consume()
            val startPointerAngle = atan2(down.position.y - g.pivot.y, down.position.x - g.pivot.x)
            val startArmAngle = g.angle(initialProgress)
            var dragging = false
            var committed = false
            var currentFrac = initialProgress

            try {
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) {
                        if (dragging) {
                            committed = true
                            val clamped = currentFrac.coerceIn(0f, 1f)
                            // Tactile needle-drop haptic thump + micro-cantilever spring settle
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            latestOnScrub?.invoke(clamped)
                            latestOnSeekFraction?.invoke(clamped)
                            latestOnNeedleDrop?.invoke()
                            latestOnFinish()
                            scope.launch {
                                needleBounce.snapTo(1f)
                                needleBounce.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.42f, stiffness = 480f),
                                )
                            }
                        }
                        break
                    }
                    val deltaPx = (ch.position - down.position).getDistance()
                    if (!dragging) {
                        if (deltaPx < viewConfiguration.touchSlop * 0.65f) {
                            ch.consume()
                            continue
                        }
                        dragging = true
                        seeking = true
                        latestOnSeeking(true)
                        lastHapticBand = (initialProgress.coerceIn(0f, 1f) * TONEARM_GROOVE_BANDS).roundToInt()
                        // Crisp metallic pickup click when lifting the headshell off wax
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    ch.consume()
                    val curPointerAngle = atan2(ch.position.y - g.pivot.y, ch.position.x - g.pivot.x)
                    val angularDelta = shortestAngleDelta(startPointerAngle, curPointerAngle)
                    val targetAngle = startArmAngle + angularDelta
                    val nextFrac = g.fraction(targetAngle, allowRestZone = true)
                    currentFrac = nextFrac
                    internalDragFraction = nextFrac

                    val band = (nextFrac.coerceIn(0f, 1f) * TONEARM_GROOVE_BANDS).roundToInt()
                    if (band != lastHapticBand) {
                        lastHapticBand = band
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                    val clamped = nextFrac.coerceIn(0f, 1f)
                    latestOnScrub?.invoke(clamped)
                    latestOnSeekFraction?.invoke(clamped)
                }
            } finally {
                if (dragging) {
                    seeking = false
                    latestOnSeeking(false)
                    if (!committed) {
                        internalDragFraction = null
                        latestOnCancel()
                    } else if (latestOnScrub != null || latestOnSeekFraction != null) {
                        internalDragFraction = null
                    }
                }
            }
        }
    }

    Box(modifier) {
        // Static machined gimbal baseplate, anti-skate calibrated dial, armrest clamp, & gimbal bearing turret
        Box(
            Modifier.fillMaxSize().drawWithCache {
                val g = RecordGeometry(size, mountTopInset, maxDiscBottom, landscape, wholeDisc)
                val u = g.unit
                val mountSize = Size(u * 0.168f, u * 0.275f)
                val mount = g.pivot - Offset(mountSize.width * 0.50f, mountSize.height * 0.34f)
                val round = CornerRadius(mountSize.width * 0.44f)
                val antiSkateCenter = g.antiSkateDialCenter()
                val restCenter = g.armRestCradleCenter()

                val mountFill = Brush.verticalGradient(
                    listOf(Color(0xFF393F4A), Color(0xFF1D2129), Color(0xFF0E1015)),
                    mount.y,
                    mount.y + mountSize.height,
                )
                val outerRingFill = Brush.radialGradient(
                    listOf(Color(0xFFE1E7F0), Color(0xFF9EA6B3), Color(0xFF4D5460)),
                    center = g.pivot - Offset(u * 0.015f, u * 0.017f),
                    radius = (u * 0.070f).coerceAtLeast(1f),
                )
                val bearingWellFill = Brush.radialGradient(
                    listOf(Color(0xFF21252E), Color(0xFF0C0E13)),
                    center = g.pivot + Offset(u * 0.008f, u * 0.008f),
                    radius = (u * 0.052f).coerceAtLeast(1f),
                )
                val innerCapFill = Brush.radialGradient(
                    listOf(Color(0xFFD0D7E2), Color(0xFF7B8390), Color(0xFF393E48)),
                    center = g.pivot - Offset(u * 0.010f, u * 0.010f),
                    radius = (u * 0.044f).coerceAtLeast(1f),
                )

                onDrawBehind {
                    if (g.radius <= 1f) return@onDrawBehind

                    // Soft recessed cast shadow under tonearm base plinth
                    for (i in 1..4) {
                        val spread = i * u * 0.0032f
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.075f),
                            mount + Offset(u * 0.011f - spread, u * 0.017f - spread),
                            Size(mountSize.width + spread * 2f, mountSize.height + spread * 2f),
                            round,
                        )
                    }
                    // Milled anodized base plate + subtle top chamfer highlight
                    drawRoundRect(mountFill, mount, mountSize, round)
                    drawRoundRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent, Color.Black.copy(alpha = 0.45f)),
                            mount.y,
                            mount.y + mountSize.height,
                        ),
                        mount,
                        mountSize,
                        round,
                        style = Stroke(1.dp.toPx()),
                    )

                    // 4 tiny countersunk perimeter base screws
                    val screwOffX = mountSize.width * 0.34f
                    val screwOffY = mountSize.height * 0.36f
                    val mountCenter = Offset(mount.x + mountSize.width * 0.5f, mount.y + mountSize.height * 0.5f)
                    listOf(
                        Offset(mountCenter.x - screwOffX, mountCenter.y - screwOffY),
                        Offset(mountCenter.x + screwOffX, mountCenter.y - screwOffY),
                        Offset(mountCenter.x - screwOffX, mountCenter.y + screwOffY),
                        Offset(mountCenter.x + screwOffX, mountCenter.y + screwOffY),
                    ).forEach { sp ->
                        drawCircle(Color(0xFF0A0C10), u * 0.0085f, sp)
                        drawCircle(Color(0xFF7D8593), u * 0.0055f, sp)
                        drawCircle(Color(0xFF1F232B), u * 0.0024f, sp)
                    }

                    // Machined Anti-Skate Calibration Knob (calibrated 0..3 dial)
                    val dialR = u * 0.023f
                    drawCircle(Color(0xFF090B0F), dialR * 1.18f, antiSkateCenter + Offset(1f, 1.5f))
                    drawCircle(
                        Brush.radialGradient(
                            listOf(Color(0xFFDDE3EC), Color(0xFF7B8390), Color(0xFF3A404B)),
                            center = antiSkateCenter - Offset(dialR * 0.25f, dialR * 0.25f),
                            radius = (dialR * 1.25f).coerceAtLeast(1f),
                        ),
                        dialR,
                        antiSkateCenter,
                    )
                    for (t in 0 until 8) {
                        val rad = (-135f + t * 38f) * (PI / 180.0).toFloat()
                        val p1 = polar(antiSkateCenter, dialR * 0.62f, rad)
                        val p2 = polar(antiSkateCenter, dialR * 0.92f, rad)
                        drawLine(Color(0xFF15181F), p1, p2, (u * 0.0018f).coerceAtLeast(0.8f), StrokeCap.Round)
                    }
                    // Anti-skate active reference dot
                    drawCircle(
                        Color(0xFFFF6B35),
                        (u * 0.0034f).coerceAtLeast(1.3f),
                        polar(antiSkateCenter, dialR * 0.50f, -0.8f),
                    )

                    // Tonearm Rest Cradle Clamp post (where the tonearm parks at rest)
                    val cradleR = u * 0.017f
                    drawCircle(Color(0xFF090B0F), cradleR * 1.2f, restCenter + Offset(1f, 2f))
                    drawCircle(Color(0xFF282D37), cradleR, restCenter)
                    drawCircle(
                        Color(0xFF646D7C),
                        cradleR * 0.72f,
                        restCenter,
                        style = Stroke((u * 0.0042f).coerceAtLeast(1.4f)),
                    )

                    // Gimbal VTA Height Lock Ring (knurled outer bezel around bearing turret)
                    val vtaRingR = u * 0.063f
                    drawCircle(outerRingFill, vtaRingR, g.pivot)
                    for (k in 0 until 24) {
                        val rad = k * (2f * PI.toFloat() / 24f)
                        val p1 = polar(g.pivot, vtaRingR * 0.87f, rad)
                        val p2 = polar(g.pivot, vtaRingR * 0.98f, rad)
                        drawLine(Color.Black.copy(alpha = 0.22f), p1, p2, (u * 0.0018f).coerceAtLeast(0.8f))
                    }
                    drawCircle(bearingWellFill, u * 0.049f, g.pivot)
                    drawCircle(innerCapFill, u * 0.040f, g.pivot)
                }
            },
        )

        // Dynamic Layer: Animated Hydraulic Cueing Lever + Curved Silicone Lift Rail +
        // Articulated Gimballed S-Curved Metallic Tonearm + Precision Seek Arc HUD.
        Canvas(
            Modifier
                .fillMaxSize()
                .then(interactiveTonearmGesture)
                .artworkSeekControls(
                    shown = armPosition,
                    durationMs = durationMs,
                    onScrub = onScrub ?: onSeekFraction,
                    onFinish = onFinish,
                ),
        ) {
            val g = RecordGeometry(size, mountTopInset, maxDiscBottom, landscape, wholeDisc)
            if (g.radius <= 1f) return@Canvas
            val u = g.unit
            val phase = trip.value
            val travelLift = when {
                seeking || reduced -> 0f
                traveling && phase < 0.2f -> start.lift + (1f - start.lift) * (phase / 0.2f)
                traveling -> ((1f - phase) / 0.2f).coerceIn(0f, 1f)
                !recordLanded -> lastDrawn.lift
                else -> 0f
            }
            val raised = if (reduced) 0f else maxOf(lift, travelLift, pauseLift)
            val bounceShift = needleBounce.value * 0.006f
            val arm = armPosition()
            lastDrawn.progress = arm
            lastDrawn.lift = raised
            val swing = degrees(g.angle(arm))

            // 1. Animated Hydraulic Cueing Lever & Curved Silicone Lifter Rail underneath arm shaft
            drawAnimatedCueingMechanism(
                pivot = g.pivot,
                cueBase = g.cueLeverPivot(),
                unit = u,
                cueProgress = cueLeverRotation,
                armRestAngleDeg = degrees(g.angle(0.18f)),
            )

            // 2. Soft zero-blur multi-pass cast shadow that widens & shifts with vertical arm lift
            val dim = if (blurReduced) 0.20f else 0.30f
            val shift = u * (0.015f + 0.022f * raised)
            val shadowPasses = if (blurReduced) 1 else 3
            val passAlpha = ((dim - raised * 0.06f).coerceIn(0.10f, 0.32f)) / shadowPasses
            for (i in 0 until shadowPasses) {
                val spread = u * i * (0.0038f + 0.0022f * raised)
                val p = g.pivot + Offset(shift + spread, shift * 1.48f + spread * 0.88f)
                rotate(swing, p) {
                    drawSCurvedTonearm(
                        pivot = p,
                        length = g.reach,
                        unit = u,
                        shadow = Color.Black.copy(alpha = passAlpha),
                        isDragging = seeking,
                        headMarkLayout = headMarkMeasured,
                    )
                }
            }

            // 3. Gimballed S-Curved Metallic Tonearm + Offset Satin-Black Headshell
            rotate(swing, g.pivot) {
                val liftScale = 1f + raised * 0.025f - bounceShift
                scale(liftScale, liftScale, g.pivot) {
                    drawSCurvedTonearm(
                        pivot = g.pivot,
                        length = g.reach,
                        unit = u,
                        shadow = null,
                        isDragging = seeking,
                        headMarkLayout = headMarkMeasured,
                    )
                }
            }

            // 4. Precision Radial Groove-Seek Arc & Calibrated Band Ticks + Floating Tabular Time Pill
            val arcAlpha = maxOf(seekArcAlpha, peekAlpha.value).coerceIn(0f, 1f)
            if (arcAlpha > 0.01f) {
                val center = g.pivot
                val arcReach = g.reach * 1.045f
                val from = degrees(g.angle(0f))
                val to = degrees(g.angle(1f))
                val sweep = to - from
                val top = center - Offset(arcReach, arcReach)
                val arcBox = Size(arcReach * 2f, arcReach * 2f)

                // Track arc trackbed
                drawArc(
                    color = Color.White.copy(alpha = 0.26f * arcAlpha),
                    startAngle = from,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = top,
                    size = arcBox,
                    style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round),
                )
                // Active groove progress sweep in signature high-contrast acid lime
                val activeSweep = (swing - from).coerceIn(minOf(0f, sweep), maxOf(0f, sweep))
                drawArc(
                    color = Color(0xFFCCFF00).copy(alpha = 0.92f * arcAlpha),
                    startAngle = from,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = top,
                    size = arcBox,
                    style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round),
                )
                // Precision radial groove-band detent ticks along the seek arc
                for (tick in 0..8) {
                    val tickFrac = tick / 8f
                    val tickRad = g.angle(tickFrac)
                    val innerPt = polar(center, arcReach - if (tick % 4 == 0) 5.dp.toPx() else 2.5.dp.toPx(), tickRad)
                    val outerPt = polar(center, arcReach + if (tick % 4 == 0) 5.dp.toPx() else 2.5.dp.toPx(), tickRad)
                    drawLine(
                        color = Color.White.copy(alpha = (if (tick % 4 == 0) 0.72f else 0.34f) * arcAlpha),
                        start = innerPt,
                        end = outerPt,
                        strokeWidth = if (tick % 4 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Live tabular time / groove readout pill when dragging
                if (seeking) {
                    val clampedArm = arm.coerceIn(0f, 1f)
                    val tip = g.tip(clampedArm)
                    val rpmSuffix = if (rpmMode == 45) " \u00B7 45" else ""
                    val readoutText = when {
                        arm < -0.02f -> "REST"
                        durationMs > 0L -> "${formatTime((durationMs * clampedArm).toLong())}$rpmSuffix"
                        else -> "${(clampedArm * 100f).roundToInt()}%$rpmSuffix"
                    }
                    val label = measurer.measure(readoutText, timeStyle)
                    val pillW = label.size.width + 12.dp.toPx()
                    val pillH = label.size.height + 6.dp.toPx()
                    val at = Offset(
                        (tip.x + 12.dp.toPx()).coerceIn(
                            8.dp.toPx(),
                            (size.width - pillW - 8.dp.toPx()).coerceAtLeast(8.dp.toPx()),
                        ),
                        (tip.y + 14.dp.toPx()).coerceIn(
                            6.dp.toPx(),
                            (size.height - pillH - 6.dp.toPx()).coerceAtLeast(6.dp.toPx()),
                        ),
                    )
                    drawRoundRect(
                        color = Color(0xEB111319),
                        topLeft = at,
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                    )
                    drawRoundRect(
                        color = Color(0xFFCCFF00).copy(alpha = 0.85f),
                        topLeft = at,
                        size = Size(pillW, pillH),
                        cornerRadius = CornerRadius(5.dp.toPx()),
                        style = Stroke(1.2.dp.toPx()),
                    )
                    drawText(
                        textLayoutResult = label,
                        color = Color(0xFFFAF9F6),
                        topLeft = at + Offset(6.dp.toPx(), 3.dp.toPx()),
                    )
                }
            }
        }
    }
}

/**
 * Draws the animated hydraulic cueing lever and curved rubberized lift support rail
 * beside the tonearm gimbal tower.
 */
private fun DrawScope.drawAnimatedCueingMechanism(
    pivot: Offset,
    cueBase: Offset,
    unit: Float,
    cueProgress: Float,
    armRestAngleDeg: Float,
) {
    // 1. Curved black silicone lifter bridge under the tonearm shaft
    val liftArcR = unit * 0.145f
    val arcBox = Size(liftArcR * 2f, liftArcR * 2f)
    val arcTop = pivot - Offset(liftArcR, liftArcR)
    val liftExpansion = cueProgress * unit * 0.008f
    drawArc(
        color = Color(0xFF0A0C10).copy(alpha = 0.45f),
        startAngle = armRestAngleDeg - 22f,
        sweepAngle = 44f,
        useCenter = false,
        topLeft = arcTop + Offset(2f, 3f),
        size = arcBox,
        style = Stroke(width = (unit * 0.014f).coerceAtLeast(3f), cap = StrokeCap.Round),
    )
    drawArc(
        color = lerp(Color(0xFF282D37), Color(0xFF475060), cueProgress),
        startAngle = armRestAngleDeg - 22f,
        sweepAngle = 44f,
        useCenter = false,
        topLeft = arcTop - Offset(0f, liftExpansion),
        size = arcBox,
        style = Stroke(width = (unit * 0.012f).coerceAtLeast(2.6f), cap = StrokeCap.Round),
    )

    // 2. Machined cueing cylinder pivot & rotating chrome handle
    drawCircle(Color(0xFF0D0F14), unit * 0.014f, cueBase)
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFFD5DCE6), Color(0xFF6B7380)),
            center = cueBase - Offset(1f, 1f),
            radius = (unit * 0.014f).coerceAtLeast(1f),
        ),
        unit * 0.011f,
        cueBase,
    )
    val leverAngleRad = (28f - cueProgress * 58f) * (PI / 180.0).toFloat()
    val leverTip = polar(cueBase, unit * 0.044f, leverAngleRad)
    // Cue lever shadow
    drawLine(
        color = Color.Black.copy(alpha = 0.35f),
        start = cueBase + Offset(1.5f, 2.5f),
        end = leverTip + Offset(1.5f, 2.5f),
        strokeWidth = unit * 0.0068f,
        cap = StrokeCap.Round,
    )
    // Chrome lever rod
    drawLine(
        brush = Brush.linearGradient(
            listOf(Color(0xFF9EA6B3), Color(0xFFF3F6FA), Color(0xFF838C9A)),
            start = cueBase,
            end = leverTip,
        ),
        start = cueBase,
        end = leverTip,
        strokeWidth = unit * 0.0062f,
        cap = StrokeCap.Round,
    )
    // Rubberized cue paddle tip with amber lifted indicator ring
    drawCircle(
        color = if (cueProgress > 0.5f) Color(0xFFCCFF00) else Color(0xFFE3E8F0),
        radius = unit * 0.0085f,
        center = leverTip,
    )
    drawCircle(Color(0xFF1A1D24), unit * 0.0042f, leverTip)
}

/**
 * Draws a precision gimballed **S-curved** brushed-stainless turntable tonearm with:
 * - Calibrated rear VTF counterweight barrel + gram-scale dial ring
 * - Cardan dual-axis gimbal yoke & top azimuth bearing cap
 * - Authentic double-inflection cubic S-curve stainless tube with cylindrical anisotropic sheen
 * - Knurled SME bayonet locking collar + visible 4-color OFC cartridge lead wires
 * - Satin matte-black offset headshell with etched `BOUNZE` micro-silkscreen, hex mounting bolts,
 *   curved brushed finger lift, stylus target illumination glint, and diamond cantilever tip!
 */
private fun DrawScope.drawSCurvedTonearm(
    pivot: Offset,
    length: Float,
    unit: Float,
    shadow: Color?,
    isDragging: Boolean,
    headMarkLayout: androidx.compose.ui.text.TextLayoutResult,
) {
    val tip = pivot + Offset(length, 0f)
    val headOffsetAngle = 15.5f
    val radians = headOffsetAngle * (PI / 180.0).toFloat()
    val headLength = unit * 0.100f
    val socket = polar(tip, -unit * 0.132f, radians)
    val shaftWidth = unit * 0.0205f
    val shaftAt = pivot.y - unit * 0.036f

    // 1. Rear counterweight stub shaft in brushed chrome
    val stubEnd = pivot.x - unit * 0.138f
    val stubBrush = if (shadow != null) {
        Brush.linearGradient(listOf(shadow, shadow))
    } else {
        Brush.verticalGradient(
            0.00f to Color(0xFF9EA6B2),
            0.28f to Color(0xFFF3F7FB),
            0.55f to Color(0xFFC2CAD4),
            1.00f to Color(0xFF6B737E),
            startY = shaftAt - shaftWidth * 0.45f,
            endY = shaftAt + shaftWidth * 0.45f,
        )
    }
    drawLine(
        brush = stubBrush,
        start = Offset(stubEnd, shaftAt),
        end = Offset(pivot.x, shaftAt),
        strokeWidth = shaftWidth * 0.86f,
        cap = StrokeCap.Round,
    )

    // 2. Machined cylindrical VTF (Vertical Tracking Force) Counterweight with gram hash marks
    val cwWidth = unit * 0.074f
    val cwHeight = unit * 0.056f
    val cwPos = Offset(pivot.x - unit * 0.126f, shaftAt - cwHeight * 0.5f)
    val cwCorner = CornerRadius(unit * 0.012f)
    drawRoundRect(
        brush = shadow?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.verticalGradient(
            0.00f to Color(0xFFB8C0CA),
            0.22f to Color(0xFFF5F8FC),
            0.52f to Color(0xFFB4BCC7),
            0.84f to Color(0xFF6A727E),
            1.00f to Color(0xFF8C94A0),
            startY = cwPos.y,
            endY = cwPos.y + cwHeight,
        ),
        topLeft = cwPos,
        size = Size(cwWidth, cwHeight),
        cornerRadius = cwCorner,
    )
    if (shadow == null) {
        // Subtle knurled rear grip grooves on counterweight barrel
        for (k in 0..3) {
            val kx = cwPos.x + unit * (0.008f + k * 0.009f)
            drawLine(
                Color.Black.copy(alpha = 0.16f),
                Offset(kx, cwPos.y + cwHeight * 0.08f),
                Offset(kx, cwPos.y + cwHeight * 0.92f),
                (unit * 0.0018f).coerceAtLeast(0.8f),
            )
        }
        // Matte-black calibrated gram tracking-force ring
        val dialX = cwPos.x + cwWidth * 0.70f
        drawRect(
            Brush.verticalGradient(
                listOf(Color(0xFF30353E), Color(0xFF13161C), Color(0xFF232730)),
                startY = cwPos.y,
                endY = cwPos.y + cwHeight,
            ),
            Offset(dialX, cwPos.y + cwHeight * 0.02f),
            Size(cwWidth * 0.20f, cwHeight * 0.96f),
        )
        // Calibration ticks on tracking-force dial
        for (t in 0..3) {
            val ty = cwPos.y + cwHeight * (0.18f + t * 0.20f)
            drawLine(
                Color.White.copy(alpha = if (t == 1) 0.92f else 0.55f),
                Offset(dialX + cwWidth * 0.04f, ty),
                Offset(dialX + cwWidth * 0.16f, ty),
                (unit * 0.0018f).coerceAtLeast(0.8f),
                StrokeCap.Round,
            )
        }
    }

    // 3. Authentic S-Curved Stainless Tubular Tonearm (cubic Bezier double-inflection S-shape)
    val armSpanX = (socket.x - pivot.x).coerceAtLeast(1f)
    val sBowOut = -unit * 0.058f // subtle outward S-bow before inflecting inward to headshell
    val sBendIn = unit * 0.044f  // smooth inward inflection toward bayonet collar
    val midX = pivot.x + armSpanX * 0.58f
    val midY = shaftAt + sBowOut * 0.46f

    val sTube = Path().apply {
        moveTo(pivot.x, shaftAt)
        cubicTo(
            pivot.x + armSpanX * 0.24f, shaftAt - unit * 0.004f,
            pivot.x + armSpanX * 0.44f, shaftAt + sBowOut,
            midX, midY,
        )
        cubicTo(
            pivot.x + armSpanX * 0.74f, shaftAt + sBowOut * 0.08f + sBendIn * 0.35f,
            socket.x - unit * 0.068f, socket.y - unit * 0.018f,
            socket.x, socket.y,
        )
    }
    val tubeStroke = Stroke(shaftWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    if (shadow != null) {
        drawPath(sTube, shadow, style = tubeStroke)
    } else {
        // Metallic cylindrical shading along the S-curve
        val silverTubeBrush = Brush.verticalGradient(
            0.00f to Color(0xFF949CA8),
            0.24f to Color(0xFFF7FAFD),
            0.50f to Color(0xFFC8D0DC),
            0.80f to Color(0xFF727B88),
            1.00f to Color(0xFF9CA4B0),
            startY = shaftAt - unit * 0.075f,
            endY = socket.y + shaftWidth,
            tileMode = TileMode.Clamp,
        )
        drawPath(sTube, silverTubeBrush, style = tubeStroke)
        // Secondary dark under-shadow edge along tube contour
        drawPath(
            sTube,
            Color(0xFF1F242D).copy(alpha = 0.22f),
            style = Stroke(shaftWidth * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        // Crisp specular spine highlight along upper curvature of the stainless S-tube
        drawPath(
            sTube,
            Color.White.copy(alpha = 0.44f),
            style = Stroke(shaftWidth * 0.24f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }

    // 4. Precision Machined Cardan Gimbal Yoke & Azimuth Pivot Screws
    val bearing = Size(unit * 0.108f, unit * 0.088f)
    val bearingAt = pivot - Offset(bearing.width * 0.50f, bearing.height * 0.62f)
    drawRoundRect(
        brush = shadow?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.verticalGradient(
            0.00f to Color(0xFFD0D8E2),
            0.26f to Color(0xFFF2F6FA),
            0.60f to Color(0xFFA0A9B6),
            1.00f to Color(0xFF5F6774),
            startY = bearingAt.y,
            endY = bearingAt.y + bearing.height,
        ),
        topLeft = bearingAt,
        size = bearing,
        cornerRadius = CornerRadius(unit * 0.022f),
    )
    if (shadow == null) {
        // Horizontal cardan pivot yoke pins (left & right)
        drawCircle(Color(0xFF505864), unit * 0.013f, pivot - Offset(unit * 0.018f, unit * 0.009f))
        drawCircle(Color(0xFF1B1F27), unit * 0.0072f, pivot - Offset(unit * 0.018f, unit * 0.009f))
        drawCircle(Color(0xFF6B7380), unit * 0.0092f, pivot + Offset(unit * 0.024f, -unit * 0.009f))
        drawCircle(Color(0xFFE6EDF5), unit * 0.0040f, pivot + Offset(unit * 0.023f, -unit * 0.010f))
        // Subtle chamfered top bridge line
        drawLine(
            Color.White.copy(alpha = 0.45f),
            Offset(bearingAt.x + unit * 0.016f, bearingAt.y + unit * 0.008f),
            Offset(bearingAt.x + bearing.width - unit * 0.016f, bearingAt.y + unit * 0.008f),
            (unit * 0.0022f).coerceAtLeast(1f),
            StrokeCap.Round,
        )
    }

    // 5. Offset Headshell Assembly (rotated by cartridge offset tracking angle)
    rotate(headOffsetAngle, tip) {
        // Knurled SME bayonet locking collar joining the S-tube to the matte-black headshell
        val collarAt = tip - Offset(unit * 0.144f, unit * 0.016f)
        val collarSize = Size(unit * 0.042f, unit * 0.032f)
        drawRoundRect(
            brush = shadow?.let { Brush.linearGradient(listOf(it, it)) } ?: Brush.verticalGradient(
                0.00f to Color(0xFFAEB6C2),
                0.28f to Color(0xFFF2F6FA),
                0.62f to Color(0xFF9EA6B2),
                1.00f to Color(0xFF626A76),
                startY = collarAt.y,
                endY = collarAt.y + collarSize.height,
            ),
            topLeft = collarAt,
            size = collarSize,
            cornerRadius = CornerRadius(unit * 0.005f),
        )
        if (shadow == null) {
            for (k in 0..3) {
                val rx = collarAt.x + unit * (0.007f + k * 0.0085f)
                drawRect(
                    Color.Black.copy(alpha = 0.18f),
                    Offset(rx, collarAt.y + unit * 0.002f),
                    Size(unit * 0.0026f, collarSize.height - unit * 0.004f),
                )
            }
            // Subtle 4-color audiophile OFC cartridge lead wires peeking under collar
            val wireStart = Offset(collarAt.x + collarSize.width - unit * 0.003f, tip.y)
            val wireColors = listOf(Color(0xFFEF4444), Color(0xFFF8FAFC), Color(0xFF22C55E), Color(0xFF3B82F6))
            wireColors.forEachIndexed { idx, wc ->
                val yOff = (idx - 1.5f) * unit * 0.0048f
                drawLine(
                    color = wc.copy(alpha = 0.78f),
                    start = wireStart + Offset(0f, yOff),
                    end = wireStart + Offset(unit * 0.022f, yOff * 0.7f),
                    strokeWidth = (unit * 0.0022f).coerceAtLeast(0.8f),
                    cap = StrokeCap.Round,
                )
            }
        }

        val left = tip - Offset(unit * 0.112f, unit * 0.025f)
        val height = unit * 0.050f
        val nose = left + Offset(headLength, height * 0.14f)

        // Sleek curved metallic finger lift (glows subtly when grabbed)
        val liftPath = Path().apply {
            moveTo(left.x + headLength * 0.56f, left.y + height * 0.85f)
            quadraticTo(
                left.x + headLength * 0.80f,
                left.y + height * 1.52f,
                left.x + headLength * 1.16f,
                left.y + height * 1.40f,
            )
        }
        val liftStroke = Stroke(unit * 0.0072f, cap = StrokeCap.Round)
        if (shadow != null) {
            drawPath(liftPath, shadow, style = liftStroke)
        } else {
            drawPath(
                liftPath,
                Brush.linearGradient(
                    if (isDragging) listOf(Color(0xFFCCFF00), Color(0xFFF4FFE0), Color(0xFFCCFF00))
                    else listOf(Color(0xFF9EA6B2), Color(0xFFF0F4FA), Color(0xFFB5BDC8)),
                    start = Offset(left.x + headLength * 0.56f, left.y + height * 0.85f),
                    end = Offset(left.x + headLength * 1.16f, left.y + height * 1.40f),
                ),
                style = liftStroke,
            )
        }

        val shell = Path().apply {
            moveTo(left.x + unit * 0.01f, left.y)
            lineTo(nose.x - unit * 0.012f, left.y)
            quadraticTo(nose.x, left.y, nose.x, nose.y)
            lineTo(nose.x, left.y + height * 0.78f)
            quadraticTo(nose.x, left.y + height, nose.x - unit * 0.014f, left.y + height)
            lineTo(left.x + unit * 0.01f, left.y + height * 0.83f)
            quadraticTo(left.x, left.y + height * 0.8f, left.x, left.y + height * 0.65f)
            lineTo(left.x, left.y + height * 0.24f)
            quadraticTo(left.x, left.y, left.x + unit * 0.01f, left.y)
            close()
        }

        // Fine brushed cantilever + diamond stylus tip at groove contact point
        drawLine(
            color = shadow ?: Color(0xFFD8E0E9),
            start = tip - Offset(unit * 0.025f, -unit * 0.005f),
            end = tip,
            strokeWidth = unit * 0.0046f,
            cap = StrokeCap.Round,
        )
        if (shadow == null) {
            // Stylus target light cone when actively dragging across dark grooves
            if (isDragging) {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0x88FFF6D6), Color(0x28CCFF00), Color.Transparent),
                        center = tip,
                        radius = (unit * 0.036f).coerceAtLeast(1f),
                    ),
                    unit * 0.036f,
                    tip,
                )
            }
            drawCircle(Color(0xFFF8FAFC), unit * 0.0038f, tip)
        }

        // Moving-magnet cartridge body tucked beneath the headshell
        drawRoundRect(
            color = shadow ?: Color(0xFF0E1014),
            topLeft = tip - Offset(unit * 0.078f, unit * 0.015f),
            size = Size(unit * 0.066f, unit * 0.034f),
            cornerRadius = CornerRadius(unit * 0.005f),
        )

        // Satin anodized matte-black headshell body with chamfered top light sheen
        if (shadow != null) {
            drawPath(shell, shadow)
        } else {
            drawPath(
                shell,
                Brush.verticalGradient(
                    0.00f to Color(0xFF323741),
                    0.26f to Color(0xFF1E222A),
                    0.72f to Color(0xFF121419),
                    1.00f to Color(0xFF090B0E),
                    startY = left.y,
                    endY = left.y + height,
                ),
            )
            // Subtle upper spine specular edge
            drawLine(
                Color.White.copy(alpha = 0.22f),
                Offset(left.x + unit * 0.012f, left.y + unit * 0.003f),
                Offset(nose.x - unit * 0.014f, left.y + unit * 0.003f),
                (unit * 0.0018f).coerceAtLeast(0.8f),
                StrokeCap.Round,
            )
            // Twin machined hex cartridge mounting bolts recessed in top slots
            for (row in listOf(0.30f, 0.68f)) {
                val fastener = left + Offset(headLength * 0.42f, height * row)
                drawCircle(Color(0xFFB4BDC9), unit * 0.0040f, fastener)
                drawCircle(Color(0xFF23272F), unit * 0.0019f, fastener)
            }
            // Crisp laser-etched micro "BOUNZE" mark on headshell nose when large enough
            if (headLength >= headMarkLayout.size.width * 1.15f && height >= headMarkLayout.size.height * 1.5f) {
                val markPos = Offset(
                    left.x + headLength * 0.56f,
                    left.y + (height - headMarkLayout.size.height) * 0.50f,
                )
                drawText(
                    textLayoutResult = headMarkLayout,
                    color = Color.White.copy(alpha = 0.34f),
                    topLeft = markPos,
                )
            }
        }
    }
}
