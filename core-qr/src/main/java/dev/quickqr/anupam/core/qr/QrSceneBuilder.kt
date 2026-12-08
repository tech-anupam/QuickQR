package dev.quickqr.anupam.core.qr

import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.LogoClearZoneShape
import dev.quickqr.anupam.core.model.ModuleSizeMode
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrSettings
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin

object QrSceneBuilder {

    fun effectiveErrorCorrection(settings: QrSettings): ErrorCorrection {
        val hasCenterOverlay = !settings.logoUri.isNullOrBlank() || !settings.centerIcon.isNullOrBlank()
        return if (hasCenterOverlay && settings.autoEscalateErrorCorrection) {
            ErrorCorrection.H
        } else {
            settings.errorCorrection
        }
    }

    fun effectiveLogoSizeRatio(settings: QrSettings): Float {
        return settings.logoSizeRatio.coerceIn(0.10f, 0.28f)
    }

    fun effectiveClearZoneShape(settings: QrSettings): LogoClearZoneShape {
        return if (settings.logoClearZoneShape == LogoClearZoneShape.ROUNDED_SQUARE &&
            settings.centerBadgeShape != "ROUNDED_SQUARE"
        ) {
            when (settings.centerBadgeShape.uppercase()) {
                "CIRCLE" -> LogoClearZoneShape.CIRCLE
                "HEXAGON" -> LogoClearZoneShape.HEXAGON
                "SQUIRCLE" -> LogoClearZoneShape.SQUIRCLE
                "DIAMOND" -> LogoClearZoneShape.DIAMOND
                else -> settings.logoClearZoneShape
            }
        } else {
            settings.logoClearZoneShape
        }
    }

    fun build(matrix: QrMatrix, settings: QrSettings): QrScene {
        val matrixSize = matrix.size
        val hasCenterBadge = !settings.centerIcon.isNullOrBlank() || !settings.logoUri.isNullOrBlank()
        val clearShape = effectiveClearZoneShape(settings)
        val clampedRatio = effectiveLogoSizeRatio(settings)
        val centerModule = matrixSize * 0.5f

        val plateRadiusModules = if (hasCenterBadge) {
            (matrixSize * (clampedRatio * 0.62f)).coerceAtLeast(2.4f)
        } else {
            0f
        }
        val paddingModules = (settings.logoPadding / 12f).coerceIn(0.15f, 1.4f)
        val clearRadiusModules = if (hasCenterBadge && clearShape != LogoClearZoneShape.NONE) {
            plateRadiusModules + paddingModules
        } else {
            0f
        }

        val activeCells = BooleanArray(matrixSize * matrixSize)
        var clearedDataCount = 0
        var totalDataCount = 0

        for (row in 0 until matrixSize) {
            for (col in 0 until matrixSize) {
                if (matrix.isFinderZone(col, row)) continue
                totalDataCount++
                val inClearZone = hasCenterBadge && clearShape != LogoClearZoneShape.NONE && isInsideClearZone(
                    col + 0.5f,
                    row + 0.5f,
                    centerModule,
                    centerModule,
                    clearRadiusModules,
                    clearShape
                )
                if (inClearZone) {
                    clearedDataCount++
                    continue
                }
                if (matrix.get(col, row)) {
                    activeCells[row * matrixSize + col] = true
                }
            }
        }

        val coveredRatio = if (totalDataCount > 0) clearedDataCount.toFloat() / totalDataCount else 0f
        val effectiveBrush = QrBrushEvaluator.effectiveModuleBrush(settings)
        val isColorMap = effectiveBrush is QrBrush.PositionColorMap

        val modulePaths = ArrayList<QrPathData>()
        val coloredModulePaths = ArrayList<ColoredPathData>()

        if (settings.moduleStyle == ModuleStyle.LIQUID && settings.moduleSizeMode == ModuleSizeMode.UNIFORM) {
            val componentPaths = LiquidComponentTracer.buildComponentPaths(
                size = matrixSize,
                activeCells = activeCells,
                cornerRadiusRatio = settings.liquidCornerRadius
            )
            if (isColorMap) {
                val components = LiquidComponentTracer.extractComponents(matrixSize, activeCells)
                for (i in componentPaths.indices) {
                    val comp = components[i]
                    var sumC = 0f
                    var sumR = 0f
                    for (idx in comp) {
                        sumR += idx / matrixSize
                        sumC += idx % matrixSize
                    }
                    val avgC = (sumC / comp.size).toInt().coerceIn(0, matrixSize - 1)
                    val avgR = (sumR / comp.size).toInt().coerceIn(0, matrixSize - 1)
                    val color = QrBrushEvaluator.evaluateColorAtModule(effectiveBrush, avgC, avgR, matrixSize)
                    coloredModulePaths.add(ColoredPathData(componentPaths[i], color))
                }
            } else {
                modulePaths.addAll(componentPaths)
            }
        } else {
            val customShape = if (settings.moduleStyle == ModuleStyle.CUSTOM) {
                ModuleShapeRegistry.get(settings.customModuleShapeId)
            } else {
                null
            }

            if (isColorMap) {
                for (row in 0 until matrixSize) {
                    for (col in 0 until matrixSize) {
                        if (!activeCells[row * matrixSize + col]) continue
                        val scale = computeModuleScale(col, row, matrixSize, settings)
                        val sink = QrPathSink()
                        appendScaledModule(sink, col, row, matrixSize, scale, settings, customShape)
                        val color = QrBrushEvaluator.evaluateColorAtModule(effectiveBrush, col, row, matrixSize)
                        coloredModulePaths.add(ColoredPathData(sink.build(evenOdd = false), color))
                    }
                }
            } else {
                val batchSink = QrPathSink()
                for (row in 0 until matrixSize) {
                    for (col in 0 until matrixSize) {
                        if (!activeCells[row * matrixSize + col]) continue
                        val scale = computeModuleScale(col, row, matrixSize, settings)
                        appendScaledModule(batchSink, col, row, matrixSize, scale, settings, customShape)
                    }
                }
                modulePaths.add(batchSink.build(evenOdd = false))
            }
        }

        val eyeSpecs = listOf(0, 1, 2).map { idx ->
            val eyeCfg = when (idx) {
                0 -> settings.topLeftEye
                1 -> settings.topRightEye
                else -> settings.bottomLeftEye
            }
            val frameStyle = eyeCfg?.frameStyle ?: settings.eyeStyle
            val ballStyle = eyeCfg?.ballStyle ?: settings.eyeBallStyle
            buildEyeSpec(idx, matrixSize, frameStyle, ballStyle)
        }

        val platePath = if (hasCenterBadge) {
            buildClearZonePath(centerModule, centerModule, plateRadiusModules, clearShape)
        } else {
            null
        }

        return QrScene(
            matrixSize = matrixSize,
            quietZoneModules = settings.margin.coerceAtLeast(0).toFloat(),
            modulePaths = modulePaths,
            coloredModulePaths = coloredModulePaths,
            eyeSpecs = eyeSpecs,
            hasCenterBadge = hasCenterBadge,
            centerCutoutRadiusModules = plateRadiusModules,
            logoPlatePath = platePath,
            coveredDataModuleRatio = coveredRatio
        )
    }

