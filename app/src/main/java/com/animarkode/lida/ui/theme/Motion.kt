package com.animarkode.lida.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/**
 * The MD3 Expressive motion scheme as springs. Material 3 1.4 keeps its own `MotionScheme` internal, so the
 * expressive tokens live here under the same names; switch to `MaterialTheme.motionScheme` once it is public.
 *
 * Spatial specs move and resize things and may overshoot; effects specs (colour, alpha) never do.
 */
object LidaMotion {
    fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)
    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 3800f)
    fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
    fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 800f)

    /** The front edge of a moving indicator: quick, with a little overshoot. */
    fun <T> leadingEdgeSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.7f, stiffness = 700f)

    /** The back edge of a moving indicator: slower, so the indicator stretches and then catches up. */
    fun <T> trailingEdgeSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 220f)

    /** Whole screens: the standard spatial spring, nearly without overshoot so no edge ever shows a gap. */
    fun <T> screenSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.92f, stiffness = 500f)
}
