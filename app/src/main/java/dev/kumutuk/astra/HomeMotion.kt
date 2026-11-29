package dev.kumutuk.astra

/** Home content motion while an app or the system overview covers it. */
internal const val HOME_RECEDED_SCALE = 0.88f
internal const val HOME_RECEDED_ALPHA = 0.72f

internal const val HOME_LEAVE_DURATION_MS = 180L
internal const val HOME_RETURN_DURATION_MS = 320L
internal const val HOME_RETURN_DELAY_MS = 0L
internal const val HOME_WAVE_DURATION_MS = 360L

private const val WAVE_STEP = 0.055f
private const val WAVE_LAST_ORDER = 5
private const val WAVE_ITEM_SPAN = 1f - WAVE_STEP * WAVE_LAST_ORDER
private const val WAVE_START_SCALE = 0.94f

/**
 * Eased progress of one surface in the return wave. Higher orders (lower rows)
 * start later, and every order is exactly at rest when the wave completes.
 */
internal fun waveItemProgress(wave: Float, order: Int): Float {
    val delay = order.coerceIn(0, WAVE_LAST_ORDER) * WAVE_STEP
    val linear = ((wave - delay) / WAVE_ITEM_SPAN).coerceIn(0f, 1f)
    return 1f - (1f - linear) * (1f - linear)
}

internal fun waveItemScale(progress: Float): Float =
    WAVE_START_SCALE + (1f - WAVE_START_SCALE) * progress

/**
 * Maps home presence (0 = covered, 1 = at rest) to a bounded content scale.
 * Scale and alpha are applied together on one graphics layer on HOME return.
 */
internal fun homeContentScale(presence: Float): Float =
    HOME_RECEDED_SCALE + (1f - HOME_RECEDED_SCALE) * presence.coerceIn(0f, 1f)

internal fun homeContentAlpha(presence: Float): Float =
    HOME_RECEDED_ALPHA + (1f - HOME_RECEDED_ALPHA) * presence.coerceIn(0f, 1f)
