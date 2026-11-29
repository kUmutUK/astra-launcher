package dev.kumutuk.astra

/** Start transform that maps an expanded folder surface onto its home tile. */
internal data class HomeFolderMorphOrigin(
    val scaleX: Float,
    val scaleY: Float,
    val translationX: Float,
    val translationY: Float,
)

internal fun calculateHomeFolderMorphOrigin(
    sourceLeft: Float,
    sourceTop: Float,
    sourceWidth: Float,
    sourceHeight: Float,
    targetLeft: Float,
    targetTop: Float,
    targetWidth: Float,
    targetHeight: Float,
): HomeFolderMorphOrigin {
    val safeSourceWidth = sourceWidth.coerceAtLeast(1f)
    val safeSourceHeight = sourceHeight.coerceAtLeast(1f)
    val safeTargetWidth = targetWidth.coerceAtLeast(1f)
    val safeTargetHeight = targetHeight.coerceAtLeast(1f)

    return HomeFolderMorphOrigin(
        scaleX = (safeSourceWidth / safeTargetWidth).coerceIn(0.08f, 1f),
        scaleY = (safeSourceHeight / safeTargetHeight).coerceIn(0.08f, 1f),
        translationX = sourceLeft + safeSourceWidth / 2f - (targetLeft + safeTargetWidth / 2f),
        translationY = sourceTop + safeSourceHeight / 2f - (targetTop + safeTargetHeight / 2f),
    )
}
