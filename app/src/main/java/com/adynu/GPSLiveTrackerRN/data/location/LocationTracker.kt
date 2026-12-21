package com.adynu.GPSLiveTrackerRN.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Looper
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.random.Random

data class LocationFix(
    val lat: Double,
    val lng: Double,
    val accuracyMeters: Float,
    val speedMps: Float,
    val bearingDeg: Float?,
)

@Singleton
class LocationTracker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val fusedClient: FusedLocationProviderClient,
    private val sensorManager: SensorManager?,
) {
    private var locationCallback: LocationCallback? = null
    private var sensorListener: SensorEventListener? = null
    private var demoJob: Job? = null
    private var isTrackingGps = false
    var isRunningDemo = false
        private set

    val headingTracker = HeadingTracker()

    @SuppressLint("MissingPermission")
    fun startRealTracking(
        onFix: (LocationFix) -> Unit,
        onCompassHeading: (Float) -> Unit,
    ) {
        if (isTrackingGps) return
        stopAll()
        headingTracker.reset()
        isTrackingGps = true

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            AppConstants.GPS_TIME_INTERVAL_MS,
        )
            .setMinUpdateDistanceMeters(AppConstants.GPS_MIN_DISTANCE_M)
            .setWaitForAccurateLocation(false)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                onFix(
                    LocationFix(
                        lat = loc.latitude,
                        lng = loc.longitude,
                        accuracyMeters = if (loc.hasAccuracy()) loc.accuracy else 99f,
                        speedMps = if (loc.hasSpeed()) loc.speed else 0f,
                        bearingDeg = if (loc.hasBearing()) loc.bearing else null,
                    ),
                )
            }
        }
        locationCallback = callback
        try {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        } catch (_: SecurityException) {
            isTrackingGps = false
            locationCallback = null
            return
        }

        startCompass(onCompassHeading)
    }

    private fun startCompass(onCompassHeading: (Float) -> Unit) {
        val sm = sensorManager ?: return
        val rotationVector = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accel = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnet = sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val accelReading = FloatArray(3)
        val magnetReading = FloatArray(3)
        var hasAccel = false
        var hasMagnet = false

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val azimuthRad: Float? = when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        orientation[0]
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        System.arraycopy(event.values, 0, accelReading, 0, 3)
                        hasAccel = true
                        if (hasMagnet && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            orientation[0]
                        } else {
                            null
                        }
                    }

                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        System.arraycopy(event.values, 0, magnetReading, 0, 3)
                        hasMagnet = true
                        if (hasAccel && SensorManager.getRotationMatrix(rotationMatrix, null, accelReading, magnetReading)) {
                            SensorManager.getOrientation(rotationMatrix, orientation)
                            orientation[0]
                        } else {
                            null
                        }
                    }

                    else -> null
                }

                if (azimuthRad != null) {
                    val deg = ((Math.toDegrees(azimuthRad.toDouble()) + 360.0) % 360.0).toFloat()
                    onCompassHeading(deg)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorListener = listener
        if (rotationVector != null) {
            sm.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
        } else if (accel != null && magnet != null) {
            sm.registerListener(listener, accel, SensorManager.SENSOR_DELAY_UI)
            sm.registerListener(listener, magnet, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun startDemoMode(
        scope: CoroutineScope,
        onFix: (LocationFix) -> Unit,
    ) {
        if (isRunningDemo) return
        stopAll()
        headingTracker.reset()
        isRunningDemo = true

        demoJob = scope.launch {
            var lat = AppConstants.DEMO_CENTER_LAT + (Random.nextDouble() - 0.5) * 0.02
            var lng = AppConstants.DEMO_CENTER_LNG + (Random.nextDouble() - 0.5) * 0.02
            var prevLat: Double? = null
            var prevLng: Double? = null

            while (isActive) {
                if (prevLat != null && prevLng != null) {
                    val dLat = lat - prevLat
                    val dLng = lng - prevLng
                    val heading = (((atan2(dLng, dLat) * 180.0) / PI) + 360.0).rem(360.0).toFloat()
                    onFix(
                        LocationFix(
                            lat = lat,
                            lng = lng,
                            accuracyMeters = AppConstants.DEMO_ACCURACY_M,
                            speedMps = AppConstants.DEMO_SPEED_MPS,
                            bearingDeg = heading,
                        ),
                    )
                } else {
                    onFix(
                        LocationFix(
                            lat = lat,
                            lng = lng,
                            accuracyMeters = AppConstants.DEMO_ACCURACY_M,
                            speedMps = AppConstants.DEMO_SPEED_MPS,
                            bearingDeg = null,
                        ),
                    )
                }
                prevLat = lat
                prevLng = lng
                delay(AppConstants.DEMO_INTERVAL_MS)
                lat += (Random.nextDouble() - 0.5) * 0.0004
                lng += (Random.nextDouble() - 0.5) * 0.0004
            }
        }
    }

    fun stopAll() {
        locationCallback?.let {
            try {
                fusedClient.removeLocationUpdates(it)
            } catch (_: Exception) {
                // Ignore
            }
        }
        locationCallback = null
        isTrackingGps = false

        sensorListener?.let {
            try {
                sensorManager?.unregisterListener(it)
            } catch (_: Exception) {
                // Ignore
            }
        }
        sensorListener = null

        demoJob?.cancel()
        demoJob = null
        isRunningDemo = false
        headingTracker.reset()
    }
}
