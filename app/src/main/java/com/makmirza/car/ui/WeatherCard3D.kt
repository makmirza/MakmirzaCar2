package com.makmirza.car.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.engines.WeatherSnapshot
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun currentMoonPhaseFraction(nowMs: Long = System.currentTimeMillis()): Double {
    val refNewMoonMs = 947182440000.0
    val synodicMonthMs = 29.53058867 * 86_400_000.0
    return (((nowMs - refNewMoonMs) / synodicMonthMs) % 1.0 + 1.0) % 1.0
}

@Composable
fun WeatherCard3D(
    weather: WeatherSnapshot,
    cityName: String,
    isArabic: Boolean,
    glassAlpha: Float,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "wx3d")
    val drift by inf.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Reverse),
        label = "cloudDrift"
    )
    val rainPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "rainPhase"
    )
    val moonPhase = remember(weather.isDay) { currentMoonPhaseFraction() }
    val aqiColor = Color(weather.aqiColorHex())

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(20.dp, glassAlpha)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "الطقس الآن" else "Live Weather",
                    color = CockpitColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "${weather.tempC}°",
                        color = CockpitColors.TextPrimary,
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "  ${weather.highC}°/${weather.lowC}°",
                        color = CockpitColors.TextMuted,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
                Text(
                    text = weather.conditionText(isArabic) + "  •  " +
                        if (isArabic) "المحسوسة ${weather.feelsLikeC}°" else "Feels ${weather.feelsLikeC}°",
                    color = if (weather.isDay) CockpitColors.Gold else CockpitColors.Sky,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Canvas(modifier = Modifier.size(82.dp)) {
                val cx = size.width * 0.52f
                val cy = size.height * 0.44f
                val orbR = size.minDimension * 0.30f

                if (weather.isDay) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x66FBBF24), Color(0x00FBBF24)),
                            center = Offset(cx, cy),
                            radius = orbR * 1.9f
                        ),
                        radius = orbR * 1.9f,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFFFFFBEB), Color(0xFFFBBF24), Color(0xFFD97706)),
                            center = Offset(cx - orbR * 0.30f, cy - orbR * 0.30f),
                            radius = orbR * 1.35f
                        ),
                        radius = orbR,
                        center = Offset(cx, cy)
                    )
                } else {
                    val illum = ((1.0 - cos(moonPhase * 2.0 * PI)) * 0.5).toFloat().coerceIn(0.08f, 1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0x5538BDF8).copy(alpha = 0.35f * illum), Color(0x0038BDF8)),
                            center = Offset(cx, cy),
                            radius = orbR * 1.8f
                        ),
                        radius = orbR * 1.8f,
                        center = Offset(cx, cy)
                    )

                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(Color(0xFF233044), Color(0xFF101827), Color(0xFF070B14)),
                            center = Offset(cx, cy),
                            radius = orbR * 1.1f
                        ),
                        radius = orbR,
                        center = Offset(cx, cy)
                    )

                    val waxing = moonPhase < 0.5
                    val termFactor = cos(moonPhase * 2.0 * PI).toFloat()
                    val litPath = Path()
                    val steps = 36
                    for (i in 0..steps) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val c = cos(theta).toFloat()
                        val s = sin(theta).toFloat()
                        val x = if (waxing) cx + orbR * c else cx - orbR * c
                        val y = cy + orbR * s
                        if (i == 0) litPath.moveTo(x, y) else litPath.lineTo(x, y)
                    }
                    for (i in steps downTo 0) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val c = cos(theta).toFloat()
                        val s = sin(theta).toFloat()
                        val x = if (waxing) cx + orbR * termFactor * c else cx - orbR * termFactor * c
                        val y = cy + orbR * s
                        litPath.lineTo(x, y)
                    }
                    litPath.close()

                    clipPath(litPath) {
                        val hiX = if (waxing) cx + orbR * 0.25f else cx - orbR * 0.25f
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFFFFFDF5), Color(0xFFE2E8F0), Color(0xFF94A3B8)),
                                center = Offset(hiX, cy - orbR * 0.22f),
                                radius = orbR * 1.35f
                            ),
                            radius = orbR,
                            center = Offset(cx, cy)
                        )
                        drawCircle(Color(0x28475569), radius = orbR * 0.17f, center = Offset(cx + orbR * 0.24f, cy - orbR * 0.14f))
                        drawCircle(Color(0x22475569), radius = orbR * 0.13f, center = Offset(cx - orbR * 0.18f, cy + orbR * 0.22f))
                        drawCircle(Color(0x20475569), radius = orbR * 0.11f, center = Offset(cx + orbR * 0.08f, cy + orbR * 0.34f))
                    }
                }

                if (weather.isCloudy) {
                    val baseX = size.width * 0.44f + drift
                    val baseY = size.height * 0.66f
                    val cloudBrush = Brush.verticalGradient(
                        listOf(Color(0xEEFFFFFF), Color(0xCC94A3B8)),
                        startY = baseY - 20f,
                        endY = baseY + 16f
                    )
                    drawCircle(cloudBrush, radius = 15f, center = Offset(baseX - 16f, baseY + 2f))
                    drawCircle(cloudBrush, radius = 20f, center = Offset(baseX, baseY - 5f))
                    drawCircle(cloudBrush, radius = 14f, center = Offset(baseX + 18f, baseY + 2f))
                }

                if (weather.isRainy) {
                    for (i in 0..3) {
                        val rx = size.width * (0.28f + i * 0.15f)
                        val ry = size.height * (0.72f + ((rainPhase + i * 0.25f) % 1f) * 0.22f)
                        drawLine(
                            color = CockpitColors.Sky,
                            start = Offset(rx, ry),
                            end = Offset(rx - 4f, ry + 9f),
                            strokeWidth = 2.4f,
                            cap = StrokeCap.Round
                        )
                    }
                }

                if (weather.isHazy) {
                    for (i in 0..2) {
                        val hy = size.height * (0.68f + i * 0.10f)
                        drawLine(
                            color = Color(0x66CBD5E1),
                            start = Offset(size.width * 0.15f + drift, hy),
                            end = Offset(size.width * 0.85f + drift, hy),
                            strokeWidth = 2.8f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeatherMicroPill(
                label = if (isArabic) "مطر" else "Rain",
                value = "${weather.rainProb}%",
                color = CockpitColors.Sky,
                modifier = Modifier.weight(1f)
            )
            WeatherMicroPill(
                label = if (isArabic) "الهواء" else "AQI",
                value = weather.aqiLabel(isArabic),
                color = aqiColor,
                modifier = Modifier.weight(1.35f)
            )
            WeatherMicroPill(
                label = if (isArabic) "رطوبة" else "Hum",
                value = "${weather.humidity}%",
                color = CockpitColors.TextSecondary,
                modifier = Modifier.weight(0.95f)
            )
        }
    }
}

@Composable
private fun WeatherMicroPill(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x28000000))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label: ",
            color = CockpitColors.TextMuted,
            fontSize = 9.5.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
