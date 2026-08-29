package dev.quickqr.anupam.core.qr

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.quickqr.anupam.core.model.QrSettings

data class ScanabilityResult(val isOk: Boolean, val warnings: List<String>)

object ScannabilityChecker {

    fun check(data: String, settings: QrSettings): ScanabilityResult {
        val warnings = mutableListOf<String>()

        val fgColor = Color(settings.fgColor)
        val bgColor = Color(settings.bgColor)
        val contrast = contrastRatio(fgColor, bgColor)
        if (contrast < 3.0f) {
            warnings.add("Low contrast between foreground and background. Scanning may fail.")
        }

        if (settings.logoUri != null && settings.logoSizeRatio > 0.30f) {
            warnings.add("Logo is too large and may cover too many QR modules. Keep logo under 30% of QR size.")
        }

        if (settings.margin < 2) {
            warnings.add("Quiet zone is very small. Add at least 4 modules of margin for reliable scanning.")
        }

        val encodeOk = QrEncoder.verify(data)
        if (!encodeOk) {
            warnings.add("QR data could not be encoded. Check your input.")
        }

        return ScanabilityResult(isOk = warnings.isEmpty(), warnings = warnings)
    }

    private fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance() + 0.05f
        val l2 = bg.luminance() + 0.05f
        return if (l1 > l2) l1 / l2 else l2 / l1
    }
}
