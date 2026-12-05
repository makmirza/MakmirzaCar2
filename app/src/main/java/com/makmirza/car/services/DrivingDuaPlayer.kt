package com.makmirza.car.services

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.atomic.AtomicLong

class DrivingDuaPlayer(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val playToken = AtomicLong(0L)

    private var player: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private val _playing = MutableStateFlow(false)
    val playing: StateFlow<Boolean> = _playing

    fun hasRukub(): Boolean = rawResId("dua_rukub") != 0

    fun hasSafar(): Boolean = rawResId("dua_safar") != 0

    fun playRukub(isArabic: Boolean, showMissingToast: Boolean = false) {
        playRaw("dua_rukub", isArabic, showMissingToast, warmUpMs = 2200L)
    }

    fun toggleSafar(isArabic: Boolean) {
        if (_playing.value) {
            stop()
        } else {
            playRaw("dua_safar", isArabic, showMissingToast = true, warmUpMs = 1100L)
        }
    }

    private fun playRaw(resName: String, isArabic: Boolean, showMissingToast: Boolean, warmUpMs: Long) {
        stop()
        val token = playToken.incrementAndGet()
        val rawId = rawResId(resName)
        if (rawId == 0) {
            if (showMissingToast) {
                Toast.makeText(
                    context,
                    if (isArabic) "الملف $resName.mp3 غير موجود في res/raw" else "Missing $resName.mp3 in res/raw",
                    Toast.LENGTH_LONG
                ).show()
            }
            return
        }

        _playing.value = true
        requestFocus()

        Thread {
            warmUpCarAudioBridge(warmUpMs, token)
            if (playToken.get() != token) return@Thread

            mainHandler.post {
                if (playToken.get() != token) return@post
                try {
                    val afd = context.resources.openRawResourceFd(rawId) ?: run {
                        stop()
                        return@post
                    }
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                        prepare()
                        setVolume(1.0f, 1.0f)
                        seekTo(0)
                        setOnCompletionListener {
                            _playing.value = false
                            try { it.release() } catch (_: Throwable) { }
                            player = null
                            abandonFocus()
                        }
                        setOnErrorListener { it, _, _ ->
                            _playing.value = false
                            try { it.release() } catch (_: Throwable) { }
                            player = null
                            abandonFocus()
                            true
                        }
                    }
                    player = mp
                    mp.start()
                } catch (_: Throwable) {
                    stop()
                }
            }
        }.start()
    }

    private fun warmUpCarAudioBridge(durationMs: Long, token: Long) {
        if (durationMs <= 0L) return
        var track: AudioTrack? = null
        try {
            val sampleRate = 24000
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4800)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            val silence = ByteArray(2400)
            val endAt = System.currentTimeMillis() + durationMs
            while (System.currentTimeMillis() < endAt && playToken.get() == token) {
                track.write(silence, 0, silence.size)
            }
        } catch (_: Throwable) {
        } finally {
            try {
                track?.pause()
                track?.flush()
                track?.release()
            } catch (_: Throwable) { }
        }
    }

    private fun requestFocus() {
        try {
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .build()
            focusRequest = req
            audioManager.requestAudioFocus(req)
        } catch (_: Throwable) { }
    }

    private fun abandonFocus() {
        try { focusRequest?.let { audioManager.abandonAudioFocusRequest(it) } } catch (_: Throwable) { }
        focusRequest = null
    }

    fun stop() {
        playToken.incrementAndGet()
        try {
            player?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Throwable) { }
        player = null
        abandonFocus()
        _playing.value = false
    }

    private fun rawResId(name: String): Int {
        return context.resources.getIdentifier(name, "raw", context.packageName)
    }
}
