package dev.quickqr.anupam.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quickqr.anupam.core.model.QrType
import dev.quickqr.anupam.core.qr.QrSvgCatalog
import dev.quickqr.anupam.core.qr.QrSvgIconDef
import dev.quickqr.anupam.core.qr.SvgPrimitive

@Composable
fun QrSvgIcon(
    iconDef: QrSvgIconDef,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val parsedPaths = remember(iconDef.key) {
        iconDef.elements.mapNotNull { elem ->
            if (elem is SvgPrimitive.PathCmd) {
                elem.d to runCatching { PathParser().parsePathString(elem.d).toPath() }.getOrElse { Path() }
            } else {
                null
            }
        }.toMap()
    }

    Canvas(modifier = modifier) {
        val factor = minOf(size.width, size.height) / 24f
        val ox = (size.width - 24f * factor) * 0.5f
        val oy = (size.height - 24f * factor) * 0.5f
        val stroke = Stroke(width = 2.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        translate(left = ox, top = oy) {
            scale(scale = factor, pivot = Offset.Zero) {
                iconDef.elements.forEach { elem ->
                    when (elem) {
                        is SvgPrimitive.PathCmd -> {
                            val path = parsedPaths[elem.d] ?: return@forEach
                            if (iconDef.filled) {
                                drawPath(path = path, color = tint)
                            } else {
                                drawPath(path = path, color = tint, style = stroke)
                            }
                        }
                        is SvgPrimitive.CircleCmd -> {
                            if (iconDef.filled) {
                                drawCircle(color = tint, radius = elem.r, center = Offset(elem.cx, elem.cy))
                            } else {
                                drawCircle(color = tint, radius = elem.r, center = Offset(elem.cx, elem.cy), style = stroke)
                            }
                        }
                        is SvgPrimitive.RectCmd -> {
                            if (iconDef.filled) {
                                drawRoundRect(
                                    color = tint,
                                    topLeft = Offset(elem.x, elem.y),
                                    size = Size(elem.w, elem.h),
                                    cornerRadius = CornerRadius(elem.rx, elem.rx)
                                )
                            } else {
                                drawRoundRect(
                                    color = tint,
                                    topLeft = Offset(elem.x, elem.y),
                                    size = Size(elem.w, elem.h),
                                    cornerRadius = CornerRadius(elem.rx, elem.rx),
                                    style = stroke
                                )
                            }
                        }
                        is SvgPrimitive.LineCmd -> {
                            drawLine(
                                color = tint,
                                start = Offset(elem.x1, elem.y1),
                                end = Offset(elem.x2, elem.y2),
                                strokeWidth = 2.15f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LayeredSvgPocketBadge(
    iconDef: QrSvgIconDef,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(iconDef.brandColor),
    enabled: Boolean = true,
    pocketLabel: String? = null,
    size: Dp = 64.dp
) {
    val backTop = if (enabled) accentColor else Color(0xFFCBD5E1)
    val backBottom = if (enabled) lerp(accentColor, Color.Black, 0.22f) else Color(0xFF94A3B8)
    val frontTop = if (enabled) lerp(accentColor, Color.White, 0.34f) else Color(0xFFE2E8F0)
    val frontBottom = if (enabled) lerp(accentColor, Color.Black, 0.06f) else Color(0xFFCBD5E1)
    val iconTint = if (enabled) accentColor else Color(0xFF64748B)
    val shape = RoundedCornerShape(size * 0.24f)

    Box(
        modifier = modifier
            .width(size * 1.12f)
            .height(size)
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cornerPx = h * 0.24f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(backTop, backBottom)),
                topLeft = Offset.Zero,
                size = Size(w, h),
                cornerRadius = CornerRadius(cornerPx, cornerPx)
            )

            val sheet2W = w * 0.42f
            val sheet2H = h * 0.56f
            val sheet2X = w * 0.44f
            val sheet2Y = h * 0.14f
            rotate(degrees = 7f, pivot = Offset(sheet2X + sheet2W / 2f, sheet2Y + sheet2H)) {
                drawRoundRect(
                    color = if (enabled) Color(0xFFF1F5F9) else Color(0xFFE2E8F0),
                    topLeft = Offset(sheet2X, sheet2Y),
                    size = Size(sheet2W, sheet2H),
                    cornerRadius = CornerRadius(h * 0.10f, h * 0.10f)
                )
            }

            val sheet1W = w * 0.54f
            val sheet1H = h * 0.62f
            val sheet1X = w * 0.18f
            val sheet1Y = h * 0.07f
            rotate(degrees = -5f, pivot = Offset(sheet1X + sheet1W / 2f, sheet1Y + sheet1H)) {
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.09f),
                    topLeft = Offset(sheet1X, sheet1Y + 2f),
                    size = Size(sheet1W, sheet1H),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f)
                )
                drawRoundRect(
                    color = if (enabled) Color.White else Color(0xFFF8FAFC),
                    topLeft = Offset(sheet1X, sheet1Y),
                    size = Size(sheet1W, sheet1H),
                    cornerRadius = CornerRadius(h * 0.11f, h * 0.11f)
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = size * 0.22f, top = size * 0.12f)
                .size(size * 0.36f),
            contentAlignment = Alignment.Center
        ) {
            QrSvgIcon(
                iconDef = iconDef,
                tint = iconTint,
                modifier = Modifier.fillMaxSize()
            )
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val leftY = h * 0.44f
            val rightY = h * 0.54f
            val cornerPx = h * 0.24f
            val shoulderPx = h * 0.16f

            val pocketPath = Path().apply {
                moveTo(0f, leftY + shoulderPx)
                quadraticTo(0f, leftY, shoulderPx, leftY)
                lineTo(w * 0.25f, leftY)
                cubicTo(w * 0.34f, leftY, w * 0.38f, rightY, w * 0.47f, rightY)
                lineTo(w - shoulderPx, rightY)
                quadraticTo(w, rightY, w, rightY + shoulderPx)
                lineTo(w, h - cornerPx)
                quadraticTo(w, h, w - cornerPx, h)
                lineTo(cornerPx, h)
                quadraticTo(0f, h, 0f, h - cornerPx)
                close()
            }

            drawPath(
                path = pocketPath,
                brush = Brush.verticalGradient(
                    colors = listOf(frontTop.copy(alpha = 0.78f), frontBottom.copy(alpha = 0.94f)),
                    startY = leftY,
                    endY = h
                )
            )

            drawPath(
                path = pocketPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.36f), Color.Transparent),
                    start = Offset(0f, leftY),
                    end = Offset(w, h)
                )
            )

            val lipPath = Path().apply {
                moveTo(0f, leftY + shoulderPx)
                quadraticTo(0f, leftY, shoulderPx, leftY)
                lineTo(w * 0.25f, leftY)
                cubicTo(w * 0.34f, leftY, w * 0.38f, rightY, w * 0.47f, rightY)
                lineTo(w - shoulderPx, rightY)
                quadraticTo(w, rightY, w, rightY + shoulderPx)
            }
            drawPath(
                path = lipPath,
                color = Color.White.copy(alpha = if (enabled) 0.72f else 0.45f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        if (!pocketLabel.isNullOrBlank()) {
            Text(
                text = pocketLabel,
                color = if (enabled) Color.White else Color(0xFF475569),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = (-7).dp, y = (-6).dp)
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = if (enabled) 0.7f else 0.4f))
            )
        }
    }
}

@Composable
fun QrTypeBadge(
    type: QrType,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp
) {
    val iconDef = remember(type) { QrSvgCatalog.forQrType(type) }
    val accent = Color(iconDef.brandColor)
    val shape = RoundedCornerShape(size * 0.30f)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.24f), shape),
        contentAlignment = Alignment.Center
    ) {
        QrSvgIcon(
            iconDef = iconDef,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}
