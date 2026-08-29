package dev.quickqr.anupam.core.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.qr.QrEncoder
import dev.quickqr.anupam.core.qr.QrRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ExportOptions(
    val format: ExportFormat = ExportFormat.PNG,
    val size: Int = 1024,
    val quality: Int = 95,
    val transparentBackground: Boolean = false,
    val padding: Int = 0
)

object ExportEngine {

    suspend fun export(
        context: Context,
        project: QrProject,
        options: ExportOptions
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            when (options.format) {
                ExportFormat.PNG, ExportFormat.JPG, ExportFormat.WEBP -> exportBitmap(context, project, options)
                ExportFormat.SVG -> exportSvg(context, project, options)
                ExportFormat.PDF -> exportPdf(context, project, options)
            }
        }
    }

    private fun exportBitmap(context: Context, project: QrProject, options: ExportOptions): File {
        val size = options.size
        val matrix = QrEncoder.encode(
            project.encodedData,
            size,
            project.qrSettings.errorCorrection
        )
        val bitmap = QrRenderer.renderToBitmap(matrix, project.qrSettings, size)
        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.${options.format.extension}")
        FileOutputStream(file).use { out ->
            val compressFormat = when (options.format) {
                ExportFormat.JPG -> Bitmap.CompressFormat.JPEG
                ExportFormat.WEBP -> Bitmap.CompressFormat.WEBP_LOSSLESS
                else -> Bitmap.CompressFormat.PNG
            }
            bitmap.compress(compressFormat, options.quality, out)
        }
        return file
    }

    private fun exportSvg(context: Context, project: QrProject, options: ExportOptions): File {
        val size = options.size
        val matrix = QrEncoder.encode(project.encodedData, size, project.qrSettings.errorCorrection)
        val matrixSize = matrix.width
        val moduleSize = size.toFloat() / matrixSize
        val fgHex = colorToHex(Color(project.qrSettings.fgColor))
        val bgHex = colorToHex(Color(project.qrSettings.bgColor))

        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" width="$size" height="$size" viewBox="0 0 $size $size">""")
        if (!options.transparentBackground) {
            sb.append("""<rect width="$size" height="$size" fill="$bgHex"/>""")
        }

        for (y in 0 until matrixSize) {
            for (x in 0 until matrixSize) {
                if (matrix.get(x, y)) {
                    val left = x * moduleSize
                    val top = y * moduleSize
                    sb.append("""<rect x="${"%.2f".format(left)}" y="${"%.2f".format(top)}" width="${"%.2f".format(moduleSize)}" height="${"%.2f".format(moduleSize)}" fill="$fgHex"/>""")
                }
            }
        }
        sb.append("</svg>")

        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.svg")
        file.writeText(sb.toString())
        return file
    }

    private fun exportPdf(context: Context, project: QrProject, options: ExportOptions): File {
        val size = options.size
        val matrix = QrEncoder.encode(project.encodedData, size, project.qrSettings.errorCorrection)
        val bitmap = QrRenderer.renderToBitmap(matrix, project.qrSettings, size)

        val pdfDoc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(size, size, 1).create()
        val page = pdfDoc.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDoc.finishPage(page)

        val file = File(context.cacheDir, "quickqr_export_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { pdfDoc.writeTo(it) }
        pdfDoc.close()
        return file
    }

    private fun colorToHex(color: Color): String {
        val argb = color.toArgb()
        return "#%06X".format(argb and 0xFFFFFF)
    }
}
