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

    /** Calm movement: critically damped, so it settles without overshoot or bounce. */
    fun <T> calmSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 500f)
}
