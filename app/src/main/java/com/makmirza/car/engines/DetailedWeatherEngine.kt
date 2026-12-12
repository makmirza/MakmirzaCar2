package com.makmirza.car.engines

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

data class HourlyForecastItem(
    val hourLabel: String,
    val tempC: Int,
    val rainProb: Int,
    val weatherCode: Int,
    val windKmh: Int,
    val cloudPct: Int,
    val isDay: Boolean
)

data class DailyForecastItem(
    val dayAr: String,
    val dayEn: String,
    val dateLabel: String,
    val weatherCode: Int,
    val minC: Int,
    val maxC: Int,
    val rainProb: Int,
    val uvMax: Float,
    val windMaxKmh: Int,
    val sunrise: String,
    val sunset: String
)

data class AstroEventItem(
    val titleAr: String,
    val titleEn: String,
    val dateAr: String,
    val dateEn: String,
    val skyDirectionAr: String,
    val skyDirectionEn: String,
    val whereToSeeAr: String,
    val whereToSeeEn: String,
    val tipAr: String,
    val tipEn: String,
    val daysAway: Int,
    val isMajor: Boolean = false
)

data class AstroOverview(
    val sunrise: String,
    val sunset: String,
    val dayLengthText: String,
    val morningGolden: String,
    val eveningGolden: String,
    val moonPhaseAr: String,
    val moonPhaseEn: String,
    val moonIlluminationPct: Int,
    val moonAgeDays: Float,
    val moonFraction: Float,
    val stargazingScore: Int,
    val stargazingVerdictAr: String,
    val stargazingVerdictEn: String,
    val events: List<AstroEventItem>
)

data class GeoCityResult(
    val name: String,
    val admin1: String,
    val country: String,
    val lat: Double,
    val lon: Double
) {
    val subtitle: String
        get() = listOf(admin1, country).filter { it.isNotBlank() }.joinToString(", ")
}

data class DetailedWeatherData(
    val cityName: String,
    val lat: Double,
    val lon: Double,
    val tempC: Int,
    val feelsLikeC: Int,
    val weatherCode: Int,
    val humidityPct: Int,
    val windKmh: Int,
    val windDirDeg: Int,
    val pressureHpa: Int,
    val uvIndex: Float,
    val visibilityKm: Float,
    val cloudPct: Int,
    val hourly: List<HourlyForecastItem>,
    val daily: List<DailyForecastItem>,
    val astro: AstroOverview,
    val fetchedAtMs: Long
)

object DetailedWeatherEngine {

    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val cache = ConcurrentHashMap<String, DetailedWeatherData>()

