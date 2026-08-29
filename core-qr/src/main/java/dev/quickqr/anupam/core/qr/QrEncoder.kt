package dev.quickqr.anupam.core.qr

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import dev.quickqr.anupam.core.model.ErrorCorrection

object QrEncoder {
    fun encode(data: String, size: Int = 512, errorCorrection: ErrorCorrection = ErrorCorrection.H): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to when (errorCorrection) {
                ErrorCorrection.L -> com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.L
                ErrorCorrection.M -> com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M
                ErrorCorrection.Q -> com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.Q
                ErrorCorrection.H -> com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.H
            },
            EncodeHintType.MARGIN to 0
        )
        return MultiFormatWriter().encode(data, BarcodeFormat.QR_CODE, size, size, hints)
    }

    fun verify(data: String): Boolean {
        return try {
            encode(data, 64)
            true
        } catch (e: Exception) {
            false
        }
    }
}
