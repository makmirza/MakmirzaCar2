package com.makmirza.car.engines

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerCalcMethod(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaOffsetMin: Int?
) {
    UMM_AL_QURA("UMM_AL_QURA", "أم القرى (السعودية)", "Umm al-Qura (KSA)", 18.5, null, 90),
    MWL("MWL", "رابطة العالم الإسلامي", "Muslim World League", 18.0, 17.0, null),
    EGYPTIAN("EGYPTIAN", "الهيئة المصرية العامة", "Egyptian General", 19.5, 17.5, null),
    KARACHI("KARACHI", "جامعة كراتشي", "Karachi", 18.0, 18.0, null),
    ISNA("ISNA", "أمريكا الشمالية (ISNA)", "ISNA", 15.0, 15.0, null);

    companion object {
        fun fromId(id: String): PrayerCalcMethod = entries.firstOrNull { it.id == id } ?: UMM_AL_QURA
    }
}

data class PrayerSnapshot(
    val method: PrayerCalcMethod,
    val times: List<String>,
    val prayerMinutes: List<Int>,
    val nextIndex: Int,
    val nextNameAr: String,
    val nextNameEn: String,
    val remainingHms: String,
    val sunriseMin: Int,
    val maghribMin: Int,
    val fajrMin: Int,
    val ishaMin: Int
)

object PrayerCalculator {
    val namesAr = listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء")
    val namesEn = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")

    fun compute(
        lat: Double,
        lon: Double,
        methodId: String = "UMM_AL_QURA",
        hanafiAsr: Boolean = false,
        offsetsMin: List<Int> = listOf(0, 0, 0, 0, 0)
    ): PrayerSnapshot {
        val method = PrayerCalcMethod.fromId(methodId)
        val now = Calendar.getInstance()
        val hrs = computeHours(now, lat, lon, method, hanafiAsr, offsetsMin)
        val five = listOf(hrs[0], hrs[2], hrs[3], hrs[4], hrs[5])
        val formatted = five.map { format12h(it) }

        val nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600.0 +
            now.get(Calendar.MINUTE) * 60.0 +
            now.get(Calendar.SECOND)

        var nextIdx = -1
        var diffSec = 0L
        for (i in 0..4) {
            val pSec = five[i] * 3600.0
            if (pSec > nowSec) {
                nextIdx = i
                diffSec = (pSec - nowSec).roundToInt().toLong()
                break
            }
        }
        if (nextIdx == -1) {
            val tom = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
            val tomHrs = computeHours(tom, lat, lon, method, hanafiAsr, offsetsMin)
            nextIdx = 0
            diffSec = ((24.0 * 3600.0 - nowSec) + tomHrs[0] * 3600.0).roundToInt().toLong()
        }

        val h = diffSec / 3600
        val m = (diffSec % 3600) / 60
        val s = diffSec % 60
        val rem = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

        return PrayerSnapshot(
            method = method,
            times = formatted,
            prayerMinutes = five.map { toMin(it) },
            nextIndex = nextIdx,
            nextNameAr = namesAr[nextIdx],
            nextNameEn = namesEn[nextIdx],
            remainingHms = rem,
            sunriseMin = toMin(hrs[1]),
            maghribMin = toMin(hrs[4]),
            fajrMin = toMin(hrs[0]),
            ishaMin = toMin(hrs[5])
        )
    }

    private fun computeHours(
        cal: Calendar,
        lat: Double,
        lon: Double,
        method: PrayerCalcMethod,
        hanafiAsr: Boolean,
        offsetsMin: List<Int>
    ): DoubleArray {
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val tz = TimeZone.getDefault().getOffset(cal.timeInMillis) / 3_600_000.0

        val jd = julianDate(year, month, day) - lon / 360.0
        val d = jd - 2451545.0

        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
        val e = 23.439 - 0.00000036 * d
        val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
        val eqt = q / 15.0 - fixHour(ra)
        val decl = asinDeg(sinDeg(e) * sinDeg(l))

        val dhuhr = fixHour(12.0 - eqt) + tz - lon / 15.0
        val fajr = dhuhr - hourAngle(-method.fajrAngle, lat, decl)
        val sunrise = dhuhr - hourAngle(-0.833, lat, decl)
        val shadowFactor = if (hanafiAsr) 2.0 else 1.0
        val asrAlt = atanDeg(1.0 / (shadowFactor + tanDeg(abs(lat - decl))))
        val asr = dhuhr + hourAngle(asrAlt, lat, decl)
        val maghrib = dhuhr + hourAngle(-0.833, lat, decl)
        val isha = if (method.ishaOffsetMin != null) {
            maghrib + method.ishaOffsetMin / 60.0
        } else {
            dhuhr + hourAngle(-(method.ishaAngle ?: 17.0), lat, decl)
        }

        val o0 = offsetsMin.getOrElse(0) { 0 } / 60.0
        val o1 = offsetsMin.getOrElse(1) { 0 } / 60.0
        val o2 = offsetsMin.getOrElse(2) { 0 } / 60.0
        val o3 = offsetsMin.getOrElse(3) { 0 } / 60.0
        val o4 = offsetsMin.getOrElse(4) { 0 } / 60.0

        return doubleArrayOf(
            fixHour(fajr + o0),
            fixHour(sunrise),
            fixHour(dhuhr + 2.0 / 60.0 + o1),
            fixHour(asr + o2),
            fixHour(maghrib + 1.0 / 60.0 + o3),
            fixHour(isha + o4)
        )
    }

    private fun hourAngle(altDeg: Double, lat: Double, decl: Double): Double {
        val raw = (sinDeg(altDeg) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
        return acosDeg(raw.coerceIn(-1.0, 1.0)) / 15.0
    }

    private fun julianDate(yIn: Int, mIn: Int, d: Int): Double {
        var y = yIn
        var m = mIn
        if (m <= 2) { y -= 1; m += 12 }
        val a = y / 100
        val b = 2 - a + a / 4
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + d + b - 1524.5
    }

    private fun toMin(hr: Double): Int = ((hr * 60.0).roundToInt() % 1440 + 1440) % 1440

    private fun format12h(hr: Double): String {
        val total = toMin(hr)
        val h24 = total / 60
        val m = total % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        return String.format(Locale.US, "%d:%02d", h12, m)
    }

    private fun sinDeg(x: Double) = sin(Math.toRadians(x))
    private fun cosDeg(x: Double) = cos(Math.toRadians(x))
    private fun tanDeg(x: Double) = tan(Math.toRadians(x))
    private fun asinDeg(x: Double) = Math.toDegrees(asin(x))
    private fun acosDeg(x: Double) = Math.toDegrees(acos(x))
    private fun atanDeg(x: Double) = Math.toDegrees(atan(x))
    private fun atan2Deg(y: Double, x: Double) = Math.toDegrees(atan2(y, x))
    private fun fixAngle(a: Double): Double { val v = a - 360.0 * floor(a / 360.0); return if (v < 0) v + 360.0 else v }
    private fun fixHour(a: Double): Double { val v = a - 24.0 * floor(a / 24.0); return if (v < 0) v + 24.0 else v }
}
