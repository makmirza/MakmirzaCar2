package com.makmirza.car.ai

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.core.content.ContextCompat
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

class GeminiLiveAgent(
    private val context: Context,
    private val actions: CockpitActions,
    private val onState: (AiPhase, String?, String?, String?) -> Unit
) {
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focusRequest: AudioFocusRequest? = null

    private var webSocket: WebSocket? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var aec: AcousticEchoCanceler? = null
    private var ns: NoiseSuppressor? = null
    private var micThread: Thread? = null
    private val running = AtomicBoolean(false)
    private val setupDone = AtomicBoolean(false)

    @Volatile private var modelSpeaking = false
    @Volatile private var micResumeAtMs = 0L

    private var userCaptionBuf = StringBuilder()
    private var modelCaptionBuf = StringBuilder()
    private val idleCloseRunnable = Runnable { stop() }

    fun start(apiKey: String, modelName: String, voiceName: String) {
        stop()
        if (apiKey.isBlank()) {
            onState(AiPhase.ERROR, null, null, "Missing Gemini API key")
            return
        }
        running.set(true)
        setupDone.set(false)
        modelSpeaking = false
        micResumeAtMs = 0L
        userCaptionBuf.clear()
        modelCaptionBuf.clear()
        requestAudioFocus()
        onState(AiPhase.CONNECTING, null, null, null)

        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val wsUrl = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$encodedKey"
        val req = Request.Builder().url(wsUrl).build()

        webSocket = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                if (!running.get()) {
                    ws.close(1000, "Stopped")
                    return
                }
                val snap = actions.getSnapshot()
                val cleanModel = modelName.trim().removePrefix("models/").ifEmpty { "gemini-3.8-live" }
                val setupPayload = JSONObject().put(
                    "setup",
                    JSONObject()
                        .put("model", "models/$cleanModel")
                        .put(
                            "generationConfig",
                            JSONObject()
                                .put("responseModalities", JSONArray().put("AUDIO"))
                                .put(
                                    "speechConfig",
                                    JSONObject().put(
                                        "voiceConfig",
                                        JSONObject().put(
                                            "prebuiltVoiceConfig",
                                            JSONObject().put("voiceName", voiceName.ifBlank { "Aoede" })
                                        )
                                    )
                                )
                        )
                        .put("inputAudioTranscription", JSONObject())
                        .put("outputAudioTranscription", JSONObject())
                        .put(
                            "systemInstruction",
                            JSONObject().put(
                                "parts",
                                JSONArray().put(JSONObject().put("text", CockpitToolRegistry.buildSystemPrompt(snap)))
                            )
                        )
                        .put(
                            "tools",
                            JSONArray().put(
                                JSONObject().put("functionDeclarations", CockpitToolRegistry.geminiFunctionDeclarations())
                            )
                        )
                )
                ws.send(setupPayload.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                handleMessage(ws, text)
            }

            override fun onMessage(ws: WebSocket, bytes: ByteString) {
                handleMessage(ws, bytes.utf8())
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                if (!running.get()) return
                val code = response?.code
                val msg = if (code != null) "HTTP $code: ${t.message ?: "Connection failed"}" else (t.message ?: "Connection failed")
                cleanupHardware()
                running.set(false)
                onState(AiPhase.ERROR, null, null, msg)
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                if (!running.get()) return
                cleanupHardware()
                running.set(false)
                if (code != 1000 && reason.isNotBlank()) {
                    onState(AiPhase.ERROR, null, null, "Closed ($code): $reason")
                } else {
                    onState(AiPhase.IDLE, null, null, null)
                }
            }
        })
    }

    fun sendText(text: String) {
        val ws = webSocket ?: return
        if (!running.get() || text.isBlank()) return
        cancelIdleTimer()
        userCaptionBuf.clear()
        userCaptionBuf.append(text.trim())
        modelCaptionBuf.clear()
        onState(AiPhase.THINKING, text.trim(), null, null)

        val payload = JSONObject().put(
            "clientContent",
            JSONObject()
                .put(
                    "turns",
                    JSONArray().put(
                        JSONObject()
                            .put("role", "user")
                            .put("parts", JSONArray().put(JSONObject().put("text", text.trim())))
                    )
                )
                .put("turnComplete", true)
        )
        ws.send(payload.toString())
    }

    fun stop() {
        running.set(false)
        setupDone.set(false)
        modelSpeaking = false
        cancelIdleTimer()
        try { webSocket?.close(1000, "User stopped") } catch (_: Throwable) { }
        webSocket = null
        cleanupHardware()
        onState(AiPhase.IDLE, null, null, null)
    }

    private fun handleMessage(ws: WebSocket, raw: String) {
        if (!running.get()) return
        try {
            val root = JSONObject(raw)

            if (root.has("setupComplete")) {
                if (setupDone.compareAndSet(false, true)) {
                    initAudioPlayback()
                    startMicCapture(ws)
                    onState(AiPhase.LISTENING, null, null, null)
                    armIdleTimer(10_000L)
                }
                return
            }

            if (root.has("toolCall")) {
                cancelIdleTimer()
                modelSpeaking = true
                val calls = root.getJSONObject("toolCall").optJSONArray("functionCalls") ?: return
                val responses = JSONArray()
                for (i in 0 until calls.length()) {
                    val fc = calls.getJSONObject(i)
                    val id = fc.optString("id", "")
                    val name = fc.optString("name", "")
                    val args = fc.optJSONObject("args") ?: JSONObject()
                    onState(AiPhase.THINKING, userCaptionBuf.toString().ifBlank { null }, null, name)

                    val resultObj = executeToolOnMain(name, args)
                    val fr = JSONObject()
                        .put("name", name)
                        .put("response", resultObj)
                    if (id.isNotEmpty()) fr.put("id", id)
                    responses.put(fr)
                }
                val reply = JSONObject().put(
                    "toolResponse",
                    JSONObject().put("functionResponses", responses)
                )
                ws.send(reply.toString())
                return
            }

            if (root.has("serverContent")) {
                val sc = root.getJSONObject("serverContent")

                if (sc.optBoolean("interrupted", false)) {
                    flushPlayback()
                    modelSpeaking = false
                    modelCaptionBuf.clear()
                    onState(AiPhase.LISTENING, userCaptionBuf.toString().ifBlank { null }, null, null)
                    return
                }

                sc.optJSONObject("inputTranscription")?.optString("text", "")?.takeIf { it.isNotEmpty() }?.let { chunk ->
                    cancelIdleTimer()
                    userCaptionBuf.append(chunk)
                    onState(AiPhase.LISTENING, userCaptionBuf.toString().trim(), modelCaptionBuf.toString().ifBlank { null }, null)
                }

                sc.optJSONObject("outputTranscription")?.optString("text", "")?.takeIf { it.isNotEmpty() }?.let { chunk ->
                    cancelIdleTimer()
                    modelSpeaking = true
                    modelCaptionBuf.append(chunk)
                    onState(AiPhase.SPEAKING, userCaptionBuf.toString().ifBlank { null }, modelCaptionBuf.toString().trim(), null)
                }

                val parts = sc.optJSONObject("modelTurn")?.optJSONArray("parts")
                if (parts != null) {
                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        val inline = part.optJSONObject("inlineData")
                        if (inline != null) {
                            val mime = inline.optString("mimeType", "")
                            val b64 = inline.optString("data", "")
                            if (mime.startsWith("audio/pcm") && b64.isNotEmpty()) {
                                cancelIdleTimer()
                                modelSpeaking = true
                                val pcm = Base64.decode(b64, Base64.DEFAULT)
                                playPcmChunk(pcm)
                                onState(AiPhase.SPEAKING, userCaptionBuf.toString().ifBlank { null }, modelCaptionBuf.toString().ifBlank { null }, null)
                            }
                        } else if (part.has("text")) {
                            val t = part.optString("text", "")
                            if (t.isNotBlank()) {
                                modelSpeaking = true
                                modelCaptionBuf.append(t)
                                onState(AiPhase.SPEAKING, userCaptionBuf.toString().ifBlank { null }, modelCaptionBuf.toString().trim(), null)
                            }
                        }
                    }
                }

                if (sc.optBoolean("turnComplete", false)) {
                    val lastModel = modelCaptionBuf.toString().trim().ifBlank { null }
                    userCaptionBuf.clear()
                    modelCaptionBuf.clear()
                    micResumeAtMs = System.currentTimeMillis() + 1400L
                    modelSpeaking = false
                    onState(AiPhase.LISTENING, null, lastModel, null)
                    armIdleTimer(10_000L)
                }
            }
        } catch (_: Throwable) { }
    }

    private fun executeToolOnMain(name: String, args: JSONObject): JSONObject {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return CockpitToolRegistry.execute(context, actions, name, args)
        }
        val lock = Object()
        var out = JSONObject()
        synchronized(lock) {
            mainHandler.post {
                try {
                    out = CockpitToolRegistry.execute(context, actions, name, args)
                } catch (t: Throwable) {
                    out = JSONObject().put("error", t.message ?: "tool_error")
                }
                synchronized(lock) { lock.notifyAll() }
            }
            try { lock.wait(4000L) } catch (_: Throwable) { }
        }
        return out
    }

    private fun initAudioPlayback() {
        try {
            val minOut = AudioTrack.getMinBufferSize(
                24000,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4800)

            audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(24000)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minOut * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().apply { play() }
        } catch (_: Throwable) { }
    }

    private fun playPcmChunk(pcm: ByteArray) {
        try {
            val tr = audioTrack ?: return
            if (tr.playState != AudioTrack.PLAYSTATE_PLAYING) tr.play()
            tr.write(pcm, 0, pcm.size)
        } catch (_: Throwable) { }
    }

    private fun flushPlayback() {
        try {
            audioTrack?.let {
                it.pause()
                it.flush()
                it.play()
            }
        } catch (_: Throwable) { }
    }

    private fun sendAudioChunk(ws: WebSocket, pcm: ByteArray, length: Int) {
        val b64 = Base64.encodeToString(pcm, 0, length, Base64.NO_WRAP)
        val msg = JSONObject().put(
            "realtimeInput",
            JSONObject().put(
                "audio",
                JSONObject()
                    .put("mimeType", "audio/pcm;rate=16000")
                    .put("data", b64)
            )
        )
        ws.send(msg.toString())
    }

    private fun computeRms(buf: ByteArray, length: Int): Double {
        var sum = 0.0
        val samples = length / 2
        if (samples <= 0) return 0.0
        var i = 0
        while (i + 1 < length) {
            val lo = buf[i].toInt() and 0xFF
            val hi = buf[i + 1].toInt()
            val sample = ((hi shl 8) or lo).toDouble()
            sum += sample * sample
            i += 2
        }
        return sqrt(sum / samples)
    }

    @SuppressLint("MissingPermission")
    private fun startMicCapture(ws: WebSocket) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        try {
            val minBuf = AudioRecord.getMinBufferSize(
                16000,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(3200)

            val rec = AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(16000)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .build()

            if (AcousticEchoCanceler.isAvailable()) {
                aec = AcousticEchoCanceler.create(rec.audioSessionId)?.apply { enabled = true }
            }
            if (NoiseSuppressor.isAvailable()) {
                ns = NoiseSuppressor.create(rec.audioSessionId)?.apply { enabled = true }
            }

            audioRecord = rec
            rec.startRecording()

            micThread = Thread {
                val buf = ByteArray(3200)
                val zeroSilence = ByteArray(3200)
                var preRoll1: ByteArray? = null
                var preRoll2: ByteArray? = null

                var calibFrames = 0
                var calibSum = 0.0
                var noiseFloor = 450.0
                var inSpeech = false
                var lastVoiceAtMs = 0L

                while (running.get() && rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val read = rec.read(buf, 0, buf.size)
                    if (read <= 0 || !running.get()) continue

                    val now = System.currentTimeMillis()

                    if (modelSpeaking || now < micResumeAtMs) {
                        inSpeech = false
                        preRoll1 = null
                        preRoll2 = null
                        continue
                    }

                    val rms = computeRms(buf, read)

                    if (calibFrames < 5) {
                        calibSum += rms
                        calibFrames++
                        if (calibFrames == 5) {
                            noiseFloor = (calibSum / 5.0).coerceIn(250.0, 2200.0)
                        }
                        continue
                    }

                    val threshold = maxOf(noiseFloor * 2.6, 950.0)

                    if (rms >= threshold) {
                        if (!inSpeech) {
                            inSpeech = true
                            cancelIdleTimer()
                            preRoll1?.let { sendAudioChunk(ws, it, it.size) }
                            preRoll2?.let { sendAudioChunk(ws, it, it.size) }
                        }
                        lastVoiceAtMs = now
                        sendAudioChunk(ws, buf, read)
                    } else if (inSpeech) {
                        if (now - lastVoiceAtMs <= 1150L) {
                            sendAudioChunk(ws, buf, read)
                        } else {
                            inSpeech = false
                            for (s in 0..3) {
                                if (running.get()) sendAudioChunk(ws, zeroSilence, zeroSilence.size)
                            }
                            armIdleTimer(12_000L)
                        }
                    } else {
                        noiseFloor = (noiseFloor * 0.94 + rms * 0.06).coerceIn(250.0, 2200.0)
                        preRoll1 = preRoll2
                        preRoll2 = buf.copyOf(read)
                    }
                }
            }.apply {
                name = "GeminiLiveMic"
                start()
            }
        } catch (_: Throwable) { }
    }

    private fun requestAudioFocus() {
        try {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } catch (_: Throwable) { }
    }

    private fun cleanupHardware() {
        try { aec?.release() } catch (_: Throwable) { }
        try { ns?.release() } catch (_: Throwable) { }
        aec = null
        ns = null
        try {
            audioRecord?.let {
                if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) it.stop()
                it.release()
            }
        } catch (_: Throwable) { }
        audioRecord = null
        micThread = null

        try {
            audioTrack?.let {
                it.pause()
                it.flush()
                it.release()
            }
        } catch (_: Throwable) { }
        audioTrack = null

        try { focusRequest?.let { audioManager.abandonAudioFocusRequest(it) } } catch (_: Throwable) { }
        focusRequest = null
    }

    private fun armIdleTimer(delayMs: Long) {
        mainHandler.removeCallbacks(idleCloseRunnable)
        mainHandler.postDelayed(idleCloseRunnable, delayMs)
    }

    private fun cancelIdleTimer() {
        mainHandler.removeCallbacks(idleCloseRunnable)
    }
}
