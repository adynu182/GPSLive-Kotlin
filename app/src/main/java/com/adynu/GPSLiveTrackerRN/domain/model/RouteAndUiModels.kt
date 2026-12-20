package com.adynu.GPSLiveTrackerRN.domain.model

import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint

enum class RouteMode {
    IDLE,
    PICKING,
    ACTIVE,
}

data class RouteDest(
    val lat: Double,
    val lng: Double,
)

data class RouteInfo(
    val distanceMeters: Double,
    val durationSeconds: Double,
)

data class RouteLastCalc(
    val lat: Double,
    val lng: Double,
    val timeMs: Long,
)

enum class AccuracyLevel {
    GOOD,
    MEDIUM,
    POOR,
}

fun accuracyLevelFor(accuracyMeters: Float): AccuracyLevel = when {
    accuracyMeters < 20f -> AccuracyLevel.GOOD
    accuracyMeters < 60f -> AccuracyLevel.MEDIUM
    else -> AccuracyLevel.POOR
}

enum class ToastType {
    INFO,
    SUCCESS,
    ERROR,
}

data class ToastItem(
    val id: Long,
    val message: String,
    val type: ToastType = ToastType.INFO,
)

sealed interface MapCameraCommand {
    data class FlyTo(val target: LatLngPoint, val zoom: Double? = null, val durationMs: Int = 800) : MapCameraCommand
    data class EaseTo(
        val target: LatLngPoint,
        val bearing: Float,
        val pitch: Double,
        val durationMs: Int = 1500,
    ) : MapCameraCommand

    data object ZoomIn : MapCameraCommand
    data object ZoomOut : MapCameraCommand
    data object ResetCompass : MapCameraCommand
    data object NavZoom : MapCameraCommand
    data class FitAll(val points: List<LatLngPoint>) : MapCameraCommand
}
