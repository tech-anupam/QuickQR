package dev.quickqr.anupam.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class FolderColorScheme(
    val backTop: Color,
    val backBottom: Color,
    val frontTop: Color,
    val frontBottom: Color,
    val glow: Color
)

object FolderPalettes {
    val all: List<FolderColorScheme> = listOf(
        FolderColorScheme(
            backTop = Color(0xFFF05228),
            backBottom = Color(0xFFD63B13),
            frontTop = Color(0xFFF88A66),
            frontBottom = Color(0xFFEA5B32),
            glow = Color(0xFFF05228)
        ),
        FolderColorScheme(
            backTop = Color(0xFF6C47FF),
            backBottom = Color(0xFF4F2EE0),
            frontTop = Color(0xFF9F87FF),
            frontBottom = Color(0xFF6C47FF),
            glow = Color(0xFF6C47FF)
        ),
        FolderColorScheme(
            backTop = Color(0xFF0284C7),
            backBottom = Color(0xFF0369A1),
            frontTop = Color(0xFF54B6EB),
            frontBottom = Color(0xFF0284C7),
            glow = Color(0xFF0284C7)
        ),
        FolderColorScheme(
            backTop = Color(0xFF059669),
            backBottom = Color(0xFF047857),
            frontTop = Color(0xFF4ADEA8),
            frontBottom = Color(0xFF059669),
            glow = Color(0xFF059669)
        ),
        FolderColorScheme(
            backTop = Color(0xFFE11D48),
            backBottom = Color(0xFFBE123C),
            frontTop = Color(0xFFFB7185),
            frontBottom = Color(0xFFE11D48),
            glow = Color(0xFFE11D48)
        ),
        FolderColorScheme(
            backTop = Color(0xFFD97706),
            backBottom = Color(0xFFB45309),
            frontTop = Color(0xFFFBBF24),
            frontBottom = Color(0xFFD97706),
            glow = Color(0xFFD97706)
        )
    )