    fun computeModuleScale(
        col: Int,
        row: Int,
        matrixSize: Int,
        settings: QrSettings
    ): Float {
        if (settings.moduleSizeMode == ModuleSizeMode.UNIFORM) return 1f
        val strength = settings.moduleSizeVariationStrength.coerceIn(0f, 1f)
        val minScale = 1f - 0.36f * strength
        val center = matrixSize * 0.5f
        val maxDist = (center * 1.4142135f).coerceAtLeast(1f)
        val dist = (hypot(col + 0.5f - center, row + 0.5f - center) / maxDist).coerceIn(0f, 1f)

        val raw = when (settings.moduleSizeMode) {
            ModuleSizeMode.UNIFORM -> 1f
            ModuleSizeMode.RADIAL_OUTWARD -> minScale + (1f - minScale) * dist
            ModuleSizeMode.RADIAL_INWARD -> 1f - (1f - minScale) * dist
            ModuleSizeMode.NOISE -> {
                val n = smoothValueNoise(col * 0.65f, row * 0.65f, settings.moduleSizeSeed)
                minScale + (1f - minScale) * n
            }
        }
        return raw.coerceIn(0.64f, 1f)
    }

    private fun smoothValueNoise(x: Float, y: Float, seed: Int): Float {
        val xi = kotlin.math.floor(x).toInt()
        val yi = kotlin.math.floor(y).toInt()
        val xf = x - xi
        val yf = y - yi
        val u = xf * xf * (3f - 2f * xf)
        val v = yf * yf * (3f - 2f * yf)
        val n00 = hash2d(xi, yi, seed)
        val n10 = hash2d(xi + 1, yi, seed)
        val n01 = hash2d(xi, yi + 1, seed)
        val n11 = hash2d(xi + 1, yi + 1, seed)
        val x1 = n00 + (n10 - n00) * u
        val x2 = n01 + (n11 - n01) * u
        return (x1 + (x2 - x1) * v).coerceIn(0f, 1f)
    }

