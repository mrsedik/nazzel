package com.mrsedik.nazzel.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Brand = Color(0xFF0E7490)
private val BrandLight = Color(0xFF67E8F9)
private val Accent = Color(0xFFF59E0B)

private val LightColors = lightColorScheme(
    primary = Brand,
    secondary = Accent,
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF)
)

private val DarkColors = darkColorScheme(
    primary = BrandLight,
    secondary = Accent,
    background = Color(0xFF0B1220),
    surface = Color(0xFF131C2B)
)

@Composable
fun HammelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
