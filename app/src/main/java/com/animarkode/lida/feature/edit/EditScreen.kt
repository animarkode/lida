package com.animarkode.lida.feature.edit

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SingleChoiceSegmentedButtonRowScope
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.Kind
import com.animarkode.lida.data.model.Status
import com.animarkode.lida.ui.components.RatingInput
import com.animarkode.lida.ui.theme.LidaShapes
import com.animarkode.lida.ui.theme.numberLarge
import com.animarkode.lida.ui.theme.numberSmall

@Composable
fun EditScreen(
    onDone: () -> Unit,
    viewModel: EditViewModel = viewModel(factory = EditViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.isSaved) { if (state.isSaved) onDone() }
    EditContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onKindChange = viewModel::onKindChange,
        onStatusChange = viewModel::onStatusChange,
        onPlatformChange = viewModel::onPlatformChange,
        onRatingChange = viewModel::onRatingChange,
        onNotesChange = viewModel::onNotesChange,
        onSeasonDecrement = viewModel::onSeasonDecrement,
        onSeasonIncrement = viewModel::onSeasonIncrement,
        onEpisodeDecrement = viewModel::onEpisodeDecrement,
        onEpisodeIncrement = viewModel::onEpisodeIncrement,
        onTimeShift = viewModel::onTimeShift,
        onTimeFieldChange = viewModel::onTimeFieldChange,
        onTimeClear = viewModel::onTimeClear,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onBack = onDone,
    )
}

private val KIND_OPTIONS = listOf(Kind.MOVIE to R.string.kind_movie, Kind.SERIES to R.string.kind_series)
private val STATUS_OPTIONS = listOf(
    Status.WATCHING to R.string.status_watching,
    Status.PLANNED to R.string.status_planned,
    Status.FINISHED to R.string.status_finished,
)
private val SHIFT_OPTIONS = listOf(
    -30 to R.string.time_shift_minus_30s,
    30 to R.string.time_shift_plus_30s,
    60 to R.string.time_shift_plus_1m,
    300 to R.string.time_shift_plus_5m,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditContent(
    state: EditUiState,
    onTitleChange: (String) -> Unit,
    onKindChange: (Kind) -> Unit,
    onStatusChange: (Status) -> Unit,
    onPlatformChange: (String) -> Unit,
    onRatingChange: (Int) -> Unit,
    onNotesChange: (String) -> Unit,
    onSeasonDecrement: () -> Unit,
    onSeasonIncrement: () -> Unit,
    onEpisodeDecrement: () -> Unit,
    onEpisodeIncrement: () -> Unit,
    onTimeShift: (Int) -> Unit,
    onTimeFieldChange: (TimecodeField, String) -> Unit,
    onTimeClear: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        // imePadding on the whole scaffold lifts the pinned Save bar above the keyboard too.
        modifier = modifier.fillMaxSize().imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (state.isNew) R.string.edit_title_new else R.string.edit_title_existing)) },
                navigationIcon = {
                    val backLabel = stringResource(R.string.back)
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = backLabel)
                    }
                },
            )
        },
        bottomBar = { SaveBar(state.errorCount, onSave) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            FormField(
                value = state.title,
                onValueChange = onTitleChange,
                label = R.string.field_title,
                error = if (state.titleError) R.string.error_title else null,
                singleLine = true,
                capitalization = KeyboardCapitalization.Words,
            )
            SegmentGroup(R.string.label_type, KIND_OPTIONS, state.kind, onKindChange)
            SegmentGroup(R.string.label_status, STATUS_OPTIONS, state.status, onStatusChange)
            if (state.kind == Kind.SERIES) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stepper(
                        label = R.string.field_season,
                        value = state.season,
                        decreaseLabel = R.string.season_decrease,
                        increaseLabel = R.string.season_increase,
                        onDecrease = onSeasonDecrement,
                        onIncrease = onSeasonIncrement,
                        modifier = Modifier.weight(1f),
                    )
                    Stepper(
                        label = R.string.field_episode,
                        value = state.episode,
                        decreaseLabel = R.string.episode_decrease,
                        increaseLabel = R.string.episode_increase,
                        onDecrease = onEpisodeDecrement,
                        onIncrease = onEpisodeIncrement,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            FormField(
                value = state.platform,
                onValueChange = onPlatformChange,
                label = R.string.field_platform,
                error = if (state.platformError) R.string.error_platform else null,
                placeholder = R.string.platform_hint,
                singleLine = true,
                capitalization = KeyboardCapitalization.Words,
            )
            TimecodeSection(state.timestampSeconds, onTimeShift, onTimeFieldChange, onTimeClear)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.label_rating),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                RatingInput(state.rating, onRatingChange)
            }
            FormField(
                value = state.notes,
                onValueChange = onNotesChange,
                label = R.string.field_notes,
                error = null,
                placeholder = R.string.notes_hint,
                singleLine = false,
                capitalization = KeyboardCapitalization.Sentences,
            )
            if (!state.isNew) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.align(Alignment.Start),
                ) {
                    Icon(painterResource(R.drawable.ic_delete), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.delete_entry))
                }
            }
        }
    }
}

