package dev.quickqr.anupam.core.export

import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import kotlin.math.min

object GifEncoder {

    fun encode(
        frames: List<Pair<Bitmap, Int>>,
        output: OutputStream,
        loopCount: Int = 0
    ) {
        if (frames.isEmpty()) return
        val width = frames[0].first.width
        val height = frames[0].first.height

        output.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(output, width)
        writeShort(output, height)
        output.write(0x70)
        output.write(0)
        output.write(0)

        output.write(0x21)
        output.write(0xFF)
        output.write(11)
        output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        output.write(3)
        output.write(1)
        writeShort(output, loopCount)
        output.write(0)

        val pixels = IntArray(width * height)
        for ((bitmap, delayMs) in frames) {
            val scaled = if (bitmap.width == width && bitmap.height == height) {
                bitmap
            } else {
                Bitmap.createScaledBitmap(bitmap, width, height, true)
            }
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            val quantized = quantize666(pixels)
            val palette = quantized.first
            val indices = quantized.second

            output.write(0x21)
            output.write(0xF9)
            output.write(4)
            output.write(0x04)
            writeShort(output, (delayMs / 10).coerceAtLeast(2))
            output.write(0)
            output.write(0)

            output.write(0x2C)
            writeShort(output, 0)
            writeShort(output, 0)
            writeShort(output, width)
            writeShort(output, height)
            output.write(0x87)

            output.write(palette)
            writeLzwImage(output, indices, 8)
        }
        output.write(0x3B)
        output.flush()
    }

    private fun quantize666(pixels: IntArray): Pair<ByteArray, ByteArray> {
        val palette = ByteArray(256 * 3)
        var pIdx = 0
        for (r in 0 until 6) {
            for (g in 0 until 6) {
                for (b in 0 until 6) {
                    palette[pIdx++] = (r * 51).toByte()
                    palette[pIdx++] = (g * 51).toByte()
                    palette[pIdx++] = (b * 51).toByte()
                }
            }
        }
        for (i in 0 until 40) {
            val gray = (i * 255 / 39).toByte()
            palette[pIdx++] = gray
            palette[pIdx++] = gray
            palette[pIdx++] = gray
        }

        val indices = ByteArray(pixels.size)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val qr = (r * 5 + 127) / 255
            val qg = (g * 5 + 127) / 255
            val qb = (b * 5 + 127) / 255
            indices[i] = (qr * 36 + qg * 6 + qb).toByte()
        }
        return palette to indices
    }

    private fun writeLzwImage(output: OutputStream, indices: ByteArray, minCodeSize: Int) {
        output.write(minCodeSize)
        val clearCode = 1 shl minCodeSize
        val eofCode = clearCode + 1
        val maxTableSize = 4096

        val subBlock = ByteArray(255)
        var subCount = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushSubBlock() {
            if (subCount > 0) {
                output.write(subCount)
                output.write(subBlock, 0, subCount)
                subCount = 0
            }
        }

        fun emitBits(code: Int, bits: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += bits
            while (bitCount >= 8) {
                subBlock[subCount++] = (bitBuf and 0xFF).toByte()
                if (subCount == 255) flushSubBlock()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        val table = HashMap<Int, Int>(4096)
        var codeSize = minCodeSize + 1
        var nextCode = eofCode + 1

        fun resetDict() {
            table.clear()
            codeSize = minCodeSize + 1
            nextCode = eofCode + 1
        }

        emitBits(clearCode, codeSize)
        if (indices.isNotEmpty()) {
            var prefix = indices[0].toInt() and 0xFF
            for (i in 1 until indices.size) {
                val ch = indices[i].toInt() and 0xFF
                val key = (prefix shl 8) or ch
                val found = table[key]
                if (found != null) {
                    prefix = found
                } else {
                    emitBits(prefix, codeSize)
                    if (nextCode < maxTableSize) {
                        table[key] = nextCode++
                        if (nextCode > (1 shl codeSize) && codeSize < 12) {
                            codeSize++
                        }
                    } else {
                        emitBits(clearCode, codeSize)
                        resetDict()
                    }
                    prefix = ch
                }
            }
            emitBits(prefix, codeSize)
        }
        emitBits(eofCode, codeSize)
        if (bitCount > 0) {
            subBlock[subCount++] = (bitBuf and 0xFF).toByte()
        }
        flushSubBlock()
        output.write(0)
    }

    private fun writeShort(output: OutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value ushr 8) and 0xFF)
    }
}
