package dev.quickqr.anupam.core.export

import android.app.Application
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import dev.quickqr.anupam.core.model.ExportFormat
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrProject
import dev.quickqr.anupam.core.model.QrSettings
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.qr.ScannabilityChecker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Feature1ExportTest {

    @Test
    fun svgAndBitmapAndPdfMatchLiquidSettings() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val project = QrProject(
            name = "Liquid Export",
            qrType = QrType.URL,
            encodedData = "https://quickqr.dev/liquid",
            qrSettings = QrSettings(
                moduleStyle = ModuleStyle.LIQUID,
                liquidCornerRadius = 0.44f,
                gradientStartColor = 0xFF1A1826L,
                gradientEndColor = 0xFF3B28B0L,
                frameStyle = QrFrameStyle.BOTTOM_PILL,
                frameLabel = "SCAN LIQUID"
            )
        )

        val svg = ExportEngine.buildSvgDocument(project, ExportOptions(format = ExportFormat.SVG, size = 1024))
        assertTrue(svg.contains("fill-rule=\"evenodd\""))
        assertTrue(svg.contains("qrModGrad"))
        assertTrue(svg.contains("SCAN LIQUID"))

        val transparentSvg = ExportEngine.buildSvgDocument(
            project,
            ExportOptions(format = ExportFormat.SVG, size = 1024, transparentBackground = true)
        )
        assertFalse(transparentSvg.contains("""<rect x="0.00" y="0.00" width="1024.00" height="1024.00" fill="#FFFFFF""""))

        val pngFile = ExportEngine.export(context, project, ExportOptions(format = ExportFormat.PNG, size = 512)).getOrThrow()
        assertTrue(pngFile.exists() && pngFile.length() > 0)
        val decodedBmp = BitmapFactory.decodeFile(pngFile.absolutePath)
        assertEquals(project.encodedData, ScannabilityChecker.decodeBitmap(decodedBmp))

        val pdfFile = ExportEngine.export(context, project, ExportOptions(format = ExportFormat.PDF, size = 512)).getOrThrow()
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)
    }
}
