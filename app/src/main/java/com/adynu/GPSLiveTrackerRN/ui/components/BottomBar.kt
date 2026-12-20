package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.math.GeoMath
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors
import com.adynu.GPSLiveTrackerRN.core.ui.theme.parseHexColor
import com.adynu.GPSLiveTrackerRN.core.util.Formatters
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData
import com.adynu.GPSLiveTrackerRN.domain.model.RouteInfo
import com.adynu.GPSLiveTrackerRN.domain.model.RouteMode

@Composable
fun BottomBar(
    myId: String?,
    myLat: Double?,
    myLng: Double?,
    members: Map<String, MemberData>,
    followedUid: String?,
    routeMode: RouteMode,
    routeInfo: RouteInfo?,
    isRouteLoading: Boolean,
    onSelectMember: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current

    val showRouteChip = routeMode == RouteMode.ACTIVE && (routeInfo != null || isRouteLoading)
    val others = members.entries.filter { (uid, m) ->
        uid != myId && m.sharing && m.lat != null && m.lng != null
    }

    if (!showRouteChip && (myLat == null || myLng == null)) return

    Box(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = colors.border)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (showRouteChip) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.primary.copy(alpha = 0x20 / 255f),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isRouteLoading && routeInfo == null) {
                            CircularProgressIndicator(
                                color = colors.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = stringResource(R.string.bottom_route_title),
                                color = colors.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else if (routeInfo != null) {
                            Icon(
                                imageVector = Icons.Outlined.DirectionsCar,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = stringResource(R.string.bottom_route_title),
                                color = colors.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${Formatters.fmtDist(routeInfo.distanceMeters)} · ${Formatters.fmtDuration(routeInfo.durationSeconds)}",
                                color = colors.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            } else if (others.isEmpty()) {
                Text(
                    text = stringResource(R.string.bottom_empty),
                    color = colors.muted,
                    fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(others, key = { it.key }) { (uid, member) ->
                        val dist = GeoMath.haversine(myLat!!, myLng!!, member.lat!!, member.lng!!)
                        val isFollowed = uid == followedUid
                        val memberColor = parseHexColor(member.color, colors.primary)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isFollowed) memberColor.copy(alpha = 0.2f) else colors.card,
                            border = BorderStroke(1.dp, if (isFollowed) memberColor else colors.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectMember(uid) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(memberColor, CircleShape),
                                )
                                Text(
                                    text = "${member.emoji} ${member.name}",
                                    color = colors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = Formatters.fmtDist(dist),
                                    color = colors.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
