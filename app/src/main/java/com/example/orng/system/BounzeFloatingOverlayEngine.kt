package com.example.orng.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import android.util.Base64
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

/**
 * Floating System Overlay Engine (Shazam-Style Song Detector Bubble + Musixmatch-Style Floating Synced Lyrics Pill).
 *
 * Works over ANY app once the user grants Android's `SYSTEM_ALERT_WINDOW` permission:
 *  - Draggable Neo-Editorial Brutalist pill displaying the live sung lyric line or "TAP TO DETECT"
 *  - Tap bubble to launch instant acoustic landmark recognition (`BounzeAcousticSignatureGenerator`)
 *  - Long-press or tap X to dismiss cleanly with zero background battery drain
 */
object BounzeFloatingOverlayEngine {

    data class FloatingOverlayState(
        val active: Boolean = false,
        val expanded: Boolean = true,
        val showLyricsMode: Boolean = true,
        val detectingAudio: Boolean = false,
        val magneticEdgeSnap: Boolean = true,
        val opacityAlpha: Float = 0.94f,
        val fontSizeSp: Float = 13f,
        val accentHex: String = "#CCFF00",
        val currentLine: String = "BOUNZE! Ready",
        val pronunciationLine: String = "",
        val subLine: String = "Tap orb to detect song",
        val lastDetectedTitle: String = "",
        val lastDetectedArtist: String = "",
    )

    private val _state = MutableStateFlow(FloatingOverlayState())
    val state: StateFlow<FloatingOverlayState> = _state.asStateFlow()

    @Volatile
    private var windowManager: WindowManager? = null
    @Volatile
    private var rootView: View? = null
    @Volatile
    private var primaryLabel: TextView? = null
    @Volatile
    private var pronunciationLabel: TextView? = null
    @Volatile
    private var secondaryLabel: TextView? = null
    @Volatile
    private var textColumnRef: LinearLayout? = null
    @Volatile
    private var closeBtnRef: View? = null
    @Volatile
    private var orbViewRef: BounzeAcousticOrbView? = null
    @Volatile
    private var containerBgRef: GradientDrawable? = null

