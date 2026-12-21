package com.adynu.GPSLiveTrackerRN.domain.state

import android.content.Context
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.GeoMath
import com.adynu.GPSLiveTrackerRN.data.routing.OsrmRoutingService
import com.adynu.GPSLiveTrackerRN.data.routing.RouteResult
import com.adynu.GPSLiveTrackerRN.domain.model.RouteDest
import com.adynu.GPSLiveTrackerRN.domain.model.RouteInfo
import com.adynu.GPSLiveTrackerRN.domain.model.RouteLastCalc
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stateHolder: SessionStateHolder,
    private val routingService: OsrmRoutingService,
    private val toastController: ToastQueueController,
    private val appScope: CoroutineScope,
) {
    private var requestGeneration = 0L
    private var inFlightGeneration: Long? = null
    private var inFlightJob: Job? = null

    fun toggleRouteButton() {
        val s = stateHolder.state.value
        when (s.routeMode) {
            RouteMode.IDLE -> {
                if (s.myLat == null || s.myLng == null) {
                    toastController.pushToast(
                        context.getString(R.string.toast_info_waiting_gps),
                        ToastType.INFO,
                    )
                    return
                }
                stateHolder.update { it.copy(routeMode = RouteMode.PICKING) }
            }

            RouteMode.PICKING,
            RouteMode.ACTIVE,
            -> clearRoute()
        }
    }

    fun selectDestination(destLat: Double, destLng: Double) {
        val s = stateHolder.state.value
        val myLat = s.myLat ?: return
        val myLng = s.myLng ?: return
        invalidateInFlightRequest()
        stateHolder.update {
            it.copy(
                routeMode = RouteMode.ACTIVE,
                routeDest = RouteDest(destLat, destLng),
                routeInfo = null,
                routeCoordinates = emptyList(),
                routeLastCalc = null,
            )
        }
        requestRoute(myLat, myLng, destLat, destLng, System.currentTimeMillis())
    }

    fun maybeRecalculateRoute(nowMs: Long = System.currentTimeMillis()) {
        val s = stateHolder.state.value
        if (s.routeMode != RouteMode.ACTIVE) return
        val dest = s.routeDest ?: return
        val myLat = s.myLat ?: return
        val myLng = s.myLng ?: return

        if (!shouldRecalculate(s.routeLastCalc, myLat, myLng, nowMs)) return
        requestRoute(myLat, myLng, dest.lat, dest.lng, nowMs)
    }

    fun clearRoute() {
        invalidateInFlightRequest()
        stateHolder.update {
            it.copy(
                routeMode = RouteMode.IDLE,
                routeDest = null,
                routeInfo = null,
                routeLastCalc = null,
                routeCoordinates = emptyList(),
                isRouteLoading = false,
            )
        }
    }

    private fun requestRoute(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
        nowMs: Long,
    ) {
        if (inFlightGeneration != null) return
        val requestId = ++requestGeneration
        inFlightGeneration = requestId
        // Record the attempt up front, not only on success, so a failed request
        // also waits for RECALC_MIN_DIST_M / RECALC_MIN_MS before retrying.
        stateHolder.update {
            it.copy(
                isRouteLoading = true,
                routeLastCalc = RouteLastCalc(lat = fromLat, lng = fromLng, timeMs = nowMs),
            )
        }

        inFlightJob = appScope.launch {
            try {
                val result = routingService.fetchRoute(fromLat, fromLng, toLat, toLng)
                if (!isCurrentRequest(requestId, inFlightGeneration, stateHolder.state.value.routeMode)) {
                    return@launch
                }

                when (result) {
                    is RouteResult.Success -> {
                        if (result.distanceMeters < AppConstants.ARRIVED_DIST_M) {
                            clearRoute()
                            toastController.pushToast(
                                context.getString(R.string.toast_arrived),
                                ToastType.SUCCESS,
                            )
                        } else {
                            stateHolder.update {
                                it.copy(
                                    routeInfo = RouteInfo(
                                        distanceMeters = result.distanceMeters,
                                        durationSeconds = result.durationSeconds,
                                    ),
                                    routeCoordinates = result.coordinates,
                                    routeLastCalc = RouteLastCalc(
                                        lat = fromLat,
                                        lng = fromLng,
                                        timeMs = System.currentTimeMillis(),
                                    ),
                                    isRouteLoading = false,
                                )
                            }
                        }
                    }

                    RouteResult.NotFound -> {
                        stateHolder.update { it.copy(isRouteLoading = false) }
                        toastController.pushToast(
                            context.getString(R.string.toast_err_route_not_found),
                            ToastType.ERROR,
                        )
                    }

                    is RouteResult.Error -> {
                        stateHolder.update { it.copy(isRouteLoading = false) }
                        toastController.pushToast(
                            context.getString(R.string.toast_err_route_failed),
                            ToastType.ERROR,
                        )
                    }
                }
            } finally {
                if (inFlightGeneration == requestId) {
                    if (stateHolder.state.value.isRouteLoading) {
                        stateHolder.update { it.copy(isRouteLoading = false) }
                    }
                    inFlightGeneration = null
                    inFlightJob = null
                }
            }
        }
    }

    private fun invalidateInFlightRequest() {
        requestGeneration += 1
        inFlightGeneration = null
        inFlightJob?.cancel()
        inFlightJob = null
    }

    companion object {
        internal fun isCurrentRequest(
            requestId: Long,
            activeRequestId: Long?,
            routeMode: RouteMode,
        ): Boolean = activeRequestId == requestId && routeMode == RouteMode.ACTIVE

        fun shouldRecalculate(
            lastCalc: RouteLastCalc?,
            currentLat: Double,
            currentLng: Double,
            nowMs: Long,
        ): Boolean {
            if (lastCalc == null) return true
            val moved = GeoMath.haversine(lastCalc.lat, lastCalc.lng, currentLat, currentLng)
            val elapsed = nowMs - lastCalc.timeMs
            return moved >= AppConstants.RECALC_MIN_DIST_M || elapsed >= AppConstants.RECALC_MIN_MS
        }
    }
}
