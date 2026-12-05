package com.makmirza.car.ui
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions

import android.app.DatePickerDialog
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.FuelLogStore
import com.makmirza.car.data.FuelRecord
import com.makmirza.car.data.MaintenanceAlertItem
import com.makmirza.car.data.TripRecord
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VehicleMaintenanceHubDialog(
    prefs: CockpitPrefs,
    accent: Color,
    onSaveOil: (Double, Double, Int) -> Unit,
    onOilChangedNow: () -> Unit,
    onSaveTires: (Double, Int) -> Unit,
    onSaveDocExpiry: (String, Long) -> Unit,
    fuelRecords: List<FuelRecord> = emptyList(),
    onSaveCurrency: (String) -> Unit = {},
    onAddFuelRecord: (Double, Double, Double, String) -> Unit = { _, _, _, _ -> },
    onDeleteFuelRecord: (String) -> Unit = {},
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)
    var tab by remember { mutableIntStateOf(0) }

    var odoText by remember(prefs.odometerKm) { mutableStateOf(if (prefs.odometerKm > 0) prefs.odometerKm.roundToInt().toString() else "") }
    var lastOilText by remember(prefs.lastOilChangeKm) { mutableStateOf(if (prefs.lastOilChangeKm > 0) prefs.lastOilChangeKm.roundToInt().toString() else "") }
    var oilIntText by remember(prefs.oilIntervalKm) { mutableStateOf(prefs.oilIntervalKm.toString()) }
    var tireChangeText by remember(prefs.tireChangeKm) { mutableStateOf(if (prefs.tireChangeKm > 0) prefs.tireChangeKm.roundToInt().toString() else "") }
    var tireIntText by remember(prefs.tireIntervalKm) { mutableStateOf(prefs.tireIntervalKm.toString()) }

    val localFuelStore = remember { FuelLogStore(ctx.applicationContext) }
    var localFuelRecords by remember(fuelRecords) {
        mutableStateOf(localFuelStore.loadAll())
    }
    var currencyText by remember {
        mutableStateOf(localFuelStore.getCurrency().ifBlank { prefs.currencyCode.ifBlank { "SAR" } })
    }
    var fuelLitersText by remember { mutableStateOf("") }
    var fuelCostText by remember { mutableStateOf("") }
    var fuelOdoText by remember { mutableStateOf("") }
    val lastManualFuelOdo = remember(localFuelRecords) {
        localFuelRecords.firstOrNull { it.odometerKm > 0.0 }?.odometerKm?.roundToInt()
    }
    val fuelSummary = remember(localFuelRecords) { FuelLogStore.computeSummary(localFuelRecords) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .clickable(onClick = onDismiss)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.92f)
                .glassCard(24.dp, 0.95f, accent.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Build, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Text(
                        text = if (isAr) "مركز الصيانة والوقود والوثائق" else "Maintenance, Fuel & Documents Hub",
                        color = accent,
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HubTabButton(
                    icon = Icons.Rounded.Build,
                    label = if (isAr) "الزيت والإطارات" else "Oil & Tires",
                    selected = tab == 0,
                    accent = accent,
                    modifier = Modifier.weight(1f)
                ) { tab = 0 }

                HubTabButton(
                    icon = Icons.Rounded.LocalGasStation,
                    label = if (isAr) "الوقود والاستهلاك" else "Fuel & Spending",
                    selected = tab == 1,
                    accent = CockpitColors.Emerald,
                    modifier = Modifier.weight(1f)
                ) { tab = 1 }

                HubTabButton(
                    icon = Icons.Rounded.Description,
                    label = if (isAr) "الوثائق والرخصة" else "Docs & License",
                    selected = tab == 2,
                    accent = CockpitColors.Sky,
                    modifier = Modifier.weight(1f)
                ) { tab = 2 }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (tab == 0) {
                    Text(
                        text = if (isAr) "زيت المحرك (تنبيه قبل 1000 كم)" else "Engine Oil (Alerts under 1,000 km)",
                        color = accent,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = odoText,
                            onValueChange = { odoText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isAr) "العداد الحالي (كم)" else "Current Odometer") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lastOilText,
                            onValueChange = { lastOilText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isAr) "آخر تغيير زيت (كم)" else "Last Oil Change") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = oilIntText,
                            onValueChange = { oilIntText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isAr) "المسافة (كم)" else "Interval (km)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val odo = odoText.toDoubleOrNull() ?: prefs.odometerKm
                                val last = lastOilText.toDoubleOrNull() ?: odo
                                val iv = oilIntText.toIntOrNull() ?: 10000
                                onSaveOil(odo, last, iv)
                                Toast.makeText(ctx, if (isAr) "تم حفظ بيانات الزيت" else "Oil data saved", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                        ) {
                            Text(if (isAr) "حفظ بيانات الزيت" else "Save Oil Data", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onOilChangedNow) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "تم تغيير الزيت الآن" else "Oil Changed Now", color = CockpitColors.Emerald, fontWeight = FontWeight.Bold)
                        }
                    }

                    HorizontalDivider(color = Color(0x22FFFFFF))

                    Text(
                        text = if (isAr) "الإطارات (تنبيه قبل 2500 كم)" else "Tires Service (Alerts under 2,500 km)",
                        color = CockpitColors.Sky,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = tireChangeText,
                            onValueChange = { tireChangeText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isAr) "عداد تركيب الإطارات (كم)" else "Installed at Odometer") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = tireIntText,
                            onValueChange = { tireIntText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isAr) "العمر الافتراضي (كم)" else "Tire Life (km)") },
                            singleLine = true,
                            colors = tfColors,
                            modifier = Modifier.weight(0.8f)
                        )
                        Button(
                            onClick = {
                                val tc = tireChangeText.toDoubleOrNull() ?: prefs.odometerKm
                                val ti = tireIntText.toIntOrNull() ?: 50000
                                onSaveTires(tc, ti)
                                Toast.makeText(ctx, if (isAr) "تم حفظ بيانات الإطارات" else "Tire data saved", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Sky, contentColor = Color.Black),
                            modifier = Modifier.align(Alignment.CenterVertically)
                        ) {
                            Text(if (isAr) "حفظ" else "Save", fontWeight = FontWeight.Bold)
                        }
                    }
                    if (prefs.oilConfigured && prefs.tireChangeKm > 0.0) {
                        Text(
                            text = if (isAr) "المتبقي للإطارات: ${prefs.tireRemainingKm.roundToInt()} كم" else "Tires remaining: ${prefs.tireRemainingKm.roundToInt()} km",
                            color = CockpitColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    }
                } else if (tab == 1) {
                    val curCode = currencyText.trim().uppercase().ifBlank { "SAR" }

                    // Live Fuel KPI Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FuelStatTile(
                            title = if (isAr) "الاستهلاك / 100 كم" else "Usage / 100 km",
                            value = fuelSummary.avgLitersPer100Km?.let { String.format(Locale.US, "%.1f L", it) } ?: "--",
                            sub = if (isAr) "لتر لكل 100 كم" else "Liters per 100 km",
                            tint = CockpitColors.Sky,
                            modifier = Modifier.weight(1f)
                        )
                        FuelStatTile(
                            title = if (isAr) "التكلفة / 100 كم" else "Cost / 100 km",
                            value = fuelSummary.avgCostPer100Km?.let { String.format(Locale.US, "%.1f %s", it, curCode) } ?: "--",
                            sub = if (isAr) "لكل 100 كم مقطوعة" else "Per 100 km driven",
                            tint = accent,
                            modifier = Modifier.weight(1f)
                        )
                        FuelStatTile(
                            title = if (isAr) "مصروف هذا الشهر" else "Spent This Month",
                            value = String.format(Locale.US, "%.0f %s", fuelSummary.thisMonthCost, curCode),
                            sub = if (isAr) "${String.format(Locale.US, "%.1f", fuelSummary.thisMonthLiters)} لتر • ${fuelSummary.thisMonthFillCount} تعبئة"
                            else "${String.format(Locale.US, "%.1f", fuelSummary.thisMonthLiters)} L • ${fuelSummary.thisMonthFillCount} fills",
                            tint = CockpitColors.Emerald,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Add Gas Station Fill-Up Form (100% Manual — Independent of GPS) + Editable Currency Box
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x1CFFFFFF))
                            .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isAr) "تسجيل تعبئة وقود يدوية في المحطة" else "Log Manual Gas Station Fill-Up",
                                color = CockpitColors.Emerald,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (lastManualFuelOdo != null) {
                                Text(
                                    text = if (isAr) "آخر عداد وقود: $lastManualFuelOdo كم" else "Last Fuel Km: $lastManualFuelOdo km",
                                    color = CockpitColors.TextSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = fuelLitersText,
                                onValueChange = { fuelLitersText = FuelLogStore.normalizeNumberInput(it) },
                                label = { Text(if (isAr) "اللترات (L)" else "Liters") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = tfColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fuelCostText,
                                onValueChange = { fuelCostText = FuelLogStore.normalizeNumberInput(it) },
                                label = { Text(if (isAr) "التكلفة ($curCode)" else "Cost ($curCode)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = tfColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = fuelOdoText,
                                onValueChange = { fuelOdoText = FuelLogStore.normalizeNumberInput(it) },
                                label = { Text(if (isAr) "عداد الكيلومتر" else "Current Km") },
                                placeholder = {
                                    if (lastManualFuelOdo != null) Text("$lastManualFuelOdo", fontSize = 12.sp)
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                colors = tfColors,
                                modifier = Modifier.weight(1.1f)
                            )
                            OutlinedTextField(
                                value = currencyText,
                                onValueChange = {
                                    val clean = it.uppercase().take(5)
                                    currencyText = clean
                                    if (clean.isNotBlank()) {
                                        localFuelStore.setCurrency(clean)
                                        onSaveCurrency(clean)
                                    }
                                },
                                label = { Text(if (isAr) "العملة" else "Cur") },
                                singleLine = true,
                                colors = tfColors,
                                modifier = Modifier.width(86.dp)
                            )
                            Button(
                                onClick = {
                                    val l = FuelLogStore.parseManualNumber(fuelLitersText) ?: 0.0
                                    val c = FuelLogStore.parseManualNumber(fuelCostText) ?: 0.0
                                    val o = FuelLogStore.parseManualNumber(fuelOdoText) ?: 0.0
                                    if (l <= 0.0 || c <= 0.0) {
                                        Toast.makeText(
                                            ctx,
                                            if (isAr) "أدخل عدد اللترات والتكلفة أولاً" else "Please enter liters and total cost",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        localFuelStore.setCurrency(curCode)
                                        onSaveCurrency(curCode)
                                        val updated = localFuelStore.addRecord(l, c, o, curCode)
                                        localFuelRecords = updated
                                        onAddFuelRecord(l, c, o, curCode)
                                        fuelLitersText = ""
                                        fuelCostText = ""
                                        fuelOdoText = ""
                                        Toast.makeText(
                                            ctx,
                                            if (isAr) "تم حفظ تعبئة الوقود بنجاح" else "Fuel fill-up saved",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تسجيل" else "Add", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Fuel Usage History by Date
                    val fuelDateFmt = remember(isAr) {
                        SimpleDateFormat("d MMM yyyy • HH:mm", if (isAr) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US)
                    }
                    if (fuelSummary.entriesNewestFirst.isEmpty()) {
                        Text(
                            text = if (isAr) "سجّل أول تعبئتين مع قراءة العداد ليبدأ التطبيق تلقائياً بحساب استهلاكك لكل 100 كم." else "Log two fill-ups with odometer readings to calculate your exact L/100km and cost/100km.",
                            color = CockpitColors.TextSecondary,
                            fontSize = 12.5.sp
                        )
                    } else {
                        Text(
                            text = if (isAr) "سجل استهلاك الوقود حسب التاريخ" else "Fuel Usage History by Date",
                            color = accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        fuelSummary.entriesNewestFirst.forEach { entry ->
                            val r = entry.record
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x1AFFFFFF))
                                    .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (r.odometerKm > 0.0) "${fuelDateFmt.format(Date(r.timestampMs))}  •  ${r.odometerKm.roundToInt()} ${if (isAr) "كم" else "km"}" else fuelDateFmt.format(Date(r.timestampMs)),
                                        color = CockpitColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val segStr = if (entry.litersPer100Km != null && entry.costPer100Km != null && entry.distanceSincePrevKm != null) {
                                        if (isAr) {
                                            "المسافة: ${entry.distanceSincePrevKm.roundToInt()} كم  •  ${String.format(Locale.US, "%.1f", entry.litersPer100Km)} لتر/100كم  •  ${String.format(Locale.US, "%.1f", entry.costPer100Km)} ${r.currency}/100كم"
                                        } else {
                                            "Dist: ${entry.distanceSincePrevKm.roundToInt()} km  •  ${String.format(Locale.US, "%.1f", entry.litersPer100Km)} L/100km  •  ${String.format(Locale.US, "%.1f", entry.costPer100Km)} ${r.currency}/100km"
                                        }
                                    } else {
                                        if (isAr) "نقطة بداية العداد (تُحسب المقارنة في التعبئة التالية)" else "Baseline odometer reading"
                                    }
                                    Text(segStr, color = CockpitColors.Sky, fontSize = 11.5.sp)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = String.format(Locale.US, "%.1f %s", r.totalCost, r.currency),
                                            color = CockpitColors.Emerald,
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f L", r.liters),
                                            color = CockpitColors.TextSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = "Delete",
                                        tint = CockpitColors.Crimson,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clickable {
                                                localFuelRecords = localFuelStore.deleteRecord(r.id)
                                                onDeleteFuelRecord(r.id)
                                            }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = if (isAr) "ينبّهك التطبيق تلقائياً عند التشغيل قبل 30 يوماً من انتهاء أي وثيقة أو رخصة أو بطارية:" else "Automatic startup reminder fires 30 days before any expiry date:",
                        color = CockpitColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                    val docs = listOf(
                        Triple("FAHAS", if (isAr) "الفحص الدوري (فحص)" else "Periodic Inspection (Fahas)", prefs.fahasExpiryMs),
                        Triple("INSURANCE", if (isAr) "التأمين" else "Car Insurance", prefs.insuranceExpiryMs),
                        Triple("ISTIMARA", if (isAr) "الاستمارة (رخصة السير)" else "Registration (Istimara)", prefs.istimaraExpiryMs),
                        Triple("LICENSE", if (isAr) "رخصة القيادة" else "Driving License", prefs.licenseExpiryMs),
                        Triple("BATTERY", if (isAr) "بطارية السيارة (تاريخ الانتهاء المتوقع)" else "Car Battery (Expected Expiry)", prefs.batteryExpiryMs)
                    )
                    val nowMs = System.currentTimeMillis()
                    val fmt = remember(isAr) {
                        SimpleDateFormat("d MMM yyyy", if (isAr) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US)
                    }
                    docs.forEach { (key, title, expMs) ->
                        val days = if (expMs > 0L) ((expMs - nowMs) / 86_400_000L).toInt() else null
                        val statusCol = when {
                            days == null -> CockpitColors.TextMuted
                            days <= 7 -> CockpitColors.Crimson
                            days <= 30 -> CockpitColors.Gold
                            else -> CockpitColors.Emerald
                        }
                        val statusStr = when {
                            days == null -> if (isAr) "غير محدد" else "Not set"
                            days < 0 -> if (isAr) "منتهي منذ ${-days} يوم (${fmt.format(Date(expMs))})" else "Expired ${-days}d ago (${fmt.format(Date(expMs))})"
                            else -> if (isAr) "متبقي $days يوم • ${fmt.format(Date(expMs))}" else "$days days left • ${fmt.format(Date(expMs))}"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x1CFFFFFF))
                                .border(1.dp, statusCol.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, color = CockpitColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(statusStr, color = statusCol, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val cal = Calendar.getInstance().apply {
                                            if (expMs > 0L) timeInMillis = expMs else add(Calendar.YEAR, 1)
                                        }
                                        DatePickerDialog(
                                            ctx,
                                            { _, y, m, d ->
                                                val picked = Calendar.getInstance().apply {
                                                    set(y, m, d, 0, 0, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }
                                                onSaveDocExpiry(key, picked.timeInMillis)
                                            },
                                            cal.get(Calendar.YEAR),
                                            cal.get(Calendar.MONTH),
                                            cal.get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                                ) {
                                    Text(if (isAr) "تحديد التاريخ" else "Set Date", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                if (expMs > 0L) {
                                    OutlinedButton(onClick = { onSaveDocExpiry(key, 0L) }) {
                                        Text(if (isAr) "مسح" else "Clear", color = CockpitColors.TextSecondary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FuelStatTile(
    title: String,
    value: String,
    sub: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.50f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(title, color = CockpitColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(value, color = tint, fontSize = 20.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Text(sub, color = CockpitColors.TextSecondary, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HubTabButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x1AFFFFFF))
            .border(1.dp, if (selected) accent else Color(0x28FFFFFF), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) accent else CockpitColors.TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = if (selected) CockpitColors.TextPrimary else CockpitColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun MaintenanceExpiryAlertDialog(
    alerts: List<MaintenanceAlertItem>,
    isArabic: Boolean,
    accent: Color,
    onOpenHub: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111827),
        icon = { Icon(Icons.Rounded.Warning, contentDescription = null, tint = CockpitColors.Gold) },
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = {
            Text(
                text = if (isArabic) "تذكير الصيانة والوثائق" else "Maintenance & Expiry Reminder",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                alerts.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (item.isUrgent) Color(0x28EF4444) else Color(0x22E5B85B))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(item.title, color = CockpitColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(item.detail, color = if (item.isUrgent) Color(0xFFF87171) else CockpitColors.Gold, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDismiss(); onOpenHub() },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(if (isArabic) "فتح الصيانة" else "Open Hub", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "لاحقاً" else "Later", color = CockpitColors.TextSecondary)
            }
        }
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MapQuickShortcutsBar(
    prefs: CockpitPrefs,
    accent: Color,
    onTapHome: () -> Unit,
    onLongPressHome: () -> Unit,
    onTapWork: () -> Unit,
    onLongPressWork: () -> Unit,
    onTapParkingQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAr = prefs.isArabic
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MapShortcutPill(
            icon = Icons.Rounded.Home,
            label = if (isAr) "البيت" else "Home",
            tint = if (prefs.hasHomeSaved) accent else CockpitColors.TextSecondary,
            onClick = onTapHome,
            onLongClick = onLongPressHome
        )
        MapShortcutPill(
            icon = Icons.Rounded.Work,
            label = if (isAr) "العمل" else "Work",
            tint = if (prefs.hasWorkSaved) CockpitColors.Sky else CockpitColors.TextSecondary,
            onClick = onTapWork,
            onLongClick = onLongPressWork
        )
        MapShortcutPill(
            icon = Icons.Rounded.LocalParking,
            label = if (isAr) "الموقف" else "Pin",
            tint = if (prefs.hasParkedPin) CockpitColors.Emerald else CockpitColors.TextSecondary,
            onClick = onTapParkingQr,
            onLongClick = onTapParkingQr
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MapShortcutPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0xD80A101C))
            .border(1.dp, tint.copy(alpha = 0.65f), RoundedCornerShape(50))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = CockpitColors.TextPrimary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun QuickPlaceSetupDialog(
    slot: String,
    prefs: CockpitPrefs,
    currentLat: Double,
    currentLon: Double,
    accent: Color,
    onSave: (String, Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = prefs.isArabic
    val isHome = slot == "HOME"
    var addr by remember { mutableStateOf(if (isHome) prefs.homeAddress else prefs.workAddress) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF111827),
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = {
            Text(
                text = if (isHome) {
                    if (isAr) "تعيين موقع البيت" else "Set Home Location"
                } else {
                    if (isAr) "تعيين موقع العمل" else "Set Work Location"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isAr) "احفظ موقع GPS الحالي بضغطة واحدة أو اكتب اسم المكان/العنوان:" else "Save your current GPS spot in one tap, or enter a destination name:",
                    fontSize = 12.5.sp
                )
                Button(
                    onClick = {
                        val fallbackLabel = if (isHome) (if (isAr) "البيت" else "Home") else (if (isAr) "العمل" else "Work")
                        onSave(addr.ifBlank { fallbackLabel }, currentLat, currentLon)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "حفظ موقع GPS الحالي" else "Save Current GPS Position", fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = addr,
                    onValueChange = { addr = it },
                    label = { Text(if (isAr) "أو اكتب العنوان / الاسم" else "Or type address / place") },
                    singleLine = true,
                    colors = cockpitTextFieldColors(accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (addr.isNotBlank()) {
                        onSave(addr.trim(), 0.0, 0.0)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(if (isAr) "حفظ العنوان" else "Save Address", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isAr) "إلغاء" else "Cancel", color = CockpitColors.TextSecondary)
            }
        }
    )
}

private fun generateQrBitmap(content: String, sizePx: Int = 360): Bitmap? {
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565)
        for (x in 0 until sizePx) {
            for (y in 0 until sizePx) {
                bmp.setPixel(x, y, if (matrix.get(x, y)) AndroidColor.BLACK else AndroidColor.WHITE)
            }
        }
        bmp
    } catch (_: Throwable) {
        null
    }
}

@Composable
fun SmartParkingQrDialog(
    prefs: CockpitPrefs,
    currentLat: Double,
    currentLon: Double,
    currentCity: String,
    accent: Color,
    onPinNow: (Double, Double, String) -> Unit,
    onNavigateBack: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val isAr = prefs.isArabic
    val pinLat = if (prefs.hasParkedPin) prefs.parkedLat else currentLat
    val pinLon = if (prefs.hasParkedPin) prefs.parkedLon else currentLon
    val mapsUrl = remember(pinLat, pinLon) {
        String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", pinLat, pinLon)
    }
    val qrBmp = remember(mapsUrl) { generateQrBitmap(mapsUrl, 340) }
    val timeStr = remember(prefs.parkedTimeMs, isAr) {
        if (prefs.parkedTimeMs > 0L) {
            val loc = if (isAr) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US
            SimpleDateFormat("d MMM • HH:mm", loc).format(Date(prefs.parkedTimeMs))
        } else {
            if (isAr) "الموقع الحالي" else "Current GPS Position"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .glassCard(24.dp, 0.94f, CockpitColors.Emerald.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(22.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (qrBmp != null) {
                    Image(
                        bitmap = qrBmp.asImageBitmap(),
                        contentDescription = "Parking QR",
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color.Black, modifier = Modifier.size(120.dp))
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "موقف السيارة الذكي (QR)" else "Smart Parking Pin (QR)",
                        color = CockpitColors.Emerald,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary, modifier = Modifier.size(18.dp))
                    }
                }

                Text(
                    text = if (isAr) "امسح الرمز بكاميرا جوالك لحفظ موقع سيارتك والعودة إليها عبر خرائط جوجل." else "Scan with your phone camera to open your exact parked spot in Google Maps.",
                    color = CockpitColors.TextSecondary,
                    fontSize = 13.sp
                )

                Text(
                    text = "${prefs.parkedCity.ifBlank { currentCity }}  •  $timeStr",
                    color = CockpitColors.TextPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(Locale.US, "%.5f, %.5f", pinLat, pinLon),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onPinNow(currentLat, currentLon, currentCity) },
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "تثبيت هنا الآن" else "Pin Here Now", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                    OutlinedButton(onClick = { onDismiss(); onNavigateBack(pinLat, pinLon) }) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isAr) "ملاحة للموقف" else "Route Back", color = accent, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun LongDriveRestBanner(
    minutesDriven: Int,
    isArabic: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth(0.62f)
            .glassCard(18.dp, 0.94f, CockpitColors.Gold)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(Icons.Rounded.LocalCafe, contentDescription = null, tint = CockpitColors.Gold, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isArabic) "تذكير استراحة القيادة ($minutesDriven دقيقة)" else "Long-Drive Rest Reminder ($minutesDriven min)",
                    color = CockpitColors.Gold,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) "يُنصح بأخذ استراحة قصيرة لسلامتك على الطريق." else "You have been driving nonstop. Consider a short coffee break.",
                    color = CockpitColors.TextPrimary,
                    fontSize = 12.5.sp
                )
            }
        }
        Button(
            onClick = onDismiss,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Text(if (isArabic) "حسناً" else "Got It", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun TripHistoryDialog(
    trips: List<TripRecord>,
    isArabic: Boolean,
    accent: Color,
    currentTripKm: Float = 0f,
    currentMaxSpeedKmh: Float = 0f,
    onSaveCurrentTripNow: () -> Unit = {},
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val fmt = remember(isArabic) {
        SimpleDateFormat("d MMM • HH:mm", if (isArabic) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US)
    }
    val totalKm = remember(trips) { trips.sumOf { it.distanceKm.toDouble() } }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.86f)
                .glassCard(24.dp, 0.94f, accent.copy(alpha = 0.55f))
                .clickable(enabled = false) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = accent, modifier = Modifier.size(24.dp))
                    Column {
                        Text(
                            text = if (isArabic) "سجل الرحلات الأخيرة" else "Recent Trip History Log",
                            color = accent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) {
                                "عدد الرحلات: ${trips.size}  •  إجمالي المسافة المسجلة: ${String.format(Locale.US, "%.1f", totalKm)} كم"
                            } else {
                                "Trips: ${trips.size}  •  Total Logged: ${String.format(Locale.US, "%.1f", totalKm)} km"
                            },
                            color = CockpitColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (trips.isNotEmpty()) {
                        OutlinedButton(onClick = onClearAll) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, tint = CockpitColors.Crimson, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "مسح السجل" else "Clear", color = CockpitColors.Crimson, fontSize = 12.sp)
                        }
                    }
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
            }

            if (currentTripKm >= 0.1f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CockpitColors.Emerald.copy(alpha = 0.16f))
                        .border(1.dp, CockpitColors.Emerald.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (isArabic) "الرحلة الحالية النشطة (تُحفظ تلقائياً)" else "Current Active Trip (Auto-Checkpointed)",
                            color = CockpitColors.Emerald,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.2f %s  •  Max %.0f km/h",
                                currentTripKm,
                                if (isArabic) "كم" else "km",
                                currentMaxSpeedKmh
                            ),
                            color = CockpitColors.TextPrimary,
                            fontSize = 12.5.sp
                        )
                    }
                    Button(
                        onClick = onSaveCurrentTripNow,
                        colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isArabic) "حفظ الآن" else "Log Now", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (trips.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isArabic) "تُسجَّل رحلاتك تلقائياً (أكثر من 0.2 كم) حتى عند إطفاء السيارة فجأة." else "Your drives (over 0.2 km) are auto-saved even across sudden ignition shutoffs.",
                        color = CockpitColors.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(trips) { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0x1CFFFFFF))
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${fmt.format(Date(t.startTimeMs))}  •  ${t.city.ifBlank { "-" }}",
                                    color = CockpitColors.TextPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) {
                                        "المدة: ${t.durationMinutes} د  •  المتوسط: ${t.avgSpeedKmh.roundToInt()} كم/س  •  الأقصى: ${t.maxSpeedKmh.roundToInt()} كم/س"
                                    } else {
                                        "Duration: ${t.durationMinutes}m  •  Avg: ${t.avgSpeedKmh.roundToInt()} km/h  •  Max: ${t.maxSpeedKmh.roundToInt()} km/h"
                                    },
                                    color = CockpitColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f %s", t.distanceKm, if (isArabic) "كم" else "km"),
                                color = accent,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
