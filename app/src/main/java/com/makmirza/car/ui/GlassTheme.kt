package com.makmirza.car.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object CockpitColors {
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFB8C5D9)
    val TextMuted = Color(0xFF7D8DA6)
    val Gold = Color(0xFFE5B85B)
    val Emerald = Color(0xFF34D399)
    val Sky = Color(0xFF38BDF8)
    val Crimson = Color(0xFFD93829)
}

@Composable
fun MakmirzaTheme(
    accent: Color,
    content: @Composable () -> Unit
) {
    val scheme = darkColorScheme(
        primary = accent,
        onPrimary = Color.Black,
        secondary = CockpitColors.Sky,
        onSecondary = Color.Black,
        background = Color(0xFF060A12),
        onBackground = CockpitColors.TextPrimary,
        surface = Color(0xFF111827),
        onSurface = CockpitColors.TextPrimary,
        surfaceVariant = Color(0xFF1E293B),
        onSurfaceVariant = CockpitColors.TextSecondary,
        outline = Color(0x66FFFFFF)
    )
    MaterialTheme(colorScheme = scheme, content = content)
}

@Composable
fun cockpitTextFieldColors(accent: Color = MaterialTheme.colorScheme.primary): TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = CockpitColors.TextPrimary,
        unfocusedTextColor = CockpitColors.TextPrimary,
        cursorColor = accent,
        focusedBorderColor = accent,
        unfocusedBorderColor = Color(0x66FFFFFF),
        focusedLabelColor = accent,
        unfocusedLabelColor = CockpitColors.TextSecondary,
        focusedPlaceholderColor = CockpitColors.TextMuted,
        unfocusedPlaceholderColor = CockpitColors.TextMuted
    )
}

fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
        when (ch) {
            in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
            in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
            '٫', '،' -> sb.append('.')
            else -> sb.append(ch)
        }
    }
    return sb.toString()
}

fun isNumericInputChar(ch: Char, allowDecimal: Boolean): Boolean {
    return ch in '0'..'9' || ch in '٠'..'٩' || ch in '۰'..'۹' ||
        (allowDecimal && (ch == '.' || ch == '٫'))
}

fun dynamicSkyBrush(hour24: Int, adaptiveDim: Boolean): Brush {
    val colors = when {
        hour24 in 4..6 -> listOf(Color(0xFF0A1426), Color(0xFF1A2A4A), Color(0xFF2D1E34))
        hour24 in 7..16 -> listOf(Color(0xFF0B1524), Color(0xFF132642), Color(0xFF0A1220))
        hour24 in 17..19 -> listOf(Color(0xFF171326), Color(0xFF2F1D2E), Color(0xFF0B101B))
        else -> listOf(Color(0xFF04070D), Color(0xFF0A111F), Color(0xFF05080F))
    }
    val adjusted = if (adaptiveDim && (hour24 >= 19 || hour24 < 5)) {
        colors.map { it.copy(alpha = 1f) }
    } else colors
    return Brush.linearGradient(adjusted)
}

fun Modifier.glassCard(
    cornerRadius: Dp = 20.dp,
    alpha: Float = 0.62f,
    highlightBorder: Color = Color(0x42FFFFFF)
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1A2233).copy(alpha = alpha),
                    Color(0xFF0D1320).copy(alpha = (alpha + 0.14f).coerceAtMost(0.92f))
                )
            )
        )
        .border(1.dp, highlightBorder, shape)
}

object DateHeaderFormatter {
    private val daysAr = arrayOf("", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val gregAr = arrayOf(
        "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
        "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
    )
    private val hijriAr = arrayOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )
    private val hijriEn = arrayOf(
        "Muharram", "Safar", "Rabi I", "Rabi II",
        "Jumada I", "Jumada II", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    fun singleLine(isArabic: Boolean): String {
        val now = Calendar.getInstance()
        val hijri = formatHijri(now, isArabic)
        return if (isArabic) {
            val dow = now.get(Calendar.DAY_OF_WEEK)
            val day = if (dow in 1..7) daysAr[dow] else ""
            val greg = "${now.get(Calendar.DAY_OF_MONTH)} ${gregAr[now.get(Calendar.MONTH)]} ${now.get(Calendar.YEAR)} م"
            if (hijri.isEmpty()) "$day  •  $greg" else "$day  •  $hijri  •  $greg"
        } else {
            val day = SimpleDateFormat("EEEE", Locale.ENGLISH).format(now.time)
            val greg = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(now.time)
            if (hijri.isEmpty()) "$day  •  $greg" else "$day  •  $hijri  •  $greg"
        }
    }

    private fun formatHijri(cal: Calendar, isArabic: Boolean): String {
        if (Build.VERSION.SDK_INT >= 24) {
            try {
                val ul = android.icu.util.ULocale.forLanguageTag("ar-SA-u-ca-islamic-umalqura")
                val ic = android.icu.util.Calendar.getInstance(ul)
                ic.timeInMillis = cal.timeInMillis
                val d = ic.get(android.icu.util.Calendar.DAY_OF_MONTH)
                val m = ic.get(android.icu.util.Calendar.MONTH)
                val y = ic.get(android.icu.util.Calendar.YEAR)
                val mName = if (m in 0..11) (if (isArabic) hijriAr[m] else hijriEn[m]) else ""
                return if (isArabic) "$d $mName $y هـ" else "$d $mName $y AH"
            } catch (_: Throwable) { }
        }
        return ""
    }
}
