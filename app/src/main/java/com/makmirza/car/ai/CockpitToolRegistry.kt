package com.makmirza.car.ai

import android.content.Context
import android.content.Intent
import com.makmirza.car.data.CockpitPrefs
import com.makmirza.car.engines.PrayerSnapshot
import com.makmirza.car.engines.QiblaEngine
import com.makmirza.car.engines.WeatherSnapshot
import com.makmirza.car.services.TelemetrySnapshot
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.roundToInt

data class CockpitLiveSnapshot(
    val prefs: CockpitPrefs,
    val telemetry: TelemetrySnapshot,
    val weather: WeatherSnapshot,
    val prayer: PrayerSnapshot,
    val activeLat: Double,
    val activeLon: Double,
    val cityName: String
)

interface CockpitActions {
    fun getSnapshot(): CockpitLiveSnapshot
    fun navigateInApp(destination: String)
    fun launchExternalNav(destination: String, app: String)
    fun setMapExpanded(expanded: Boolean)
    fun mediaAction(action: String)
    fun duaAction(type: String)
    fun openQibla()
    fun setSpeedLimit(kmh: Int)
    fun setThemeAccent(hex: Long, glassAlpha: Float?)
    fun setLanguage(isArabic: Boolean)
    fun navigateUi(target: String)
    fun resetTripOdometer()
    fun openHotspot()
    fun setPreferredNavApp(app: String)
}

object CockpitToolRegistry {

    fun buildSystemPrompt(snap: CockpitLiveSnapshot): String {
        val isAr = snap.prefs.isArabic
        val isFemaleVoice = snap.prefs.aiVoiceName !in listOf("Puck", "Charon")
        val arabicDirective = when (snap.prefs.aiArabicStyle) {
            "SAUDI" -> "When speaking or writing in Arabic, use a natural, polite Saudi dialect (اللهجة السعودية)."
            "GULF" -> "When speaking or writing in Arabic, use a natural, polite Gulf dialect (اللهجة الخليجية)."
            "LEVANTINE" -> "When speaking or writing in Arabic, use a natural, polite Levantine dialect (اللهجة الشامية)."
            else -> "When speaking or writing in Arabic, strictly speak pure, eloquent Literary Arabic / Modern Standard Arabic (العربية الفصحى السليمة) with clear standard pronunciation. Do NOT use any regional dialect, local accent, or colloquial slang."
        }
        return buildString {
            append("You are the in-car AI co-pilot built inside makmirzaCar 2.0 for ")
            append(if (isAr) snap.prefs.ownerNameAr else snap.prefs.ownerNameEn)
            append(" driving ")
            append(snap.prefs.carName)
            append(".\n")
            append("Current city: ${snap.cityName}. Active UI language: ${if (isAr) "Arabic" else "English"}.\n")
            if (isFemaleVoice) {
                append("Persona: Speak in a clear, warm female assistant persona.\n")
            }
            append("Rules:\n")
            append("1. Always respond in the same language the driver speaks (Arabic or English). Keep replies concise (1 to 2 short sentences) so the driver stays focused on the road.\n")
            append("2. Arabic Language Style: $arabicDirective\n")
            append("3. Whenever the driver asks to control any car app feature, check vehicle/weather/prayer/oil info, open Qibla, play Quran/music/dua, navigate, or change settings, ALWAYS call the matching tool immediately instead of guessing.\n")
            append("4. Never read raw JSON or code symbols aloud.\n")
            append("5. Stay completely silent until the user speaks a clear request. NEVER introduce yourself, NEVER say that you are ready, and NEVER switch voices or imitate other voices.\n")
        }
    }

