package com.makmirza.car.engines

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.math.roundToInt

data class WeatherSnapshot(
    val tempC: Int = 29,
    val feelsLikeC: Int = 30,
    val highC: Int = 33,
    val lowC: Int = 23,
    val humidity: Int = 48,
    val pressureHpa: Int = 1013,
    val windKmh: Int = 14,
    val cloudCover: Int = 10,
    val rainProb: Int = 0,
    val aqi: Int = -1,
    val wmoCode: Int = 0,
    val isDay: Boolean = true,
    val loaded: Boolean = false
) {
    fun conditionText(isArabic: Boolean): String = when (wmoCode) {
        0 -> if (isArabic) "سماء صافية" else "Clear Sky"
        1, 2 -> if (isArabic) "غائم جزئياً" else "Partly Cloudy"
        3 -> if (isArabic) "غائم كلياً" else "Overcast"
        45, 48 -> if (isArabic) "ضباب / عوالق" else "Fog / Haze"
        51, 53, 55, 56, 57 -> if (isArabic) "رذاذ خفيف" else "Drizzle"
        61, 63, 65, 80, 81, 82 -> if (isArabic) "أمطار" else "Rain"
        95, 96, 99 -> if (isArabic) "عاصفة رعدية" else "Thunderstorm"
        else -> if (isArabic) "طقس معتدل" else "Fair"
    }

    fun aqiLabel(isArabic: Boolean): String = when {
        aqi < 0 -> "--"
        aqi <= 50 -> if (isArabic) "جيد ($aqi)" else "Good ($aqi)"
        aqi <= 100 -> if (isArabic) "متوسط ($aqi)" else "Moderate ($aqi)"
        aqi <= 150 -> if (isArabic) "متأثر ($aqi)" else "Sensitive ($aqi)"
        else -> if (isArabic) "غير صحي ($aqi)" else "Poor ($aqi)"
    }

    fun aqiColorHex(): Long = when {
        aqi < 0 -> 0xFF94A3B8L
        aqi <= 50 -> 0xFF34D399L
        aqi <= 100 -> 0xFFFBBF24L
        aqi <= 150 -> 0xFFF97316L
        else -> 0xFFEF4444L
    }

    val isRainy: Boolean get() = wmoCode in listOf(51, 53, 55, 56, 57, 61, 63, 65, 80, 81, 82, 95, 96, 99)
    val isCloudy: Boolean get() = cloudCover >= 25 || wmoCode in listOf(1, 2, 3, 45, 48) || isRainy
    val isHazy: Boolean get() = wmoCode == 45 || wmoCode == 48
}

object WeatherEngine {
    suspend fun fetch(lat: Double, lon: Double): WeatherSnapshot? = withContext(Dispatchers.IO) {
        try {
            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,cloud_cover,pressure_msl,wind_speed_10m&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1",
                lat, lon
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return@withContext null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val cur = root.getJSONObject("current")
            val daily = root.optJSONObject("daily")
            val hi = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, cur.optDouble("temperature_2m", 29.0))
                ?: cur.optDouble("temperature_2m", 29.0)
            val lo = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, cur.optDouble("temperature_2m", 23.0))
                ?: cur.optDouble("temperature_2m", 23.0)
            val rainPct = daily?.optJSONArray("precipitation_probability_max")?.optInt(0, 0) ?: 0

            val aqiVal = fetchUsAqi(lat, lon)

            WeatherSnapshot(
                tempC = cur.optDouble("temperature_2m", 29.0).roundToInt(),
                feelsLikeC = cur.optDouble("apparent_temperature", 29.0).roundToInt(),
                highC = hi.roundToInt(),
                lowC = lo.roundToInt(),
                humidity = cur.optInt("relative_humidity_2m", 48),
                pressureHpa = cur.optDouble("pressure_msl", 1013.0).roundToInt(),
                windKmh = cur.optDouble("wind_speed_10m", 14.0).roundToInt(),
                cloudCover = cur.optInt("cloud_cover", 10),
                rainProb = rainPct.coerceIn(0, 100),
                aqi = aqiVal,
                wmoCode = cur.optInt("weather_code", 0),
                isDay = cur.optInt("is_day", 1) == 1,
                loaded = true
            )
        } catch (_: Throwable) {
            null
        }
    }

    private fun fetchUsAqi(lat: Double, lon: Double): Int {
        return try {
            val aqUrl = String.format(
                Locale.US,
                "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&current=us_aqi",
                lat, lon
            )
            val conn = (URL(aqUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) {
                conn.disconnect()
                return -1
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val cur = JSONObject(body).optJSONObject("current") ?: return -1
            if (cur.isNull("us_aqi")) -1 else cur.optInt("us_aqi", -1)
        } catch (_: Throwable) {
            -1
        }
    }
}
