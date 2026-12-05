package com.makmirza.car.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.services.CarNotificationListener
import java.io.File

@Composable
fun OnboardingWizardOverlay(
    prefs: CockpitPrefs,
    accent: Color,
    onPickCarPhoto: () -> Unit,
    onSaveAndClose: (ownerAr: String, ownerEn: String, carName: String, navApp: String, startupDua: Boolean) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    val ctx = LocalContext.current
    val isAr = prefs.isArabic
    val tfColors = cockpitTextFieldColors(accent)

    var ownerAr by remember(prefs.ownerNameAr) { mutableStateOf(prefs.ownerNameAr) }
    var ownerEn by remember(prefs.ownerNameEn) { mutableStateOf(prefs.ownerNameEn) }
    var carName by remember(prefs.carName) { mutableStateOf(prefs.carName) }
    var navApp by remember(prefs.preferredNavApp) { mutableStateOf(prefs.preferredNavApp) }
    var startupDua by remember(prefs.startupDuaEnabled) { mutableStateOf(prefs.startupDuaEnabled) }

    val carBitmap = remember(prefs.carPhotoPath, prefs.carPhotoVersion) {
        val f = File(prefs.carPhotoPath)
        if (prefs.carPhotoPath.isNotEmpty() && f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8050912))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .glassCard(24.dp, 0.90f, accent.copy(alpha = 0.5f))
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isAr) "إعداد makmirzaCar 2.0" else "makmirzaCar 2.0 Setup",
                color = accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isAr) {
                    "أدخل بياناتك واختر صورة سيارتك وتطبيق الملاحة المفضل، ثم فعّل الأذونات الأساسية."
                } else {
                    "Enter your profile, pick your vehicle photo and navigation app, and grant system permissions."
                },
                color = CockpitColors.TextSecondary,
                fontSize = 13.5.sp
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = ownerAr,
                    onValueChange = { ownerAr = it },
                    label = { Text(if (isAr) "عبارة الترحيب (بالعربية)" else "Arabic Welcome Greeting") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = ownerEn,
                    onValueChange = { ownerEn = it },
                    label = { Text(if (isAr) "عبارة الترحيب (بالإنجليزية)" else "English Welcome Greeting") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = carName,
                    onValueChange = { carName = it },
                    label = { Text(if (isAr) "اسم السيارة" else "Vehicle Name") },
                    singleLine = true,
                    colors = tfColors,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0x22FFFFFF))
                        .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .clickable(onClick = onPickCarPhoto)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (carBitmap != null) {
                        Image(
                            bitmap = carBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isAr) "اختيار صورة السيارة" else "Pick Car Photo",
                        color = CockpitColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isAr) "تطبيق الملاحة الخارجي:" else "External Navigation App:",
                    color = CockpitColors.TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                NavChoiceChip(
                    label = "Google Maps",
                    selected = navApp == "GOOGLE_MAPS",
                    accent = accent,
                    onClick = { navApp = "GOOGLE_MAPS" }
                )
                NavChoiceChip(
                    label = "Waze",
                    selected = navApp == "WAZE",
                    accent = accent,
                    onClick = { navApp = "WAZE" }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x18FFFFFF))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isAr) "تشغيل دعاء الركوب تلقائياً بعد 30 ثانية من التشغيل" else "Auto-play Riding Prayer (Dua Rukub) 30s after startup",
                    color = CockpitColors.TextPrimary,
                    fontSize = 13.5.sp
                )
                Switch(
                    checked = startupDua,
                    onCheckedChange = { startupDua = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.Black, checkedTrackColor = accent)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Throwable) { }
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "تعيين كشاشة رئيسية" else "Set Default Home", color = CockpitColors.TextPrimary, fontSize = 12.5.sp)
                }

                OutlinedButton(
                    onClick = {
                        try {
                            ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        } catch (_: Throwable) { }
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
                    Text(if (isAr) "إذن الإشعارات والموسيقى" else "Notification Access", color = CockpitColors.TextPrimary, fontSize = 12.5.sp)
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onCancel != null) {
                    OutlinedButton(onClick = onCancel) {
                        Text(if (isAr) "إغلاق" else "Close", color = CockpitColors.TextSecondary)
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Button(
                    onClick = { onSaveAndClose(ownerAr, ownerEn, carName, navApp, startupDua) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
                ) {
                    Icon(Icons.Rounded.DirectionsCar, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isAr) "حفظ والانطلاق" else "Save & Start", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
private fun NavChoiceChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) accent else Color(0x22FFFFFF))
            .border(1.dp, if (selected) accent else Color(0x44FFFFFF), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else CockpitColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
