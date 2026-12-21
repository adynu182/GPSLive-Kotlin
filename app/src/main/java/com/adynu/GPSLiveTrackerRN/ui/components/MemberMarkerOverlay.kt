package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adynu.GPSLiveTrackerRN.core.math.rememberSmoothedPosition
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors
import com.adynu.GPSLiveTrackerRN.core.ui.theme.parseHexColor
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.RouteDest
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

@Composable
fun MemberMarkerOverlay(
    map: MapLibreMap,
    cameraTick: Int,
    members: Map<String, MemberData>,
    memberNumbers: Map<String, Int>,
    myId: String?,
    myHeading: Float?,
    navMode: Boolean,
    showLabels: Boolean,
    routeMode: RouteMode,
    routeDest: RouteDest?,
    onMarkerClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Reference cameraTick so projection recalculates smoothly on every camera move
    @Suppress("UNUSED_VARIABLE")
    val tick = cameraTick
    val colors = LocalAppColors.current

    Box(modifier = modifier.fillMaxSize()) {
        // Route destination pin
        if (routeMode == RouteMode.ACTIVE && routeDest != null) {
            val screen = remember(map, tick, routeDest) {
                map.projection.toScreenLocation(LatLng(routeDest.lat, routeDest.lng))
            }
            var pinW by remember { mutableIntStateOf(0) }
            var pinH by remember { mutableIntStateOf(0) }
            Box(
                modifier = Modifier
                    .onSizeChanged {
                        pinW = it.width
                        pinH = it.height
                    }
                    .graphicsLayer {
                        translationX = screen.x - pinW / 2f
                        translationY = screen.y - pinH / 2f
                    }
                    .size(32.dp)
                    .shadow(4.dp, CircleShape)
                    .background(colors.poorRed, CircleShape)
                    .border(2.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "📍",
                    fontSize = 16.sp,
                    style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
                )
            }
        }

        // Member markers
        members.forEach { (uid, member) ->
            val lat = member.lat ?: return@forEach
            val lng = member.lng ?: return@forEach
            key(uid) {
                val smoothed by rememberSmoothedPosition(lat, lng)
                val screen = map.projection.toScreenLocation(LatLng(smoothed.lat, smoothed.lng))
                val isMe = uid == myId
                val isNavSelf = isMe && navMode
                val isOnline = member.sharing
                val memberColor = if (isOnline) parseHexColor(member.color, colors.primary) else colors.offlineGray
                val num = memberNumbers[uid] ?: 0
                // rotationZ is screen-relative: subtract the map bearing, which nav mode sets to myHeading
                val arrowRotation = if (isMe) (myHeading ?: 0f) - map.cameraPosition.bearing.toFloat() else 0f

                var markerW by remember { mutableIntStateOf(0) }
                var markerH by remember { mutableIntStateOf(0) }

                Box(
                    modifier = Modifier
                        .onSizeChanged {
                            markerW = it.width
                            markerH = it.height
                        }
                        .graphicsLayer {
                            translationX = screen.x - markerW / 2f
                            translationY = screen.y - (if (isNavSelf) markerH / 2f else markerH * 0.45f)
                            clip = false
                        }
                        .clickable { onMarkerClick(uid) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isNavSelf) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .graphicsLayer { rotationZ = arrowRotation },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Navigation,
                                contentDescription = member.name,
                                tint = colors.navArrowShadow.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(40.dp)
                                    .offset(x = 1.dp, y = 2.dp),
                            )
                            Icon(
                                imageVector = Icons.Filled.Navigation,
                                contentDescription = member.name,
                                tint = colors.navArrowRed,
                                modifier = Modifier.size(38.dp),
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .shadow(5.dp, CircleShape)
                                        .background(colors.card, CircleShape)
                                        .border(3.dp, memberColor, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = member.emoji,
                                        fontSize = 19.sp,
                                        modifier = Modifier.alpha(if (isOnline) 1f else 0.55f),
                                        style = TextStyle(
                                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                                        ),
                                    )
                                }
                                if (num > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.TopEnd)
                                            .background(memberColor, CircleShape)
                                            .border(1.5.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$num",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            style = TextStyle(
                                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                                            ),
                                        )
                                    }
                                }
                            }
                            if (showLabels && member.name.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = colors.card,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.padding(top = 3.dp),
                                ) {
                                    Text(
                                        text = member.name,
                                        color = if (isOnline) colors.text else colors.muted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
