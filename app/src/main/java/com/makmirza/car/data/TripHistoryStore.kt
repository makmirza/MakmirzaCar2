package com.makmirza.car.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class TripRecord(
    val startTimeMs: Long,
    val endTimeMs: Long,
    val distanceKm: Float,
    val durationMinutes: Int,
    val maxSpeedKmh: Float,
    val avgSpeedKmh: Float,
    val city: String
)

class TripHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("makmirza_trip_history", Context.MODE_PRIVATE)

    fun loadAll(): List<TripRecord> {
        val raw = prefs.getString("trips_json", "[]") ?: "[]"
        return parseJsonArray(raw)
    }

    fun addTrip(record: TripRecord): List<TripRecord> {
        if (record.distanceKm < 0.2f) return loadAll()
        val list = loadAll().toMutableList()
        val duplicate = list.firstOrNull()?.let { first ->
            kotlin.math.abs(first.startTimeMs - record.startTimeMs) < 30_000L &&
                kotlin.math.abs(first.distanceKm - record.distanceKm) < 0.15f
        } ?: false
        if (!duplicate) {
            list.add(0, record)
        }
        val trimmed = list.take(80)
        saveAll(trimmed)
        return trimmed
    }

    fun saveActiveCheckpoint(
        startTimeMs: Long,
        distanceKm: Float,
        maxSpeedKmh: Float,
        city: String
    ) {
        if (distanceKm < 0.15f) return
        prefs.edit()
            .putLong("active_start", startTimeMs)
            .putLong("active_last", System.currentTimeMillis())
            .putFloat("active_dist", distanceKm)
            .putFloat("active_max", maxSpeedKmh)
            .putString("active_city", city)
            .commit()
    }

    fun clearActiveCheckpoint() {
        prefs.edit()
            .remove("active_start")
            .remove("active_last")
            .remove("active_dist")
            .remove("active_max")
            .remove("active_city")
            .commit()
    }

    fun commitPendingCheckpointIfAny(): List<TripRecord> {
        val dist = prefs.getFloat("active_dist", 0f)
        val start = prefs.getLong("active_start", 0L)
        val last = prefs.getLong("active_last", 0L)
        val maxSpd = prefs.getFloat("active_max", 0f)
        val city = prefs.getString("active_city", "") ?: ""
        if (dist >= 0.2f && start > 0L && last >= start) {
            val durMins = (((last - start) / 60_000L).toInt()).coerceAtLeast(1)
            val avgSpd = (dist / (durMins / 60f)).coerceIn(0f, maxSpd.coerceAtLeast(1f))
            addTrip(
                TripRecord(
                    startTimeMs = start,
                    endTimeMs = last,
                    distanceKm = dist,
                    durationMinutes = durMins,
                    maxSpeedKmh = maxSpd,
                    avgSpeedKmh = avgSpd,
                    city = city
                )
            )
        }
        clearActiveCheckpoint()
        return loadAll()
    }

    fun clearAll() {
        prefs.edit().remove("trips_json").commit()
    }

    fun exportJsonArray(): JSONArray = toJsonArray(loadAll())

    fun importJsonArray(arr: JSONArray) {
        saveAll(parseJsonArray(arr.toString()))
    }

    private fun saveAll(records: List<TripRecord>) {
        prefs.edit().putString("trips_json", toJsonArray(records).toString()).commit()
    }

    private fun toJsonArray(records: List<TripRecord>): JSONArray {
        val arr = JSONArray()
        for (t in records) {
            arr.put(
                JSONObject()
                    .put("start", t.startTimeMs)
                    .put("end", t.endTimeMs)
                    .put("dist", t.distanceKm.toDouble())
                    .put("dur", t.durationMinutes)
                    .put("max", t.maxSpeedKmh.toDouble())
                    .put("avg", t.avgSpeedKmh.toDouble())
                    .put("city", t.city)
            )
        }
        return arr
    }

    private fun parseJsonArray(raw: String): List<TripRecord> {
        val out = mutableListOf<TripRecord>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    TripRecord(
                        startTimeMs = o.optLong("start", 0L),
                        endTimeMs = o.optLong("end", 0L),
                        distanceKm = o.optDouble("dist", 0.0).toFloat(),
                        durationMinutes = o.optInt("dur", 1),
                        maxSpeedKmh = o.optDouble("max", 0.0).toFloat(),
                        avgSpeedKmh = o.optDouble("avg", 0.0).toFloat(),
                        city = o.optString("city", "")
                    )
                )
            }
        } catch (_: Throwable) { }
        return out
    }
}
