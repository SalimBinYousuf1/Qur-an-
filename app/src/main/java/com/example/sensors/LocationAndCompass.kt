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

        val alpha = 0.15f
        var smoothedAzimuth: Float? = null
        var needsCalib = false
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val accelReading = FloatArray(3)
        val magReading = FloatArray(3)
        var hasAccel = false
        var hasMag = false

        fun updateSmoothed(rawDeg: Float) {
            val normalized = (rawDeg + 360f) % 360f
            val prev = smoothedAzimuth
            val next = if (prev == null) {
                normalized
            } else {
                var diff = normalized - prev
                if (diff > 180f) diff -= 360f
                if (diff < -180f) diff += 360f
                (prev + alpha * diff + 360f) % 360f
            }
            smoothedAzimuth = next
            trySend(CompassReading(next, needsCalibration = needsCalib, hasSensor = true))
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        updateSmoothed(deg)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magReading, 0, 3)
                        hasMag = true
                    }
                }
                if (rotationSensor == null && hasAccel && hasMag) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magReading)) {
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val deg = Math.toDegrees(orientation[0].toDouble()).toFloat()
                        updateSmoothed(deg)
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
                sm.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                accelSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
                magSensor?.let { sm.registerListener(listener, it, SensorManager.SENSOR_DELAY_UI) }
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