    fun geminiFunctionDeclarations(): JSONArray {
        val arr = JSONArray()
        arr.put(decl(
            "get_cockpit_status",
            "Read live vehicle speed, trip km, oil maintenance remaining km, tilt pitch/roll, current city, weather temp/feels-like/AQI/rain%, and next prayer name & countdown."
        ))
        arr.put(decl(
            "navigate_to",
            "Start navigation to a destination inside the cockpit map or launch Google Maps / Waze.",
            mapOf(
                "destination" to prop("STRING", "Place name or address to navigate to."),
                "app" to prop("STRING", "Optional: IN_APP (default), GOOGLE_MAPS, or WAZE.")
            ),
            listOf("destination")
        ))
        arr.put(decl(
            "toggle_map_expand",
            "Expand the navigation map full screen or return to split cockpit view.",
            mapOf("expanded" to prop("BOOLEAN", "True for full screen map, false for cockpit view.")),
            listOf("expanded")
        ))
        arr.put(decl(
            "media_control",
            "Control active music playback or open YouTube, YouTube Music, or Official Saudi Quran Live TV.",
            mapOf("action" to prop("STRING", "One of: PLAY_PAUSE, NEXT, PREVIOUS, OPEN_MUSIC, OPEN_YOUTUBE, OPEN_QURAN_TV.")),
            listOf("action")
        ))
        arr.put(decl(
            "play_dua",
            "Recite or stop the driving prayer (Rukub) or travel prayer (Safar).",
            mapOf("type" to prop("STRING", "One of: SAFAR, RUKUB, STOP.")),
            listOf("type")
        ))
        arr.put(decl(
            "open_qibla",
            "Open the live rotating Qibla and North compass overlay and return Qibla bearing and distance to the Kaaba."
        ))
        arr.put(decl(
            "set_speed_limit",
            "Set the exact overspeed alert threshold in km/h (between 60 and 220).",
            mapOf("kmh" to prop("INTEGER", "Exact speed limit in km/h, e.g. 120 or 129.")),
            listOf("kmh")
        ))
        arr.put(decl(
            "set_theme",
            "Change the cockpit accent color theme and/or glass card opacity.",
            mapOf(
                "accent" to prop("STRING", "Optional: GOLD, CRIMSON, EMERALD, SKY, or VIOLET."),
                "glass_opacity_percent" to prop("INTEGER", "Optional opacity from 35 to 90.")
            )
        ))
        arr.put(decl(
            "switch_language",
            "Switch cockpit UI language between Arabic and English.",
            mapOf("language" to prop("STRING", "AR or EN.")),
            listOf("language")
        ))
        arr.put(decl(
            "switch_page",
            "Navigate to a specific cockpit screen or overlay.",
            mapOf("target" to prop("STRING", "One of: COCKPIT, CALENDAR, WIDGETS_3, APPS, SETTINGS, SCREENSAVER.")),
            listOf("target")
        ))
        arr.put(decl(
            "reset_trip_odometer",
            "Reset the current trip odometer and max speed to 0."
        ))
        arr.put(decl(
            "open_hotspot",
            "Open Android Wi-Fi Hotspot / tethering settings."
        ))
        arr.put(decl(
            "set_nav_app",
            "Set default external navigation app to Google Maps or Waze.",
            mapOf("app" to prop("STRING", "GOOGLE_MAPS or WAZE.")),
            listOf("app")
        ))
        arr.put(decl(
            "launch_app",
            "Launch any installed Android app by name (e.g., WhatsApp, Telegram, Spotify, Google Maps, Waze).",
            mapOf("app_name" to prop("STRING", "Name of the app to open.")),
            listOf("app_name")
        ))
        return arr
    }

    fun openAiToolsArray(): JSONArray {
        val gDecls = geminiFunctionDeclarations()
        val out = JSONArray()
        for (i in 0 until gDecls.length()) {
            val g = gDecls.getJSONObject(i)
            val fn = JSONObject()
            fn.put("name", g.getString("name"))
            fn.put("description", g.getString("description"))
            if (g.has("parameters")) {
                fn.put("parameters", lowercaseTypes(g.getJSONObject("parameters")))
            } else {
                fn.put("parameters", JSONObject().put("type", "object").put("properties", JSONObject()))
            }
            out.put(JSONObject().put("type", "function").put("function", fn))
        }
        return out
    }

