package com.makmirza.car.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.BackupPreviewInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupFoundRestoreDialog(
    preview: BackupPreviewInfo,
    isArabic: Boolean,
    accent: Color,
    onRestore: () -> Unit,
    onDeleteAndStartFresh: () -> Unit
) {
    val dateStr = remember(preview.savedAtMs, isArabic) {
        val loc = if (isArabic) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US
        SimpleDateFormat("d MMM yyyy • HH:mm", loc).format(Date(preview.savedAtMs))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE804070E))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .glassCard(26.dp, 0.96f, CockpitColors.Emerald.copy(alpha = 0.72f))
                .clickable(enabled = false) {}
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(CockpitColors.Emerald.copy(alpha = 0.20f))
                    .border(1.5.dp, CockpitColors.Emerald, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Backup, contentDescription = null, tint = CockpitColors.Emerald, modifier = Modifier.size(30.dp))
            }

            Text(
                text = if (isArabic) "تم العثور على نسخة احتياطية سابقة" else "Previous Backup Found",
                color = CockpitColors.Emerald,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (isArabic) {
                    "هل تريد استعادة جميع إعداداتك، مقاسات الشاشة، المدن، إحصائيات المسبحة، سجل الرحلات، والوقود والصيانة — أم حذف النسخة والبدء من جديد؟"
                } else {
                    "Restore all your settings, layout sizes, cities, Tasbeeh stats, trip history, fuel & maintenance logs — or delete it and start over?"
                },
                color = CockpitColors.TextPrimary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x1EFFFFFF))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = if (isArabic) "المركبة: ${preview.carName}  •  آخر حفظ: $dateStr"
                    else "Vehicle: ${preview.carName}  •  Saved: $dateStr",
                    color = accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) {
                        "الرحلات: ${preview.tripCount}  •  تعبئات الوقود: ${preview.fuelCount}  •  إجمالي التسبيح: ${preview.tasbeehTotal}  •  المدن: ${preview.cityCount}"
                    } else {
                        "Trips: ${preview.tripCount}  •  Fuel Logs: ${preview.fuelCount}  •  Tasbeeh Total: ${preview.tasbeehTotal}  •  Cities: ${preview.cityCount}"
                    },
                    color = CockpitColors.TextSecondary,
                    fontSize = 12.sp
                )
                Text(
                    text = "${preview.sourceLabel} (${preview.sizeKb} KB)",
                    color = CockpitColors.TextMuted,
                    fontSize = 11.sp
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onRestore,
                    colors = ButtonDefaults.buttonColors(containerColor = CockpitColors.Emerald, contentColor = Color.Black),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "استعادة البيانات" else "Restore Backup", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onDeleteAndStartFresh,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CockpitColors.Crimson, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "حذف والبدء من جديد" else "Delete & Start Over", color = CockpitColors.Crimson, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
