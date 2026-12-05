package com.makmirza.car.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import kotlin.math.abs
import kotlin.math.roundToInt

private val OilBlue = Color(0xFF38BDF8)
private val OilOrange = Color(0xFFF59E0B)
private val OilRed = Color(0xFFEF4444)

fun oilStatusColor(remainingKm: Double): Color = when {
    remainingKm <= 1000.0 -> OilRed
    remainingKm <= 3000.0 -> OilOrange
    else -> OilBlue
}

@Composable
fun OilMaintenanceStrip(
    prefs: CockpitPrefs,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = prefs.isArabic
    val configured = prefs.oilConfigured
    val rem = prefs.oilRemainingKm
    val remInt = rem.roundToInt()
    val barColor = if (!configured) OilBlue else oilStatusColor(rem)
    val fillFrac = if (!configured) 1f else prefs.oilProgress.coerceIn(0.04f, 1f)

    val statusText = when {
        !configured -> if (isAr) "اضغط لضبط عداد الزيت والصيانة" else "Tap to set Oil & Maintenance"
        remInt <= 0 -> if (isAr) "تجاوز الصيانة بـ ${abs(remInt)} كم!" else "Overdue by ${abs(remInt)} km!"
        else -> if (isAr) "الزيت: متبقي $remInt كم" else "Oil: $remInt km left"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x28000000))
            .border(1.dp, barColor.copy(alpha = if (configured && rem <= 1000.0) 0.85f else 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (configured && rem <= 1000.0) Icons.Rounded.Warning else Icons.Rounded.Build,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = statusText,
                    color = if (configured && rem <= 1000.0) OilRed else CockpitColors.TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (configured) {
                Text(
                    text = "${prefs.odometerKm.roundToInt()} " + if (isAr) "كم" else "km",
                    color = CockpitColors.TextSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Spacer(Modifier.height(5.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(Color(0x33FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fillFrac)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun OilMaintenanceSetupDialog(
    prefs: CockpitPrefs,
    onDismiss: () -> Unit,
    onSave: (odometerKm: Double, lastOilKm: Double, intervalKm: Int) -> Unit,
    onChangedNow: () -> Unit
) {
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(OilBlue)
    var odoText by remember { mutableStateOf(if (prefs.odometerKm > 0) prefs.odometerKm.roundToInt().toString() else "") }
    var lastText by remember { mutableStateOf(if (prefs.lastOilChangeKm > 0) prefs.lastOilChangeKm.roundToInt().toString() else "") }
    var intervalText by remember { mutableStateOf(prefs.oilIntervalKm.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111827),
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = {
            Text(
                text = if (isAr) "إعداد عداد الزيت والصيانة" else "Oil & Maintenance Setup",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = odoText,
                    onValueChange = { odoText = it.filter { ch -> isNumericInputChar(ch, true) } },
                    label = { Text(if (isAr) "العداد الكلي للسيارة (كم)" else "Total Odometer (km)") },
                    singleLine = true,
                    colors = tfColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lastText,
                    onValueChange = { lastText = it.filter { ch -> isNumericInputChar(ch, true) } },
                    label = { Text(if (isAr) "عداد آخر تغيير زيت (كم)" else "Last Oil Change (km)") },
                    singleLine = true,
                    colors = tfColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intervalText,
                    onValueChange = { intervalText = it.filter { ch -> isNumericInputChar(ch, false) } },
                    label = { Text(if (isAr) "مسافة الصيانة كل (كم)" else "Service Interval (km)") },
                    singleLine = true,
                    colors = tfColors,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5000, 8000, 10000).forEach { preset ->
                        OutlinedButton(
                            onClick = { intervalText = preset.toString() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("$preset", color = CockpitColors.TextPrimary, fontSize = 12.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val odo = normalizeDigits(odoText).toDoubleOrNull() ?: prefs.odometerKm
                    val last = normalizeDigits(lastText).toDoubleOrNull() ?: odo
                    val iv = normalizeDigits(intervalText).toIntOrNull() ?: 10000
                    onSave(odo, last, iv)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = OilBlue, contentColor = Color.Black)
            ) {
                Text(if (isAr) "حفظ" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (prefs.oilConfigured) {
                    TextButton(onClick = {
                        onChangedNow()
                        onDismiss()
                    }) {
                        Text(if (isAr) "تم التغيير الآن" else "Reset Now", color = CockpitColors.Emerald)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isAr) "إلغاء" else "Cancel", color = CockpitColors.TextSecondary)
                }
            }
        }
    )
}

@Composable
fun OilStartupReminderDialog(
    prefs: CockpitPrefs,
    onDismiss: () -> Unit,
    onChangedNow: () -> Unit
) {
    val isAr = prefs.isArabic
    val remInt = prefs.oilRemainingKm.roundToInt()
    val msg = if (remInt <= 0) {
        if (isAr) {
            "تجاوزت السيارة موعد تغيير الزيت والصيانة بمسافة ${abs(remInt)} كم.\nيرجى جدولة الصيانة في أقرب وقت."
        } else {
            "Your vehicle is overdue for oil & maintenance by ${abs(remInt)} km.\nPlease schedule service soon."
        }
    } else {
        if (isAr) {
            "متبقي $remInt كم فقط على موعد تغيير الزيت والصيانة الدورية (العداد الحالي: ${prefs.odometerKm.roundToInt()} كم)."
        } else {
            "Only $remInt km remaining until your scheduled oil & maintenance service (Odometer: ${prefs.odometerKm.roundToInt()} km)."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1A1014),
        icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = OilRed, modifier = Modifier.size(36.dp)) },
        titleContentColor = OilRed,
        textContentColor = CockpitColors.TextPrimary,
        title = {
            Text(
                text = if (isAr) "تذكير تغيير الزيت والصيانة" else "Oil & Maintenance Reminder",
                fontWeight = FontWeight.Bold
            )
        },
        text = { Text(msg, fontSize = 15.sp) },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = OilRed, contentColor = Color.White)
            ) {
                Text(if (isAr) "حسناً، تذكير لاحقاً" else "OK, Remind Later", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                onChangedNow()
                onDismiss()
            }) {
                Text(if (isAr) "تم تغيير الزيت الآن" else "Mark Oil Changed", color = CockpitColors.Emerald)
            }
        }
    )
}
