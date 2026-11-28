package dev.kumutuk.astra

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AstraColors = darkColorScheme(
    primary = Color(0xFF76C4D7),
    onPrimary = Color(0xFF10232A),
    secondary = Color(0xFFEAB2C2),
    onSecondary = Color(0xFF2B1D24),
    tertiary = Color(0xFFE2B86B),
    background = Color(0xFF11151D),
    surface = Color(0xFF1B202B),
    surfaceVariant = Color(0xFF262D3A),
    onBackground = Color(0xFFF0F2F7),
    onSurface = Color(0xFFF0F2F7),
    onSurfaceVariant = Color(0xFFA0A9BA),
)

@Composable
fun AstraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AstraColors,
        content = content,
    )
}
