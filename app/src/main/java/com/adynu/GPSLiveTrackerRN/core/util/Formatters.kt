package com.adynu.GPSLiveTrackerRN.core.util

import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

object Formatters {
    fun fmtDist(meters: Double): String =
        if (meters < 1000.0) {
            "${meters.roundToInt()} m"
        } else {
            String.format(Locale.US, "%.1f km", meters / 1000.0)
        }

    fun fmtDuration(seconds: Double): String =
        if (seconds < 3600.0) {
            "${(seconds / 60.0).roundToInt()} menit"
        } else {
            val hours = floor(seconds / 3600.0).toInt()
            val mins = ((seconds % 3600.0) / 60.0).roundToInt()
            "$hours jam $mins menit"
        }

    fun buildShareText(code: String, baseUrl: String = "https://gps-live-tracker.vercel.app/?room="): String =
        "Gabung sesi GPS Live bareng aku!\nKode room: $code\nLink: $baseUrl$code"
}
