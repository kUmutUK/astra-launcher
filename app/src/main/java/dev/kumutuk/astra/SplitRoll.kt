package dev.kumutuk.astra

import kotlin.math.PI
import kotlin.math.sin

/** Largest fraction of its width that each split panel gives up. */
internal const val MAX_SPLIT_FOLD = 0.28f

/**
 * Maps pager distance (0 = settled, 1 = one full page away) to the panel fold.
 * The fold peaks halfway through a swipe, while both pages are clearly visible,
 * and is exactly zero at both resting positions.
 */
internal fun splitFold(pageDistance: Float): Float {
    if (pageDistance <= 0.001f || pageDistance >= 0.999f) return 0f
    return MAX_SPLIT_FOLD * sin(PI.toFloat() * pageDistance)
}
