package dev.quickqr.anupam.core.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.google.zxing.common.BitMatrix
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

object QrRenderer {

    private val svgPathCache = ConcurrentHashMap<String, Path>()

    fun renderToBitmap(
        matrix: BitMatrix,
        settings: QrSettings,
        targetSize: Int = 1024
    ): Bitmap {
        val qrMatrix = QrMatrix.fromBitMatrix(matrix, settings.errorCorrection)
        return renderMatrixToBitmap(qrMatrix, settings, targetSize, transparentBackground = false)
    }

    fun renderMatrixToBitmap(
        matrix: QrMatrix,
        settings: QrSettings,
        targetSize: Int = 1024,
        transparentBackground: Boolean = false,
        cacheKeyData: String = ""
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderMatrixToCanvas(canvas, matrix, settings, targetSize, transparentBackground, cacheKeyData)
        return bitmap
    }

    fun renderProjectToBitmap(
        project: QrProject,
        targetSize: Int = 1024,
        transparentBackground: Boolean = false
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        renderProjectToCanvas(canvas, project, targetSize, transparentBackground)
        return bitmap
    }

    fun shouldRenderFullCanvasElements(project: QrProject): Boolean {
        if (project.elements.size > 1) return true
        if (project.canvasSettings.backgroundGradientStart != null && project.canvasSettings.backgroundGradientEnd != null) return true
        if (project.canvasSettings.backgroundColor != 0xFFFFFFFFL) return true
        val only = project.elements.firstOrNull()
        return only !is CanvasElement.QrElement || only.x != 0.05f || only.y != 0.05f || only.width != 0.9f || only.height != 0.9f
    }

    fun renderProjectToCanvas(
        canvas: Canvas,
        project: QrProject,
        targetSize: Int,
        transparentBackground: Boolean = false
    ) {
        val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(project.qrSettings)
        val matrix = QrEncoder.encodeMatrix(project.encodedData, effectiveEc)
        if (!shouldRenderFullCanvasElements(project)) {
            renderMatrixToCanvas(
                canvas = canvas,
                matrix = matrix,
                settings = project.qrSettings,
                targetSize = targetSize,
                transparentBackground = transparentBackground,
                cacheKeyData = project.encodedData
            )
            return
        }

        val sizeF = targetSize.toFloat()
        if (!transparentBackground) {
            drawProjectCanvasBackground(canvas, project, sizeF)
        }

        val sorted = project.elements.filter { it.visible }.sortedBy { it.zIndex }
        for (el in sorted) {
            val left = el.x * sizeF
            val top = el.y * sizeF
            val w = el.width * sizeF
            val h = el.height * sizeF
            canvas.save()
            if (el.rotation != 0f) {
                canvas.rotate(el.rotation, left + w * 0.5f, top + h * 0.5f)
            }
            when (el) {
                is CanvasElement.ShapeElement -> drawShapeElement(canvas, el, left, top, w, h)
                is CanvasElement.TextElement -> drawTextElement(canvas, el, left, top, w, h, sizeF)
                is CanvasElement.ImageElement -> drawImageElement(canvas, el, left, top, w, h, targetSize)
                is CanvasElement.QrElement -> {
                    val qrSize = minOf(w, h).roundToInt().coerceAtLeast(1)
                    canvas.translate(left + (w - qrSize) * 0.5f, top + (h - qrSize) * 0.5f)
                    renderMatrixToCanvas(
                        canvas = canvas,
                        matrix = matrix,
                        settings = project.qrSettings,
                        targetSize = qrSize,
                        transparentBackground = transparentBackground && project.qrSettings.frameStyle == QrFrameStyle.NONE,
                        cacheKeyData = project.encodedData
                    )
                }
            }
            canvas.restore()
        }
    }

