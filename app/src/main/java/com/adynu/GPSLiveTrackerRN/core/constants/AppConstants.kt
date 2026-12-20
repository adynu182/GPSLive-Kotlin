package com.adynu.GPSLiveTrackerRN.core.constants

object AppConstants {
    const val DEFAULT_COLOR = "#247066"

    val COLORS: List<String> = listOf(
        "#247066",
        "#187a7d",
        "#2b9a9d",
        "#1f7b7f",
        "#0f4c4a",
        "#3da49d",
        "#5bb5b0",
        "#7fc6c1",
    )

    val EMOJIS: List<String> = listOf(
        "🧑",
        "👩",
        "🧔",
        "👦",
        "👧",
        "🧑‍💻",
        "🧑‍🎤",
        "🧑‍🚀",
        "🦊",
        "🐱",
    )

    const val DEFAULT_EMOJI = "🧑"
    const val OFFLINE_SELF_NAME = "Saya"

    const val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val ROOM_CODE_LENGTH = 6
    const val ROOM_CODE_MIN_LENGTH = 4
    const val MAX_NAME_LENGTH = 30

    // Map styles & initial camera (Jakarta)
    const val MAP_STYLE_LIGHT = "https://tiles.openfreemap.org/styles/liberty"
    const val MAP_STYLE_DARK = "https://tiles.openfreemap.org/styles/fiord"
    const val INITIAL_LAT = -6.175
    const val INITIAL_LNG = 106.827
    const val INITIAL_ZOOM = 14.0
    const val MAX_ZOOM = 20.0
    const val MIN_ZOOM = 1.0
    const val ZOOM_STEP = 1.2
    const val RESET_COMPASS_ZOOM = 15.0
    const val NAV_MODE_ZOOM = 18.0
    const val NAV_MODE_PITCH = 45.0
    const val FIT_ALL_MIN_DELTA_DEG = 0.001

    // GPS & Heading
    const val GPS_TIME_INTERVAL_MS = 2_000L
    const val GPS_MIN_DISTANCE_M = 0f
    const val MOVING_SPEED_ENTER_MPS = 0.5f
    const val MOVING_SPEED_EXIT_MPS = 0.2f
    const val MIN_DISTANCE_FOR_BEARING_M = 3.0
    const val HEADING_SMOOTHING = 0.5f

    // Demo Mode (Jakarta)
    const val DEMO_CENTER_LAT = -6.2
    const val DEMO_CENTER_LNG = 106.8
    const val DEMO_INTERVAL_MS = 3_000L
    const val DEMO_ACCURACY_M = 15f
    const val DEMO_SPEED_MPS = 0.8f

    // Animation
    const val MARKER_ANIMATION_DURATION_MS = 1_500L
    const val FLY_TO_DURATION_MS = 800
    const val FIT_ALL_DURATION_MS = 800
    const val ZOOM_DURATION_MS = 300
    const val RESET_COMPASS_DURATION_MS = 400
    const val NAV_ZOOM_DURATION_MS = 500
    const val TOAST_DURATION_MS = 4_000L

    // Firebase timeouts
    const val FIREBASE_CHECK_MEMBERS_TIMEOUT_MS = 6_000L
    const val FIREBASE_WRITE_PRESENCE_TIMEOUT_MS = 10_000L
    const val FIREBASE_LOGOUT_TIMEOUT_MS = 5_000L

    // OSRM routing
    const val OSRM_BASE_URL = "https://router.project-osrm.org/route/v1/driving"
    const val OSRM_TIMEOUT_MS = 10_000L
    const val RECALC_MIN_DIST_M = 150.0
    const val RECALC_MIN_MS = 35_000L
    const val ARRIVED_DIST_M = 40.0

    // Share / Deep Link
    const val SHARE_BASE_URL = "https://gps-live-tracker.vercel.app/?room="

    // Notification
    const val NOTIFICATION_CHANNEL_ID = "gpslive_tracking"
    const val NOTIFICATION_ID = 1001
}
