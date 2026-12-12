package com.makmirza.car.ui
import com.makmirza.car.data.BackupPreviewInfo
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.rounded.FolderOpen
import com.makmirza.car.data.WeatherCityStore
import com.makmirza.car.data.TripHistoryStore
import com.makmirza.car.data.TasbeehStore
import com.makmirza.car.data.FuelLogStore
import com.makmirza.car.data.AutoBackupManager
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Restore

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.ai.AiSecretStore
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.UserPrefsRepository
import com.makmirza.car.engines.NavigationEngine
import com.makmirza.car.engines.PlaceSearchResult
import com.makmirza.car.engines.PrayerCalcMethod
import com.makmirza.car.engines.PrayerCalculator
import com.makmirza.car.services.CarNotificationListener
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class CityPreset(val nameAr: String, val nameEn: String, val lat: Double, val lon: Double)

private val PRESET_CITIES = listOf(
    CityPreset("جدة", "Jeddah", 21.4858, 39.1925),
    CityPreset("مكة المكرمة", "Makkah", 21.3891, 39.8579),
    CityPreset("المدينة المنورة", "Madinah", 24.5247, 39.5692),
    CityPreset("الرياض", "Riyadh", 24.7136, 46.6753),
    CityPreset("الطائف", "Taif", 21.2703, 40.4158),
    CityPreset("الدمام", "Dammam", 26.4207, 50.0888),
    CityPreset("أبها", "Abha", 18.2164, 42.5053),
    CityPreset("تبوك", "Tabuk", 28.3838, 36.5550),
    CityPreset("دبي", "Dubai", 25.2048, 55.2708),
    CityPreset("الدوحة", "Doha", 25.2854, 51.5310),
    CityPreset("الكويت", "Kuwait", 29.3759, 47.9774),
    CityPreset("القاهرة", "Cairo", 30.0444, 31.2357),
    CityPreset("إسطنبول", "Istanbul", 41.0082, 28.9784),
    CityPreset("طشقند", "Tashkent", 41.2995, 69.2401),
    CityPreset("بخارى", "Bukhara", 39.7747, 64.4286),
    CityPreset("لندن", "London", 51.5074, -0.1278)
)

private val ACCENT_PRESETS = listOf(
    Pair(0xFFE5B85BL, "ذهبي فاخر" to "Luxury Gold"),
    Pair(0xFFD93829L, "أحمر قرمزي" to "Crimson"),
    Pair(0xFF34D399L, "زمردي" to "Emerald"),
    Pair(0xFF38BDF8L, "أزرق جليدي" to "Ice Blue"),
    Pair(0xFFA78BFAL, "بنفسجي ملكي" to "Royal Violet")
)

private data class SettingsCategory(
    val id: Int,
    val titleAr: String,
    val titleEn: String,
    val icon: ImageVector
)

