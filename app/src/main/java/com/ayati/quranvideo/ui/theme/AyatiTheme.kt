package com.ayati.quranvideo.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object AyatiColors {
    val BgDark = Color(0xFF06130E)
    val SurfaceDark = Color(0xFF0D2118)
    val SurfaceElevated = Color(0xFF122C20)
    val GreenPrimary = Color(0xFF1F6F50)
    val GreenBright = Color(0xFF2E9B70)
    val Gold = Color(0xFFD4AF37)
    val GoldSoft = Color(0xFFE6C96E)
    val TextPrimary = Color(0xFFF4F7F5)
    val TextSecondary = Color(0xFFA6BDB2)
    val Divider = Color(0xFF1B3A2D)
    val Error = Color(0xFFE06C6C)
}

private val AyatiDarkScheme = darkColorScheme(
    primary = AyatiColors.Gold,
    onPrimary = Color(0xFF0A140F),
    secondary = AyatiColors.GreenBright,
    onSecondary = Color(0xFFF4F7F5),
    background = AyatiColors.BgDark,
    onBackground = AyatiColors.TextPrimary,
    surface = AyatiColors.SurfaceDark,
    onSurface = AyatiColors.TextPrimary,
    surfaceVariant = AyatiColors.SurfaceElevated,
    onSurfaceVariant = AyatiColors.TextSecondary,
    error = AyatiColors.Error
)

@Composable
fun AyatiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AyatiDarkScheme,
        content = content
    )
}
