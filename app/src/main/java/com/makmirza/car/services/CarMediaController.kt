package com.makmirza.car.services
import android.widget.Toast
import android.view.KeyEvent
import android.os.SystemClock
import android.media.AudioManager

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

data class MediaUiState(
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false,
    val hasSession: Boolean = false,
    val albumArt: Bitmap? = null,
    val needsAccess: Boolean = false
)

class CarMediaController(private val context: Context) {

    companion object {
        const val YT_MUSIC_PKG = "com.google.android.apps.youtube.music"
    }

    private val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
    private val component = ComponentName(context, CarNotificationListener::class.java)

    private val _state = MutableStateFlow(MediaUiState())
    val state: StateFlow<MediaUiState> = _state

    private var activeController: MediaController? = null
    @Volatile private var preferredPkg: String = YT_MUSIC_PKG

    fun setPreferredPackage(pkg: String) {
        if (pkg.isNotBlank()) preferredPkg = pkg
    }

    fun refresh() {
        try {
            val sessions = msm.getActiveSessions(component).filter { it.packageName != context.packageName }
            val chosen = sessions.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: sessions.firstOrNull {
                it.packageName == preferredPkg
            } ?: sessions.firstOrNull()

            activeController = chosen
            if (chosen == null) {
                _state.value = MediaUiState(hasSession = false, needsAccess = false)
                return
            }

            val meta = chosen.metadata
            val pb = chosen.playbackState
            val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val scaledArt = rawArt?.let {
                if (it.width > 256) Bitmap.createScaledBitmap(it, 256, 256, true) else it
            }

            _state.value = MediaUiState(
                title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty(),
                artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                packageName = chosen.packageName.orEmpty(),
                isPlaying = pb?.state == PlaybackState.STATE_PLAYING,
                hasSession = true,
                albumArt = scaledArt,
                needsAccess = false
            )
        } catch (_: SecurityException) {
            activeController = null
            _state.value = MediaUiState(needsAccess = true)
        } catch (_: Throwable) { }
    }

    fun togglePlayPause() {
        val ctrl = activeController
        if (ctrl != null) {
            try {
                val playing = ctrl.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
                if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
                return
            } catch (_: Throwable) { }
        }
        dispatchSystemMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    fun skipNext() {
        val ctrl = activeController
        if (ctrl != null) {
            try {
                ctrl.transportControls.skipToNext()
                return
            } catch (_: Throwable) { }
        }
        dispatchSystemMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
    }

    fun skipPrevious() {
        val ctrl = activeController
        if (ctrl != null) {
            try {
                ctrl.transportControls.skipToPrevious()
                return
            } catch (_: Throwable) { }
        }
        dispatchSystemMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
    }

    fun openDefaultPlayer() {
        val pkg = activeController?.packageName?.takeIf { it.isNotEmpty() } ?: preferredPkg
        try {
            val launch = context.packageManager.getLaunchIntentForPackage(pkg)
                ?: context.packageManager.getLaunchIntentForPackage(preferredPkg)
                ?: context.packageManager.getLaunchIntentForPackage(YT_MUSIC_PKG)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
            }
        } catch (_: Throwable) { }
    }

    fun openNotificationAccessSettings() {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) { }
    }

    private fun dispatchSystemMediaKey(keyCode: Int) {
        try {
            val am = context.getSystemService(android.content.Context.AUDIO_SERVICE) as? AudioManager ?: return
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now + 20L, KeyEvent.ACTION_UP, keyCode, 0))
        } catch (_: Throwable) { }
    }

    fun openPreferredMusicApp(preferredPkg: String) {
        val pm = context.packageManager
        val activePkg = try { activeController?.packageName } catch (_: Throwable) { null }
        val candidates = listOfNotNull(
            activePkg?.takeIf { it.isNotBlank() && it != context.packageName },
            preferredPkg.takeIf { it.isNotBlank() },
            "com.google.android.apps.youtube.music",
            "com.google.android.youtube",
            "com.spotify.music",
            "com.anghami",
            "com.apple.android.music",
            "com.soundcloud.android",
            "org.videolan.vlc",
            "com.maxmpz.audioplayer"
        ).distinct()

        for (pkg in candidates) {
            try {
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launch)
                    return
                }
            } catch (_: Throwable) { }
        }

        try {
            val catIntent = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(catIntent)
        } catch (_: Throwable) {
            Toast.makeText(context, "No music app found", Toast.LENGTH_SHORT).show()
        }
    }
}
