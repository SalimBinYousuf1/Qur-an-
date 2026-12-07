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
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.view.Display
import android.view.Surface
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class CompassReading(
    val azimuthDegrees: Float,
    val needsCalibration: Boolean,
    val hasSensor: Boolean,
    val accuracyLevel: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
    val isUprightTilt: Boolean = false,
    val magneticStrengthUt: Float = 0f,
    val hasMagneticInterference: Boolean = false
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
     * Velocity-adaptive circular low-pass filter: tight damping when stationary to eliminate
     * micro-jitter, fast response when turning so the dial tracks physical rotation smoothly.
     */
    fun adaptiveSmoothAngle(prevDeg: Float?, rawDeg: Float, baseAlpha: Float = 0.16f): Float {
        val rawNorm = normalizeDegrees(rawDeg)
        if (prevDeg == null) return rawNorm
        val delta = abs(shortestAngleDiff(prevDeg, rawNorm))
        val adaptiveAlpha = when {
            delta >= 22f -> 0.68f
            delta >= 9f -> 0.46f
            delta >= 2.5f -> 0.28f
            delta >= 0.8f -> baseAlpha.coerceIn(0.14f, 0.24f)
            else -> (baseAlpha * 0.70f).coerceIn(0.08f, 0.16f)
        }
        return circularSmoothAngle(prevDeg, rawNorm, adaptiveAlpha)
    }

    fun unwrapRotation(prevUnwrappedDeg: Float, targetNormalizedDeg: Float): Float {
        val diff = shortestAngleDiff(prevUnwrappedDeg, targetNormalizedDeg)
        return prevUnwrappedDeg + diff
    }

    /**
     * Computes tilt-compensated True-North azimuth (0 = North, 90 = East, 180 = South, 270 = West)
     * directly from Android's 3x3 device-to-world (East, North, Up) rotation matrix [rotationMatrix].
     * Smoothly blends screen-top (+Y_screen) and back-of-device (-Z_dev) vectors by their
     * vertical posture weights, eliminating coordinate-axis switching jumps and gimbal flips
     * across all holding angles (flat on table, 45° hand tilt, 90° vertical) and display rotations.
     */
    fun computeAzimuthDegrees(
        rotationMatrix: FloatArray,
        displayRotation: Int = Surface.ROTATION_0,
        declinationDeg: Float = 0f
    ): Pair<Float, Boolean>? {
        if (rotationMatrix.size < 9) return null
        val rx: Float
        val ry: Float
        val tx: Float
        val ty: Float
        when (displayRotation) {
            Surface.ROTATION_90 -> {
                rx = 0f; ry = -1f
                tx = 1f; ty = 0f
            }
            Surface.ROTATION_180 -> {
                rx = -1f; ry = 0f
                tx = 0f; ty = -1f
            }
            Surface.ROTATION_270 -> {
                rx = 0f; ry = 1f
                tx = -1f; ty = 0f
            }
            else -> {
                rx = 1f; ry = 0f
                tx = 0f; ty = 1f
            }
        }

        val topE = rotationMatrix[0] * tx + rotationMatrix[1] * ty
        val topN = rotationMatrix[3] * tx + rotationMatrix[4] * ty
        val topU = rotationMatrix[6] * tx + rotationMatrix[7] * ty

        val backE = -rotationMatrix[2]
        val backN = -rotationMatrix[5]
        val screenUpZ = rotationMatrix[8]

        val wtTop = screenUpZ.coerceAtLeast(0f)
        val wtBack = topU.coerceAtLeast(0f)
        var fx = wtTop * topE + wtBack * backE
        var fy = wtTop * topN + wtBack * backN

        if (hypot(fx.toDouble(), fy.toDouble()) < 1e-4) {
            val rightE = rotationMatrix[0] * rx + rotationMatrix[1] * ry
            val rightN = rotationMatrix[3] * rx + rotationMatrix[4] * ry
            fx = -rightN
            fy = rightE
        }
        if (hypot(fx.toDouble(), fy.toDouble()) < 1e-4) return null

        val magneticDeg = Math.toDegrees(atan2(fx.toDouble(), fy.toDouble())).toFloat()
        if (magneticDeg.isNaN() || magneticDeg.isInfinite()) return null
        val trueDeg = normalizeDegrees(magneticDeg + declinationDeg)
        val isUpright = screenUpZ < 0.45f
        return trueDeg to isUpright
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

    fun getDeclinationDegrees(): Float = declinationRef.get()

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
        var lastEmittedInterference = false
        var lastEmittedAcc = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        var accuracyLevel = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var needsCalib = false
        var hasInterference = false
        var magneticStrengthUt = 0f
        var isUprightTilt = false

        var primaryEventsReceived = false
        var forceGeomagneticFallback = (rotationSensor == null && geomagRotSensor == null)
        var lastGeomagAzimuth: Float? = null
        var divergenceStartMs = 0L

        val rotMatrix = FloatArray(9)
        val geomagMatrix = FloatArray(9)
        val rotVecCopy = FloatArray(5)
        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        fun emitIfChanged(nextDeg: Float, upright: Boolean) {
            val last = lastEmittedAzimuth
            val angleChanged = last == null || abs(CompassMath.shortestAngleDiff(last, nextDeg)) >= 0.12f
            val statusChanged = needsCalib != lastEmittedCalib ||
                hasInterference != lastEmittedInterference ||
                accuracyLevel != lastEmittedAcc
            if (angleChanged || statusChanged) {
                lastEmittedAzimuth = nextDeg
                lastEmittedCalib = needsCalib
                lastEmittedInterference = hasInterference
                lastEmittedAcc = accuracyLevel
                trySend(
                    CompassReading(
                        azimuthDegrees = nextDeg,
                        needsCalibration = needsCalib,
                        hasSensor = true,
                        accuracyLevel = accuracyLevel,
                        isUprightTilt = upright,
                        magneticStrengthUt = magneticStrengthUt,
                        hasMagneticInterference = hasInterference
                    )
                )
            }
        }

        fun updateSmoothed(rawTrueDeg: Float, upright: Boolean, baseAlpha: Float) {
            if (rawTrueDeg.isNaN() || rawTrueDeg.isInfinite()) return
            isUprightTilt = upright
            val next = CompassMath.adaptiveSmoothAngle(smoothedAzimuth, rawTrueDeg, baseAlpha)
            smoothedAzimuth = next
            emitIfChanged(next, upright)
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val displayRot = currentDisplayRotation()
                val decl = declinationRef.get()
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        primaryEventsReceived = true
                        val len = event.values.size.coerceAtMost(5)
                        if (len < 3) return
                        for (i in 0 until len) rotVecCopy[i] = event.values[i]
                        val slice = if (len >= 4) rotVecCopy.copyOf(len) else event.values.copyOf(len)

                        // Check heading accuracy estimate if provided by HAL (values[4] in radians)
                        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR && len == 5) {
                            val estErrRad = event.values[4]
                            if (estErrRad > 0.65f) {
                                needsCalib = true
                            }
                        }

                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, slice)
                        }.onSuccess {
                            CompassMath.computeAzimuthDegrees(rotMatrix, displayRot, decl)?.let { (deg, upright) ->
                                val geomag = lastGeomagAzimuth
                                val magClean = !hasInterference &&
                                    accuracyLevel >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
                                if (geomag != null && magClean && event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                                    val divergence = abs(CompassMath.shortestAngleDiff(deg, geomag))
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    if (divergence > 28f) {
                                        if (divergenceStartMs == 0L) divergenceStartMs = now
                                        if (now - divergenceStartMs > 1400L) {
                                            // Rotation vector gyro bias diverged from true Earth magnetic north
                                            forceGeomagneticFallback = true
                                        }
                                    } else {
                                        divergenceStartMs = 0L
                                        if (divergence < 12f) {
                                            forceGeomagneticFallback = false
                                        }
                                    }
                                }
                                if (!forceGeomagneticFallback) {
                                    val baseAlpha = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) 0.18f else 0.14f
                                    updateSmoothed(deg, upright, baseAlpha)
                                }
                            }
                        }
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size < 3) return
                        if (!hasAccel) {
                            System.arraycopy(event.values, 0, accelReading, 0, 3)
                            hasAccel = true
                        } else {
                            val a = 0.15f
                            for (i in 0..2) accelReading[i] += a * (event.values[i] - accelReading[i])
                        }
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size < 3) return
                        val rawStrength = sqrt(
                            event.values[0] * event.values[0] +
                                event.values[1] * event.values[1] +
                                event.values[2] * event.values[2]
                        )
                        magneticStrengthUt = rawStrength
                        hasInterference = rawStrength > 0.1f && (rawStrength < 18f || rawStrength > 82f)
                        if (!hasMag) {
                            System.arraycopy(event.values, 0, magReading, 0, 3)
                            hasMag = true
                        } else {
                            val a = 0.15f
                            for (i in 0..2) magReading[i] += a * (event.values[i] - magReading[i])
                        }
                    }
                }

                if ((event.sensor.type == Sensor.TYPE_ACCELEROMETER || event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) &&
                    hasAccel && hasMag
                ) {
                    if (SensorManager.getRotationMatrix(geomagMatrix, null, accelReading, magReading)) {
                        CompassMath.computeAzimuthDegrees(geomagMatrix, displayRot, decl)?.let { (deg, upright) ->
                            lastGeomagAzimuth = CompassMath.adaptiveSmoothAngle(lastGeomagAzimuth, deg, baseAlpha = 0.14f)
                            if (forceGeomagneticFallback) {
                                updateSmoothed(deg, upright, baseAlpha = 0.14f)
                            }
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
                        emitIfChanged(prevDeg, isUprightTilt)
                    }
                }
            }
        }

        val activePrimary = rotationSensor ?: geomagRotSensor
        val sampling60HzUs = 16_667
        runCatching {
            if (activePrimary != null) {
                val registered = sm.registerListener(listener, activePrimary, sampling60HzUs)
                if (!registered) {
                    sm.registerListener(listener, activePrimary, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            if (hasFallbackPair) {
                // Keep accel+mag active so we monitor magnetic field strength, calibration accuracy,
                // and cross-verify against unreferenced/stalled rotation-vector HALs.
                val fallbackRate = if (activePrimary == null) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI
                accelSensor?.let { sm.registerListener(listener, it, fallbackRate) }
                magSensor?.let { sm.registerListener(listener, it, fallbackRate) }
            }
        }

        val watchdogJob = if (activePrimary != null && hasFallbackPair) {
            launch {
                delay(1200L)
                if (!primaryEventsReceived) {
                    forceGeomagneticFallback = true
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

        val liveLocation = withTimeoutOrNull(6000L) {
            fetchFusedCurrentLocation(hasFine)
        }
        if (liveLocation != null) {
            return DeviceCoordinates(
                latitude = liveLocation.latitude,
                longitude = liveLocation.longitude,
                timezoneId = TimeZone.getDefault().id
            )
        }

        val fusedLast = withTimeoutOrNull(2500L) {
            fetchFusedLastLocation()
        }
        if (fusedLast != null) {
            return DeviceCoordinates(
                latitude = fusedLast.latitude,
                longitude = fusedLast.longitude,
                timezoneId = TimeZone.getDefault().id
            )
        }

        val offlineFallback = getOfflineLastKnownLocation(hasFine)
        return offlineFallback?.let {
            DeviceCoordinates(
                latitude = it.latitude,
                longitude = it.longitude,
                timezoneId = TimeZone.getDefault().id
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedCurrentLocation(hasFine: Boolean): Location? =
        suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            try {
                val priority = if (hasFine) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                fusedClient.getCurrentLocation(priority, cts.token)
                    .addOnSuccessListener { location ->
                        if (cont.isActive) cont.resume(location)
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

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLastLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            try {
                fusedClient.lastLocation
                    .addOnSuccessListener { location ->
                        if (cont.isActive) cont.resume(location)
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

    @SuppressLint("MissingPermission")
    private fun getOfflineLastKnownLocation(hasFine: Boolean): Location? {
        return runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
            val providers = buildList {
                if (hasFine) add(LocationManager.GPS_PROVIDER)
                add(LocationManager.NETWORK_PROVIDER)
                if (hasFine) add(LocationManager.PASSIVE_PROVIDER)
            }
            var best: Location? = null
            for (provider in providers) {
                val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull() ?: continue
                if (best == null || loc.time > best.time) {
                    best = loc
                }
            }
            best
        }.getOrNull()
    }
}
