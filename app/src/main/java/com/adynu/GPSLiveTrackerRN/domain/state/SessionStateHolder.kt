package com.adynu.GPSLiveTrackerRN.domain.state

import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint
import com.adynu.GPSLiveTrackerRN.core.ui.theme.ThemeMode
import com.adynu.GPSLiveTrackerRN.domain.model.AccuracyLevel
import com.adynu.GPSLiveTrackerRN.domain.model.LastKnownPosition
import com.adynu.GPSLiveTrackerRN.domain.model.MapCameraCommand
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.RouteDest
import com.adynu.GPSLiveTrackerRN.domain.model.RouteInfo
import com.adynu.GPSLiveTrackerRN.domain.model.RouteLastCalc
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import com.adynu.GPSLiveTrackerRN.domain.model.ToastItem
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class SessionState(
    // User
    val myId: String? = null,
    val myName: String? = null,
    val myEmoji: String = AppConstants.DEFAULT_EMOJI,
    val myColor: String = AppConstants.DEFAULT_COLOR,

    // Room
    val roomId: String? = null,
    val sharingOn: Boolean = true,
    val offlineMode: Boolean = false,
    val myJoinedAt: Long? = null,

    // GPS
    val myLat: Double? = null,
    val myLng: Double? = null,
    val myHeading: Float? = null,
    val mySpeed: Float = 0f,
    val accuracyStr: String = "–",
    val accuracyLevel: AccuracyLevel = AccuracyLevel.POOR,

    // Map
    val firstFix: Boolean = true,
    val navMode: Boolean = false,
    val appTheme: ThemeMode = ThemeMode.LIGHT,

    // Follow
    val followedUid: String? = null,

    // Route
    val routeMode: RouteMode = RouteMode.IDLE,
    val routeDest: RouteDest? = null,
    val routeInfo: RouteInfo? = null,
    val routeLastCalc: RouteLastCalc? = null,
    val routeCoordinates: List<LatLngPoint> = emptyList(),
    val isRouteLoading: Boolean = false,

    // Members
    val members: Map<String, MemberData> = emptyMap(),
    val memberNumbers: Map<String, Int> = emptyMap(),
    val lastKnownPositions: Map<String, LastKnownPosition> = emptyMap(),

    // UI
    val connected: Boolean = true,
    val membersCollapsed: Boolean = false,
    val showLabels: Boolean = true,
    val isSessionActive: Boolean = false,
    val hasExplicitThemeOverride: Boolean = false,
    val pendingDeepLinkRoom: String? = null,

    // Toast
    val toastQueue: List<ToastItem> = emptyList(),
    val toastTopOffsetDp: Int = 40,
)

@Singleton
class SessionStateHolder @Inject constructor() {
    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private val _cameraCommands = MutableSharedFlow<MapCameraCommand>(extraBufferCapacity = 16)
    val cameraCommands: SharedFlow<MapCameraCommand> = _cameraCommands.asSharedFlow()

    fun update(transform: (SessionState) -> SessionState) {
        _state.update(transform)
    }

    fun emitCamera(command: MapCameraCommand) {
        _cameraCommands.tryEmit(command)
    }

    fun resetSessionKeepingPreferences() {
        _state.update { current ->
            SessionState(
                myEmoji = current.myEmoji,
                myName = current.myName,
                appTheme = current.appTheme,
                hasExplicitThemeOverride = current.hasExplicitThemeOverride,
                toastQueue = current.toastQueue,
                toastTopOffsetDp = current.toastTopOffsetDp,
                pendingDeepLinkRoom = current.pendingDeepLinkRoom,
            )
        }
    }
}
