package com.adynu.GPSLiveTrackerRN.data.location

import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.GeoMath
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint

class HeadingTracker {
    private var isMoving: Boolean = false
    private var lastFix: LatLngPoint? = null
    private var smoothedHeading: Float? = null

    fun resolveTravelHeading(lat: Double, lng: Double, osBearing: Float?): Float? {
        var heading: Float? = osBearing?.takeIf { it >= 0f }
        val prev = lastFix
        if (heading == null && prev != null) {
            if (GeoMath.haversine(prev.lat, prev.lng, lat, lng) >= AppConstants.MIN_DISTANCE_FOR_BEARING_M) {
                heading = GeoMath.computeBearing(prev.lat, prev.lng, lat, lng)
            }
        }
        lastFix = LatLngPoint(lat, lng)
        return heading
    }

    fun updateMovingState(speedMps: Float): Boolean {
        if (!isMoving && speedMps > AppConstants.MOVING_SPEED_ENTER_MPS) {
            isMoving = true
            smoothedHeading = null
        } else if (isMoving && speedMps < AppConstants.MOVING_SPEED_EXIT_MPS) {
            isMoving = false
        }
        return isMoving
    }

    fun smoothCircular(nextDeg: Float): Float {
        val current = smoothedHeading ?: return nextDeg.also { smoothedHeading = nextDeg }
        val smoothed = GeoMath.smoothCircularAngle(current, nextDeg, AppConstants.HEADING_SMOOTHING)
        smoothedHeading = smoothed
        return smoothed
    }

    fun isCurrentlyMoving(): Boolean = isMoving

    fun reset() {
        isMoving = false
        lastFix = null
        smoothedHeading = null
    }
}
