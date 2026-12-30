package com.example.orng.ui.studio
import androidx.compose.ui.text.style.TextOverflow

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

enum class VinylColorMode { BLACK, ALBUM, CUSTOM }

enum class VinylFinish(val label: String) {
    PLAIN("Classic"),
    TRANSLUCENT("Translucent"),
    SMOKED("Smoked"),
    MARBLED("Marbled"),
    SWIRL("Swirl"),
    GALAXY("Galaxy"),
    SPLATTER("Splatter"),
    SPLIT("Split"),
    COLOR_IN_COLOR("Color-in-Color"),
    SHIMMER("Shimmer"),
    METALLIC("Metallic"),
    GLITTER("Glitter"),
    PICTURE_DISC("Picture Disc"),
    PINWHEEL("Pinwheel"),
    TRI_COLOR("Tri-Color"),
    GOLD_RECORD("Gold Record"),
}

@Immutable
data class VinylAppearance(
    val colorMode: VinylColorMode = VinylColorMode.ALBUM,
    val finish: VinylFinish = VinylFinish.PICTURE_DISC,
    val customColor: Int = 0xFF275C79.toInt(),
    val secondaryColor: Int? = null,
)

enum class ReelFinish(val label: String) {
    ALUMINUM("Aluminum"),
    BLACK("Matte Black"),
    GOLD("Brushed Gold"),
    CHROME("Chrome"),
    SMOKED("Smoked"),
}

enum class ReelColorMode(val label: String) {
    NATURAL("Natural"),
    ALBUM("Album"),
    CUSTOM("Custom"),
}

enum class TapeColor(val label: String) {
    BROWN("Ferric"),
    BLACK("Chrome"),
}

enum class ReelCover(val label: String) {
    CENTER("Hub"),
    WHOLE_REEL("Flange"),
    FULL("Full Disc"),
}

@Immutable
data class TapeDeckAppearance(
    val finish: ReelFinish = ReelFinish.ALUMINUM,
    val colorMode: ReelColorMode = ReelColorMode.NATURAL,
    val customColor: Int = 0xFF33668D.toInt(),
    val tape: TapeColor = TapeColor.BROWN,
    val cover: ReelCover = ReelCover.CENTER,
)

@Immutable
data class StudioTapeSong(
    val id: String,
    val title: String,
    val artist: String,
) {
    val swipeIdentity: String get() = id
}

enum class StudioDeckMode {
    DEFAULT,
    VINYL,
    POSTER,
    TAPE_DECK,
}

internal val LocalPlayerAccent = compositionLocalOf { Color(0xFFCCFF00) }

@Composable
internal fun rememberIsForeground(): Boolean = true

object BounzeHardwareStageSettings {
    private const val PREF_NAME = "bounze_hardware_stage_prefs"

    private val _vinylAppearance = MutableStateFlow(VinylAppearance())
    val vinylAppearance: StateFlow<VinylAppearance> = _vinylAppearance.asStateFlow()

    private val _tapeDeckAppearance = MutableStateFlow(TapeDeckAppearance())
    val tapeDeckAppearance: StateFlow<TapeDeckAppearance> = _tapeDeckAppearance.asStateFlow()

    private val _tapeDeckWholeReels = MutableStateFlow(true)
    val tapeDeckWholeReels: StateFlow<Boolean> = _tapeDeckWholeReels.asStateFlow()

    private val _tapeDeckReelsLevel = MutableStateFlow(false)
    val tapeDeckReelsLevel: StateFlow<Boolean> = _tapeDeckReelsLevel.asStateFlow()

    private val _reduceAnimation = MutableStateFlow(false)
    val reduceAnimation: StateFlow<Boolean> = _reduceAnimation.asStateFlow()

    private val _reduceDynamicBlur = MutableStateFlow(false)
    val reduceDynamicBlur: StateFlow<Boolean> = _reduceDynamicBlur.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        loaded = true
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val vMode = runCatching { VinylColorMode.valueOf(sp.getString("v_mode", VinylColorMode.ALBUM.name)!!) }
            .getOrDefault(VinylColorMode.ALBUM)
        val vFin = runCatching { VinylFinish.valueOf(sp.getString("v_fin", VinylFinish.PICTURE_DISC.name)!!) }
            .getOrDefault(VinylFinish.PICTURE_DISC)
        val vCol = sp.getInt("v_col", 0xFF275C79.toInt())
        _vinylAppearance.value = VinylAppearance(colorMode = vMode, finish = vFin, customColor = vCol)

