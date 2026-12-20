package com.adynu.GPSLiveTrackerRN.data.routing

import kotlinx.serialization.Serializable

@Serializable
data class OsrmResponse(
    val code: String = "",
    val routes: List<OsrmRoute> = emptyList(),
)

@Serializable
data class OsrmRoute(
    val distance: Double = 0.0,
    val duration: Double = 0.0,
    val geometry: OsrmGeometry? = null,
)

@Serializable
data class OsrmGeometry(
    val type: String = "LineString",
    val coordinates: List<List<Double>> = emptyList(),
)