    private fun hash2d(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        h = h xor (h ushr 16)
        return (h and 0xFFFF) / 65535f
    }

    private fun isInsideClearZone(
        px: Float,
        py: Float,
        cx: Float,
        cy: Float,
        radius: Float,
        shape: LogoClearZoneShape
    ): Boolean {
        val dx = abs(px - cx)
        val dy = abs(py - cy)
        return when (shape) {
            LogoClearZoneShape.NONE -> false
            LogoClearZoneShape.CIRCLE -> (dx * dx + dy * dy) <= radius * radius
            LogoClearZoneShape.ROUNDED_SQUARE -> max(dx, dy) <= radius && (
                dx <= radius * 0.65f || dy <= radius * 0.65f ||
                    hypot(dx - radius * 0.65f, dy - radius * 0.65f) <= radius * 0.35f
                )
            LogoClearZoneShape.SQUIRCLE -> {
                val nx = dx / radius
                val ny = dy / radius
                (nx * nx * nx * nx + ny * ny * ny * ny) <= 1.0f
            }
            LogoClearZoneShape.DIAMOND -> (dx + dy) <= radius * 1.15f
            LogoClearZoneShape.HEXAGON -> {
                val r = radius * 1.04f
                dx <= r * 0.866f && (0.5f * dx + 0.866f * dy) <= r * 0.866f
            }
        }
    }

    fun buildClearZonePath(
        cx: Float,
        cy: Float,
        radius: Float,
        shape: LogoClearZoneShape
    ): QrPathData {
        val sink = QrPathSink()
        val rect = QrRect(cx - radius, cy - radius, cx + radius, cy + radius)
        when (shape) {
            LogoClearZoneShape.NONE, LogoClearZoneShape.ROUNDED_SQUARE -> {
                sink.addRoundRect(rect.left, rect.top, rect.right, rect.bottom, radius * 0.35f)
            }
            LogoClearZoneShape.CIRCLE -> {
                sink.addOval(rect.left, rect.top, rect.right, rect.bottom)
            }
            LogoClearZoneShape.HEXAGON -> {
                ModuleShapeRegistry.appendPolygon(sink, cx, cy, radius, radius, 6, -Math.PI / 6.0)
            }
            LogoClearZoneShape.SQUIRCLE -> {
                ModuleShapeRegistry.appendSquircle(sink, rect)
            }
            LogoClearZoneShape.DIAMOND -> {
                sink.moveTo(cx, rect.top)
                sink.lineTo(rect.right, cy)
                sink.lineTo(cx, rect.bottom)
                sink.lineTo(rect.left, cy)
                sink.close()
            }
        }
        return sink.build(evenOdd = false)
    }

    fun calculateQrRect(style: QrFrameStyle, size: Float): QrRect {
        return when (style) {
            QrFrameStyle.NONE -> QrRect(0f, 0f, size, size)
            QrFrameStyle.ACTION_CARD -> {
                QrRect(size * 0.065f, size * 0.06f, size * 0.935f, size * 0.775f)
            }
            QrFrameStyle.BOTTOM_PILL -> {
                QrRect(size * 0.075f, size * 0.055f, size * 0.925f, size * 0.80f)
            }
            QrFrameStyle.TOP_BADGE -> {
                QrRect(size * 0.075f, size * 0.195f, size * 0.925f, size * 0.94f)
            }
            QrFrameStyle.POLAROID -> {
                QrRect(size * 0.085f, size * 0.085f, size * 0.915f, size * 0.755f)
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                QrRect(size * 0.105f, size * 0.105f, size * 0.895f, size * 0.895f)
            }
            QrFrameStyle.MODERN_CARD -> {
                QrRect(size * 0.08f, size * 0.165f, size * 0.92f, size * 0.93f)
            }
            QrFrameStyle.BALLOON_POP -> {
                QrRect(size * 0.075f, size * 0.225f, size * 0.925f, size * 0.94f)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                QrRect(size * 0.13f, size * 0.15f, size * 0.87f, size * 0.77f)
            }
        }
    }

    private fun appendScaledModule(
        sink: QrPathSink,
        col: Int,
        row: Int,
        matrixSize: Int,
        scale: Float,
        settings: QrSettings,
        customShape: CustomModuleShape?
    ) {
        val inset = (1f - scale) * 0.5f
        val left = col + inset
        val top = row + inset
        val right = left + scale
        val bottom = top + scale

        if (settings.moduleStyle == ModuleStyle.CUSTOM && customShape != null) {
            val pad = scale * 0.05f
            customShape.appendModule(
                sink,
                QrRect(left + pad, top + pad, right - pad, bottom - pad),
                col,
                row,
                matrixSize
            )
            return
        }

        appendDiscreteModule(sink, left, top, scale, settings.moduleStyle, settings.liquidCornerRadius)
    }

