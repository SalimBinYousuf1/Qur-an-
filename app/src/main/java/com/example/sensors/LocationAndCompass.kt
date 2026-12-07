package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class CompassReading(
    val azimuthDegrees: Float,
    val needsCalibration: Boolean,
    val hasSensor: Boolean,
    val accuracyLevel: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
    val isUprightTilt: Boolean = false
)

object CompassMath {
    fun normalizeDegrees(deg: Float): Float {
        if (deg.isNaN() || deg.isInfinite()) return 0f
        return ((deg % 360f) + 360f) % 360f
    }

    fun shortestAngleDiff(fromDeg: Float, toDeg: Float): Float {
        var diff = normalizeDegrees(toDeg) - normalizeDegrees(fromDeg)
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return diff
    }

    fun circularSmoothAngle(prevDeg: Float?, rawDeg: Float, alpha: Float): Float {
        val rawNorm = normalizeDegrees(rawDeg)
        if (prevDeg == null) return rawNorm
        val a = alpha.coerceIn(0.01f, 1f)
        val prevRad = Math.toRadians(normalizeDegrees(prevDeg).toDouble())
        val rawRad = Math.toRadians(rawNorm.toDouble())
        val x = (1.0 - a) * cos(prevRad) + a * cos(rawRad)
        val y = (1.0 - a) * sin(prevRad) + a * sin(rawRad)
        if (abs(x) < 1e-6 && abs(y) < 1e-6) return rawNorm
        return normalizeDegrees(Math.toDegrees(atan2(y, x)).toFloat())
    }

    /**
     * Velocity-adaptive circular filter: tight damping when stationary to eliminate micro-jitter,
     * high responsiveness when rotating so the dial tracks hardware motion in real time.
     */
    fun adaptiveSmoothAngle(prevDeg: Float?, rawDeg: Float, baseAlpha: Float = 0.16f): Float {
        val rawNorm = normalizeDegrees(rawDeg)
        if (prevDeg == null) return rawNorm
        val delta = abs(shortestAngleDiff(prevDeg, rawNorm))
        val adaptiveAlpha = when {
            delta >= 20f -> 0.65f
            delta >= 8f -> 0.44f
            delta >= 2.5f -> 0.28f
            delta >= 0.8f -> baseAlpha.coerceIn(0.14f, 0.26f)
            else -> (baseAlpha * 0.75f).coerceIn(0.10f, 0.18f)
        }
        return circularSmoothAngle(prevDeg, rawNorm, adaptiveAlpha)
    }

    fun unwrapRotation(prevUnwrappedDeg: Float, targetNormalizedDeg: Float): Float {
        val diff = shortestAngleDiff(prevUnwrappedDeg, targetNormalizedDeg)
        return prevUnwrappedDeg + diff
    }

    private val CARDINAL_16 = arrayOf(
        "N", "NNE", "NE", "ENE",
        "E", "ESE", "SE", "SSE",
        "S", "SSW", "SW", "WSW",
        "W", "WNW", "NW", "NNW"
    )

    fun cardinal16(deg: Float): String {
        val norm = normalizeDegrees(deg)
        val idx = (((norm + 11.25f) / 22.5f).toInt()) % 16
        return CARDINAL_16[idx]
    }
}

