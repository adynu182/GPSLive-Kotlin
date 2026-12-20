package com.adynu.GPSLiveTrackerRN.service

import android.Manifest
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.domain.state.SessionController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionStateHolder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class LocationTrackingService : Service() {

    @Inject lateinit var notificationHelper: TrackingNotificationHelper
    @Inject lateinit var stateHolder: SessionStateHolder
    @Inject lateinit var sessionController: SessionController

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        notificationHelper.ensureChannel()

        serviceScope.launch {
            stateHolder.state
                .map { s ->
                    NotificationSnapshot(
                        isSessionActive = s.isSessionActive,
                        roomId = s.roomId,
                        offlineMode = s.offlineMode,
                        sharingOn = s.sharingOn,
                        connected = s.connected,
                    )
                }
                .distinctUntilChanged()
                .collect { snap ->
                    if (snap.isSessionActive) {
                        notificationHelper.update(stateHolder.state.value)
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_TRACKING) {
            serviceScope.launch {
                sessionController.performLogout(stopService = false)
                stopForegroundCompat()
                stopSelf()
            }
            return START_NOT_STICKY
        }

        if (!hasLocationPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = notificationHelper.build(stateHolder.state.value)
        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(
                this,
                AppConstants.NOTIFICATION_ID,
                notification,
                serviceType,
            )
        } catch (_: SecurityException) {
            stopSelf()
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    private data class NotificationSnapshot(
        val isSessionActive: Boolean,
        val roomId: String?,
        val offlineMode: Boolean,
        val sharingOn: Boolean,
        val connected: Boolean,
    )

    companion object {
        const val ACTION_START_TRACKING = "com.adynu.GPSLiveTrackerRN.action.START_TRACKING"
        const val ACTION_STOP_TRACKING = "com.adynu.GPSLiveTrackerRN.action.STOP_TRACKING"

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        fun start(context: Context) {
            if (!hasLocationPermission(context)) return
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START_TRACKING
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LocationTrackingService::class.java))
        }
    }
}
