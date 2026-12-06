package com.animarkode.lida.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/** App motion specs. Material 3 1.4 keeps its own `MotionScheme` internal. */
object LidaMotion {
    /** Calm movement: critically damped, so it settles without overshoot or bounce. */
    fun <T> calmSpatialSpec(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 2000f)
}
