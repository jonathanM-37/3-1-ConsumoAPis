package com.peluchemania.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Esquema = darkColorScheme(
    primary = Color(0xFFFF7EB3),
    onPrimary = Color(0xFF1A1A1A),
    secondary = Color(0xFFB8C4D6),
    background = Color(0xFF14171A),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF1E2328),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF2A3037),
    onSurfaceVariant = Color(0xFFC5CCD6),
    surfaceContainer = Color(0xFF1E2328),
    surfaceContainerHigh = Color(0xFF262C33),
    secondaryContainer = Color(0xFF3A2A33),
    onSecondaryContainer = Color(0xFFFFD6E6),
    error = Color(0xFFFF8A80)
)

@Composable
fun PelucheManiaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, content = content)
}
