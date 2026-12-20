package com.adynu.GPSLiveTrackerRN

import com.adynu.GPSLiveTrackerRN.data.routing.OsrmGeometry
import com.adynu.GPSLiveTrackerRN.data.routing.OsrmResponse
import com.adynu.GPSLiveTrackerRN.data.routing.OsrmRoute
import com.adynu.GPSLiveTrackerRN.data.routing.OsrmRoutingService
import com.adynu.GPSLiveTrackerRN.data.routing.RouteResult
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.RouteLastCalc
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import com.adynu.GPSLiveTrackerRN.domain.model.computeMemberNumbers
import com.adynu.GPSLiveTrackerRN.domain.state.RouteController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionStateHolder
import com.adynu.GPSLiveTrackerRN.domain.state.ToastQueueController
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainControllersTest {

    @Test
    fun computeMemberNumbers_sortsByJoinedAtThenUid() {
        val members = mapOf(
            "z" to MemberData(name = "Z", joinedAt = 200L),
            "b" to MemberData(name = "B", joinedAt = 100L),
            "a" to MemberData(name = "A", joinedAt = 100L),
        )
        val nums = computeMemberNumbers(members)
        assertEquals(1, nums["a"])
        assertEquals(2, nums["b"])
        assertEquals(3, nums["z"])
    }

    @Test
    fun toastQueueController_preservesFifoOrder() {
        val holder = SessionStateHolder()
        val toast = ToastQueueController(holder)

        toast.pushToast("First", ToastType.INFO)
        toast.pushToast("Second", ToastType.SUCCESS)
        toast.pushToast("Third", ToastType.ERROR)

        val queue = holder.state.value.toastQueue
        assertEquals(3, queue.size)
        assertEquals(listOf("First", "Second", "Third"), queue.map { it.message })

        toast.dismissCurrent(queue.first().id)
        assertEquals(listOf("Second", "Third"), holder.state.value.toastQueue.map { it.message })
    }

    @Test
    fun routeController_recalcThresholds() {
        val base = RouteLastCalc(lat = -6.175, lng = 106.827, timeMs = 10_000L)
        assertTrue(RouteController.shouldRecalculate(null, -6.175, 106.827, 10_000L))
        // Moved < 150m and elapsed < 35s
        assertFalse(RouteController.shouldRecalculate(base, -6.1755, 106.827, 25_000L))
        // Elapsed >= 35s
        assertTrue(RouteController.shouldRecalculate(base, -6.175, 106.827, 45_000L))
        // Moved >= 150m (~222m)
        assertTrue(RouteController.shouldRecalculate(base, -6.177, 106.827, 12_000L))
    }

    @Test
    fun routeController_ignoresCancelledOrInactiveRequestResults() {
        assertTrue(RouteController.isCurrentRequest(4L, 4L, RouteMode.ACTIVE))
        assertFalse(RouteController.isCurrentRequest(3L, 4L, RouteMode.ACTIVE))
        assertFalse(RouteController.isCurrentRequest(4L, 4L, RouteMode.IDLE))
    }

    @Test
    fun osrmParser_mapsLonLatToLatLngAndHandlesNotFound() {
        val ok = OsrmResponse(
            code = "Ok",
            routes = listOf(
                OsrmRoute(
                    distance = 1234.5,
                    duration = 321.0,
                    geometry = OsrmGeometry(
                        type = "LineString",
                        coordinates = listOf(
                            listOf(106.827, -6.175),
                            listOf(106.830, -6.180),
                        ),
                    ),
                ),
            ),
        )
        val result = OsrmRoutingService.parseOsrmResponse(ok)
        assertTrue(result is RouteResult.Success)
        val success = result as RouteResult.Success
        assertEquals(1234.5, success.distanceMeters, 0.01)
        assertEquals(-6.175, success.coordinates[0].lat, 0.0001)
        assertEquals(106.827, success.coordinates[0].lng, 0.0001)

        val empty = OsrmResponse(code = "NoRoute", routes = emptyList())
        assertTrue(OsrmRoutingService.parseOsrmResponse(empty) is RouteResult.NotFound)
    }
}
