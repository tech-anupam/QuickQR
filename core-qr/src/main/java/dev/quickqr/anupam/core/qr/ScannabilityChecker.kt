package dev.quickqr.anupam.core.qr

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.ModuleSizeMode
import dev.quickqr.anupam.core.model.QrSettings

data class ScanabilityResult(
    val isOk: Boolean,
    val warnings: List<String>,
    val decodePassed: Boolean = isOk,
    val scorePercent: Int = if (isOk) 100 else 0,
    val contrastRatio: Float = 21f
)

object ScannabilityChecker {

    private const val TEST_DECODE_SIZE = 512

    fun check(data: String, settings: QrSettings): ScanabilityResult {
        val blocking = mutableListOf<String>()
        val advisory = mutableListOf<String>()

        if (data.isBlank()) {
            blocking.add("QR data cannot be empty.")
            return ScanabilityResult(false, blocking, decodePassed = false, scorePercent = 0, contrastRatio = 1f)
        }

        val effectiveEc = QrSceneBuilder.effectiveErrorCorrection(settings)
        val matrix = try {
            QrEncoder.encodeMatrix(data, effectiveEc)
        } catch (_: Exception) {
            blocking.add("QR data could not be encoded. Check input length or error correction.")
            return ScanabilityResult(false, blocking, decodePassed = false, scorePercent = 0, contrastRatio = 1f)
        }

        val scene = QrSceneBuilder.build(matrix, settings)

        val bgColor = Color(settings.bgColor)
        val fgColors = collectForegroundColors(settings)
        val bgLum = bgColor.luminance()
        var minContrast = Float.MAX_VALUE
        var hasInversion = false

        for (fg in fgColors) {
            val fgLum = fg.luminance()
            if (fgLum >= bgLum) {
                hasInversion = true
            }
            val ratio = contrastRatio(fg, bgColor)
            if (ratio < minContrast) minContrast = ratio
        }
        if (minContrast == Float.MAX_VALUE) minContrast = 1f

        if (hasInversion) {
            blocking.add("Dark modules and eyes must stay darker than background. Inversion is blocked.")
        } else if (minContrast < 3.0f) {
            blocking.add("Low contrast (${"%.1f".format(minContrast)}:1) between modules/eyes and background.")
        }

        if (settings.margin < 4) {
            val msg = "Quiet zone is ${settings.margin} modules (at least 4 recommended)."
            if (settings.allowUnsafeQuietZone) {
                advisory.add("Override active: $msg")
            } else {
                blocking.add("$msg Enable quiet-zone override to proceed.")
            }
        }

        val hasCenterOverlay = !settings.logoUri.isNullOrBlank() || !settings.centerIcon.isNullOrBlank()
        if (hasCenterOverlay) {
            if (settings.logoSizeRatio > 0.28f || scene.coveredDataModuleRatio > 0.22f) {
                blocking.add("Logo covers too much QR area (${(scene.coveredDataModuleRatio * 100).toInt()}%). Keep ratio <= 28%.")
            }
            if (effectiveEc != ErrorCorrection.H) {
                advisory.add("Center logo active without EC H escalation.")
            }
        }

        if (settings.moduleSizeMode != ModuleSizeMode.UNIFORM && settings.moduleSizeVariationStrength > 0.85f) {
            advisory.add("High module size variation may reduce camera scan speed at small sizes.")
        }

        val decodePassed = verifyDecodeRoundTrip(data, matrix, settings)
        if (!decodePassed) {
            blocking.add("ZXing decode round-trip failed. Increase contrast, quiet zone, or reduce variation.")
        }

        val allWarnings = blocking + advisory
        val isOk = blocking.isEmpty() && decodePassed
        val score = computeScore(
            isOk = isOk,
            decodePassed = decodePassed,
            hasInversion = hasInversion,
            contrast = minContrast,
            margin = settings.margin,
            ec = effectiveEc,
            advisoryCount = advisory.size
        )

        return ScanabilityResult(
            isOk = isOk,
            warnings = allWarnings,
            decodePassed = decodePassed,
            scorePercent = score,
            contrastRatio = minContrast
        )
    }

    fun verifyDecodeRoundTrip(
        expectedData: String,
        matrix: QrMatrix,
        settings: QrSettings,
        testSize: Int = TEST_DECODE_SIZE
    ): Boolean {
        val bitmap = QrRenderer.renderMatrixToBitmap(
            matrix = matrix,
            settings = settings,
            targetSize = testSize,
            transparentBackground = false,
            cacheKeyData = expectedData
        )
        return decodeBitmap(bitmap) == expectedData
    }

    fun decodeBitmap(bitmap: Bitmap): String? {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        val source = RGBLuminanceSource(w, h, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        val hints = mapOf(DecodeHintType.CHARACTER_SET to "UTF-8")
        return try {
            QRCodeReader().decode(binary, hints).text
        } catch (_: Exception) {
            null
        }
    }

    private fun collectForegroundColors(settings: QrSettings): List<Color> {
        val list = mutableListOf<Color>()
        list.addAll(QrBrushEvaluator.extractColorsForGuard(QrBrushEvaluator.effectiveModuleBrush(settings)))
        for (i in 0..2) {
            list.addAll(QrBrushEvaluator.extractColorsForGuard(QrBrushEvaluator.effectiveEyeFrameBrush(settings, i)))
            list.addAll(QrBrushEvaluator.extractColorsForGuard(QrBrushEvaluator.effectiveEyeBallBrush(settings, i)))
        }
        return list
    }

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance() + 0.05f
        val l2 = bg.luminance() + 0.05f
        return if (l1 > l2) l1 / l2 else l2 / l1
    }

    private fun computeScore(
        isOk: Boolean,
        decodePassed: Boolean,
        hasInversion: Boolean,
        contrast: Float,
        margin: Int,
        ec: ErrorCorrection,
        advisoryCount: Int
    ): Int {
        if (hasInversion || !decodePassed) return 24
        var score = 100
        if (contrast < 4.5f) score -= 18 else if (contrast < 7.0f) score -= 6
        if (margin < 4) score -= (4 - margin) * 6
        if (ec == ErrorCorrection.L) score -= 6 else if (ec == ErrorCorrection.M) score -= 3
        score -= advisoryCount * 5
        if (!isOk) score = score.coerceAtMost(49)
        return score.coerceIn(0, 100)
    }
}
