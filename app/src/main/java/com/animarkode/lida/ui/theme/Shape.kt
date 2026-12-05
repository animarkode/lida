package com.animarkode.lida.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

val LidaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Hero card, grouped lists. */
val HeroShape: Shape = RoundedCornerShape(24.dp)

/** Small progress chips (S 3, E 7). */
val SegmentShape: Shape = RoundedCornerShape(8.dp)
