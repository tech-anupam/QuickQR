package dev.quickqr.anupam.core.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import dev.quickqr.anupam.core.model.CanvasElement
import dev.quickqr.anupam.core.model.ColorMapPattern
import dev.quickqr.anupam.core.model.QrAnimationConfig
import dev.quickqr.anupam.core.model.QrAnimationEffect
import dev.quickqr.anupam.core.model.QrBrush
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.qr.QrBrushEvaluator
import dev.quickqr.anupam.core.qr.QrEncoder
import dev.quickqr.anupam.core.qr.QrMatrix
import dev.quickqr.anupam.core.qr.QrPathCache
import dev.quickqr.anupam.core.qr.QrRenderer
import dev.quickqr.anupam.core.qr.QrSceneBuilder
import kotlin.math.hypot
import kotlin.math.roundToInt

object AnimatedQrExporter {

    fun generateFrames(
        project: QrProject,
        targetSize: Int,
        transparentBackground: Boolean = false
    ): List<Pair<Bitmap, Int>> {
        val animSize = targetSize.coerceIn(256, 768)
        val cfg = project.qrSettings.animationConfig
        val count = cfg.frameCount.coerceIn(6, 20)
        val effect = if (cfg.effect == QrAnimationEffect.NONE) {
            QrAnimationEffect.MODULE_REVEAL
        } else {
            cfg.effect
        }

        val frames = ArrayList<Pair<Bitmap, Int>>(count + 1)
        when (effect) {
            QrAnimationEffect.MODULE_REVEAL -> {
                val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(project.qrSettings)
                val fullMatrix = QrEncoder.encodeMatrix(project.encodedData, effectiveEc)
                for (f in 0 until count - 1) {
                    val progress = (f + 1).toFloat() / count.toFloat()
                    val partial = buildMaskedMatrix(fullMatrix, progress)
                    val frameBitmap = renderFrameWithCustomMatrix(project, partial, animSize, transparentBackground)
                    frames.add(frameBitmap to cfg.frameDelayMs)
                }
            }
            QrAnimationEffect.GRADIENT_SHIFT -> {
                for (f in 0 until count - 1) {
                    val phase = (f + 1).toFloat() / count.toFloat()
                    val shiftedProject = project.copy(
                        qrSettings = shiftBrushPhase(project.qrSettings, phase)
                    )
                    val bmp = QrRenderer.renderProjectToBitmap(shiftedProject, animSize, transparentBackground)
                    frames.add(bmp to cfg.frameDelayMs)
                }
            }
            QrAnimationEffect.NONE -> {}
        }

        val finalStaticBitmap = QrRenderer.renderProjectToBitmap(project, animSize, transparentBackground)
        frames.add(finalStaticBitmap to cfg.finalFrameHoldMs.coerceAtLeast(800))
        return frames
    }

    private fun renderFrameWithCustomMatrix(
        project: QrProject,
        matrix: QrMatrix,
        size: Int,
        transparentBackground: Boolean
    ): Bitmap {
        if (!QrRenderer.shouldRenderFullCanvasElements(project)) {
            return QrRenderer.renderMatrixToBitmap(
                matrix = matrix,
                settings = project.qrSettings,
                targetSize = size,
                transparentBackground = transparentBackground
            )
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val qrEl = project.elements.filterIsInstance<CanvasElement.QrElement>().firstOrNull { it.visible }
        val nonQrProject = project.copy(elements = project.elements.filterNot { it is CanvasElement.QrElement })
        QrRenderer.renderProjectToCanvas(canvas, nonQrProject, size, transparentBackground)
        if (qrEl != null) {
            val left = qrEl.x * size
            val top = qrEl.y * size
            val w = qrEl.width * size
            val h = qrEl.height * size
            val sub = minOf(w, h).roundToInt().coerceAtLeast(1)
            canvas.save()
            canvas.translate(left + (w - sub) * 0.5f, top + (h - sub) * 0.5f)
            QrRenderer.renderMatrixToCanvas(
                canvas = canvas,
                matrix = matrix,
                settings = project.qrSettings,
                targetSize = sub,
                transparentBackground = transparentBackground
            )
            canvas.restore()
        }
        return bmp
    }

    private fun buildMaskedMatrix(full: QrMatrix, progress: Float): QrMatrix {
        val s = full.size
        val center = s * 0.5f
        val maxDist = hypot(center, center).coerceAtLeast(1f)
        val cutoff = progress * maxDist * 1.05f
        val masked = BooleanArray(s * s)
        for (r in 0 until s) {
            for (c in 0 until s) {
                if (!full.get(c, r)) continue
                if (full.isFinderZone(c, r)) {
                    masked[r * s + c] = true
                } else {
                    val d = hypot(c + 0.5f - center, r + 0.5f - center)
                    if (d <= cutoff) {
                        masked[r * s + c] = true
                    }
                }
            }
        }
        return QrMatrix(s, masked, full.errorCorrection, full.version)
    }

    private fun shiftBrushPhase(settings: QrSettings, phase: Float): QrSettings {
        val shiftDeg = phase * 360f
        val currentBrush = QrBrushEvaluator.effectiveModuleBrush(settings)
        val shiftedBrush = when (currentBrush) {
            is QrBrush.Solid -> {
                QrBrush.LinearGradient(
                    colors = listOf(currentBrush.color, darkenAccent(currentBrush.color, phase)),
                    angleDegrees = shiftDeg
                )
            }
            is QrBrush.LinearGradient -> currentBrush.copy(angleDegrees = currentBrush.angleDegrees + shiftDeg)
            is QrBrush.RadialGradient -> currentBrush.copy(
                radiusRatio = (0.45f + 0.45f * kotlin.math.abs(kotlin.math.sin(phase * Math.PI)).toFloat())
            )
            is QrBrush.SweepGradient -> currentBrush.copy(startAngleDegrees = currentBrush.startAngleDegrees + shiftDeg)
            is QrBrush.PositionColorMap -> currentBrush.copy(
                seed = currentBrush.seed + (phase * 100).toInt(),
                pattern = if (currentBrush.pattern == ColorMapPattern.QUADRANT_GRID) ColorMapPattern.DIAGONAL_WAVE else currentBrush.pattern
            )
            is QrBrush.ImageFill -> currentBrush
        }
        return settings.copy(moduleBrush = shiftedBrush)
    }

    private fun darkenAccent(argb: Long, phase: Float): Long {
        val c = argb.toInt()
        val r = ((c ushr 16) and 0xFF)
        val g = ((c ushr 8) and 0xFF)
        val b = (c and 0xFF)
        val boost = (kotlin.math.sin(phase * Math.PI * 2.0) * 32.0).toInt()
        val nr = (r + boost).coerceIn(0, 140)
        val ng = (g + boost / 2).coerceIn(0, 140)
        val nb = (b + 48).coerceIn(0, 180)
        return (0xFF000000L or (nr.toLong() shl 16) or (ng.toLong() shl 8) or nb.toLong()) and 0xFFFFFFFFL
    }
}
