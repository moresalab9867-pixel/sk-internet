package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.ThemeMode

@Immutable
data class SkExtraColors(
    val wifi: Color,
    val wifiContainer: Color,
    val mobile: Color,
    val mobileContainer: Color,
    val blocked: Color,
    val blockedContainer: Color,
    val liveCyan: Color,
    val cardBorder: Color
)

private val DarkExtraColors = SkExtraColors(
    wifi = SkEmerald,
    wifiContainer = SkEmeraldContainerDark,
    mobile = SkAmber,
    mobileContainer = SkAmberContainerDark,
    blocked = SkRose,
    blockedContainer = SkRoseContainerDark,
    liveCyan = SkCyan,
    cardBorder = Color(0xFF23324D)
)

private val LightExtraColors = SkExtraColors(
    wifi = SkEmeraldLight,
    wifiContainer = SkEmeraldContainerLight,
    mobile = SkAmberLight,
    mobileContainer = SkAmberContainerLight,
    blocked = SkRoseLight,
    blockedContainer = SkRoseContainerLight,
    liveCyan = SkPrimaryLight,
    cardBorder = Color(0xFFD5E1F0)
)

val LocalSkColors = staticCompositionLocalOf { DarkExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = SkCyan,
    onPrimary = SkNavyBg,
    primaryContainer = SkCyanContainerDark,
    onPrimaryContainer = SkCyan,
    secondary = SkEmerald,
    onSecondary = SkNavyBg,
    secondaryContainer = SkEmeraldContainerDark,
    onSecondaryContainer = SkEmerald,
    tertiary = SkAmber,
    onTertiary = SkNavyBg,
    tertiaryContainer = SkAmberContainerDark,
    onTertiaryContainer = SkAmber,
    error = SkRose,
    onError = Color.White,
    errorContainer = SkRoseContainerDark,
    onErrorContainer = SkRose,
    background = SkNavyBg,
    onBackground = SkTextPrimaryDark,
    surface = SkNavySurface,
    onSurface = SkTextPrimaryDark,
    surfaceVariant = SkNavySurfaceHigh,
    onSurfaceVariant = SkTextSecondaryDark,
    surfaceContainerLowest = SkNavyBg,
    surfaceContainerLow = Color(0xFF0E1626),
    surfaceContainer = SkNavySurface,
    surfaceContainerHigh = SkNavySurfaceHigh,
    surfaceContainerHighest = SkNavySurfaceHighest,
    outline = SkOutlineDark,
    outlineVariant = Color(0xFF1F2D47)
)

private val LightColorScheme = lightColorScheme(
    primary = SkPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = SkPrimaryContainerLight,
    onPrimaryContainer = Color(0xFF003651),
    secondary = SkEmeraldLight,
    onSecondary = Color.White,
    secondaryContainer = SkEmeraldContainerLight,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = SkAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = SkAmberContainerLight,
    onTertiaryContainer = Color(0xFF92400E),
    error = SkRoseLight,
    onError = Color.White,
    errorContainer = SkRoseContainerLight,
    onErrorContainer = Color(0xFF991B1B),
    background = SkLightBg,
    onBackground = SkTextPrimaryLight,
    surface = SkLightSurface,
    onSurface = SkTextPrimaryLight,
    surfaceVariant = SkLightSurfaceHigh,
    onSurfaceVariant = SkTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFE),
    surfaceContainer = SkLightSurface,
    surfaceContainerHigh = SkLightSurfaceHigh,
    surfaceContainerHighest = SkLightSurfaceHighest,
    outline = SkOutlineLight,
    outlineVariant = Color(0xFFDDE7F3)
)

val SkShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SkInternetTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) DarkColorScheme else LightColorScheme
    val extraColors = if (isDark) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalSkColors provides extraColors) {
        MaterialTheme(
            colorScheme = colors,
            typography = SkTypography,
            shapes = SkShapes,
            content = content
        )
    }
}
