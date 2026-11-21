package com.animarkode.lida.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R

private const val MaxRating = 5

/**
 * Five tappable stars, filled up to [rating] (null means none), exposed as a radio group where only the
 * star equal to [rating] is selected. Each star is a 48dp target that reports [onRatingChange] with its
 * number; the caller decides what tapping the current rating does.
 */
@Composable
fun RatingInput(
    rating: Int?,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = rating ?: 0
    Row(modifier = modifier.selectableGroup()) {
        for (star in 1..MaxRating) {
            val filled = current >= star
            val chosen = current == star
            val description = stringResource(R.string.rate_stars, star)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .selectable(selected = chosen, onClick = { onRatingChange(star) }, role = Role.RadioButton)
                    .semantics { contentDescription = description },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (filled) R.drawable.ic_star else R.drawable.ic_star_outline),
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}
