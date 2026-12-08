package dev.quickqr.anupam.core.qr

import java.util.concurrent.ConcurrentHashMap
import kotlin.math.cos
import kotlin.math.sin

interface CustomModuleShape {
    val id: String
    val displayName: String
    fun appendModule(sink: QrPathSink, rect: QrRect, col: Int, row: Int, matrixSize: Int)
}

object ModuleShapeRegistry {
    private val shapes = ConcurrentHashMap<String, CustomModuleShape>()

    init {
        register(CloverModuleShape)
        register(OctagonGemModuleShape)
        register(ShieldTileModuleShape)
    }

    fun register(shape: CustomModuleShape) {
        shapes[shape.id] = shape
    }

    fun unregister(id: String) {
        shapes.remove(id)
    }

    fun get(id: String?): CustomModuleShape? {
        if (id.isNullOrBlank()) return null
        return shapes[id]
    }

    fun all(): List<CustomModuleShape> = shapes.values.sortedBy { it.displayName }

    fun appendPolygon(
        sink: QrPathSink,
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        sides: Int,
        startAngleRad: Double
    ) {
        val step = (Math.PI * 2.0) / sides
        for (i in 0 until sides) {
            val angle = startAngleRad + step * i
            val x = cx + (rx * cos(angle)).toFloat()
            val y = cy + (ry * sin(angle)).toFloat()
            if (i == 0) sink.moveTo(x, y) else sink.lineTo(x, y)
        }
        sink.close()
    }

    fun appendSquircle(sink: QrPathSink, rect: QrRect) {
        val cx = rect.centerX
        val cy = rect.centerY
        val rx = rect.width * 0.5f
        val ry = rect.height * 0.5f
        val handle = 0.90f
        sink.moveTo(cx, rect.top)
        sink.cubicTo(cx + rx * handle, rect.top, rect.right, cy - ry * handle, rect.right, cy)
        sink.cubicTo(rect.right, cy + ry * handle, cx + rx * handle, rect.bottom, cx, rect.bottom)
        sink.cubicTo(cx - rx * handle, rect.bottom, rect.left, cy + ry * handle, rect.left, cy)
        sink.cubicTo(rect.left, cy - ry * handle, cx - rx * handle, rect.top, cx, rect.top)
        sink.close()
    }

    fun appendCross(sink: QrPathSink, rect: QrRect, armRatio: Float = 0.40f) {
        val w = rect.width
        val h = rect.height
        val armW = w * armRatio
        val armH = h * armRatio
        val cx = rect.centerX
        val cy = rect.centerY
        val r = minOf(armW, armH) * 0.25f
        sink.addRoundRect(cx - armW * 0.5f, rect.top, cx + armW * 0.5f, rect.bottom, r)
        sink.addRoundRect(rect.left, cy - armH * 0.5f, rect.right, cy + armH * 0.5f, r)
    }
}

private object CloverModuleShape : CustomModuleShape {
    override val id: String = "clover"
    override val displayName: String = "Clover"

    override fun appendModule(sink: QrPathSink, rect: QrRect, col: Int, row: Int, matrixSize: Int) {
        val cx = rect.centerX
        val cy = rect.centerY
        val r = minOf(rect.width, rect.height) * 0.28f
        val offset = minOf(rect.width, rect.height) * 0.20f
        sink.addOval(cx - r, cy - offset - r, cx + r, cy - offset + r)
        sink.addOval(cx - r, cy + offset - r, cx + r, cy + offset + r)
        sink.addOval(cx - offset - r, cy - r, cx - offset + r, cy + r)
        sink.addOval(cx + offset - r, cy - r, cx + offset + r, cy + r)
    }
}

private object OctagonGemModuleShape : CustomModuleShape {
    override val id: String = "octagon_gem"
    override val displayName: String = "Gem"

    override fun appendModule(sink: QrPathSink, rect: QrRect, col: Int, row: Int, matrixSize: Int) {
        val cut = minOf(rect.width, rect.height) * 0.28f
        sink.moveTo(rect.left + cut, rect.top)
        sink.lineTo(rect.right - cut, rect.top)
        sink.lineTo(rect.right, rect.top + cut)
        sink.lineTo(rect.right, rect.bottom - cut)
        sink.lineTo(rect.right - cut, rect.bottom)
        sink.lineTo(rect.left + cut, rect.bottom)
        sink.lineTo(rect.left, rect.bottom - cut)
        sink.lineTo(rect.left, rect.top + cut)
        sink.close()
    }
}

private object ShieldTileModuleShape : CustomModuleShape {
    override val id: String = "shield_tile"
    override val displayName: String = "Shield"

    override fun appendModule(sink: QrPathSink, rect: QrRect, col: Int, row: Int, matrixSize: Int) {
        val cx = rect.centerX
        val r = minOf(rect.width, rect.height) * 0.34f
        sink.moveTo(rect.left, rect.top + r)
        sink.quadTo(rect.left, rect.top, rect.left + r, rect.top)
        sink.lineTo(rect.right - r, rect.top)
        sink.quadTo(rect.right, rect.top, rect.right, rect.top + r)
        sink.lineTo(rect.right, rect.top + rect.height * 0.62f)
        sink.quadTo(rect.right, rect.bottom - rect.height * 0.1f, cx, rect.bottom)
        sink.quadTo(rect.left, rect.bottom - rect.height * 0.1f, rect.left, rect.top + rect.height * 0.62f)
        sink.close()
    }
}
