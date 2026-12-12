package com.makmirza.car.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class ZikrItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val virtueAr: String = "",
    val virtueEn: String = "",
    val target: Int = 100,
    val count: Int = 0,
    val isCustom: Boolean = false
)

data class TasbeehState(
    val items: List<ZikrItem>,
    val activeIndex: Int,
    val dailyTotal: Int,
    val lifetimeTotal: Long,
    val streakDays: Int = 1,
    val morningZikrStatus: String = "",
    val eveningZikrStatus: String = ""
) {
    val current: ZikrItem get() = items.getOrElse(activeIndex) { items.first() }
}

class TasbeehStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("makmirza_tasbeeh_store", Context.MODE_PRIVATE)

    private fun dateKey(offsetDays: Int = 0): String {
        val cal = Calendar.getInstance()
        if (offsetDays != 0) cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun defaultItems(): List<ZikrItem> = listOf(
        ZikrItem(
            id = "subhan_bihamdih",
            titleAr = "سبحان الله وبحمده",
            titleEn = "SubhanAllah wa Bihamdih",
            virtueAr = "من قالها في يوم مائة مرة حُطَّت خطاياه وإن كانت مثل زبد البحر",
            virtueEn = "100 times daily erases sins even like sea foam",
            target = 100
        ),
        ZikrItem(
            id = "istighfar",
            titleAr = "أستغفر الله العظيم",
            titleEn = "Astaghfirullah Al-Azim",
            virtueAr = "من لزم الاستغفار جعل الله له من كل همٍّ فرجاً ومن كل ضيقٍ مخرجاً",
            virtueEn = "Brings relief from worry and opens doors of provision",
            target = 100
        ),
        ZikrItem(
            id = "tahlil_full",
            titleAr = "لا إله إلا الله وحده لا شريك له، له الملك وله الحمد وهو على كل شيء قدير",
            titleEn = "La ilaha illallah wahdahu la sharika lah...",
            virtueAr = "عدل عشر رقاب، وكُتب له مائة حسنة، وكانت له حرزاً من الشيطان يومه",
            virtueEn = "100 good deeds & full day protection",
            target = 100
        ),
        ZikrItem(
            id = "salawat",
            titleAr = "اللهم صلِّ وسلِّم على سيدنا محمد",
            titleEn = "Allahumma Salli wa Sallim ala Sayyidina Muhammad",
            virtueAr = "من صلَّى عليَّ واحدة صلَّى الله عليه بها عشراً",
            virtueEn = "Allah sends tenfold blessings for every Salawat",
            target = 100
        ),
        ZikrItem(
            id = "baqiyat",
            titleAr = "سبحان الله والحمد لله ولا إله إلا الله والله أكبر",
            titleEn = "SubhanAllah, Alhamdulillah, La ilaha illallah, Allahu Akbar",
            virtueAr = "أحب الكلام إلى الله، وأحب مما طلعت عليه الشمس",
            virtueEn = "The most beloved words to Allah",
            target = 100
        ),
        ZikrItem(
            id = "hawqala",
            titleAr = "لا حول ولا قوة إلا بالله العلي العظيم",
            titleEn = "La hawla wa la quwwata illa billah Al-Aliyy Al-Azim",
            virtueAr = "كنزٌ من كنوز الجنة وشفاءٌ للقلب والهمّ",
            virtueEn = "A treasure from the treasures of Paradise",
            target = 100
        )
    )

    fun load(): TasbeehState {
        val schemaVer = prefs.getInt("schema_version", 1)
        val raw = prefs.getString("items_json", null)
        val parsed = mutableListOf<ZikrItem>()
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    parsed.add(
                        ZikrItem(
                            id = o.optString("id", "z_$i"),
                            titleAr = o.optString("ar", ""),
                            titleEn = o.optString("en", ""),
                            virtueAr = o.optString("v_ar", ""),
                            virtueEn = o.optString("v_en", ""),
                            target = o.optInt("target", 100).coerceIn(1, 10000),
                            count = o.optInt("count", 0).coerceAtLeast(0),
                            isCustom = o.optBoolean("custom", false)
                        )
                    )
                }
            } catch (_: Throwable) { }
        }

        val items = if (schemaVer < 2 || parsed.isEmpty()) {
            val customs = parsed.filter { it.isCustom }
            val migrated = defaultItems() + customs
            prefs.edit().putInt("schema_version", 2).commit()
            migrated
        } else {
            parsed
        }

        val today = dateKey(0)
        val savedDay = prefs.getString("daily_date", "")
        val daily = if (savedDay == today) prefs.getInt("daily_total", 0) else 0
        val idx = prefs.getInt("active_index", 0).coerceIn(0, items.lastIndex)
        val life = prefs.getLong("lifetime_total", daily.toLong())
        val streak = prefs.getInt("streak_days", 0)

        val morningDate = prefs.getString("morning_zikr_date", "")
        val morningStatus = if (morningDate == today) prefs.getString("morning_zikr_status", "") ?: "" else ""

        val eveningDate = prefs.getString("evening_zikr_date", "")
        val eveningStatus = if (eveningDate == today) prefs.getString("evening_zikr_status", "") ?: "" else ""

        val loaded = TasbeehState(
            items = items,
            activeIndex = idx,
            dailyTotal = daily,
            lifetimeTotal = life,
            streakDays = streak,
            morningZikrStatus = morningStatus,
            eveningZikrStatus = eveningStatus
        )
        if (schemaVer < 2) save(loaded)
        return loaded
    }

    fun recordActiveDayStreak(currentStreak: Int): Int {
        val today = dateKey(0)
        val yesterday = dateKey(-1)
        val lastActive = prefs.getString("last_active_day", "") ?: ""
        val newStreak = when (lastActive) {
            today -> currentStreak.coerceAtLeast(1)
            yesterday -> currentStreak + 1
            else -> 1
        }
        prefs.edit()
            .putString("last_active_day", today)
            .putInt("streak_days", newStreak)
            .commit()
        return newStreak
    }

    fun setMorningZikrStatusToday(status: String) {
        prefs.edit()
            .putString("morning_zikr_date", dateKey(0))
            .putString("morning_zikr_status", status)
            .commit()
    }

    fun setEveningZikrStatusToday(status: String) {
        prefs.edit()
            .putString("evening_zikr_date", dateKey(0))
            .putString("evening_zikr_status", status)
            .commit()
    }

    fun save(state: TasbeehState) {
        val arr = JSONArray()
        for (z in state.items) {
            arr.put(
                JSONObject()
                    .put("id", z.id)
                    .put("ar", z.titleAr)
                    .put("en", z.titleEn)
                    .put("v_ar", z.virtueAr)
                    .put("v_en", z.virtueEn)
                    .put("target", z.target)
                    .put("count", z.count)
                    .put("custom", z.isCustom)
            )
        }
        prefs.edit()
            .putInt("schema_version", 2)
            .putString("items_json", arr.toString())
            .putInt("active_index", state.activeIndex)
            .putString("daily_date", dateKey(0))
            .putInt("daily_total", state.dailyTotal)
            .putLong("lifetime_total", state.lifetimeTotal)
            .putInt("streak_days", state.streakDays)
            .commit()
    }

    fun exportJsonObject(): JSONObject {
        val s = load()
        val arr = JSONArray()
        for (z in s.items) {
            arr.put(
                JSONObject()
                    .put("id", z.id)
                    .put("ar", z.titleAr)
                    .put("en", z.titleEn)
                    .put("v_ar", z.virtueAr)
                    .put("v_en", z.virtueEn)
                    .put("target", z.target)
                    .put("count", z.count)
                    .put("custom", z.isCustom)
            )
        }
        return JSONObject()
            .put("items", arr)
            .put("activeIndex", s.activeIndex)
            .put("dailyTotal", s.dailyTotal)
            .put("lifetimeTotal", s.lifetimeTotal)
            .put("streakDays", s.streakDays)
    }

    fun importJsonObject(o: JSONObject) {
        val arr = o.optJSONArray("items") ?: return
        val items = mutableListOf<ZikrItem>()
        for (i in 0 until arr.length()) {
            val z = arr.getJSONObject(i)
            items.add(
                ZikrItem(
                    id = z.optString("id", "z_$i"),
                    titleAr = z.optString("ar", ""),
                    titleEn = z.optString("en", ""),
                    virtueAr = z.optString("v_ar", ""),
                    virtueEn = z.optString("v_en", ""),
                    target = z.optInt("target", 100).coerceIn(1, 10000),
                    count = z.optInt("count", 0).coerceAtLeast(0),
                    isCustom = z.optBoolean("custom", false)
                )
            )
        }
        if (items.isEmpty()) return
        val restored = TasbeehState(
            items = items,
            activeIndex = o.optInt("activeIndex", 0).coerceIn(0, items.lastIndex),
            dailyTotal = o.optInt("dailyTotal", 0).coerceAtLeast(0),
            lifetimeTotal = o.optLong("lifetimeTotal", 0L).coerceAtLeast(0L),
            streakDays = o.optInt("streakDays", 1).coerceAtLeast(0)
        )
        save(restored)
    }

    fun exportRawPrefsJson(): JSONObject {
        val out = JSONObject()
        try {
            for ((k, v) in prefs.all) {
                val entry = JSONObject()
                when (v) {
                    is Boolean -> entry.put("t", "b").put("v", v)
                    is Int -> entry.put("t", "i").put("v", v)
                    is Long -> entry.put("t", "l").put("v", v)
                    is Float -> entry.put("t", "f").put("v", v.toDouble())
                    is String -> entry.put("t", "s").put("v", v)
                }
                if (entry.has("t")) out.put(k, entry)
            }
        } catch (_: Throwable) { }
        return out
    }

    fun importRawPrefsJson(rawObj: JSONObject) {
        try {
            val ed = prefs.edit()
            val keys = rawObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val e = rawObj.optJSONObject(k) ?: continue
                when (e.optString("t")) {
                    "b" -> ed.putBoolean(k, e.optBoolean("v"))
                    "i" -> ed.putInt(k, e.optInt("v"))
                    "l" -> ed.putLong(k, e.optLong("v"))
                    "f" -> ed.putFloat(k, e.optDouble("v").toFloat())
                    "s" -> ed.putString(k, e.optString("v"))
                }
            }
            ed.commit()
        } catch (_: Throwable) { }
    }
}