/** Pinned bottom bar: the "Fix n fields" message (only with errors) above a Save that is disabled until they are fixed. */
@Composable
private fun SaveBar(errorCount: Int, onSave: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (errorCount > 0) {
                Text(
                    text = pluralStringResource(R.plurals.fix_fields_to_save, errorCount, errorCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Button(
                onClick = onSave,
                enabled = errorCount == 0,
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(stringResource(R.string.save)) }
        }
    }
}

/**
 * Outlined text field. In error it shows `Label*`, a 2dp error outline and
 * the [error] text below.
 */
@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes error: Int?,
    singleLine: Boolean,
    capitalization: KeyboardCapitalization,
    @StringRes placeholder: Int? = null,
) {
    val labelText = stringResource(label)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(if (error != null) stringResource(R.string.required_label, labelText) else labelText) },
        placeholder = placeholder?.let { { Text(stringResource(it)) } },
        isError = error != null,
        supportingText = error?.let { { Text(stringResource(it)) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 3,
        keyboardOptions = KeyboardOptions(capitalization = capitalization),
        shape = LidaShapes.large,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun <T> SegmentGroup(
    @StringRes label: Int,
    options: List<Pair<T, Int>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            options.forEachIndexed { index, (value, text) ->
                Segment(
                    selected = selected == value,
                    onClick = { onSelect(value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    text = text,
                )
            }
        }
    }
}

/** A segment whose fill and text colour fade between states (M3 swaps them instantly). */
@Composable
private fun SingleChoiceSegmentedButtonRowScope.Segment(
    selected: Boolean,
    onClick: () -> Unit,
    shape: Shape,
    @StringRes text: Int,
) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) scheme.secondaryContainer else Color.Transparent,
        label = "segmentContainer",
    )
    val content by animateColorAsState(
        if (selected) scheme.onSecondaryContainer else scheme.onSurface,
        label = "segmentContent",
    )
    SegmentedButton(
        selected = selected,
        onClick = onClick,
        shape = shape,
        colors = SegmentedButtonDefaults.colors(
            activeContainerColor = container,
            inactiveContainerColor = container,
            activeContentColor = content,
            inactiveContentColor = content,
        ),
    ) { Text(stringResource(text)) }
}

