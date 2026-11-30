package dev.kumutuk.astra

/**
 * Reports whether icon bounds are at least partially inside the window.
 *
 * Neighbouring pager pages stay composed outside the visible viewport, so a
 * gesture-navigation reply must not target their icons even though they are
 * attached and laid out. An unknown window size (non-positive dimensions)
 * keeps every candidate, matching the previous behavior when no size was
 * available.
 */
internal fun isIconVisibleInWindow(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    windowWidthPx: Float,
    windowHeightPx: Float,
): Boolean {
    if (windowWidthPx <= 0f || windowHeightPx <= 0f) return true
    return right > 0f && bottom > 0f && left < windowWidthPx && top < windowHeightPx
}
