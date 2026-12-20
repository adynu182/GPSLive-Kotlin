package com.adynu.GPSLiveTrackerRN.domain.model

data class MemberData(
    val name: String = "",
    val emoji: String = "🧑",
    val color: String = "#247066",
    val sharing: Boolean = true,
    val lat: Double? = null,
    val lng: Double? = null,
    val ts: Long? = null,
    val joinedAt: Long? = null,
    val deviceId: String? = null,
)

data class LastKnownPosition(
    val lat: Double,
    val lng: Double,
    val name: String,
    val emoji: String,
    val color: String,
)

fun computeMemberNumbers(members: Map<String, MemberData>): Map<String, Int> =
    members.entries
        .sortedWith(
            compareBy<Map.Entry<String, MemberData>> { it.value.joinedAt ?: 0L }
                .thenBy { it.key },
        )
        .mapIndexed { index, entry -> entry.key to (index + 1) }
        .toMap()
