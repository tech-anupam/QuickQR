package dev.quickqr.anupam.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quickqr.anupam.util.LocalLowBatteryMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    onAnimationFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lowBattery = LocalLowBatteryMode.current

    val logoScale = remember { Animatable(0.76f) }
    val logoAlpha = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    var showWordmark by remember { mutableStateOf(false) }

    LaunchedEffect(lowBattery) {
        if (lowBattery) {
            logoScale.snapTo(1f)
            logoAlpha.snapTo(1f)
            rippleProgress.snapTo(1f)
            showWordmark = true
            delay(250)
            onAnimationFinished()
            return@LaunchedEffect
        }

        launch {
            logoAlpha.animateTo(1f, tween(220))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
        launch {
            delay(80)
            rippleProgress.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
        }

        delay(170)
        showWordmark = true
        delay(820)
        onAnimationFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .systemBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(160.dp),
                contentAlignment = Alignment.Center
            ) {
                val p = rippleProgress.value
                if (p > 0.01f && p < 0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = Color(0xFF6C47FF).copy(alpha = (1f - p) * 0.24f),
                            radius = size.minDimension * (0.28f + 0.22f * p),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                        .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = Color(0xFF6C47FF).copy(alpha = 0.25f))
                        .background(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF6C47FF), Color(0xFF3B28B0))
                            ),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(56.dp)) {
                        val s = size.minDimension
                        val u = s / 10f
                        val eyeOuter = u * 3.4f
                        val eyeInner = u * 1.4f
                        val stroke = Stroke(width = u * 0.72f)
                        val r = CornerRadius(u * 0.8f, u * 0.8f)

                        drawRoundRect(Color.White, Offset(u * 0.5f, u * 0.5f), Size(eyeOuter, eyeOuter), r, style = stroke)
                        drawRoundRect(Color.White, Offset(u * 1.5f, u * 1.5f), Size(eyeInner, eyeInner), CornerRadius(u * 0.3f, u * 0.3f))

                        drawRoundRect(Color.White, Offset(s - u * 3.9f, u * 0.5f), Size(eyeOuter, eyeOuter), r, style = stroke)
                        drawRoundRect(Color.White, Offset(s - u * 2.9f, u * 1.5f), Size(eyeInner, eyeInner), CornerRadius(u * 0.3f, u * 0.3f))

                        drawRoundRect(Color.White, Offset(u * 0.5f, s - u * 3.9f), Size(eyeOuter, eyeOuter), r, style = stroke)
                        drawRoundRect(Color.White, Offset(u * 1.5f, s - u * 2.9f), Size(eyeInner, eyeInner), CornerRadius(u * 0.3f, u * 0.3f))

                        drawRoundRect(Color(0xFF00C896), Offset(u * 5.8f, u * 5.8f), Size(u * 1.6f, u * 1.6f), CornerRadius(u * 0.5f, u * 0.5f))
                        drawRoundRect(Color(0xFFFF6B35), Offset(u * 7.8f, u * 7.8f), Size(u * 1.7f, u * 1.7f), CornerRadius(u * 0.6f, u * 0.6f))
                        drawRoundRect(Color.White.copy(alpha = 0.88f), Offset(u * 5.8f, u * 8.0f), Size(u * 1.4f, u * 1.4f), CornerRadius(u * 0.4f, u * 0.4f))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedVisibility(
                visible = showWordmark,
                enter = fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 3 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "QuickQR",
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF141224)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "QR Design Studio",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF5D5A73)
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFF2EEFF)
                    ) {
                        Text(
                            text = "DIGITAL CREATORS",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6C47FF),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
