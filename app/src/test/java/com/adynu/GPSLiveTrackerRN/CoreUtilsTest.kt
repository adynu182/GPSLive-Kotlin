package com.adynu.GPSLiveTrackerRN

import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.ui.theme.ThemeMode
import com.adynu.GPSLiveTrackerRN.core.ui.theme.resolveInitialTheme
import com.adynu.GPSLiveTrackerRN.core.util.Formatters
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreUtilsTest {

    @Test
    fun genRoomCode_hasLength6_andExcludesAmbiguousChars() {
        val forbidden = setOf('I', 'O', '0', '1')
        repeat(200) {
            val code = RoomCodeUtil.genRoomCode()
            assertEquals(6, code.length)
            code.forEach { ch ->
                assertFalse("Forbidden char $ch in $code", ch in forbidden)
                assertTrue(ch in AppConstants.ROOM_CODE_ALPHABET)
            }
        }
    }

    @Test
    fun sanitizeRoomCode_uppercasesStripsSymbolsAndCapsLength() {
        assertEquals("AB12CD", RoomCodeUtil.sanitizeRoomCode("ab-12 cd!", maxLen = 6))
        assertEquals("ABCDEF1234", RoomCodeUtil.sanitizeRoomCode("abcdef123456", maxLen = 10))
        assertEquals("", RoomCodeUtil.sanitizeRoomCode(null))
    }

    @Test
    fun parseRoomDeepLinkQuery_sanitizesOrReturnsNull() {
        assertEquals("AB12CD", RoomCodeUtil.parseRoomDeepLinkQuery("ab12cd"))
        assertEquals("XYZ987", RoomCodeUtil.parseRoomDeepLinkQuery("xyz-98765"))
        assertNull(RoomCodeUtil.parseRoomDeepLinkQuery(null))
        assertNull(RoomCodeUtil.parseRoomDeepLinkQuery("!!!"))
    }

    @Test
    fun safeColor_validatesHexAndFallsBackToDefault() {
        assertEquals("#187a7d", RoomCodeUtil.safeColor("#187a7d"))
        assertEquals("#ABCDEF", RoomCodeUtil.safeColor("#ABCDEF"))
        assertEquals(AppConstants.DEFAULT_COLOR, RoomCodeUtil.safeColor("red"))
        assertEquals(AppConstants.DEFAULT_COLOR, RoomCodeUtil.safeColor("#12345"))
        assertEquals(AppConstants.DEFAULT_COLOR, RoomCodeUtil.safeColor(null))
    }

    @Test
    fun pickRandomColor_avoidsUsedColorsAndFallsBackWhenFull() {
        val used = AppConstants.COLORS.dropLast(1)
        val expected = AppConstants.COLORS.last()
        assertEquals(expected, RoomCodeUtil.pickRandomColor(used))

        val pickedWhenFull = RoomCodeUtil.pickRandomColor(AppConstants.COLORS)
        assertTrue(pickedWhenFull in AppConstants.COLORS)
    }

    @Test
    fun formatters_formatDistanceDurationAndShareText() {
        assertEquals("999 m", Formatters.fmtDist(999.0))
        assertEquals("1.0 km", Formatters.fmtDist(1000.0))
        assertEquals("2.5 km", Formatters.fmtDist(2450.0))

        assertEquals("2 menit", Formatters.fmtDuration(90.0))
        assertEquals("1 jam 2 menit", Formatters.fmtDuration(3700.0))

        val share = Formatters.buildShareText("AB2C9K")
        assertTrue(share.contains("AB2C9K"))
        assertTrue(share.contains("https://gps-live-tracker.vercel.app/?room=AB2C9K"))
    }

    @Test
    fun resolveInitialTheme_followsSystemWhenNullAndRespectsOverride() {
        assertEquals(ThemeMode.DARK, resolveInitialTheme(null, isSystemDark = true))
        assertEquals(ThemeMode.LIGHT, resolveInitialTheme(null, isSystemDark = false))
        assertEquals(ThemeMode.LIGHT, resolveInitialTheme("light", isSystemDark = true))
        assertEquals(ThemeMode.DARK, resolveInitialTheme("dark", isSystemDark = false))
    }
}
