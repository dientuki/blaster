package com.dientuki.blaster

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

val ConnectedGreen = Color(0xFF8FD6A8)

private val colors = darkColorScheme(
    primary = Color(0xFFF2B24C),
    onPrimary = Color(0xFF17141F),
    background = Color(0xFF17141F),
    onBackground = Color(0xFFF3F0FA),
    surface = Color(0xFF17141F),
    onSurface = Color(0xFFF3F0FA),
    surfaceContainer = Color(0xFF231F30),
    onSurfaceVariant = Color(0xFFB4ADC6),
    outlineVariant = Color(0xFF342F45),
)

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
fun BlasterTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}
