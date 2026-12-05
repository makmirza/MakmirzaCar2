package com.makmirza.car.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class WeatherCity(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double
)

class WeatherCityStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("makmirza_weather_cities", Context.MODE_PRIVATE)

    fun defaultCities(): List<WeatherCity> = listOf(
        WeatherCity("makkah", "مكة المكرمة", "Makkah", 21.3891, 39.8579),
        WeatherCity("jeddah", "جدة", "Jeddah", 21.4858, 39.1925),
        WeatherCity("taif", "الطائف", "Taif", 21.2703, 40.4158),
        WeatherCity("riyadh", "الرياض", "Riyadh", 24.7136, 46.6753),
        WeatherCity("istanbul", "إسطنبول", "Istanbul", 41.0082, 28.9784),
        WeatherCity("karabuk", "كارابوك (تركيا)", "Karabük, Turkey", 41.2049, 32.6277),
        WeatherCity("tashkent", "طشقند", "Tashkent", 41.3111, 69.2797)
    )

    fun load(): List<WeatherCity> {
        val raw = prefs.getString("cities_json", null)
        if (raw.isNullOrBlank()) return defaultCities()
        val out = mutableListOf<WeatherCity>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    WeatherCity(
                        id = o.optString("id", UUID.randomUUID().toString().take(8)),
                        nameAr = o.optString("ar", ""),
                        nameEn = o.optString("en", ""),
                        lat = o.optDouble("lat", 0.0),
                        lon = o.optDouble("lon", 0.0)
                    )
                )
            }
        } catch (_: Throwable) { }
        return if (out.isEmpty()) defaultCities() else out
    }

    fun save(cities: List<WeatherCity>) {
        val arr = JSONArray()
        for (c in cities) {
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("ar", c.nameAr)
                    .put("en", c.nameEn)
                    .put("lat", c.lat)
                    .put("lon", c.lon)
            )
        }
        prefs.edit().putString("cities_json", arr.toString()).commit()
    }

    fun resetToDefaults(): List<WeatherCity> {
        val defaults = defaultCities()
        save(defaults)
        return defaults
    }

    fun exportJsonArray(): JSONArray {
        val arr = JSONArray()
        for (c in load()) {
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("ar", c.nameAr)
                    .put("en", c.nameEn)
                    .put("lat", c.lat)
                    .put("lon", c.lon)
            )
        }
        return arr
    }

    fun importJsonArray(arr: JSONArray) {
        val out = mutableListOf<WeatherCity>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                WeatherCity(
                    id = o.optString("id", "city_$i"),
                    nameAr = o.optString("ar", ""),
                    nameEn = o.optString("en", ""),
                    lat = o.optDouble("lat", 0.0),
                    lon = o.optDouble("lon", 0.0)
                )
            )
        }
        if (out.isNotEmpty()) save(out)
    }
}
