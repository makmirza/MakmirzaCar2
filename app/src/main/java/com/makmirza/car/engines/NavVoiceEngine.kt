package com.makmirza.car.engines

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import java.util.Locale

class NavVoiceEngine(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var muted = false
    private var pendingText: String? = null
    private var voiceSelected = false

    private val femaleTokens = listOf(
        "female", "samantha", "victoria", "karen", "aria", "jenny", "emma", "amy", "joanna", "salli",
        "en-us-x-sfg", "en-us-x-tpf", "en-us-x-iob", "en-us-x-tpc",
        "en-gb-x-gba", "en-gb-x-gbc"
    )
    private val maleTokens = listOf(
        "male", "daniel", "alex", "david", "mark", "guy", "matthew",
        "en-us-x-iol", "en-us-x-iom", "en-us-x-tpd",
        "en-gb-x-rjs", "en-gb-x-gbb", "en-gb-x-gbd"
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
                tts?.let { selectEnglishFemaleVoice(it) }
                pendingText?.let { phrase ->
                    pendingText = null
                    speakEnglish(phrase)
                }
            }
        }
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        if (isMuted) stop()
    }

    fun stop() {
        try { tts?.stop() } catch (_: Throwable) { }
    }

    fun speakEnglish(text: String) {
        if (muted || text.isBlank()) return
        val engine = tts ?: return
        if (!ready) {
            pendingText = text
            return
        }
        if (!voiceSelected) selectEnglishFemaleVoice(engine)
        try {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mk_nav_${System.currentTimeMillis()}")
        } catch (_: Throwable) { }
    }

    fun speakManeuver(step: RouteStep, distMeters: Double) {
        val prefix = when {
            distMeters < 45.0 -> "Now, "
            distMeters < 1000.0 -> "In ${((distMeters / 10.0).toInt() * 10).coerceAtLeast(50)} meters, "
            else -> "In ${String.format(Locale.US, "%.1f", distMeters / 1000.0)} kilometers, "
        }
        speakEnglish(prefix + step.instructionEn)
    }

    private fun selectEnglishFemaleVoice(engine: TextToSpeech) {
        voiceSelected = true
        var chosenFemale = false
        try {
            val candidates = engine.voices?.filter {
                it.locale?.language.equals("en", ignoreCase = true)
            }.orEmpty()
            var bestVoice: Voice? = null
            var bestScore = Int.MIN_VALUE

            for (v in candidates) {
                val combined = (v.name + " " + v.features?.joinToString(" ").orEmpty()).lowercase(Locale.US)
                var score = 0
                val isFemale = femaleTokens.any { combined.contains(it) }
                val isMale = !isFemale && maleTokens.any { combined.contains(it) }
                if (isFemale) score += 120
                if (isMale) score -= 120
                if (!v.isNetworkConnectionRequired) score += 25
                if (v.locale.country.equals("US", ignoreCase = true)) score += 15
                if (v.quality >= Voice.QUALITY_HIGH) score += 8
                if (score > bestScore) {
                    bestScore = score
                    bestVoice = v
                    chosenFemale = isFemale
                }
            }
            if (bestVoice != null) {
                engine.voice = bestVoice
            } else {
                engine.setLanguage(Locale.US)
            }
        } catch (_: Throwable) {
            try { engine.setLanguage(Locale.US) } catch (_: Throwable) { }
        }
        engine.setSpeechRate(1.0f)
        engine.setPitch(if (chosenFemale) 1.02f else 1.12f)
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
