package com.makmirza.car.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MiniTiltGauge(
    pitchDeg: Float,
    rollDeg: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val severity = maxOf(abs(rollDeg), abs(pitchDeg))
    val ringColor = when {
        severity >= 25f -> CockpitColors.Crimson
        severity >= 14f -> CockpitColors.Gold
        else -> CockpitColors.Sky
    }

    Box(
        modifier = modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(Color(0xD80A101C))
            .border(1.5.dp, ringColor.copy(alpha = 0.75f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.44f
            val r = size.minDimension * 0.46f

            drawLine(
                color = Color(0x40FFFFFF),
                start = Offset(cx - r, cy),
                end = Offset(cx + r, cy),
                strokeWidth = 1.6f,
                cap = StrokeCap.Round
            )

            val pitchShift = (pitchDeg.coerceIn(-25f, 25f) / 25f) * (r * 0.22f)
            rotate(rollDeg.coerceIn(-40f, 40f), pivot = Offset(cx, cy + pitchShift)) {
                val carW = r * 1.15f
                val carH = r * 0.52f
                val bodyTop = cy + pitchShift - carH * 0.45f

                drawRoundRect(
                    color = ringColor.copy(alpha = 0.25f),
                    topLeft = Offset(cx - carW * 0.5f, bodyTop),
                    size = Size(carW, carH),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(cx - carW * 0.5f, bodyTop),
                    size = Size(carW, carH),
                    cornerRadius = CornerRadius(5f, 5f),
                    style = Stroke(width = 2.2f)
                )
                drawRoundRect(
                    color = ringColor,
                    topLeft = Offset(cx - carW * 0.34f, bodyTop - carH * 0.44f),
                    size = Size(carW * 0.68f, carH * 0.48f),
                    cornerRadius = CornerRadius(4f, 4f),
                    style = Stroke(width = 2f)
                )
                drawRect(
                    color = CockpitColors.TextPrimary,
                    topLeft = Offset(cx - carW * 0.44f, bodyTop + carH),
                    size = Size(carW * 0.20f, carH * 0.24f)
                )
                drawRect(
                    color = CockpitColors.TextPrimary,
                    topLeft = Offset(cx + carW * 0.24f, bodyTop + carH),
                    size = Size(carW * 0.20f, carH * 0.24f)
                )
            }
        }

        Text(
            text = "${rollDeg.roundToInt()}°",
            color = ringColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 3.dp)
        )
    }
}

@Composable
fun SpeedLimitSignBadge(
    speedLimitKmh: Int,
    useMph: Boolean,
    isOverspeed: Boolean,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shownLimit = if (useMph) (speedLimitKmh * 0.621371f).roundToInt() else speedLimitKmh
    val inf = rememberInfiniteTransition(label = "spdLimFlash")
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "spdLimPulse"
    )

    val outerGlow = if (isOverspeed) CockpitColors.Crimson.copy(alpha = 0.25f + 0.65f * pulse) else Color.Transparent
    val innerBg = if (isOverspeed && pulse > 0.5f) Color(0xFFFFE4E6) else Color.White
    val ringColor = if (isOverspeed) Color(0xFFFF1F1F) else Color(0xFFD92626)

    Box(
        modifier = modifier
            .size(62.dp)
            .clip(CircleShape)
            .background(outerGlow)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(innerBg)
                .border(5.dp, ringColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = shownLimit.toString(),
                color = if (isOverspeed) Color(0xFFB91C1C) else Color(0xFF0B0F19),
                fontSize = if (shownLimit >= 100) 16.sp else 18.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
fun SpeedLimitPresetDialog(
    currentLimitKmh: Int,
    isArabic: Boolean,
    accent: Color,
    onSetLimit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val presets = listOf(110, 120, 130, 140)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC04070E))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .glassCard(24.dp, 0.94f, accent.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) "تعديل حد السرعة السريع" else "Quick Speed Limit",
                    color = accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .border(1.5.dp, accent.copy(alpha = 0.7f), CircleShape)
                        .clickable { onSetLimit((currentLimitKmh - 1).coerceIn(60, 220)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("-1", color = CockpitColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(7.dp, Color(0xFFD92626), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentLimitKmh.toString(),
                        color = Color(0xFF0B0F19),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .border(1.5.dp, accent.copy(alpha = 0.7f), CircleShape)
                        .clickable { onSetLimit((currentLimitKmh + 1).coerceIn(60, 220)) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("+1", color = CockpitColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                presets.forEach { spd ->
                    val selected = currentLimitKmh == spd
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) accent else Color(0x22FFFFFF))
                            .border(1.5.dp, if (selected) accent else Color(0x40FFFFFF), RoundedCornerShape(16.dp))
                            .clickable {
                                onSetLimit(spd)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spd.toString(),
                            color = if (selected) Color.Black else CockpitColors.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}
