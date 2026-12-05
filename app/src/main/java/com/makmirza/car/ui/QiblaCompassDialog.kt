package com.makmirza.car.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.engines.QiblaEngine
import com.makmirza.car.services.TelemetrySnapshot
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassOverlay(
    isArabic: Boolean,
    accent: Color,
    cityName: String,
    activeLat: Double,
    activeLon: Double,
    telemetry: TelemetrySnapshot,
    onDismiss: () -> Unit
) {
    val qiblaBearing = remember(activeLat, activeLon) { QiblaEngine.bearingDegrees(activeLat, activeLon) }
    val distKm = remember(activeLat, activeLon) { QiblaEngine.distanceKm(activeLat, activeLon) }
    val heading = telemetry.compassAzimuthDeg
    val delta = QiblaEngine.shortestAngleDiff(qiblaBearing, heading)
    val aligned = abs(delta) <= 6f
    val ringColor = if (aligned) CockpitColors.Emerald else accent

    val cardinalPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE04070E))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .fillMaxHeight(0.86f)
                .glassCard(26.dp, 0.92f, ringColor.copy(alpha = 0.65f))
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight(0.95f)
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val r = size.minDimension * 0.48f
                        val center = Offset(cx, cy)

                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(Color(0xFF1A2334), Color(0xFF0C121D), Color(0xFF06090F)),
                                center = center,
                                radius = r
                            ),
                            radius = r,
                            center = center
                        )
                        drawCircle(
                            color = ringColor.copy(alpha = if (aligned) 0.9f else 0.45f),
                            radius = r,
                            center = center,
                            style = Stroke(width = if (aligned) 5f else 3f)
                        )

                        rotate(-heading, pivot = center) {
                            for (deg in 0 until 360 step 5) {
                                val rad = Math.toRadians(deg - 90.0)
                                val major = deg % 30 == 0
                                val outer = r * 0.95f
                                val inner = if (major) r * 0.84f else r * 0.90f
                                drawLine(
                                    color = if (deg == 0) CockpitColors.Crimson else if (major) Color(0xFFE2E8F0) else Color(0x5594A3B8),
                                    start = Offset(cx + inner * cos(rad).toFloat(), cy + inner * sin(rad).toFloat()),
                                    end = Offset(cx + outer * cos(rad).toFloat(), cy + outer * sin(rad).toFloat()),
                                    strokeWidth = if (deg == 0) 4.5f else if (major) 2.5f else 1.3f,
                                    cap = StrokeCap.Round
                                )
                            }

                            val labels = if (isArabic) listOf("ش", "ق", "ج", "غ") else listOf("N", "E", "S", "W")
                            val angles = listOf(0.0, 90.0, 180.0, 270.0)
                            cardinalPaint.textSize = r * 0.11f
                            for (i in 0..3) {
                                val rad = Math.toRadians(angles[i] - 90.0)
                                val tx = cx + (r * 0.72f) * cos(rad).toFloat()
                                val ty = cy + (r * 0.72f) * sin(rad).toFloat() + cardinalPaint.textSize * 0.36f
                                cardinalPaint.color = if (i == 0) 0xFFEF4444.toInt() else 0xFFE2E8F0.toInt()
                                drawContext.canvas.nativeCanvas.drawText(labels[i], tx, ty, cardinalPaint)
                            }
                        }

                        rotate(-heading, pivot = center) {
                            val northArrow = Path().apply {
                                moveTo(cx, cy - r * 0.80f)
                                lineTo(cx - r * 0.06f, cy - r * 0.50f)
                                lineTo(cx, cy - r * 0.56f)
                                lineTo(cx + r * 0.06f, cy - r * 0.50f)
                                close()
                            }
                            drawPath(northArrow, CockpitColors.Crimson)
                            drawLine(
                                color = CockpitColors.Crimson.copy(alpha = 0.75f),
                                start = Offset(cx, cy - r * 0.25f),
                                end = Offset(cx, cy - r * 0.56f),
                                strokeWidth = r * 0.022f,
                                cap = StrokeCap.Round
                            )
                        }

                        rotate(qiblaBearing - heading, pivot = center) {
                            val qColor = if (aligned) CockpitColors.Emerald else CockpitColors.Gold
                            drawLine(
                                color = qColor,
                                start = Offset(cx, cy - r * 0.24f),
                                end = Offset(cx, cy - r * 0.70f),
                                strokeWidth = r * 0.032f,
                                cap = StrokeCap.Round
                            )
                            val qHead = Path().apply {
                                moveTo(cx, cy - r * 0.86f)
                                lineTo(cx - r * 0.075f, cy - r * 0.66f)
                                lineTo(cx + r * 0.075f, cy - r * 0.66f)
                                close()
                            }
                            drawPath(qHead, qColor)

                            val kSize = r * 0.16f
                            val kLeft = cx - kSize * 0.5f
                            val kTop = cy - r * 0.64f
                            drawRoundRect(
                                color = Color(0xFF0A0A0D),
                                topLeft = Offset(kLeft, kTop),
                                size = Size(kSize, kSize),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            drawRoundRect(
                                color = CockpitColors.Gold,
                                topLeft = Offset(kLeft, kTop),
                                size = Size(kSize, kSize),
                                cornerRadius = CornerRadius(4f, 4f),
                                style = Stroke(width = 2.5f)
                            )
                            drawRect(
                                color = CockpitColors.Gold,
                                topLeft = Offset(kLeft + 2f, kTop + kSize * 0.26f),
                                size = Size(kSize - 4f, kSize * 0.16f)
                            )
                        }

                        drawCircle(
                            color = Color(0xCC0D1320),
                            radius = r * 0.21f,
                            center = center
                        )
                        drawCircle(
                            color = Color(0x55FFFFFF),
                            radius = r * 0.21f,
                            center = center,
                            style = Stroke(width = 2f)
                        )
                    }

                    Icon(
                        imageVector = Icons.Rounded.DirectionsCar,
                        contentDescription = null,
                        tint = CockpitColors.TextPrimary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, tint = ringColor, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isArabic) "بوصلة القبلة والشمال" else "Qibla & North Compass",
                            color = CockpitColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    QiblaMetricRow(
                        label = if (isArabic) "الموقع الحالي" else "Current City",
                        value = cityName,
                        color = CockpitColors.TextPrimary
                    )
                    QiblaMetricRow(
                        label = if (isArabic) "زاوية القبلة (الكعبة)" else "Qibla Bearing",
                        value = "${qiblaBearing.roundToInt()}°",
                        color = CockpitColors.Gold
                    )
                    QiblaMetricRow(
                        label = if (isArabic) "اتجاه المركبة الحالي" else "Live Heading",
                        value = "${heading.roundToInt()}°",
                        color = CockpitColors.Sky
                    )
                    QiblaMetricRow(
                        label = if (isArabic) "المسافة إلى الكعبة" else "Distance to Kaaba",
                        value = String.format(Locale.US, "%.0f %s", distKm, if (isArabic) "كم" else "km"),
                        color = CockpitColors.Emerald
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (aligned) CockpitColors.Emerald.copy(alpha = 0.20f) else Color(0x1CFFFFFF))
                        .border(1.dp, if (aligned) CockpitColors.Emerald else Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = when {
                            aligned -> if (isArabic) "✓ أنت متجه نحو القبلة تماماً" else "✓ Aligned directly with Qibla"
                            telemetry.hasCompassSensor -> if (isArabic) "الحساس المغناطيسي نشط • حرّك الجهاز للتحقق" else "Live Compass Sensor Active • Rotate unit to verify"
                            else -> if (isArabic) "لا يوجد حساس بوصلة داخلي • يعمل باتجاه حركة GPS" else "No built-in magnetometer • Uses live GPS driving heading"
                        },
                        color = if (aligned) CockpitColors.Emerald else CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(if (isArabic) "▲ أحمر: الشمال" else "▲ Red: North", color = CockpitColors.Crimson, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        Text(if (isArabic) "🕋 ذهبي: القبلة" else "🕋 Gold: Qibla", color = CockpitColors.Gold, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun QiblaMetricRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x18FFFFFF))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = CockpitColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}