    fun renderMatrixToCanvas(
        canvas: Canvas,
        matrix: QrMatrix,
        settings: QrSettings,
        targetSize: Int,
        transparentBackground: Boolean = false,
        cacheKeyData: String = ""
    ) {
        val sizeF = targetSize.toFloat()
        val dataKey = cacheKeyData.ifEmpty { "m:${matrix.size}:${matrix.hashCode()}" }
        val bundle = QrPathCache.getOrCreateAndroidBundle(dataKey, settings, matrix, targetSize, targetSize)

        if (!transparentBackground) {
            drawFrameBackground(canvas, settings.frameStyle, settings, sizeF)
        }

        val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        if (bundle.coloredModulePaths.isNotEmpty()) {
            for (item in bundle.coloredModulePaths) {
                modulePaint.shader = null
                modulePaint.color = item.colorArgb.toInt()
                canvas.drawPath(item.path, modulePaint)
            }
        } else {
            val moduleBrush = QrBrushEvaluator.effectiveModuleBrush(settings)
            QrBrushEvaluator.applyToAndroidPaint(modulePaint, moduleBrush, bundle.matrixBounds, targetSize)
            for (path in bundle.modulePaths) {
                canvas.drawPath(path, modulePaint)
            }
        }

        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        for (i in bundle.eyeFramePaths.indices) {
            val eyeRect = bundle.eyeBounds[i]
            val frameBrush = QrBrushEvaluator.effectiveEyeFrameBrush(settings, i)
            QrBrushEvaluator.applyToAndroidPaint(eyePaint, frameBrush, eyeRect, targetSize)
            canvas.drawPath(bundle.eyeFramePaths[i], eyePaint)

            val ballBrush = QrBrushEvaluator.effectiveEyeBallBrush(settings, i)
            QrBrushEvaluator.applyToAndroidPaint(eyePaint, ballBrush, eyeRect, targetSize)
            canvas.drawPath(bundle.eyeBallPaths[i], eyePaint)
        }

        val scene = QrPathCache.getOrCreateSceneForMatrix(QrCacheKey(dataKey, settings), matrix)
        if (scene.hasCenterBadge) {
            drawCenterLogoOverlay(canvas, bundle, scene, settings, targetSize)
        }

        if (settings.frameStyle != QrFrameStyle.NONE) {
            drawFrameForeground(canvas, settings.frameStyle, settings, sizeF)
        }
    }

    internal fun drawProjectCanvasBackground(canvas: Canvas, project: QrProject, size: Float) {
        val cs = project.canvasSettings
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val gStart = cs.backgroundGradientStart
        val gEnd = cs.backgroundGradientEnd
        if (gStart != null && gEnd != null) {
            bgPaint.shader = LinearGradient(0f, 0f, size, size, gStart.toInt(), gEnd.toInt(), Shader.TileMode.CLAMP)
        } else {
            bgPaint.color = cs.backgroundColor.toInt()
        }
        canvas.drawRect(0f, 0f, size, size, bgPaint)
    }