@Composable
fun SettingsOverlay(
    prefs: CockpitPrefs,
    prefsRepo: UserPrefsRepository,
    secretStore: AiSecretStore,
    initialTab: Int = 0,
    accent: Color,
    onPickCarPhoto: () -> Unit,
    onOpenOilSetup: () -> Unit,
    onPreviewScreensaver: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRestoreAutoBackup: () -> Unit = {},
    onChooseBackupFolder: () -> Unit = {},
    onTestPrayerVoice: (Boolean) -> Unit,
    onTestPrayerMode: (String) -> Unit = {},
    currentLat: Double = 21.4858,
    currentLon: Double = 39.1925,
    onOpenTripHistory: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val isAr = prefs.isArabic
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }

    val categories = remember {
        listOf(
            SettingsCategory(0, "الملف والمركبة", "Profile & Vehicle", Icons.Rounded.DirectionsCar),
            SettingsCategory(1, "الصلاة والمدن", "Prayer & Cities", Icons.Rounded.Schedule),
            SettingsCategory(2, "المظهر والزجاج", "Theme & Glass", Icons.Rounded.Palette),
            SettingsCategory(3, "التقاويم والعدّادات", "Calendars & Pods", Icons.Rounded.CalendarMonth),
            SettingsCategory(4, "الملاحة والوسائط", "Nav & Media", Icons.Rounded.Navigation),
            SettingsCategory(5, "شاشة التوقف والنسخ", "Screensaver & Backup", Icons.Rounded.Tune),
            SettingsCategory(6, "الذكاء الاصطناعي (AI)", "AI Co-Pilot", Icons.Rounded.AutoAwesome),
            SettingsCategory(7, "حول التطبيق والتحديثات", "About & Updates", Icons.Rounded.Info),
            SettingsCategory(8, "عناصر الشاشة وشاشة التوقف", "Screen Components", Icons.Rounded.Widgets)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xEE04070E))
            .padding(22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .glassCard(24.dp, 0.92f, accent.copy(alpha = 0.5f))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) "إعدادات makmirzaCar 2.0" else "makmirzaCar 2.0 Settings",
                    color = accent,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = null, tint = CockpitColors.TextPrimary)
                }
            }

            Spacer(Modifier.height(14.dp))

            val settingsCtx = LocalContext.current
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.27f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x28000000))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    categories.forEach { cat ->
                        val active = selectedTab == cat.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else Color.Transparent)
                                .border(1.dp, if (active) accent else Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { selectedTab = cat.id }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (active) accent else CockpitColors.TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isAr) cat.titleAr else cat.titleEn,
                                color = if (active) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    }

                    HorizontalDivider(color = Color(0x24FFFFFF))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0x22FFFFFF))
                            .border(1.dp, CockpitColors.Sky.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .clickable {
                                try {
                                    settingsCtx.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                } catch (_: Throwable) { }
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (isAr) "إعدادات النظام (Android)" else "Android System Settings",
                            color = CockpitColors.Sky,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.73f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0x22000000))
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> ProfileVehiclePane(prefs, prefsRepo, accent, onPickCarPhoto, onOpenOilSetup, onOpenTripHistory)
                        1 -> PrayerCityPane(prefs, prefsRepo, accent, onTestPrayerVoice, onTestPrayerMode)
                        2 -> AppearanceGlassPane(prefs, prefsRepo, accent)
                        3 -> CalendarsPodsPane(prefs, prefsRepo, accent)
                        4 -> NavMediaPane(prefs, prefsRepo, accent, currentLat, currentLon)
                        5 -> ScreensaverBackupPane(
                            prefs, prefsRepo, accent,
                            onPreviewScreensaver = { onDismiss(); onPreviewScreensaver() },
                            onOpenOnboarding = { onDismiss(); onOpenOnboarding() },
                            onExportBackup = onExportBackup,
                            onImportBackup = onImportBackup,
                            onRestoreAutoBackup = onRestoreAutoBackup,
                            onChooseBackupFolder = onChooseBackupFolder
                        )
                        6 -> AiSettingsPane(prefs, prefsRepo, secretStore, accent)
                        7 -> AboutOtaPane(prefs, prefsRepo, accent)
                        else -> ScreenComponentsPane(prefs, prefsRepo, accent)
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileVehiclePane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color,
    onPickCarPhoto: () -> Unit,
    onOpenOilSetup: () -> Unit,
    onOpenTripHistory: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    var ownerAr by remember(prefs.ownerNameAr) { mutableStateOf(prefs.ownerNameAr) }
    var ownerEn by remember(prefs.ownerNameEn) { mutableStateOf(prefs.ownerNameEn) }
    var carName by remember(prefs.carName) { mutableStateOf(prefs.carName) }

    val carBitmap = remember(prefs.carPhotoPath, prefs.carPhotoVersion) {
        val f = File(prefs.carPhotoPath)
        if (prefs.carPhotoPath.isNotEmpty() && f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }

    SectionTitle(if (isAr) "بيانات المالك والسيارة" else "Owner & Vehicle Profile", accent)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = ownerAr,
            onValueChange = { ownerAr = it },
            label = { Text(if (isAr) "الترحيب بالعربية" else "Arabic Greeting") },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = ownerEn,
            onValueChange = { ownerEn = it },
            label = { Text(if (isAr) "الترحيب بالإنجليزية" else "English Greeting") },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.weight(1f)
        )
    }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = carName,
            onValueChange = { carName = it },
            label = { Text(if (isAr) "اسم المركبة" else "Vehicle Name") },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                scope.launch {
                    repo.updateProfile(ownerAr, ownerEn, carName)
                    Toast.makeText(ctx, if (isAr) "تم حفظ البيانات" else "Profile saved", Toast.LENGTH_SHORT).show()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Text(if (isAr) "حفظ الأسماء" else "Save Names", fontWeight = FontWeight.Bold)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (carBitmap != null) {
                Image(
                    bitmap = carBitmap.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(64.dp, 46.dp).clip(RoundedCornerShape(10.dp))
                )
            } else {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = if (isAr) "صورة السيارة المعروضة تحت العداد" else "Vehicle photo shown below speedometer",
                color = CockpitColors.TextPrimary,
                fontSize = 13.5.sp
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onPickCarPhoto) {
                Text(if (isAr) "تغيير الصورة" else "Pick Photo", color = CockpitColors.TextPrimary)
            }
            OutlinedButton(onClick = onOpenOilSetup) {
                Icon(Icons.Rounded.Build, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "عداد الزيت" else "Oil Meter", color = CockpitColors.Sky)
            }
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "السلامة والسرعة" else "Safety & Speedometer", accent)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(if (isAr) "تنبيه تجاوز السرعة (تعديل دقيق بـ 1)" else "Overspeed Alert (Step by 1)", color = CockpitColors.TextPrimary, fontSize = 14.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                SmallStepBtn("−") { scope.launch { repo.setSpeedLimit(prefs.speedLimitKmh - 1) } }
                Text("${prefs.speedLimitKmh} " + if (isAr) "كم/س" else "km/h", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                SmallStepBtn("+") { scope.launch { repo.setSpeedLimit(prefs.speedLimitKmh + 1) } }
            }
        }
        Slider(
            value = prefs.speedLimitKmh.toFloat(),
            onValueChange = { scope.launch { repo.setSpeedLimit(it.roundToInt()) } },
            valueRange = 60f..220f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }

    SettingToggleRow(
        title = if (isAr) "تنبيه صوتي عند تجاوز السرعة" else "Spoken overspeed warning",
        checked = prefs.overspeedVoiceAlert,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setOverspeedVoiceAlert(it) } }
    )

        SettingToggleRow(
        title = if (isAr) "وحدة السرعة بالميل (MPH) بدلاً من (كم/س)" else "Use MPH instead of KM/H",
        checked = prefs.useMph,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setUseMph(it) } }
    )

    SettingToggleRow(
        title = if (isAr) "تشغيل دعاء الركوب تلقائياً بعد 30 ثانية من التشغيل" else "Auto-play Dua Rukub 30s after startup",
        checked = prefs.startupDuaEnabled,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setStartupDua(it) } }
    )

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "تنبيه الاستراحة وسجل الرحلات" else "Long-Drive Rest Alert & Trip Log", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        listOf(0, 60, 90, 120).forEach { mins ->
            val lbl = if (mins == 0) (if (isAr) "إيقاف" else "Off") else (if (isAr) "$mins د" else "${mins}m")
            SelectableChip(lbl, prefs.restAlertMinutes == mins, accent) {
                scope.launch { repo.setRestAlertMinutes(mins) }
            }
        }
        Spacer(Modifier.weight(1f))
        OutlinedButton(onClick = onOpenTripHistory) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "عرض سجل الرحلات" else "View Trip Log", color = accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PrayerCityPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color,
    onTestPrayerVoice: (Boolean) -> Unit,
    onTestPrayerMode: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    var cityQuery by remember { mutableStateOf("") }
    var searchingCity by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<PlaceSearchResult>>(emptyList()) }

    SectionTitle(if (isAr) "طريقة حساب مواقيت الصلاة" else "Prayer Calculation Method", accent)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PrayerCalcMethod.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { method ->
                    val sel = prefs.prayerMethod == method.id
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (sel) accent.copy(alpha = 0.24f) else Color(0x18FFFFFF))
                            .border(1.dp, if (sel) accent else Color(0x28FFFFFF), RoundedCornerShape(12.dp))
                            .clickable { scope.launch { repo.setPrayerMethod(method.id) } }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (isAr) method.nameAr else method.nameEn,
                            color = if (sel) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    SettingToggleRow(
        title = if (isAr) "حساب العصر على المذهب الحنفي (تأخير العصر)" else "Hanafi Asr Method (Later Asr)",
        checked = prefs.prayerAsrHanafi,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setPrayerHanafi(it) } }
    )

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "تنبيهات الصلاة" else "Prayer Alerts", accent)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x1CFFFFFF))
            .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Master Alert Toggle
        SettingToggleRow(
            title = if (isAr) "تنبيهات الصلاة" else "Prayer Alerts",
            checked = prefs.prayerVoiceAlerts,
            accent = accent,
            onCheckedChange = { scope.launch { repo.setPrayerVoiceAlerts(it) } }
        )

        if (prefs.prayerVoiceAlerts) {
            // 2. Style Selector: Reciting Azan (MP3) vs Sound Voice Alert
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) "أسلوب التنبيه" else "Alert Style",
                    color = CockpitColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableChip(
                        label = if (isAr) "أذان" else "Azan",
                        selected = prefs.prayerAlertStyle == "AZAN_MP3",
                        accent = accent
                    ) { scope.launch { repo.setPrayerAlertStyle("AZAN_MP3") } }

                    SelectableChip(
                        label = if (isAr) "تنبيه صوتي" else "Voice Alert",
                        selected = prefs.prayerAlertStyle == "VOICE_ALERT",
                        accent = accent
                    ) { scope.launch { repo.setPrayerAlertStyle("VOICE_ALERT") } }
                }
            }

            // 3. Voice Gender Selector (Male / Female)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) "الصوت" else "Voice",
                    color = CockpitColors.TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableChip(
                        label = if (isAr) "رجل" else "Male",
                        selected = prefs.alertVoiceGender == "MALE",
                        accent = CockpitColors.Sky
                    ) { scope.launch { repo.setAlertVoiceGender("MALE") } }

                    SelectableChip(
                        label = if (isAr) "امرأة" else "Female",
                        selected = prefs.alertVoiceGender != "MALE",
                        accent = CockpitColors.Sky
                    ) { scope.launch { repo.setAlertVoiceGender("FEMALE") } }
                }
            }

            // 4. 10-Min Pre-Azan Reminder Toggle
            SettingToggleRow(
                title = if (isAr) "تنبيه قبل الأذان بـ 10 دقائق" else "10-Min Pre-Azan Alert",
                checked = prefs.preAzan10MinAlert,
                accent = CockpitColors.Gold,
                onCheckedChange = { scope.launch { repo.setPreAzan10MinAlert(it) } }
            )

            // 5. Iqamah (+15 min) Toggle
            SettingToggleRow(
                title = if (isAr) "تنبيه الإقامة بعد 15 دقيقة" else "Iqamah Alert +15 min",
                checked = prefs.iqamahAlertEnabled,
                accent = CockpitColors.Emerald,
                onCheckedChange = { scope.launch { repo.setIqamahAlertEnabled(it) } }
            )

            // 6. Test Preview Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onTestPrayerMode("AZAN") }) {
                    Text(if (isAr) "تجربة الأذان" else "Test Azan", color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { onTestPrayerMode("PRE10") }) {
                    Text(if (isAr) "تجربة قبل 10 د" else "Test -10m", color = CockpitColors.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = { onTestPrayerMode("IQAMAH") }) {
                    Text(if (isAr) "تجربة الإقامة" else "Test Iqamah", color = CockpitColors.Emerald, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionTitle(if (isAr) "تعديل الدقائق لكل صلاة (±15 د)" else "Per-Prayer Minute Offsets (±15 min)", accent)
        OutlinedButton(onClick = { scope.launch { repo.resetPrayerOffsets() } }) {
            Text(if (isAr) "تصفير" else "Reset", color = CockpitColors.TextSecondary, fontSize = 12.sp)
        }
    }

    val pNames = if (isAr) PrayerCalculator.namesAr else PrayerCalculator.namesEn
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        for (i in 0..4) {
            val v = prefs.prayerOffsets.getOrElse(i) { 0 }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x18FFFFFF))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(pNames[i], color = CockpitColors.TextSecondary, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                Text(if (v > 0) "+$v" else "$v", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallStepBtn("−") { scope.launch { repo.adjustPrayerOffset(i, -1) } }
                    SmallStepBtn("+") { scope.launch { repo.adjustPrayerOffset(i, +1) } }
                }
            }
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "موقع المدينة والمواقيت" else "City & Location Source", accent)

    SettingToggleRow(
        title = if (isAr) "استخدام GPS التلقائي (عند الإيقاف يستخدم المدينة اليدوية)" else "Use Auto GPS (When OFF, uses Manual City below)",
        checked = prefs.useGpsLocation,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setUseGpsLocation(it) } }
    )

    Text(
        text = if (isAr) "المدينة الحالية: ${prefs.manualCityName}" else "Current City: ${prefs.manualCityName}",
        color = accent,
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Bold
    )

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = cityQuery,
            onValueChange = { cityQuery = it },
            placeholder = { Text(if (isAr) "ابحث عن أي مدينة في العالم..." else "Search any city worldwide...") },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                if (cityQuery.isNotBlank()) {
                    searchingCity = true
                    scope.launch {
                        searchResults = NavigationEngine.searchPlaces(cityQuery, prefs.manualLat, prefs.manualLon)
                        searchingCity = false
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }

    if (searchingCity) {
        CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp))
    } else if (searchResults.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            searchResults.take(4).forEach { r ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x22FFFFFF))
                        .clickable {
                            scope.launch {
                                repo.setManualCity(r.name, r.lat, r.lon)
                                repo.setUseGpsLocation(false)
                                searchResults = emptyList()
                                cityQuery = ""
                            }
                        }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(r.name, color = CockpitColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(r.subtitle, color = CockpitColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PRESET_CITIES.chunked(4).forEach { rowCities ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowCities.forEach { c ->
                    val label = if (isAr) c.nameAr else c.nameEn
                    val sel = prefs.manualCityName == c.nameAr || prefs.manualCityName == c.nameEn
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (sel) accent.copy(alpha = 0.26f) else Color(0x18FFFFFF))
                            .border(1.dp, if (sel) accent else Color(0x26FFFFFF), RoundedCornerShape(10.dp))
                            .clickable {
                                scope.launch {
                                    repo.setManualCity(label, c.lat, c.lon)
                                }
                            }
                            .padding(vertical = 8.dp, horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = CockpitColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceGlassPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color
) {
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic

    SectionTitle(if (isAr) "اللغة" else "Language", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectableChip("العربية (السعودية)", prefs.isArabic, accent) { scope.launch { repo.setArabic(true) } }
        SelectableChip("English", !prefs.isArabic, accent) { scope.launch { repo.setArabic(false) } }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "اللون المميز للوحة القيادة" else "Cockpit Accent Color", accent)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        ACCENT_PRESETS.forEach { (hex, names) ->
            val col = Color(hex)
            val sel = prefs.accentHex == hex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (sel) col.copy(alpha = 0.22f) else Color(0x18FFFFFF))
                    .border(2.dp, if (sel) col else Color.Transparent, RoundedCornerShape(14.dp))
                    .clickable { scope.launch { repo.setAccentHex(hex) } }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(col))
                Spacer(Modifier.height(6.dp))
                Text(if (isAr) names.first else names.second, color = CockpitColors.TextPrimary, fontSize = 11.5.sp, maxLines = 1)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isAr) "شفافية الزجاج (Glass Opacity)" else "Glass Card Opacity", color = CockpitColors.TextPrimary, fontSize = 14.sp)
            Text("${(prefs.glassAlpha * 100).roundToInt()}%", color = accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = prefs.glassAlpha,
            onValueChange = { scope.launch { repo.setGlassAlpha(it) } },
            valueRange = 0.35f..0.90f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }

    SettingToggleRow(
        title = if (isAr) "تعتيم ليلي تلقائي مع غروب الشمس (المغرب)" else "Adaptive Night Dimming at Maghrib Sunset",
        checked = prefs.adaptiveSunsetDimming,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setAdaptiveDim(it) } }
    )

    SettingToggleRow(
        title = if (isAr) "تفعيل حساس الميلان للطرق الوعرة (Inclinometer)" else "Enable Off-Road Pitch & Roll Inclinometer",
        checked = prefs.inclinometerEnabled,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setInclinometer(it) } }
    )

    SettingToggleRow(
        title = if (isAr) "تفعيل صفحة رئيسية ثالثة اختيارية لإضافة المزيد من الويدجت" else "Enable optional 3rd Home Page for extra Android widgets",
        checked = prefs.extraThirdPage,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setExtraThirdPage(it) } }
    )

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "تعتيم الطرق السريعة الليلي (Anti-Glare)" else "Night-Highway Anti-Glare Dimmer", accent)
    SettingToggleRow(
        title = if (isAr) "تعتيم الشاشة تلقائياً من المغرب حتى الفجر" else "Auto-dim display from Maghrib until Fajr",
        checked = prefs.nightDimAuto,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setNightDimAuto(it) } }
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (isAr) "شدة التعتيم الليلي" else "Night Dimmer Strength", color = CockpitColors.TextPrimary, fontSize = 14.sp)
            Text("${(prefs.nightDimLevel * 100).roundToInt()}%", color = accent, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = prefs.nightDimLevel,
            onValueChange = { scope.launch { repo.setNightDimLevel(it) } },
            valueRange = 0.15f..0.60f,
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
        )
    }
}

