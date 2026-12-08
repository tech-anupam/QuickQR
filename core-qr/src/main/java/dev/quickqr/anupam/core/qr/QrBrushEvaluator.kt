package dev.quickqr.anupam.core.qr

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import dev.quickqr.anupam.core.model.ColorMapPattern
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

object QrBrushEvaluator {

    fun effectiveModuleBrush(settings: QrSettings): QrBrush {
        settings.moduleBrush?.let { return it }
        val gStart = settings.gradientStartColor
        val gEnd = settings.gradientEndColor
        if (gStart != null && gEnd != null) {
            return QrBrush.LinearGradient(
                colors = listOf(gStart, gEnd),
                angleDegrees = if (settings.gradientAngle == 0f) 45f else settings.gradientAngle
            )
        }
        return QrBrush.Solid(settings.fgColor)
    }

    fun effectiveEyeFrameBrush(settings: QrSettings, eyeIndex: Int): QrBrush {
        val eye = when (eyeIndex) {
            0 -> settings.topLeftEye
            1 -> settings.topRightEye
            else -> settings.bottomLeftEye
        }
        eye?.frameBrush?.let { return it }
        settings.eyeFrameBrush?.let { return it }
        settings.eyeFrameColor?.let { return QrBrush.Solid(it) }
        return QrBrush.Solid(settings.fgColor)
    }

    fun effectiveEyeBallBrush(settings: QrSettings, eyeIndex: Int): QrBrush {
        val eye = when (eyeIndex) {
            0 -> settings.topLeftEye
            1 -> settings.topRightEye
            else -> settings.bottomLeftEye
        }
        eye?.ballBrush?.let { return it }
        settings.eyeBallBrush?.let { return it }
        settings.eyeBallColor?.let { return QrBrush.Solid(it) }
        return QrBrush.Solid(settings.fgColor)
    }

