package com.makmirza.car.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object SystemPermissionCheck {
    fun isDefaultHomeLauncher(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == context.packageName
        } catch (_: Throwable) {
            false
        }
    }

    fun isNotificationAccessEnabled(context: Context): Boolean {
        return try {
            val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            !enabled.isNullOrBlank() && enabled.contains(context.packageName)
        } catch (_: Throwable) {
            false
        }
    }
}

@Composable
fun DefaultHomePromptDialog(
    isArabic: Boolean,
    accent: Color,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = Color(0xFF111827),
        icon = { Icon(Icons.Rounded.Home, contentDescription = null, tint = accent) },
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = {
            Text(
                text = if (isArabic) "تعيين كشاشة رئيسية افتراضية" else "Set as Default Home Launcher",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isArabic) {
                    "هل تريد تعيين makmirzaCar 2.0 كشاشة رئيسية افتراضية للسيارة عند الضغط على زر الرئيسية؟"
                } else {
                    "Would you like to set makmirzaCar 2.0 as your default car Home launcher?"
                },
                fontSize = 14.5.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(if (isArabic) "نعم، تعيين الآن" else "Yes, Set Now", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(if (isArabic) "لا، اسألني لاحقاً" else "No, Ask Next Time", color = CockpitColors.TextSecondary)
            }
        }
    )
}

@Composable
fun NotificationPermissionPromptDialog(
    isArabic: Boolean,
    accent: Color,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDecline,
        containerColor = Color(0xFF111827),
        icon = { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = CockpitColors.Sky) },
        titleContentColor = CockpitColors.TextPrimary,
        textContentColor = CockpitColors.TextSecondary,
        title = {
            Text(
                text = if (isArabic) "تفعيل إذن الإشعارات والموسيقى" else "Enable Notification & Media Access",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = if (isArabic) {
                    "يحتاج makmirzaCar 2.0 إلى إذن الإشعارات لعرض اسم الأغنية وصورة الألبوم والتحكم في يوتيوب ميوزك."
                } else {
                    "makmirzaCar 2.0 needs Notification Access to display track info, album art, and control YouTube Music."
                },
                fontSize = 14.5.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black)
            ) {
                Text(if (isArabic) "نعم، تفعيل الإذن" else "Yes, Enable", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDecline) {
                Text(if (isArabic) "لا، اسألني لاحقاً" else "No, Ask Next Time", color = CockpitColors.TextSecondary)
            }
        }
    )
}
