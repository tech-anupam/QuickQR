package dev.quickqr.anupam.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import dev.quickqr.anupam.core.model.ErrorCorrection

object QrEncoder {
    fun encode(data: String, size: Int = 512, errorCorrection: ErrorCorrection = ErrorCorrection.H): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to toZxingEc(errorCorrection),
            EncodeHintType.MARGIN to 0,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return MultiFormatWriter().encode(data, BarcodeFormat.QR_CODE, size, size, hints)
    }

    fun encodeMatrix(data: String, errorCorrection: ErrorCorrection = ErrorCorrection.H): QrMatrix {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val qrCode = Encoder.encode(data, toZxingEc(errorCorrection), hints)
        val byteMatrix = qrCode.matrix
        val size = byteMatrix.width
        val modules = BooleanArray(size * size)
        for (r in 0 until size) {
            for (c in 0 until size) {
                modules[r * size + c] = byteMatrix.get(c, r).toInt() != 0
            }
        }
        return QrMatrix(
            size = size,
            modules = modules,
            errorCorrection = errorCorrection,
            version = qrCode.version.versionNumber
        )
    }

    fun verify(data: String): Boolean {
        if (data.isEmpty()) return false
        return try {
            encodeMatrix(data, ErrorCorrection.L)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun toZxingEc(errorCorrection: ErrorCorrection): ErrorCorrectionLevel {
        return when (errorCorrection) {
            ErrorCorrection.L -> ErrorCorrectionLevel.L
            ErrorCorrection.M -> ErrorCorrectionLevel.M
            ErrorCorrection.Q -> ErrorCorrectionLevel.Q
            ErrorCorrection.H -> ErrorCorrectionLevel.H
        }
    }
}
