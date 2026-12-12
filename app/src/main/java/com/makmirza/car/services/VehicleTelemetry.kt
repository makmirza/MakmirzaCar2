package com.makmirza.car.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.view.Surface
import android.view.WindowManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.atan2
import kotlin.math.sqrt

data class TelemetrySnapshot(
    val speedKmh: Float = 0f,
    val maxSpeedKmh: Float = 0f,
    val tripKm: Float = 0f,
    val bearing: Float = -1f,
    val altitudeM: Double = Double.NaN,
    val lat: Double = Double.NaN,
    val lon: Double = Double.NaN,
    val hasGpsFix: Boolean = false,
    val pitchDeg: Float = 0f,
    val rollDeg: Float = 0f,
    val compassAzimuthDeg: Float = 0f,
    val hasCompassSensor: Boolean = false,
    val hasTiltSensor: Boolean = false
)

class VehicleTelemetry(private val context: Context) : LocationListener, SensorEventListener {
    private val speedFilter = SpeedSignalFilter()


    private val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private val _state = MutableStateFlow(TelemetrySnapshot())
    val state: StateFlow<TelemetrySnapshot> = _state

    private var lastTripLoc: Location? = null
    private var tripMeters = 0.0
    private var maxKmh = 0f
    private var speedLimit = 125
    private var lastAlertAt = 0L
    private var toneGen: ToneGenerator? = null
    private var smoothPitch = 0f
    private var smoothRoll = 0f
    private var smoothAzimuth = 0f
    private var azimuthInit = false

    private val rotMat = FloatArray(9)
    private val remapMat = FloatArray(9)
    private val orient = FloatArray(3)
    private val accelValues = FloatArray(3)
    private val magValues = FloatArray(3)
    private var hasAccel = false
    private var hasMag = false
    private var usingRotVec = false

    fun setSpeedLimit(limitKmh: Int) {
        speedLimit = limitKmh.coerceIn(60, 220)
    }

    fun start() {
        startGps()
        startSensors()
    }

    fun stop() {
        try { lm.removeUpdates(this) } catch (_: Throwable) { }
        try { sm.unregisterListener(this) } catch (_: Throwable) { }
        try { toneGen?.release() } catch (_: Throwable) { }
        toneGen = null
    }

    fun resetTrip() {
        tripMeters = 0.0
        maxKmh = 0f
        lastTripLoc = null
        _state.value = _state.value.copy(tripKm = 0f, maxSpeedKmh = 0f)
    }