    private fun appendDiscreteModule(
        sink: QrPathSink,
        left: Float,
        top: Float,
        unit: Float,
        style: ModuleStyle,
        liquidRadius: Float
    ) {
        val right = left + unit
        val bottom = top + unit
        when (style) {
            ModuleStyle.SQUARE, ModuleStyle.CLASSICAL -> {
                val pad = unit * 0.04f
                sink.addRect(left + pad, top + pad, right - pad, bottom - pad)
            }
            ModuleStyle.ROUNDED -> {
                val pad = unit * 0.08f
                val cr = unit * 0.42f
                sink.addRoundRect(left + pad, top + pad, right - pad, bottom - pad, cr)
            }
            ModuleStyle.DOTS -> {
                val pad = unit * 0.14f
                sink.addOval(left + pad, top + pad, right - pad, bottom - pad)
            }
            ModuleStyle.SOFT_DOTS -> {
                val pad = unit * 0.20f
                sink.addOval(left + pad, top + pad, right - pad, bottom - pad)
            }
            ModuleStyle.DIAMOND -> {
                val pad = unit * 0.06f
                val l = left + pad
                val t = top + pad
                val r = right - pad
                val b = bottom - pad
                val cx = (l + r) * 0.5f
                val cy = (t + b) * 0.5f
                sink.moveTo(cx, t)
                sink.lineTo(r, cy)
                sink.lineTo(cx, b)
                sink.lineTo(l, cy)
                sink.close()
            }
            ModuleStyle.STAR -> {
                val pad = unit * 0.05f
                val rOuter = (unit - pad * 2f) * 0.5f
                val rInner = rOuter * 0.48f
                appendStar(sink, left + unit * 0.5f, top + unit * 0.5f, 4, rOuter, rInner)
            }
            ModuleStyle.HORIZONTAL_BARS -> {
                sink.addRoundRect(left, top + unit * 0.22f, right, bottom - unit * 0.22f, unit * 0.25f)
            }
            ModuleStyle.VERTICAL_BARS -> {
                sink.addRoundRect(left + unit * 0.22f, top, right - unit * 0.22f, bottom, unit * 0.25f)
            }
            ModuleStyle.LIQUID -> {
                val cr = unit * liquidRadius.coerceIn(0f, 0.5f)
                sink.addRoundRect(left, top, right, bottom, cr)
            }
            ModuleStyle.HEXAGON -> {
                val pad = unit * 0.04f
                val r = (unit - pad * 2f) * 0.5f
                ModuleShapeRegistry.appendPolygon(
                    sink,
                    left + unit * 0.5f,
                    top + unit * 0.5f,
                    r,
                    r,
                    6,
                    -Math.PI / 6.0
                )
            }
            ModuleStyle.CROSS -> {
                val pad = unit * 0.06f
                ModuleShapeRegistry.appendCross(
                    sink,
                    QrRect(left + pad, top + pad, right - pad, bottom - pad),
                    0.42f
                )
            }
            ModuleStyle.SQUIRCLE -> {
                val pad = unit * 0.05f
                ModuleShapeRegistry.appendSquircle(
                    sink,
                    QrRect(left + pad, top + pad, right - pad, bottom - pad)
                )
            }
            ModuleStyle.CUSTOM -> {
                val pad = unit * 0.06f
                sink.addRoundRect(left + pad, top + pad, right - pad, bottom - pad, unit * 0.30f)
            }
        }
    }

    private fun buildEyeSpec(
        index: Int,
        matrixSize: Int,
        frameStyle: EyeStyle,
        ballStyle: EyeBallStyle
    ): EyeRenderSpec {
        val ox = if (index == 1) (matrixSize - 7).toFloat() else 0f
        val oy = if (index == 2) (matrixSize - 7).toFloat() else 0f
        val outer = QrRect(ox, oy, ox + 7f, oy + 7f)
        val inner = QrRect(ox + 1f, oy + 1f, ox + 6f, oy + 6f)
        val pupil = QrRect(ox + 2f, oy + 2f, ox + 5f, oy + 5f)
        val sepX = if (index == 1) (matrixSize - 8).toFloat() else 0f
        val sepY = if (index == 2) (matrixSize - 8).toFloat() else 0f
        val separator = QrRect(sepX, sepY, sepX + 8f, sepY + 8f)

        val frameSink = QrPathSink()
        appendEyeFrame(frameSink, outer, index, frameStyle, scaleFactor = 1f)
        appendEyeFrame(frameSink, inner, index, frameStyle, scaleFactor = 0.7f)

        val ballSink = QrPathSink()
        appendEyeBall(ballSink, pupil, index, ballStyle)

        return EyeRenderSpec(
            index = index,
            outerBounds = outer,
            separatorBounds = separator,
            frameRingPath = frameSink.build(evenOdd = true),
            ballPath = ballSink.build(evenOdd = false)
        )
    }

