package com.makmirza.car.services

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

data class LiveNavTurnState(
    val active: Boolean = false,
    val packageName: String = "",
    val distanceText: String = "",
    val instructionText: String = "",
    val etaText: String = "",
    val maneuverIcon: Bitmap? = null,
    val updatedAtMs: Long = 0L
)

object LiveNavNotificationBridge {

    private val NAV_PACKAGES = setOf(
        "com.google.android.apps.maps",
        "com.waze"
    )

    private val _state = MutableStateFlow(LiveNavTurnState())
    val state: StateFlow<LiveNavTurnState> = _state

    fun onNotificationPosted(context: Context, sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName !in NAV_PACKAGES) return
        val parsed = parseNavNotification(context, sbn) ?: return
        _state.value = parsed
    }

    fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName !in NAV_PACKAGES) return
        if (_state.value.packageName == sbn.packageName) {
            _state.value = LiveNavTurnState(active = false)
        }
    }

    fun syncActive(context: Context, activeNotifications: Array<StatusBarNotification>?) {
        val list = activeNotifications ?: return
        val match = list.firstOrNull { it.packageName in NAV_PACKAGES && isLikelyActiveNav(it) }
        if (match != null) {
            parseNavNotification(context, match)?.let { _state.value = it }
        } else {
            _state.value = LiveNavTurnState(active = false)
        }
    }

    private fun isLikelyActiveNav(sbn: StatusBarNotification): Boolean {
        val n = sbn.notification ?: return false
        val ongoing = sbn.isOngoing || (n.flags and Notification.FLAG_ONGOING_EVENT != 0)
        if (!ongoing) return false
        if (n.category == Notification.CATEGORY_NAVIGATION) return true
        val extras = n.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val sub = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
        val combined = "$title $text $sub".lowercase(Locale.US)
        if (combined.contains("offline") || combined.contains("downloading") || combined.contains("timeline")) return false
        return title.isNotBlank() || text.isNotBlank() || n.getLargeIcon() != null
    }

    private fun parseNavNotification(context: Context, sbn: StatusBarNotification): LiveNavTurnState? {
        if (!isLikelyActiveNav(sbn)) return null
        val n = sbn.notification
        val extras = n.extras

        val rawLines = mutableListOf<String>()
        listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT
        ).forEach { key ->
            val v = extras?.getCharSequence(key)?.toString()?.trim().orEmpty()
            if (v.isNotEmpty() && v !in rawLines) rawLines.add(v)
        }

        var iconBmp: Bitmap? = null
        try {
            val largeDrawable = n.getLargeIcon()?.loadDrawable(context)
            if (largeDrawable != null) {
                iconBmp = drawableToSmallBitmap(largeDrawable, 88)
            }
        } catch (_: Throwable) { }

        if (rawLines.isEmpty() || iconBmp == null) {
            try {
                @Suppress("DEPRECATION")
                val rv = n.bigContentView ?: n.contentView
                if (rv != null) {
                    val container = FrameLayout(context)
                    val inflated = rv.apply(context, container)
                    val rvTexts = mutableListOf<String>()
                    val rvImages = mutableListOf<Drawable>()
                    collectViews(inflated, rvTexts, rvImages)
                    rvTexts.forEach { t ->
                        val clean = t.trim()
                        if (clean.isNotEmpty() && clean !in rawLines && !clean.equals("EXIT", true) && !clean.equals("إنهاء", true)) {
                            rawLines.add(clean)
                        }
                    }
                    if (iconBmp == null && rvImages.isNotEmpty()) {
                        iconBmp = drawableToSmallBitmap(rvImages.first(), 88)
                    }
                }
            } catch (_: Throwable) { }
        }

        if (rawLines.isEmpty()) return null

        val distanceRegex = Regex("""(\d+([.,]\d+)?\s*(m|km|ft|mi|م|كم|متر)\b)""", RegexOption.IGNORE_CASE)
        val etaRegex = Regex("""(\d+\s*(min|hr|h|د|دقيقة|ساعة|س)\b|ETA|الوصول)""", RegexOption.IGNORE_CASE)

        var distance = ""
        var eta = ""
        var instruction = ""

        for (line in rawLines) {
            when {
                distance.isEmpty() && distanceRegex.containsMatchIn(line) && line.length <= 28 -> distance = line
                eta.isEmpty() && etaRegex.containsMatchIn(line) -> eta = line
                instruction.isEmpty() -> instruction = line
                eta.isEmpty() -> eta = line
            }
        }

        if (distance.isEmpty() && rawLines.isNotEmpty()) {
            val m = distanceRegex.find(rawLines.first())
            if (m != null) {
                distance = m.value
                if (instruction.isEmpty()) instruction = rawLines.first().replace(m.value, "").trim(' ', '·', '-', '–')
            }
        }
        if (instruction.isEmpty()) {
            instruction = rawLines.firstOrNull { it != distance && it != eta } ?: rawLines.first()
        }

        return LiveNavTurnState(
            active = true,
            packageName = sbn.packageName,
            distanceText = distance,
            instructionText = instruction,
            etaText = eta,
            maneuverIcon = iconBmp,
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun collectViews(v: View, texts: MutableList<String>, images: MutableList<Drawable>) {
        when (v) {
            is TextView -> {
                val t = v.text?.toString()?.trim().orEmpty()
                if (t.isNotEmpty()) texts.add(t)
            }
            is ImageView -> {
                val d = v.drawable
                if (d != null && d.intrinsicWidth >= 24 && d.intrinsicHeight >= 24) images.add(d)
            }
            is ViewGroup -> {
                for (i in 0 until v.childCount) collectViews(v.getChildAt(i), texts, images)
            }
        }
    }

    private fun drawableToSmallBitmap(d: Drawable, maxSize: Int): Bitmap {
        if (d is BitmapDrawable && d.bitmap != null) {
            val b = d.bitmap
            return if (b.width > maxSize || b.height > maxSize) Bitmap.createScaledBitmap(b, maxSize, maxSize, true) else b
        }
        val w = d.intrinsicWidth.coerceIn(32, maxSize)
        val h = d.intrinsicHeight.coerceIn(32, maxSize)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        d.setBounds(0, 0, w, h)
        d.draw(canvas)
        return bmp
    }
}