    private fun startGps() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!granted) return
        try {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 500L, 0f, this)
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let { onLocationChanged(it) }
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 5000L, 10f, this)
                if (!_state.value.hasGpsFix) {
                    lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)?.let { onLocationChanged(it) }
                }
            }
        } catch (_: Throwable) { }
    }

    private fun startSensors() {
        val rotVec = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val grav = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val mag = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        usingRotVec = rotVec != null
        if (rotVec != null) {
            try { sm.registerListener(this, rotVec, SensorManager.SENSOR_DELAY_UI) } catch (_: Throwable) { }
        }
        val tiltSensor = grav ?: accel
        if (tiltSensor != null) {
            try { sm.registerListener(this, tiltSensor, SensorManager.SENSOR_DELAY_UI) } catch (_: Throwable) { }
        }
        if (!usingRotVec && mag != null) {
            if (accel != null && accel != tiltSensor) {
                try { sm.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI) } catch (_: Throwable) { }
            }
            try { sm.registerListener(this, mag, SensorManager.SENSOR_DELAY_UI) } catch (_: Throwable) { }
        }
    }

    override fun onLocationChanged(loc: Location) {
        val rawKmh = speedFilter.filterSpeedKmh(loc)
        val cleanKmh = if (rawKmh < 2f) 0f else rawKmh

        if (cleanKmh > maxKmh && cleanKmh < 300f) maxKmh = cleanKmh

        val prev = lastTripLoc
        if (prev == null) {
            lastTripLoc = loc
        } else {
            val step = prev.distanceTo(loc)
            if (step in 3f..500f) {
                tripMeters += step
                lastTripLoc = loc
            } else if (step >= 500f) {
                lastTripLoc = loc
            }
        }

        if (cleanKmh >= speedLimit) {
            val now = System.currentTimeMillis()
            if (now - lastAlertAt > 12_000L) {
                lastAlertAt = now
                playOverspeedChime()
            }
        }

        val cur = _state.value
        val newBearing = if (loc.hasBearing()) loc.bearing else cur.bearing
        val fallbackAzimuth = if (!cur.hasCompassSensor && newBearing >= 0f) newBearing else cur.compassAzimuthDeg

        _state.value = cur.copy(
            speedKmh = cleanKmh,
            maxSpeedKmh = maxKmh,
            tripKm = (tripMeters / 1000.0).toFloat(),
            bearing = newBearing,
            altitudeM = if (loc.hasAltitude()) loc.altitude else cur.altitudeM,
            lat = loc.latitude,
            lon = loc.longitude,
            hasGpsFix = true,
            compassAzimuthDeg = fallbackAzimuth
        )
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotMat, event.values)
                updateAzimuthFromMatrix(rotMat)
            }
            Sensor.TYPE_GRAVITY, Sensor.TYPE_ACCELEROMETER -> {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val magSq = x * x + y * y + z * z
                if (magSq > 1.0f) {
                    val rawRoll = Math.toDegrees(atan2(y.toDouble(), sqrt((x * x + z * z).toDouble()))).toFloat()
                    val rawPitch = Math.toDegrees(atan2(-x.toDouble(), sqrt((y * y + z * z).toDouble()))).toFloat()
                    smoothRoll += 0.12f * (rawRoll - smoothRoll)
                    smoothPitch += 0.12f * (rawPitch - smoothPitch)
                    _state.value = _state.value.copy(
                        pitchDeg = smoothPitch.coerceIn(-45f, 45f),
                        rollDeg = smoothRoll.coerceIn(-45f, 45f),
                        hasTiltSensor = true
                    )
                }
                if (!usingRotVec && event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    System.arraycopy(event.values, 0, accelValues, 0, 3)
                    hasAccel = true
                    if (hasMag && SensorManager.getRotationMatrix(rotMat, null, accelValues, magValues)) {
                        updateAzimuthFromMatrix(rotMat)
                    }
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, magValues, 0, 3)
                hasMag = true
                if (!usingRotVec && hasAccel && SensorManager.getRotationMatrix(rotMat, null, accelValues, magValues)) {
                    updateAzimuthFromMatrix(rotMat)
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun updateAzimuthFromMatrix(matrix: FloatArray) {
        val rot = try {
            if (Build.VERSION.SDK_INT >= 30) context.display?.rotation ?: Surface.ROTATION_0
            else wm.defaultDisplay.rotation
        } catch (_: Throwable) {
            Surface.ROTATION_0
        }

        val (axisX, axisY) = when (rot) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }

        val used = if (SensorManager.remapCoordinateSystem(matrix, axisX, axisY, remapMat)) remapMat else matrix
        SensorManager.getOrientation(used, orient)
        val rawDeg = ((Math.toDegrees(orient[0].toDouble()) + 360.0) % 360.0).toFloat()
        if (!azimuthInit) {
            smoothAzimuth = rawDeg
            azimuthInit = true
        } else {
            val diff = ((rawDeg - smoothAzimuth + 540f) % 360f) - 180f
            smoothAzimuth = ((smoothAzimuth + diff * 0.18f) % 360f + 360f) % 360f
        }
        _state.value = _state.value.copy(
            compassAzimuthDeg = smoothAzimuth,
            hasCompassSensor = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) { }
    @Deprecated("Deprecated in Android API")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) { }

    private fun playOverspeedChime() {
        try {
            val tg = toneGen ?: ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85).also { toneGen = it }
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        } catch (_: Throwable) { }
    }
}
