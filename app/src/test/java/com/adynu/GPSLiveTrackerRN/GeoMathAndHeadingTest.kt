package com.adynu.GPSLiveTrackerRN

import com.adynu.GPSLiveTrackerRN.core.math.GeoMath
import com.adynu.GPSLiveTrackerRN.data.location.HeadingTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathAndHeadingTest {

    @Test
    fun haversine_monasToBundaranHi_isApproximatelyTwoKm() {
        val dist = GeoMath.haversine(
            lat1 = -6.175392,
            lng1 = 106.827153,
            lat2 = -6.194985,
            lng2 = 106.823047,
        )
        assertTrue("Expected ~2.2km, got $dist", dist in 2100.0..2400.0)
    }

    @Test
    fun computeBearing_cardinalDirections() {
        assertEquals(0f, GeoMath.computeBearing(0.0, 0.0, 1.0, 0.0), 0.5f)
        assertEquals(90f, GeoMath.computeBearing(0.0, 0.0, 0.0, 1.0), 0.5f)
        assertEquals(180f, GeoMath.computeBearing(1.0, 0.0, 0.0, 0.0), 0.5f)
        assertEquals(270f, GeoMath.computeBearing(0.0, 1.0, 0.0, 0.0), 0.5f)
    }

    @Test
    fun headingTracker_hysteresisAndWrapAroundSmoothing() {
        val tracker = HeadingTracker()
        assertFalse(tracker.updateMovingState(0.4f))
        assertTrue(tracker.updateMovingState(0.6f))
        assertTrue(tracker.updateMovingState(0.3f)) // stays moving inside hysteresis band
        assertFalse(tracker.updateMovingState(0.1f))

        // Wrap-around from 355 to 5 with factor 0.5 should cross 0 degrees (not 180)
        assertEquals(355f, tracker.smoothCircular(355f), 0.01f)
        assertEquals(0f, tracker.smoothCircular(5f), 0.01f)
    }

    @Test
    fun headingTracker_ignoresTinyJitterForManualBearing() {
        val tracker = HeadingTracker()
        assertNull(tracker.resolveTravelHeading(-6.175, 106.827, osBearing = null))
        // ~1m shift (< 3m)
        assertNull(tracker.resolveTravelHeading(-6.175005, 106.827, osBearing = null))
        // ~11m shift (>= 3m)
        val bearing = tracker.resolveTravelHeading(-6.1751, 106.827, osBearing = null)
        assertNotNull(bearing)
        assertEquals(180f, bearing!!, 1.0f)
    }

    @Test
    fun easeOutCubic_endpointsAndMonotonicity() {
        assertEquals(0f, GeoMath.easeOutCubic(0f), 0.0001f)
        assertEquals(1f, GeoMath.easeOutCubic(1f), 0.0001f)
        assertTrue(GeoMath.easeOutCubic(0.5f) > 0.5f)
    }
}
