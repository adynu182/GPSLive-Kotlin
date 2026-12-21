package com.adynu.GPSLiveTrackerRN.domain.state

import android.content.Context
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.math.LatLngPoint
import com.adynu.GPSLiveTrackerRN.core.ui.theme.ThemeMode
import com.adynu.GPSLiveTrackerRN.core.ui.theme.resolveInitialTheme
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import com.adynu.GPSLiveTrackerRN.data.firebase.FirebaseRoomRepository
import com.adynu.GPSLiveTrackerRN.data.location.LocationFix
import com.adynu.GPSLiveTrackerRN.data.location.LocationTracker
import com.adynu.GPSLiveTrackerRN.data.network.NetworkMonitor
import com.adynu.GPSLiveTrackerRN.data.preferences.UserPreferencesRepository
import com.adynu.GPSLiveTrackerRN.domain.model.LastKnownPosition
import com.adynu.GPSLiveTrackerRN.domain.model.MapCameraCommand
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.ToastType
import com.adynu.GPSLiveTrackerRN.domain.model.accuracyLevelFor
import com.adynu.GPSLiveTrackerRN.domain.model.computeMemberNumbers
import com.adynu.GPSLiveTrackerRN.service.LocationTrackingService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

@Singleton
class SessionController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val stateHolder: SessionStateHolder,
    private val prefsRepo: UserPreferencesRepository,
    private val firebaseRepo: FirebaseRoomRepository,
    private val locationTracker: LocationTracker,
    private val networkMonitor: NetworkMonitor,
    private val routeController: RouteController,
    private val toastController: ToastQueueController,
    private val appScope: CoroutineScope,
) {
    private var sessionJob: Job? = null
    private var isFirstSnapshot = true
    private var previousConnected = true
    private var deviceIdCache: String? = null

    suspend fun initializeTheme(isSystemDark: Boolean) {
        val saved = prefsRepo.getSavedTheme()
        val resolved = resolveInitialTheme(saved, isSystemDark)
        stateHolder.update {
            it.copy(
                appTheme = resolved,
                hasExplicitThemeOverride = saved != null,
            )
        }
    }

    fun syncSystemThemeIfNoOverride(isSystemDark: Boolean) {
        val s = stateHolder.state.value
        if (!s.hasExplicitThemeOverride) {
            val mode = if (isSystemDark) ThemeMode.DARK else ThemeMode.LIGHT
            if (s.appTheme != mode) {
                stateHolder.update { it.copy(appTheme = mode) }
            }
        }
    }

    fun toggleTheme() {
        val next = if (stateHolder.state.value.appTheme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        stateHolder.update {
            it.copy(appTheme = next, hasExplicitThemeOverride = true)
        }
        appScope.launch {
            prefsRepo.saveTheme(next.storageValue)
        }
    }

    fun handleIncomingRoomCode(code: String) {
        val sanitized = RoomCodeUtil.sanitizeRoomCode(code, maxLen = AppConstants.ROOM_CODE_LENGTH)
        if (sanitized.isEmpty()) return

        if (stateHolder.state.value.isSessionActive) {
            toastController.pushToast(
                context.getString(R.string.toast_deeplink_active, sanitized),
                ToastType.INFO,
            )
        } else {
            stateHolder.update { it.copy(pendingDeepLinkRoom = sanitized) }
        }
    }

    fun consumePendingDeepLinkRoom() {
        stateHolder.update { it.copy(pendingDeepLinkRoom = null) }
    }

    suspend fun joinOnlineRoom(
        rawRoomCode: String,
        rawName: String,
        emoji: String,
    ): Boolean {
        if (!firebaseRepo.isReady()) {
            toastController.pushToast(
                context.getString(R.string.toast_err_firebase_not_ready),
                ToastType.ERROR,
            )
            return false
        }

        val roomCode = RoomCodeUtil.sanitizeRoomCode(rawRoomCode, maxLen = AppConstants.ROOM_CODE_LENGTH)
        if (roomCode.isEmpty()) {
            toastController.pushToast(
                context.getString(R.string.toast_err_room_empty),
                ToastType.ERROR,
            )
            return false
        }
        if (roomCode.length < AppConstants.ROOM_CODE_MIN_LENGTH) {
            toastController.pushToast(
                context.getString(R.string.toast_err_room_short),
                ToastType.ERROR,
            )
            return false
        }

        val name = rawName.trim().take(AppConstants.MAX_NAME_LENGTH)
        if (name.isEmpty()) {
            toastController.pushToast(
                context.getString(R.string.toast_err_name_empty),
                ToastType.ERROR,
            )
            return false
        }

        val deviceId = prefsRepo.getOrCreateDeviceId()
        deviceIdCache = deviceId

        val check = firebaseRepo.checkExistingMembers(roomCode, name, deviceId)
        if (check.duplicateNameActive) {
            toastController.pushToast(
                context.getString(R.string.toast_err_name_duplicate),
                ToastType.ERROR,
            )
            return false
        }

        val myId = RoomCodeUtil.genId()
        val myColor = RoomCodeUtil.pickRandomColor(check.usedColors)
        val joinedAt = System.currentTimeMillis()

        stateHolder.update {
            it.copy(
                myId = myId,
                myName = name,
                myEmoji = emoji,
                myColor = myColor,
                roomId = roomCode,
                sharingOn = true,
                offlineMode = false,
                myJoinedAt = joinedAt,
                firstFix = true,
            )
        }

        return try {
            firebaseRepo.writePresenceWithAntiGhost(
                roomId = roomCode,
                memberId = myId,
                name = name,
                emoji = emoji,
                color = myColor,
                sharing = true,
                lat = null,
                lng = null,
                joinedAt = joinedAt,
                deviceId = deviceId,
            )
            prefsRepo.saveUserOnJoin(name = name, emoji = emoji, color = myColor, roomCode = roomCode)
            stateHolder.update {
                val self = MemberData(
                    name = name,
                    emoji = emoji,
                    color = myColor,
                    sharing = true,
                    joinedAt = joinedAt,
                    deviceId = deviceId,
                )
                val members = mapOf(myId to self)
                it.copy(
                    members = members,
                    memberNumbers = computeMemberNumbers(members),
                    isSessionActive = true,
                    connected = true,
                )
            }
            attachOnlineListeners(roomCode, myId, deviceId)
            true
        } catch (_: Exception) {
            // Rollback state on timeout/failure (anti-ghost already queued inside repo)
            stateHolder.update {
                it.copy(
                    myId = null,
                    roomId = null,
                    myJoinedAt = null,
                    isSessionActive = false,
                )
            }
            toastController.pushToast(
                context.getString(R.string.toast_err_no_internet),
                ToastType.ERROR,
            )
            false
        }
    }

    fun startOfflineNav(emoji: String) {
        val myId = RoomCodeUtil.genId()
        val myColor = RoomCodeUtil.pickRandomColor()
        val joinedAt = System.currentTimeMillis()
        val self = MemberData(
            name = AppConstants.OFFLINE_SELF_NAME,
            emoji = emoji,
            color = myColor,
            sharing = true,
            joinedAt = joinedAt,
        )
        val members = mapOf(myId to self)

        stateHolder.update {
            it.copy(
                myId = myId,
                myName = AppConstants.OFFLINE_SELF_NAME,
                myEmoji = emoji,
                myColor = myColor,
                roomId = null,
                sharingOn = true,
                offlineMode = true,
                myJoinedAt = joinedAt,
                firstFix = true,
                members = members,
                memberNumbers = computeMemberNumbers(members),
                lastKnownPositions = emptyMap(),
                connected = true,
                isSessionActive = true,
            )
        }
    }

    fun startLocationTrackingWithPermission(hasLocationPermission: Boolean) {
        val session = stateHolder.state.value
        if (!session.isSessionActive) return

        if (hasLocationPermission) {
            LocationTrackingService.start(context)
            locationTracker.startRealTracking(
                onFix = ::handleLocationFix,
                onCompassHeading = ::handleCompassHeading,
            )
        } else {
            // Android 14+ guard: Demo Mode runs in-process without ForegroundService
            LocationTrackingService.stop(context)
            if (session.offlineMode) {
                locationTracker.startDemoMode(
                    scope = appScope,
                    onFix = ::handleLocationFix,
                )
            } else {
                // Never share simulated positions with other room members
                locationTracker.stopAll()
                toastController.pushToast(
                    context.getString(R.string.toast_err_location_denied),
                    ToastType.ERROR,
                )
            }
        }
    }

    private fun attachOnlineListeners(roomId: String, myId: String, deviceId: String) {
        sessionJob?.cancel()
        isFirstSnapshot = true
        previousConnected = true

        sessionJob = appScope.launch {
            launch {
                firebaseRepo.observeMembers(roomId).collect { incoming ->
                    val wasFirst = isFirstSnapshot
                    isFirstSnapshot = false
                    val current = stateHolder.state.value
                    val prevMembers = current.members
                    val nextLastKnown = current.lastKnownPositions.toMutableMap()

                    // Detect departures
                    for ((uid, oldMember) in prevMembers) {
                        if (uid != myId && uid !in incoming) {
                            toastController.pushToast(
                                context.getString(R.string.toast_member_left, oldMember.emoji, oldMember.name),
                                ToastType.INFO,
                            )
                            nextLastKnown.remove(uid)
                        }
                    }

                    // Detect arrivals & update lastKnown
                    for ((uid, member) in incoming) {
                        if (!wasFirst && uid != myId && uid !in prevMembers) {
                            toastController.pushToast(
                                context.getString(R.string.toast_member_joined, member.emoji, member.name),
                                ToastType.SUCCESS,
                            )
                        }
                        if (member.lat != null && member.lng != null) {
                            nextLastKnown[uid] = LastKnownPosition(
                                lat = member.lat,
                                lng = member.lng,
                                name = member.name,
                                emoji = member.emoji,
                                color = member.color,
                            )
                        }
                    }

                    stateHolder.update { state ->
                        val stillFollowed = state.followedUid?.takeIf { it in incoming }
                        state.copy(
                            members = incoming,
                            memberNumbers = computeMemberNumbers(incoming),
                            lastKnownPositions = nextLastKnown,
                            followedUid = stillFollowed,
                        )
                    }
                }
            }

            launch {
                firebaseRepo.observeConnected().collect { isConnected ->
                    val wasOffline = !previousConnected
                    previousConnected = isConnected
                    stateHolder.update { it.copy(connected = isConnected) }

                    if (isConnected && wasOffline) {
                        val s = stateHolder.state.value
                        if (s.isSessionActive && !s.offlineMode) {
                            try {
                                firebaseRepo.writePresenceWithAntiGhost(
                                    roomId = roomId,
                                    memberId = myId,
                                    name = s.myName.orEmpty(),
                                    emoji = s.myEmoji,
                                    color = s.myColor,
                                    sharing = s.sharingOn,
                                    lat = s.myLat,
                                    lng = s.myLng,
                                    joinedAt = s.myJoinedAt,
                                    deviceId = deviceId,
                                )
                            } catch (_: Exception) {
                                // Will retry on next reconnect
                            }
                        }
                    }
                }
            }

            launch {
                networkMonitor.observeIsOnline().collect { osOnline ->
                    if (osOnline && !stateHolder.state.value.connected) {
                        firebaseRepo.goOnline()
                    }
                }
            }
        }
    }

    private fun handleLocationFix(fix: LocationFix) {
        val current = stateHolder.state.value
        if (!current.isSessionActive) return
        // A demo loop left over from an offline session must not reach an online room
        if (!current.offlineMode && locationTracker.isRunningDemo) return

        val accuracyRounded = fix.accuracyMeters.roundToInt()
        val accuracyStr = "±$accuracyRounded m"
        val accuracyLevel = accuracyLevelFor(fix.accuracyMeters)

        val tracker = locationTracker.headingTracker
        val moving = tracker.updateMovingState(fix.speedMps)
        val travelHeading = tracker.resolveTravelHeading(fix.lat, fix.lng, fix.bearingDeg)
        val updatedHeading = if (moving && travelHeading != null) {
            tracker.smoothCircular(travelHeading)
        } else {
            current.myHeading
        }

        // Always update accuracy, speed, and heading
        stateHolder.update {
            it.copy(
                accuracyStr = accuracyStr,
                accuracyLevel = accuracyLevel,
                mySpeed = fix.speedMps,
                myHeading = updatedHeading,
            )
        }

        // Keputusan #4: Freeze local myLat/myLng & stop server updates when sharingOn == false
        if (!stateHolder.state.value.sharingOn) return

        val myId = current.myId
        val wasFirstFix = current.firstFix

        stateHolder.update { state ->
            val updatedMembers = if (myId != null) {
                val existing = state.members[myId] ?: MemberData(
                    name = state.myName.orEmpty(),
                    emoji = state.myEmoji,
                    color = state.myColor,
                    sharing = state.sharingOn,
                    joinedAt = state.myJoinedAt,
                    deviceId = deviceIdCache,
                )
                state.members + (myId to existing.copy(lat = fix.lat, lng = fix.lng))
            } else {
                state.members
            }

            val updatedLastKnown = if (myId != null) {
                state.lastKnownPositions + (
                    myId to LastKnownPosition(
                        lat = fix.lat,
                        lng = fix.lng,
                        name = state.myName.orEmpty(),
                        emoji = state.myEmoji,
                        color = state.myColor,
                    )
                    )
            } else {
                state.lastKnownPositions
            }

            state.copy(
                myLat = fix.lat,
                myLng = fix.lng,
                firstFix = false,
                members = updatedMembers,
                lastKnownPositions = updatedLastKnown,
            )
        }

        if (wasFirstFix) {
            stateHolder.emitCamera(
                MapCameraCommand.FlyTo(
                    target = LatLngPoint(fix.lat, fix.lng),
                    durationMs = AppConstants.FLY_TO_DURATION_MS,
                ),
            )
        } else if (stateHolder.state.value.navMode) {
            stateHolder.emitCamera(
                MapCameraCommand.EaseTo(
                    target = LatLngPoint(fix.lat, fix.lng),
                    bearing = stateHolder.state.value.myHeading ?: 0f,
                    pitch = AppConstants.NAV_MODE_PITCH,
                    durationMs = AppConstants.MARKER_ANIMATION_DURATION_MS.toInt(),
                ),
            )
        }

        if (!current.offlineMode && current.roomId != null && myId != null) {
            firebaseRepo.updateLocation(current.roomId, myId, fix.lat, fix.lng)
        }

        routeController.maybeRecalculateRoute()
    }

    private fun handleCompassHeading(compassDeg: Float) {
        if (!stateHolder.state.value.isSessionActive) return
        if (locationTracker.headingTracker.isCurrentlyMoving()) return
        stateHolder.update { it.copy(myHeading = compassDeg) }
    }

    fun toggleSharing() {
        val s = stateHolder.state.value
        if (s.offlineMode) return
        val next = !s.sharingOn
        stateHolder.update { state ->
            val updatedMembers = state.myId?.let { id ->
                state.members[id]?.let { me ->
                    state.members + (id to me.copy(sharing = next))
                }
            } ?: state.members
            state.copy(sharingOn = next, members = updatedMembers)
        }
        val roomId = s.roomId
        val myId = s.myId
        if (roomId != null && myId != null) {
            firebaseRepo.setSharing(roomId, myId, next)
        }
    }

    fun toggleLabels() {
        stateHolder.update { it.copy(showLabels = !it.showLabels) }
    }

    fun toggleMembersCollapsed() {
        stateHolder.update { it.copy(membersCollapsed = !it.membersCollapsed) }
    }

    fun toggleNavMode() {
        val next = !stateHolder.state.value.navMode
        stateHolder.update { it.copy(navMode = next) }
        if (next) {
            stateHolder.emitCamera(MapCameraCommand.NavZoom)
        } else {
            stateHolder.emitCamera(MapCameraCommand.ResetCompass)
        }
    }

    fun followMember(uid: String) {
        val s = stateHolder.state.value
        if (s.followedUid == uid) {
            stateHolder.update { it.copy(followedUid = null) }
            return
        }
        val target = s.members[uid] ?: return
        val lat = target.lat ?: return
        val lng = target.lng ?: return
        stateHolder.update { it.copy(followedUid = uid) }
        stateHolder.emitCamera(
            MapCameraCommand.FlyTo(
                target = LatLngPoint(lat, lng),
                durationMs = AppConstants.FLY_TO_DURATION_MS,
            ),
        )
    }

    fun clearFollow() {
        if (stateHolder.state.value.followedUid != null) {
            stateHolder.update { it.copy(followedUid = null) }
        }
    }

    fun fitAllMembers() {
        val s = stateHolder.state.value
        val points = mutableListOf<LatLngPoint>()
        s.lastKnownPositions.values.forEach { points.add(LatLngPoint(it.lat, it.lng)) }
        if (s.myLat != null && s.myLng != null) {
            points.add(LatLngPoint(s.myLat, s.myLng))
        }
        if (points.isNotEmpty()) {
            stateHolder.emitCamera(MapCameraCommand.FitAll(points))
        }
    }

    suspend fun performLogout(stopService: Boolean = true) {
        val s = stateHolder.state.value
        sessionJob?.cancel()
        sessionJob = null
        locationTracker.stopAll()
        if (stopService) {
            LocationTrackingService.stop(context)
        }
        routeController.clearRoute()

        if (!s.offlineMode && s.roomId != null && s.myId != null) {
            firebaseRepo.removePresence(s.roomId, s.myId)
        }
        prefsRepo.clearSavedRoom()
        stateHolder.resetSessionKeepingPreferences()
    }
}