    private fun appendEyeFrame(
        sink: QrPathSink,
        rect: QrRect,
        index: Int,
        style: EyeStyle,
        scaleFactor: Float
    ) {
        when (style) {
            EyeStyle.SQUARE -> sink.addRect(rect.left, rect.top, rect.right, rect.bottom)
            EyeStyle.ROUNDED -> {
                val r = 2.2f * scaleFactor
                sink.addRoundRect(rect.left, rect.top, rect.right, rect.bottom, r)
            }
            EyeStyle.CIRCLE -> sink.addOval(rect.left, rect.top, rect.right, rect.bottom)
            EyeStyle.LEAF -> {
                val r = 3.5f * scaleFactor
                if (index == 1 || index == 2) {
                    sink.addRoundRect(rect.left, rect.top, rect.right, rect.bottom, 0f, r, 0f, r)
                } else {
                    sink.addRoundRect(rect.left, rect.top, rect.right, rect.bottom, r, 0f, r, 0f)
                }
            }
            EyeStyle.SHIELD -> {
                val r = 3.5f * scaleFactor
                sink.addRoundRect(rect.left, rect.top, rect.right, rect.bottom, r, r, 0f, 0f)
            }
            EyeStyle.OCTAGON -> {
                val cut = rect.width * 0.28f
                sink.moveTo(rect.left + cut, rect.top)
                sink.lineTo(rect.right - cut, rect.top)
                sink.lineTo(rect.right, rect.top + cut)
                sink.lineTo(rect.right, rect.bottom - cut)
                sink.lineTo(rect.right - cut, rect.bottom)
                sink.lineTo(rect.left + cut, rect.bottom)
                sink.lineTo(rect.left, rect.bottom - cut)
                sink.lineTo(rect.left, rect.top + cut)
                sink.close()
            }
        }
    }

    private fun appendEyeBall(
        sink: QrPathSink,
        pupil: QrRect,
        index: Int,
        style: EyeBallStyle
    ) {
        when (style) {
            EyeBallStyle.SQUARE -> sink.addRect(pupil.left, pupil.top, pupil.right, pupil.bottom)
            EyeBallStyle.ROUNDED -> sink.addRoundRect(pupil.left, pupil.top, pupil.right, pupil.bottom, 0.9f)
            EyeBallStyle.CIRCLE -> sink.addOval(pupil.left, pupil.top, pupil.right, pupil.bottom)
            EyeBallStyle.DIAMOND -> {
                sink.moveTo(pupil.centerX, pupil.top)
                sink.lineTo(pupil.right, pupil.centerY)
                sink.lineTo(pupil.centerX, pupil.bottom)
                sink.lineTo(pupil.left, pupil.centerY)
                sink.close()
            }
            EyeBallStyle.LEAF -> {
                val r = 1.5f
                if (index == 1 || index == 2) {
                    sink.addRoundRect(pupil.left, pupil.top, pupil.right, pupil.bottom, 0f, r, 0f, r)
                } else {
                    sink.addRoundRect(pupil.left, pupil.top, pupil.right, pupil.bottom, r, 0f, r, 0f)
                }
            }
            EyeBallStyle.STAR -> {
                appendStar(sink, pupil.centerX, pupil.centerY, 4, pupil.width * 0.5f, pupil.width * 0.22f)
            }
            EyeBallStyle.CROSS -> {
                val w = pupil.width * 0.35f
                val r = 0.25f
                sink.addRoundRect(pupil.centerX - w * 0.5f, pupil.top, pupil.centerX + w * 0.5f, pupil.bottom, r)
                sink.addRoundRect(pupil.left, pupil.centerY - w * 0.5f, pupil.right, pupil.centerY + w * 0.5f, r)
            }
        }
    }

    fun appendStar(
        sink: QrPathSink,
        cx: Float,
        cy: Float,
        points: Int,
        outerR: Float,
        innerR: Float
    ) {
        val step = Math.PI / points
        var angle = -Math.PI / 2.0
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) sink.moveTo(x, y) else sink.lineTo(x, y)
            angle += step
        }
        sink.close()
    }
}
