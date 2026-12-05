package com.makmirza.car.services

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import com.makmirza.car.data.TasbeehState
import com.makmirza.car.data.TasbeehStore
import com.makmirza.car.data.ZikrItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class SteeringWheelTasbeehController(context: Context) {

    private val appCtx = context.applicationContext
    private val store = TasbeehStore(appCtx)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow(store.load())
    val state: StateFlow<TasbeehState> = _state

    private val _modeActive = MutableStateFlow(false)
    val modeActive: StateFlow<Boolean> = _modeActive

    private val _learningButton = MutableStateFlow(false)
    val learningButton: StateFlow<Boolean> = _learningButton

    private val _milestoneBanner = MutableStateFlow<Pair<String, String>?>(null)
    val milestoneBanner: StateFlow<Pair<String, String>?> = _milestoneBanner

    @Volatile var assignedKeyCode: Int = KeyEvent.KEYCODE_MEDIA_NEXT
    @Volatile var soundEnabled: Boolean = true
    var onButtonLearned: ((Int, String) -> Unit)? = null

    private var mediaSession: MediaSession? = null
    private var toneGen: ToneGenerator? = null
    private var lastTriggerMs = 0L
    private val clearBannerRunnable = Runnable { _milestoneBanner.value = null }

    fun reloadFromStore() {
        _state.value = store.load()
    }

    fun setModeActive(active: Boolean) {
        _modeActive.value = active
        syncMediaSession()
    }

    fun startButtonLearning() {
        _learningButton.value = true
        syncMediaSession()
    }

    fun cancelButtonLearning() {
        _learningButton.value = false
        syncMediaSession()
    }

    fun shouldShowMorningZikrPrompt(): Boolean {
        val status = _state.value.morningZikrStatus
        return status != "DONE" && status != "DISMISSED"
    }

    fun markMorningZikrDone() {
        store.setMorningZikrStatusToday("DONE")
        val cur = _state.value
        val newStreak = store.recordActiveDayStreak(cur.streakDays)
        val updated = cur.copy(morningZikrStatus = "DONE", streakDays = newStreak)
        _state.value = updated
        store.save(updated)
        playHundredSignal()
    }

    fun dismissMorningZikrToday() {
        store.setMorningZikrStatusToday("DISMISSED")
        _state.value = _state.value.copy(morningZikrStatus = "DISMISSED")
    }

    fun shouldShowEveningZikrPrompt(): Boolean {
        val status = _state.value.eveningZikrStatus
        return status != "DONE" && status != "DISMISSED"
    }

    fun markEveningZikrDone() {
        store.setEveningZikrStatusToday("DONE")
        val cur = _state.value
        val newStreak = store.recordActiveDayStreak(cur.streakDays)
        val updated = cur.copy(eveningZikrStatus = "DONE", streakDays = newStreak)
        _state.value = updated
        store.save(updated)
        playHundredSignal()
    }

    fun dismissEveningZikrToday() {
        store.setEveningZikrStatusToday("DISMISSED")
        _state.value = _state.value.copy(eveningZikrStatus = "DISMISSED")
    }

    fun handleActivityKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_HOME ||
            code == KeyEvent.KEYCODE_POWER ||
            code == KeyEvent.KEYCODE_BACK ||
            code == KeyEvent.KEYCODE_VOLUME_UP ||
            code == KeyEvent.KEYCODE_VOLUME_DOWN ||
            code == KeyEvent.KEYCODE_VOLUME_MUTE
        ) {
            return false
        }

        if (_learningButton.value) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                captureLearnedButton(code)
            }
            return true
        }

        if (_modeActive.value && code == assignedKeyCode) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                incrementDebounced()
            }
            return true
        }
        return false
    }

    fun increment() {
        val cur = _state.value
        val idx = cur.activeIndex.coerceIn(0, cur.items.lastIndex)
        val item = cur.items[idx]
        val nextCount = item.count + 1

        val hitEveryHundred = nextCount > 0 && nextCount % 100 == 0
        val hitTarget = nextCount == item.target

        val updatedList = cur.items.toMutableList()
        updatedList[idx] = item.copy(count = nextCount)

        val newStreak = store.recordActiveDayStreak(cur.streakDays)
        val updated = cur.copy(
            items = updatedList,
            dailyTotal = cur.dailyTotal + 1,
            lifetimeTotal = cur.lifetimeTotal + 1L,
            streakDays = newStreak
        )
        _state.value = updated
        store.save(updated)

        if (hitEveryHundred) {
            playHundredSignal()
            postMilestone(nextCount)
        } else if (hitTarget) {
            playHundredSignal()
        } else {
            playSoftTick()
        }
    }

    fun selectZikr(index: Int) {
        val cur = _state.value
        if (index !in cur.items.indices) return
        val updated = cur.copy(activeIndex = index)
        _state.value = updated
        store.save(updated)
    }

    fun resetCurrent() {
        val cur = _state.value
        val idx = cur.activeIndex.coerceIn(0, cur.items.lastIndex)
        val list = cur.items.toMutableList()
        list[idx] = list[idx].copy(count = 0)
        val updated = cur.copy(items = list)
        _state.value = updated
        store.save(updated)
    }

    fun setCurrentTarget(newTarget: Int) {
        val cur = _state.value
        val idx = cur.activeIndex.coerceIn(0, cur.items.lastIndex)
        val list = cur.items.toMutableList()
        list[idx] = list[idx].copy(target = newTarget.coerceIn(1, 10000))
        val updated = cur.copy(items = list)
        _state.value = updated
        store.save(updated)
    }

    fun stepTargetBy100(delta: Int) {
        val cur = _state.value
        val idx = cur.activeIndex.coerceIn(0, cur.items.lastIndex)
        val currentTarget = cur.items[idx].target
        val nextTarget = if (delta > 0) {
            ((currentTarget / 100) + 1) * 100
        } else {
            val snapped = if (currentTarget % 100 == 0) currentTarget - 100 else (currentTarget / 100) * 100
            snapped.coerceAtLeast(100)
        }.coerceIn(100, 10000)
        setCurrentTarget(nextTarget)
    }

    fun addCustomZikr(titleAr: String, titleEn: String, target: Int) {
        val cleanAr = titleAr.trim()
        if (cleanAr.isEmpty()) return
        val cur = _state.value
        val newItem = ZikrItem(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            titleAr = cleanAr,
            titleEn = titleEn.trim().ifEmpty { cleanAr },
            virtueAr = "أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ",
            virtueEn = "Verily, in the remembrance of Allah do hearts find rest",
            target = target.coerceIn(1, 10000),
            count = 0,
            isCustom = true
        )
        val list = cur.items + newItem
        val updated = cur.copy(items = list, activeIndex = list.lastIndex)
        _state.value = updated
        store.save(updated)
    }

    fun deleteCustomZikr(id: String) {
        val cur = _state.value
        val filtered = cur.items.filterNot { it.id == id && it.isCustom }
        if (filtered.isEmpty()) return
        val updated = cur.copy(
            items = filtered,
            activeIndex = cur.activeIndex.coerceIn(0, filtered.lastIndex)
        )
        _state.value = updated
        store.save(updated)
    }

    private fun postMilestone(count: Int) {
        val arMsg = when (count) {
            100 -> "ما شاء الله! أتممت 100 — تقبّل الله منك وبارك في وقتك"
            200 -> "بارك الله فيك! 200 ذِكر — زادك الله نوراً وطمأنينة"
            300 -> "هنيئاً لك 300 — جعلها الله في ميزان حسناتك"
            500 -> "إنجاز عظيم: 500 — ألا بذكر الله تطمئن القلوب"
            1000 -> "ما شاء الله! 1000 ذِكر — تقبّل الله طاعتك"
            else -> "أتممت $count — تقبّل الله منك وأعانك على ذكره"
        }
        val enMsg = "MashaAllah! Completed $count — May Allah accept your remembrance"
        _milestoneBanner.value = arMsg to enMsg
        mainHandler.removeCallbacks(clearBannerRunnable)
        mainHandler.postDelayed(clearBannerRunnable, 4500L)
    }

    private fun incrementDebounced() {
        val now = System.currentTimeMillis()
        if (now - lastTriggerMs < 180L) return
        lastTriggerMs = now
        increment()
    }

    private fun captureLearnedButton(keyCode: Int) {
        assignedKeyCode = keyCode
        _learningButton.value = false
        syncMediaSession()
        playHundredSignal()
        val label = friendlyKeyLabel(keyCode)
        onButtonLearned?.invoke(keyCode, label)
    }

    private fun syncMediaSession() {
        val shouldHold = _modeActive.value || _learningButton.value
        if (!shouldHold) {
            try {
                mediaSession?.isActive = false
                mediaSession?.release()
            } catch (_: Throwable) { }
            mediaSession = null
            return
        }

        if (mediaSession != null) return

        try {
            val session = MediaSession(appCtx, "MakmirzaTasbeehButtonSession")
            session.setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    val ke: KeyEvent? = if (Build.VERSION.SDK_INT >= 33) {
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (ke != null) {
                        if (_learningButton.value) {
                            if (ke.action == KeyEvent.ACTION_DOWN && ke.repeatCount == 0) {
                                captureLearnedButton(ke.keyCode)
                            }
                            return true
                        }
                        if (_modeActive.value && ke.keyCode == assignedKeyCode) {
                            if (ke.action == KeyEvent.ACTION_DOWN && ke.repeatCount == 0) {
                                incrementDebounced()
                            }
                            return true
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }

                override fun onSkipToNext() {
                    if (_learningButton.value) captureLearnedButton(KeyEvent.KEYCODE_MEDIA_NEXT)
                    else if (_modeActive.value && assignedKeyCode == KeyEvent.KEYCODE_MEDIA_NEXT) incrementDebounced()
                }

                override fun onSkipToPrevious() {
                    if (_learningButton.value) captureLearnedButton(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
                    else if (_modeActive.value && assignedKeyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) incrementDebounced()
                }

                override fun onPlay() {
                    if (_learningButton.value) captureLearnedButton(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    else if (_modeActive.value && (assignedKeyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || assignedKeyCode == KeyEvent.KEYCODE_MEDIA_PLAY)) incrementDebounced()
                }

                override fun onPause() {
                    if (_learningButton.value) captureLearnedButton(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                    else if (_modeActive.value && (assignedKeyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE || assignedKeyCode == KeyEvent.KEYCODE_MEDIA_PAUSE)) incrementDebounced()
                }
            })

            val pbState = PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_SKIP_TO_NEXT or
                        PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                        PlaybackState.ACTION_FAST_FORWARD or
                        PlaybackState.ACTION_REWIND
                )
                .setState(PlaybackState.STATE_PLAYING, 0L, 1.0f)
                .build()
            session.setPlaybackState(pbState)
            session.isActive = true
            mediaSession = session
        } catch (_: Throwable) { }
    }

    private fun playSoftTick() {
        if (!soundEnabled) return
        try {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70).also { toneGen = it }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 40)
        } catch (_: Throwable) { }
    }

    private fun playHundredSignal() {
        if (!soundEnabled) return
        try {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 92).also { toneGen = it }
            tg.startTone(ToneGenerator.TONE_PROP_ACK, 260)
            mainHandler.postDelayed({
                try {
                    toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
                } catch (_: Throwable) { }
            }, 300L)
        } catch (_: Throwable) { }
    }

    fun release() {
        mainHandler.removeCallbacks(clearBannerRunnable)
        _modeActive.value = false
        _learningButton.value = false
        syncMediaSession()
        try { toneGen?.release() } catch (_: Throwable) { }
        toneGen = null
    }

    companion object {
        fun friendlyKeyLabel(keyCode: Int): String = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_NEXT -> "NEXT (التالي)"
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "PREVIOUS (السابق)"
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> "PLAY/PAUSE"
            KeyEvent.KEYCODE_DPAD_LEFT -> "D-PAD LEFT"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "D-PAD RIGHT"
            KeyEvent.KEYCODE_DPAD_CENTER -> "D-PAD OK"
            KeyEvent.KEYCODE_HEADSETHOOK -> "STEERING HOOK"
            else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        }
    }
}
