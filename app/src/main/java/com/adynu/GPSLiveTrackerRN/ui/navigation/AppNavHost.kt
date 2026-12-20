package com.adynu.GPSLiveTrackerRN.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.adynu.GPSLiveTrackerRN.domain.state.ToastQueueController
import com.adynu.GPSLiveTrackerRN.ui.screens.join.JoinScreen
import com.adynu.GPSLiveTrackerRN.ui.screens.tracker.TrackerScreen
import kotlin.math.max

object AppRoutes {
    const val JOIN = "join"
    const val TRACKER = "tracker"
}

@Composable
fun AppNavHost(
    isSessionActive: Boolean,
    toastController: ToastQueueController,
) {
    val navController = rememberNavController()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val baseTopDp = max(statusBarTop.value, 16f).toInt()

    LaunchedEffect(isSessionActive, baseTopDp) {
        val currentRoute = navController.currentDestination?.route
        if (isSessionActive) {
            toastController.setTopOffsetDp(baseTopDp + 56 + 8)
            if (currentRoute != AppRoutes.TRACKER) {
                navController.navigate(AppRoutes.TRACKER) {
                    popUpTo(AppRoutes.JOIN) { inclusive = true }
                    launchSingleTop = true
                }
            }
        } else {
            toastController.setTopOffsetDp(baseTopDp + 8)
            if (currentRoute != AppRoutes.JOIN && currentRoute != null) {
                navController.navigate(AppRoutes.JOIN) {
                    popUpTo(AppRoutes.TRACKER) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (isSessionActive) AppRoutes.TRACKER else AppRoutes.JOIN,
    ) {
        composable(AppRoutes.JOIN) {
            JoinScreen()
        }
        composable(AppRoutes.TRACKER) {
            TrackerScreen()
        }
    }
}