    fun applyToAndroidPaint(
        paint: Paint,
        brush: QrBrush,
        bounds: QrRect,
        bitmapMaxDim: Int = 1024
    ) {
        paint.shader = null
        paint.alpha = 255
        when (brush) {
            is QrBrush.Solid -> {
                paint.color = brush.color.toInt()
            }
            is QrBrush.LinearGradient -> {
                val palette = safeColors(brush.colors)
                val (sx, sy, ex, ey) = linearEndpoints(bounds, brush.angleDegrees)
                paint.shader = LinearGradient(
                    sx, sy, ex, ey,
                    palette,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            is QrBrush.RadialGradient -> {
                val palette = safeColors(brush.colors)
                val cx = bounds.left + bounds.width * brush.centerX
                val cy = bounds.top + bounds.height * brush.centerY
                val radius = (minOf(bounds.width, bounds.height) * brush.radiusRatio).coerceAtLeast(1f)
                paint.shader = RadialGradient(
                    cx, cy, radius,
                    palette,
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            is QrBrush.SweepGradient -> {
                val palette = safeSweepColors(brush.colors)
                val cx = bounds.left + bounds.width * brush.centerX
                val cy = bounds.top + bounds.height * brush.centerY
                val shader = SweepGradient(cx, cy, palette, null)
                if (brush.startAngleDegrees != 0f) {
                    val m = Matrix()
                    m.setRotate(brush.startAngleDegrees, cx, cy)
                    shader.setLocalMatrix(m)
                }
                paint.shader = shader
            }
            is QrBrush.PositionColorMap -> {
                paint.color = brush.palette.firstOrNull()?.toInt() ?: 0xFF1A1826.toInt()
            }
            is QrBrush.ImageFill -> {
                val bmp = QrImageLoader.loadBitmap(brush.imageUri, bitmapMaxDim)
                if (bmp != null) {
                    val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    val m = Matrix()
                    val scaleX = bounds.width / bmp.width.coerceAtLeast(1)
                    val scaleY = bounds.height / bmp.height.coerceAtLeast(1)
                    val scale = maxOf(scaleX, scaleY)
                    val dx = bounds.centerX - bmp.width * scale * 0.5f
                    val dy = bounds.centerY - bmp.height * scale * 0.5f
                    m.setScale(scale, scale)
                    m.postTranslate(dx, dy)
                    shader.setLocalMatrix(m)
                    paint.shader = shader
                    paint.alpha = (brush.alpha.coerceIn(0.2f, 1f) * 255).roundToInt()
                } else {
                    paint.color = brush.fallbackColor.toInt()
                }
            }
        }
    }

    fun toComposeBrush(
        brush: QrBrush,
        bounds: QrRect,
        bitmapMaxDim: Int = 768
    ): Brush {
        return when (brush) {
            is QrBrush.Solid -> SolidColor(Color(brush.color))
            is QrBrush.LinearGradient -> {
                val colors = safeComposeColors(brush.colors)
                val (sx, sy, ex, ey) = linearEndpoints(bounds, brush.angleDegrees)
                Brush.linearGradient(colors = colors, start = Offset(sx, sy), end = Offset(ex, ey))
            }
            is QrBrush.RadialGradient -> {
                val colors = safeComposeColors(brush.colors)
                val cx = bounds.left + bounds.width * brush.centerX
                val cy = bounds.top + bounds.height * brush.centerY
                val radius = (minOf(bounds.width, bounds.height) * brush.radiusRatio).coerceAtLeast(1f)
                Brush.radialGradient(colors = colors, center = Offset(cx, cy), radius = radius)
            }
            is QrBrush.SweepGradient -> {
                val palette = safeSweepColors(brush.colors)
                val cx = bounds.left + bounds.width * brush.centerX
                val cy = bounds.top + bounds.height * brush.centerY
                val shader = SweepGradient(cx, cy, palette, null)
                if (brush.startAngleDegrees != 0f) {
                    val m = Matrix()
                    m.setRotate(brush.startAngleDegrees, cx, cy)
                    shader.setLocalMatrix(m)
                }
                object : ShaderBrush() {
                    override fun createShader(size: Size): Shader = shader
                }
            }
            is QrBrush.PositionColorMap -> {
                SolidColor(Color(brush.palette.firstOrNull() ?: 0xFF1A1826))
            }
            is QrBrush.ImageFill -> {
                val bmp = QrImageLoader.loadBitmap(brush.imageUri, bitmapMaxDim)
                if (bmp != null) {
                    val shader = BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                    val m = Matrix()
                    val scale = maxOf(
                        bounds.width / bmp.width.coerceAtLeast(1),
                        bounds.height / bmp.height.coerceAtLeast(1)
                    )
                    val dx = bounds.centerX - bmp.width * scale * 0.5f
                    val dy = bounds.centerY - bmp.height * scale * 0.5f
                    m.setScale(scale, scale)
                    m.postTranslate(dx, dy)
                    shader.setLocalMatrix(m)
                    object : ShaderBrush() {
                        override fun createShader(size: Size): Shader = shader
                    }
                } else {
                    SolidColor(Color(brush.fallbackColor))
                }
            }
        }
    }

    fun evaluateColorAtModule(
        colorMap: QrBrush.PositionColorMap,
        col: Int,
        row: Int,
        matrixSize: Int
    ): Long {
        val palette = if (colorMap.palette.isEmpty()) listOf(0xFF1A1826L) else colorMap.palette
        if (palette.size == 1) return palette[0]
        val denom = (matrixSize - 1).coerceAtLeast(1).toFloat()
        val u = col / denom
        val v = row / denom

        val t = when (colorMap.pattern) {
            ColorMapPattern.DIAGONAL_WAVE -> {
                ((u + v) * 0.5f + 0.12f * sin((u - v) * Math.PI * 2.0).toFloat()).coerceIn(0f, 1f)
            }
            ColorMapPattern.RADIAL_HEATMAP -> {
                val dx = u - 0.5f
                val dy = v - 0.5f
                (hypot(dx, dy) / 0.7071f).coerceIn(0f, 1f)
            }
            ColorMapPattern.QUADRANT_GRID -> {
                val qx = if (u < 0.5f) 0 else 1
                val qy = if (v < 0.5f) 0 else 1
                val idx = (qy * 2 + qx) % palette.size
                return palette[idx]
            }
            ColorMapPattern.CHECKER_SPECTRUM -> {
                val h = ((col * 73856093) xor (row * 19349663) xor (colorMap.seed * 83492791)) and 0x7FFFFFFF
                val idx = h % palette.size
                return palette[idx]
            }
        }

        val scaled = t * (palette.size - 1)
        val lo = scaled.toInt().coerceIn(0, palette.size - 1)
        val hi = (lo + 1).coerceIn(0, palette.size - 1)
        val frac = scaled - lo
        return lerpColor(palette[lo], palette[hi], frac)
    }

    fun extractColorsForGuard(brush: QrBrush): List<Color> {
        return when (brush) {
            is QrBrush.Solid -> listOf(Color(brush.color))
            is QrBrush.LinearGradient -> brush.colors.ifEmpty { listOf(0xFF1A1826L) }.map { Color(it) }
            is QrBrush.RadialGradient -> brush.colors.ifEmpty { listOf(0xFF1A1826L) }.map { Color(it) }
            is QrBrush.SweepGradient -> brush.colors.ifEmpty { listOf(0xFF1A1826L) }.map { Color(it) }
            is QrBrush.PositionColorMap -> brush.palette.ifEmpty { listOf(0xFF1A1826L) }.map { Color(it) }
            is QrBrush.ImageFill -> {
                val bmp = QrImageLoader.loadBitmap(brush.imageUri, 64)
                if (bmp != null) sampleImageExtremes(bmp) else listOf(Color(brush.fallbackColor))
            }
        }
    }

    private fun sampleImageExtremes(bmp: Bitmap): List<Color> {
        val stepX = (bmp.width / 6).coerceAtLeast(1)
        val stepY = (bmp.height / 6).coerceAtLeast(1)
        var brightest = 0xFF000000.toInt()
        var maxLum = -1f
        var darkest = 0xFFFFFFFF.toInt()
        var minLum = 2f
        for (y in 0 until bmp.height step stepY) {
            for (x in 0 until bmp.width step stepX) {
                val px = bmp.getPixel(x, y)
                val lum = Color(px).luminanceFallback()
                if (lum > maxLum) {
                    maxLum = lum
                    brightest = px
                }
                if (lum < minLum) {
                    minLum = lum
                    darkest = px
                }
            }
        }
        return listOf(Color(darkest), Color(brightest))
    }

    private fun Color.luminanceFallback(): Float {
        return 0.2126f * red + 0.7152f * green + 0.0722f * blue
    }

    private fun linearEndpoints(bounds: QrRect, angleDegrees: Float): FloatArray {
        val rad = Math.toRadians(angleDegrees.toDouble())
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        val halfW = bounds.width * 0.5f
        val halfH = bounds.height * 0.5f
        val span = (abs(dx) * halfW + abs(dy) * halfH).coerceAtLeast(1f)
        val cx = bounds.centerX
        val cy = bounds.centerY
        return floatArrayOf(
            cx - dx * span,
            cy - dy * span,
            cx + dx * span,
            cy + dy * span
        )
    }

    private fun safeColors(colors: List<Long>): IntArray {
        return when {
            colors.isEmpty() -> intArrayOf(0xFF1A1826.toInt(), 0xFF1A1826.toInt())
            colors.size == 1 -> intArrayOf(colors[0].toInt(), colors[0].toInt())
            else -> colors.map { it.toInt() }.toIntArray()
        }
    }

    private fun safeSweepColors(colors: List<Long>): IntArray {
        return when {
            colors.isEmpty() -> intArrayOf(0xFF1A1826.toInt(), 0xFF1A1826.toInt())
            colors.size == 1 -> intArrayOf(colors[0].toInt(), colors[0].toInt())
            else -> (colors + colors.first()).map { it.toInt() }.toIntArray()
        }
    }

    private fun safeComposeColors(colors: List<Long>): List<Color> {
        return when {
            colors.isEmpty() -> listOf(Color(0xFF1A1826), Color(0xFF1A1826))
            colors.size == 1 -> listOf(Color(colors[0]), Color(colors[0]))
            else -> colors.map { Color(it) }
        }
    }

    private fun lerpColor(a: Long, b: Long, t: Float): Long {
        val ct = t.coerceIn(0f, 1f)
        val ca = a.toInt()
        val cb = b.toInt()
        val aa = ((ca ushr 24) and 0xFF)
        val ar = ((ca ushr 16) and 0xFF)
        val ag = ((ca ushr 8) and 0xFF)
        val ab = (ca and 0xFF)
        val ba = ((cb ushr 24) and 0xFF)
        val br = ((cb ushr 16) and 0xFF)
        val bg = ((cb ushr 8) and 0xFF)
        val bb = (cb and 0xFF)
        val oa = (aa + (ba - aa) * ct).roundToInt().coerceIn(0, 255)
        val or = (ar + (br - ar) * ct).roundToInt().coerceIn(0, 255)
        val og = (ag + (bg - ag) * ct).roundToInt().coerceIn(0, 255)
        val ob = (ab + (bb - ab) * ct).roundToInt().coerceIn(0, 255)
        return ((oa.toLong() shl 24) or (or.toLong() shl 16) or (og.toLong() shl 8) or ob.toLong()) and 0xFFFFFFFFL
    }
}
