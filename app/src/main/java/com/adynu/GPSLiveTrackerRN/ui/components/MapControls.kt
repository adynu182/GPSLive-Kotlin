package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors

@Composable
fun MapControls(
    navMode: Boolean,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetCompass: () -> Unit,
    onToggleNavMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val zoomInDesc = stringResource(R.string.cd_zoom_in)
    val zoomOutDesc = stringResource(R.string.cd_zoom_out)
    val compassDesc = stringResource(R.string.cd_reset_compass)
    val navDesc = stringResource(R.string.cd_toggle_nav_mode)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.toolbarBg,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 5.dp,
        modifier = modifier.width(60.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(onClick = onZoomIn)
                    .semantics { contentDescription = zoomInDesc },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "＋",
                    color = colors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp,
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.border,
                modifier = Modifier.fillMaxWidth(0.7f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(onClick = onZoomOut)
                    .semantics { contentDescription = zoomOutDesc },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "－",
                    color = colors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 22.sp,
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.border,
                modifier = Modifier.fillMaxWidth(0.7f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(onClick = onResetCompass)
                    .semantics { contentDescription = compassDesc },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = compassDesc,
                    tint = colors.text,
                    modifier = Modifier.size(22.dp),
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.border,
                modifier = Modifier.fillMaxWidth(0.7f),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(if (navMode) colors.primary.copy(alpha = 0x20 / 255f) else colors.toolbarBg.copy(alpha = 0f))
                    .clickable(onClick = onToggleNavMode)
                    .semantics { contentDescription = navDesc },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (navMode) Icons.Filled.Navigation else Icons.Outlined.Navigation,
                    contentDescription = navDesc,
                    tint = if (navMode) colors.primary else colors.text,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