    private fun lowercaseTypes(src: JSONObject): JSONObject {
        val dst = JSONObject()
        val keys = src.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = src.get(k)
            when {
                k == "type" && v is String -> dst.put(k, v.lowercase(Locale.US))
                v is JSONObject -> dst.put(k, lowercaseTypes(v))
                else -> dst.put(k, v)
            }
        }
        return dst
    }

    fun execute(context: Context, actions: CockpitActions, name: String, args: JSONObject): JSONObject {
        val snap = actions.getSnapshot()
        val res = JSONObject()
        when (name) {
            "get_cockpit_status" -> {
                val p = snap.prefs
                val t = snap.telemetry
                val w = snap.weather
                val pr = snap.prayer
                res.put("city", snap.cityName)
                res.put("speed_kmh", t.speedKmh.roundToInt())
                res.put("speed_limit_kmh", p.speedLimitKmh)
                res.put("trip_km", String.format(Locale.US, "%.1f", t.tripKm))
                res.put("max_speed_kmh", t.maxSpeedKmh.roundToInt())
                res.put("pitch_deg", t.pitchDeg.roundToInt())
                res.put("roll_deg", t.rollDeg.roundToInt())
                res.put("oil_configured", p.oilConfigured)
                res.put("oil_remaining_km", p.oilRemainingKm.roundToInt())
                res.put("odometer_km", p.odometerKm.roundToInt())
                res.put("weather_temp_c", w.tempC)
                res.put("weather_feels_like_c", w.feelsLikeC)
                res.put("weather_rain_prob_pct", w.rainProb)
                res.put("weather_aqi", w.aqi)
                res.put("weather_condition", w.conditionText(p.isArabic))
                res.put("next_prayer_ar", pr.nextNameAr)
                res.put("next_prayer_en", pr.nextNameEn)
                res.put("next_prayer_countdown", pr.remainingHms)
                res.put("fajr", pr.times.getOrElse(0) { "" })
                res.put("dhuhr", pr.times.getOrElse(1) { "" })
                res.put("asr", pr.times.getOrElse(2) { "" })
                res.put("maghrib", pr.times.getOrElse(3) { "" })
                res.put("isha", pr.times.getOrElse(4) { "" })
            }
            "navigate_to" -> {
                val dest = args.optString("destination", "").trim()
                val app = args.optString("app", "IN_APP").uppercase(Locale.US)
                if (dest.isEmpty()) {
                    res.put("status", "error")
                    res.put("message", "Missing destination")
                } else if (app == "GOOGLE_MAPS" || app == "WAZE") {
                    actions.launchExternalNav(dest, app)
                    res.put("status", "ok")
                    res.put("opened", "$app -> $dest")
                } else {
                    actions.navigateInApp(dest)
                    res.put("status", "ok")
                    res.put("routing_in_app", dest)
                }
            }
            "toggle_map_expand" -> {
                val exp = args.optBoolean("expanded", true)
                actions.setMapExpanded(exp)
                res.put("status", "ok")
                res.put("expanded", exp)
            }
            "media_control" -> {
                val act = args.optString("action", "PLAY_PAUSE").uppercase(Locale.US)
                actions.mediaAction(act)
                res.put("status", "ok")
                res.put("action", act)
            }
            "play_dua" -> {
                val type = args.optString("type", "SAFAR").uppercase(Locale.US)
                actions.duaAction(type)
                res.put("status", "ok")
                res.put("type", type)
            }
            "open_qibla" -> {
                actions.openQibla()
                val bearing = QiblaEngine.bearingDegrees(snap.activeLat, snap.activeLon).roundToInt()
                val distKm = QiblaEngine.distanceKm(snap.activeLat, snap.activeLon).roundToInt()
                res.put("status", "ok")
                res.put("qibla_bearing_deg", bearing)
                res.put("distance_to_kaaba_km", distKm)
            }
            "set_speed_limit" -> {
                val kmh = args.optInt("kmh", snap.prefs.speedLimitKmh).coerceIn(60, 220)
                actions.setSpeedLimit(kmh)
                res.put("status", "ok")
                res.put("speed_limit_kmh", kmh)
            }
            "set_theme" -> {
                val accentName = args.optString("accent", "").uppercase(Locale.US)
                val hex = when (accentName) {
                    "GOLD" -> 0xFFE5B85BL
                    "CRIMSON", "RED" -> 0xFFD93829L
                    "EMERALD", "GREEN" -> 0xFF34D399L
                    "SKY", "BLUE" -> 0xFF38BDF8L
                    "VIOLET", "PURPLE" -> 0xFFA78BFAL
                    else -> snap.prefs.accentHex
                }
                val op = if (args.has("glass_opacity_percent")) {
                    (args.optInt("glass_opacity_percent", 62).coerceIn(35, 90)) / 100f
                } else null
                actions.setThemeAccent(hex, op)
                res.put("status", "ok")
            }
            "switch_language" -> {
                val lang = args.optString("language", "AR").uppercase(Locale.US)
                val isAr = lang.startsWith("AR")
                actions.setLanguage(isAr)
                res.put("status", "ok")
                res.put("language", if (isAr) "Arabic" else "English")
            }
            "switch_page" -> {
                val target = args.optString("target", "COCKPIT").uppercase(Locale.US)
                actions.navigateUi(target)
                res.put("status", "ok")
                res.put("target", target)
            }
            "reset_trip_odometer" -> {
                actions.resetTripOdometer()
                res.put("status", "ok")
            }
            "open_hotspot" -> {
                actions.openHotspot()
                res.put("status", "ok")
            }
            "set_nav_app" -> {
                val app = if (args.optString("app", "").uppercase(Locale.US).contains("WAZE")) "WAZE" else "GOOGLE_MAPS"
                actions.setPreferredNavApp(app)
                res.put("status", "ok")
                res.put("nav_app", app)
            }
            "launch_app" -> {
                val query = args.optString("app_name", "").trim()
                val launched = launchInstalledAppByName(context, query)
                res.put("status", if (launched != null) "ok" else "not_found")
                res.put("launched_app", launched ?: "")
            }
            else -> {
                res.put("status", "unknown_tool")
            }
        }
        return res
    }

    private fun launchInstalledAppByName(context: Context, query: String): String? {
        if (query.isBlank()) return null
        val pm = context.packageManager
        val q = query.lowercase(Locale.US)
        val mainIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val match = apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase(Locale.US) == q
        } ?: apps.firstOrNull {
            it.loadLabel(pm).toString().lowercase(Locale.US).contains(q) ||
                it.activityInfo.packageName.lowercase(Locale.US).contains(q)
        } ?: return null

        val pkg = match.activityInfo.packageName
        val label = match.loadLabel(pm).toString()
        val intent = pm.getLaunchIntentForPackage(pkg) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return label
    }

    private fun decl(
        name: String,
        description: String,
        properties: Map<String, JSONObject> = emptyMap(),
        required: List<String> = emptyList()
    ): JSONObject {
        val o = JSONObject()
        o.put("name", name)
        o.put("description", description)
        if (properties.isNotEmpty()) {
            val propsObj = JSONObject()
            properties.forEach { (k, v) -> propsObj.put(k, v) }
            val params = JSONObject()
            params.put("type", "OBJECT")
            params.put("properties", propsObj)
            if (required.isNotEmpty()) {
                val reqArr = JSONArray()
                required.forEach { reqArr.put(it) }
                params.put("required", reqArr)
            }
            o.put("parameters", params)
        }
        return o
    }

    private fun prop(type: String, desc: String): JSONObject {
        return JSONObject().put("type", type).put("description", desc)
    }
}