    private class BounzeAcousticOrbView(
        context: Context,
        private val density: Float,
        accentHex: String
    ) : View(context) {
        private var accentColor: Int = runCatching { Color.parseColor(accentHex) }.getOrDefault(Color.parseColor("#D8F568"))
        private var listening: Boolean = false
        private var pulsePhase: Float = 0f

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#1D202A")
        }
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.35f * density
            color = Color.parseColor("#38FFFFFF")
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.0f * density
            color = accentColor
        }
        private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.1f * density
            color = accentColor
        }
        private val arcRect = RectF()

        fun updateVisuals(newAccentHex: String, isListening: Boolean) {
            accentColor = runCatching { Color.parseColor(newAccentHex) }.getOrDefault(accentColor)
            listening = isListening
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = (minOf(width, height) * 0.5f - 1.5f * density).coerceAtLeast(4f)

            canvas.drawCircle(cx, cy, r, bgPaint)
            rimPaint.color = if (listening) accentColor else Color.parseColor("#36FFFFFF")
            canvas.drawCircle(cx, cy, r, rimPaint)

            if (listening) {
                pulsePhase = (pulsePhase + 0.06f) % 1f
                val pulseR = r * (0.48f + pulsePhase * 0.44f)
                arcPaint.color = accentColor
                arcPaint.alpha = ((1f - pulsePhase) * 190f).toInt().coerceIn(20, 210)
                canvas.drawCircle(cx, cy, pulseR, arcPaint)
                postInvalidateOnAnimation()
            } else {
                arcPaint.color = accentColor
                arcPaint.alpha = 155
                arcRect.set(cx - r * 0.64f, cy - r * 0.64f, cx + r * 0.64f, cy + r * 0.64f)
                canvas.drawArc(arcRect, -55f, 110f, false, arcPaint)
                canvas.drawArc(arcRect, 125f, 110f, false, arcPaint)
            }

            // Precision 3-bar acoustic crest centered in orb
            barPaint.color = accentColor
            barPaint.alpha = 245
            val step = 4.2f * density
            val hMid = if (listening) r * (0.34f + 0.14f * sin(pulsePhase * 6.283f)) else r * 0.36f
            val hSide = if (listening) r * (0.20f + 0.12f * cos(pulsePhase * 6.283f)) else r * 0.21f
            canvas.drawLine(cx - step, cy - hSide, cx - step, cy + hSide, barPaint)
            canvas.drawLine(cx, cy - hMid, cx, cy + hMid, barPaint)
            canvas.drawLine(cx + step, cy - hSide, cx + step, cy + hSide, barPaint)
        }
    }

    private class BounzeMinimalCloseView(
        context: Context,
        private val density: Float
    ) : View(context) {
        private val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#1AFFFFFF")
        }
        private val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 1.6f * density
            color = Color.parseColor("#B8C0D0")
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = (minOf(width, height) * 0.44f).coerceAtLeast(4f)
            canvas.drawCircle(cx, cy, r, circlePaint)
            val arm = r * 0.38f
            canvas.drawLine(cx - arm, cy - arm, cx + arm, cy + arm, glyphPaint)
            canvas.drawLine(cx + arm, cy - arm, cx - arm, cy + arm, glyphPaint)
        }
    }

    fun updateOverlayCustomization(
        opacityAlpha: Float = _state.value.opacityAlpha,
        fontSizeSp: Float = _state.value.fontSizeSp,
        magneticEdgeSnap: Boolean = _state.value.magneticEdgeSnap,
        accentHex: String = _state.value.accentHex,
    ) {
        val safeAlpha = opacityAlpha.coerceIn(0.45f, 1.0f)
        val safeFont = fontSizeSp.coerceIn(10f, 18f)
        _state.value = _state.value.copy(
            opacityAlpha = safeAlpha,
            fontSizeSp = safeFont,
            magneticEdgeSnap = magneticEdgeSnap,
            accentHex = accentHex,
        )
        rootView?.post {
            rootView?.alpha = safeAlpha
            primaryLabel?.textSize = safeFont
            orbViewRef?.updateVisuals(accentHex, _state.value.detectingAudio)
        }
    }

    fun toggleExpandedOrb() {
        val nextExpanded = !_state.value.expanded
        _state.value = _state.value.copy(expanded = nextExpanded)
        rootView?.post {
            textColumnRef?.visibility = if (nextExpanded) View.VISIBLE else View.GONE
            closeBtnRef?.visibility = if (nextExpanded) View.VISIBLE else View.GONE
            val d = rootView?.resources?.displayMetrics?.density ?: 3f
            val padH = ((if (nextExpanded) 10 else 5) * d).toInt()
            val padV = ((if (nextExpanded) 7 else 5) * d).toInt()
            rootView?.setPadding(padH, padV, padH, padV)
            (orbViewRef?.layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.marginEnd = if (nextExpanded) (10 * d).toInt() else 0
                orbViewRef?.layoutParams = lp
            }
            containerBgRef?.cornerRadius = (if (nextExpanded) 24f else 28f) * d
        }
    }

    fun canDrawOverlays(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(context) else true

    fun openOverlayPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun showOverlay(
        context: Context,
        onTapDetectSong: () -> Unit = {},
        onTapOpenApp: () -> Unit = {},
    ): Boolean {
        if (!canDrawOverlays(context)) {
            openOverlayPermissionSettings(context)
            return false
        }
        if (rootView != null) {
            _state.value = _state.value.copy(active = true)
            return true
        }
        val appCtx = context.applicationContext
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false

        val density = appCtx.resources.displayMetrics.density
        val expandedNow = _state.value.expanded
        val padH = ((if (expandedNow) 10 else 5) * density).toInt()
        val padV = ((if (expandedNow) 7 else 5) * density).toInt()

        val pillBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EB12141B"))
            cornerRadius = (if (expandedNow) 24f else 28f) * density
            setStroke((1.15f * density).toInt().coerceAtLeast(1), Color.parseColor("#2EFFFFFF"))
        }

        val container = LinearLayout(appCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = pillBg
            setPadding(padH, padV, padH, padV)
            elevation = 12f * density
        }

        val orbSize = (36 * density).toInt()
        val orbView = BounzeAcousticOrbView(appCtx, density, _state.value.accentHex).apply {
            layoutParams = LinearLayout.LayoutParams(orbSize, orbSize).apply {
                marginEnd = if (expandedNow) (10 * density).toInt() else 0
            }
            contentDescription = "Identify Song"
            setOnClickListener {
                _state.value = _state.value.copy(detectingAudio = true)
                updateVisuals(_state.value.accentHex, true)
                onTapDetectSong()
            }
        }

        val textCol = LinearLayout(appCtx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (expandedNow) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val mainTxt = TextView(appCtx).apply {
            text = _state.value.currentLine
            setTextColor(Color.parseColor("#F5F7FA"))
            textSize = _state.value.fontSizeSp
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            maxWidth = (206 * density).toInt()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setOnClickListener { onTapOpenApp() }
        }

        val pronTxt = TextView(appCtx).apply {
            text = _state.value.pronunciationLine
            setTextColor(Color.parseColor("#A7C7E7"))
            textSize = 10.5f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            maxWidth = (206 * density).toInt()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            visibility = if (_state.value.pronunciationLine.isNotBlank()) View.VISIBLE else View.GONE
        }

        val subTxt = TextView(appCtx).apply {
            text = _state.value.subLine.replace("Tap B!", "Tap orb")
            setTextColor(Color.parseColor("#9BA3B4"))
            textSize = 10f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            maxWidth = (206 * density).toInt()
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val closeSize = (24 * density).toInt()
        val closeBtn = BounzeMinimalCloseView(appCtx, density).apply {
            layoutParams = LinearLayout.LayoutParams(closeSize, closeSize).apply {
                marginStart = (10 * density).toInt()
            }
            visibility = if (expandedNow) View.VISIBLE else View.GONE
            contentDescription = "Hide floating bar"
            setOnClickListener { hideOverlay() }
        }

        orbView.setOnLongClickListener {
            toggleExpandedOrb()
            true
        }

        textCol.addView(mainTxt)
        textCol.addView(pronTxt)
        textCol.addView(subTxt)
        container.addView(orbView)
        container.addView(textCol)
        container.addView(closeBtn)
        container.alpha = _state.value.opacityAlpha

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (18 * density).toInt()
            y = (140 * density).toInt()
        }

        val screenW = appCtx.resources.displayMetrics.widthPixels
        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        container.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX + (event.rawX - touchX).toInt()
                    params.y = initialY + (event.rawY - touchY).toInt()
                    runCatching { wm.updateViewLayout(container, params) }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (_state.value.magneticEdgeSnap) {
                        val mid = params.x + view.width / 2
                        val margin = (12 * density).toInt()
                        params.x = if (mid < screenW / 2) margin else (screenW - view.width - margin).coerceAtLeast(margin)
                        runCatching { wm.updateViewLayout(container, params) }
                    }
                    false
                }
                else -> false
            }
        }

        return runCatching {
            wm.addView(container, params)
            windowManager = wm
            rootView = container
            primaryLabel = mainTxt
            pronunciationLabel = pronTxt
            secondaryLabel = subTxt
            textColumnRef = textCol
            closeBtnRef = closeBtn
            orbViewRef = orbView
            containerBgRef = pillBg
            _state.value = _state.value.copy(active = true)
            true
        }.getOrDefault(false)
    }

    fun updateOverlayLyrics(activeLine: String, subLine: String, pronunciationLine: String = "") {
        val cleanMain = activeLine.ifBlank { "BOUNZE! Listening" }
        val cleanPron = pronunciationLine.trim()
        val cleanSub = subLine.ifBlank { "Tap orb to identify track" }
        _state.value = _state.value.copy(
            currentLine = cleanMain,
            pronunciationLine = cleanPron,
            subLine = cleanSub,
        )
        primaryLabel?.post {
            primaryLabel?.text = cleanMain
            pronunciationLabel?.text = cleanPron
            pronunciationLabel?.visibility = if (cleanPron.isNotBlank()) View.VISIBLE else View.GONE
            secondaryLabel?.text = cleanSub
        }
    }

    fun hideOverlay() {
        val view = rootView
        val wm = windowManager
        if (view != null && wm != null) {
            runCatching { wm.removeView(view) }
        }
        rootView = null
        primaryLabel = null
        pronunciationLabel = null
        secondaryLabel = null
        textColumnRef = null
        closeBtnRef = null
        orbViewRef = null
        containerBgRef = null
        _state.value = _state.value.copy(active = false, detectingAudio = false)
    }
}

