package com.adynu.GPSLiveTrackerRN.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.adynu.GPSLiveTrackerRN.MainActivity
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.domain.state.SessionState
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrackingNotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val existing = manager.getNotificationChannel(AppConstants.NOTIFICATION_CHANNEL_ID)
            if (existing != null) return
            val channel = NotificationChannel(
                AppConstants.NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun build(state: SessionState): Notification {
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(context, LocationTrackingService::class.java).apply {
            action = LocationTrackingService.ACTION_STOP_TRACKING
        }
        val stopPendingIntent = PendingIntent.getService(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val title = if (state.offlineMode) {
            context.getString(R.string.notif_title_offline)
        } else {
            context.getString(R.string.notif_title_online)
        }

        val roomLabel = state.roomId.orEmpty()
        val text = when {
            state.offlineMode -> context.getString(R.string.notif_text_offline_nav)
            !state.connected -> context.getString(R.string.notif_text_online_offline, roomLabel)
            !state.sharingOn -> context.getString(R.string.notif_text_online_paused, roomLabel)
            else -> context.getString(R.string.notif_text_online_sharing, roomLabel)
        }

        return NotificationCompat.Builder(context, AppConstants.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_location)
            .setColor(ContextCompat.getColor(context, android.R.color.holo_green_dark))
            .setColorized(false)
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_stat_location,
                context.getString(R.string.notif_action_stop),
                stopPendingIntent,
            )
            .build()
    }

    fun update(state: SessionState) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.notify(AppConstants.NOTIFICATION_ID, build(state))
    }
}