    fun forIndex(index: Int): FolderColorScheme = all[index.mod(all.size)]
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LayeredFolderCard(
    title: String,
    count: Int,
    selected: Boolean,
    palette: FolderColorScheme,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeIcon: ImageVector = Icons.Filled.Settings
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.04f else 0.97f,
        animationSpec = spring(dampingRatio = 0.72f),
        label = "folder_scale"
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .width(124.dp)
            .height(106.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (selected) 1f else 0.90f
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .align(Alignment.BottomCenter)
        ) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.glow.copy(alpha = if (selected) 0.44f else 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.2f),
                    radius = size.width * 0.52f
                ),
                center = Offset(size.width * 0.5f, size.height * 0.25f),
                radius = size.width * 0.52f
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .align(Alignment.TopCenter)
                .then(
                    if (selected) {
                        Modifier.border(2.dp, Color.White, shape)
                    } else {
                        Modifier
                    }
                )
                .clip(shape)
                .combinedClickable(onClick = onClick, onLongClick = onLongClick)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val backR = 18.dp.toPx()

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(palette.backTop, palette.backBottom)),
                    topLeft = Offset.Zero,
                    size = Size(w, h),
                    cornerRadius = CornerRadius(backR, backR)
                )

                if (count > 0) {
                    val sheet2W = w * 0.44f
                    val sheet2H = h * 0.56f
                    val sheet2X = w * 0.36f
                    val sheet2Y = h * 0.13f
                    rotate(degrees = 6f, pivot = Offset(sheet2X + sheet2W / 2f, sheet2Y + sheet2H)) {
                        drawRoundRect(
                            color = Color(0xFFEFF3F8),
                            topLeft = Offset(sheet2X, sheet2Y),
                            size = Size(sheet2W, sheet2H),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        )
                    }

                    val sheet1W = w * 0.48f
                    val sheet1H = h * 0.58f
                    val sheet1X = w * 0.20f
                    val sheet1Y = h * 0.08f
                    rotate(degrees = -7f, pivot = Offset(sheet1X + sheet1W / 2f, sheet1Y + sheet1H)) {
                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.08f),
                            topLeft = Offset(sheet1X, sheet1Y + 2.dp.toPx()),
                            size = Size(sheet1W, sheet1H),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        )
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(sheet1X, sheet1Y),
                            size = Size(sheet1W, sheet1H),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        )
                        val lineColor = Color(0xFFD6DCE5)
                        drawRoundRect(
                            color = lineColor,
                            topLeft = Offset(sheet1X + 8.dp.toPx(), sheet1Y + 8.dp.toPx()),
                            size = Size(sheet1W * 0.55f, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                        drawRoundRect(
                            color = lineColor,
                            topLeft = Offset(sheet1X + 8.dp.toPx(), sheet1Y + 14.dp.toPx()),
                            size = Size(sheet1W * 0.38f, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                } else {
                    val emptyW = w * 0.44f
                    val emptyH = h * 0.48f
                    val emptyX = w * 0.28f
                    val emptyY = h * 0.14f
                    rotate(degrees = -4f, pivot = Offset(emptyX + emptyW / 2f, emptyY + emptyH)) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.55f),
                            topLeft = Offset(emptyX, emptyY),
                            size = Size(emptyW, emptyH),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                        )
                    }
                }

                val leftY = h * 0.30f
                val rightY = h * 0.39f
                val cornerPx = 18.dp.toPx()
                val shoulderPx = 14.dp.toPx()

                val pocketPath = Path().apply {
                    moveTo(0f, leftY + shoulderPx)
                    quadraticTo(0f, leftY, shoulderPx, leftY)
                    lineTo(w * 0.25f, leftY)
                    cubicTo(w * 0.33f, leftY, w * 0.37f, rightY, w * 0.45f, rightY)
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
                        colors = listOf(
                            palette.frontTop.copy(alpha = 0.74f),
                            palette.frontBottom.copy(alpha = 0.94f)
                        ),
                        startY = leftY,
                        endY = h
                    )
                )

                drawPath(
                    path = pocketPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.38f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.05f)
                        ),
                        start = Offset(0f, leftY),
                        end = Offset(w, h)
                    )
                )

                val topEdgePath = Path().apply {
                    moveTo(0f, leftY + shoulderPx)
                    quadraticTo(0f, leftY, shoulderPx, leftY)
                    lineTo(w * 0.25f, leftY)
                    cubicTo(w * 0.33f, leftY, w * 0.37f, rightY, w * 0.45f, rightY)
                    lineTo(w - shoulderPx, rightY)
                    quadraticTo(w, rightY, w, rightY + shoulderPx)
                }
                drawPath(
                    path = topEdgePath,
                    color = Color.White.copy(alpha = 0.65f),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 10.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (count == 1) "1 item" else "$count items",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        maxLines = 1
                    )
                }
                Icon(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun NewFolderLayeredCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val baseSlate = MaterialTheme.colorScheme.surfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .width(116.dp)
            .height(106.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp)
                .align(Alignment.TopCenter)
                .clip(shape)
                .background(baseSlate.copy(alpha = 0.55f))
                .border(1.2.dp, primary.copy(alpha = 0.35f), shape)
                .clickable(onClick = onClick)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val leftY = h * 0.30f
                val rightY = h * 0.39f
                val cornerPx = 18.dp.toPx()
                val shoulderPx = 14.dp.toPx()

                val pocketPath = Path().apply {
                    moveTo(0f, leftY + shoulderPx)
                    quadraticTo(0f, leftY, shoulderPx, leftY)
                    lineTo(w * 0.25f, leftY)
                    cubicTo(w * 0.33f, leftY, w * 0.37f, rightY, w * 0.45f, rightY)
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
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "New Folder",
                    tint = primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "New Folder",
                    color = primary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
    }
}
