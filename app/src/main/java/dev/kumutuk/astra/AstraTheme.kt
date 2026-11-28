package dev.kumutuk.astra

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AstraColors = darkColorScheme(
    primary = Color(0xFF5291FF),
    onPrimary = Color.White,
    secondary = Color(0xFF64BB5C),
    onSecondary = Color(0xFF0E1F0D),
    tertiary = Color(0xFFFFB400),
    background = Color(0xFF0C1119),
    surface = Color(0xFF202734),
    surfaceVariant = Color(0xFF2C3544),
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB8C0CC),
)

@Composable
fun AstraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AstraColors,
        content = content,
    )
}
