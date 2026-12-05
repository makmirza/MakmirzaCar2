package com.makmirza.car.engines

import android.location.Location
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class PlaceSearchResult(
    val name: String,
    val subtitle: String,
    val lat: Double,
    val lon: Double
)

data class RouteStep(
    val lat: Double,
    val lon: Double,
    val instructionAr: String,
    val instructionEn: String,
    val roadName: String,
    val distanceM: Double
)

data class ActiveRoute(
    val destinationName: String,
    val destLat: Double,
    val destLon: Double,
    val polyline: List<Pair<Double, Double>>,
    val steps: List<RouteStep>,
    val totalDistanceM: Double,
    val totalDurationSec: Double
)

object NavigationEngine {

    suspend fun searchPlaces(query: String, biasLat: Double, biasLon: Double): List<PlaceSearchResult> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.isEmpty()) return@withContext emptyList()
            try {
                val enc = URLEncoder.encode(q, "UTF-8")
                val viewbox = String.format(
                    Locale.US,
                    "%.4f,%.4f,%.4f,%.4f",
                    biasLon - 1.5, biasLat + 1.5, biasLon + 1.5, biasLat - 1.5
                )
                val urlStr = "https://nominatim.openstreetmap.org/search?q=$enc&format=json&limit=6&viewbox=$viewbox&accept-language=ar,en"
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000
                    readTimeout = 8000
                    setRequestProperty("User-Agent", "MakmirzaCar/2.0 (Android Automotive Launcher)")
                }
                if (conn.responseCode != 200) return@withContext emptyList()
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                conn.disconnect()

                val arr = JSONArray(body)
                val out = ArrayList<PlaceSearchResult>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val disp = o.optString("display_name", "")
                    val parts = disp.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                    val title = parts.firstOrNull() ?: q
                    val sub = parts.drop(1).take(3).joinToString("، ")
                    out.add(
                        PlaceSearchResult(
                            name = title,
                            subtitle = sub,
                            lat = o.optString("lat").toDoubleOrNull() ?: continue,
                            lon = o.optString("lon").toDoubleOrNull() ?: continue
                        )
                    )
                }
                out
            } catch (_: Throwable) {
                emptyList()
            }
        }

    suspend fun computeRoute(
        startLat: Double,
        startLon: Double,
        dest: PlaceSearchResult
    ): ActiveRoute? = withContext(Dispatchers.IO) {
        try {
            val urlStr = String.format(
                Locale.US,
                "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
                startLon, startLat, dest.lon, dest.lat
            )
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 9000
                readTimeout = 9000
                setRequestProperty("User-Agent", "MakmirzaCar/2.0")
            }
            if (conn.responseCode != 200) return@withContext null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val root = JSONObject(body)
            val routes = root.optJSONArray("routes") ?: return@withContext null
            if (routes.length() == 0) return@withContext null
            val r0 = routes.getJSONObject(0)

            val coords = r0.getJSONObject("geometry").getJSONArray("coordinates")
            val poly = ArrayList<Pair<Double, Double>>(coords.length())
            for (i in 0 until coords.length()) {
                val c = coords.getJSONArray(i)
                poly.add(Pair(c.getDouble(1), c.getDouble(0)))
            }

            val stepsOut = ArrayList<RouteStep>()
            val legs = r0.optJSONArray("legs")
            if (legs != null && legs.length() > 0) {
                val steps = legs.getJSONObject(0).optJSONArray("steps")
                if (steps != null) {
                    for (i in 0 until steps.length()) {
                        val st = steps.getJSONObject(i)
                        val man = st.getJSONObject("maneuver")
                        val loc = man.getJSONArray("location")
                        val type = man.optString("type", "continue")
                        val mod = man.optString("modifier", "")
                        val road = st.optString("name", "")
                        val dist = st.optDouble("distance", 0.0)
                        stepsOut.add(
                            RouteStep(
                                lat = loc.getDouble(1),
                                lon = loc.getDouble(0),
                                instructionAr = buildArInstruction(type, mod, road),
                                instructionEn = buildEnInstruction(type, mod, road),
                                roadName = road,
                                distanceM = dist
                            )
                        )
                    }
                }
            }

            ActiveRoute(
                destinationName = dest.name,
                destLat = dest.lat,
                destLon = dest.lon,
                polyline = poly,
                steps = stepsOut,
                totalDistanceM = r0.optDouble("distance", 0.0),
                totalDurationSec = r0.optDouble("duration", 0.0)
            )
        } catch (_: Throwable) {
            null
        }
    }

    fun nextStepAndDistance(route: ActiveRoute, curLat: Double, curLon: Double): Pair<RouteStep, Double>? {
        if (route.steps.isEmpty()) return null
        val res = FloatArray(1)
        var bestIdx = 0
        var bestDist = Double.MAX_VALUE
        for (i in route.steps.indices) {
            val st = route.steps[i]
            Location.distanceBetween(curLat, curLon, st.lat, st.lon, res)
            if (res[0] < bestDist) {
                bestDist = res[0].toDouble()
                bestIdx = i
            }
        }
        val targetIdx = if (bestDist < 35.0 && bestIdx + 1 < route.steps.size) bestIdx + 1 else bestIdx
        val target = route.steps[targetIdx]
        Location.distanceBetween(curLat, curLon, target.lat, target.lon, res)
        return Pair(target, res[0].toDouble())
    }

    fun formatDist(meters: Double, isArabic: Boolean): String {
        return if (meters >= 1000.0) {
            val km = meters / 1000.0
            if (isArabic) String.format(Locale.US, "%.1f كم", km) else String.format(Locale.US, "%.1f km", km)
        } else {
            val m = (meters / 10.0).toInt() * 10
            if (isArabic) "$m م" else "$m m"
        }
    }

    fun formatEta(sec: Double, isArabic: Boolean): String {
        val mins = (sec / 60.0).toInt().coerceAtLeast(1)
        val h = mins / 60
        val m = mins % 60
        return when {
            h > 0 && isArabic -> "${h} س ${m} د"
            h > 0 -> "${h}h${m}m"
            isArabic -> "$m دقيقة"
            else -> "$m min"
        }
    }

    private fun buildArInstruction(type: String, mod: String, road: String): String {
        val base = when (type) {
            "depart" -> "انطلق"
            "arrive" -> "وصلت إلى وجهتك"
            "roundabout", "rotary" -> "ادخل الدوار"
            "merge" -> "اندمج في الطريق"
            "fork" -> if (mod.contains("left")) "الزم اليسار عند المفرق" else "الزم اليمين عند المفرق"
            "off ramp" -> "اسلك المخرج"
            else -> when {
                mod.contains("uturn") -> "انعطف للخلف"
                mod.contains("sharp left") -> "انعطف بحدة يساراً"
                mod.contains("sharp right") -> "انعطف بحدة يميناً"
                mod.contains("slight left") -> "اتجه قليلاً لليسار"
                mod.contains("slight right") -> "اتجه قليلاً لليمين"
                mod.contains("left") -> "انعطف يساراً"
                mod.contains("right") -> "انعطف يميناً"
                else -> "استمر للأمام"
            }
        }
        return if (road.isNotEmpty() && type != "arrive") "$base نحو $road" else base
    }

    private fun buildEnInstruction(type: String, mod: String, road: String): String {
        val base = when (type) {
            "depart" -> "Head out"
            "arrive" -> "Arrive at destination"
            "roundabout", "rotary" -> "Enter roundabout"
            "merge" -> "Merge"
            "fork" -> if (mod.contains("left")) "Keep left" else "Keep right"
            "off ramp" -> "Take exit"
            else -> when {
                mod.contains("uturn") -> "Make a U-turn"
                mod.contains("left") -> "Turn left"
                mod.contains("right") -> "Turn right"
                else -> "Continue straight"
            }
        }
        return if (road.isNotEmpty() && type != "arrive") "$base onto$road" else base
    }
}
