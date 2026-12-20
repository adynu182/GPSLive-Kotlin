package com.adynu.GPSLiveTrackerRN.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.adynu.GPSLiveTrackerRN.core.constants.AppConstants
import com.adynu.GPSLiveTrackerRN.core.util.RoomCodeUtil

enum class ThemeMode(val storageValue: String) {
    LIGHT("light"),
    DARK("dark"),
}

fun resolveInitialTheme(savedTheme: String?, isSystemDark: Boolean): ThemeMode =
    when (savedTheme) {
        "dark" -> ThemeMode.DARK
        "light" -> ThemeMode.LIGHT
        else -> if (isSystemDark) ThemeMode.DARK else ThemeMode.LIGHT
    }

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF247066)): Color {
    val safe = RoomCodeUtil.safeColor(hex)
    return try {
        val value = safe.removePrefix("#").toLong(16) or 0xFF000000L
        Color(value.toInt())
    } catch (_: Exception) {
        fallback
    }
}

@Immutable
data class AppColors(
    val background: Color,
    val card: Color,
    val text: Color,
    val muted: Color,
    val primary: Color,
    val border: Color,
    val toolbarBg: Color,
    val overlay: Color,
    val toastBg: Color,
    val toastText: Color,
    val badgeOffline: Color,
    val isDark: Boolean,
    // Semantic constants shared across themes
    val onlineGreen: Color = Color(0xFF22C55E),
    val mediumAmber: Color = Color(0xFFF59E0B),
    val poorRed: Color = Color(0xFFEF4444),
    val offlineGray: Color = Color(0xFF9CA3AF),
    val routeBlue: Color = Color(0xFF4A90D9),
    val navArrowRed: Color = Color(0xFFB00A0A),
    val navArrowShadow: Color = Color(0xFF68D04B),
) {
    val mapStyleUrl: String
        get() = if (isDark) AppConstants.MAP_STYLE_DARK else AppConstants.MAP_STYLE_LIGHT
}

val LightAppColors = AppColors(
    background = Color(0xFFE5E6E8),
    card = Color(0xFFFFFFFF),
    text = Color(0xFF1A2524),
    muted = Color(0xFF6B7A7C),
    primary = Color(0xFF247066),
    border = Color(0xFFD1D5DB),
    toolbarBg = Color(0xEBFFFFFF),
    overlay = Color(0x73000000),
    toastBg = Color(0xFF1A2524),
    toastText = Color(0xFFE5E6E8),
    badgeOffline = Color(0xFFEF4444),
    isDark = false,
)

val DarkAppColors = AppColors(
    background = Color(0xFF111A1A),
    card = Color(0xFF1E2C2C),
    text = Color(0xFFE5E6E8),
    muted = Color(0xFF8FA6A4),
    primary = Color(0xFF2B9A9D),
    border = Color(0xFF2E4040),
    toolbarBg = Color(0xF0121C1C),
    overlay = Color(0xB3000000),
    toastBg = Color(0xFFE5E6E8),
    toastText = Color(0xFF1A2524),
    badgeOffline = Color(0xFFF87171),
    isDark = true,
)

val LocalAppColors = staticCompositionLocalOf { LightAppColors }

private val M3LightScheme = lightColorScheme(
    primary = LightAppColors.primary,
    onPrimary = Color.White,
    background = LightAppColors.background,
    onBackground = LightAppColors.text,
    surface = LightAppColors.card,
    onSurface = LightAppColors.text,
    surfaceVariant = LightAppColors.background,
    onSurfaceVariant = LightAppColors.muted,
    outline = LightAppColors.border,
    error = LightAppColors.badgeOffline,
)

private val M3DarkScheme = darkColorScheme(
    primary = DarkAppColors.primary,
    onPrimary = Color.White,
    background = DarkAppColors.background,
    onBackground = DarkAppColors.text,
    surface = DarkAppColors.card,
    onSurface = DarkAppColors.text,
    surfaceVariant = DarkAppColors.background,
    onSurfaceVariant = DarkAppColors.muted,
    outline = DarkAppColors.border,
    error = DarkAppColors.badgeOffline,
)

@Composable
fun GPSLiveTrackerTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val colors = if (themeMode == ThemeMode.DARK) DarkAppColors else LightAppColors
    val m3Scheme = if (themeMode == ThemeMode.DARK) M3DarkScheme else M3LightScheme

    CompositionLocalProvider(LocalAppColors provides colors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            content = content,
        )
    }
}
