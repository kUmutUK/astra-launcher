package dev.kumutuk.astra

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AstraColors = lightColorScheme(
    primary = Color(0xFF667FC9),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF8B78C8),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF1F3F9),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFE6EAF4),
    onBackground = Color(0xFF293149),
    onSurface = Color(0xFF293149),
    onSurfaceVariant = Color(0xFF727D96),
)

@Composable
fun AstraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AstraColors,
        content = content,
    )
}
