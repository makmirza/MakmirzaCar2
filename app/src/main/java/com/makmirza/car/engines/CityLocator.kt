package com.makmirza.car.engines

import android.content.Context
import android.location.Geocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

object CityLocator {
    @Suppress("DEPRECATION")
    suspend fun resolveCityName(context: Context, lat: Double, lon: Double, isArabic: Boolean): String? =
        withContext(Dispatchers.IO) {
            val locale = if (isArabic) Locale("ar", "SA") else Locale.US
            try {
                if (Geocoder.isPresent()) {
                    val list = Geocoder(context, locale).getFromLocation(lat, lon, 1)
                    val addr = list?.firstOrNull()
                    val candidate = listOfNotNull(
                        addr?.locality,
                        addr?.subAdminArea,
                        addr?.adminArea
                    ).firstOrNull { it.isNotBlank() }
                    if (!candidate.isNullOrBlank()) return@withContext candidate.trim()
                }
            } catch (_: Throwable) { }

            try {
                val lang = if (isArabic) "ar" else "en"
                val urlStr = String.format(
                    Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?lat=%.5f&lon=%.5f&format=json&zoom=10&accept-language=%s",
                    lat, lon, lang
                )
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "MakmirzaCar/2.0 (Android Automotive Launcher)")
                }
                if (conn.responseCode != 200) return@withContext null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()
                val addr = JSONObject(body).optJSONObject("address") ?: return@withContext null
                val keys = listOf("city", "town", "village", "municipality", "county", "state")
                for (k in keys) {
                    val v = addr.optString(k, "").trim()
                    if (v.isNotEmpty()) return@withContext v
                }
            } catch (_: Throwable) { }
            null
        }
}
