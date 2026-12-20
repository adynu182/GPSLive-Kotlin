package com.adynu.GPSLiveTrackerRN.core.math

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLngPoint(
    val lat: Double,
    val lng: Double,
)

object GeoMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun haversine(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val r = Math.PI / 180.0
        val dLat = (lat2 - lat1) * r
        val dLng = (lng2 - lng1) * r
        val sinLat = sin(dLat / 2.0)
        val sinLng = sin(dLng / 2.0)
        val x = sinLat * sinLat + cos(lat1 * r) * cos(lat2 * r) * sinLng * sinLng
        return EARTH_RADIUS_M * 2.0 * atan2(sqrt(x), sqrt(1.0 - x))
    }

    fun computeBearing(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val r = Math.PI / 180.0
        val y = sin((lng2 - lng1) * r) * cos(lat2 * r)
        val x = cos(lat1 * r) * sin(lat2 * r) - sin(lat1 * r) * cos(lat2 * r) * cos((lng2 - lng1) * r)
        return (((atan2(y, x) * 180.0) / Math.PI) + 360.0).rem(360.0).toFloat()
    }

    fun smoothCircularAngle(currentDeg: Float, nextDeg: Float, factor: Float): Float {
        val diff = (((nextDeg - currentDeg + 180f) % 360f) + 360f) % 360f - 180f
        return (currentDeg + diff * factor + 360f) % 360f
    }

    fun easeOutCubic(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    fun interpolate(from: LatLngPoint, to: LatLngPoint, progress: Float): LatLngPoint {
        val eased = easeOutCubic(progress).toDouble()
        return LatLngPoint(
            lat = from.lat + (to.lat - from.lat) * eased,
            lng = from.lng + (to.lng - from.lng) * eased,
        )
    }
}
