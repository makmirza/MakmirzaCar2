package com.makmirza.car.engines

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.makmirza.car.data.CockpitPrefs
import java.util.Locale
import java.util.UUID

class PrayerAudioEngine(context: Context) {

    private val appCtx = context.applicationContext
    private val audioManager = appCtx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitializing = false
    private var pendingSpeech: (() -> Unit)? = null
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var lastOverspeedSpokenMs = 0L

    private val safetyFocusRelease = Runnable {
        abandonAudioFocus()
    }

    private val idleTtsShutdown = Runnable {
        if (pendingSpeech == null) {
            try { tts?.shutdown() } catch (_: Throwable) { }
            tts = null
            ttsReady = false
            ttsInitializing = false
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    private fun ensureTtsInit() {
        if (ttsReady || ttsInitializing) return
        ttsInitializing = true
        try {
            tts = TextToSpeech(appCtx) { status ->
                runOnMain {
                    ttsInitializing = false
                    ttsReady = (status == TextToSpeech.SUCCESS)
                    if (ttsReady) {
                        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(utteranceId: String?) {}
                            override fun onDone(utteranceId: String?) {
                                runOnMain {
                                    abandonAudioFocus()
                                    scheduleIdleTtsUnload()
                                }
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onError(utteranceId: String?) {
                                runOnMain {
                                    abandonAudioFocus()
                                    scheduleIdleTtsUnload()
                                }
                            }
                            override fun onError(utteranceId: String?, errorCode: Int) {
                                runOnMain {
                                    abandonAudioFocus()
                                    scheduleIdleTtsUnload()
                                }
                            }
                        })
                        val job = pendingSpeech
                        pendingSpeech = null
                        job?.invoke()
                    } else {
                        pendingSpeech = null
                        try { tts?.shutdown() } catch (_: Throwable) { }
                        tts = null
                        abandonAudioFocus()
                    }
                }
            }
        } catch (_: Throwable) {
            ttsInitializing = false
            ttsReady = false
            pendingSpeech = null
        }
    }

    private fun scheduleIdleTtsUnload() {
        mainHandler.removeCallbacks(idleTtsShutdown)
        mainHandler.postDelayed(idleTtsShutdown, 60_000L)
    }

    fun playAzan(prayerNameAr: String, prayerNameEn: String, prefs: CockpitPrefs) {
        runOnMain {
            if (prefs.prayerAlertStyle == "AZAN_MP3") {
                val played = playRawRes("azan_takbir")
                if (!played) {
                    speakInternal("الله أكبر، الله أكبر", forceArabic = true, voiceGender = prefs.alertVoiceGender)
                }
            } else {
                val text = if (prefs.isArabic) {
                    "حان وقت صلاة $prayerNameAr"
                } else {
                    "It's $prayerNameEn prayer time"
                }
                speakInternal(text, forceArabic = prefs.isArabic, voiceGender = prefs.alertVoiceGender)
            }
        }
    }

    fun playIqamah(prefs: CockpitPrefs) {
        runOnMain {
            if (prefs.prayerAlertStyle == "AZAN_MP3") {
                val played = playRawRes("iqamah")
                if (!played) {
                    speakInternal("قد قامت الصلاة، قد قامت الصلاة", forceArabic = true, voiceGender = prefs.alertVoiceGender)
                }
            } else {
                speakInternal("ستقام الصلاة قريباً، ستقام الصلاة قريباً", forceArabic = true, voiceGender = prefs.alertVoiceGender)
            }
        }
    }

    fun playPreAzan10Min(prayerNameAr: String, prayerNameEn: String, prefs: CockpitPrefs) {
        runOnMain {
            val text = if (prefs.isArabic) {
                "بقي عشر دقائق على أذان $prayerNameAr"
            } else {
                "Ten minutes remaining until $prayerNameEn prayer"
            }
            speakInternal(text, forceArabic = prefs.isArabic, voiceGender = prefs.alertVoiceGender)
        }
    }

    fun playOverspeedWarning(speedLimitKmh: Int, useMph: Boolean, prefs: CockpitPrefs) {
        val now = System.currentTimeMillis()
        if (now - lastOverspeedSpokenMs < 25_000L) return
        lastOverspeedSpokenMs = now
        val displayLim = if (useMph) (speedLimitKmh * 0.621371f).toInt() else speedLimitKmh
        val text = if (prefs.isArabic) {
            "تنبيه، تجاوزت السرعة المحددة $displayLim"
        } else {
            "Caution, speed limit $displayLim exceeded"
        }
        runOnMain {
            speakInternal(text, forceArabic = prefs.isArabic, voiceGender = prefs.alertVoiceGender)
        }
    }

    private fun carAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

    private fun playRawRes(rawName: String): Boolean {
        val resId = appCtx.resources.getIdentifier(rawName, "raw", appCtx.packageName)
        if (resId == 0) return false
        return try {
            stopActivePlayback()
            requestDuckFocus(18_000L)
            val afd = appCtx.resources.openRawResourceFd(resId) ?: run {
                abandonAudioFocus()
                return false
            }
            val mp = MediaPlayer()
            mp.setAudioAttributes(carAudioAttributes())
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setVolume(1.0f, 1.0f)
            mp.setOnCompletionListener { player ->
                runOnMain {
                    try { player.release() } catch (_: Throwable) { }
                    if (mediaPlayer === player) mediaPlayer = null
                    abandonAudioFocus()
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                runOnMain {
                    try { player.release() } catch (_: Throwable) { }
                    if (mediaPlayer === player) mediaPlayer = null
                    abandonAudioFocus()
                }
                true
            }
            mp.prepare()
            mediaPlayer = mp
            mp.start()
            true
        } catch (_: Throwable) {
            abandonAudioFocus()
            false
        }
    }

    private fun speakInternal(text: String, forceArabic: Boolean, voiceGender: String) {
        mainHandler.removeCallbacks(idleTtsShutdown)
        val job = {
            val engine = tts
            if (engine != null && ttsReady) {
                try {
                    stopActivePlayback()
                    requestDuckFocus(12_000L)
                    val locale = if (forceArabic) Locale("ar", "SA") else Locale.US
                    engine.language = locale
                    val wantMale = voiceGender.equals("MALE", ignoreCase = true)
                    var matchedExplicitVoice = false
                    try {
                        val langCode = if (forceArabic) "ar" else "en"
                        val voices = engine.voices?.filter { v ->
                            v.locale?.language.equals(langCode, ignoreCase = true)
                        }.orEmpty()
                        if (voices.isNotEmpty()) {
                            val maleTokens = listOf("male", "-m-", "_m_", "ard", "are", "ar-xa-x-ard", "ar-xa-x-are", "en-us-x-iol", "en-us-x-iom", "en-us-x-tpd")
                            val femaleTokens = listOf("female", "-f-", "_f_", "arz", "arc", "ar-xa-x-arz", "ar-xa-x-arc", "en-us-x-sfg", "en-us-x-tpf", "en-us-x-iob")
                            val preferredTokens = if (wantMale) maleTokens else femaleTokens
                            val oppositeTokens = if (wantMale) femaleTokens else maleTokens

                            val picked = voices.firstOrNull { v ->
                                val n = v.name.lowercase(Locale.US)
                                preferredTokens.any { n.contains(it) } && oppositeTokens.none { n.contains(it) }
                            } ?: if (wantMale && voices.size > 1) voices.last() else voices.first()

                            engine.voice = picked
                            val pn = picked.name.lowercase(Locale.US)
                            matchedExplicitVoice = preferredTokens.any { pn.contains(it) }
                        }
                    } catch (_: Throwable) { }

                    val pitch = when {
                        wantMale && matchedExplicitVoice -> 0.94f
                        wantMale -> 0.84f
                        !wantMale && matchedExplicitVoice -> 1.04f
                        else -> 1.14f
                    }
                    engine.setPitch(pitch)
                    engine.setSpeechRate(0.95f)
                    engine.setAudioAttributes(carAudioAttributes())
                    val params = Bundle().apply {
                        putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    }
                    engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "makmirza_${UUID.randomUUID()}")
                } catch (_: Throwable) {
                    abandonAudioFocus()
                    scheduleIdleTtsUnload()
                }
            }
        }
        if (ttsReady && tts != null) {
            job()
        } else {
            pendingSpeech = job
            ensureTtsInit()
        }
    }

    private fun stopActivePlayback() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Throwable) { }
        mediaPlayer = null
        try { tts?.stop() } catch (_: Throwable) { }
    }

    private fun requestDuckFocus(safetyTimeoutMs: Long) {
        val am = audioManager ?: return
        mainHandler.removeCallbacks(safetyFocusRelease)
        mainHandler.postDelayed(safetyFocusRelease, safetyTimeoutMs)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(carAudioAttributes())
                    .setWillPauseWhenDucked(false)
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Throwable) { }
    }

    private fun abandonAudioFocus() {
        mainHandler.removeCallbacks(safetyFocusRelease)
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Throwable) { }
    }

    fun release() {
        runOnMain {
            mainHandler.removeCallbacks(idleTtsShutdown)
            mainHandler.removeCallbacks(safetyFocusRelease)
            pendingSpeech = null
            stopActivePlayback()
            abandonAudioFocus()
            try { tts?.shutdown() } catch (_: Throwable) { }
            tts = null
            ttsReady = false
            ttsInitializing = false
        }
    }

    companion object {
        fun parsePrayerTimeMinutes(raw: String, prayerIndex: Int): Int? {
            val clean = raw.trim().uppercase(Locale.US)
            val isPm = clean.contains("PM") || clean.contains("م")
            val isAm = clean.contains("AM") || clean.contains("ص")
            val digitsOnly = clean.replace(Regex("[^0-9:]"), "")
            val parts = digitsOnly.split(":")
            if (parts.size < 2) return null
            var h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            if (isPm && h in 1..11) h += 12
            else if (isAm && h == 12) h = 0
            else if (!isAm && !isPm && prayerIndex >= 2 && h in 1..11) {
                h += 12
            }
            return h * 60 + m
        }
    }
}
