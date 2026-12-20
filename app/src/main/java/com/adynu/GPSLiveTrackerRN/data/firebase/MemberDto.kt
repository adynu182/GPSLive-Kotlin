package com.adynu.GPSLiveTrackerRN.data.firebase

import androidx.annotation.Keep
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import com.adynu.GPSLiveTrackerRN.domain.model.MemberData

@Keep
data class MemberDto(
    var name: String? = null,
    var emoji: String? = null,
    var color: String? = null,
    var sharing: Boolean? = null,
    var lat: Double? = null,
    var lng: Double? = null,
    var ts: Long? = null,
    var joinedAt: Long? = null,
    var deviceId: String? = null,
) {
    fun toDomain(): MemberData = MemberData(
        name = name.orEmpty(),
        emoji = emoji ?: "🧑",
        color = RoomCodeUtil.safeColor(color),
        sharing = sharing ?: true,
        lat = lat,
        lng = lng,
        ts = ts,
        joinedAt = joinedAt,
        deviceId = deviceId,
    )
}
