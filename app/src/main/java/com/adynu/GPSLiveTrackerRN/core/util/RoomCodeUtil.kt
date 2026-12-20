package com.adynu.GPSLiveTrackerRN.core.util

import android.net.Uri
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import kotlin.random.Random

object RoomCodeUtil {
    private val HEX_COLOR_REGEX = Regex("^#[0-9a-fA-F]{6}$")
    private val SANITIZE_REGEX = Regex("[^A-Z0-9]")
    private const val BASE36_CHARS = "0123456789abcdefghijklmnopqrstuvwxyz"

    fun genRoomCode(random: Random = Random.Default): String = buildString(AppConstants.ROOM_CODE_LENGTH) {
        repeat(AppConstants.ROOM_CODE_LENGTH) {
            append(AppConstants.ROOM_CODE_ALPHABET[random.nextInt(AppConstants.ROOM_CODE_ALPHABET.length)])
        }
    }

    fun sanitizeRoomCode(raw: String?, maxLen: Int = 10): String =
        raw.orEmpty().uppercase().replace(SANITIZE_REGEX, "").take(maxLen)

    fun genId(length: Int = 8, random: Random = Random.Default): String = buildString(length) {
        repeat(length) {
            append(BASE36_CHARS[random.nextInt(BASE36_CHARS.length)])
        }
    }

    fun safeColor(c: String?): String =
        if (c != null && HEX_COLOR_REGEX.matches(c)) c else AppConstants.DEFAULT_COLOR

    fun pickRandomColor(
        usedColors: Collection<String> = emptyList(),
        random: Random = Random.Default,
    ): String {
        val usedSet = usedColors.toSet()
        val available = AppConstants.COLORS.filter { it !in usedSet }
        val pool = available.ifEmpty { AppConstants.COLORS }
        return pool[random.nextInt(pool.size)]
    }

    fun parseRoomDeepLink(uri: Uri?): String? {
        if (uri == null) return null
        val raw = uri.getQueryParameter("room") ?: return null
        val sanitized = sanitizeRoomCode(raw, maxLen = AppConstants.ROOM_CODE_LENGTH)
        return sanitized.takeIf { it.isNotEmpty() }
    }

    /**
     * Pure JVM overload for unit testing without Robolectric.
     */
    fun parseRoomDeepLinkQuery(rawRoomParam: String?): String? {
        if (rawRoomParam == null) return null
        val sanitized = sanitizeRoomCode(rawRoomParam, maxLen = AppConstants.ROOM_CODE_LENGTH)
        return sanitized.takeIf { it.isNotEmpty() }
    }
}
