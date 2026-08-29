package dev.quickqr.anupam.core.qr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.google.zxing.common.BitMatrix
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrSettings
import kotlin.math.cos
import kotlin.math.sin

object QrRenderer {

    fun renderToBitmap(
        matrix: BitMatrix,
        settings: QrSettings,
        targetSize: Int = 1024
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(targetSize, targetSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val frameStyle = settings.frameStyle
        val sizeF = targetSize.toFloat()
        val qrRect = calculateQrRect(frameStyle, sizeF)

        drawFrameBackground(canvas, frameStyle, settings, sizeF, qrRect)

        val matrixSize = matrix.width
        val moduleSize = qrRect.width() / matrixSize

        val fgArgb = settings.fgColor.toInt()
        val bgArgb = settings.bgColor.toInt()
        val eyeFrameArgb = settings.eyeFrameColor?.toInt() ?: fgArgb
        val eyeBallArgb = settings.eyeBallColor?.toInt() ?: fgArgb

        val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fgArgb
            style = Paint.Style.FILL
        }

        val gStart = settings.gradientStartColor
        val gEnd = settings.gradientEndColor
        if (gStart != null && gEnd != null) {
            modulePaint.shader = LinearGradient(
                qrRect.left, qrRect.top, qrRect.right, qrRect.bottom,
                gStart.toInt(), gEnd.toInt(), Shader.TileMode.CLAMP
            )
        }

        val hasCenterIcon = settings.centerIcon != null || settings.logoUri != null
        val centerModule = matrixSize / 2f
        val cutoutRadiusModules = (matrixSize * 0.15f).coerceAtLeast(3.2f)
        val cutoutRadiusSq = cutoutRadiusModules * cutoutRadiusModules

        val moduleRect = RectF()
        val shapePath = Path()

        for (row in 0 until matrixSize) {
            for (col in 0 until matrixSize) {
                if (!matrix.get(col, row)) continue
                if (isFinderArea(col, row, matrixSize)) continue

                if (hasCenterIcon) {
                    val mdx = (col + 0.5f) - centerModule
                    val mdy = (row + 0.5f) - centerModule
                    if ((mdx * mdx + mdy * mdy) <= cutoutRadiusSq) continue
                }

                val left = qrRect.left + col * moduleSize
                val top = qrRect.top + row * moduleSize
                val right = left + moduleSize
                val bottom = top + moduleSize

                when (settings.moduleStyle) {
                    ModuleStyle.SQUARE, ModuleStyle.CLASSICAL -> {
                        val pad = moduleSize * 0.04f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        canvas.drawRect(moduleRect, modulePaint)
                    }
                    ModuleStyle.ROUNDED -> {
                        val pad = moduleSize * 0.08f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        val cr = moduleSize * 0.42f
                        canvas.drawRoundRect(moduleRect, cr, cr, modulePaint)
                    }
                    ModuleStyle.DOTS -> {
                        val pad = moduleSize * 0.16f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        canvas.drawCircle(moduleRect.centerX(), moduleRect.centerY(), moduleRect.width() / 2f, modulePaint)
                    }
                    ModuleStyle.SOFT_DOTS -> {
                        val pad = moduleSize * 0.22f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        canvas.drawCircle(moduleRect.centerX(), moduleRect.centerY(), moduleRect.width() / 2f, modulePaint)
                    }
                    ModuleStyle.DIAMOND -> {
                        val pad = moduleSize * 0.08f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        shapePath.reset()
                        shapePath.moveTo(moduleRect.centerX(), moduleRect.top)
                        shapePath.lineTo(moduleRect.right, moduleRect.centerY())
                        shapePath.lineTo(moduleRect.centerX(), moduleRect.bottom)
                        shapePath.lineTo(moduleRect.left, moduleRect.centerY())
                        shapePath.close()
                        canvas.drawPath(shapePath, modulePaint)
                    }
                    ModuleStyle.STAR -> {
                        val pad = moduleSize * 0.06f
                        moduleRect.set(left + pad, top + pad, right - pad, bottom - pad)
                        buildStarPath(shapePath, moduleRect.centerX(), moduleRect.centerY(), 4, moduleRect.width() / 2f, moduleRect.width() * 0.24f)
                        canvas.drawPath(shapePath, modulePaint)
                    }
                    ModuleStyle.HORIZONTAL_BARS -> {
                        moduleRect.set(left, top + moduleSize * 0.22f, right, bottom - moduleSize * 0.22f)
                        canvas.drawRoundRect(moduleRect, moduleSize * 0.25f, moduleSize * 0.25f, modulePaint)
                    }
                    ModuleStyle.VERTICAL_BARS -> {
                        moduleRect.set(left + moduleSize * 0.22f, top, right - moduleSize * 0.22f, bottom)
                        canvas.drawRoundRect(moduleRect, moduleSize * 0.25f, moduleSize * 0.25f, modulePaint)
                    }
                }
            }
        }

        drawFinders(canvas, qrRect, matrixSize, moduleSize, settings.eyeStyle, settings.eyeBallStyle, eyeFrameArgb, eyeBallArgb, bgArgb)

        if (hasCenterIcon) {
            val badgeRadiusPx = (cutoutRadiusModules - 0.4f) * moduleSize
            drawCenterBadge(canvas, qrRect, settings, badgeRadiusPx)
        }

        if (frameStyle != QrFrameStyle.NONE) {
            drawFrameForeground(canvas, frameStyle, settings, sizeF, qrRect)
        }

        return bitmap
    }

