package dev.quickqr.anupam.core.qr

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import kotlin.math.roundToInt

@Composable
fun QrCodeCanvas(
    project: QrProject,
    modifier: Modifier = Modifier,
    transparentBackground: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    QrImageLoader.init(context)

    if (!QrRenderer.shouldRenderFullCanvasElements(project)) {
        QrCodeCanvas(
            data = project.encodedData,
            settings = project.qrSettings,
            modifier = modifier,
            transparentBackground = transparentBackground
        )
        return
    }

    BoxWithConstraints(modifier = modifier) {
        val pxSize = with(density) {
            minOf(maxWidth.toPx(), maxHeight.toPx()).roundToInt().coerceAtLeast(1)
        }
        val qrElement = project.elements.filterIsInstance<CanvasElement.QrElement>().firstOrNull { it.visible }
        val qrSubSize = if (qrElement != null) {
            (minOf(qrElement.width, qrElement.height) * pxSize).roundToInt().coerceAtLeast(1)
        } else {
            pxSize
        }
        val cachedQr = remember(project.encodedData, project.qrSettings, qrSubSize) {
            runCatching {
                QrPathCache.getOrCreateComposeBundle(project.encodedData, project.qrSettings, qrSubSize, qrSubSize)
            }.getOrNull()
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val drawSize = minOf(size.width, size.height)
            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                if (!transparentBackground) {
                    QrRenderer.drawProjectCanvasBackground(nativeCanvas, project, drawSize)
                }
                val matrix = QrPathCache.getOrCreateScene(project.encodedData, project.qrSettings).first
                val sorted = project.elements.filter { it.visible }.sortedBy { it.zIndex }
                for (el in sorted) {
                    val left = el.x * drawSize
                    val top = el.y * drawSize
                    val w = el.width * drawSize
                    val h = el.height * drawSize
                    nativeCanvas.save()
                    if (el.rotation != 0f) {
                        nativeCanvas.rotate(el.rotation, left + w * 0.5f, top + h * 0.5f)
                    }
                    when (el) {
                        is CanvasElement.QrElement -> {
                            val sub = minOf(w, h).roundToInt().coerceAtLeast(1)
                            nativeCanvas.translate(left + (w - sub) * 0.5f, top + (h - sub) * 0.5f)
                            QrRenderer.renderMatrixToCanvas(
                                canvas = nativeCanvas,
                                matrix = matrix,
                                settings = project.qrSettings,
                                targetSize = sub,
                                transparentBackground = transparentBackground && project.qrSettings.frameStyle == QrFrameStyle.NONE,
                                cacheKeyData = project.encodedData
                            )
                        }
                        else -> {
                            QrRenderer.renderProjectToCanvas(
                                canvas = nativeCanvas,
                                project = project.copy(elements = listOf(el)),
                                targetSize = drawSize.roundToInt().coerceAtLeast(1),
                                transparentBackground = true
                            )
                        }
                    }
                    nativeCanvas.restore()
                }
            }
        }
    }
}

@Composable
fun QrCodeCanvas(
    data: String,
    settings: QrSettings,
    modifier: Modifier = Modifier,
    transparentBackground: Boolean = false
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    QrImageLoader.init(context)

    BoxWithConstraints(modifier = modifier) {
        val pxSize = with(density) {
            minOf(maxWidth.toPx(), maxHeight.toPx()).roundToInt().coerceAtLeast(1)
        }
        val cached = remember(data, settings, pxSize) {
            runCatching {
                QrPathCache.getOrCreateComposeBundle(data, settings, pxSize, pxSize)
            }.getOrNull()
        }
        val moduleBrush = remember(settings, cached?.second?.matrixBounds) {
            val bundle = cached?.second
            if (bundle != null && bundle.coloredModulePaths.isEmpty()) {
                QrBrushEvaluator.toComposeBrush(
                    QrBrushEvaluator.effectiveModuleBrush(settings),
                    bundle.matrixBounds,
                    pxSize
                )
            } else {
                null
            }
        }
        val eyeBrushes = remember(settings, cached?.second?.eyeBounds) {
            val bundle = cached?.second
            if (bundle != null) {
                bundle.eyeBounds.mapIndexed { idx, rect ->
                    QrBrushEvaluator.toComposeBrush(QrBrushEvaluator.effectiveEyeFrameBrush(settings, idx), rect, pxSize) to
                        QrBrushEvaluator.toComposeBrush(QrBrushEvaluator.effectiveEyeBallBrush(settings, idx), rect, pxSize)
                }
            } else {
                emptyList()
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val pair = cached ?: return@Canvas
            val scene = pair.first
            val bundle = pair.second
            val drawSize = minOf(size.width, size.height)

            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                if (!transparentBackground) {
                    QrRenderer.drawFrameBackground(nativeCanvas, settings.frameStyle, settings, drawSize)
                }
            }

            if (bundle.coloredModulePaths.isNotEmpty()) {
                for (item in bundle.coloredModulePaths) {
                    drawPath(path = item.path, color = Color(item.colorArgb))
                }
            } else if (moduleBrush != null) {
                for (path in bundle.modulePaths) {
                    drawPath(path = path, brush = moduleBrush)
                }
            }

            for (i in bundle.eyeFramePaths.indices) {
                val (frameBrush, ballBrush) = eyeBrushes[i]
                drawPath(path = bundle.eyeFramePaths[i], brush = frameBrush)
                drawPath(path = bundle.eyeBallPaths[i], brush = ballBrush)
            }

            drawIntoCanvas { canvas ->
                val nativeCanvas = canvas.nativeCanvas
                if (scene.hasCenterBadge) {
                    val androidBundle = QrPathCache.getOrCreateAndroidBundle(
                        data,
                        settings,
                        QrPathCache.getOrCreateScene(data, settings).first,
                        pxSize,
                        pxSize
                    )
                    QrRenderer.drawCenterLogoOverlay(nativeCanvas, androidBundle, scene, settings, pxSize)
                }
                if (settings.frameStyle != QrFrameStyle.NONE) {
                    QrRenderer.drawFrameForeground(nativeCanvas, settings.frameStyle, settings, drawSize)
                }
            }
        }
    }
}