        val tFin = runCatching { ReelFinish.valueOf(sp.getString("t_fin", ReelFinish.ALUMINUM.name)!!) }
            .getOrDefault(ReelFinish.ALUMINUM)
        val tMode = runCatching { ReelColorMode.valueOf(sp.getString("t_mode", ReelColorMode.NATURAL.name)!!) }
            .getOrDefault(ReelColorMode.NATURAL)
        val tTape = runCatching { TapeColor.valueOf(sp.getString("t_tape", TapeColor.BROWN.name)!!) }
            .getOrDefault(TapeColor.BROWN)
        val tCov = runCatching { ReelCover.valueOf(sp.getString("t_cov", ReelCover.CENTER.name)!!) }
            .getOrDefault(ReelCover.CENTER)
        _tapeDeckAppearance.value = TapeDeckAppearance(finish = tFin, colorMode = tMode, tape = tTape, cover = tCov)
        _tapeDeckWholeReels.value = sp.getBoolean("t_whole", true)
        _tapeDeckReelsLevel.value = sp.getBoolean("t_level", false)
    }

    fun updateVinyl(context: Context, transform: (VinylAppearance) -> VinylAppearance) {
        val next = transform(_vinylAppearance.value)
        _vinylAppearance.value = next
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("v_mode", next.colorMode.name)
            .putString("v_fin", next.finish.name)
            .putInt("v_col", next.customColor)
            .apply()
    }

    fun updateTapeDeck(context: Context, transform: (TapeDeckAppearance) -> TapeDeckAppearance) {
        val next = transform(_tapeDeckAppearance.value)
        _tapeDeckAppearance.value = next
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
            .putString("t_fin", next.finish.name)
            .putString("t_mode", next.colorMode.name)
            .putString("t_tape", next.tape.name)
            .putString("t_cov", next.cover.name)
            .apply()
    }

    fun setTapeWholeReels(context: Context, whole: Boolean) {
        _tapeDeckWholeReels.value = whole
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit().putBoolean("t_whole", whole).apply()
    }
}

@Composable
internal fun LayoutArtwork(artwork: Any?, modifier: Modifier = Modifier) {
    if (artwork != null && artwork.toString().isNotBlank()) {
        AsyncImage(
            model = artwork,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier.background(Color(0xFF1A1D28)))
    }
}

internal fun formatTime(ms: Long): String {
    val totalSec = (ms.coerceAtLeast(0L)) / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

internal fun Modifier.artworkSeekControls(
    shown: () -> Float,
    durationMs: Long,
    onScrub: ((Float) -> Unit)?,
    onFinish: () -> Unit,
): Modifier {
    if (onScrub == null || durationMs <= 0L) return this
    fun seek(value: Float): Boolean {
        onScrub(value.coerceIn(0f, 1f))
        onFinish()
        return true
    }
    return semantics {
        val fraction = shown().coerceIn(0f, 1f)
        progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
        stateDescription = "${formatTime((fraction * durationMs).toLong())} / ${formatTime(durationMs)}"
        setProgress(action = ::seek)
    }.onKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
        val step = 5_000f / durationMs
        when (event.key) {
            Key.DirectionLeft -> seek(shown() - step)
            Key.DirectionRight -> seek(shown() + step)
            else -> false
        }
    }.focusable()
}

@Composable
internal fun Modifier.seekArtwork(
    shown: () -> Float,
    onScrub: ((Float) -> Unit)?,
    onFinish: () -> Unit,
    onCancel: () -> Unit,
    accepts: (Size, Offset, Float, Float) -> Boolean,
    along: (Size, Offset, Offset) -> Boolean,
    fraction: (Size, Offset, Offset, Float) -> Float,
    claimDown: Boolean = false,
    onDragging: (Boolean) -> Unit = {},
    touchToleranceDp: Float = 23f,
): Modifier {
    if (onScrub == null) return this
    val currentShown by rememberUpdatedState(shown)
    val currentScrub by rememberUpdatedState(onScrub)
    val finish by rememberUpdatedState(onFinish)
    val cancel by rememberUpdatedState(onCancel)
    val currentAccepts by rememberUpdatedState(accepts)
    val currentAlong by rememberUpdatedState(along)
    val currentFraction by rememberUpdatedState(fraction)
    val reportDragging by rememberUpdatedState(onDragging)
    val currentToleranceDp by rememberUpdatedState(touchToleranceDp)
    return pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val bounds = Size(size.width.toFloat(), size.height.toFloat())
            if (bounds.isEmpty()) return@awaitEachGesture
            val initial = currentShown()
            if (!currentAccepts(bounds, down.position, currentToleranceDp.dp.toPx(), initial)) return@awaitEachGesture
            if (claimDown) down.consume()

            var dragging = false
            var committed = false
            try {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (change.isConsumed) break
                    if (!change.pressed) {
                        if (dragging) {
                            finish()
                            committed = true
                        }
                        break
                    }
                    if (!dragging) {
                        val delta = change.position - down.position
                        if (delta.getDistance() < viewConfiguration.touchSlop) {
                            if (claimDown) change.consume()
                            continue
                        }
                        if (!currentAlong(bounds, down.position, delta)) break
                        dragging = true
                        reportDragging(true)
                    }
                    change.consume()
                    currentScrub(currentFraction(bounds, down.position, change.position, initial).coerceIn(0f, 1f))
                }
            } finally {
                if (dragging) {
                    reportDragging(false)
                    if (!committed) cancel()
                }
            }
        }
    }
}

