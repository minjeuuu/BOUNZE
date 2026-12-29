package com.example.orng.widgets

import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * High-DPI Photoreal Hardware & Samsung One UI Glass Canvas Shader Kit
 * for all 36 BOUNZE! Android Home Screen Glance Widgets.
 *
 * Replaces flat solid fills with physically plausible brushed anodized aluminum,
 * subtle specular edge rims, spun vinyl diffraction grooves, recessed optical LCD
 * glazing, and tactile One UI frosted depth layers.
 */
object BounzeWidgetPhotorealShaders {

    /**
     * Draws a Samsung One UI 7/8 style soft-depth squircle shell with multi-stop
     * ambient elevation, crisp inner specular top bevel, and subtle ambient rim.
     */
    fun drawStudioElevationCard(
        c: AndroidCanvas,
        rect: RectF,
        radius: Float,
        baseFillArgb: Int,
        borderArgb: Int,
        strokeWidthPx: Float,
        shadowOffsetPx: Float,
        accentTintArgb: Int = 0xFF38BDF8.toInt()
    ) {
        if (shadowOffsetPx > 0.5f) {
            val softShift = (shadowOffsetPx * 0.72f).coerceAtMost(8f)
            val shadowRect = RectF(
                rect.left + softShift * 0.55f,
                rect.top + softShift,
                rect.right + softShift * 0.55f,
                rect.bottom + softShift
            )
            c.drawRoundRect(
                shadowRect,
                radius,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0x42000000
                }
            )
        }

        val r = AndroidColor.red(baseFillArgb)
        val g = AndroidColor.green(baseFillArgb)
        val b = AndroidColor.blue(baseFillArgb)
        val a = AndroidColor.alpha(baseFillArgb)
        val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f

        val topFill = if (lum > 0.45f) {
            AndroidColor.argb(a, (r + 10).coerceAtMost(255), (g + 10).coerceAtMost(255), (b + 10).coerceAtMost(255))
        } else {
            AndroidColor.argb(a, (r + 14).coerceAtMost(255), (g + 16).coerceAtMost(255), (b + 20).coerceAtMost(255))
        }
        val botFill = if (lum > 0.45f) {
            AndroidColor.argb(a, (r - 12).coerceAtLeast(0), (g - 12).coerceAtLeast(0), (b - 10).coerceAtLeast(0))
        } else {
            AndroidColor.argb(a, (r - 8).coerceAtLeast(0), (g - 8).coerceAtLeast(0), (b - 6).coerceAtLeast(0))
        }

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.left,
                rect.bottom,
                intArrayOf(topFill, baseFillArgb, botFill),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(rect, radius, radius, fillPaint)

        // Ambient radial accent aura softly blooming from top-left corner
        val auraColor = (accentTintArgb and 0x00FFFFFF) or (if (lum < 0.45f) 0x24000000 else 0x16000000)
        val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.left + rect.width() * 0.18f,
                rect.top + rect.height() * 0.16f,
                rect.width().coerceAtLeast(rect.height()) * 0.85f,
                intArrayOf(auraColor, 0x00000000),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRoundRect(rect, radius, radius, auraPaint)

        // Inner top glass bevel reflection rim
        val innerRect = RectF(rect.left + 1.4f, rect.top + 1.4f, rect.right - 1.4f, rect.bottom - 1.4f)
        val rimTop = if (lum < 0.45f) 0x38FFFFFF else 0x7AFFFFFF
        val rimBot = if (lum < 0.45f) 0x0AFFFFFF else 0x16000000
        c.drawRoundRect(
            innerRect,
            (radius - 1.4f).coerceAtLeast(2f),
            (radius - 1.4f).coerceAtLeast(2f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.4f
                shader = LinearGradient(
                    innerRect.left,
                    innerRect.top,
                    innerRect.left,
                    innerRect.bottom,
                    rimTop,
                    rimBot,
                    Shader.TileMode.CLAMP
                )
            }
        )

