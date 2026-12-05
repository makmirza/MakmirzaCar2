package com.makmirza.car.ai

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

class OpenAiCompatAgent(
    private val context: Context,
    private val actions: CockpitActions,
    private val onState: (AiPhase, String?, String?, String?) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    @Volatile private var ttsReady = false

    private var activeApiKey = ""
    private var activeBaseUrl = ""
    private var activeModel = ""

    private val femaleTokens = listOf(
        "female", "laila", "mariam", "hoda", "salma", "zaria", "fatima", "noura", "amira", "zeina",
        "samantha", "victoria", "karen", "aria", "jenny", "emma", "amy", "joanna", "salli",
        "ar-xa-x-arz", "ar-xa-x-arc", "ar-xa-x-ara",
        "en-us-x-sfg", "en-us-x-tpf", "en-us-x-iob", "en-us-x-tpc",
        "en-gb-x-gba", "en-gb-x-gbc"
    )
    private val maleTokens = listOf(
        "male", "maged", "majed", "tarik", "hamed", "naayf", "omar", "karim",
        "daniel", "alex", "david", "mark", "guy", "matthew",
        "ar-xa-x-ard", "ar-xa-x-are",
        "en-us-x-iol", "en-us-x-iom", "en-us-x-tpd",
        "en-gb-x-rjs", "en-gb-x-gbb", "en-gb-x-gbd"
    )

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
        }
    }

    fun startVoice(apiKey: String, baseUrl: String, model: String, isArabic: Boolean) {
        activeApiKey = apiKey.trim()
        activeBaseUrl = baseUrl.trim().trimEnd('/')
        activeModel = model.trim().ifEmpty { "gpt-4o-mini" }

        if (activeApiKey.isEmpty()) {
            onState(AiPhase.ERROR, null, null, "Missing API key")
            return
        }

        mainHandler.post {
            stopRecognizer()
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onState(AiPhase.ERROR, null, null, "Voice recognizer unavailable — use the text input box below")
                return@post
            }
            onState(AiPhase.LISTENING, null, null, null)
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer = sr
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { }
                override fun onBeginningOfSpeech() { }
                override fun onRmsChanged(rmsdB: Float) { }
                override fun onBufferReceived(buffer: ByteArray?) { }
                override fun onEndOfSpeech() { }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) onState(AiPhase.LISTENING, partial, null, null)
                }
                override fun onEvent(eventType: Int, params: Bundle?) { }
                override fun onError(error: Int) {
                    stopRecognizer()
                    onState(AiPhase.IDLE, null, null, null)
                }
                override fun onResults(results: Bundle?) {
                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                    stopRecognizer()
                    if (spoken.isNotBlank()) {
                        sendText(spoken, activeApiKey, activeBaseUrl, activeModel)
                    } else {
                        onState(AiPhase.IDLE, null, null, null)
                    }
                }
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isArabic) "ar-SA" else "en-US")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            sr.startListening(intent)
        }
    }

    fun sendText(text: String, apiKey: String, baseUrl: String, model: String) {
        val key = apiKey.trim()
        val url = baseUrl.trim().trimEnd('/').ifEmpty { "https://api.openai.com/v1" }
        val mdl = model.trim().ifEmpty { "gpt-4o-mini" }
        if (key.isEmpty()) {
            onState(AiPhase.ERROR, null, null, "Missing API key")
            return
        }
        onState(AiPhase.THINKING, text, null, null)

        scope.launch {
            try {
                val snap = actions.getSnapshot()
                val messages = JSONArray()
                    .put(JSONObject().put("role", "system").put("content", CockpitToolRegistry.buildSystemPrompt(snap)))
                    .put(JSONObject().put("role", "user").put("content", text))

                val tools = CockpitToolRegistry.openAiToolsArray()
                var finalText = ""

                for (round in 0 until 3) {
                    val reqJson = JSONObject()
                        .put("model", mdl)
                        .put("messages", messages)
                        .put("tools", tools)
                        .put("tool_choice", "auto")

                    val req = Request.Builder()
                        .url("$url/chat/completions")
                        .addHeader("Authorization", "Bearer $key")
                        .addHeader("Content-Type", "application/json")
                        .post(reqJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                        .build()

                    val resp = http.newCall(req).execute()
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        onState(AiPhase.ERROR, text, null, "HTTP ${resp.code}:${bodyStr.take(120)}")
                        return@launch
                    }

                    val msgObj = JSONObject(bodyStr)
                        .getJSONArray("choices")
                        .getJSONObject(0)
                        .getJSONObject("message")

                    val toolCalls = msgObj.optJSONArray("tool_calls")
                    if (toolCalls != null && toolCalls.length() > 0) {
                        messages.put(msgObj)
                        for (i in 0 until toolCalls.length()) {
                            val tc = toolCalls.getJSONObject(i)
                            val tcId = tc.optString("id", "call_$i")
                            val fn = tc.getJSONObject("function")
                            val fnName = fn.getString("name")
                            val argsObj = try {
                                JSONObject(fn.optString("arguments", "{}"))
                            } catch (_: Throwable) { JSONObject() }

                            onState(AiPhase.THINKING, text, null, fnName)
                            val result = withContext(Dispatchers.Main) {
                                CockpitToolRegistry.execute(context, actions, fnName, argsObj)
                            }
                            messages.put(
                                JSONObject()
                                    .put("role", "tool")
                                    .put("tool_call_id", tcId)
                                    .put("content", result.toString())
                            )
                        }
                    } else {
                        finalText = msgObj.optString("content", "").trim()
                        break
                    }
                }

                if (finalText.isNotEmpty()) {
                    onState(AiPhase.SPEAKING, text, finalText, null)
                    speakReply(finalText)
                } else {
                    onState(AiPhase.IDLE, text, null, null)
                }
            } catch (t: Throwable) {
                onState(AiPhase.ERROR, text, null, t.message ?: "Request failed")
            }
        }
    }

    private fun speakReply(text: String) {
        val engine = tts ?: return
        if (!ttsReady) return
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        val langCode = if (hasArabic) "ar" else "en"
        val targetLocale = if (hasArabic) Locale("ar", "SA") else Locale.US
        var chosenFemale = false
        try {
            val candidates = engine.voices?.filter {
                it.locale?.language.equals(langCode, ignoreCase = true)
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
                if (v.locale.country.equals(targetLocale.country, ignoreCase = true)) score += 15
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
                engine.language = targetLocale
            }
            engine.setSpeechRate(if (hasArabic) 0.94f else 1.0f)
            engine.setPitch(if (chosenFemale) 1.03f else 1.12f)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "mk_ai_reply")
        } catch (_: Throwable) { }
    }

    fun stop() {
        mainHandler.post { stopRecognizer() }
        try { tts?.stop() } catch (_: Throwable) { }
        onState(AiPhase.IDLE, null, null, null)
    }

    private fun stopRecognizer() {
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Throwable) { }
        recognizer = null
    }

    fun shutdown() {
        stop()
        try { tts?.shutdown() } catch (_: Throwable) { }
        tts = null
    }
}
