package com.makmirza.car.ui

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.TasbeehState

@Composable
private fun rememberThuluthFont(): FontFamily {
    val ctx = LocalContext.current
    return remember {
        val tf = try {
            Typeface.createFromAsset(ctx.assets, "fonts/arabic_thuluth.ttf")
        } catch (_: Throwable) {
            Typeface.SERIF
        }
        FontFamily(tf)
    }
}

@Composable
fun TasbeehCockpitCard(
    state: TasbeehState,
    modeActive: Boolean,
    assignedKeyLabel: String,
    isArabic: Boolean,
    accent: Color,
    glassAlpha: Float,
    onTapIncrement: () -> Unit,
    onToggleWheelMode: (Boolean) -> Unit,
    onOpenFull: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thuluth = rememberThuluthFont()
    val cur = state.current
    val progress = (cur.count.toFloat() / cur.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val ringColor = if (cur.count >= cur.target || modeActive) CockpitColors.Emerald else accent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .glassCard(16.dp, glassAlpha, if (modeActive) CockpitColors.Emerald.copy(alpha = 0.72f) else accent.copy(alpha = 0.35f))
            .clickable(onClick = onTapIncrement)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.size(50.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(2.dp)) {
                drawArc(
                    color = Color(0x28FFFFFF),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 5.5f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${cur.count}",
                    color = ringColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
                Text(
                    text = "/${cur.target}",
                    color = CockpitColors.TextSecondary,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isArabic) cur.titleAr else cur.titleEn,
                    color = CockpitColors.Gold,
                    style = if (isArabic) TextStyle(
                        fontFamily = thuluth,
                        fontSize = when {
                            cur.titleAr.length > 44 -> 13.5.sp
                            cur.titleAr.length > 26 -> 15.5.sp
                            else -> 17.5.sp
                        },
                        lineHeight = 19.sp,
                        shadow = Shadow(Color(0xAA000000), Offset(0f, 1f), 3f)
                    ) else TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Box(
                    modifier = Modifier
                        .size(25.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .clickable(onClick = onOpenFull),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInFull,
                        contentDescription = "Open Tasbeeh",
                        tint = accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (modeActive) CockpitColors.Emerald.copy(alpha = 0.24f) else Color(0x22FFFFFF))
                        .border(1.dp, if (modeActive) CockpitColors.Emerald else Color(0x40FFFFFF), RoundedCornerShape(50))
                        .clickable { onToggleWheelMode(!modeActive) }
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (modeActive) CockpitColors.Emerald else CockpitColors.TextSecondary,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (modeActive) {
                            if (isArabic) "المقود مفعّل" else "Wheel ON"
                        } else {
                            if (isArabic) "زر المقود" else "Wheel"
                        },
                        color = if (modeActive) CockpitColors.Emerald else CockpitColors.TextSecondary,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Text(
                    text = if (isArabic) "اليوم: ${state.dailyTotal}" else "Today: ${state.dailyTotal}",
                    color = CockpitColors.TextSecondary,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun TasbeehDrivingMiniBar(
    state: TasbeehState,
    keyLabel: String,
    isArabic: Boolean,
    accent: Color,
    onTapIncrement: () -> Unit,
    onOpenFull: () -> Unit,
    onStopMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thuluth = rememberThuluthFont()
    val cur = state.current
    val reached = cur.count >= cur.target
    val barColor = if (reached) CockpitColors.Emerald else accent

    Row(
        modifier = modifier
            .glassCard(24.dp, 0.93f, barColor.copy(alpha = 0.85f))
            .clickable(onClick = onTapIncrement)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(barColor.copy(alpha = 0.25f))
                .border(1.5.dp, barColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${cur.count}",
                color = CockpitColors.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black
            )
        }

        Column(modifier = Modifier.clickable(onClick = onOpenFull)) {
            Text(
                text = if (isArabic) cur.titleAr else cur.titleEn,
                color = CockpitColors.TextPrimary,
                style = if (isArabic) TextStyle(
                    fontFamily = thuluth,
                    fontSize = 20.sp,
                    shadow = Shadow(Color(0xAA000000), Offset(0f, 1f), 4f)
                ) else TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isArabic) {
                    "${cur.count} / ${cur.target}  •  زر المقود: $keyLabel"
                } else {
                    "${cur.count} / ${cur.target}  •  Wheel: $keyLabel"
                },
                color = barColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(0x28EF4444))
                .clickable(onClick = onStopMode),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Stop Tasbeeh", tint = Color(0xFFF87171), modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun TasbeehCockpitOverlay(
    state: TasbeehState,
    modeActive: Boolean,
    learningButton: Boolean,
    assignedKeyLabel: String,
    soundEnabled: Boolean,
    milestoneBanner: Pair<String, String>?,
    isArabic: Boolean,
    accent: Color,
    onToggleMode: (Boolean) -> Unit,
    onIncrement: () -> Unit,
    onResetCurrent: () -> Unit,
    onSelectZikr: (Int) -> Unit,
    onSetTarget: (Int) -> Unit,
    onStepTarget100: (Int) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onStartLearnButton: () -> Unit,
    onCancelLearnButton: () -> Unit,
    onAddCustomZikr: (String, String, Int) -> Unit,
    onDeleteCustomZikr: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val thuluth = rememberThuluthFont()
    var showAddDialog by remember { mutableStateOf(false) }
    val cur = state.current
    val progress = (cur.count.toFloat() / cur.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val ringCol = if (cur.count >= cur.target) CockpitColors.Emerald else accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE04070E))
            .clickable(onClick = onDismiss)
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .fillMaxHeight(0.92f)
                .glassCard(24.dp, 0.95f, accent.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = if (isArabic) "المسبحة الذكية — تحكم المقود" else "Smart Steering-Wheel Tasbeeh",
                        color = accent,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "اليوم: ${state.dailyTotal}  •  الإجمالي: ${state.lifetimeTotal}  •  المداومة: ${state.streakDays} يوم"
                        } else {
                            "Today: ${state.dailyTotal}  •  Total: ${state.lifetimeTotal}  •  Streak: ${state.streakDays}d"
                        },
                        color = CockpitColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (modeActive) CockpitColors.Emerald.copy(alpha = 0.22f) else Color(0x1EFFFFFF))
                            .border(1.dp, if (modeActive) CockpitColors.Emerald else Color(0x38FFFFFF), RoundedCornerShape(50))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) {
                                if (modeActive) "المقود مفعّل ($assignedKeyLabel)" else "تفعيل زر المقود"
                            } else {
                                if (modeActive) "Wheel Active ($assignedKeyLabel)" else "Enable Wheel Button"
                            },
                            color = if (modeActive) CockpitColors.Emerald else CockpitColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = modeActive,
                            onCheckedChange = onToggleMode,
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = CockpitColors.Emerald)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable { onToggleSound(!soundEnabled) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "Sound",
                            tint = if (soundEnabled) accent else CockpitColors.TextMuted,
                            modifier = Modifier.size(19.dp)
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
            }

            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x1EFFFFFF))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (isArabic) cur.titleAr else cur.titleEn,
                            color = CockpitColors.Gold,
                            style = if (isArabic) TextStyle(
                                fontFamily = thuluth,
                                fontSize = if (cur.titleAr.length > 42) 24.sp else 30.sp,
                                lineHeight = 36.sp,
                                shadow = Shadow(Color(0xCC000000), Offset(0f, 2f), 6f)
                            ) else TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val virtue = if (isArabic) cur.virtueAr else cur.virtueEn
                        if (virtue.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = virtue,
                                color = CockpitColors.TextSecondary,
                                fontSize = 11.5.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (milestoneBanner != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CockpitColors.Emerald.copy(alpha = 0.24f))
                                .border(1.dp, CockpitColors.Emerald, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CockpitColors.Gold, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) milestoneBanner.first else milestoneBanner.second,
                                color = CockpitColors.TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onIncrement),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                            drawArc(
                                color = Color(0x28FFFFFF),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = Stroke(width = 16f, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringCol,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = Stroke(width = 16f, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${cur.count}",
                                color = ringCol,
                                fontSize = 52.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "/ ${cur.target}",
                                color = CockpitColors.TextSecondary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (isArabic) "تنبيه صوتي كل 100" else "Chime every 100",
                                color = CockpitColors.TextMuted,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x28FFFFFF))
                                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable { onStepTarget100(-100) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("-100", color = CockpitColors.TextPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }

                        listOf(100, 200, 300, 500, 1000).forEach { t ->
                            val sel = cur.target == t
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) accent else Color(0x22FFFFFF))
                                    .clickable { onSetTarget(t) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "$t",
                                    color = if (sel) Color.Black else CockpitColors.TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x28FFFFFF))
                                .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .clickable { onStepTarget100(+100) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("+100", color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(onClick = onStartLearnButton) {
                            Icon(Icons.Rounded.RadioButtonChecked, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isArabic) "تعيين زر المقود ($assignedKeyLabel)" else "Assign Wheel ($assignedKeyLabel)",
                                color = CockpitColors.Sky,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(onClick = onResetCurrent) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "تصفير العداد" else "Reset Count", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "الأذكار (الافتراضي 100)" else "Adhkar Presets (Default 100)",
                            color = CockpitColors.TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { showAddDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "ذكر مخصص" else "Custom Zikr", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        itemsIndexed(state.items) { idx, item ->
                            val selected = idx == state.activeIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x1AFFFFFF))
                                    .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(14.dp))
                                    .clickable { onSelectZikr(idx) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) item.titleAr else item.titleEn,
                                        color = if (selected) CockpitColors.Gold else CockpitColors.TextPrimary,
                                        style = if (isArabic) TextStyle(
                                            fontFamily = thuluth,
                                            fontSize = 20.sp,
                                            lineHeight = 26.sp
                                        ) else TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.count} / ${item.target}",
                                        color = if (item.count >= item.target) CockpitColors.Emerald else CockpitColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (item.isCustom) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = CockpitColors.Crimson,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable { onDeleteCustomZikr(item.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (learningButton) {
        AlertDialog(
            onDismissRequest = onCancelLearnButton,
            containerColor = Color(0xFF111827),
            icon = { Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(32.dp)) },
            titleContentColor = CockpitColors.TextPrimary,
            textContentColor = CockpitColors.TextSecondary,
            title = {
                Text(
                    text = if (isArabic) "اضغط زر المقود الآن" else "Press Your Steering-Wheel Button",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        "اضغط (أو اضغط مطولاً) على الزر المفضل في مقود سيارتك (مثل زر التالي Next على اليسار) ليتم تعيينه كعداد للتسبيح.\n\nعند إيقاف وضع التسبيح، سيعود الزر تلقائياً للتحكم في يوتيوب والموسيقى."
                    } else {
                        "Press (or long-press) your preferred steering-wheel button (e.g., the left Next button on Haval H9) to assign it as your Tasbeeh counter.\n\nTurning Tasbeeh Mode OFF returns the button immediately to YouTube / Music."
                    },
                    fontSize = 13.5.sp
                )
            },
            confirmButton = {
                TextButton(onClick = onCancelLearnButton) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showAddDialog) {
        var arText by remember { mutableStateOf("") }
        var targetText by remember { mutableStateOf("100") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color(0xFF111827),
            titleContentColor = CockpitColors.TextPrimary,
            title = { Text(if (isArabic) "إضافة ذكر مخصص" else "Add Custom Zikr", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = arText,
                        onValueChange = { arText = it },
                        label = { Text(if (isArabic) "نص الذكر" else "Zikr Text") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = targetText,
                        onValueChange = { targetText = it.filter { c -> c.isDigit() } },
                        label = { Text(if (isArabic) "العدد المستهدف (الافتراضي 100)" else "Target Count (Default 100)") },
                        singleLine = true,
                        colors = cockpitTextFieldColors(accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (arText.isNotBlank()) {
                            onAddCustomZikr(arText.trim(), arText.trim(), targetText.toIntOrNull() ?: 100)
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    Text(if (isArabic) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel", color = CockpitColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
fun ZikrCheckInDialog(
    isEvening: Boolean,
    streakDays: Int,
    isArabic: Boolean,
    accent: Color,
    onYesDone: () -> Unit,
    onRemind20Min: () -> Unit,
    onDismissToday: () -> Unit,
    onOpenTasbeeh: () -> Unit,
    onCloseForNow: () -> Unit
) {
    val thuluth = rememberThuluthFont()
    val badgeColor = if (isEvening) CockpitColors.Sky else CockpitColors.Gold

    val headerText = if (isEvening) {
        if (isArabic) "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ" else "Evening Adhkar Check-In"
    } else {
        if (isArabic) "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ" else "Morning Adhkar Check-In"
    }

    val questionText = if (isEvening) {
        if (isArabic) "هل أتممتَ أذكار المساء اليوم؟" else "Have you completed your Evening Adhkar today?"
    } else {
        if (isArabic) "هل أتممتَ أذكار الصباح اليوم؟" else "Have you completed your Morning Adhkar today?"
    }

    val subText = if (isEvening) {
        if (isArabic) {
            "أذكار المساء بعد العصر حرزٌ وطمأنينة لليلتك • سلسلة المداومة: $streakDays يوم"
        } else {
            "Evening protection and peace after Asr • Current streak: $streakDays days"
        }
    } else {
        if (isArabic) {
            "أذكار الصباح حرزٌ وطمأنينة ليومك كامل • سلسلة المداومة: $streakDays يوم"
        } else {
            "Morning protection and peace for your entire day • Current streak: $streakDays days"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDC04070E))
            .clickable(onClick = onCloseForNow),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.60f)
                .glassCard(26.dp, 0.96f, badgeColor.copy(alpha = 0.72f))
                .clickable(enabled = false) {}
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(badgeColor.copy(alpha = 0.22f))
                    .border(1.5.dp, badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isEvening) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = badgeColor,
                    modifier = Modifier.size(30.dp)
                )
            }

            Text(
                text = headerText,
                color = CockpitColors.Gold,
                style = if (isArabic) TextStyle(
                    fontFamily = thuluth,
                    fontSize = 30.sp,
                    shadow = Shadow(Color(0xCC000000), Offset(0f, 2f), 6f)
                ) else TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            Text(
                text = questionText,
                color = CockpitColors.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = subText,
                color = CockpitColors.TextSecondary,
                fontSize = 12.5.sp,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onYesDone,
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "نعم، بحمد الله" else "Yes, Done", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRemind20Min,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "ذكّرني بعد 20 د" else "Remind in 20m", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onOpenTasbeeh) {
                    Text(if (isArabic) "افتح المسبحة الآن" else "Open Tasbeeh Now", color = CockpitColors.Sky, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismissToday) {
                    Text(if (isArabic) "تجاهل اليوم" else "Dismiss Today", color = CockpitColors.TextSecondary)
                }
            }
        }
    }
}
