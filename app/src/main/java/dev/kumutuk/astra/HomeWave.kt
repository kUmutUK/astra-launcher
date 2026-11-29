package dev.kumutuk.astra

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/** Progress of the return wave; 1 means every home surface is at rest. */
internal val LocalHomeWave = staticCompositionLocalOf<() -> Float> { { 1f } }

/** Fades and grows a home surface into place. The value is read in the layer phase. */
@Composable
internal fun Modifier.homeWave(order: Int): Modifier {
    val wave = LocalHomeWave.current
    return graphicsLayer {
        val progress = waveItemProgress(wave(), order)
        alpha = progress
        val scale = waveItemScale(progress)
        scaleX = scale
        scaleY = scale
    }
}
