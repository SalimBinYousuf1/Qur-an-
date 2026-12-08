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
     * Uses pure screen-top horizontal projection up to ~72.5° tilt (immune to wrist roll across -89°..+89°)
     * and smoothly crossfades to camera/back-of-device only in the near-vertical viewfinder band.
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
        val backE = -rotationMatrix[2]
        val backN = -rotationMatrix[5]
        val screenUpZ = rotationMatrix[8]

        val topHoriz = hypot(topE.toDouble(), topN.toDouble()).toFloat()
        val backHoriz = hypot(backE.toDouble(), backN.toDouble()).toFloat()

        var fx: Float
        var fy: Float
        if (topHoriz >= 0.30f || backHoriz <= 1e-4f) {
            // Flat through ~72.5° tilt: pure screen-top projection is invariant to wrist roll
            fx = topE
            fy = topN
        } else if (topHoriz <= 0.15f) {
            // Near-vertical viewfinder (>81° tilt): back-of-device vector avoids top-axis gimbal flip
            fx = backE
            fy = backN
        } else {
            // Smoothstep transition over [0.15f, 0.30f] between top-unit and back-unit vectors
            val rawT = ((0.30f - topHoriz) / 0.15f).coerceIn(0f, 1f)
            val wBack = rawT * rawT * (3f - 2f * rawT)
            val wTop = 1f - wBack
            val topUnitE = topE / topHoriz
            val topUnitN = topN / topHoriz
            val backUnitE = backE / backHoriz
            val backUnitN = backN / backHoriz
            fx = wTop * topUnitE + wBack * backUnitE
            fy = wTop * topUnitN + wBack * backUnitN
        }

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
        val isUpright = screenUpZ < 0.35f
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
                ((sm.getDefaultSensor(Sensor.TYPE_GRAVITY) != null ||
                    sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null) &&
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
        val gravitySensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
        val accelSensor = if (gravitySensor == null) sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) else null
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val activePrimary = rotationSensor ?: geomagRotSensor
        val tiltSensor = gravitySensor ?: accelSensor
        val hasFallbackPair = tiltSensor != null && magSensor != null
        if (sm == null || (activePrimary == null && !hasFallbackPair)) {
            trySend(CompassReading(0f, needsCalibration = false, hasSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        var smoothedAzimuth: Float? = null
        var lastEmittedAzimuth: Float? = null
        var lastEmittedCalib = false
        var lastEmittedInterference = false
        var lastEmittedAcc = SensorManager.SENSOR_STATUS_ACCURACY_HIGH

        var rotAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var magAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_HIGH
        var rotVecErrTooHigh = false
        var hasInterference = false
        var magneticStrengthUt = 0f
        var isUprightTilt = false

        var primaryEventsReceived = false
        var preferGeomagneticFallback = (activePrimary == null)

        // Stationary verification state to detect stuck/unreferenced HAL gyros without turning lag
        var stationaryAnchorDeg: Float? = null
        var stationarySinceMs = 0L
        var divergenceSinceMs = 0L

        val rotMatrix = FloatArray(9)
        val geomagMatrix = FloatArray(9)
        val rotVecCopy = FloatArray(5)
        val tiltReading = FloatArray(3)
        val smoothedMagReading = FloatArray(3)
        val rawMagReading = FloatArray(3)
        var hasTilt = false
        var hasMag = false

        fun effectiveAccuracy(): Int = if (magSensor != null) minOf(rotAccuracy, magAccuracy) else rotAccuracy

        fun computeNeedsCalibration(): Boolean {
            val rotLow = activePrimary != null && rotAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            val magLow = magSensor != null && magAccuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            return rotLow || magLow || rotVecErrTooHigh
        }

        fun emitIfChanged(nextDeg: Float, upright: Boolean) {
            val calib = computeNeedsCalibration()
            val effAcc = effectiveAccuracy()
            val last = lastEmittedAzimuth
            val angleChanged = last == null || abs(CompassMath.shortestAngleDiff(last, nextDeg)) >= 0.12f
            val statusChanged = calib != lastEmittedCalib ||
                hasInterference != lastEmittedInterference ||
                effAcc != lastEmittedAcc
            if (angleChanged || statusChanged) {
                lastEmittedAzimuth = nextDeg
                lastEmittedCalib = calib
                lastEmittedInterference = hasInterference
                lastEmittedAcc = effAcc
                trySend(
                    CompassReading(
                        azimuthDegrees = nextDeg,
                        needsCalibration = calib,
                        hasSensor = true,
                        accuracyLevel = effAcc,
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

                        if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR && len == 5) {
                            val estErrRad = event.values[4]
                            rotVecErrTooHigh = !estErrRad.isNaN() && estErrRad > 0.55f
                        }

                        runCatching {
                            SensorManager.getRotationMatrixFromVector(rotMatrix, slice)
                        }.onSuccess {
                            CompassMath.computeAzimuthDegrees(rotMatrix, displayRot, decl)?.let { (deg, upright) ->
                                // Cross-check TYPE_ROTATION_VECTOR against unsmoothed Gravity+Mag ONLY when phone is stationary >= 1.8s
                                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR && hasTilt && hasMag) {
                                    val now = android.os.SystemClock.elapsedRealtime()
                                    val anchor = stationaryAnchorDeg
                                    if (anchor == null || abs(CompassMath.shortestAngleDiff(anchor, deg)) >= 2.2f) {
                                        stationaryAnchorDeg = deg
                                        stationarySinceMs = now
                                        divergenceSinceMs = 0L
                                    } else if (now - stationarySinceMs >= 1800L &&
                                        !hasInterference &&
                                        magAccuracy >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM
                                    ) {
                                        if (SensorManager.getRotationMatrix(geomagMatrix, null, tiltReading, rawMagReading)) {
                                            val instantGeomag = CompassMath.computeAzimuthDegrees(geomagMatrix, displayRot, decl)?.first
                                            if (instantGeomag != null) {
                                                val divergence = abs(CompassMath.shortestAngleDiff(deg, instantGeomag))
                                                if (divergence > 25f) {
                                                    if (divergenceSinceMs == 0L) divergenceSinceMs = now
                                                    if (now - divergenceSinceMs >= 1200L) {
                                                        preferGeomagneticFallback = true
                                                    }
                                                } else if (divergence < 12f) {
                                                    divergenceSinceMs = 0L
                                                    preferGeomagneticFallback = false
                                                } else {
                                                    divergenceSinceMs = 0L
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!preferGeomagneticFallback) {
                                    val baseAlpha = if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) 0.20f else 0.14f
                                    updateSmoothed(deg, upright, baseAlpha)
                                }
                            }
                        }
                    }

                    Sensor.TYPE_GRAVITY -> {
                        if (event.values.size < 3) return
                        System.arraycopy(event.values, 0, tiltReading, 0, 3)
                        hasTilt = true
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        if (event.values.size < 3) return
                        if (!hasTilt) {
                            System.arraycopy(event.values, 0, tiltReading, 0, 3)
                            hasTilt = true
                        } else {
                            val a = 0.14f
                            for (i in 0..2) tiltReading[i] += a * (event.values[i] - tiltReading[i])
                        }
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (event.values.size < 3) return
                        System.arraycopy(event.values, 0, rawMagReading, 0, 3)
                        val rawStrength = sqrt(
                            rawMagReading[0] * rawMagReading[0] +
                                rawMagReading[1] * rawMagReading[1] +
                                rawMagReading[2] * rawMagReading[2]
                        )
                        magneticStrengthUt = rawStrength
                        // Normal Earth field strength ranges globally between ~22 µT and ~67 µT
                        hasInterference = rawStrength > 0.1f && (rawStrength < 18f || rawStrength > 78f)
                        if (!hasMag) {
                            System.arraycopy(rawMagReading, 0, smoothedMagReading, 0, 3)
                            hasMag = true
                        } else {
                            val a = 0.16f
                            for (i in 0..2) smoothedMagReading[i] += a * (rawMagReading[i] - smoothedMagReading[i])
                        }
                    }
                }

                if (preferGeomagneticFallback &&
                    (event.sensor.type == Sensor.TYPE_GRAVITY ||
                        event.sensor.type == Sensor.TYPE_ACCELEROMETER ||
                        event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) &&
                    hasTilt && hasMag
                ) {
                    if (SensorManager.getRotationMatrix(geomagMatrix, null, tiltReading, smoothedMagReading)) {
                        CompassMath.computeAzimuthDegrees(geomagMatrix, displayRot, decl)?.let { (deg, upright) ->
                            updateSmoothed(deg, upright, baseAlpha = 0.14f)
                        }
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                var changed = false
                when (sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        if (rotAccuracy != accuracy) {
                            rotAccuracy = accuracy
                            changed = true
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (magAccuracy != accuracy) {
                            magAccuracy = accuracy
                            changed = true
                        }
                    }
                }
                if (changed) {
                    lastEmittedAzimuth?.let { prevDeg ->
                        emitIfChanged(prevDeg, isUprightTilt)
                    }
                }
            }
        }

        val sampling60HzUs = 16_667
        runCatching {
            if (activePrimary != null) {
                val registered = sm.registerListener(listener, activePrimary, sampling60HzUs)
                if (!registered) {
                    sm.registerListener(listener, activePrimary, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            if (tiltSensor != null && magSensor != null) {
                val fallbackRate = if (activePrimary == null) SensorManager.SENSOR_DELAY_GAME else SensorManager.SENSOR_DELAY_UI
                sm.registerListener(listener, tiltSensor, fallbackRate)
                sm.registerListener(listener, magSensor, fallbackRate)
            }
        }

        val watchdogJob = if (activePrimary != null && tiltSensor != null && magSensor != null) {
            launch {
                delay(1200L)
                if (!primaryEventsReceived) {
                    preferGeomagneticFallback = true
                    runCatching {
                        sm.registerListener(listener, tiltSensor, SensorManager.SENSOR_DELAY_GAME)
                        sm.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_GAME)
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
