package com.adynu.GPSLiveTrackerRN.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adynu.GPSLiveTrackerRN.R
import com.adynu.GPSLiveTrackerRN.core.ui.theme.LocalAppColors
import com.adynu.GPSLiveTrackerRN.core.ui.theme.parseHexColor
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData

@Composable
fun MembersList(
    members: Map<String, MemberData>,
    memberNumbers: Map<String, Int>,
    myId: String?,
    followedUid: String?,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onSelectMember: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val sorted = members.entries.sortedBy { memberNumbers[it.key] ?: Int.MAX_VALUE }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.toolbarBg,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 10.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(bottom = if (collapsed) 0.dp else 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleCollapsed)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.members_title),
                        color = colors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Box(
                        modifier = Modifier
                            .background(colors.primary, RoundedCornerShape(10.dp))
                            .padding(horizontal = 7.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = "${members.size}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Text(
                    text = if (collapsed) "▼" else "▲",
                    color = colors.muted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (!collapsed) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(sorted, key = { it.key }) { (uid, member) ->
                        val isMe = uid == myId
                        val isFollowed = uid == followedUid
                        val isOnline = member.sharing && member.lat != null && member.lng != null
                        val memberColor = parseHexColor(member.color, colors.primary)
                        val bgAlpha = if (isFollowed) 0x33 / 255f else 0x14 / 255f
                        val num = memberNumbers[uid] ?: 0
                        val suffix = buildString {
                            if (isMe) append(stringResource(R.string.members_suffix_me))
                            if (isFollowed) append(stringResource(R.string.members_suffix_follow))
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = memberColor.copy(alpha = bgAlpha),
                            border = BorderStroke(
                                width = 1.5.dp,
                                color = if (isFollowed) memberColor else memberColor.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onSelectMember(uid) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Box(modifier = Modifier.size(24.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .alpha(if (isOnline) 1f else 0.5f)
                                            .background(memberColor, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "$num",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .align(Alignment.BottomEnd)
                                            .offset(x = 1.dp, y = 1.dp)
                                            .background(
                                                if (isOnline) colors.onlineGreen else colors.offlineGray,
                                                CircleShape,
                                            )
                                            .border(1.5.dp, Color.White, CircleShape),
                                    )
                                }
                                Text(
                                    text = "${member.emoji} ${member.name}$suffix",
                                    color = if (isOnline) colors.text else colors.muted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
