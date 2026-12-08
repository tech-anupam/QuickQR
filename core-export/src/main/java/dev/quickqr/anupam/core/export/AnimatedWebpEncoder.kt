package dev.quickqr.anupam.core.export

import android.graphics.Bitmap
import android.os.Build
import java.io.ByteArrayOutputStream
import java.io.OutputStream

object AnimatedWebpEncoder {

    fun encode(
        frames: List<Pair<Bitmap, Int>>,
        output: OutputStream,
        quality: Int = 92,
        loopCount: Int = 0
    ) {
        if (frames.isEmpty()) return
        val canvasWidth = frames[0].first.width
        val canvasHeight = frames[0].first.height

        var hasAlpha = false
        val framePayloads = ArrayList<Pair<ByteArray, Int>>(frames.size)
        for ((bmp, delayMs) in frames) {
            val scaled = if (bmp.width == canvasWidth && bmp.height == canvasHeight) {
                bmp
            } else {
                Bitmap.createScaledBitmap(bmp, canvasWidth, canvasHeight, true)
            }
            if (scaled.hasAlpha()) hasAlpha = true
            val singleWebp = compressSingleWebp(scaled, quality)
            val payload = extractImagePayloadChunks(singleWebp)
            framePayloads.add(payload to delayMs.coerceAtLeast(20))
        }

        val body = ByteArrayOutputStream()
        body.write("WEBP".toByteArray(Charsets.US_ASCII))

        body.write("VP8X".toByteArray(Charsets.US_ASCII))
        writeLeInt(body, 10)
        val flags = 0x02 or (if (hasAlpha) 0x10 else 0x00)
        body.write(flags)
        body.write(0)
        body.write(0)
        body.write(0)
        writeLe24(body, canvasWidth - 1)
        writeLe24(body, canvasHeight - 1)

        body.write("ANIM".toByteArray(Charsets.US_ASCII))
        writeLeInt(body, 6)
        writeLeInt(body, 0xFFFFFFFF.toInt())
        writeLe16(body, loopCount)

        for ((payload, delayMs) in framePayloads) {
            val anmfChunkLen = 16 + payload.size
            body.write("ANMF".toByteArray(Charsets.US_ASCII))
            writeLeInt(body, anmfChunkLen)
            writeLe24(body, 0)
            writeLe24(body, 0)
            writeLe24(body, canvasWidth - 1)
            writeLe24(body, canvasHeight - 1)
            writeLe24(body, delayMs)
            body.write(0x02)
            body.write(payload)
            if ((anmfChunkLen and 1) == 1) {
                body.write(0)
            }
        }

        val bodyBytes = body.toByteArray()
        output.write("RIFF".toByteArray(Charsets.US_ASCII))
        writeLeInt(output, bodyBytes.size)
        output.write(bodyBytes)
        output.flush()
    }

    private fun compressSingleWebp(bitmap: Bitmap, quality: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSLESS
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, quality, out)
        return out.toByteArray()
    }

    private fun extractImagePayloadChunks(webpBytes: ByteArray): ByteArray {
        val result = ByteArrayOutputStream()
        if (webpBytes.size < 12) return webpBytes
        var offset = 12
        while (offset + 8 <= webpBytes.size) {
            val fourCc = String(webpBytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = readLeInt(webpBytes, offset + 4)
            val paddedSize = chunkSize + (chunkSize and 1)
            val end = (offset + 8 + paddedSize).coerceAtMost(webpBytes.size)
            if (fourCc == "VP8 " || fourCc == "VP8L" || fourCc == "ALPH") {
                result.write(webpBytes, offset, end - offset)
            }
            offset = end
        }
        return result.toByteArray()
    }

    private fun readLeInt(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun writeLeInt(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
        out.write((value ushr 24) and 0xFF)
    }

    private fun writeLe24(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
        out.write((value ushr 16) and 0xFF)
    }

    private fun writeLe16(out: OutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }
}
