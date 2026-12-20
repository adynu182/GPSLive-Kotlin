package com.adynu.GPSLiveTrackerRN.ui.screens.tracker

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors
import com.adynu.GPSLiveTrackerRN.domain.model.MapCameraCommand
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import com.adynu.GPSLiveTrackerRN.ui.components.AppMapView
import com.adynu.GPSLiveTrackerRN.ui.components.BottomBar
import com.adynu.GPSLiveTrackerRN.ui.components.ConnectionBadge
import com.adynu.GPSLiveTrackerRN.ui.components.FollowIndicator
import com.adynu.GPSLiveTrackerRN.ui.components.MapControls
import com.adynu.GPSLiveTrackerRN.ui.components.MembersList
import com.adynu.GPSLiveTrackerRN.ui.components.Toolbar
import com.adynu.GPSLiveTrackerRN.ui.components.TopHeader
import kotlin.math.max

@Composable
fun TrackerScreen(
    viewModel: TrackerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val colors = LocalAppColors.current
    val view = LocalView.current

    var membersPanelOpen by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Keep screen on while TrackerScreen is visible
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Intercept back button to show logout confirmation dialog
    BackHandler {
        showLogoutDialog = true
    }

    // Runtime permissions (Location + Android 13+ POST_NOTIFICATIONS)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val fine = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val notifDenied = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            result[Manifest.permission.POST_NOTIFICATIONS] == false
        viewModel.onPermissionsResult(
            hasLocationPermission = fine || coarse,
            notifDeniedOnTiramisuPlus = notifDenied,
        )
    }

    LaunchedEffect(Unit) {
        val perms = buildList {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        permissionLauncher.launch(perms.toTypedArray())
    }

    // Fix Q2: continuously follow moving member when their coordinates change
    val followedMember = state.followedUid?.let { state.members[it] }
    LaunchedEffect(state.followedUid, followedMember?.lat, followedMember?.lng) {
        val lat = followedMember?.lat ?: return@LaunchedEffect
        val lng = followedMember.lng ?: return@LaunchedEffect
        viewModel.emitCamera(
            MapCameraCommand.FlyTo(
                target = LatLngPoint(lat, lng),
                durationMs = AppConstants.FLY_TO_DURATION_MS,
            ),
        )
    }

    val statusTop = max(WindowInsets.statusBars.asPaddingValues().calculateTopPadding().value, 16f).dp
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val onlineCount = state.members.values.count { it.sharing && it.lat != null && it.lng != null }

    Box(modifier = Modifier.fillMaxSize()) {
        // Z=0 & Z=1: MapLibre map + route layer + projected Compose markers
        AppMapView(
            styleUrl = colors.mapStyleUrl,
            cameraCommands = viewModel.cameraCommands,
            members = state.members,
            memberNumbers = state.memberNumbers,
            myId = state.myId,
            myHeading = state.myHeading,
            navMode = state.navMode,
            showLabels = state.showLabels,
            routeMode = state.routeMode,
            routeDest = state.routeDest,
            routeCoordinates = state.routeCoordinates,
            onMapTap = viewModel::onMapTap,
            onUserDragMap = viewModel::onUserDragMap,
            onMarkerClick = viewModel::followMember,
            modifier = Modifier.fillMaxSize(),
        )

        // Z=10: Bottom sheet (BottomBar + Toolbar)
        Surface(
            color = colors.toolbarBg,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                BottomBar(
                    myId = state.myId,
                    myLat = state.myLat,
                    myLng = state.myLng,
                    members = state.members,
                    followedUid = state.followedUid,
                    routeMode = state.routeMode,
                    routeInfo = state.routeInfo,
                    isRouteLoading = state.isRouteLoading,
                    onSelectMember = viewModel::followMember,
                )
                Toolbar(
                    accuracyStr = state.accuracyStr,
                    accuracyLevel = state.accuracyLevel,
                    offlineMode = state.offlineMode,
                    sharingOn = state.sharingOn,
                    routeMode = state.routeMode,
                    showLabels = state.showLabels,
                    appTheme = state.appTheme,
                    onToggleSharing = viewModel::toggleSharing,
                    onToggleRoute = viewModel::toggleRoute,
                    onFitAll = viewModel::fitAll,
                    onToggleLabels = viewModel::toggleLabels,
                    onToggleTheme = viewModel::toggleTheme,
                    onLogoutClick = { showLogoutDialog = true },
                )
            }
        }

        // Z=15: MapControls (left bottom)
        MapControls(
            navMode = state.navMode,
            onZoomIn = viewModel::emitZoomIn,
            onZoomOut = viewModel::emitZoomOut,
            onResetCompass = viewModel::emitResetCompass,
            onToggleNavMode = viewModel::toggleNavMode,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 14.dp, bottom = 132.dp + navBottom),
        )

        // Z=19: MembersList collapsible panel
        if (!state.offlineMode && membersPanelOpen) {
            MembersList(
                members = state.members,
                memberNumbers = state.memberNumbers,
                myId = state.myId,
                followedUid = state.followedUid,
                collapsed = state.membersCollapsed,
                onToggleCollapsed = viewModel::toggleMembersCollapsed,
                onSelectMember = viewModel::followMember,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusTop + 60.dp, start = 12.dp, end = 12.dp),
            )
        }

        // Z=20: TopHeader
        TopHeader(
            roomId = state.roomId,
            offlineMode = state.offlineMode,
            totalCount = state.members.size,
            onlineCount = onlineCount,
            membersPanelOpen = membersPanelOpen,
            onCopyRoomCode = viewModel::copyRoomCode,
            onShareRoomCode = viewModel::shareRoomCode,
            onToggleMembersPanel = { membersPanelOpen = !membersPanelOpen },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // Z=20: Picking Hint pill
        if (state.routeMode == RouteMode.PICKING) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.primary,
                shadowElevation = 5.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 160.dp + navBottom),
            ) {
                Text(
                    text = stringResource(R.string.picking_hint),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        // Z=20: Follow Indicator pill
        if (followedMember != null) {
            FollowIndicator(
                emoji = followedMember.emoji,
                name = followedMember.name,
                onStopFollow = viewModel::clearFollow,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusTop + if (membersPanelOpen) 168.dp else 72.dp),
            )
        }

        // Z=100: Single clean offline banner respecting status bar insets
        if (!state.offlineMode) {
            ConnectionBadge(
                connected = state.connected,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = colors.card,
            title = {
                Text(
                    text = stringResource(R.string.logout_title),
                    color = colors.text,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.logout_message),
                    color = colors.muted,
                )
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = stringResource(R.string.logout_cancel),
                        color = colors.muted,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.confirmLogout()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.logout_confirm),
                        color = colors.poorRed,
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
        )
    }
}
