package dev.quickqr.anupam.core.qr

import android.graphics.Path
import android.graphics.RectF
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path as ComposePath
import androidx.compose.ui.graphics.PathFillType
import java.util.Locale

data class QrRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

sealed interface QrPathCommand {
    data class MoveTo(val x: Float, val y: Float) : QrPathCommand
    data class LineTo(val x: Float, val y: Float) : QrPathCommand
    data class QuadTo(val cx: Float, val cy: Float, val x: Float, val y: Float) : QrPathCommand
    data class CubicTo(
        val c1x: Float,
        val c1y: Float,
        val c2x: Float,
        val c2y: Float,
        val x: Float,
        val y: Float
    ) : QrPathCommand
    data class AddRoundRect(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val tl: Float,
        val tr: Float,
        val br: Float,
        val bl: Float
    ) : QrPathCommand
    data class AddOval(val left: Float, val top: Float, val right: Float, val bottom: Float) : QrPathCommand
    data object Close : QrPathCommand
}

data class QrPathData(
    val commands: List<QrPathCommand>,
    val evenOdd: Boolean = false
) {
    fun toAndroidPath(
        scale: Float = 1f,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        out: Path = Path()
    ): Path {
        out.reset()
        out.fillType = if (evenOdd) Path.FillType.EVEN_ODD else Path.FillType.WINDING
        val rect = RectF()
        val radii = FloatArray(8)
        for (cmd in commands) {
            when (cmd) {
                is QrPathCommand.MoveTo -> out.moveTo(offsetX + cmd.x * scale, offsetY + cmd.y * scale)
                is QrPathCommand.LineTo -> out.lineTo(offsetX + cmd.x * scale, offsetY + cmd.y * scale)
                is QrPathCommand.QuadTo -> out.quadTo(
                    offsetX + cmd.cx * scale,
                    offsetY + cmd.cy * scale,
                    offsetX + cmd.x * scale,
                    offsetY + cmd.y * scale
                )
                is QrPathCommand.CubicTo -> out.cubicTo(
                    offsetX + cmd.c1x * scale,
                    offsetY + cmd.c1y * scale,
                    offsetX + cmd.c2x * scale,
                    offsetY + cmd.c2y * scale,
                    offsetX + cmd.x * scale,
                    offsetY + cmd.y * scale
                )
                is QrPathCommand.AddRoundRect -> {
                    rect.set(
                        offsetX + cmd.left * scale,
                        offsetY + cmd.top * scale,
                        offsetX + cmd.right * scale,
                        offsetY + cmd.bottom * scale
                    )
                    radii[0] = cmd.tl * scale
                    radii[1] = cmd.tl * scale
                    radii[2] = cmd.tr * scale
                    radii[3] = cmd.tr * scale
                    radii[4] = cmd.br * scale
                    radii[5] = cmd.br * scale
                    radii[6] = cmd.bl * scale
                    radii[7] = cmd.bl * scale
                    out.addRoundRect(rect, radii, Path.Direction.CW)
                }
                is QrPathCommand.AddOval -> {
                    rect.set(
                        offsetX + cmd.left * scale,
                        offsetY + cmd.top * scale,
                        offsetX + cmd.right * scale,
                        offsetY + cmd.bottom * scale
                    )
                    out.addOval(rect, Path.Direction.CW)
                }
                QrPathCommand.Close -> out.close()
            }
        }
        return out
    }

    fun toComposePath(
        scale: Float = 1f,
        offsetX: Float = 0f,
        offsetY: Float = 0f,
        out: ComposePath = ComposePath()
    ): ComposePath {
        out.reset()
        out.fillType = if (evenOdd) PathFillType.EvenOdd else PathFillType.NonZero
        for (cmd in commands) {
            when (cmd) {
                is QrPathCommand.MoveTo -> out.moveTo(offsetX + cmd.x * scale, offsetY + cmd.y * scale)
                is QrPathCommand.LineTo -> out.lineTo(offsetX + cmd.x * scale, offsetY + cmd.y * scale)
                is QrPathCommand.QuadTo -> out.quadraticTo(
                    offsetX + cmd.cx * scale,
                    offsetY + cmd.cy * scale,
                    offsetX + cmd.x * scale,
                    offsetY + cmd.y * scale
                )
                is QrPathCommand.CubicTo -> out.cubicTo(
                    offsetX + cmd.c1x * scale,
                    offsetY + cmd.c1y * scale,
                    offsetX + cmd.c2x * scale,
                    offsetY + cmd.c2y * scale,
                    offsetX + cmd.x * scale,
                    offsetY + cmd.y * scale
                )
                is QrPathCommand.AddRoundRect -> {
                    out.addRoundRect(
                        RoundRect(
                            rect = Rect(
                                offsetX + cmd.left * scale,
                                offsetY + cmd.top * scale,
                                offsetX + cmd.right * scale,
                                offsetY + cmd.bottom * scale
                            ),
                            topLeft = CornerRadius(cmd.tl * scale, cmd.tl * scale),
                            topRight = CornerRadius(cmd.tr * scale, cmd.tr * scale),
                            bottomRight = CornerRadius(cmd.br * scale, cmd.br * scale),
                            bottomLeft = CornerRadius(cmd.bl * scale, cmd.bl * scale)
                        )
                    )
                }
                is QrPathCommand.AddOval -> {
                    out.addOval(
                        Rect(
                            offsetX + cmd.left * scale,
                            offsetY + cmd.top * scale,
                            offsetX + cmd.right * scale,
                            offsetY + cmd.bottom * scale
                        )
                    )
                }
                QrPathCommand.Close -> out.close()
            }
        }
        return out
    }

    fun toSvgPathData(
        scale: Float = 1f,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ): String {
        val sb = StringBuilder(commands.size * 18)
        for (cmd in commands) {
            when (cmd) {
                is QrPathCommand.MoveTo -> {
                    sb.append('M').append(fmt(offsetX + cmd.x * scale)).append(',').append(fmt(offsetY + cmd.y * scale)).append(' ')
                }
                is QrPathCommand.LineTo -> {
                    sb.append('L').append(fmt(offsetX + cmd.x * scale)).append(',').append(fmt(offsetY + cmd.y * scale)).append(' ')
                }
                is QrPathCommand.QuadTo -> {
                    sb.append('Q').append(fmt(offsetX + cmd.cx * scale)).append(',').append(fmt(offsetY + cmd.cy * scale)).append(' ')
                        .append(fmt(offsetX + cmd.x * scale)).append(',').append(fmt(offsetY + cmd.y * scale)).append(' ')
                }
                is QrPathCommand.CubicTo -> {
                    sb.append('C').append(fmt(offsetX + cmd.c1x * scale)).append(',').append(fmt(offsetY + cmd.c1y * scale)).append(' ')
                        .append(fmt(offsetX + cmd.c2x * scale)).append(',').append(fmt(offsetY + cmd.c2y * scale)).append(' ')
                        .append(fmt(offsetX + cmd.x * scale)).append(',').append(fmt(offsetY + cmd.y * scale)).append(' ')
                }
                is QrPathCommand.AddRoundRect -> appendRoundRectSvg(sb, cmd, scale, offsetX, offsetY)
                is QrPathCommand.AddOval -> appendOvalSvg(sb, cmd, scale, offsetX, offsetY)
                QrPathCommand.Close -> sb.append("Z ")
            }
        }
        return sb.toString().trim()
    }

    private fun appendRoundRectSvg(
        sb: StringBuilder,
        r: QrPathCommand.AddRoundRect,
        scale: Float,
        ox: Float,
        oy: Float
    ) {
        val l = ox + r.left * scale
        val t = oy + r.top * scale
        val ri = ox + r.right * scale
        val b = oy + r.bottom * scale
        val w = ri - l
        val h = b - t
        val maxR = minOf(w, h) * 0.5f
        val tl = (r.tl * scale).coerceIn(0f, maxR)
        val tr = (r.tr * scale).coerceIn(0f, maxR)
        val br = (r.br * scale).coerceIn(0f, maxR)
        val bl = (r.bl * scale).coerceIn(0f, maxR)
        val k = 0.55228475f

        sb.append('M').append(fmt(l + tl)).append(',').append(fmt(t)).append(' ')
        sb.append('L').append(fmt(ri - tr)).append(',').append(fmt(t)).append(' ')
        if (tr > 0f) {
            sb.append('C').append(fmt(ri - tr + tr * k)).append(',').append(fmt(t)).append(' ')
                .append(fmt(ri)).append(',').append(fmt(t + tr - tr * k)).append(' ')
                .append(fmt(ri)).append(',').append(fmt(t + tr)).append(' ')
        }
        sb.append('L').append(fmt(ri)).append(',').append(fmt(b - br)).append(' ')
        if (br > 0f) {
            sb.append('C').append(fmt(ri)).append(',').append(fmt(b - br + br * k)).append(' ')
                .append(fmt(ri - br + br * k)).append(',').append(fmt(b)).append(' ')
                .append(fmt(ri - br)).append(',').append(fmt(b)).append(' ')
        }
        sb.append('L').append(fmt(l + bl)).append(',').append(fmt(b)).append(' ')
        if (bl > 0f) {
            sb.append('C').append(fmt(l + bl - bl * k)).append(',').append(fmt(b)).append(' ')
                .append(fmt(l)).append(',').append(fmt(b - bl + bl * k)).append(' ')
                .append(fmt(l)).append(',').append(fmt(b - bl)).append(' ')
        }
        sb.append('L').append(fmt(l)).append(',').append(fmt(t + tl)).append(' ')
        if (tl > 0f) {
            sb.append('C').append(fmt(l)).append(',').append(fmt(t + tl - tl * k)).append(' ')
                .append(fmt(l + tl - tl * k)).append(',').append(fmt(t)).append(' ')
                .append(fmt(l + tl)).append(',').append(fmt(t)).append(' ')
        }
        sb.append("Z ")
    }

    private fun appendOvalSvg(
        sb: StringBuilder,
        o: QrPathCommand.AddOval,
        scale: Float,
        ox: Float,
        oy: Float
    ) {
        val l = ox + o.left * scale
        val t = oy + o.top * scale
        val r = ox + o.right * scale
        val b = oy + o.bottom * scale
        val cx = (l + r) * 0.5f
        val cy = (t + b) * 0.5f
        val rx = (r - l) * 0.5f
        val ry = (b - t) * 0.5f
        val kx = rx * 0.55228475f
        val ky = ry * 0.55228475f
        sb.append('M').append(fmt(cx)).append(',').append(fmt(t)).append(' ')
        sb.append('C').append(fmt(cx + kx)).append(',').append(fmt(t)).append(' ')
            .append(fmt(r)).append(',').append(fmt(cy - ky)).append(' ')
            .append(fmt(r)).append(',').append(fmt(cy)).append(' ')
        sb.append('C').append(fmt(r)).append(',').append(fmt(cy + ky)).append(' ')
            .append(fmt(cx + kx)).append(',').append(fmt(b)).append(' ')
            .append(fmt(cx)).append(',').append(fmt(b)).append(' ')
        sb.append('C').append(fmt(cx - kx)).append(',').append(fmt(b)).append(' ')
            .append(fmt(l)).append(',').append(fmt(cy + ky)).append(' ')
            .append(fmt(l)).append(',').append(fmt(cy)).append(' ')
        sb.append('C').append(fmt(l)).append(',').append(fmt(cy - ky)).append(' ')
            .append(fmt(cx - kx)).append(',').append(fmt(t)).append(' ')
            .append(fmt(cx)).append(',').append(fmt(t)).append(' ')
        sb.append("Z ")
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
}

class QrPathSink {
    private val commands = mutableListOf<QrPathCommand>()

    fun moveTo(x: Float, y: Float) {
        commands.add(QrPathCommand.MoveTo(x, y))
    }

    fun lineTo(x: Float, y: Float) {
        commands.add(QrPathCommand.LineTo(x, y))
    }

    fun quadTo(cx: Float, cy: Float, x: Float, y: Float) {
        commands.add(QrPathCommand.QuadTo(cx, cy, x, y))
    }

    fun cubicTo(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) {
        commands.add(QrPathCommand.CubicTo(c1x, c1y, c2x, c2y, x, y))
    }

    fun addRoundRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        tl: Float,
        tr: Float = tl,
        br: Float = tl,
        bl: Float = tl
    ) {
        commands.add(QrPathCommand.AddRoundRect(left, top, right, bottom, tl, tr, br, bl))
    }

    fun addRect(left: Float, top: Float, right: Float, bottom: Float) {
        commands.add(QrPathCommand.AddRoundRect(left, top, right, bottom, 0f, 0f, 0f, 0f))
    }

    fun addOval(left: Float, top: Float, right: Float, bottom: Float) {
        commands.add(QrPathCommand.AddOval(left, top, right, bottom))
    }

    fun close() {
        commands.add(QrPathCommand.Close)
    }

    fun build(evenOdd: Boolean = false): QrPathData = QrPathData(commands.toList(), evenOdd)
}