/**
 * On-Device 2048-pt Hanning FFT 4-Band Spectral Landmark Fingerprint Generator (16 kHz Mono PCM).
 * Produces compact base64 acoustic signatures suitable for rapid song identification.
 */
object BounzeAcousticSignatureGenerator {

    private const val SAMPLE_RATE = 16_000
    private const val FFT_SIZE = 2048
    private const val HOP_SIZE = 256
    private const val HALF_FFT = FFT_SIZE / 2 + 1

    private val hanning = DoubleArray(FFT_SIZE) { i ->
        0.5 * (1.0 - cos(2.0 * PI * (i + 1).toDouble() / (FFT_SIZE + 1).toDouble()))
    }

    data class AcousticPeak(val frameIndex: Int, val binIndex: Int, val magnitude: Int)

    @SuppressLint("MissingPermission")
    suspend fun captureMicPcm16k(durationSec: Int = 5): ByteArray? = withContext(Dispatchers.IO) {
        val totalSamples = SAMPLE_RATE * durationSec.coerceIn(3, 12)
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuf <= 0) return@withContext null
        val rec = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, 4096),
            )
        }.getOrNull() ?: return@withContext null
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            return@withContext null
        }
        val out = ByteArrayOutputStream(totalSamples * 2)
        val buf = ShortArray(1024)
        val bb = ByteBuffer.allocate(2048).order(ByteOrder.LITTLE_ENDIAN)
        try {
            rec.startRecording()
            var captured = 0
            while (captured < totalSamples) {
                val read = rec.read(buf, 0, minOf(buf.size, totalSamples - captured))
                if (read <= 0) break
                bb.clear()
                for (i in 0 until read) bb.putShort(buf[i])
                out.write(bb.array(), 0, read * 2)
                captured += read
            }
        } finally {
            runCatching { rec.stop() }
            runCatching { rec.release() }
        }
        out.toByteArray().takeIf { it.size >= FFT_SIZE * 2 }
    }

    /** Generates a compact CRC-protected base64 spectral landmark signature from 16 kHz 16-bit PCM. */
    fun buildSignatureFromPcm16k(pcmBytes: ByteArray): String {
        val sampleCount = pcmBytes.size / 2
        if (sampleCount < FFT_SIZE) return ""
        val pcm = ShortArray(sampleCount)
        ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(pcm)

        val bands = arrayOf(
            32 to 66,     // 250 - 520 Hz
            66 to 186,    // 520 - 1450 Hz
            186 to 448,   // 1450 - 3500 Hz
            448 to 704,   // 3500 - 5500 Hz
        )
        val peaks = mutableListOf<AcousticPeak>()
        val real = DoubleArray(FFT_SIZE)
        val imag = DoubleArray(FFT_SIZE)

        var frame = 0
        var offset = 0
        while (offset + FFT_SIZE <= sampleCount && peaks.size < 240) {
            for (i in 0 until FFT_SIZE) {
                real[i] = pcm[offset + i].toDouble() * hanning[i]
                imag[i] = 0.0
            }
            fftRadix2(real, imag)
            bands.forEach { (lo, hi) ->
                var bestBin = lo
                var bestMag = 0.0
                for (b in lo until minOf(hi, HALF_FFT)) {
                    val m = real[b] * real[b] + imag[b] * imag[b]
                    if (m > bestMag) {
                        bestMag = m
                        bestBin = b
                    }
                }
                val logMag = (ln(max(1.0, bestMag)) * 1477.3).toInt().coerceIn(0, 65535)
                if (logMag > 9000) {
                    peaks.add(AcousticPeak(frame, bestBin, logMag))
                }
            }
            offset += HOP_SIZE
            frame++
        }

        val payload = ByteArrayOutputStream()
        val hdr = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN)
        hdr.putInt(0xCAFE2580.toInt())
        hdr.putInt(0) // CRC placeholder
        hdr.putInt(sampleCount)
        hdr.putInt(peaks.size)
        payload.write(hdr.array())

        val pBuf = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
        peaks.forEach { pk ->
            pBuf.clear()
            pBuf.putShort(pk.frameIndex.coerceIn(0, 65535).toShort())
            pBuf.putShort(pk.binIndex.coerceIn(0, 65535).toShort())
            pBuf.putShort(pk.magnitude.coerceIn(0, 65535).toShort())
            payload.write(pBuf.array())
        }
        val raw = payload.toByteArray()
        val crc = CRC32().apply { update(raw, 8, raw.size - 8) }.value.toInt()
        ByteBuffer.wrap(raw, 4, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(crc)
        return "data:audio/vnd.bounze.sig;base64," + Base64.encodeToString(raw, Base64.NO_WRAP)
    }

    private fun fftRadix2(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wlenR = cos(ang)
            val wlenI = sin(ang)
            var i = 0
            while (i < n) {
                var wR = 1.0
                var wI = 0.0
                val half = len shr 1
                for (k in 0 until half) {
                    val uR = real[i + k]
                    val uI = imag[i + k]
                    val vR = real[i + k + half] * wR - imag[i + k + half] * wI
                    val vI = real[i + k + half] * wI + imag[i + k + half] * wR
                    real[i + k] = uR + vR
                    imag[i + k] = uI + vI
                    real[i + k + half] = uR - vR
                    imag[i + k + half] = uI - vI
                    val nextWR = wR * wlenR - wI * wlenI
                    wI = wR * wlenI + wI * wlenR
                    wR = nextWR
                }
                i += len
            }
            len = len shl 1
        }
    }
}