    private fun calculateQrRect(style: QrFrameStyle, size: Float): RectF {
        return when (style) {
            QrFrameStyle.NONE -> {
                val pad = size * 0.04f
                RectF(pad, pad, size - pad, size - pad)
            }
            QrFrameStyle.BOTTOM_PILL -> {
                val pad = size * 0.08f
                val h = size * 0.74f
                RectF(pad, pad * 0.8f, size - pad, h)
            }
            QrFrameStyle.TOP_BADGE -> {
                val pad = size * 0.08f
                val topPad = size * 0.17f
                RectF(pad, topPad, size - pad, size - pad * 0.5f)
            }
            QrFrameStyle.POLAROID -> {
                val pad = size * 0.1f
                RectF(pad, pad, size - pad, size * 0.74f)
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                val pad = size * 0.12f
                RectF(pad, pad, size - pad, size - pad)
            }
            QrFrameStyle.MODERN_CARD -> {
                val pad = size * 0.09f
                val topPad = size * 0.13f
                RectF(pad, topPad, size - pad, size * 0.83f)
            }
            QrFrameStyle.BALLOON_POP -> {
                val pad = size * 0.09f
                RectF(pad, pad * 0.8f, size - pad, size * 0.78f)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                val padX = size * 0.15f
                val topPad = size * 0.16f
                RectF(padX, topPad, size - padX, size * 0.78f)
            }
        }
    }

