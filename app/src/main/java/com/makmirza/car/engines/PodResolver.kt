package com.makmirza.car.engines

import com.makmirza.car.AutoEventsEngine
import com.makmirza.car.data.CockpitPrefs
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PodDisplayInfo(
    val badge: String,
    val title: String,
    val targetMillis: Long,
    val formattedDate: String,
    val isOngoing: Boolean
)

object PodResolver {
    fun resolve(index: Int, prefs: CockpitPrefs, nowMs: Long): PodDisplayInfo {
        val customOn = if (index == 0) prefs.pod0CustomEnabled else prefs.pod1CustomEnabled
        val customTitle = if (index == 0) prefs.pod0CustomTitle else prefs.pod1CustomTitle
        val customMs = if (index == 0) prefs.pod0CustomTargetMs else prefs.pod1CustomTargetMs

        if (customOn && customMs > nowMs && customTitle.isNotBlank()) {
            val loc = if (prefs.isArabic) Locale.forLanguageTag("ar-SA-u-nu-latn") else Locale.US
            val fmt = SimpleDateFormat("d MMM yyyy", loc).format(Date(customMs))
            return PodDisplayInfo(
                badge = if (prefs.isArabic) "📌 حدث مخصص" else "📌 Custom Event",
                title = customTitle,
                targetMillis = customMs,
                formattedDate = fmt,
                isOngoing = false
            )
        }

        val ev = if (index == 0) {
            AutoEventsEngine.getNextSaudiSchoolEvent(prefs.moeWesternRegion)
        } else {
            AutoEventsEngine.getNextIslamicEvent()
        }
        return PodDisplayInfo(
            badge = ev.badge,
            title = ev.title,
            targetMillis = ev.targetMillis,
            formattedDate = ev.formattedDate,
            isOngoing = ev.isOngoing
        )
    }
}