        // Crisp outer hairline architectural frame
        if (strokeWidthPx > 0.3f) {
            c.drawRoundRect(
                rect,
                radius,
                radius,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    color = borderArgb
                    strokeWidth = strokeWidthPx
                }
            )
        }
    }

    /**
     * Draws a realistic brushed anodized aluminum metal panel with horizontal grain lines
     * and directional diagonal specular sheen (for iPod Classic, Reel-to-Reel, MiniDisc, CD).
     */
    fun drawBrushedMetalPlate(
        c: AndroidCanvas,
        rect: RectF,
        radius: Float,
        lightMetal: Int = 0xFFE6EBF2.toInt(),
        midMetal: Int = 0xFFC5CDD8.toInt(),
        darkMetal: Int = 0xFF9EA8B6.toInt()
    ) {
        c.save()
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.clipPath(clipPath)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(lightMetal, midMetal, lightMetal, darkMetal),
                floatArrayOf(0f, 0.36f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(rect, basePaint)

        // Micro-anodized horizontal hairline brush streaks
        val streakPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 0.85f
        }
        var y = rect.top + 2f
        var idx = 0
        while (y < rect.bottom) {
            streakPaint.color = if (idx % 2 == 0) 0x16FFFFFF else 0x12000000
            c.drawLine(rect.left, y, rect.right, y, streakPaint)
            y += 2.6f
            idx++
        }

        // Specular bevel sweep
        c.drawRect(
            rect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left,
                    rect.top,
                    rect.right * 0.85f,
                    rect.top + rect.height() * 0.55f,
                    intArrayOf(0x34FFFFFF, 0x00FFFFFF, 0x18000000),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.restore()
    }

    /**
     * Draws an optical vinyl / compact disc specular diffraction sweep & concentric grooves.
     */
    fun drawSpunVinylSpecular(
        c: AndroidCanvas,
        cx: Float,
        cy: Float,
        outerRadius: Float,
        innerLabelRadius: Float,
        isOpticalCd: Boolean = false
    ) {
        val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
            color = if (isOpticalCd) 0x26FFFFFF else 0x1EFFFFFF
        }
        var r = innerLabelRadius + 4f
        val step = ((outerRadius - innerLabelRadius) / 14f).coerceAtLeast(2.4f)
        while (r < outerRadius - 2f) {
            c.drawCircle(cx, cy, r, groovePaint)
            r += step
        }

        val sweepColors = if (isOpticalCd) {
            intArrayOf(
                0x00FFFFFF,
                0x4838BDF8,
                0x44F472B6,
                0x44FDE047,
                0x00FFFFFF,
                0x4034D399,
                0x44A78BFA,
                0x00FFFFFF
            )
        } else {
            intArrayOf(
                0x00FFFFFF,
                0x2CFFFFFF,
                0x00FFFFFF,
                0x00FFFFFF,
                0x26FFFFFF,
                0x00FFFFFF
            )
        }
        val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = SweepGradient(cx, cy, sweepColors, null)
        }
        c.save()
        val ringPath = Path().apply {
            addCircle(cx, cy, outerRadius, Path.Direction.CW)
            addCircle(cx, cy, innerLabelRadius, Path.Direction.CCW)
        }
        c.clipPath(ringPath)
        c.drawCircle(cx, cy, outerRadius, sweepPaint)
        c.restore()
    }

    /**
     * Draws a diagonal glass glare reflection over LCD / OLED / album windows.
     */
    fun drawOpticalGlassGlare(
        c: AndroidCanvas,
        rect: RectF,
        radius: Float,
        intensity: Float = 0.22f
    ) {
        val alphaInt = (intensity.coerceIn(0.05f, 0.45f) * 255f).toInt()
        val topWhite = (alphaInt shl 24) or 0x00FFFFFF
        c.save()
        val clip = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
        c.clipPath(clip)
        val glarePath = Path().apply {
            moveTo(rect.left, rect.top)
            lineTo(rect.left + rect.width() * 0.68f, rect.top)
            lineTo(rect.left + rect.width() * 0.28f, rect.bottom)
            lineTo(rect.left, rect.bottom)
            close()
        }
        c.drawPath(
            glarePath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.left,
                    rect.top,
                    rect.left + rect.width() * 0.5f,
                    rect.bottom,
                    topWhite,
                    0x00FFFFFF,
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.restore()
    }

    /**
     * Draws a miniature studio machined knurled rotary dial / screw head for hardware widgets.
     */
    fun drawMachinedKnob(
        c: AndroidCanvas,
        cx: Float,
        cy: Float,
        radius: Float,
        angleDeg: Float,
        indicatorArgb: Int = 0xFF38BDF8.toInt()
    ) {
        c.drawCircle(cx + 1.2f, cy + 1.8f, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55000000 })
        c.drawCircle(
            cx,
            cy,
            radius,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx - radius * 0.25f,
                    cy - radius * 0.25f,
                    radius * 1.2f,
                    intArrayOf(0xFFE2E8F0.toInt(), 0xFF64748B.toInt(), 0xFF1E293B.toInt()),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
        )
        c.drawCircle(cx, cy, radius * 0.72f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181C26.toInt() })
        val rad = Math.toRadians(angleDeg.toDouble())
        val ix = cx + cos(rad).toFloat() * radius * 0.55f
        val iy = cy + sin(rad).toFloat() * radius * 0.55f
        c.drawLine(
            cx,
            cy,
            ix,
            iy,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = indicatorArgb
                strokeWidth = min(2.4f, radius * 0.22f)
                strokeCap = Paint.Cap.ROUND
            }
        )
    }
}