    private fun drawFrameBackground(canvas: Canvas, style: QrFrameStyle, settings: QrSettings, size: Float, qrRect: RectF) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.bgColor.toInt()
            this.style = Paint.Style.FILL
        }
        val fColor = settings.frameColor.toInt()

        when (style) {
            QrFrameStyle.NONE -> {
                canvas.drawRect(0f, 0f, size, size, bgPaint)
            }
            QrFrameStyle.BOTTOM_PILL -> {
                canvas.drawRoundRect(RectF(0f, 0f, size, size), 32f, 32f, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = 6f
                }
                canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), 32f, 32f, strokePaint)
            }
            QrFrameStyle.TOP_BADGE -> {
                canvas.drawRoundRect(RectF(0f, 0f, size, size), 28f, 28f, bgPaint)
            }
            QrFrameStyle.POLAROID -> {
                val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFFDCDCE6.toInt()
                    this.style = Paint.Style.STROKE
                    strokeWidth = 4f
                }
                canvas.drawRect(0f, 0f, size, size, whitePaint)
                canvas.drawRect(2f, 2f, size - 2f, size - 2f, shadowPaint)
            }
            QrFrameStyle.ELEGANT_BORDER -> {
                canvas.drawRect(0f, 0f, size, size, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = 6f
                }
                val inset = size * 0.04f
                canvas.drawRect(inset, inset, size - inset, size - inset, strokePaint)
                val innerInset = size * 0.065f
                strokePaint.strokeWidth = 2.5f
                canvas.drawRect(innerInset, innerInset, size - innerInset, size - innerInset, strokePaint)
            }
            QrFrameStyle.MODERN_CARD -> {
                canvas.drawRoundRect(RectF(0f, 0f, size, size), 36f, 36f, bgPaint)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = fColor
                    this.style = Paint.Style.STROKE
                    strokeWidth = 6f
                }
                canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), 36f, 36f, strokePaint)
            }
            QrFrameStyle.BALLOON_POP -> {
                canvas.drawRoundRect(RectF(0f, 0f, size, size), 32f, 32f, bgPaint)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                val phonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181822.toInt() }
                canvas.drawRoundRect(RectF(0f, 0f, size, size), 52f, 52f, phonePaint)

                val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = settings.bgColor.toInt() }
                val screenRect = RectF(size * 0.06f, size * 0.06f, size * 0.94f, size * 0.94f)
                canvas.drawRoundRect(screenRect, 38f, 38f, screenPaint)

                val notchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181822.toInt() }
                val notchW = size * 0.28f
                val notchH = size * 0.045f
                val notchLeft = (size - notchW) / 2f
                val notchTop = size * 0.08f
                canvas.drawRoundRect(RectF(notchLeft, notchTop, notchLeft + notchW, notchTop + notchH), notchH / 2f, notchH / 2f, notchPaint)

                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF181822.toInt() }
                val barW = size * 0.32f
                val barH = size * 0.012f
                val barLeft = (size - barW) / 2f
                val barTop = size * 0.90f
                canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barW, barTop + barH), barH / 2f, barH / 2f, barPaint)
            }
        }
    }

    private fun drawFrameForeground(canvas: Canvas, style: QrFrameStyle, settings: QrSettings, size: Float, qrRect: RectF) {
        val fColor = settings.frameColor.toInt()
        val txtColor = settings.frameTextColor.toInt()
        val label = settings.frameLabel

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
            QrFrameStyle.BOTTOM_PILL -> {
                val pillH = size * 0.12f
                val pillW = size * 0.74f
                val pillTop = size - pillH - (size * 0.035f)
                val pillLeft = (size - pillW) / 2f
                val pillRect = RectF(pillLeft, pillTop, pillLeft + pillW, pillTop + pillH)
                canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, framePaint)

                textPaint.textSize = pillH * 0.44f
                val textY = pillRect.centerY() - ((textPaint.descent() + textPaint.ascent()) / 2f)
                canvas.drawText(label, pillRect.centerX(), textY, textPaint)
            }
            QrFrameStyle.TOP_BADGE -> {
                val badgeH = size * 0.11f
                val badgeW = size * 0.70f
                val badgeLeft = (size - badgeW) / 2f
                val badgeTop = size * 0.035f
                val badgeRect = RectF(badgeLeft, badgeTop, badgeLeft + badgeW, badgeTop + badgeH)
                canvas.drawRoundRect(badgeRect, 20f, 20f, framePaint)

                textPaint.textSize = badgeH * 0.44f
                val textY = badgeRect.centerY() - ((textPaint.descent() + textPaint.ascent()) / 2f)
                canvas.drawText(label, badgeRect.centerX(), textY, textPaint)
            }
            QrFrameStyle.POLAROID -> {
                textPaint.color = 0xFF1A1826.toInt()
                textPaint.textSize = size * 0.048f
                val textY = size * 0.88f
                canvas.drawText(label, size / 2f, textY, textPaint)
            }
            QrFrameStyle.MODERN_CARD -> {
                val topBarH = size * 0.09f
                canvas.drawRoundRect(RectF(0f, 0f, size, topBarH + 20f), 36f, 36f, framePaint)
                canvas.drawRect(0f, topBarH, size, topBarH + 20f, framePaint)

                textPaint.textSize = topBarH * 0.45f
                val textY = (topBarH / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
                canvas.drawText(label, size / 2f, textY, textPaint)
            }
            QrFrameStyle.PHONE_MOCKUP -> {
                textPaint.color = settings.fgColor.toInt()
                textPaint.textSize = size * 0.038f
                val textY = size * 0.85f
                canvas.drawText(label, size / 2f, textY, textPaint)
            }
            else -> {}
        }
    }

    private fun drawFinders(
        canvas: Canvas,
        qrRect: RectF,
        matrixSize: Int,
        moduleSize: Float,
        frameStyle: EyeStyle,
        ballStyle: EyeBallStyle,
        frameArgb: Int,
        ballArgb: Int,
        bgArgb: Int
    ) {
        val eyes = listOf(
            Triple(0, RectF(qrRect.left, qrRect.top, qrRect.left + moduleSize * 7f, qrRect.top + moduleSize * 7f), RectF(qrRect.left, qrRect.top, qrRect.left + moduleSize * 8f, qrRect.top + moduleSize * 8f)),
            Triple(1, RectF(qrRect.left + (matrixSize - 7) * moduleSize, qrRect.top, qrRect.left + matrixSize * moduleSize, qrRect.top + moduleSize * 7f), RectF(qrRect.left + (matrixSize - 8) * moduleSize, qrRect.top, qrRect.left + matrixSize * moduleSize, qrRect.top + moduleSize * 8f)),
            Triple(2, RectF(qrRect.left, qrRect.top + (matrixSize - 7) * moduleSize, qrRect.left + moduleSize * 7f, qrRect.top + matrixSize * moduleSize), RectF(qrRect.left, qrRect.top + (matrixSize - 8) * moduleSize, qrRect.left + moduleSize * 8f, qrRect.top + matrixSize * moduleSize))
        )

        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = frameArgb; style = Paint.Style.FILL }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgArgb; style = Paint.Style.FILL }
        val ballPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ballArgb; style = Paint.Style.FILL }
        val path = Path()

        eyes.forEach { (index, outer, separator) ->
            canvas.drawRect(separator, bgPaint)

            val inner = RectF(outer.left + moduleSize, outer.top + moduleSize, outer.right - moduleSize, outer.bottom - moduleSize)
            val pupil = RectF(outer.left + moduleSize * 2f, outer.top + moduleSize * 2f, outer.right - moduleSize * 2f, outer.bottom - moduleSize * 2f)

            when (frameStyle) {
                EyeStyle.SQUARE -> {
                    canvas.drawRect(outer, framePaint)
                    canvas.drawRect(inner, bgPaint)
                }
                EyeStyle.ROUNDED -> {
                    val crOuter = moduleSize * 2.2f
                    val crInner = moduleSize * 1.4f
                    canvas.drawRoundRect(outer, crOuter, crOuter, framePaint)
                    canvas.drawRoundRect(inner, crInner, crInner, bgPaint)
                }
                EyeStyle.CIRCLE -> {
                    canvas.drawCircle(outer.centerX(), outer.centerY(), outer.width() / 2f, framePaint)
                    canvas.drawCircle(inner.centerX(), inner.centerY(), inner.width() / 2f, bgPaint)
                }
                EyeStyle.LEAF -> {
                    path.reset()
                    val r = moduleSize * 3.5f
                    val radii = when (index) {
                        1 -> floatArrayOf(0f, 0f, r, r, 0f, 0f, r, r)
                        2 -> floatArrayOf(0f, 0f, r, r, 0f, 0f, r, r)
                        else -> floatArrayOf(r, r, 0f, 0f, r, r, 0f, 0f)
                    }
                    path.addRoundRect(outer, radii, Path.Direction.CW)
                    canvas.drawPath(path, framePaint)

                    val innerRadii = when (index) {
                        1 -> floatArrayOf(0f, 0f, r * 0.7f, r * 0.7f, 0f, 0f, r * 0.7f, r * 0.7f)
                        2 -> floatArrayOf(0f, 0f, r * 0.7f, r * 0.7f, 0f, 0f, r * 0.7f, r * 0.7f)
                        else -> floatArrayOf(r * 0.7f, r * 0.7f, 0f, 0f, r * 0.7f, r * 0.7f, 0f, 0f)
                    }
                    val innerPath = Path()
                    innerPath.addRoundRect(inner, innerRadii, Path.Direction.CW)
                    canvas.drawPath(innerPath, bgPaint)
                }
                EyeStyle.SHIELD -> {
                    path.reset()
                    val r = moduleSize * 3.5f
                    val radii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
                    path.addRoundRect(outer, radii, Path.Direction.CW)
                    canvas.drawPath(path, framePaint)

                    val innerPath = Path()
                    val innerRadii = floatArrayOf(r * 0.7f, r * 0.7f, r * 0.7f, r * 0.7f, 0f, 0f, 0f, 0f)
                    innerPath.addRoundRect(inner, innerRadii, Path.Direction.CW)
                    canvas.drawPath(innerPath, bgPaint)
                }
                EyeStyle.OCTAGON -> {
                    val cut = outer.width() * 0.28f
                    path.reset()
                    path.moveTo(outer.left + cut, outer.top)
                    path.lineTo(outer.right - cut, outer.top)
                    path.lineTo(outer.right, outer.top + cut)
                    path.lineTo(outer.right, outer.bottom - cut)
                    path.lineTo(outer.right - cut, outer.bottom)
                    path.lineTo(outer.left + cut, outer.bottom)
                    path.lineTo(outer.left, outer.bottom - cut)
                    path.lineTo(outer.left, outer.top + cut)
                    path.close()
                    canvas.drawPath(path, framePaint)

                    val innerCut = inner.width() * 0.28f
                    val innerPath = Path()
                    innerPath.moveTo(inner.left + innerCut, inner.top)
                    innerPath.lineTo(inner.right - innerCut, inner.top)
                    innerPath.lineTo(inner.right, inner.top + innerCut)
                    innerPath.lineTo(inner.right, inner.bottom - innerCut)
                    innerPath.lineTo(inner.right - innerCut, inner.bottom)
                    innerPath.lineTo(inner.left + innerCut, inner.bottom)
                    innerPath.lineTo(inner.left, inner.bottom - innerCut)
                    innerPath.lineTo(inner.left, inner.top + innerCut)
                    innerPath.close()
                    canvas.drawPath(innerPath, bgPaint)
                }
            }

            when (ballStyle) {
                EyeBallStyle.SQUARE -> {
                    canvas.drawRect(pupil, ballPaint)
                }
                EyeBallStyle.ROUNDED -> {
                    val cr = moduleSize * 0.9f
                    canvas.drawRoundRect(pupil, cr, cr, ballPaint)
                }
                EyeBallStyle.CIRCLE -> {
                    canvas.drawCircle(pupil.centerX(), pupil.centerY(), pupil.width() / 2f, ballPaint)
                }
                EyeBallStyle.DIAMOND -> {
                    path.reset()
                    path.moveTo(pupil.centerX(), pupil.top)
                    path.lineTo(pupil.right, pupil.centerY())
                    path.lineTo(pupil.centerX(), pupil.bottom)
                    path.lineTo(pupil.left, pupil.centerY())
                    path.close()
                    canvas.drawPath(path, ballPaint)
                }
                EyeBallStyle.LEAF -> {
                    val cr = moduleSize * 1.5f
                    val radii = when (index) {
                        1 -> floatArrayOf(0f, 0f, cr, cr, 0f, 0f, cr, cr)
                        2 -> floatArrayOf(0f, 0f, cr, cr, 0f, 0f, cr, cr)
                        else -> floatArrayOf(cr, cr, 0f, 0f, cr, cr, 0f, 0f)
                    }
                    path.reset()
                    path.addRoundRect(pupil, radii, Path.Direction.CW)
                    canvas.drawPath(path, ballPaint)
                }
                EyeBallStyle.STAR -> {
                    buildStarPath(path, pupil.centerX(), pupil.centerY(), 4, pupil.width() / 2f, pupil.width() * 0.22f)
                    canvas.drawPath(path, ballPaint)
                }
                EyeBallStyle.CROSS -> {
                    val w = pupil.width() * 0.35f
                    canvas.drawRoundRect(RectF(pupil.centerX() - w / 2f, pupil.top, pupil.centerX() + w / 2f, pupil.bottom), 4f, 4f, ballPaint)
                    canvas.drawRoundRect(RectF(pupil.left, pupil.centerY() - w / 2f, pupil.right, pupil.centerY() + w / 2f), 4f, 4f, ballPaint)
                }
            }
        }
    }

    private fun drawCenterBadge(canvas: Canvas, qrRect: RectF, settings: QrSettings, radius: Float) {
        val cx = qrRect.centerX()
        val cy = qrRect.centerY()
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.centerIconBgColor.toInt()
            style = Paint.Style.FILL
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.centerIconColor.toInt()
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.centerIconColor.toInt()
            style = Paint.Style.STROKE
            strokeWidth = radius * 0.14f
            strokeCap = Paint.Cap.ROUND
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = settings.centerIconColor.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 50
        }

        when (settings.centerBadgeShape) {
            "CIRCLE" -> {
                canvas.drawCircle(cx, cy, radius, bgPaint)
                canvas.drawCircle(cx, cy, radius, borderPaint)
            }
            "HEXAGON" -> {
                val hexPath = Path()
                for (i in 0 until 6) {
                    val angle = Math.PI / 3 * i - Math.PI / 6
                    val hx = (cx + radius * cos(angle)).toFloat()
                    val hy = (cy + radius * sin(angle)).toFloat()
                    if (i == 0) hexPath.moveTo(hx, hy) else hexPath.lineTo(hx, hy)
                }
                hexPath.close()
                canvas.drawPath(hexPath, bgPaint)
                canvas.drawPath(hexPath, borderPaint)
            }
            else -> {
                val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
                canvas.drawRoundRect(rect, radius * 0.35f, radius * 0.35f, bgPaint)
                canvas.drawRoundRect(rect, radius * 0.35f, radius * 0.35f, borderPaint)
            }
        }

        val innerR = radius * 0.52f
        val iconName = settings.centerIcon ?: "QR"
        val path = Path()

        when (iconName.uppercase()) {
            "WIFI" -> {
                val r1 = RectF(cx - innerR, cy - innerR, cx + innerR, cy + innerR)
                canvas.drawArc(r1, 200f, 140f, false, strokePaint)
                val r2 = RectF(cx - innerR * 0.6f, cy - innerR * 0.6f, cx + innerR * 0.6f, cy + innerR * 0.6f)
                canvas.drawArc(r2, 210f, 120f, false, strokePaint)
                canvas.drawCircle(cx, cy + innerR * 0.45f, radius * 0.12f, iconPaint)
            }
            "UPI", "PAY" -> {
                path.reset()
                path.moveTo(cx - innerR * 0.6f, cy - innerR * 0.7f)
                path.lineTo(cx + innerR * 0.6f, cy - innerR * 0.7f)
                path.moveTo(cx - innerR * 0.6f, cy - innerR * 0.2f)
                path.lineTo(cx + innerR * 0.6f, cy - innerR * 0.2f)
                path.moveTo(cx - innerR * 0.2f, cy - innerR * 0.7f)
                path.lineTo(cx - innerR * 0.2f, cy + innerR * 0.2f)
                path.lineTo(cx + innerR * 0.5f, cy + innerR * 0.8f)
                canvas.drawPath(path, strokePaint)
            }
            "STAR" -> {
                buildStarPath(path, cx, cy, 5, innerR, innerR * 0.45f)
                canvas.drawPath(path, iconPaint)
            }
            "HEART" -> {
                path.reset()
                val s = innerR * 0.8f
                path.moveTo(cx, cy + s * 0.7f)
                path.cubicTo(cx - s * 1.2f, cy - s * 0.2f, cx - s * 0.6f, cy - s * 1.1f, cx, cy - s * 0.4f)
                path.cubicTo(cx + s * 0.6f, cy - s * 1.1f, cx + s * 1.2f, cy - s * 0.2f, cx, cy + s * 0.7f)
                path.close()
                canvas.drawPath(path, iconPaint)
            }
            "LINK" -> {
                canvas.drawCircle(cx, cy, innerR * 0.7f, strokePaint)
                canvas.drawLine(cx - innerR * 0.4f, cy, cx + innerR * 0.4f, cy, strokePaint)
            }
            else -> {
                canvas.drawCircle(cx, cy, innerR * 0.6f, iconPaint)
            }
        }
    }

    private fun buildStarPath(path: Path, cx: Float, cy: Float, points: Int, outerR: Float, innerR: Float) {
        path.reset()
        val step = Math.PI / points
        var angle = -Math.PI / 2.0

        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) outerR else innerR
            val x = cx + (r * cos(angle)).toFloat()
            val y = cy + (r * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            angle += step
        }
        path.close()
    }

    private fun isFinderArea(col: Int, row: Int, size: Int): Boolean {
        return (col < 8 && row < 8) ||
                (col >= size - 8 && row < 8) ||
                (col < 8 && row >= size - 8)
    }
}