class CompassSensor(private val context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val declinationRef = AtomicReference(0f)

    fun updateLocation(latitude: Double, longitude: Double) {
        val decl = runCatching {
            GeomagneticField(
                latitude.toFloat(),
                longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
        if (!decl.isNaN() && !decl.isInfinite()) {
            declinationRef.set(decl)
        }
    }

    fun hasCompassSensor(): Boolean {
        val sm = sensorManager ?: return false
        return runCatching {
            sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
                sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) != null ||
                (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                    sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun currentDisplayRotation(): Int {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
            } else {
                val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
            }
        }.getOrDefault(Surface.ROTATION_0)
    }

    private fun computeTiltAndRotationAzimuth(
        rawMatrix: FloatArray,
        remappedMatrix: FloatArray,
        orientation: FloatArray,
        wasUpright: Boolean
    ): Pair<Float, Boolean>? {
        // Hysteresis prevents mode chatter around ~60 deg pitch
        val zUp = rawMatrix[8]
        val isUpright = if (wasUpright) zUp < 0.56f else zUp < 0.42f
        val displayRot = currentDisplayRotation()

        val (axisX, axisY) = if (isUpright) {
            when (displayRot) {
                Surface.ROTATION_90 -> SensorManager.AXIS_MINUS_Z to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Z
                Surface.ROTATION_270 -> SensorManager.AXIS_Z to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_MINUS_Z
            }
        } else {
            when (displayRot) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
        }

        val ok = SensorManager.remapCoordinateSystem(rawMatrix, axisX, axisY, remappedMatrix)
        val target = if (ok) remappedMatrix else rawMatrix
        SensorManager.getOrientation(target, orientation)
        val magneticDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
        if (magneticDeg.isNaN() || magneticDeg.isInfinite()) return null
        val trueDeg = CompassMath.normalizeDegrees(magneticDeg + declinationRef.get())
        return trueDeg to isUpright
    }

    fun observeHeading(): Flow<CompassReading> = callbackFlow {
        val sm = sensorManager
        val rotationSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val geomagRotSensor = sm?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val hasFallbackPair = accelSensor != null && magSensor != null
        if (sm == null || (rotationSensor == null && geomagRotSensor == null && !hasFallbackPair)) {
            trySend(CompassReading(0f, needsCalibration = false, hasSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        var smoothedAzimuth: Float? = null
        var lastEmittedAzimuth: Float? = null
        var lastEmittedCalib = false
        var lastEmittedAcc = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var accuracyLevel = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var needsCalib = false
        var isUprightTilt = false
        var primaryEventsReceived = false
        var usingFallbackPair = false

        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val rotVecCopy = FloatArray(4)
        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        fun updateSmoothed(rawTrueDeg: Float, upright: Boolean, baseAlpha: Float) {
            if (rawTrueDeg.isNaN() || rawTrueDeg.isInfinite()) return
            isUprightTilt = upright
            val next = CompassMath.adaptiveSmoothAngle(smoothedAzimuth, rawTrueDeg, baseAlpha)
            smoothedAzimuth = next
            val last = lastEmittedAzimuth
            val angleChanged = last == null || abs(CompassMath.shortestAngleDiff(last, next)) >= 0.15f
            val statusChanged = needsCalib != lastEmittedCalib || accuracyLevel != lastEmittedAcc
            if (angleChanged || statusChanged) {
                lastEmittedAzimuth = next
                lastEmittedCalib = needsCalib
                lastEmittedAcc = accuracyLevel
                trySend(
                    CompassReading(
                        azimuthDegrees = next,
                        needsCalibration = needsCalib,
                        hasSensor = true,
                        accuracyLevel = accuracyLevel,
                        isUprightTilt = upright
                    )
                )
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        primaryEventsReceived = true
                        val len = event.values.size.coerceAtMost(4)
                        if (len < 3) return
                        for (i in 0 until len) rotVecCopy[i] = event.values[i]
                        val slice = if (len == 4) rotVecCopy else event.values.copyOf(len)
                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, slice)
                        }.onSuccess {
                            computeTiltAndRotationAzimuth(
                                rotationMatrix,
                                remappedMatrix,
                                orientation,
                                isUprightTilt
                            )?.let { (deg, upright) ->
                                val baseAlpha = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) 0.18f else 0.14f
                                updateSmoothed(deg, upright, baseAlpha)
                            }
                        }
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size < 3) return
                        if (!hasAccel) {
                            System.arraycopy(event.values, 0, accelReading, 0, 3)
                            hasAccel = true
                        } else {
                            val a = 0.16f
                            for (i in 0..2) accelReading[i] += a * (event.values[i] - accelReading[i])
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size < 3) return
                        if (!hasMag) {
                            System.arraycopy(event.values, 0, magReading, 0, 3)
                            hasMag = true
                        } else {
                            val a = 0.16f
                            for (i in 0..2) magReading[i] += a * (event.values[i] - magReading[i])
                        }
                    }
                }
                if ((usingFallbackPair || (rotationSensor == null && geomagRotSensor == null)) && hasAccel && hasMag) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        computeTiltAndRotationAzimuth(
                            rotationMatrix,
                            remappedMatrix,
                            orientation,
                            isUprightTilt
                        )?.let { (deg, upright) ->
                            updateSmoothed(deg, upright, baseAlpha = 0.14f)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD ||
                    sensor.type == Sensor.TYPE_ROTATION_VECTOR ||
                    sensor.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR
                ) {
                    accuracyLevel = accuracy
                    needsCalib = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                    lastEmittedAzimuth?.let { prevDeg ->
                        if (needsCalib != lastEmittedCalib || accuracyLevel != lastEmittedAcc) {
                            lastEmittedCalib = needsCalib
                            lastEmittedAcc = accuracyLevel
                            trySend(
                                CompassReading(
                                    azimuthDegrees = prevDeg,
                                    needsCalibration = needsCalib,
                                    hasSensor = true,
                                    accuracyLevel = accuracyLevel,
                                    isUprightTilt = isUprightTilt
                                )
                            )
                        }
                    }
                }
            }
        }

        val activePrimary = rotationSensor ?: geomagRotSensor
        val sampling60HzUs = 16_667 // ~60 Hz real-time updates
        runCatching {
            if (activePrimary != null) {
                val registered = sm.registerListener(listener, activePrimary, sampling60HzUs)
                if (!registered) {
                    sm.registerListener(listener, activePrimary, SensorManager.SENSOR_DELAY_GAME)
                }
                // Also listen to magnetometer accuracy changes if available so calibration UI stays accurate
                if (magSensor != null) {
                    sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
                }
            } else {
                usingFallbackPair = true
                accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
                magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
            }
        }

        // Watchdog: if rotation vector stalls on quirky OEM HALs, seamlessly activate accel+mag fusion
        val watchdogJob = if (activePrimary != null && hasFallbackPair) {
            launch {
                delay(1200L)
                if (!primaryEventsReceived) {
                    usingFallbackPair = true
                    runCatching {
                        accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
                        magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
                    }
                }
            }
        } else null

        awaitClose {
            watchdogJob?.cancel()
            runCatching { sm.unregisterListener(listener) }
        }
    }
}

data class DeviceCoordinates(
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String
)

class LocationSource(private val context: Context) {
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(): DeviceCoordinates? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse && !hasFine) return null

        return suspendCancellableCoroutine { cont ->
            try {
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (!cont.isActive) return@addOnSuccessListener
                        if (location != null) {
                            cont.resume(
                                DeviceCoordinates(
                                    latitude = location.latitude,
                                    longitude = location.longitude,
                                    timezoneId = TimeZone.getDefault().id
                                )
                            )
                        } else {
                            fusedClient.lastLocation
                                .addOnSuccessListener { last ->
                                    if (!cont.isActive) return@addOnSuccessListener
                                    if (last != null) {
                                        cont.resume(
                                            DeviceCoordinates(
                                                latitude = last.latitude,
                                                longitude = last.longitude,
                                                timezoneId = TimeZone.getDefault().id
                                            )
                                        )
                                    } else {
                                        cont.resume(null)
                                    }
                                }
                                .addOnFailureListener {
                                    if (cont.isActive) cont.resume(null)
                                }
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: SecurityException) {
                if (cont.isActive) cont.resume(null)
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }
}
