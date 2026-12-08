package dev.quickqr.anupam.core.qr

import dev.quickqr.anupam.core.model.ErrorCorrection
import dev.quickqr.anupam.core.model.ModuleStyle
import dev.quickqr.anupam.core.model.QrSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiquidComponentTracerTest {

    @Test
    fun adjacentModulesMergeIntoSingleComponentPath() {
        val cells = booleanArrayOf(
            true, true, false, false,
            true, false, false, false,
            false, false, true, true,
            false, false, true, true
        )
        val components = LiquidComponentTracer.extractComponents(4, cells)
        assertEquals(2, components.size)

        val paths = LiquidComponentTracer.buildComponentPaths(4, cells, 0.4f)
        assertEquals(2, paths.size)
        assertTrue(paths.all { it.evenOdd })
        assertTrue(paths.all { path -> path.commands.count { it == QrPathCommand.Close } == 1 })
        assertTrue(paths[0].commands.any { it is QrPathCommand.CubicTo })
    }

    @Test
    fun ringComponentProducesOuterAndInnerHoleSubpathsInSinglePath() {
        val cells = booleanArrayOf(
            true, true, true,
            true, false, true,
            true, true, true
        )
        val paths = LiquidComponentTracer.buildComponentPaths(3, cells, 0.35f)
        assertEquals(1, paths.size)
        assertEquals(2, paths[0].commands.count { it == QrPathCommand.Close })
        val svg = paths[0].toSvgPathData(10f, 0f, 0f)
        assertEquals(2, svg.count { it == 'Z' })
    }

    @Test
    fun diagonalSaddleStaysSeparatedWithoutPinchCrossing() {
        val cells = booleanArrayOf(
            true, false,
            false, true
        )
        val components = LiquidComponentTracer.extractComponents(2, cells)
        assertEquals(2, components.size)

        val paths = LiquidComponentTracer.buildComponentPaths(2, cells, 0.45f)
        assertEquals(2, paths.size)
        assertTrue(paths.all { path -> path.commands.count { it == QrPathCommand.Close } == 1 })
    }

    @Test
    fun zeroCornerRadiusEmitsPureOrthogonalSegments() {
        val cells = booleanArrayOf(
            true, true,
            true, false
        )
        val paths = LiquidComponentTracer.buildComponentPaths(2, cells, 0f)
        assertEquals(1, paths.size)
        assertFalse(paths[0].commands.any { it is QrPathCommand.CubicTo })
        assertEquals(6, paths[0].commands.count { it is QrPathCommand.LineTo } + 1)
    }

    @Test
    fun sceneBuilderExcludesFinderZonesFromLiquidComponents() {
        val matrix = QrEncoder.encodeMatrix("https://quickqr.dev", ErrorCorrection.H)
        val settings = QrSettings(moduleStyle = ModuleStyle.LIQUID, liquidCornerRadius = 0.45f)
        val scene = QrSceneBuilder.build(matrix, settings)

        assertEquals(3, scene.eyeSpecs.size)
        assertTrue(scene.modulePaths.isNotEmpty())
        for (rect in scene.moduleRects) {
            val c = rect.left.toInt()
            val r = rect.top.toInt()
            assertFalse(matrix.isFinderZone(c, r))
        }
    }
}
