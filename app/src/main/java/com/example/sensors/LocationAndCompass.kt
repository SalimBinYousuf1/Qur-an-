package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.TimeZone
import kotlin.coroutines.resume

data class CompassReading(
    val azimuthDegrees: Float,
    val needsCalibration: Boolean,
    val hasSensor: Boolean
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
        val x = (1.0 - a) * kotlin.math.cos(prevRad) + a * kotlin.math.cos(rawRad)
        val y = (1.0 - a) * kotlin.math.sin(prevRad) + a * kotlin.math.sin(rawRad)
        if (kotlin.math.abs(x) < 1e-6 && kotlin.math.abs(y) < 1e-6) return rawNorm
        return normalizeDegrees(Math.toDegrees(kotlin.math.atan2(y, x)).toFloat())
    }

    fun unwrapRotation(prevUnwrappedDeg: Float, targetNormalizedDeg: Float): Float {
        val diff = shortestAngleDiff(prevUnwrappedDeg, targetNormalizedDeg)
        return prevUnwrappedDeg + diff
    }
}

class CompassSensor(context: Context) {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    fun hasCompassSensor(): Boolean {
        val sm = sensorManager ?: return false
        return runCatching {
            sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) != null ||
                (sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null &&
                    sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD) != null)
        }.getOrDefault(false)
    }

    fun observeHeading(): Flow<CompassReading> = callbackFlow {
        val sm = sensorManager
        val rotationSensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sm?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (sm == null || (rotationSensor == null && (accelSensor == null || magSensor == null))) {
            trySend(CompassReading(0f, needsCalibration = false, hasSensor = false))
            awaitClose { }
            return@callbackFlow
        }

        var smoothedAzimuth: Float? = null
        var lastEmittedAzimuth: Float? = null
        var needsCalib = false
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        fun updateSmoothed(rawDeg: Float, alpha: Float) {
            if (rawDeg.isNaN() || rawDeg.isInfinite()) return
            val next = CompassMath.circularSmoothAngle(smoothedAzimuth, rawDeg, alpha)
            smoothedAzimuth = next
            val last = lastEmittedAzimuth
            if (last == null || kotlin.math.abs(CompassMath.shortestAngleDiff(last, next)) >= 0.35f) {
                lastEmittedAzimuth = next
                trySend(CompassReading(next, needsCalibration = needsCalib, hasSensor = true))
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        updateSmoothed(deg, alpha = 0.09f)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (!hasAccel) {
                            System.arraycopy(event.values, 0, accelReading, 0, 3)
                            hasAccel = true
                        } else {
                            val a = 0.08f
                            for (i in 0..2) accelReading[i] += a * (event.values[i] - accelReading[i])
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (!hasMag) {
                            System.arraycopy(event.values, 0, magReading, 0, 3)
                            hasMag = true
                        } else {
                            val a = 0.08f
                            for (i in 0..2) magReading[i] += a * (event.values[i] - magReading[i])
                        }
                    }
                }
                if (rotationSensor == null && hasAccel && hasMag) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        updateSmoothed(deg, alpha = 0.07f)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
                if (sensor.type == Sensor.TYPE_MAGNETIC_FIELD || sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    needsCalib = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                        accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
                }
            }
        }

        runCatching {
            if (rotationSensor != null) {
                sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            } else {
                accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
                magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) }
            }
        }

        awaitClose {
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
