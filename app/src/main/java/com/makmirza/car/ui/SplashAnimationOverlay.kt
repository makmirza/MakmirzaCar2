package com.makmirza.car.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

@Composable
fun SplashAnimationOverlay(
    carName: String,
    accent: Color,
    onFinished: () -> Unit
) {
    val ringSweep = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val rootAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        ringSweep.animateTo(360f, animationSpec = tween(1050, easing = FastOutSlowInEasing))
        textAlpha.animateTo(1f, animationSpec = tween(550))
        delay(750L)
        rootAlpha.animateTo(0f, animationSpec = tween(420))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(rootAlpha.value)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF151E30), Color(0xFF070B14), Color(0xFF03050A))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    drawArc(
                        color = Color(0x22FFFFFF),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(stroke)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(listOf(accent, CockpitColors.Crimson, accent)),
                        startAngle = -90f,
                        sweepAngle = ringSweep.value,
                        useCenter = false,
                        topLeft = Offset(stroke, stroke),
                        size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "M",
                    color = CockpitColors.TextPrimary,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.alpha((ringSweep.value / 180f).coerceIn(0f, 1f))
                )
            }

            Spacer(Modifier.height(20.dp))

            Text(
                text = "makmirzaCar",
                color = CockpitColors.TextPrimary,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$carName  •  2.0",
                color = accent,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 3.sp,
                modifier = Modifier.alpha(textAlpha.value)
            )
        }
    }
}
