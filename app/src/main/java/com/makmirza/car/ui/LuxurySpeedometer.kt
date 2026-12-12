package com.makmirza.car.ui
import com.makmirza.car.services.SpeedSignalFilter
import androidx.compose.runtime.collectAsState

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.services.TelemetrySnapshot
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LuxurySpeedometer(
    telemetry: TelemetrySnapshot,
    accent: Color,
    speedLimitKmh: Int,
    useMph: Boolean,
    isArabic: Boolean,
    largeMode: Boolean = false,
    onResetTrip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gpsSignal by SpeedSignalFilter.signalState.collectAsState()

    var teleMode by remember { mutableIntStateOf(0) }
    val displaySpeed = if (useMph) telemetry.speedKmh * 0.621371f else telemetry.speedKmh
    val maxScale = if (useMph) 160f else 240f
    val animatedSpeed by animateFloatAsState(
        targetValue = displaySpeed.coerceIn(0f, maxScale),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "speedNeedle"
    )
    val isOverspeed = telemetry.speedKmh >= speedLimitKmh
    val activeAccent = if (isOverspeed) CockpitColors.Crimson else accent

    val unitText = if (useMph) "MPH" else if (isArabic) "كم/س" else "KM/H"
    val teleText = when (teleMode) {
        0 -> {
            val maxDisp = if (useMph) telemetry.maxSpeedKmh * 0.621371f else telemetry.maxSpeedKmh
            val tripDisp = if (useMph) telemetry.tripKm * 0.621371f else telemetry.tripKm
            val dUnit = if (useMph) "mi" else if (isArabic) "كم" else "km"
            if (isArabic) {
                String.format(Locale.US, "الرحلة %.1f %s · الأقصى %d", tripDisp, dUnit, maxDisp.roundToInt())
            } else {
                String.format(Locale.US, "TRIP %.1f %s · MAX %d", tripDisp, dUnit, maxDisp.roundToInt())
            }
        }
        1 -> {
            val hdg = if (telemetry.bearing >= 0f) String.format(Locale.US, "%03d°", telemetry.bearing.roundToInt()) else "---°"
            val alt = if (!telemetry.altitudeM.isNaN()) "${telemetry.altitudeM.roundToInt()}m" else "--m"
            if (isArabic) "الاتجاه $hdg · الارتفاع $alt" else "HDG $hdg · ALT $alt"
        }
        else -> {
            val p = telemetry.pitchDeg.roundToInt()
            val r = telemetry.rollDeg.roundToInt()
            if (isArabic) "الميل الطولي ${p}° · الجانبي ${r}°" else "PITCH ${p}° · ROLL ${r}°"
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val dialDp = minOf(maxWidth, maxHeight)
        val dVal = dialDp.value
        val speedSp = (dVal * if (largeMode) 0.24f else 0.25f).coerceIn(36f, 96f).sp
        val unitSp = (dVal * 0.056f).coerceIn(11f, 20f).sp
        val teleSp = (dVal * 0.048f).coerceIn(10f, 16f).sp

        Box(
            modifier = Modifier
                .size(dialDp)
                .combinedClickable(
                    onClick = { teleMode = (teleMode + 1) % 3 },
                    onLongClick = onResetTrip
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val r = size.minDimension * 0.492f

                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color(0xFF2B313C), Color(0xFFC8D0DC), Color(0xFF475161),
                            Color(0xFF151922), Color(0xFFB5BECA), Color(0xFF2B313C)
                        ),
                        center = Offset(cx, cy)
                    ),
                    radius = r,
                    center = Offset(cx, cy)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF1D2432), Color(0xFF0E131D), Color(0xFF06080E)),
                        center = Offset(cx, cy - r * 0.1f),
                        radius = r * 0.94f
                    ),
                    radius = r * 0.945f,
                    center = Offset(cx, cy)
                )

                if (isOverspeed) {
                    drawCircle(
                        color = CockpitColors.Crimson.copy(alpha = 0.28f),
                        radius = r * 0.92f,
                        center = Offset(cx, cy),
                        style = Stroke(width = r * 0.06f)
                    )
                }

                val startAngle = 135f
                val sweepTotal = 270f
                val arcRadius = r * 0.81f
                val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

                drawArc(
                    color = Color(0x28FFFFFF),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = r * 0.065f, cap = StrokeCap.Round)
                )

                val ratio = (animatedSpeed / maxScale).coerceIn(0f, 1f)
                if (ratio > 0.005f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(CockpitColors.Sky, activeAccent, CockpitColors.Crimson),
                            center = Offset(cx, cy)
                        ),
                        startAngle = startAngle,
                        sweepAngle = sweepTotal * ratio,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = r * 0.065f, cap = StrokeCap.Round)
                    )
                }

                val tickCount = 48
                for (i in 0..tickCount) {
                    val frac = i / tickCount.toFloat()
                    val deg = startAngle + frac * sweepTotal
                    val rad = Math.toRadians(deg.toDouble())
                    val major = i % 4 == 0
                    val outer = r * 0.90f
                    val inner = if (major) r * 0.78f else r * 0.84f
                    val speedAtTick = frac * maxScale
                    val limDisp = if (useMph) speedLimitKmh * 0.621371f else speedLimitKmh.toFloat()
                    val tickCol = when {
                        speedAtTick >= limDisp -> CockpitColors.Crimson
                        major -> Color(0xFFE2E8F0)
                        else -> Color(0x6694A3B8)
                    }
                    drawLine(
                        color = tickCol,
                        start = Offset(cx + inner * cos(rad).toFloat(), cy + inner * sin(rad).toFloat()),
                        end = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                        strokeWidth = if (major) r * 0.018f else r * 0.010f,
                        cap = StrokeCap.Round
                    )
                }

                val needleRad = Math.toRadians((startAngle + ratio * sweepTotal).toDouble())
                val tip = Offset(
                    cx + (r * 0.73f) * cos(needleRad).toFloat(),
                    cy + (r * 0.73f) * sin(needleRad).toFloat()
                )
                val tail = Offset(
                    cx - (r * 0.14f) * cos(needleRad).toFloat(),
                    cy - (r * 0.14f) * sin(needleRad).toFloat()
                )
                drawLine(
                    color = CockpitColors.Crimson,
                    start = tail,
                    end = tip,
                    strokeWidth = r * 0.024f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = Color(0xFFE5EAF2), radius = r * 0.048f, center = Offset(cx, cy))
                drawCircle(color = activeAccent, radius = r * 0.025f, center = Offset(cx, cy))
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = dialDp * 0.24f)
            ) {
                Text(
                    text = displaySpeed.roundToInt().toString(),
                    color = if (isOverspeed) CockpitColors.Crimson else CockpitColors.TextPrimary,
                    fontSize = speedSp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = unitText,
                    color = CockpitColors.TextSecondary,
                    fontSize = unitSp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(dialDp * 0.025f))
                Text(
                    text = teleText,
                    color = activeAccent,
                    fontSize = teleSp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x66000000))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    
        if (gpsSignal.hasFix) {
            val badgeCol = when {
                gpsSignal.isCoasting -> CockpitColors.Gold
                gpsSignal.accuracyM in 0f..14f -> CockpitColors.Emerald
                else -> CockpitColors.Sky
            }
            val badgeTxt = when {
                gpsSignal.isCoasting -> if (isArabic) "ثبات الإشارة" else "COAST"
                gpsSignal.accuracyM > 0f -> "GPS ±${gpsSignal.accuracyM.toInt()}m"
                else -> "GPS"
            }
            Text(
                text = badgeTxt,
                color = badgeCol,
                fontSize = if (largeMode) 10.sp else 8.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (largeMode) 10.dp else 4.dp)
            )
        }
}
}
