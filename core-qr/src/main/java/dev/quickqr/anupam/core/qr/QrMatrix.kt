package dev.quickqr.anupam.core.qr

import com.google.zxing.common.BitMatrix
import dev.quickqr.anupam.core.model.ErrorCorrection
import kotlin.math.roundToInt

data class QrMatrix(
    val size: Int,
    private val modules: BooleanArray,
    val errorCorrection: ErrorCorrection = ErrorCorrection.H,
    val version: Int = ((size - 17) / 4).coerceAtLeast(1)
) {
    fun get(col: Int, row: Int): Boolean {
        if (col !in 0 until size || row !in 0 until size) return false
        return modules[row * size + col]
    }

    fun isFinderZone(col: Int, row: Int): Boolean {
        return (col < 8 && row < 8) ||
            (col >= size - 8 && row < 8) ||
            (col < 8 && row >= size - 8)
    }

    fun isDarkDataModule(col: Int, row: Int): Boolean {
        return get(col, row) && !isFinderZone(col, row)
    }

    fun darkModuleCount(): Int {
        var count = 0
        for (m in modules) if (m) count++
        return count
    }

    fun dataModuleCount(): Int {
        var count = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!isFinderZone(c, r)) count++
            }
        }
        return count
    }

    fun toBitMatrix(targetSize: Int = size, quietZoneModules: Int = 0): BitMatrix {
        val totalModules = size + quietZoneModules * 2
        val outSize = targetSize.coerceAtLeast(totalModules)
        val matrix = BitMatrix(outSize, outSize)
        val scale = outSize.toFloat() / totalModules
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!get(c, r)) continue
                val left = ((c + quietZoneModules) * scale).roundToInt()
                val top = ((r + quietZoneModules) * scale).roundToInt()
                val right = (((c + quietZoneModules + 1) * scale).roundToInt()).coerceAtLeast(left + 1)
                val bottom = (((r + quietZoneModules + 1) * scale).roundToInt()).coerceAtLeast(top + 1)
                matrix.setRegion(left, top, right - left, bottom - top)
            }
        }
        return matrix
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return size == other.size &&
            errorCorrection == other.errorCorrection &&
            version == other.version &&
            modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int {
        var result = size
        result = 31 * result + modules.contentHashCode()
        result = 31 * result + errorCorrection.hashCode()
        result = 31 * result + version
        return result
    }

    companion object {
        fun fromBitMatrix(
            bitMatrix: BitMatrix,
            errorCorrection: ErrorCorrection = ErrorCorrection.H
        ): QrMatrix {
            val rect = bitMatrix.enclosingRectangle
            if (rect == null || rect[2] <= 0 || rect[3] <= 0) {
                val s = bitMatrix.width
                val arr = BooleanArray(s * s) { idx ->
                    val r = idx / s
                    val c = idx % s
                    bitMatrix.get(c, r)
                }
                return QrMatrix(s, arr, errorCorrection)
            }

            val left = rect[0]
            val top = rect[1]
            val width = rect[2]
            val height = rect[3]

            var run = 0
            while (left + run < bitMatrix.width && bitMatrix.get(left + run, top)) {
                run++
            }

            if (run <= 7 && width <= 177 && (width - 21) % 4 == 0 && left == 0 && top == 0 && width == bitMatrix.width) {
                val arr = BooleanArray(width * width) { idx ->
                    bitMatrix.get(idx % width, idx / width)
                }
                return QrMatrix(width, arr, errorCorrection)
            }

            val rawPitch = if (run >= 7) run / 7f else 1f
            val approxSize = (width / rawPitch).roundToInt()
            val snappedVersion = (((approxSize - 21) / 4f).roundToInt()).coerceIn(0, 39)
            val gridSize = 21 + snappedVersion * 4
            val pitchX = width.toFloat() / gridSize
            val pitchY = height.toFloat() / gridSize

            val arr = BooleanArray(gridSize * gridSize)
            for (r in 0 until gridSize) {
                val sy = (top + (r + 0.5f) * pitchY).toInt().coerceIn(0, bitMatrix.height - 1)
                for (c in 0 until gridSize) {
                    val sx = (left + (c + 0.5f) * pitchX).toInt().coerceIn(0, bitMatrix.width - 1)
                    arr[r * gridSize + c] = bitMatrix.get(sx, sy)
                }
            }
            return QrMatrix(gridSize, arr, errorCorrection, snappedVersion + 1)
        }
    }
}