/**
 * Neo-Editorial Brutalist interactive Vinyl Pressing Customizer Strip
 * exposing all 16 authentic pressings and 3 color modes with live mini wax swatches.
 */
@Composable
fun BounzeVinylPressingCustomizerStrip(
    context: Context,
    artwork: Any?,
    paletteColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val look by BounzeHardwareStageSettings.vinylAppearance.collectAsState()

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEB11131B))
            .border(2.dp, Color(0xFFCCFF00), RoundedCornerShape(14.dp))
            .padding(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            listOf(
                VinylColorMode.BLACK to "180G BLACK",
                VinylColorMode.ALBUM to "ALBUM COLOR",
                VinylColorMode.CUSTOM to "CUSTOM WAX",
            ).forEach { (mode, lbl) ->
                val active = look.colorMode == mode
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFFCCFF00) else Color(0xFF202433))
                        .border(1.6.dp, if (active) Color(0xFF111114) else Color(0xFF3E4559), RoundedCornerShape(8.dp))
                        .clickable { BounzeHardwareStageSettings.updateVinyl(context) { it.copy(colorMode = mode) } }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = lbl,
                        color = if (active) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            VinylFinish.entries.forEach { fin ->
                val selected = look.finish == fin
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color(0xFFCCFF00) else Color(0xFF1B1F2C))
                        .border(1.6.dp, if (selected) Color(0xFF111114) else Color(0xFF383E52), RoundedCornerShape(10.dp))
                        .clickable { BounzeHardwareStageSettings.updateVinyl(context) { it.copy(finish = fin) } }
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                ) {
                    VinylFinishSwatch(
                        appearance = look.copy(finish = fin),
                        palette = paletteColor,
                        artwork = artwork,
                        modifier = Modifier.size(34.dp).clip(CircleShape),
                    )
                    Text(
                        text = fin.label.uppercase(Locale.US),
                        color = if (selected) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Neo-Editorial Brutalist interactive Tape Deck Reel & Oxide Customizer Strip.
 */
@Composable
fun BounzeTapeDeckCustomizerStrip(
    context: Context,
    paletteColor: Color,
    modifier: Modifier = Modifier,
) {
    val tokens = LocalOrngTokens.current
    val look by BounzeHardwareStageSettings.tapeDeckAppearance.collectAsState()

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xEB11131B))
            .border(2.dp, Color(0xFFFFD84D), RoundedCornerShape(14.dp))
            .padding(10.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
        ) {
            ReelFinish.entries.forEach { fin ->
                val active = look.finish == fin
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) Color(0xFFFFD84D) else Color(0xFF1B1F2C))
                        .border(1.6.dp, if (active) Color(0xFF111114) else Color(0xFF383E52), RoundedCornerShape(10.dp))
                        .clickable { BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(finish = fin) } }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                ) {
                    ReelFinishSwatch(
                        appearance = look.copy(finish = fin),
                        palette = paletteColor,
                        modifier = Modifier.size(30.dp),
                    )
                    Text(
                        text = fin.label.uppercase(Locale.US),
                        color = if (active) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        ) {
            ReelCover.entries.forEach { cov ->
                val active = look.cover == cov
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFFCCFF00) else Color(0xFF202433))
                        .border(1.4.dp, if (active) Color(0xFF111114) else Color(0xFF3E4559), RoundedCornerShape(8.dp))
                        .clickable { BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(cover = cov) } }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "ART: ${cov.label.uppercase(Locale.US)}",
                        color = if (active) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            TapeColor.entries.forEach { tc ->
                val active = look.tape == tc
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0xFF7CD4FF) else Color(0xFF202433))
                        .border(1.4.dp, if (active) Color(0xFF111114) else Color(0xFF3E4559), RoundedCornerShape(8.dp))
                        .clickable { BounzeHardwareStageSettings.updateTapeDeck(context) { it.copy(tape = tc) } }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "TAPE: ${tc.label.uppercase(Locale.US)}",
                        color = if (active) Color(0xFF111114) else Color.White,
                        fontFamily = tokens.monoFont,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
