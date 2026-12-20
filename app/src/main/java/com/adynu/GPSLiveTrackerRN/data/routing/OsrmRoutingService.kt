package com.adynu.GPSLiveTrackerRN.data.routing

import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import javax.inject.Singleton

sealed interface RouteResult {
    data class Success(
        val distanceMeters: Double,
        val durationSeconds: Double,
        val coordinates: List<LatLngPoint>,
    ) : RouteResult

    data object NotFound : RouteResult
    data class Error(val cause: Throwable) : RouteResult
}

@Singleton
class OsrmRoutingService @Inject constructor(
    private val httpClient: HttpClient,
) {
    suspend fun fetchRoute(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double,
    ): RouteResult = try {
        // OSRM requires longitude,latitude order
        val url = "${AppConstants.OSRM_BASE_URL}/$fromLng,$fromLat;$toLng,$toLat?overview=full&geometries=geojson"
        val response: OsrmResponse = httpClient.get(url).body()
        parseOsrmResponse(response)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        RouteResult.Error(e)
    }

    companion object {
        fun parseOsrmResponse(response: OsrmResponse): RouteResult {
            val route = response.routes.firstOrNull()
            if (response.code != "Ok" || route == null) {
                return RouteResult.NotFound
            }
            val coords = route.geometry?.coordinates.orEmpty().mapNotNull { pair ->
                if (pair.size >= 2) LatLngPoint(lat = pair[1], lng = pair[0]) else null
            }
            return if (coords.isEmpty()) {
                RouteResult.NotFound
            } else {
                RouteResult.Success(
                    distanceMeters = route.distance,
                    durationSeconds = route.duration,
                    coordinates = coords,
                )
            }
        }
    }
}
