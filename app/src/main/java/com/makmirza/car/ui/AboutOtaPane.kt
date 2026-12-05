package com.makmirza.car.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.UserPrefsRepository
import com.makmirza.car.services.CarNotificationListener
import com.makmirza.car.services.OtaCheckResult
import com.makmirza.car.services.OtaReleaseInfo
import com.makmirza.car.services.OtaUpdater
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun AboutOtaPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    val logoResId = remember { ctx.resources.getIdentifier("makmirza_logo", "drawable", ctx.packageName) }
    val versionName = remember { OtaUpdater.installedVersionName(ctx) }
    val versionCode = remember { OtaUpdater.installedVersionCode(ctx) }

    val dm = remember { ctx.resources.displayMetrics }
    val sm = remember { ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val hasCompass = remember {
        sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
            sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null
    }
    val isHome = remember { SystemPermissionCheck.isDefaultHomeLauncher(ctx) }
    val hasNotif = remember {
        CarNotificationListener.connected || SystemPermissionCheck.isNotificationAccessEnabled(ctx)
    }

    var repoInput by remember(prefs.otaRepoUrl) { mutableStateOf(prefs.otaRepoUrl) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var foundRelease by remember { mutableStateOf<OtaReleaseInfo?>(null) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.22f), Color(0x280D1320))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(CircleShape)
                .background(Color(0xFF0B111E))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (logoResId != 0) {
                Image(
                    painter = painterResource(id = logoResId),
                    contentDescription = "makmirzaCar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(72.dp).clip(CircleShape)
                )
            } else {
                Text("M", color = CockpitColors.TextPrimary, fontSize = 36.sp, fontWeight = FontWeight.Black)
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "makmirzaCar 2.0",
                    color = CockpitColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.dp, accent, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "v$versionName (Build $versionCode)",
                        color = accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = if (isAr) "المبرمج والمصمم:" else "Programmed & Designed by:",
                color = CockpitColors.TextMuted,
                fontSize = 11.5.sp
            )
            Text(
                text = "د. محمد أمين خال مراد مرزا",
                color = accent,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Dr. Mohammad Amin K Mirza",
                color = CockpitColors.TextPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isAr) {
                    "مشروع مستقل بالكامل (Clean-Room Kotlin + Jetpack Compose) • مصمم خصيصاً لشاشات السيارات الذكية"
                } else {
                    "100% Clean-Room Kotlin + Jetpack Compose • Engineered for Smart Car Cockpits"
                },
                color = CockpitColors.TextSecondary,
                fontSize = 11.5.sp
            )
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        Text(
            text = if (isAr) "التحديث الهوائي للتطبيق (OTA Updates)" else "Over-The-Air Updates (OTA)",
            color = accent,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x18FFFFFF))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (isAr) {
                "أدخل رابط مستودع GitHub (مثال: makmirza/makmirzaCar2-releases) عند الجاهزية بعد الاختبار."
            } else {
                "Enter your GitHub releases repository (e.g., makmirza/makmirzaCar2-releases) once ready after testing."
            },
            color = CockpitColors.TextSecondary,
            fontSize = 12.sp
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                placeholder = { Text(if (isAr) "owner/repo أو رابط GitHub..." else "owner/repo or GitHub URL...") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    scope.launch {
                        repo.setOtaRepoUrl(repoInput)
                        Toast.makeText(
                            ctx,
                            if (isAr) "تم حفظ رابط التحديثات" else "OTA link saved",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            ) {
                Text(if (isAr) "حفظ" else "Save", color = CockpitColors.TextPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                enabled = !checking && !downloading,
                onClick = {
                    scope.launch {
                        repo.setOtaRepoUrl(repoInput)
                        checking = true
                        foundRelease = null
                        statusMsg = null
                        statusIsError = false
                        when (val res = OtaUpdater.checkLatest(ctx, repoInput)) {
                            is OtaCheckResult.NotConfigured -> {
                                statusIsError = false
                                statusMsg = if (isAr) {
                                    "لم يتم ربط رابط التحديث الهوائي بعد — يمكنك إضافته هنا في أي وقت بعد الانتهاء من التجربة."
                                } else {
                                    "OTA repository link is not configured yet — add it here anytime after testing."
                                }
                            }
                            is OtaCheckResult.Error -> {
                                statusIsError = true
                                statusMsg = if (isAr) "تعذر الاتصال بخادم التحديثات: ${res.message}" else "Update check failed: ${res.message}"
                            }
                            is OtaCheckResult.Success -> {
                                foundRelease = res.info
                                statusIsError = false
                                statusMsg = if (res.info.isNewer) {
                                    if (isAr) "يتوفر إصدار جديد: ${res.info.latestVersion}" else "New update available: ${res.info.latestVersion}"
                                } else {
                                    if (isAr) "أنت تستخدم أحدث إصدار (${res.info.latestVersion})" else "You are on the latest version (${res.info.latestVersion})"
                                }
                            }
                        }
                        checking = false
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                if (checking) {
                    CircularProgressIndicator(color = Color.Black, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                } else {
                    Text(if (isAr) "فحص التحديث" else "Check Now", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (statusMsg != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (statusIsError) Color(0x28EF4444) else Color(0x2034D399))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = if (statusIsError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = if (statusIsError) Color(0xFFF87171) else CockpitColors.Emerald,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = statusMsg!!,
                    color = CockpitColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        val rel = foundRelease
        if (rel != null && rel.isNewer && rel.apkUrl.isNotEmpty()) {
            if (rel.releaseNotes.isNotEmpty()) {
                Text(
                    text = rel.releaseNotes,
                    color = CockpitColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (downloading) {
                LinearProgressIndicator(
                    progress = { downloadProgress },
                    color = accent,
                    trackColor = Color(0x33FFFFFF),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))
                )
                Text(
                    text = String.format(Locale.US, "%s %d%%", if (isAr) "جاري التحميل..." else "Downloading...", (downloadProgress * 100).toInt()),
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            } else {
                val mb = if (rel.apkSizeBytes > 0) String.format(Locale.US, " (%.1f MB)", rel.apkSizeBytes / (1024.0 * 1024.0)) else ""
                Button(
                    onClick = {
                        scope.launch {
                            downloading = true
                            downloadProgress = 0f
                            val ok = OtaUpdater.downloadAndInstall(ctx, rel.apkUrl) { p -> downloadProgress = p }
                            downloading = false
                            if (!ok) {
                                Toast.makeText(
                                    ctx,
                                    if (isAr) "يرجى السماح بتثبيت التطبيقات ثم إعادة المحاولة" else "Allow app installs and try again",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black)
                ) {
                    Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = (if (isAr) "تحميل وتثبيت ${rel.latestVersion}" else "Download & Install ${rel.latestVersion}") + mb,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    HorizontalDivider(color = Color(0x22FFFFFF))

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.Devices, contentDescription = null, tint = CockpitColors.Sky, modifier = Modifier.size(20.dp))
        Text(
            text = if (isAr) "معلومات الشاشة والنظام" else "Display & System Diagnostics",
            color = CockpitColors.Sky,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        DiagBox(
            label = if (isAr) "دقة الشاشة" else "Resolution",
            value = "${dm.widthPixels} × ${dm.heightPixels}",
            sub = "${dm.densityDpi} DPI",
            modifier = Modifier.weight(1f)
        )
        DiagBox(
            label = if (isAr) "نظام أندرويد" else "Android OS",
            value = "Android ${Build.VERSION.RELEASE}",
            sub = "API ${Build.VERSION.SDK_INT}",
            modifier = Modifier.weight(1f)
        )
        DiagBox(
            label = if (isAr) "حساس البوصلة" else "Compass Sensor",
            value = if (hasCompass) (if (isAr) "متصل" else "Active") else (if (isAr) "GPS فقط" else "GPS Only"),
            sub = if (isHome) (if (isAr) "شاشة رئيسية ✓" else "Default Home ✓") else (if (isAr) "غير افتراضي" else "Not Default"),
            modifier = Modifier.weight(1f)
        )
        DiagBox(
            label = if (isAr) "الموسيقى والإشعارات" else "Media Access",
            value = if (hasNotif) (if (isAr) "مفعّل ✓" else "Granted ✓") else (if (isAr) "غير مفعّل" else "Not Granted"),
            sub = Build.MODEL,
            modifier = Modifier.weight(1f)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x16FFFFFF))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Rounded.Code, contentDescription = null, tint = CockpitColors.TextMuted, modifier = Modifier.size(18.dp))
        Text(
            text = if (isAr) {
                "التقنيات والبيانات المفتوحة: MapLibre GL • OpenStreetMap & OSRM • Open-Meteo • تقويم أم القرى • Kotlin & Jetpack Compose"
            } else {
                "Powered by Open Engines: MapLibre GL • OpenStreetMap & OSRM • Open-Meteo • Umm al-Qura Calendar • Kotlin & Jetpack Compose"
            },
            color = CockpitColors.TextMuted,
            fontSize = 11.5.sp
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Verified, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = "© 2026 Dr. Mohammad Amin K Mirza  •  All Rights Reserved",
            color = CockpitColors.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun DiagBox(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x18FFFFFF))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, color = CockpitColors.TextMuted, fontSize = 10.5.sp, maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, color = CockpitColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(sub, color = CockpitColors.TextSecondary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
