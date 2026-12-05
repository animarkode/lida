package com.animarkode.lida.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.animarkode.lida.R

/** Roboto Mono (variable font, wght axis) for numbers: S/E, timecodes, counters. */
@OptIn(ExperimentalTextApi::class)
val RobotoMono: FontFamily = FontFamily(
    Font(
        R.font.robotomono_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500)),
    ),
    Font(
        R.font.robotomono_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600)),
    ),
)

// Roboto is the system font (FontFamily.Default); the M3 defaults already use it.
val Typography = Typography()

/** Stats tiles. */
val Typography.numberLarge: TextStyle
    get() = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 38.sp)

/** Hero tiles and sheet steppers. */
val Typography.numberTile: TextStyle
    get() = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp)

/** Ranking numbers. */
val Typography.numberMedium: TextStyle
    get() = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp)

/** Chip counters. */
val Typography.numberSmall: TextStyle
    get() = TextStyle(fontFamily = RobotoMono, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 16.sp)
