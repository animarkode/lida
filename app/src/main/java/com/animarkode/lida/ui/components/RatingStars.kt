package com.animarkode.lida.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R

private const val MaxRating = 5

/** Read-only row of five stars, filled up to [rating]. Exposes one merged description. */
@Composable
fun RatingStars(rating: Int, modifier: Modifier = Modifier) {
    val value = rating.coerceIn(1, MaxRating)
    val description = stringResource(R.string.rated_stars, value)
    Row(
        modifier = modifier.clearAndSetSemantics { contentDescription = description
            role = Role.Image
        },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        repeat(MaxRating) { index ->
            Icon(
                painter = painterResource(if (index < value) R.drawable.ic_star else R.drawable.ic_star_outline),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
}
