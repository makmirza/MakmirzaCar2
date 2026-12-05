package com.makmirza.car.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.data.UserPrefsRepository
import kotlinx.coroutines.launch

private data class ComponentToggleItem(
    val key: String,
    val labelAr: String,
    val labelEn: String,
    val checked: Boolean
)

@Composable
fun ScreenComponentsPane(
    prefs: CockpitPrefs,
    repo: UserPrefsRepository,
    accent: Color
) {
    val scope = rememberCoroutineScope()
    val isAr = prefs.isArabic

    val mainItems = listOf(
        ComponentToggleItem("mainShowSpeedBox", "عمود عداد السرعة والمركبة", "Speedometer & Vehicle Column", prefs.mainShowSpeedBox),
        ComponentToggleItem("mainShowCarPhoto", "صورة السيارة أسفل العداد", "Car Photo Showcase", prefs.mainShowCarPhoto),
        ComponentToggleItem("mainShowOilBar", "شريط الزيت والصيانة والوثائق", "Oil & Maintenance Strip", prefs.mainShowOilBar),
        ComponentToggleItem("mainShowPrayer", "بطاقة أوقات الصلاة", "Prayer Times Card", prefs.mainShowPrayer),
        ComponentToggleItem("mainShowMap", "صندوق الخريطة والملاحة", "Navigation & Map Hub", prefs.mainShowMap),
        ComponentToggleItem("mainShowWeather", "بطاقة الطقس وجودة الهواء", "Weather & AQI Card", prefs.mainShowWeather),
        ComponentToggleItem("mainShowTasbeeh", "صندوق المسبحة والأذكار", "Tasbeeh Counter Card", prefs.mainShowTasbeeh),
        ComponentToggleItem("mainShowPods", "بطاقات العد التنازلي", "Countdown Pods", prefs.mainShowPods),
        ComponentToggleItem("mainShowMusic", "صندوق مشغل الموسيقى", "Music Player Card", prefs.mainShowMusic)
    )

    val ssItems = listOf(
        ComponentToggleItem("ssShowDate", "سطر التاريخ أعلى الشاشة", "Top Date Header", prefs.ssShowDate),
        ComponentToggleItem("ssShowSpeedometer", "عداد السرعة الكبير", "Speedometer Dial", prefs.ssShowSpeedometer),
        ComponentToggleItem("ssShowWatch", "الساعة السويسرية واسم اليوم (ثلث)", "Swiss Watch & Thuluth Day", prefs.ssShowWatch),
        ComponentToggleItem("ssShowSpeedLimit", "دائرة حد السرعة", "Speed Limit Sign", prefs.ssShowSpeedLimit),
        ComponentToggleItem("ssShowTelemetryDials", "الدوائر الفضية (الارتفاع، الاتجاه، الطقس، القصوى)", "Luxury Silver Telemetry Dials", prefs.ssShowTelemetryDials),
        ComponentToggleItem("ssShowLiveNav", "شريط الملاحة المباشر (أعلى الوسط)", "Live Turn-by-Turn Top Wedge", prefs.ssShowLiveNav),
        ComponentToggleItem("ssShowPods", "بطاقات العد التنازلي السفلية", "Bottom Countdown Pods", prefs.ssShowPods),
        ComponentToggleItem("ssShowPrayer", "شريط أوقات الصلاة السفلي", "Bottom Prayer Times Bar", prefs.ssShowPrayer)
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isAr) "عناصر الشاشة الرئيسية (اختر ما يظهر)" else "Main Screen Components",
                color = accent,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(onClick = { scope.launch { repo.resetVisibilityFlags(screensaverOnly = false) } }) {
                Text(if (isAr) "إظهار الكل" else "Show All", color = accent, fontSize = 12.sp)
            }
        }

        ComponentToggleGrid(
            items = mainItems,
            isArabic = isAr,
            accent = accent,
            onToggle = { key, value -> scope.launch { repo.setVisibilityFlag(key, value) } }
        )

        HorizontalDivider(color = Color(0x28FFFFFF))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (isAr) "عناصر شاشة التوقف (اختر ما يظهر)" else "Screensaver Components",
                color = CockpitColors.Sky,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold
            )
            OutlinedButton(onClick = { scope.launch { repo.resetVisibilityFlags(screensaverOnly = true) } }) {
                Text(if (isAr) "إظهار الكل" else "Show All", color = CockpitColors.Sky, fontSize = 12.sp)
            }
        }

        ComponentToggleGrid(
            items = ssItems,
            isArabic = isAr,
            accent = CockpitColors.Sky,
            onToggle = { key, value -> scope.launch { repo.setVisibilityFlag(key, value) } }
        )

        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun ComponentToggleGrid(
    items: List<ComponentToggleItem>,
    isArabic: Boolean,
    accent: Color,
    onToggle: (String, Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (item.checked) accent.copy(alpha = 0.14f) else Color(0x16FFFFFF))
                            .border(
                                1.dp,
                                if (item.checked) accent.copy(alpha = 0.55f) else Color(0x24FFFFFF),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onToggle(item.key, !item.checked) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.checked,
                            onCheckedChange = { onToggle(item.key, it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = accent,
                                checkmarkColor = Color.Black,
                                uncheckedColor = CockpitColors.TextSecondary
                            )
                        )
                        Text(
                            text = if (isArabic) item.labelAr else item.labelEn,
                            color = if (item.checked) CockpitColors.TextPrimary else CockpitColors.TextSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (item.checked) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