@Composable
private fun CalendarsPodsPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    SectionTitle(if (isAr) "تقويم إجازات التعليم السعودي" else "Saudi MOE School Calendar Region", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectableChip(
            label = if (isAr) "مكة وجدة والمدينة والطائف" else "Makkah / Jeddah / Madinah / Taif",
            selected = prefs.moeWesternRegion,
            accent = accent
        ) { scope.launch { repo.setMoeWesternRegion(true) } }
        SelectableChip(
            label = if (isAr) "باقي مناطق المملكة" else "General KSA Regions",
            selected = !prefs.moeWesternRegion,
            accent = accent
        ) { scope.launch { repo.setMoeWesternRegion(false) } }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "تخصيص العدّادات (بدلاً من التلقائي)" else "Custom Countdown Events (Override Auto)", accent)

    for (idx in 0..1) {
        val isCustom = if (idx == 0) prefs.pod0CustomEnabled else prefs.pod1CustomEnabled
        val savedTitle = if (idx == 0) prefs.pod0CustomTitle else prefs.pod1CustomTitle
        val savedMs = if (idx == 0) prefs.pod0CustomTargetMs else prefs.pod1CustomTargetMs
        var titleText by remember(savedTitle) { mutableStateOf(savedTitle) }

        val dateLabel = if (isCustom && savedMs > System.currentTimeMillis()) {
            val loc = if (isAr) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US
            SimpleDateFormat("d MMM yyyy", loc).format(Date(savedMs))
        } else {
            if (isAr) "تلقائي" else "Automatic"
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x18FFFFFF))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (idx == 0) {
                        if (isAr) "العدّاد الأول (افتراضي: إجازات التعليم)" else "Pod 1 (Default: Saudi School Holidays)"
                    } else {
                        if (isAr) "العدّاد الثاني (افتراضي: التقويم الإسلامي)" else "Pod 2 (Default: Islamic Calendar)"
                    },
                    color = CockpitColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Text(dateLabel, color = accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    placeholder = { Text(if (isAr) "اسم الحدث المخصص..." else "Custom event title...") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
                        DatePickerDialog(
                            ctx,
                            { _, y, m, d ->
                                val picked = Calendar.getInstance().apply {
                                    set(y, m, d, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                if (picked.timeInMillis > System.currentTimeMillis()) {
                                    val clean = titleText.trim().ifEmpty { if (isAr) "حدث مخصص" else "Custom Event" }
                                    scope.launch { repo.setCustomPod(idx, true, clean, picked.timeInMillis) }
                                }
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).apply {
                            datePicker.minDate = cal.timeInMillis
                        }.show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    Text(if (isAr) "اختيار تاريخ" else "Pick Date", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                if (isCustom) {
                    OutlinedButton(onClick = { scope.launch { repo.setCustomPod(idx, false, "", 0L) } }) {
                        Text(if (isAr) "تلقائي" else "Auto", color = CockpitColors.Emerald, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun NavMediaPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color,
    currentLat: Double,
    currentLon: Double
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic

    SectionTitle(if (isAr) "تطبيق الملاحة الخارجي" else "External Navigation App", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SelectableChip("Google Maps", prefs.preferredNavApp == "GOOGLE_MAPS", accent) {
            scope.launch { repo.setPreferredNavApp("GOOGLE_MAPS") }
        }
        SelectableChip("Waze", prefs.preferredNavApp == "WAZE", accent) {
            scope.launch { repo.setPreferredNavApp("WAZE") }
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "مشغل الموسيقى الافتراضي" else "Default Music Player", accent)
    val players = listOf(
        "YouTube Music" to "com.google.android.apps.youtube.music",
        "Spotify" to "com.spotify.music",
        "Anghami" to "com.anghami"
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        players.forEach { (label, pkg) ->
            SelectableChip(label, prefs.preferredMediaPkg == pkg, accent) {
                scope.launch { repo.setPreferredMediaPkg(pkg) }
            }
        }
    }

    SettingToggleRow(
        title = if (isAr) "تشغيل الموسيقى تلقائياً عند بدء التشغيل" else "Auto-resume music on startup",
        checked = prefs.autoResumeYtMusic,
        accent = accent,
        onCheckedChange = { scope.launch { repo.setAutoResumeMusic(it) } }
    )

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "اختصارات البيت والعمل على الخريطة" else "One-Tap Home & Work Map Shortcuts", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {
                scope.launch {
                    repo.saveQuickPlace("HOME", if (isAr) "البيت" else "Home", currentLat, currentLon)
                    Toast.makeText(ctx, if (isAr) "تم حفظ موقع البيت (GPS الحالي)" else "Home saved to current GPS", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "تعيين البيت هنا" else "Pin Home Here", color = CockpitColors.TextPrimary)
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    repo.saveQuickPlace("WORK", if (isAr) "العمل" else "Work", currentLat, currentLon)
                    Toast.makeText(ctx, if (isAr) "تم حفظ موقع العمل (GPS الحالي)" else "Work saved to current GPS", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "تعيين العمل هنا" else "Pin Work Here", color = CockpitColors.TextPrimary)
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    SectionTitle(if (isAr) "أذونات النظام" else "System Permissions", accent)
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = {
                try { ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { }
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Rounded.Home, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "تعيين كشاشة رئيسية" else "Set Default Home", color = CockpitColors.TextPrimary)
        }
        OutlinedButton(
            onClick = {
                try { ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Throwable) { }
            },
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (CarNotificationListener.connected) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = if (CarNotificationListener.connected) CockpitColors.Emerald else CockpitColors.Sky,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "إذن الإشعارات" else "Notification Access", color = CockpitColors.TextPrimary)
        }
    }
}

@Composable
private fun ScreensaverBackupPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color,
    onPreviewScreensaver: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onRestoreAutoBackup: () -> Unit = {},
    onChooseBackupFolder: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic

    SectionTitle(if (isAr) "مهلة تشغيل شاشة التوقف (الساعة السويسرية والعداد)" else "Screensaver Idle Timeout", accent)
    val options = listOf(0, 1, 2, 3, 5, 10)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { mins ->
            val label = if (mins == 0) (if (isAr) "إيقاف" else "Off") else (if (isAr) "$mins د" else "${mins}m")
            SelectableChip(label, prefs.idleTimeoutMinutes == mins, accent) {
                scope.launch { repo.setIdleTimeoutMinutes(mins) }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Button(
            onClick = onPreviewScreensaver,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.WatchLater, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "معاينة شاشة التوقف الآن" else "Preview Screensaver Now", fontWeight = FontWeight.Bold)
        }
        OutlinedButton(onClick = onOpenOnboarding) {
            Text(if (isAr) "إعادة معالج الإعداد السريع" else "Re-run Setup Wizard", color = CockpitColors.TextPrimary)
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))
    val backupCtx = LocalContext.current
    var dailyBackupOn by remember { mutableStateOf(AutoBackupManager.isDailyBackupEnabled(backupCtx)) }
    var lastAutoBackupText by remember(isAr) { mutableStateOf(AutoBackupManager.lastBackupLabel(backupCtx, isAr)) }
    var lastSavedPath by remember { mutableStateOf(AutoBackupManager.lastSavedExternalPath(backupCtx)) }

    val liveFuelCnt = remember { FuelLogStore(backupCtx).loadAll().size }
    val liveTripCnt = remember { TripHistoryStore(backupCtx).loadAll().size }
    val liveTasbeehTot = remember { TasbeehStore(backupCtx).load().lifetimeTotal }
    val liveCityCnt = remember { WeatherCityStore(backupCtx).load().size }

    SectionTitle(if (isAr) "النسخ الاحتياطي اليومي والاستعادة الشاملة" else "Daily Auto-Backup & Full Restore", accent)

    SettingToggleRow(
        title = if (isAr) "تفعيل النسخ الاحتياطي اليومي التلقائي (كل 24 ساعة)" else "Enable Daily Automatic Backup (Every 24h)",
        checked = dailyBackupOn,
        accent = accent,
        onCheckedChange = { enabled ->
            dailyBackupOn = enabled
            AutoBackupManager.setDailyBackupEnabled(backupCtx, enabled)
        }
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x1CFFFFFF))
            .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = if (isAr) {
                "البيانات المشمولة في النسخة (التلقائية واليدوية): وقود ($liveFuelCnt) • رحلات ($liveTripCnt) • تسبيح ($liveTasbeehTot) • مدن ($liveCityCnt) + الإعدادات والزيت والوثائق والرخصة"
            } else {
                "Included in BOTH Auto & Manual Backup: Fuel ($liveFuelCnt) • Trips ($liveTripCnt) • Tasbeeh ($liveTasbeehTot) • Cities ($liveCityCnt) + Settings, Oil, Docs & License"
            },
            color = CockpitColors.TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = if (lastSavedPath.isNotBlank()) {
                if (isAr) "ملف النسخ التلقائي: $lastSavedPath  •  $lastAutoBackupText"
                else "Auto-Backup File: $lastSavedPath  •  $lastAutoBackupText"
            } else {
                if (isAr) "المسار التلقائي: Documents/MakmirzaCar/makmirza_car_backup.json  •  $lastAutoBackupText"
                else "Auto-Backup Path: Documents/MakmirzaCar/makmirza_car_backup.json  •  $lastAutoBackupText"
            },
            color = CockpitColors.Sky,
            fontSize = 11.5.sp
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = {
                scope.launch {
                    val res = AutoBackupManager.performFullBackup(backupCtx, repo)
                    lastAutoBackupText = AutoBackupManager.lastBackupLabel(backupCtx, isAr)
                    lastSavedPath = AutoBackupManager.lastSavedExternalPath(backupCtx)
                    val msg = if (res.externalOk) {
                        if (isAr) {
                            "تم الحفظ في ${res.pathLabel} — وقود (${res.fuelCount}) • رحلات (${res.tripCount}) • تسبيح (${res.tasbeehTotal}) • مدن (${res.cityCount})"
                        } else {
                            "Saved to ${res.pathLabel} — Fuel (${res.fuelCount}) • Trips (${res.tripCount}) • Tasbeeh (${res.tasbeehTotal}) • Cities (${res.cityCount})"
                        }
                    } else {
                        if (isAr) "تعذّر الحفظ التلقائي (${res.errorDetail}) — استخدم (تصدير ملف يدوي)"
                        else "Auto-backup write blocked (${res.errorDetail}) — use Export File"
                    }
                    Toast.makeText(backupCtx, msg, Toast.LENGTH_LONG).show()
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "نسخ احتياطي الآن" else "Backup Now", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(onClick = onExportBackup) {
            Icon(Icons.Rounded.Upload, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "تصدير ملف يدوي" else "Export File...", color = CockpitColors.Sky, fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onImportBackup,
            colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
        ) {
            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "استعادة من ملف" else "Restore from File", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionTitle(text: String, accent: Color) {
    Text(text = text, color = accent, fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun SettingToggleRow(
    title: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = CockpitColors.TextPrimary, fontSize = 13.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
        )
    }
}

@Composable
private fun SelectableChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color(0x1EFFFFFF))
            .border(1.dp, if (selected) accent else Color(0x38FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else CockpitColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SmallStepBtn(symbol: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(0x28FFFFFF))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = CockpitColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}
