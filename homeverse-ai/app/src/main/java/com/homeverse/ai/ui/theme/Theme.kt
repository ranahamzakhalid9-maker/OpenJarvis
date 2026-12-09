package com.homeverse.ai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object HV {
    val Navy = Color(0xFF070B1A)
    val NavyLight = Color(0xFF0E1630)
    val Blue = Color(0xFF2D7CFF)
    val Cyan = Color(0xFF00D1FF)
    val Text = Color(0xFFEAF0FF)
    val Muted = Color(0xFF8A94B8)
    val Green = Color(0xFF34D399)
    val Red = Color(0xFFFF5C7A)
    val Amber = Color(0xFFFFB84D)
}

private val scheme = darkColorScheme(
    primary = HV.Blue, onPrimary = Color.White, secondary = HV.Cyan, background = HV.Navy, onBackground = HV.Text,
    surface = HV.NavyLight, onSurface = HV.Text, surfaceVariant = Color(0xFF16204A), onSurfaceVariant = HV.Muted,
    error = HV.Red, outline = Color(0x33FFFFFF),
)

private val face = FontFamily.SansSerif
private val typography = Typography(
    headlineLarge = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = face, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = face, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = face, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = face, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = face, fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.8.sp),
)

@Composable
fun HomeverseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
