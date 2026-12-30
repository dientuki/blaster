package com.dientuki.blaster

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

private val darkColors = darkColorScheme(
    primary = Color(0xFFE53935),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF520002),
    onPrimaryContainer = Color(0xFFFFDAD6),
    inversePrimary = Color(0xFFA3231F),
    secondary = Color(0xFFF2B705),
    onSecondary = Color(0xFF261900),
    secondaryContainer = Color(0xFF523B00),
    onSecondaryContainer = Color(0xFFFFDF9E),
    background = Color(0xFF12161D),
    onBackground = Color(0xFFE2E6EE),
    surface = Color(0xFF161B23),
    surfaceContainer = Color(0xFF202632),
    outline = Color(0xFF414753),
    outlineVariant = Color(0xFF2D333F),
    onSurface = Color(0xFFE2E6EE),
    onSurfaceVariant = Color(0xFF9BA3B3),
    surfaceContainerHigh = Color(0xFF202632),
    surfaceContainerHighest = Color(0xFF2D333F),
)

private val lightColors = lightColorScheme(
    primary = Color(0xFFC62828),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
    inversePrimary = Color(0xFFFF9D8A),
    secondary = Color(0xFF8A6500),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFF0CB),
    onSecondaryContainer = Color(0xFF2B1B00),
    background = Color(0xFFF7F9FC),
    onBackground = Color(0xFF12161D),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFECEFF5),
    outline = Color(0xFF757B85),
    outlineVariant = Color(0xFFDDE1E8),
    onSurface = Color(0xFF12161D),
    onSurfaceVariant = Color(0xFF575E6A),
    surfaceContainerHigh = Color(0xFFECEFF5),
    surfaceContainerHighest = Color(0xFFDDE1E8),
)

private val darkConnected = Color(0xFF3BD67F)
private val lightConnected = Color(0xFF1E9E51)

val LocalConnectedColor = staticCompositionLocalOf { darkConnected }

private val typography = Typography(
    headlineLarge = TextStyle(fontSize = 26.sp),
    headlineMedium = TextStyle(fontSize = 24.sp),
    headlineSmall = TextStyle(fontSize = 22.sp),
    titleLarge = TextStyle(fontSize = 19.sp),
    titleMedium = TextStyle(fontSize = 18.sp),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 15.sp),
    bodySmall = TextStyle(fontSize = 13.sp),
    labelLarge = TextStyle(fontSize = 14.sp),
    labelMedium = TextStyle(fontSize = 12.sp),
)

// Spec 002, NFR-5
@Composable
fun BlasterTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalConnectedColor provides if (dark) darkConnected else lightConnected) {
        MaterialTheme(
            colorScheme = if (dark) darkColors else lightColors,
            typography = typography,
            content = content,
        )
    }
}
