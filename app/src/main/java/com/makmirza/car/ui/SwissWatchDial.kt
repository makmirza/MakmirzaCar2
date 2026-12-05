package com.makmirza.car.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SwissWatchDial(
    accentColor: Color = CockpitColors.Crimson,
    modifier: Modifier = Modifier
) {
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(65L)
        }
    }

    val brandPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFDCE2EA.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }
    val subPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFC9A86A.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }
    val datePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF8FAFC.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    Canvas(modifier = modifier.aspectRatio(1f)) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val r = size.minDimension * 0.47f
        val center = Offset(cx, cy)

        drawCircle(
            brush = Brush.sweepGradient(
                listOf(
                    Color(0xFF3A404A), Color(0xFFE5EAF2), Color(0xFF66707E),
                    Color(0xFF1D2128), Color(0xFFD0D7E2), Color(0xFF3A404A)
                ),
                center = center
            ),
            radius = r,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                listOf(Color(0xFF0A0C10), Color(0xFF48505C)),
                start = Offset(cx - r, cy - r),
                end = Offset(cx + r, cy + r)
            ),
            radius = r * 0.935f,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFF202630), Color(0xFF101319), Color(0xFF06070A)),
                center = Offset(cx, cy - r * 0.12f),
                radius = r * 0.95f
            ),
            radius = r * 0.905f,
            center = center
        )

        drawCircle(Color(0x38D4AF37), radius = r * 0.855f, center = center, style = Stroke(r * 0.008f))
        drawCircle(Color(0x38D4AF37), radius = r * 0.64f, center = center, style = Stroke(r * 0.008f))

        for (i in 0 until 60) {
            val ang = Math.toRadians(i * 6.0 - 90.0)
            val major = i % 5 == 0
            val outer = r * 0.888f
            val inner = if (major) r * 0.835f else r * 0.856f
            drawLine(
                color = if (major) Color(0xFFE2E8F0) else Color(0x7794A3B8),
                start = Offset(cx + inner * cos(ang).toFloat(), cy + inner * sin(ang).toFloat()),
                end = Offset(cx + outer * cos(ang).toFloat(), cy + outer * sin(ang).toFloat()),
                strokeWidth = if (major) r * 0.014f else r * 0.008f,
                cap = StrokeCap.Round
            )
        }

        for (i in 0 until 12) {
            if (i == 3) continue
            rotate(i * 30f, pivot = center) {
                if (i == 0) {
                    val bw = r * 0.048f
                    val bh = r * 0.165f
                    drawRect(Color(0xFFF3F5F8), Offset(cx - r * 0.06f, cy - r * 0.815f), Size(bw, bh))
                    drawRect(Color(0xFFF3F5F8), Offset(cx + r * 0.012f, cy - r * 0.815f), Size(bw, bh))
                } else {
                    val bw = if (i == 6 || i == 9) r * 0.062f else r * 0.044f
                    val bh = if (i == 6 || i == 9) r * 0.155f else r * 0.13f
                    drawRect(Color(0xFFF3F5F8), Offset(cx - bw * 0.5f, cy - r * 0.815f), Size(bw * 0.5f, bh))
                    drawRect(Color(0xFF8A94A3), Offset(cx, cy - r * 0.815f), Size(bw * 0.5f, bh))
                }
            }
        }

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        brandPaint.textSize = r * 0.092f
        subPaint.textSize = r * 0.058f
        datePaint.textSize = r * 0.12f

        val dw = r * 0.23f
        val dh = r * 0.175f
        val dx = cx + r * 0.56f
        drawRoundRect(
            color = Color(0xFF050608),
            topLeft = Offset(dx - dw * 0.5f, cy - dh * 0.5f),
            size = Size(dw, dh),
            cornerRadius = CornerRadius(r * 0.022f, r * 0.022f)
        )
        drawRoundRect(
            color = Color(0xFFB4BCC8),
            topLeft = Offset(dx - dw * 0.5f, cy - dh * 0.5f),
            size = Size(dw, dh),
            cornerRadius = CornerRadius(r * 0.022f, r * 0.022f),
            style = Stroke(r * 0.011f)
        )

        drawContext.canvas.nativeCanvas.apply {
            drawText("MAKMIRZA", cx, cy - r * 0.30f, brandPaint)
            drawText("", cx, cy + r * 0.37f, subPaint)
            drawText("", cx, cy + r * 0.46f, subPaint)
            val fm = datePaint.fontMetrics
            val textY = cy - (fm.ascent + fm.descent) * 0.5f
            drawText(cal.get(Calendar.DAY_OF_MONTH).toString(), dx, textY, datePaint)
        }

        val sec = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
        val min = cal.get(Calendar.MINUTE) + sec / 60f
        val hr = cal.get(Calendar.HOUR) + min / 60f

        rotate(hr * 30f, pivot = center) {
            val left = Path().apply {
                moveTo(cx, cy + r * 0.13f); lineTo(cx - r * 0.052f, cy); lineTo(cx, cy - r * 0.53f); close()
            }
            val right = Path().apply {
                moveTo(cx, cy + r * 0.13f); lineTo(cx + r * 0.052f, cy); lineTo(cx, cy - r * 0.53f); close()
            }
            drawPath(left, Color(0xFFF3F5F8))
            drawPath(right, Color(0xFF8A94A3))
        }

        rotate(min * 6f, pivot = center) {
            val left = Path().apply {
                moveTo(cx, cy + r * 0.16f); lineTo(cx - r * 0.04f, cy); lineTo(cx, cy - r * 0.77f); close()
            }
            val right = Path().apply {
                moveTo(cx, cy + r * 0.16f); lineTo(cx + r * 0.04f, cy); lineTo(cx, cy - r * 0.77f); close()
            }
            drawPath(left, Color(0xFFF3F5F8))
            drawPath(right, Color(0xFF8A94A3))
        }

        rotate(sec * 6f, pivot = center) {
            drawLine(
                color = accentColor,
                start = Offset(cx, cy + r * 0.22f),
                end = Offset(cx, cy - r * 0.83f),
                strokeWidth = r * 0.013f,
                cap = StrokeCap.Round
            )
            drawCircle(accentColor, radius = r * 0.026f, center = Offset(cx, cy + r * 0.16f))
        }

        drawCircle(Color(0xFFE5EAF2), radius = r * 0.044f, center = center)
        drawCircle(accentColor, radius = r * 0.024f, center = center)
        drawCircle(Color(0xFF0A0C10), radius = r * 0.010f, center = center)
    }
}
