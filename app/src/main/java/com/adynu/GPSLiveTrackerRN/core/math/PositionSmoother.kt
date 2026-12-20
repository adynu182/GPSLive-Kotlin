package com.adynu.GPSLiveTrackerRN.core.math

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants

@Composable
fun rememberSmoothedPosition(
    targetLat: Double,
    targetLng: Double,
    durationMs: Long = AppConstants.MARKER_ANIMATION_DURATION_MS,
): State<LatLngPoint> {
    val displayed = remember { mutableStateOf(LatLngPoint(targetLat, targetLng)) }
    val initialized = remember { mutableStateOf(false) }

    LaunchedEffect(targetLat, targetLng) {
        val target = LatLngPoint(targetLat, targetLng)
        if (!initialized.value) {
            initialized.value = true
            displayed.value = target
            return@LaunchedEffect
        }

        val start = displayed.value
        if (start.lat == target.lat && start.lng == target.lng) {
            return@LaunchedEffect
        }

        val startNanos = withFrameNanos { it }
        val durationNanos = durationMs * 1_000_000L

        while (true) {
            val nowNanos = withFrameNanos { it }
            val progress = ((nowNanos - startNanos).toDouble() / durationNanos.toDouble()).toFloat()
            if (progress >= 1f) {
                displayed.value = target
                break
            } else {
                displayed.value = GeoMath.interpolate(start, target, progress)
            }
        }
    }

    return displayed
}
