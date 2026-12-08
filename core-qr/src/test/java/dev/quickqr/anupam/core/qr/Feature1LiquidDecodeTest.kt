package dev.quickqr.anupam.core.qr

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.EyeBallStyle
import dev.quickqr.anupam.core.model.EyeStyle
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrFrameStyle
import dev.quickqr.anupam.core.model.QrSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class Feature1LiquidDecodeTest {

    @Test
    fun randomizedLiquidStylesPassDecodeRoundTrip() {
        val rng = Random(20261207)
        val eyeStyles = EyeStyle.entries
        val ballStyles = EyeBallStyle.entries
        val frames = QrFrameStyle.entries
        val darkColors = listOf(0xFF1A1826L, 0xFF0B1F3AL, 0xFF2D0A31L, 0xFF143601L, 0xFF3A1D0BL)
        val lightColors = listOf(0xFFFFFFFFL, 0xFFF8F7FFL, 0xFFFFF8EEL, 0xFFEFFCF6L)
        val ecs = listOf(ErrorCorrection.M, ErrorCorrection.Q, ErrorCorrection.H)
        val badges = listOf(null, "Link", "WiFi", "Star")

        repeat(24) { idx ->
            val payload = "https://quickqr.dev/item/$idx?token=${rng.nextInt(1000, 9999)}"
            val fg = darkColors[rng.nextInt(darkColors.size)]
            val bg = lightColors[rng.nextInt(lightColors.size)]
            val useGradient = rng.nextBoolean()
            val settings = QrSettings(
                errorCorrection = if (idx % 3 == 0) ErrorCorrection.H else ecs[rng.nextInt(ecs.size)],
                moduleStyle = ModuleStyle.LIQUID,
                eyeStyle = eyeStyles[rng.nextInt(eyeStyles.size)],
                eyeBallStyle = ballStyles[rng.nextInt(ballStyles.size)],
                fgColor = fg,
                bgColor = bg,
                eyeFrameColor = darkColors[rng.nextInt(darkColors.size)],
                eyeBallColor = darkColors[rng.nextInt(darkColors.size)],
                gradientStartColor = if (useGradient) fg else null,
                gradientEndColor = if (useGradient) darkColors[rng.nextInt(darkColors.size)] else null,
                margin = rng.nextInt(4, 7),
                frameStyle = frames[rng.nextInt(frames.size)],
                frameLabel = "SCAN $idx",
                centerIcon = if (idx % 4 == 0) badges[rng.nextInt(badges.size)] else null,
                liquidCornerRadius = rng.nextFloat() * 0.45f + 0.05f
            )

            val result = ScannabilityChecker.check(payload, settings)
            assertTrue("Combo $idx failed: ${result.warnings}", result.isOk)
            assertTrue("Combo $idx decode failed", result.decodePassed)

            val matrix = QrEncoder.encodeMatrix(payload, settings.errorCorrection)
            val bitmap = QrRenderer.renderMatrixToBitmap(matrix, settings, 512, cacheKeyData = payload)
            assertEquals(payload, ScannabilityChecker.decodeBitmap(bitmap))
        }
    }

    @Test
    fun invertedColorsAndSmallQuietZoneAreBlockedByGuard() {
        ApplicationProvider.getApplicationContext<Application>()
        val payload = "https://quickqr.dev/guard"

        val inverted = QrSettings(fgColor = 0xFFFFFFFFL, bgColor = 0xFF111111L, moduleStyle = ModuleStyle.LIQUID)
        val invertedResult = ScannabilityChecker.check(payload, inverted)
        assertFalse(invertedResult.isOk)
        assertTrue(invertedResult.warnings.any { it.contains("darker", ignoreCase = true) })

        val smallMargin = QrSettings(margin = 2, allowUnsafeQuietZone = false, moduleStyle = ModuleStyle.LIQUID)
        val smallMarginResult = ScannabilityChecker.check(payload, smallMargin)
        assertFalse(smallMarginResult.isOk)
        assertTrue(smallMarginResult.warnings.any { it.contains("Quiet zone", ignoreCase = true) })

        val overrideMargin = smallMargin.copy(allowUnsafeQuietZone = true)
        val overrideResult = ScannabilityChecker.check(payload, overrideMargin)
        assertTrue(overrideResult.warnings.any { it.contains("Override active", ignoreCase = true) })
        assertTrue(overrideResult.decodePassed)
    }
}
