package com.makmirza.car.engines

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Calendar
import java.util.Locale

class PrayerVoiceAlerts(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    private var voiceConfigured = false
    private var pendingPhrase: String? = null
    private val firedKeys = HashSet<String>()

    private val adhanPhrases = listOf(
        "حَانَ وَقْتُ صَلَاةِ الْفَجْر",
        "حَانَ وَقْتُ صَلَاةِ الظُّهْر",
        "حَانَ وَقْتُ صَلَاةِ الْعَصْر",
        "حَانَ وَقْتُ صَلَاةِ الْمَغْرِب",
        "حَانَ وَقْتُ صَلَاةِ الْعِشَاء"
    )
    private val iqamahPhrase = "حَانَ وَقْتُ الْإِقَامَة"

    private val femaleTokens = listOf(
        "female", "laila", "mariam", "hoda", "salma", "zaria", "fatima", "noura", "amira", "zeina",
        "ar-xa-x-arz", "ar-xa-x-arc", "ar-xa-x-ara"
    )
    private val maleTokens = listOf(
        "male", "maged", "majed", "tarik", "hamed", "naayf", "omar", "karim",
        "ar-xa-x-ard", "ar-xa-x-are"
    )

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ready = true
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                tts?.let { selectArabicFemaleVoice(it) }
                pendingPhrase?.let { phrase ->
                    pendingPhrase = null
                    speakArabic(phrase)
                }
            }
        }
    }

    fun checkAndAnnounce(prayerMinutes: List<Int>, enabled: Boolean) {
        if (!enabled || prayerMinutes.size < 5) return
        val cal = Calendar.getInstance()
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val nowSec = cal.get(Calendar.SECOND)
        if (nowSec > 20) return

        val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
        if (firedKeys.size > 30) firedKeys.clear()

        for (i in 0..4) {
            val pMin = prayerMinutes[i]
            val iqMin = (pMin + 15) % 1440

            if (nowMin == pMin) {
                val key = "${dayKey}_adhan_$i"
                if (firedKeys.add(key)) {
                    speakArabic(adhanPhrases[i])
                }
            } else if (nowMin == iqMin) {
                val key = "${dayKey}_iqamah_$i"
                if (firedKeys.add(key)) {
                    speakArabic(iqamahPhrase)
                }
            }
        }
    }

    fun testAdhan(prayerIndex: Int = 2) {
        speakArabic(adhanPhrases[prayerIndex.coerceIn(0, 4)])
    }

    fun testIqamah() {
        speakArabic(iqamahPhrase)
    }

    fun announceRestReminder(minutes: Int) {
        speakArabic("لقد قُدتَ السيارة لمدة $minutes دقيقة متواصلة، يُنصح بأخذ استراحة قصيرة لسلامتك")
    }

    private fun speakArabic(phrase: String) {
        val engine = tts ?: return
        if (!ready) {
            pendingPhrase = phrase
            return
        }
        if (!voiceConfigured) selectArabicFemaleVoice(engine)
        try {
            engine.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "mk_prayer_${System.currentTimeMillis()}")
        } catch (_: Throwable) { }
    }

    private fun selectArabicFemaleVoice(engine: TextToSpeech) {
        voiceConfigured = true
        var chosenFemale = false
        try {
            val candidates = engine.voices?.filter {
                it.locale?.language.equals("ar", ignoreCase = true)
            }.orEmpty()

            var best: Voice? = null
            var bestScore = Int.MIN_VALUE
            for (v in candidates) {
                val combined = (v.name + " " + v.features?.joinToString(" ").orEmpty()).lowercase(Locale.US)
                var score = 0
                val isFemale = femaleTokens.any { combined.contains(it) }
                val isMale = !isFemale && maleTokens.any { combined.contains(it) }
                if (isFemale) score += 120
                if (isMale) score -= 120
                if (!v.isNetworkConnectionRequired) score += 25
                if (v.locale.country.equals("SA", ignoreCase = true)) score += 15
                if (v.quality >= Voice.QUALITY_HIGH) score += 8
                if (score > bestScore) {
                    bestScore = score
                    best = v
                    chosenFemale = isFemale
                }
            }
            if (best != null) {
                engine.voice = best
            } else {
                val res = engine.setLanguage(Locale("ar", "SA"))
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale("ar"))
                }
            }
        } catch (_: Throwable) {
            try { engine.setLanguage(Locale("ar", "SA")) } catch (_: Throwable) { }
        }
        engine.setSpeechRate(0.92f)
        engine.setPitch(if (chosenFemale) 1.04f else 1.14f)
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) { }
        tts = null
        ready = false
    }
}
