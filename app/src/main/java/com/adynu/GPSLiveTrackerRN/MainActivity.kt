package com.adynu.GPSLiveTrackerRN

import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.adynu.GPSLiveTrackerRN.core.ui.theme.GPSLiveTrackerTheme
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import com.adynu.GPSLiveTrackerRN.domain.state.SessionController
import com.adynu.GPSLiveTrackerRN.domain.state.SessionStateHolder
import com.adynu.GPSLiveTrackerRN.domain.state.ToastQueueController
import com.adynu.GPSLiveTrackerRN.ui.components.ToastHost
import com.adynu.GPSLiveTrackerRN.ui.navigation.AppNavHost
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var sessionStateHolder: SessionStateHolder
    @Inject lateinit var sessionController: SessionController
    @Inject lateinit var toastController: ToastQueueController

    private var themeReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !themeReady }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isSystemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES

        lifecycleScope.launch {
            sessionController.initializeTheme(isSystemDark)
            themeReady = true
            handleDeepLinkIntent(intent)
        }

        setContent {
            val state by sessionStateHolder.state.collectAsState()
            GPSLiveTrackerTheme(themeMode = state.appTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AppNavHost(
                        isSessionActive = state.isSessionActive,
                        toastController = toastController,
                    )
                    ToastHost(
                        queue = state.toastQueue,
                        topOffsetDp = state.toastTopOffsetDp,
                        onDismiss = toastController::dismissCurrent,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isSystemDark = (newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        sessionController.syncSystemThemeIfNoOverride(isSystemDark)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val roomCode = RoomCodeUtil.parseRoomDeepLink(intent?.data) ?: return
        sessionController.handleIncomingRoomCode(roomCode)
    }
}
