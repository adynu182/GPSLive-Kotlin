package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.LabelOff
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PortableWifiOff
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors
import com.adynu.GPSLiveTrackerRN.core.ui.theme.ThemeMode
import com.adynu.GPSLiveTrackerRN.domain.model.AccuracyLevel
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode

@Composable
fun Toolbar(
    accuracyStr: String,
    accuracyLevel: AccuracyLevel,
    offlineMode: Boolean,
    sharingOn: Boolean,
    routeMode: RouteMode,
    showLabels: Boolean,
    appTheme: ThemeMode,
    onToggleSharing: () -> Unit,
    onToggleRoute: () -> Unit,
    onFitAll: () -> Unit,
    onToggleLabels: () -> Unit,
    onToggleTheme: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val gpsColor = when (accuracyLevel) {
        AccuracyLevel.GOOD -> colors.onlineGreen
        AccuracyLevel.MEDIUM -> colors.mediumAmber
        AccuracyLevel.POOR -> colors.poorRed
    }

    Box(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.card,
                border = BorderStroke(1.5.dp, gpsColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(gpsColor, CircleShape),
                    )
                    Text(
                        text = accuracyStr,
                        color = colors.text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!offlineMode) {
                    ToolbarIconButton(
                        icon = if (sharingOn) Icons.Outlined.Sensors else Icons.Outlined.PortableWifiOff,
                        active = sharingOn,
                        contentDescription = stringResource(R.string.cd_toggle_sharing),
                        onClick = onToggleSharing,
                    )
                }

                val routeIcon = when (routeMode) {
                    RouteMode.IDLE -> Icons.Outlined.DirectionsCar
                    RouteMode.PICKING -> Icons.Outlined.LocationOn
                    RouteMode.ACTIVE -> Icons.Outlined.Close
                }
                ToolbarIconButton(
                    icon = routeIcon,
                    active = routeMode != RouteMode.IDLE,
                    contentDescription = stringResource(R.string.cd_toggle_route),
                    onClick = onToggleRoute,
                )

                ToolbarIconButton(
                    icon = Icons.Outlined.Visibility,
                    active = false,
                    contentDescription = stringResource(R.string.cd_fit_all),
                    onClick = onFitAll,
                )

                ToolbarIconButton(
                    icon = if (showLabels) Icons.AutoMirrored.Outlined.Label else Icons.AutoMirrored.Outlined.LabelOff,
                    active = !showLabels,
                    contentDescription = stringResource(R.string.cd_toggle_labels),
                    onClick = onToggleLabels,
                )

                ToolbarIconButton(
                    icon = if (appTheme == ThemeMode.DARK) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                    active = false,
                    contentDescription = stringResource(R.string.cd_toggle_theme),
                    onClick = onToggleTheme,
                )

                Spacer(modifier = Modifier.width(4.dp))

                ToolbarIconButton(
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    active = false,
                    tint = colors.poorRed,
                    contentDescription = stringResource(R.string.cd_logout),
                    onClick = onLogoutClick,
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconButton(
    icon: ImageVector,
    active: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color? = null,
) {
    val colors = LocalAppColors.current
    val resolvedTint = tint ?: if (active) colors.primary else colors.text
    val bg = if (active) colors.primary.copy(alpha = 0x20 / 255f) else Color.Transparent

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(23.dp),
        )
    }
}