@Composable
private fun Stepper(
    @StringRes label: Int,
    value: Int?,
    @StringRes decreaseLabel: Int,
    @StringRes increaseLabel: Int,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = LidaShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                OutlinedIconButton(onClick = onDecrease) {
                    Icon(painterResource(R.drawable.ic_remove), contentDescription = stringResource(decreaseLabel))
                }
                Text(
                    text = value?.toString() ?: stringResource(R.string.value_none),
                    style = MaterialTheme.typography.numberLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                FilledTonalIconButton(
                    onClick = onIncrease,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(increaseLabel))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimecodeSection(
    seconds: Int?,
    onShift: (Int) -> Unit,
    onFieldChange: (TimecodeField, String) -> Unit,
    onClear: () -> Unit,
) {
    val parts = seconds?.let(::splitTimestamp)
    Surface(shape = LidaShapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.time_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onClear) { Text(stringResource(R.string.time_clear)) }
            }
            Row(
                modifier = Modifier.padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TimeBox(parts?.hours, 1, TimecodeField.HOURS.max, R.string.time_hours, R.string.time_unit_hours, Modifier.weight(1f)) {
                    onFieldChange(TimecodeField.HOURS, it)
                }
                TimeSeparator()
                TimeBox(parts?.minutes, 2, TimecodeField.MINUTES.max, R.string.time_minutes, R.string.time_unit_minutes, Modifier.weight(1f)) {
                    onFieldChange(TimecodeField.MINUTES, it)
                }
                TimeSeparator()
                TimeBox(parts?.seconds, 2, TimecodeField.SECONDS.max, R.string.time_seconds, R.string.time_unit_seconds, Modifier.weight(1f)) {
                    onFieldChange(TimecodeField.SECONDS, it)
                }
            }
            FlowRow(
                modifier = Modifier.padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SHIFT_OPTIONS.forEach { (delta, label) ->
                    AssistChip(
                        onClick = { onShift(delta) },
                        label = { Text(stringResource(label), style = MaterialTheme.typography.numberSmall) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeSeparator() {
    Text(":", style = MaterialTheme.typography.numberLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * One h/m/s box. It owns a local [TextFieldValue] so the user can edit freely at any cursor
 * position (empty allowed, digits only, max 2). Each valid edit is committed to the caller as
 * text; the display is normalised (zero-padded) only while the box is not focused.
 */
@Composable
private fun TimeBox(
    value: Int?,
    minDigits: Int,
    max: Int,
    @StringRes description: Int,
    @StringRes unit: Int,
    modifier: Modifier = Modifier,
    onChange: (String) -> Unit,
) {
    val label = stringResource(description)
    var focused by remember { mutableStateOf(false) }
    // A tap places the cursor after focus arrives and undoes the select-all, so the first edit after
    // focus replaces the whole content instead of being inserted at the cursor.
    var replaceOnFirstEdit by remember { mutableStateOf(false) }
    var field by remember { mutableStateOf(TextFieldValue(timeBoxText(value, minDigits))) }

    LaunchedEffect(value, focused) {
        if (!focused) {
            field = TextFieldValue(timeBoxText(value, minDigits))
        } else if ((field.text.toIntOrNull() ?: 0) != (value ?: 0)) {
            val text = timeBoxText(value, 1)
            field = TextFieldValue(text, TextRange(text.length))
        }
    }

    BasicTextField(
        value = field,
        onValueChange = { typed ->
            var new = typed
            if (replaceOnFirstEdit && typed.text != field.text) {
                replaceOnFirstEdit = false
                // Count against the OLD selection: a still-selected "0" replaced by "12" inserted two characters.
                val inserted = typed.text.length - (field.text.length - field.selection.length)
                if (inserted > 0) {
                    val end = typed.selection.end
                    val text = typed.text.substring(maxOf(0, end - inserted), end)
                    new = TextFieldValue(text, TextRange(text.length))
                }
            }
            if (new.text.length <= 2 && new.text.all(Char::isDigit)) {
                val number = new.text.toIntOrNull()
                if (number != null && number > max) {
                    // Show the capped number right away; the view model may not change state.
                    val capped = max.toString()
                    field = TextFieldValue(capped, TextRange(capped.length))
                    onChange(capped)
                } else {
                    field = new
                    onChange(new.text)
                }
            }
        },
        singleLine = true,
        textStyle = MaterialTheme.typography.numberLarge.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
            .onFocusChanged {
                focused = it.isFocused
                replaceOnFirstEdit = it.isFocused
                if (it.isFocused) field = field.copy(selection = TextRange(0, field.text.length))
            }
            .semantics { contentDescription = label },
        decorationBox = { inner ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest, LidaShapes.medium)
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (field.text.isEmpty()) {
                        Text(
                            stringResource(R.string.value_none),
                            style = MaterialTheme.typography.numberLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                    inner()
                }
                // Decorative: the box already announces its label through contentDescription.
                Text(
                    stringResource(unit),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        },
    )
}

private fun timeBoxText(value: Int?, minDigits: Int): String = value?.toString()?.padStart(minDigits, '0').orEmpty()
