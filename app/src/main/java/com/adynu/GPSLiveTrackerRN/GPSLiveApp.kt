package com.adynu.GPSLiveTrackerRN

import android.app.Application
import com.adynu.GPSLiveTrackerRN.service.TrackingNotificationHelper
import dagger.hilt.android.HiltAndroidApp
import org.maplibre.android.MapLibre
import javax.inject.Inject

@HiltAndroidApp
class GPSLiveApp : Application() {

    @Inject lateinit var notificationHelper: TrackingNotificationHelper

    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
        notificationHelper.ensureChannel()
    }
}
