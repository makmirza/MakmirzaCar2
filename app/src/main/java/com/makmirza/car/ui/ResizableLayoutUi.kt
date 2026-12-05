package com.makmirza.car.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProportionalVerticalSplitHandle(
    accent: Color,
    containerWidthPx: Float,
    onDeltaRatio: (Float) -> Unit,
    onDragEnd: () -> Unit = {}
) {
    val latestDelta by rememberUpdatedState(onDeltaRatio)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val latestWidth by rememberUpdatedState(containerWidthPx)
    var dragging by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .width(22.dp)
            .fillMaxHeight()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        latestEnd()
                    },
                    onDragCancel = {
                        dragging = false
                        latestEnd()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        val w = latestWidth.coerceAtLeast(150f)
                        latestDelta(dragAmount / w)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (dragging) 9.dp else 6.dp)
                .height(if (dragging) 92.dp else 68.dp)
                .clip(RoundedCornerShape(50))
                .background(if (dragging) Color.White else accent)
                .border(1.2.dp, if (dragging) accent else Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
        )
    }
}

@Composable
fun ProportionalHorizontalSplitHandle(
    accent: Color,
    containerHeightPx: Float,
    onDeltaRatio: (Float) -> Unit,
    onDragEnd: () -> Unit = {}
) {
    val latestDelta by rememberUpdatedState(onDeltaRatio)
    val latestEnd by rememberUpdatedState(onDragEnd)
    val latestHeight by rememberUpdatedState(containerHeightPx)
    var dragging by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .height(22.dp)
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        latestEnd()
                    },
                    onDragCancel = {
                        dragging = false
                        latestEnd()
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val h = latestHeight.coerceAtLeast(120f)
                        latestDelta(dragAmount / h)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (dragging) 92.dp else 68.dp)
                .height(if (dragging) 9.dp else 6.dp)
                .clip(RoundedCornerShape(50))
                .background(if (dragging) Color.White else accent)
                .border(1.2.dp, if (dragging) accent else Color.White.copy(alpha = 0.75f), RoundedCornerShape(50))
        )
    }
}

@Composable
fun LayoutEditorFloatingBanner(
    isArabic: Boolean,
    accent: Color,
    onReset: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .glassCard(24.dp, 0.95f, accent)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.Tune, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Text(
            text = if (isArabic) "وضع تعديل الأحجام: اسحب المقابض الذهبية لتغيير حجم أي صندوق" else "Layout Edit Mode: Drag gold handles to resize any box",
            color = CockpitColors.TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x28FFFFFF))
                .clickable(onClick = onReset)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = CockpitColors.TextPrimary, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isArabic) "الافتراضي" else "Reset", color = CockpitColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .clickable(onClick = onDone)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color.Black, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isArabic) "حفظ وإنهاء" else "Done", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}