    suspend fun fetch(
        cityName: String,
        lat: Double,
        lon: Double,
        forceRefresh: Boolean = false
    ): DetailedWeatherData? = withContext(Dispatchers.IO) {
        val cacheKey = String.format(Locale.US, "%.2f_%.2f", lat, lon)
        val nowMs = System.currentTimeMillis()
        if (!forceRefresh) {
            cache[cacheKey]?.let { existing ->
                if (nowMs - existing.fetchedAtMs < 15 * 60_000L) {
                    return@withContext existing.copy(cityName = cityName)
                }
            }
        }

        val url = String.format(
            Locale.US,
            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,uv_index,visibility" +
                "&hourly=temperature_2m,precipitation_probability,weather_code,wind_speed_10m,cloud_cover,is_day" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,wind_speed_10m_max" +
                "&timezone=auto&forecast_days=7",
            lat,
            lon
        )

        try {
            val req = Request.Builder().url(url).build()
            val resp = http.newCall(req).execute()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) return@withContext cache[cacheKey]

            val root = JSONObject(body)
            val cur = root.getJSONObject("current")
            val curTimeIso = cur.optString("time", "")
            val curHourPrefix = if (curTimeIso.length >= 13) curTimeIso.substring(0, 13) else ""

            val cloudPct = cur.optDouble("cloud_cover", 0.0).roundToInt().coerceIn(0, 100)
            val tempC = cur.optDouble("temperature_2m", 0.0).roundToInt()
            val feelsC = cur.optDouble("apparent_temperature", tempC.toDouble()).roundToInt()
            val wCode = cur.optInt("weather_code", 0)
            val humidity = cur.optDouble("relative_humidity_2m", 0.0).roundToInt()
            val windKmh = cur.optDouble("wind_speed_10m", 0.0).roundToInt()
            val windDir = cur.optDouble("wind_direction_10m", 0.0).roundToInt()
            val pressure = cur.optDouble("surface_pressure", 1013.0).roundToInt()
            val uv = cur.optDouble("uv_index", 0.0).toFloat()
            val visKm = (cur.optDouble("visibility", 10000.0) / 1000.0).toFloat()

            val hObj = root.getJSONObject("hourly")
            val hTimes = hObj.getJSONArray("time")
            val hTemps = hObj.getJSONArray("temperature_2m")
            val hRain = hObj.getJSONArray("precipitation_probability")
            val hCodes = hObj.getJSONArray("weather_code")
            val hWinds = hObj.getJSONArray("wind_speed_10m")
            val hClouds = hObj.getJSONArray("cloud_cover")
            val hIsDay = hObj.getJSONArray("is_day")

            var startIdx = 0
            if (curHourPrefix.isNotEmpty()) {
                for (i in 0 until hTimes.length()) {
                    if (hTimes.optString(i, "").startsWith(curHourPrefix)) {
                        startIdx = i
                        break
                    }
                }
            }

            val hourlyList = mutableListOf<HourlyForecastItem>()
            val endIdx = (startIdx + 24).coerceAtMost(hTimes.length())
            for (i in startIdx until endIdx) {
                val iso = hTimes.optString(i, "")
                val hhmm = if (iso.length >= 16) iso.substring(11, 16) else iso
                hourlyList.add(
                    HourlyForecastItem(
                        hourLabel = hhmm,
                        tempC = hTemps.optDouble(i, 0.0).roundToInt(),
                        rainProb = hRain.optInt(i, 0),
                        weatherCode = hCodes.optInt(i, 0),
                        windKmh = hWinds.optDouble(i, 0.0).roundToInt(),
                        cloudPct = hClouds.optInt(i, 0),
                        isDay = hIsDay.optInt(i, 1) == 1
                    )
                )
            }

            val dObj = root.getJSONObject("daily")
            val dDates = dObj.getJSONArray("time")
            val dCodes = dObj.getJSONArray("weather_code")
            val dMax = dObj.getJSONArray("temperature_2m_max")
            val dMin = dObj.getJSONArray("temperature_2m_min")
            val dRise = dObj.getJSONArray("sunrise")
            val dSet = dObj.getJSONArray("sunset")
            val dUv = dObj.getJSONArray("uv_index_max")
            val dRain = dObj.getJSONArray("precipitation_probability_max")
            val dWind = dObj.getJSONArray("wind_speed_10m_max")

            val isoDayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val shortDateFmt = SimpleDateFormat("d MMM", Locale.US)
            val daysAr = arrayOf("", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
            val daysEn = arrayOf("", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

            val dailyList = mutableListOf<DailyForecastItem>()
            for (i in 0 until dDates.length()) {
                val ds = dDates.optString(i, "")
                val parsedDate = try { isoDayFmt.parse(ds) } catch (_: Throwable) { null }
                val cal = Calendar.getInstance().apply { if (parsedDate != null) time = parsedDate }
                val dow = cal.get(Calendar.DAY_OF_WEEK).coerceIn(1, 7)
                val riseRaw = dRise.optString(i, "")
                val setRaw = dSet.optString(i, "")
                val riseStr = if (riseRaw.length >= 16) riseRaw.substring(11, 16) else "--:--"
                val setStr = if (setRaw.length >= 16) setRaw.substring(11, 16) else "--:--"

                dailyList.add(
                    DailyForecastItem(
                        dayAr = if (i == 0) "اليوم" else if (i == 1) "غداً" else daysAr[dow],
                        dayEn = if (i == 0) "Today" else if (i == 1) "Tomorrow" else daysEn[dow],
                        dateLabel = if (parsedDate != null) shortDateFmt.format(parsedDate) else ds,
                        weatherCode = dCodes.optInt(i, 0),
                        minC = dMin.optDouble(i, 0.0).roundToInt(),
                        maxC = dMax.optDouble(i, 0.0).roundToInt(),
                        rainProb = dRain.optInt(i, 0),
                        uvMax = dUv.optDouble(i, 0.0).toFloat(),
                        windMaxKmh = dWind.optDouble(i, 0.0).roundToInt(),
                        sunrise = riseStr,
                        sunset = setStr
                    )
                )
            }

            val todayRise = dailyList.firstOrNull()?.sunrise ?: "06:30"
            val todaySet = dailyList.firstOrNull()?.sunset ?: "17:45"
            val astro = buildAstroOverview(todayRise, todaySet, cloudPct, nowMs)

            val result = DetailedWeatherData(
                cityName = cityName,
                lat = lat,
                lon = lon,
                tempC = tempC,
                feelsLikeC = feelsC,
                weatherCode = wCode,
                humidityPct = humidity,
                windKmh = windKmh,
                windDirDeg = windDir,
                pressureHpa = pressure,
                uvIndex = uv,
                visibilityKm = visKm,
                cloudPct = cloudPct,
                hourly = hourlyList,
                daily = dailyList,
                astro = astro,
                fetchedAtMs = nowMs
            )
            if (cache.size >= 4 && !cache.containsKey(cacheKey)) {
                cache.entries.minByOrNull { it.value.fetchedAtMs }?.key?.let { cache.remove(it) }
            }
            cache[cacheKey] = result
            result
        } catch (_: Throwable) {
            cache[cacheKey]
        }
    }

    suspend fun searchCities(query: String, isArabic: Boolean): List<GeoCityResult> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        try {
            val enc = URLEncoder.encode(clean, "UTF-8")
            val lang = if (isArabic) "ar" else "en"
            val url = "https://geocoding-api.open-meteo.com/v1/search?name=$enc&count=6&language=$lang&format=json"
            val req = Request.Builder().url(url).build()
            val resp = http.newCall(req).execute()
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful || body.isBlank()) return@withContext emptyList()
            val arr = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
            val out = mutableListOf<GeoCityResult>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    GeoCityResult(
                        name = o.optString("name", clean),
                        admin1 = o.optString("admin1", ""),
                        country = o.optString("country", ""),
                        lat = o.optDouble("latitude", 0.0),
                        lon = o.optDouble("longitude", 0.0)
                    )
                )
            }
            out
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun conditionLabel(code: Int, isArabic: Boolean): String = when (code) {
        0 -> if (isArabic) "صافٍ" else "Clear Sky"
        1 -> if (isArabic) "صافٍ غالباً" else "Mostly Clear"
        2 -> if (isArabic) "غائم جزئياً" else "Partly Cloudy"
        3 -> if (isArabic) "غائم" else "Overcast"
        45, 48 -> if (isArabic) "ضباب / غبار" else "Fog / Mist"
        51, 53, 55 -> if (isArabic) "رذاذ خفيف" else "Drizzle"
        61, 63, 65 -> if (isArabic) "أمطار" else "Rain"
        80, 81, 82 -> if (isArabic) "زخات مطر" else "Rain Showers"
        95, 96, 99 -> if (isArabic) "عاصفة رعدية" else "Thunderstorm"
        else -> if (isArabic) "معتدل" else "Fair"
    }

    fun windCardinal(deg: Int, isArabic: Boolean): String {
        val idx = (((deg % 360) + 360) % 360 + 22) % 360 / 45
        val ar = arrayOf("شمال", "ش.شرق", "شرق", "ج.شرق", "جنوب", "ج.غرب", "غرب", "ش.غرب")
        val en = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return if (isArabic) ar[idx] else en[idx]
    }

    private fun buildAstroOverview(sunrise: String, sunset: String, cloudPct: Int, nowMs: Long): AstroOverview {
        val riseMin = parseHm(sunrise, 6 * 60 + 30)
        val setMin = parseHm(sunset, 17 * 60 + 45)
        val dayMins = (setMin - riseMin).coerceAtLeast(0)
        val dayLen = String.format(Locale.US, "%dh %02dm", dayMins / 60, dayMins % 60)

        val morningGolden = "${formatHm(riseMin)} -${formatHm(riseMin + 55)}"
        val eveningGolden = "${formatHm(setMin - 55)} -${formatHm(setMin)}"

        val synodic = 29.53058867
        val refNewMoonMs = 1704974220000L
        val daysSince = (nowMs - refNewMoonMs).toDouble() / 86_400_000.0
        val age = ((daysSince % synodic) + synodic) % synodic
        val frac = (age / synodic).toFloat()
        val illumPct = ((1.0 - cos(2.0 * PI * frac)) * 50.0).roundToInt().coerceIn(0, 100)

        val (phaseAr, phaseEn) = when {
            age < 1.8 -> "محاق (قمر جديد)" to "New Moon"
            age < 6.4 -> "هلال متزايد" to "Waxing Crescent"
            age < 8.4 -> "تربيع أول" to "First Quarter"
            age < 13.8 -> "أحدب متزايد" to "Waxing Gibbous"
            age < 15.8 -> "بدر مكتمل" to "Full Moon"
            age < 21.2 -> "أحدب متناقص" to "Waning Gibbous"
            age < 23.2 -> "تربيع أخير" to "Last Quarter"
            age < 27.8 -> "هلال متناقص" to "Waning Crescent"
            else -> "محاق (قمر جديد)" to "New Moon"
        }

        val score = (100 - (cloudPct * 0.72f) - (illumPct * 0.25f)).roundToInt().coerceIn(5, 99)
        val (verdictAr, verdictEn) = when {
            score >= 78 -> "سماء مثالية للرصد الفلكي الليلة" to "Excellent stargazing sky tonight"
            score >= 55 -> "رصد جيد — الكواكب والنجوم اللامعة واضحة" to "Good visibility for bright stars & planets"
            score >= 35 -> "رصد متوسط بسبب الغيوم أو سطوع القمر" to "Moderate visibility (cloud/moon glare)"
            else -> "رصد ضعيف الليلة بسبب الغطاء السحابي" to "Poor sky visibility tonight"
        }

        val events = buildUpcomingAstroEvents(nowMs)

        return AstroOverview(
            sunrise = sunrise,
            sunset = sunset,
            dayLengthText = dayLen,
            morningGolden = morningGolden,
            eveningGolden = eveningGolden,
            moonPhaseAr = phaseAr,
            moonPhaseEn = phaseEn,
            moonIlluminationPct = illumPct,
            moonAgeDays = age.toFloat(),
            moonFraction = frac,
            stargazingScore = score,
            stargazingVerdictAr = verdictAr,
            stargazingVerdictEn = verdictEn,
            events = events
        )
    }

    private fun buildUpcomingAstroEvents(nowMs: Long): List<AstroEventItem> {
        data class RawEvent(
            val y: Int, val m: Int, val d: Int,
            val tAr: String, val tEn: String,
            val dAr: String, val dEn: String,
            val dirAr: String, val dirEn: String,
            val whereAr: String, val whereEn: String,
            val tipAr: String, val tipEn: String,
            val major: Boolean
        )

        val catalog = listOf(
            RawEvent(
                2026, 12, 14,
                "ذروة شهب التوأميات (Geminids)", "Geminids Meteor Shower Peak",
                "13 – 14 ديسمبر 2026", "Dec 13–14, 2026",
                "الأفق الشرقي ثم وسط السماء من 10 مساءً حتى الفجر", "East horizon rising overhead from 10 PM to dawn",
                "وادي القمر (عسفان)، صحراء خليص، مرتفعات الهدا والطائف، العلا", "Wadi Moon (Asfan), Khulais desert, Al-Hada/Taif highlands, AlUla",
                "أغزر زخة شهب في العام (حتى 120 شهاباً/ساعة) وسماء شبه مظلمة مثالية", "Best shower of the year (up to 120 meteors/hr) under dark skies",
                true
            ),
            RawEvent(
                2026, 12, 21,
                "الانقلاب الشتوي (أطول ليلة)", "Winter Solstice (Longest Night)",
                "21 ديسمبر 2026", "Dec 21, 2026",
                "الشمس في أدنى ارتفاع جنوبي عند الظهر", "Sun at lowest southern noon arc",
                "مراقبة شروق وغروب الشمس من الواجهة البحرية بجدة أو مرتفعات الهدا", "Jeddah Waterfront sunset or Al-Hada mountain ridge",
                "بداية فصل الشتاء فلكياً وأطول فرصة لرصد النجوم الشتوية (الجبار والثريا)", "Astronomical winter begins; prime Orion & Pleiades viewing",
                false
            ),
            RawEvent(
                2026, 12, 24,
                "القمر البدر العملاق (Cold Supermoon)", "Cold Supermoon (Closest Full Moon)",
                "24 ديسمبر 2026", "Dec 24, 2026",
                "الأفق الشرقي مباشرة بعد غروب الشمس", "Eastern horizon immediately after sunset",
                "كورنيش جدة، شاطئ أبحر، أو أي أفق شرقي مفتوح", "Jeddah Corniche, Obhur coast, or any open eastern horizon",
                "يظهر القمر أكبر بنسبة 7% وأسطع بنسبة 15% عند الشروق", "Appears ~7% larger and ~15% brighter at moonrise",
                false
            ),
            RawEvent(
                2027, 1, 4,
                "زخة شهب الرباعيات (Quadrantids)", "Quadrantids Meteor Shower Peak",
                "3 – 4 يناير 2027", "Jan 3–4, 2027",
                "الأفق الشمالي الشرقي بين 2 فجراً والشروق", "Northeast horizon between 2 AM and dawn",
                "صحراء خليص، طريق المدينة السريع، أو صحراء العلا", "Khulais desert, Madinah desert highway, or AlUla",
                "ذروة سريعة وقوية بشهب ساطعة وكرات نارية", "Sharp peak known for bright blue fireballs",
                false
            ),
            RawEvent(
                2027, 2, 20,
                "خسوف شبه ظلي للقمر", "Penumbral Lunar Eclipse",
                "20 فبراير 2027", "Feb 20, 2027",
                "السماء الغربية والوسطى ليلاً", "Overhead to western sky at night",
                "مرئي بالعين المجردة من جدة ومكة وجميع مناطق المملكة", "Visible from Jeddah, Makkah, and across Saudi Arabia",
                "تعتيم لطيف على الحافة الشمالية لقرص القمر البدر", "Subtle dusky shading across the Full Moon's edge",
                true
            ),
            RawEvent(
                2027, 4, 22,
                "زخة شهب القيثاريات (Lyrids)", "Lyrids Meteor Shower Peak",
                "22 أبريل 2027", "Apr 22, 2027",
                "الأفق الشمالي الشرقي بعد منتصف الليل", "Northeast sky after midnight",
                "وادي القمر (عسفان)، الشفا بالطائف، أو حافة العالم بالرياض", "Wadi Moon (Asfan), Al-Shafa Taif, or Edge of the World",
                "شهب سريعة تخلف ذيولاً مضيئة واضحة في السماء", "Fast meteors leaving persistent luminous dust trails",
                false
            ),
            RawEvent(
                2027, 5, 6,
                "زخة شهب إيتا الدلويات (من مذنب هالي)", "Eta Aquariids (Halley's Comet Debris)",
                "5 – 6 مايو 2027", "May 5–6, 2027",
                "الأفق الشرقي قبل الفجر بساعتين", "Eastern horizon 2 hours before dawn",
                "مرتفعات الطائف، الباحة، عسير، أو صحراء الحجاز", "Taif, Al-Baha, Asir highlands, or Hejaz open desert",
                "تشتهر المملكة برؤية ممتازة لهذه الزخة لقربها من خط الاستواء", "Saudi Arabia's latitude gives exceptional views of this shower",
                false
            ),
            RawEvent(
                2027, 8, 2,
                "كسوف الشمس الكلي التاريخي (كسوف القرن)", "Historic Total Solar Eclipse (Eclipse of the Century)",
                "2 أغسطس 2027", "Aug 2, 2027",
                "منتصف السماء ظهراً — ظلام كلي يتجاوز 5 دقائق!", "High overhead near midday — over 5 minutes of totality!",
                "يمر المسار الكلي مباشرة فوق جدة ومكة والطائف والأقصر!", "Path of totality passes directly over Jeddah, Makkah & Taif!",
                "أطول كسوف كلي مرئي فوق المدن في القرن 21 — استخدم نظارات الكسوف المعتمدة", "Longest land total eclipse of the century — certified eclipse glasses required",
                true
            ),
            RawEvent(
                2027, 8, 13,
                "ذروة شهب البرشاويات (Perseids)", "Perseids Meteor Shower Peak",
                "12 – 13 أغسطس 2027", "Aug 12–13, 2027",
                "الأفق الشمالي الشرقي من منتصف الليل حتى الفجر", "Northeast sky from midnight until dawn",
                "العلا، الشفا بالطائف، وادي القمر، أو الربع الخالي", "AlUla, Al-Shafa Taif, Wadi Moon, or dark desert flats",
                "من أجمل زخات الصيف وأكثرها إشراقاً (60–90 شهاباً/ساعة)", "Summer's brightest annual shower (60–90 meteors/hr)",
                true
            ),
            RawEvent(
                2027, 10, 21,
                "زخة شهب الجباريات (Orionids)", "Orionids Meteor Shower Peak",
                "21 أكتوبر 2027", "Oct 21, 2027",
                "الشرق والجنوب الشرقي بعد 1 فجراً", "East-Southeast after 1 AM",
                "أي منطقة صحراوية خارج أضواء جدة أو الرياض", "Any dark desert spot outside city light domes",
                "شهب سريعة جداً بالقرب من كوكبة الجبار اللامعة", "Ultra-fast meteors radiating near Orion",
                false
            ),
            RawEvent(
                2027, 12, 14,
                "ذروة شهب التوأميات 2027", "Geminids Meteor Shower 2027",
                "13 – 14 ديسمبر 2027", "Dec 13–14, 2027",
                "الشرق ثم كبد السماء طوال الليل", "East rising overhead all night",
                "وادي القمر (عسفان)، مرتفعات الهدا، العلا", "Wadi Moon (Asfan), Al-Hada, AlUla",
                "زخة شهب غزيرة وملونة يسهل رؤيتها بالعين المجردة", "Abundant colorful meteors visible to the naked eye",
                true
            )
        )

        val todayStart = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val out = mutableListOf<AstroEventItem>()
        for (e in catalog) {
            val evMs = Calendar.getInstance().apply {
                set(e.y, e.m - 1, e.d, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val diffDays = ((evMs - todayStart) / 86_400_000L).toInt()
            if (diffDays >= 0) {
                out.add(
                    AstroEventItem(
                        titleAr = e.tAr,
                        titleEn = e.tEn,
                        dateAr = e.dAr,
                        dateEn = e.dEn,
                        skyDirectionAr = e.dirAr,
                        skyDirectionEn = e.dirEn,
                        whereToSeeAr = e.whereAr,
                        whereToSeeEn = e.whereEn,
                        tipAr = e.tipAr,
                        tipEn = e.tipEn,
                        daysAway = diffDays,
                        isMajor = e.major
                    )
                )
            }
        }
        return out.sortedBy { it.daysAway }
    }

    private fun parseHm(s: String, fallback: Int): Int {
        val parts = s.split(":")
        if (parts.size < 2) return fallback
        val h = parts[0].trim().toIntOrNull() ?: return fallback
        val m = parts[1].trim().toIntOrNull() ?: return fallback
        return h * 60 + m
    }

    private fun formatHm(totalMins: Int): String {
        val m = ((totalMins % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }
}
