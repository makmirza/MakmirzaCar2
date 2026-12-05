package com.makmirza.car.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class FuelRecord(
    val id: String,
    val timestampMs: Long,
    val liters: Double,
    val totalCost: Double,
    val odometerKm: Double,
    val currency: String = "SAR"
)

data class FuelEntryMetrics(
    val record: FuelRecord,
    val distanceSincePrevKm: Double?,
    val litersPer100Km: Double?,
    val costPer100Km: Double?,
    val pricePerLiter: Double
)

data class FuelUsageSummary(
    val avgLitersPer100Km: Double?,
    val avgCostPer100Km: Double?,
    val thisMonthCost: Double,
    val thisMonthLiters: Double,
    val thisMonthFillCount: Int,
    val totalCost: Double,
    val totalLiters: Double,
    val entriesNewestFirst: List<FuelEntryMetrics>
)

class FuelLogStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("makmirza_fuel_logs", Context.MODE_PRIVATE)

    fun getCurrency(): String = prefs.getString("fuel_currency", "SAR")?.trim()?.uppercase()?.ifBlank { "SAR" } ?: "SAR"

    fun setCurrency(code: String) {
        val clean = code.trim().uppercase().take(6).ifBlank { "SAR" }
        prefs.edit().putString("fuel_currency", clean).commit()
    }

    fun loadAll(): List<FuelRecord> {
        val raw = prefs.getString("fuel_json", "[]") ?: "[]"
        return parseJsonArray(raw)
    }

    fun addRecord(liters: Double, totalCost: Double, odometerKm: Double, currency: String): List<FuelRecord> {
        val curCode = currency.trim().uppercase().take(6).ifBlank { getCurrency() }
        setCurrency(curCode)
        val list = loadAll().toMutableList()
        list.add(
            0,
            FuelRecord(
                id = "fuel_${UUID.randomUUID().toString().take(8)}",
                timestampMs = System.currentTimeMillis(),
                liters = liters,
                totalCost = totalCost,
                odometerKm = odometerKm.coerceAtLeast(0.0),
                currency = curCode
            )
        )
        val trimmed = list.sortedByDescending { it.timestampMs }.take(250)
        saveAll(trimmed)
        return trimmed
    }

    fun deleteRecord(id: String): List<FuelRecord> {
        val updated = loadAll().filterNot { it.id == id }
        saveAll(updated)
        return updated
    }

    fun saveAll(records: List<FuelRecord>) {
        prefs.edit().putString("fuel_json", toJsonArray(records).toString()).commit()
    }

    fun exportJsonArray(): JSONArray = toJsonArray(loadAll())

    fun importJsonArray(arr: JSONArray) {
        val parsed = parseJsonArray(arr.toString())
        saveAll(parsed)
        parsed.firstOrNull()?.currency?.takeIf { it.isNotBlank() }?.let { setCurrency(it) }
    }

    private fun toJsonArray(records: List<FuelRecord>): JSONArray {
        val arr = JSONArray()
        for (r in records) {
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("ts", r.timestampMs)
                    .put("liters", r.liters)
                    .put("cost", r.totalCost)
                    .put("odo", r.odometerKm)
                    .put("cur", r.currency)
            )
        }
        return arr
    }

    private fun parseJsonArray(raw: String): List<FuelRecord> {
        val out = mutableListOf<FuelRecord>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    FuelRecord(
                        id = o.optString("id", "fuel_$i"),
                        timestampMs = o.optLong("ts", System.currentTimeMillis()),
                        liters = o.optDouble("liters", 0.0),
                        totalCost = o.optDouble("cost", 0.0),
                        odometerKm = o.optDouble("odo", 0.0),
                        currency = o.optString("cur", "SAR")
                    )
                )
            }
        } catch (_: Throwable) { }
        return out.sortedByDescending { it.timestampMs }
    }

    companion object {
        fun normalizeNumberInput(raw: String): String {
            val sb = StringBuilder()
            var hasDot = false
            for (ch in raw) {
                val mapped = when (ch) {
                    in '0'..'9' -> ch
                    '٠', '۰' -> '0'
                    '١', '۱' -> '1'
                    '٢', '۲' -> '2'
                    '٣', '۳' -> '3'
                    '٤', '۴' -> '4'
                    '٥', '۵' -> '5'
                    '٦', '۶' -> '6'
                    '٧', '۷' -> '7'
                    '٨', '۸' -> '8'
                    '٩', '۹' -> '9'
                    '.', ',', '٫' -> '.'
                    else -> null
                } ?: continue
                if (mapped == '.') {
                    if (!hasDot) {
                        hasDot = true
                        sb.append('.')
                    }
                } else {
                    sb.append(mapped)
                }
            }
            return sb.toString()
        }

        fun parseManualNumber(raw: String): Double? {
            val normalized = normalizeNumberInput(raw.trim())
            return normalized.toDoubleOrNull()
        }

        fun computeSummary(records: List<FuelRecord>): FuelUsageSummary {
            val asc = records.sortedWith(compareBy<FuelRecord> { it.timestampMs }.thenBy { it.odometerKm })
            val metricsList = mutableListOf<FuelEntryMetrics>()

            var segDistTotal = 0.0
            var segLitersTotal = 0.0
            var segCostTotal = 0.0
            var prevWithOdo: FuelRecord? = null

            for (cur in asc) {
                val dist = if (prevWithOdo != null && cur.odometerKm > 0.0 && cur.odometerKm > prevWithOdo.odometerKm) {
                    cur.odometerKm - prevWithOdo.odometerKm
                } else null

                val l100 = if (dist != null && dist >= 1.0 && cur.liters > 0.0) (cur.liters / dist) * 100.0 else null
                val c100 = if (dist != null && dist >= 1.0 && cur.totalCost > 0.0) (cur.totalCost / dist) * 100.0 else null

                if (dist != null && dist >= 1.0 && cur.liters > 0.0) {
                    segDistTotal += dist
                    segLitersTotal += cur.liters
                    segCostTotal += cur.totalCost
                }
                if (cur.odometerKm > 0.0) {
                    prevWithOdo = cur
                }

                metricsList.add(
                    FuelEntryMetrics(
                        record = cur,
                        distanceSincePrevKm = dist,
                        litersPer100Km = l100,
                        costPer100Km = c100,
                        pricePerLiter = if (cur.liters > 0.0) cur.totalCost / cur.liters else 0.0
                    )
                )
            }

            val nowCal = Calendar.getInstance()
            val curYear = nowCal.get(Calendar.YEAR)
            val curMonth = nowCal.get(Calendar.MONTH)
            var monthCost = 0.0
            var monthLiters = 0.0
            var monthFills = 0

            val c = Calendar.getInstance()
            for (r in records) {
                c.timeInMillis = r.timestampMs
                if (c.get(Calendar.YEAR) == curYear && c.get(Calendar.MONTH) == curMonth) {
                    monthCost += r.totalCost
                    monthLiters += r.liters
                    monthFills++
                }
            }

            val avgL100 = if (segDistTotal >= 1.0) (segLitersTotal / segDistTotal) * 100.0 else null
            val avgC100 = if (segDistTotal >= 1.0) (segCostTotal / segDistTotal) * 100.0 else null

            return FuelUsageSummary(
                avgLitersPer100Km = avgL100,
                avgCostPer100Km = avgC100,
                thisMonthCost = monthCost,
                thisMonthLiters = monthLiters,
                thisMonthFillCount = monthFills,
                totalCost = records.sumOf { it.totalCost },
                totalLiters = records.sumOf { it.liters },
                entriesNewestFirst = metricsList.reversed()
            )
        }
    }
}
