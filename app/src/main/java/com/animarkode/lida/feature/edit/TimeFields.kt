package com.animarkode.lida.feature.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.numberTile

/**
 * Hours, minutes and seconds as three number fields, each 0 by default. [seconds] is the whole time;
 * a changed field reports the new whole time through [onSecondsChange].
 */
@Composable
internal fun TimeFields(seconds: Int, onSecondsChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val parts = splitTimestamp(seconds)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        PartField(parts.hours, 99, stringResource(R.string.time_hours), ImeAction.Next, Modifier.weight(1f)) {
            onSecondsChange(parts.copy(hours = it).totalSeconds)
        }
        Colon()
        PartField(parts.minutes, 59, stringResource(R.string.time_minutes), ImeAction.Next, Modifier.weight(1f)) {
            onSecondsChange(parts.copy(minutes = it).totalSeconds)
        }
        Colon()
        PartField(parts.seconds, 59, stringResource(R.string.time_seconds), ImeAction.Done, Modifier.weight(1f)) {
            onSecondsChange(parts.copy(seconds = it).totalSeconds)
        }
    }
}

@Composable
private fun Colon() {
    Text(":", style = MaterialTheme.typography.numberTile, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun PartField(value: Int, max: Int, label: String, imeAction: ImeAction, modifier: Modifier, onValueChange: (Int) -> Unit) {
    val text = value.toString()
    OutlinedTextField(
        // The caret stays at the end, so a digit typed after the default 0 replaces it.
        value = TextFieldValue(text, selection = TextRange(text.length)),
        onValueChange = { typed -> parseTimePart(typed.text, max)?.let(onValueChange) },
        label = { Text(label, maxLines = 1) },
        textStyle = MaterialTheme.typography.numberTile.copy(textAlign = TextAlign.Center),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = imeAction),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
    )
}
