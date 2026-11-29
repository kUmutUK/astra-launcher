package dev.kumutuk.astra

/** Home content scale while an app or the system overview covers it. */
internal const val HOME_RECEDED_SCALE = 0.92f

internal const val HOME_LEAVE_DURATION_MS = 220L
internal const val HOME_RETURN_DURATION_MS = 380L

/**
 * Maps home presence (0 = receded, 1 = at rest) to a content scale. The result
 * never exceeds 1, so a transition cannot leave the icons enlarged.
 */
internal fun homeContentScale(presence: Float): Float =
    HOME_RECEDED_SCALE + (1f - HOME_RECEDED_SCALE) * presence.coerceIn(0f, 1f)
