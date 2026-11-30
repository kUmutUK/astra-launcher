package dev.kumutuk.astra

import androidx.compose.animation.core.CubicBezierEasing

/**
 * Emphasized deceleration for surfaces arriving on screen: fast at first,
 * then a long gentle settle. Every arrival in the launcher shares this one
 * curve so the whole home screen reads as a single material.
 */
internal val AstraArriveEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)

/** Emphasized acceleration for surfaces leaving the screen. */
internal val AstraLeaveEasing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)
