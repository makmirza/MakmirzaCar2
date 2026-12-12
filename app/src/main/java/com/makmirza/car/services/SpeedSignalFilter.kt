package com.makmirza.car.services

import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SpeedSignalStatus(
    val accuracyM: Float = -1f,
    val isCoasting: Boolean = false,
    val hasFix: Boolean = false
)

class SpeedSignalFilter {

    private var lastValidSpeedKmh: Float = 0f
    private var lastGoodFixMs: Long = 0L
    private var lastGpsLoc: Location? = null
    private var zeroHoldStartMs: Long = 0L

    fun filterSpeedKmh(loc: Location): Float {
        val nowMs = SystemClock.elapsedRealtime()
        val provider = loc.provider.orEmpty()
        val isGpsLike = provider.equals(LocationManager.GPS_PROVIDER, ignoreCase = true) ||
            provider.equals("fused", ignoreCase = true) ||
            provider.isBlank()
        val acc = if (loc.hasAccuracy()) loc.accuracy else 99f

        // 1. Ignore network/cell fixes that lack real speed when GPS was recently active
        if (!isGpsLike && !loc.hasSpeed() && lastGoodFixMs > 0L && (nowMs - lastGoodFixMs) < 8_000L) {
            publish(acc, isCoasting = lastValidSpeedKmh >= 5f, hasFix = true)
            return lastValidSpeedKmh
        }

        // 2. Ignore noisy low-accuracy spikes while cruising
        if (acc > 38f && lastGoodFixMs > 0L && (nowMs - lastGoodFixMs) < 8_000L) {
            publish(acc, isCoasting = lastValidSpeedKmh >= 5f, hasFix = true)
            return lastValidSpeedKmh
        }

        val dtSec = if (lastGoodFixMs > 0L) ((nowMs - lastGoodFixMs) / 1000f).coerceAtLeast(0.1f) else 1f

        // 3. Extract speed safely (never treat missing hasSpeed() as 0 km/h while moving)
        val rawKmh: Float = when {
            loc.hasSpeed() && loc.speed >= 0f -> loc.speed * 3.6f
            lastGpsLoc != null && dtSec in 0.4f..4.5f && acc <= 22f -> {
                val distM = lastGpsLoc!!.distanceTo(loc)
                val est = (distM / dtSec) * 3.6f
                if (est > 240f) lastValidSpeedKmh else est
            }
            lastGoodFixMs > 0L && (nowMs - lastGoodFixMs) < 4_000L -> {
                publish(acc, isCoasting = lastValidSpeedKmh >= 5f, hasFix = true)
                return lastValidSpeedKmh
            }
            else -> 0f
        }

        // 4. Zero-Hold Hysteresis: prevent sudden 100 -> 0 -> 100 drops during 1-3.5s signal dips
        if (lastValidSpeedKmh >= 15f && rawKmh < 3.0f) {
            if (zeroHoldStartMs == 0L) {
                zeroHoldStartMs = nowMs
            }
            val heldMs = nowMs - zeroHoldStartMs
            if (heldMs < 3_500L) {
                publish(acc, isCoasting = true, hasFix = true)
                return lastValidSpeedKmh
            } else {
                // Confirmed full stop
                zeroHoldStartMs = 0L
                lastValidSpeedKmh = 0f
                lastGoodFixMs = nowMs
                lastGpsLoc = loc
                publish(acc, isCoasting = false, hasFix = true)
                return 0f
            }
        }

        zeroHoldStartMs = 0L

        // 5. Deadband at standstill + physical acceleration spike guard + responsive EMA smoothing
        val cleaned = if (rawKmh < 2.2f) {
            0f
        } else {
            val guarded = if (lastValidSpeedKmh > 0f && dtSec < 1.5f && (rawKmh - lastValidSpeedKmh) > 45f) {
                lastValidSpeedKmh + 25f
            } else {
                rawKmh
            }
            if (lastValidSpeedKmh <= 1.0f) {
                guarded
            } else {
                (guarded * 0.74f) + (lastValidSpeedKmh * 0.26f)
            }
        }

        lastValidSpeedKmh = cleaned.coerceIn(0f, 280f)
        lastGoodFixMs = nowMs
        lastGpsLoc = loc
        publish(acc, isCoasting = false, hasFix = true)
        return lastValidSpeedKmh
    }

    fun reset() {
        lastValidSpeedKmh = 0f
        lastGoodFixMs = 0L
        lastGpsLoc = null
        zeroHoldStartMs = 0L
        _signalState.value = SpeedSignalStatus()
    }

    private fun publish(acc: Float, isCoasting: Boolean, hasFix: Boolean) {
        val roundedAcc = if (acc in 0f..500f) acc.toInt().toFloat() else -1f
        val cur = _signalState.value
        if (cur.hasFix == hasFix && cur.isCoasting == isCoasting && kotlin.math.abs(cur.accuracyM - roundedAcc) < 2f) {
            return
        }
        _signalState.value = SpeedSignalStatus(
            accuracyM = roundedAcc,
            isCoasting = isCoasting,
            hasFix = hasFix
        )
    }

    companion object {
        private val _signalState = MutableStateFlow(SpeedSignalStatus())
        val signalState: StateFlow<SpeedSignalStatus> = _signalState.asStateFlow()
    }
}
