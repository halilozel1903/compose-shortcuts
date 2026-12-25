package io.github.halilozel1903.shortcuts.sample

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF2F6B4F),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFD5E8D8),
    onSecondaryContainer = Color(0xFF12291C),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF1D211C),
    onSurfaceVariant = Color(0xFF565E55),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F0E6),
    surfaceContainerHigh = Color(0xFFF7F6ED),
    outline = Color(0xFF8A9188),
    outlineVariant = Color(0xFFC9CDC1),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF9AD3B3),
    onPrimary = Color(0xFF0B3823),
    secondaryContainer = Color(0xFF2E4636),
    onSecondaryContainer = Color(0xFFD5E8D8),
    surface = Color(0xFF1C211D),
    onSurface = Color(0xFFE3E6DF),
    onSurfaceVariant = Color(0xFFACB4AA),
    surfaceContainerLowest = Color(0xFF2A302B),
    surfaceContainerLow = Color(0xFF121613),
    surfaceContainerHigh = Color(0xFF212722),
    outline = Color(0xFF7E877D),
    outlineVariant = Color(0xFF434B43),
)

@Composable
fun FieldbookTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(if (dark) Dark else Light, content = content)
}
