package dev.quickqr.anupam.core.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.qr.QrBrushEvaluator
import dev.quickqr.anupam.core.qr.QrImageLoader
import dev.quickqr.anupam.core.qr.QrPathCache
import dev.quickqr.anupam.core.qr.QrPathSink
import dev.quickqr.anupam.core.qr.QrRect
import dev.quickqr.anupam.core.qr.QrRenderer
import dev.quickqr.anupam.core.qr.QrSceneBuilder
import dev.quickqr.anupam.core.qr.QrSvgCatalog
import dev.quickqr.anupam.core.qr.SvgPrimitive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ExportOptions(
    val format: ExportFormat = ExportFormat.PNG,
    val size: Int = 1024,
    val quality: Int = 95,
    val transparentBackground: Boolean = false,
    val padding: Int = 0
)

object ExportEngine {

    suspend fun export(
        context: Context,
        project: QrProject,
        options: ExportOptions
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            QrImageLoader.init(context)
            when (options.format) {
                ExportFormat.PNG, ExportFormat.JPG, ExportFormat.WEBP -> exportBitmap(context, project, options)
                ExportFormat.SVG -> exportSvg(context, project, options)
                ExportFormat.PDF -> exportPdf(context, project, options)
                ExportFormat.GIF -> exportGif(context, project, options)
                ExportFormat.ANIMATED_WEBP -> exportAnimatedWebp(context, project, options)
            }
        }
    }

    private fun exportBitmap(context: Context, project: QrProject, options: ExportOptions): File {
        val size = options.size
        val transparent = options.transparentBackground && options.format != ExportFormat.JPG
        val qrBitmap = QrRenderer.renderProjectToBitmap(
            project = project,
            targetSize = size,
            transparentBackground = transparent
        )
        val outBitmap = if (options.padding > 0) {
            val paddedSize = size + options.padding * 2
            Bitmap.createBitmap(paddedSize, paddedSize, Bitmap.Config.ARGB_8888).apply {
                val c = Canvas(this)
                if (!transparent) {
                    c.drawColor(project.canvasSettings.backgroundColor.toInt())
                }
                c.drawBitmap(qrBitmap, options.padding.toFloat(), options.padding.toFloat(), null)
            }
        } else {
            qrBitmap
        }

        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.${options.format.extension}")
        FileOutputStream(file).use { out ->
            val compressFormat = when (options.format) {
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
                ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                else -> Bitmap.CompressFormat.PNG
            }
            outBitmap.compress(compressFormat, options.quality, out)
        }
        return file
    }

    private fun exportGif(context: Context, project: QrProject, options: ExportOptions): File {
        val frames = AnimatedQrExporter.generateFrames(project, options.size, transparentBackground = false)
        val file = File(context.cacheDir, "quickqr_anim_${System.currentTimeMillis()}.gif")
        FileOutputStream(file).use { out ->
            GifEncoder.encode(frames, out)
        }
        return file
    }

    private fun exportAnimatedWebp(context: Context, project: QrProject, options: ExportOptions): File {
        val transparent = options.transparentBackground
        val frames = AnimatedQrExporter.generateFrames(project, options.size, transparentBackground = transparent)
        val file = File(context.cacheDir, "quickqr_anim_${System.currentTimeMillis()}.webp")
        FileOutputStream(file).use { out ->
            AnimatedWebpEncoder.encode(frames, out, options.quality)
        }
        return file
    }

    fun buildSvgDocument(project: QrProject, options: ExportOptions): String {
        val size = options.size
        val pad = options.padding.coerceAtLeast(0).toFloat()
        val totalSize = size + pad * 2f
        val defs = StringBuilder()
        val body = StringBuilder(4096)

        val renderElements = QrRenderer.shouldRenderFullCanvasElements(project)
        if (!renderElements) {
            if (!options.transparentBackground && pad > 0f) {
                val bgHex = colorToHex(Color(project.qrSettings.bgColor))
                body.append("""<rect width="${fmt(totalSize)}" height="${fmt(totalSize)}" fill="$bgHex"/>""")
            }
            appendSvgQrBlock(
                defs = defs,
                body = body,
                data = project.encodedData,
                settings = project.qrSettings,
                originX = pad,
                originY = pad,
                size = size.toFloat(),
                transparentBackground = options.transparentBackground,
                idPrefix = "main"
            )
        } else {
            if (!options.transparentBackground) {
                val cs = project.canvasSettings
                val gStart = cs.backgroundGradientStart
                val gEnd = cs.backgroundGradientEnd
                if (gStart != null && gEnd != null) {
                    defs.append("""<linearGradient id="canvasBgGrad" x1="0%" y1="0%" x2="100%" y2="100%">""")
                    defs.append("""<stop offset="0%" stop-color="${colorToHex(Color(gStart))}"/>""")
                    defs.append("""<stop offset="100%" stop-color="${colorToHex(Color(gEnd))}"/>""")
                    defs.append("</linearGradient>")
                    body.append("""<rect width="${fmt(totalSize)}" height="${fmt(totalSize)}" fill="url(#canvasBgGrad)"/>""")
                } else {
                    body.append("""<rect width="${fmt(totalSize)}" height="${fmt(totalSize)}" fill="${colorToHex(Color(cs.backgroundColor))}"/>""")
                }
            }

            val sorted = project.elements.filter { it.visible }.sortedBy { it.zIndex }
            sorted.forEachIndexed { idx, el ->
                val left = pad + el.x * size
                val top = pad + el.y * size
                val w = el.width * size
                val h = el.height * size
                val hasTransform = el.rotation != 0f
                if (hasTransform) {
                    body.append("""<g transform="rotate(${fmt(el.rotation)} ${fmt(left + w * 0.5f)} ${fmt(top + h * 0.5f)})">""")
                }
                when (el) {
                    is CanvasElement.ShapeElement -> {
                        val fillHex = colorToHex(Color(el.fillColor))
                        val strokeAttr = if (el.strokeColor != null && el.strokeWidth > 0f) {
                            """ stroke="${colorToHex(Color(el.strokeColor!!))}" stroke-width="${fmt(el.strokeWidth * (minOf(w, h) / 400f).coerceAtLeast(1f))}""""
                        } else {
                            ""
                        }
                        val opacityAttr = if (el.opacity < 1f) """ fill-opacity="${fmt(el.opacity)}"""" else ""
                        when (el.shapeType.uppercase()) {
                            "CIRCLE" -> {
                                body.append("""<ellipse cx="${fmt(left + w * 0.5f)}" cy="${fmt(top + h * 0.5f)}" rx="${fmt(w * 0.5f)}" ry="${fmt(h * 0.5f)}" fill="$fillHex"$opacityAttr$strokeAttr/>""")
                            }
                            "ROUNDED_RECT" -> {
                                val r = minOf(w, h) * el.cornerRadius.coerceIn(0f, 0.5f)
                                body.append("""<rect x="${fmt(left)}" y="${fmt(top)}" width="${fmt(w)}" height="${fmt(h)}" rx="${fmt(r)}" fill="$fillHex"$opacityAttr$strokeAttr/>""")
                            }
                            else -> {
                                body.append("""<rect x="${fmt(left)}" y="${fmt(top)}" width="${fmt(w)}" height="${fmt(h)}" fill="$fillHex"$opacityAttr$strokeAttr/>""")
                            }
                        }
                    }
                    is CanvasElement.TextElement -> {
                        val anchor = when (el.textAlign.uppercase()) {
                            "LEFT" -> "start"
                            "RIGHT" -> "end"
                            else -> "middle"
                        }
                        val xPos = when (el.textAlign.uppercase()) {
                            "LEFT" -> left
                            "RIGHT" -> left + w
                            else -> left + w * 0.5f
                        }
                        val fontSizePx = el.fontSize * (size / 512f)
                        val yPos = top + h * 0.5f + fontSizePx * 0.35f
                        val weight = if (el.fontWeight >= 600) "bold" else "normal"
                        body.append("""<text x="${fmt(xPos)}" y="${fmt(yPos)}" fill="${colorToHex(Color(el.color))}" font-size="${fmt(fontSizePx)}" font-weight="$weight" font-family="sans-serif" text-anchor="$anchor">${escapeXml(el.text)}</text>""")
                    }
                    is CanvasElement.ImageElement -> {
                        val bmp = QrImageLoader.loadBitmap(el.uri, 512)
                        if (bmp != null) {
                            val b64 = QrImageLoader.toBase64Png(bmp, 384)
                            body.append("""<image x="${fmt(left)}" y="${fmt(top)}" width="${fmt(w)}" height="${fmt(h)}" href="data:image/png;base64,$b64" preserveAspectRatio="xMidYMid slice"/>""")
                        }
                    }
                    is CanvasElement.QrElement -> {
                        val qrSize = minOf(w, h)
                        val qx = left + (w - qrSize) * 0.5f
                        val qy = top + (h - qrSize) * 0.5f
                        appendSvgQrBlock(
                            defs = defs,
                            body = body,
                            data = project.encodedData,
                            settings = project.qrSettings,
                            originX = qx,
                            originY = qy,
                            size = qrSize,
                            transparentBackground = options.transparentBackground && project.qrSettings.frameStyle == QrFrameStyle.NONE,
                            idPrefix = "qr$idx"
                        )
                    }
                }
                if (hasTransform) {
                    body.append("</g>")
                }
            }
        }

        val sb = StringBuilder(defs.length + body.length + 256)
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="${totalSize.toInt()}" height="${totalSize.toInt()}" viewBox="0 0 ${fmt(totalSize)} ${fmt(totalSize)}">""")
        if (defs.isNotEmpty()) {
            sb.append("<defs>").append(defs).append("</defs>")
        }
        sb.append(body)
        sb.append("</svg>")
        return sb.toString()
    }

    private fun appendSvgQrBlock(
        defs: StringBuilder,
        body: StringBuilder,
        data: String,
        settings: QrSettings,
        originX: Float,
        originY: Float,
        size: Float,
        transparentBackground: Boolean,
        idPrefix: String
    ) {
        val scene = QrPathCache.getOrCreateScene(data, settings).second
        val qrRectLocal = QrSceneBuilder.calculateQrRect(settings.frameStyle, size)
        val qrRect = QrRect(
            originX + qrRectLocal.left,
            originY + qrRectLocal.top,
            originX + qrRectLocal.right,
            originY + qrRectLocal.bottom
        )
        val moduleSize = minOf(qrRect.width, qrRect.height) / scene.totalModuleSpan
        val matrixPx = scene.matrixSize * moduleSize
        val matOriginX = qrRect.centerX - matrixPx * 0.5f
        val matOriginY = qrRect.centerY - matrixPx * 0.5f
        val matrixBounds = QrRect(matOriginX, matOriginY, matOriginX + matrixPx, matOriginY + matrixPx)

        val bgHex = colorToHex(Color(settings.bgColor))
        if (!transparentBackground) {
            appendSvgFrameBackground(body, settings, size, originX, originY, bgHex)
        }

        if (scene.coloredModulePaths.isNotEmpty()) {
            for (item in scene.coloredModulePaths) {
                val d = item.path.toSvgPathData(moduleSize, matOriginX, matOriginY)
                if (d.isNotEmpty()) {
                    val fillRule = if (item.path.evenOdd) """ fill-rule="evenodd"""" else ""
                    body.append("""<path d="$d" fill="${colorToHex(Color(item.colorArgb))}"$fillRule/>""")
                }
            }
        } else {
            val moduleBrush = QrBrushEvaluator.effectiveModuleBrush(settings)
            val moduleFill = resolveSvgBrush(defs, "${idPrefix}_mod", moduleBrush, matrixBounds)
            for (pathData in scene.modulePaths) {
                val d = pathData.toSvgPathData(moduleSize, matOriginX, matOriginY)
                if (d.isNotEmpty()) {
                    val fillRule = if (pathData.evenOdd) """ fill-rule="evenodd"""" else ""
                    body.append("""<path d="$d" fill="$moduleFill"$fillRule/>""")
                }
            }
        }

        scene.eyeSpecs.forEachIndexed { idx, eye ->
            val eyeRect = QrRect(
                matOriginX + eye.outerBounds.left * moduleSize,
                matOriginY + eye.outerBounds.top * moduleSize,
                matOriginX + eye.outerBounds.right * moduleSize,
                matOriginY + eye.outerBounds.bottom * moduleSize
            )
            val frameFill = resolveSvgBrush(
                defs,
                "${idPrefix}_ef$idx",
                QrBrushEvaluator.effectiveEyeFrameBrush(settings, idx),
                eyeRect
            )
            val ballFill = resolveSvgBrush(
                defs,
                "${idPrefix}_eb$idx",
                QrBrushEvaluator.effectiveEyeBallBrush(settings, idx),
                eyeRect
            )
            val frameD = eye.frameRingPath.toSvgPathData(moduleSize, matOriginX, matOriginY)
            if (frameD.isNotEmpty()) {
                body.append("""<path d="$frameD" fill="$frameFill" fill-rule="evenodd"/>""")
            }
            val ballD = eye.ballPath.toSvgPathData(moduleSize, matOriginX, matOriginY)
            if (ballD.isNotEmpty()) {
                body.append("""<path d="$ballD" fill="$ballFill"/>""")
            }
        }

        if (scene.hasCenterBadge) {
            val radius = scene.centerCutoutRadiusModules * moduleSize
            val plateD = scene.logoPlatePath?.toSvgPathData(moduleSize, matOriginX, matOriginY)
            if (!plateD.isNullOrEmpty()) {
                val plateHex = colorToHex(Color(settings.logoBackgroundColor ?: settings.centerIconBgColor))
                val borderHex = colorToHex(Color(settings.logoPlateBorderColor ?: settings.centerIconColor))
                val sw = if (settings.logoPlateBorderColor != null || settings.logoPlateBorderWidth > 0f) {
                    (settings.logoPlateBorderWidth.coerceAtLeast(1.5f) * (size / 512f)).coerceAtLeast(1.5f)
                } else {
                    (radius * 0.07f).coerceAtLeast(1.5f)
                }
                val opAttr = if (settings.logoPlateBorderColor == null) """ stroke-opacity="0.25"""" else ""
                body.append("""<path d="$plateD" fill="$plateHex" stroke="$borderHex"$opAttr stroke-width="${fmt(sw)}"/>""")
                val logoBmp = QrImageLoader.loadBitmap(settings.logoUri, 256)
                if (logoBmp != null) {
                    val clipId = "${idPrefix}_logo_clip"
                    defs.append("""<clipPath id="$clipId"><path d="$plateD"/></clipPath>""")
                    val padPx = radius * 0.16f
                    val lx = matrixBounds.centerX - radius + padPx
                    val ly = matrixBounds.centerY - radius + padPx
                    val lw = (radius - padPx) * 2f
                    val b64 = QrImageLoader.toBase64Png(logoBmp, 256)
                    body.append("""<image x="${fmt(lx)}" y="${fmt(ly)}" width="${fmt(lw)}" height="${fmt(lw)}" clip-path="url(#$clipId)" href="data:image/png;base64,$b64" preserveAspectRatio="xMidYMid meet"/>""")
                } else {
                    appendSvgCenterVectorIcon(body, matrixBounds.centerX, matrixBounds.centerY, settings, radius)
                }
            }
        }

        if (settings.frameStyle != QrFrameStyle.NONE) {
            appendSvgFrameForeground(body, settings, size, originX, originY)
        }
    }

    private fun resolveSvgBrush(
        defs: StringBuilder,
        id: String,
        brush: QrBrush,
        bounds: QrRect
    ): String {
        return when (brush) {
            is QrBrush.Solid -> colorToHex(Color(brush.color))
            is QrBrush.LinearGradient -> {
                val colors = brush.colors.ifEmpty { listOf(0xFF1A1826L) }
                val rad = Math.toRadians(brush.angleDegrees.toDouble())
                val dx = cos(rad).toFloat()
                val dy = sin(rad).toFloat()
                val span = (abs(dx) * bounds.width * 0.5f + abs(dy) * bounds.height * 0.5f).coerceAtLeast(1f)
                val x1 = bounds.centerX - dx * span
                val y1 = bounds.centerY - dy * span
                val x2 = bounds.centerX + dx * span
                val y2 = bounds.centerY + dy * span
                defs.append("""<linearGradient id="$id" gradientUnits="userSpaceOnUse" x1="${fmt(x1)}" y1="${fmt(y1)}" x2="${fmt(x2)}" y2="${fmt(y2)}">""")
                appendGradientStops(defs, colors)
                defs.append("</linearGradient>")
                "url(#$id)"
            }
            is QrBrush.RadialGradient -> {
                val colors = brush.colors.ifEmpty { listOf(0xFF1A1826L) }
                val cx = bounds.left + bounds.width * brush.centerX
                val cy = bounds.top + bounds.height * brush.centerY
                val r = (minOf(bounds.width, bounds.height) * brush.radiusRatio).coerceAtLeast(1f)
                defs.append("""<radialGradient id="$id" gradientUnits="userSpaceOnUse" cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r)}">""")
                appendGradientStops(defs, colors)
                defs.append("</radialGradient>")
                "url(#$id)"
            }
            is QrBrush.SweepGradient -> {
                val colors = brush.colors.ifEmpty { listOf(0xFF1A1826L) }
                defs.append("""<linearGradient id="$id" gradientUnits="userSpaceOnUse" x1="${fmt(bounds.left)}" y1="${fmt(bounds.top)}" x2="${fmt(bounds.right)}" y2="${fmt(bounds.bottom)}">""")
                appendGradientStops(defs, colors)
                defs.append("</linearGradient>")
                "url(#$id)"
            }
            is QrBrush.PositionColorMap -> colorToHex(Color(brush.palette.firstOrNull() ?: 0xFF1A1826L))
            is QrBrush.ImageFill -> {
                val bmp = QrImageLoader.loadBitmap(brush.imageUri, 384)
                if (bmp != null) {
                    val b64 = QrImageLoader.toBase64Png(bmp, 320)
                    defs.append("""<pattern id="$id" patternUnits="userSpaceOnUse" x="${fmt(bounds.left)}" y="${fmt(bounds.top)}" width="${fmt(bounds.width)}" height="${fmt(bounds.height)}">""")
                    defs.append("""<image width="${fmt(bounds.width)}" height="${fmt(bounds.height)}" href="data:image/png;base64,$b64" preserveAspectRatio="xMidYMid slice"/>""")
                    defs.append("</pattern>")
                    "url(#$id)"
                } else {
                    colorToHex(Color(brush.fallbackColor))
                }
            }
        }
    }

    private fun appendGradientStops(defs: StringBuilder, colors: List<Long>) {
        if (colors.size == 1) {
            defs.append("""<stop offset="0%" stop-color="${colorToHex(Color(colors[0]))}"/>""")
            defs.append("""<stop offset="100%" stop-color="${colorToHex(Color(colors[0]))}"/>""")
            return
        }
        val denom = (colors.size - 1).coerceAtLeast(1)
        colors.forEachIndexed { idx, c ->
            val pct = (idx * 100f / denom)
            defs.append("""<stop offset="${fmt(pct)}%" stop-color="${colorToHex(Color(c))}"/>""")
        }
    }

    private fun exportSvg(context: Context, project: QrProject, options: ExportOptions): File {
        val svgContent = buildSvgDocument(project, options)
        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.svg")
        file.writeText(svgContent)
        return file
    }

    private fun exportPdf(context: Context, project: QrProject, options: ExportOptions): File {
        val size = options.size
        val pad = options.padding.coerceAtLeast(0)
        val totalSize = size + pad * 2

        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(totalSize, totalSize, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        val canvas = page.canvas
        if (!options.transparentBackground && pad > 0) {
            canvas.drawColor(project.canvasSettings.backgroundColor.toInt())
        }
        canvas.save()
        canvas.translate(pad.toFloat(), pad.toFloat())
        QrRenderer.renderProjectToCanvas(
            canvas = canvas,
            project = project,
            targetSize = size,
            transparentBackground = options.transparentBackground
        )
        canvas.restore()
        pdfDoc.finishPage(page)

        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdfDoc.writeTo(it) }
        pdfDoc.close()
        return file
    }

    private fun appendSvgFrameBackground(
        sb: StringBuilder,
        settings: QrSettings,
        size: Float,
        ox: Float,
        oy: Float,
        bgHex: String
    ) {
        val fHex = colorToHex(Color(settings.frameColor))
        when (settings.frameStyle) {
            QrFrameStyle.NONE -> {
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" fill="$bgHex"/>""")
            }
            QrFrameStyle.ACTION_CARD -> {
                val cardCr = size * 0.055f
                val innerPad = size * 0.045f
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(cardCr)}" fill="$fHex"/>""")
                sb.append("""<rect x="${fmt(ox + innerPad)}" y="${fmt(oy + innerPad)}" width="${fmt(size - innerPad * 2f)}" height="${fmt(size * 0.785f - innerPad)}" rx="${fmt(size * 0.036f)}" fill="$bgHex"/>""")
            }
            QrFrameStyle.BOTTOM_PILL -> {
                val cr = size * 0.042f
                val sw = (size * 0.008f).coerceAtLeast(2f)
                val half = sw * 0.5f
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(cr)}" fill="$bgHex"/>""")
                sb.append("""<rect x="${fmt(ox + half)}" y="${fmt(oy + half)}" width="${fmt(size - sw)}" height="${fmt(size - sw)}" rx="${fmt(cr)}" fill="none" stroke="$fHex" stroke-width="${fmt(sw)}"/>""")
            }
            QrFrameStyle.MODERN_CARD -> {
                val cr = size * 0.045f
                val sw = (size * 0.007f).coerceAtLeast(2f)
                val half = sw * 0.5f
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(cr)}" fill="$bgHex"/>""")
                sb.append("""<rect x="${fmt(ox + half)}" y="${fmt(oy + half)}" width="${fmt(size - sw)}" height="${fmt(size - sw)}" rx="${fmt(cr)}" fill="none" stroke="$fHex" stroke-width="${fmt(sw)}"/>""")
            }
            QrFrameStyle.TOP_BADGE, QrFrameStyle.BALLOON_POP -> {
                val cr = size * 0.042f
                val sw = (size * 0.006f).coerceAtLeast(1.8f)
                val half = sw * 0.5f
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(cr)}" fill="$bgHex"/>""")
                sb.append("""<rect x="${fmt(ox + half)}" y="${fmt(oy + half)}" width="${fmt(size - sw)}" height="${fmt(size - sw)}" rx="${fmt(cr)}" fill="none" stroke="$fHex" stroke-opacity="0.35" stroke-width="${fmt(sw)}"/>""")
            }
            QrFrameStyle.POLAROID -> {
                val cr = size * 0.028f
                val sw = (size * 0.005f).coerceAtLeast(2f)
                val half = sw * 0.5f
                val photoInset = size * 0.068f
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(cr)}" fill="#FFFFFF"/>""")
                sb.append("""<rect x="${fmt(ox + half)}" y="${fmt(oy + half)}" width="${fmt(size - sw)}" height="${fmt(size - sw)}" rx="${fmt(cr)}" fill="none" stroke="#D4D8E2" stroke-width="${fmt(sw)}"/>""")
                sb.append("""<rect x="${fmt(ox + photoInset)}" y="${fmt(oy + photoInset)}" width="${fmt(size - photoInset * 2f)}" height="${fmt(size * 0.77f - photoInset)}" rx="${fmt(size * 0.02f)}" fill="none" stroke="#D4D8E2" stroke-width="${fmt(sw)}"/>""")
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" fill="$bgHex"/>""")
                val inset = size * 0.04f
                val innerInset = size * 0.068f
                sb.append("""<rect x="${fmt(ox + inset)}" y="${fmt(oy + inset)}" width="${fmt(size - inset * 2f)}" height="${fmt(size - inset * 2f)}" fill="none" stroke="$fHex" stroke-width="${fmt((size * 0.007f).coerceAtLeast(2f))}"/>""")
                sb.append("""<rect x="${fmt(ox + innerInset)}" y="${fmt(oy + innerInset)}" width="${fmt(size - innerInset * 2f)}" height="${fmt(size - innerInset * 2f)}" fill="none" stroke="$fHex" stroke-width="${fmt((size * 0.003f).coerceAtLeast(1f))}"/>""")
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(size)}" rx="${fmt(size * 0.055f)}" fill="#181822"/>""")
                sb.append("""<rect x="${fmt(ox + size * 0.055f)}" y="${fmt(oy + size * 0.055f)}" width="${fmt(size * 0.89f)}" height="${fmt(size * 0.89f)}" rx="${fmt(size * 0.04f)}" fill="$bgHex"/>""")
                val notchW = size * 0.28f
                val notchH = size * 0.042f
                sb.append("""<rect x="${fmt(ox + (size - notchW) * 0.5f)}" y="${fmt(oy + size * 0.075f)}" width="${fmt(notchW)}" height="${fmt(notchH)}" rx="${fmt(notchH * 0.5f)}" fill="#181822"/>""")
                val barW = size * 0.30f
                val barH = size * 0.012f
                sb.append("""<rect x="${fmt(ox + (size - barW) * 0.5f)}" y="${fmt(oy + size * 0.895f)}" width="${fmt(barW)}" height="${fmt(barH)}" rx="${fmt(barH * 0.5f)}" fill="#181822"/>""")
            }
        }
    }

    private fun appendSvgFrameForeground(
        sb: StringBuilder,
        settings: QrSettings,
        size: Float,
        ox: Float,
        oy: Float
    ) {
        val fHex = colorToHex(Color(settings.frameColor))
        val tHex = colorToHex(Color(settings.frameTextColor))
        val rawLabel = settings.frameLabel.ifBlank { "SCAN ME" }
        val label = escapeXml(rawLabel)

        when (settings.frameStyle) {
            QrFrameStyle.ACTION_CARD -> {
                val barCenterY = oy + size * 0.8925f
                val fontSize = fitSvgFontSize(rawLabel, size * 0.072f, size * 0.84f)
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(barCenterY + fontSize * 0.35f)}" fill="$tHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.BOTTOM_PILL -> {
                val pillH = size * 0.115f
                val pillW = size * 0.76f
                val pillTop = oy + size * 0.835f
                val pillLeft = ox + (size - pillW) * 0.5f
                val fontSize = fitSvgFontSize(rawLabel, pillH * 0.48f, pillW * 0.84f)
                sb.append("""<rect x="${fmt(pillLeft)}" y="${fmt(pillTop)}" width="${fmt(pillW)}" height="${fmt(pillH)}" rx="${fmt(pillH * 0.5f)}" fill="$fHex"/>""")
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(pillTop + pillH * 0.5f + fontSize * 0.35f)}" fill="$tHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.TOP_BADGE -> {
                val badgeH = size * 0.115f
                val badgeW = size * 0.76f
                val badgeLeft = ox + (size - badgeW) * 0.5f
                val badgeTop = oy + size * 0.045f
                val fontSize = fitSvgFontSize(rawLabel, badgeH * 0.48f, badgeW * 0.84f)
                sb.append("""<rect x="${fmt(badgeLeft)}" y="${fmt(badgeTop)}" width="${fmt(badgeW)}" height="${fmt(badgeH)}" rx="${fmt(size * 0.025f)}" fill="$fHex"/>""")
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(badgeTop + badgeH * 0.5f + fontSize * 0.35f)}" fill="$tHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.POLAROID -> {
                val fontSize = fitSvgFontSize(rawLabel, size * 0.056f, size * 0.82f)
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(oy + size * 0.885f + fontSize * 0.35f)}" fill="#1A1826" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.MODERN_CARD -> {
                val topBarH = size * 0.125f
                val cr = size * 0.045f
                val fontSize = fitSvgFontSize(rawLabel, topBarH * 0.48f, size * 0.84f)
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy)}" width="${fmt(size)}" height="${fmt(topBarH)}" rx="${fmt(cr)}" fill="$fHex"/>""")
                sb.append("""<rect x="${fmt(ox)}" y="${fmt(oy + topBarH - cr)}" width="${fmt(size)}" height="${fmt(cr)}" fill="$fHex"/>""")
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(oy + topBarH * 0.5f + fontSize * 0.35f)}" fill="$tHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.BALLOON_POP -> {
                val bubbleH = size * 0.12f
                val bubbleW = size * 0.78f
                val bubbleLeft = ox + (size - bubbleW) * 0.5f
                val bubbleTop = oy + size * 0.042f
                val fontSize = fitSvgFontSize(rawLabel, bubbleH * 0.48f, bubbleW * 0.84f)
                sb.append("""<rect x="${fmt(bubbleLeft)}" y="${fmt(bubbleTop)}" width="${fmt(bubbleW)}" height="${fmt(bubbleH)}" rx="${fmt(bubbleH * 0.45f)}" fill="$fHex"/>""")
                val tipY = bubbleTop + bubbleH + size * 0.036f
                sb.append("""<polygon points="${fmt(ox + size * 0.46f)},${fmt(bubbleTop + bubbleH - 1f)} ${fmt(ox + size * 0.54f)},${fmt(bubbleTop + bubbleH - 1f)} ${fmt(ox + size * 0.5f)},${fmt(tipY)}" fill="$fHex"/>""")
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(bubbleTop + bubbleH * 0.5f + fontSize * 0.35f)}" fill="$tHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                val fgHex = colorToHex(Color(settings.fgColor))
                val fontSize = fitSvgFontSize(rawLabel, size * 0.044f, size * 0.72f)
                sb.append("""<text x="${fmt(ox + size * 0.5f)}" y="${fmt(oy + size * 0.822f + fontSize * 0.35f)}" fill="$fgHex" font-size="${fmt(fontSize)}" font-weight="bold" font-family="sans-serif" text-anchor="middle">$label</text>""")
            }
            else -> {}
        }
    }

    private fun fitSvgFontSize(label: String, preferredSize: Float, maxWidth: Float): Float {
        val estWidth = label.length.coerceAtLeast(1) * preferredSize * 0.58f
        return if (estWidth > maxWidth) preferredSize * (maxWidth / estWidth) else preferredSize
    }

    private fun appendSvgCenterVectorIcon(
        sb: StringBuilder,
        cx: Float,
        cy: Float,
        settings: QrSettings,
        radius: Float
    ) {
        val iconHex = colorToHex(Color(settings.centerIconColor))
        val svgDef = QrSvgCatalog.find(settings.centerIcon)
        if (svgDef != null) {
            val iconBox = radius * 1.18f
            val scale = iconBox / 24f
            val tx = cx - iconBox * 0.5f
            val ty = cy - iconBox * 0.5f
            val styleAttr = if (svgDef.filled) {
                """fill="$iconHex" stroke="none""""
            } else {
                """fill="none" stroke="$iconHex" stroke-width="2.15" stroke-linecap="round" stroke-linejoin="round""""
            }
            sb.append("""<g transform="translate(${fmt(tx)},${fmt(ty)}) scale(${fmt(scale)})" $styleAttr>""")
            svgDef.elements.forEach { elem ->
                when (elem) {
                    is SvgPrimitive.PathCmd -> sb.append("""<path d="${elem.d}"/>""")
                    is SvgPrimitive.CircleCmd -> sb.append("""<circle cx="${fmt(elem.cx)}" cy="${fmt(elem.cy)}" r="${fmt(elem.r)}"/>""")
                    is SvgPrimitive.RectCmd -> sb.append("""<rect x="${fmt(elem.x)}" y="${fmt(elem.y)}" width="${fmt(elem.w)}" height="${fmt(elem.h)}" rx="${fmt(elem.rx)}"/>""")
                    is SvgPrimitive.LineCmd -> sb.append("""<line x1="${fmt(elem.x1)}" y1="${fmt(elem.y1)}" x2="${fmt(elem.x2)}" y2="${fmt(elem.y2)}"/>""")
                }
            }
            sb.append("</g>")
            return
        }
        sb.append("""<circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(radius * 0.32f)}" fill="$iconHex"/>""")
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)

    private fun escapeXml(input: String): String {
        return input
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun colorToHex(color: Color): String {
        val argb = color.toArgb()
        return "#%06X".format(argb and 0xFFFFFF)
    }
}
