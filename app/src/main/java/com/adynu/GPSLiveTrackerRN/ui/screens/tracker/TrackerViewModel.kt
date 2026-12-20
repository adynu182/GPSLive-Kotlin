package com.adynu.GPSLiveTrackerRN.ui.screens.tracker

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.util.ClipboardHelper
import com.adynu.GPSLiveTrackerRN.core.util.ShareHelper
import com.adynu.GPSLiveTrackerRN.domain.model.MapCameraCommand
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import com.adynu.GPSLiveTrackerRN.domain.state.RouteController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionState
import com.adynu.GPSLiveTrackerRN.domain.state.SessionStateHolder
import com.adynu.GPSLiveTrackerRN.domain.state.ToastQueueController
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrackerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stateHolder: SessionStateHolder,
    private val sessionController: SessionController,
    private val routeController: RouteController,
    private val toastController: ToastQueueController,
) : ViewModel() {

    val state: StateFlow<SessionState> = stateHolder.state
    val cameraCommands: SharedFlow<MapCameraCommand> = stateHolder.cameraCommands

    fun onPermissionsResult(hasLocationPermission: Boolean, notifDeniedOnTiramisuPlus: Boolean) {
        sessionController.startLocationTrackingWithPermission(hasLocationPermission)
        if (notifDeniedOnTiramisuPlus) {
            toastController.pushToast(
                context.getString(R.string.toast_info_notif_denied),
                ToastType.INFO,
            )
        }
    }

    fun copyRoomCode() {
        val code = state.value.roomId ?: return
        ClipboardHelper.copyRoomCode(context, code)
        toastController.pushToast(context.getString(R.string.toast_room_copied), ToastType.SUCCESS)
    }

    fun shareRoomCode() {
        val code = state.value.roomId ?: return
        ShareHelper.shareRoomCode(context, code)
    }

    fun toggleSharing() = sessionController.toggleSharing()

    fun toggleRoute() = routeController.toggleRouteButton()

    fun onMapTap(lat: Double, lng: Double) {
        if (state.value.routeMode == RouteMode.PICKING) {
            routeController.selectDestination(lat, lng)
        }
    }

    fun onUserDragMap() = sessionController.clearFollow()

    fun followMember(uid: String) = sessionController.followMember(uid)

    fun clearFollow() = sessionController.clearFollow()

    fun emitZoomIn() = stateHolder.emitCamera(MapCameraCommand.ZoomIn)

    fun emitZoomOut() = stateHolder.emitCamera(MapCameraCommand.ZoomOut)

    fun emitResetCompass() = stateHolder.emitCamera(MapCameraCommand.ResetCompass)

    fun toggleNavMode() = sessionController.toggleNavMode()

    fun fitAll() = sessionController.fitAllMembers()

    fun toggleLabels() = sessionController.toggleLabels()

    fun toggleTheme() = sessionController.toggleTheme()

    fun toggleMembersCollapsed() = sessionController.toggleMembersCollapsed()

    fun emitCamera(command: MapCameraCommand) = stateHolder.emitCamera(command)

    fun confirmLogout() {
        viewModelScope.launch {
            sessionController.performLogout(stopService = true)
        }
    }
}