    private fun drawShapeElement(
        canvas: Canvas,
        el: CanvasElement.ShapeElement,
        left: Float,
        top: Float,
        w: Float,
        h: Float
    ) {
        val alphaInt = (el.opacity.coerceIn(0f, 1f) * 255).roundToInt()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.fillColor.toInt()
            alpha = alphaInt
            style = Paint.Style.FILL
        }
        val rect = RectF(left, top, left + w, top + h)
        val radius = minOf(w, h) * el.cornerRadius.coerceIn(0f, 0.5f)
        when (el.shapeType.uppercase()) {
            "CIRCLE" -> canvas.drawOval(rect, fillPaint)
            "ROUNDED_RECT" -> canvas.drawRoundRect(rect, radius, radius, fillPaint)
            else -> canvas.drawRect(rect, fillPaint)
        }
        val strokeColor = el.strokeColor
        if (strokeColor != null && el.strokeWidth > 0f) {
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor.toInt()
                alpha = alphaInt
                style = Paint.Style.STROKE
                strokeWidth = el.strokeWidth * (minOf(w, h) / 400f).coerceAtLeast(1f)
            }
            when (el.shapeType.uppercase()) {
                "CIRCLE" -> canvas.drawOval(rect, strokePaint)
                "ROUNDED_RECT" -> canvas.drawRoundRect(rect, radius, radius, strokePaint)
                else -> canvas.drawRect(rect, strokePaint)
            }
        }
    }

    private fun drawTextElement(
        canvas: Canvas,
        el: CanvasElement.TextElement,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        canvasSize: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = el.color.toInt()
            alpha = (el.opacity.coerceIn(0f, 1f) * 255).roundToInt()
            textSize = el.fontSize * (canvasSize / 512f)
            typeface = Typeface.create(
                Typeface.DEFAULT,
                if (el.fontWeight >= 600) Typeface.BOLD else Typeface.NORMAL
            )
            letterSpacing = el.letterSpacing
            textAlign = when (el.textAlign.uppercase()) {
                "LEFT" -> Paint.Align.LEFT
                "RIGHT" -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
        }
        val anchorX = when (el.textAlign.uppercase()) {
            "LEFT" -> left
            "RIGHT" -> left + w
            else -> left + w * 0.5f
        }
        val cy = top + h * 0.5f - (paint.descent() + paint.ascent()) * 0.5f
        canvas.drawText(el.text, anchorX, cy, paint)
    }

    private fun drawImageElement(
        canvas: Canvas,
        el: CanvasElement.ImageElement,
        left: Float,
        top: Float,
        w: Float,
        h: Float,
        maxDim: Int
    ) {
        val bmp = QrImageLoader.loadBitmap(el.uri, maxDim) ?: return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (el.opacity.coerceIn(0f, 1f) * 255).roundToInt()
        }
        canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), paint)
    }

    internal fun drawFrameBackground(canvas: Canvas, style: QrFrameStyle, settings: QrSettings, size: Float) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.bgColor.toInt()
            this.style = Paint.Style.FILL
        }
        val fColor = settings.frameColor.toInt()

        when (style) {
            QrFrameStyle.NONE -> canvas.drawRect(0f, 0f, size, size, bgPaint)
            QrFrameStyle.ACTION_CARD -> {
                val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fColor }
                val cardCr = size * 0.055f
                canvas.drawRoundRect(RectF(0f, 0f, size, size), cardCr, cardCr, outerPaint)
                val innerPad = size * 0.045f
                val innerRect = RectF(innerPad, innerPad, size - innerPad, size * 0.785f)
                canvas.drawRoundRect(innerRect, size * 0.036f, size * 0.036f, bgPaint)
            }
            QrFrameStyle.BOTTOM_PILL -> {
                val cr = size * 0.042f
                canvas.drawRoundRect(RectF(0f, 0f, size, size), cr, cr, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = (size * 0.008f).coerceAtLeast(2f)
                }
                val half = strokePaint.strokeWidth * 0.5f
                canvas.drawRoundRect(RectF(half, half, size - half, size - half), cr, cr, strokePaint)
            }
            QrFrameStyle.TOP_BADGE, QrFrameStyle.BALLOON_POP -> {
                val cr = size * 0.042f
                canvas.drawRoundRect(RectF(0f, 0f, size, size), cr, cr, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    alpha = 90
                    this.style = Paint.Style.STROKE
                    strokeWidth = (size * 0.006f).coerceAtLeast(1.8f)
                }
                val half = strokePaint.strokeWidth * 0.5f
                canvas.drawRoundRect(RectF(half, half, size - half, size - half), cr, cr, strokePaint)
            }
            QrFrameStyle.POLAROID -> {
                val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFD4D8E2.toInt()
                    this.style = Paint.Style.STROKE
                    strokeWidth = (size * 0.005f).coerceAtLeast(2f)
                }
                val cr = size * 0.028f
                canvas.drawRoundRect(RectF(0f, 0f, size, size), cr, cr, whitePaint)
                val half = borderPaint.strokeWidth * 0.5f
                canvas.drawRoundRect(RectF(half, half, size - half, size - half), cr, cr, borderPaint)
                val photoInset = size * 0.068f
                val photoRect = RectF(photoInset, photoInset, size - photoInset, size * 0.77f)
                canvas.drawRoundRect(photoRect, size * 0.02f, size * 0.02f, borderPaint)
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                canvas.drawRect(0f, 0f, size, size, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = (size * 0.007f).coerceAtLeast(2f)
                }
                val inset = size * 0.04f
                canvas.drawRect(inset, inset, size - inset, size - inset, strokePaint)
                val innerInset = size * 0.068f
                strokePaint.strokeWidth = (size * 0.003f).coerceAtLeast(1f)
                canvas.drawRect(innerInset, innerInset, size - innerInset, size - innerInset, strokePaint)
            }
            QrFrameStyle.MODERN_CARD -> {
                val cr = size * 0.045f
                canvas.drawRoundRect(RectF(0f, 0f, size, size), cr, cr, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = (size * 0.007f).coerceAtLeast(2f)
                }
                val half = strokePaint.strokeWidth * 0.5f
                canvas.drawRoundRect(RectF(half, half, size - half, size - half), cr, cr, strokePaint)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181822.toInt() }
                canvas.drawRoundRect(RectF(0f, 0f, size, size), size * 0.055f, size * 0.055f, phonePaint)
                val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = settings.bgColor.toInt() }
                val screenRect = RectF(size * 0.055f, size * 0.055f, size * 0.945f, size * 0.945f)
                canvas.drawRoundRect(screenRect, size * 0.04f, size * 0.04f, screenPaint)
                val notchW = size * 0.28f
                val notchH = size * 0.042f
                val notchLeft = (size - notchW) * 0.5f
                val notchTop = size * 0.075f
                canvas.drawRoundRect(RectF(notchLeft, notchTop, notchLeft + notchW, notchTop + notchH), notchH * 0.5f, notchH * 0.5f, phonePaint)
                val barW = size * 0.30f
                val barH = size * 0.012f
                val barLeft = (size - barW) * 0.5f
                val barTop = size * 0.895f
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barW, barTop + barH), barH * 0.5f, barH * 0.5f, phonePaint)
            }
        }
    }

    internal fun drawFrameForeground(canvas: Canvas, style: QrFrameStyle, settings: QrSettings, size: Float) {
        val fColor = settings.frameColor.toInt()
        val txtColor = settings.frameTextColor.toInt()
        val label = settings.frameLabel.ifBlank { "SCAN ME" }

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fColor
            this.style = Paint.Style.FILL
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = txtColor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        when (style) {
            QrFrameStyle.ACTION_CARD -> {
                val barTop = size * 0.785f
                val barCenterY = (barTop + size) * 0.5f
                drawFittedLabel(canvas, label, size * 0.5f, barCenterY, size * 0.072f, size * 0.84f, textPaint)
            }
            QrFrameStyle.BOTTOM_PILL -> {
                val pillH = size * 0.115f
                val pillW = size * 0.76f
                val pillTop = size * 0.835f
                val pillLeft = (size - pillW) * 0.5f
                val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)
                canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, framePaint)
                drawFittedLabel(canvas, label, pillRect.centerX(), pillRect.centerY(), pillH * 0.48f, pillW * 0.84f, textPaint)
            }
            QrFrameStyle.TOP_BADGE -> {
                val badgeH = size * 0.115f
                val badgeW = size * 0.76f
                val badgeLeft = (size - badgeW) * 0.5f
                val badgeTop = size * 0.045f
                val badgeRect = RectF(badgeLeft, badgeTop, badgeLeft + badgeW, badgeTop + badgeH)
                canvas.drawRoundRect(badgeRect, size * 0.025f, size * 0.025f, framePaint)
                drawFittedLabel(canvas, label, badgeRect.centerX(), badgeRect.centerY(), badgeH * 0.48f, badgeW * 0.84f, textPaint)
            }
            QrFrameStyle.POLAROID -> {
                textPaint.color = 0xFF1A1826.toInt()
                drawFittedLabel(canvas, label, size * 0.5f, size * 0.885f, size * 0.056f, size * 0.82f, textPaint)
            }
            QrFrameStyle.MODERN_CARD -> {
                val topBarH = size * 0.125f
                val cr = size * 0.045f
                val headerRect = RectF(0f, 0f, size, topBarH)
                val headerPath = Path().apply {
                    addRoundRect(
                        headerRect,
                        floatArrayOf(cr, cr, cr, cr, 0f, 0f, 0f, 0f),
                        Path.Direction.CW
                    )
                }
                canvas.drawPath(headerPath, framePaint)
                drawFittedLabel(canvas, label, size * 0.5f, topBarH * 0.5f, topBarH * 0.48f, size * 0.84f, textPaint)
            }
            QrFrameStyle.BALLOON_POP -> {
                val bubbleH = size * 0.12f
                val bubbleW = size * 0.78f
                val bubbleLeft = (size - bubbleW) * 0.5f
                val bubbleTop = size * 0.042f
                val bubbleRect = RectF(bubbleLeft, bubbleTop, bubbleLeft + bubbleW, bubbleTop + bubbleH)
                canvas.drawRoundRect(bubbleRect, bubbleH * 0.45f, bubbleH * 0.45f, framePaint)
                val pointer = Path().apply {
                    val tailBaseY = bubbleRect.bottom - 1f
                    moveTo(size * 0.46f, tailBaseY)
                    lineTo(size * 0.54f, tailBaseY)
                    lineTo(size * 0.50f, bubbleRect.bottom + size * 0.036f)
                    close()
                }
                canvas.drawPath(pointer, framePaint)
                drawFittedLabel(canvas, label, bubbleRect.centerX(), bubbleRect.centerY(), bubbleH * 0.48f, bubbleW * 0.84f, textPaint)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                textPaint.color = settings.fgColor.toInt()
                drawFittedLabel(canvas, label, size * 0.5f, size * 0.822f, size * 0.044f, size * 0.72f, textPaint)
            }
            else -> {}
        }
    }

    private fun drawFittedLabel(
        canvas: Canvas,
        label: String,
        centerX: Float,
        centerY: Float,
        preferredSize: Float,
        maxWidth: Float,
        paint: Paint
    ) {
        paint.textSize = preferredSize
        val w = paint.measureText(label)
        if (w > maxWidth && w > 0f) {
            paint.textSize = preferredSize * (maxWidth / w)
        }
        val textY = centerY - ((paint.descent() + paint.ascent()) * 0.5f)
        canvas.drawText(label, centerX, textY, paint)
    }

    internal fun drawCenterLogoOverlay(
        canvas: Canvas,
        bundle: AndroidPathBundle,
        scene: QrScene,
        settings: QrSettings,
        targetSize: Int
    ) {
        val radius = scene.centerCutoutRadiusModules * bundle.moduleSize
        val cx = bundle.matrixBounds.centerX
        val cy = bundle.matrixBounds.centerY
        val platePath = bundle.logoPlatePath ?: return
        val plateColor = (settings.logoBackgroundColor ?: settings.centerIconBgColor).toInt()

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = plateColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(platePath, bgPaint)

        val borderColor = settings.logoPlateBorderColor ?: settings.centerIconColor
        val borderWidth = if (settings.logoPlateBorderColor != null || settings.logoPlateBorderWidth > 0f) {
            (settings.logoPlateBorderWidth.coerceAtLeast(1.5f) * (targetSize / 512f)).coerceAtLeast(1.5f)
        } else {
            (radius * 0.07f).coerceAtLeast(1.5f)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor.toInt()
            style = Paint.Style.STROKE
            strokeWidth = borderWidth
            if (settings.logoPlateBorderColor == null) alpha = 64
        }
        canvas.drawPath(platePath, borderPaint)

        val logoBmp = QrImageLoader.loadBitmap(settings.logoUri, (radius * 2.5f).roundToInt().coerceAtLeast(64))
        if (logoBmp != null) {
            val innerPad = radius * 0.16f
            val dst = RectF(cx - radius + innerPad, cy - radius + innerPad, cx + radius - innerPad, cy + radius - innerPad)
            canvas.save()
            canvas.clipPath(platePath)
            val src = Rect(0, 0, logoBmp.width, logoBmp.height)
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            canvas.drawBitmap(logoBmp, src, dst, bmpPaint)
            canvas.restore()
            return
        }

        val iconColor = settings.centerIconColor.toInt()
        val svgDef = QrSvgCatalog.find(settings.centerIcon)
        if (svgDef != null) {
            val iconBox = radius * 1.18f
            val scale = iconBox / 24f
            val ox = cx - iconBox * 0.5f
            val oy = cy - iconBox * 0.5f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = iconColor
                if (svgDef.filled) {
                    style = Paint.Style.FILL
                } else {
                    style = Paint.Style.STROKE
                    strokeWidth = 2.15f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
            }
            canvas.save()
            canvas.translate(ox, oy)
            canvas.scale(scale, scale)
            svgDef.elements.forEach { elem ->
                when (elem) {
                    is SvgPrimitive.PathCmd -> {
                        val cached = svgPathCache.getOrPut(elem.d) {
                            runCatching {
                                PathParser().parsePathString(elem.d).toPath().asAndroidPath()
                            }.getOrElse { Path() }
                        }
                        canvas.drawPath(cached, paint)
                    }
                    is SvgPrimitive.CircleCmd -> {
                        canvas.drawCircle(elem.cx, elem.cy, elem.r, paint)
                    }
                    is SvgPrimitive.RectCmd -> {
                        canvas.drawRoundRect(
                            RectF(elem.x, elem.y, elem.x + elem.w, elem.y + elem.h),
                            elem.rx,
                            elem.rx,
                            paint
                        )
                    }
                    is SvgPrimitive.LineCmd -> {
                        canvas.drawLine(elem.x1, elem.y1, elem.x2, elem.y2, paint)
                    }
                }
            }
            canvas.restore()
            return
        }

        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.32f, iconPaint)
    }
}
