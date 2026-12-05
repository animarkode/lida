package com.animarkode.lida.feature.edit

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.feature.edit.progress.ClearButton
import com.animarkode.lida.feature.edit.progress.ProgressDraft
import com.animarkode.lida.feature.edit.progress.ProgressSteppers
import com.animarkode.lida.feature.edit.progress.TimedDraft
import com.animarkode.lida.ui.components.PillChip
import com.animarkode.lida.ui.kind.label
import com.animarkode.lida.ui.kind.ui
import com.animarkode.lida.ui.theme.SegmentShape
import com.animarkode.lida.ui.theme.numberTile

/**
 * The add/edit bottom sheet. Pass [id] to edit that item, or [kind] to add one. [key] must be new for every
 * opening: it names this sheet's ViewModel, which then survives rotation but never leaks into the next sheet.
 * [onDone] gets the result, or null when the sheet was dismissed.
 */
@Composable
fun EditSheet(id: String?, kind: Kind?, key: String, onDone: (EditResult?) -> Unit) {
    val owner = checkNotNull(LocalViewModelStoreOwner.current)
    val defaults = (owner as? HasDefaultViewModelProviderFactory)?.defaultViewModelCreationExtras ?: CreationExtras.Empty
    val extras = MutableCreationExtras(defaults).apply { set(
            DEFAULT_ARGS_KEY,
            Bundle().apply {
                putString("id", id)
                putString("kind", kind?.name)
            },
        ) }
    val viewModel: EditViewModel = viewModel(key = key, factory = EditViewModel.Factory, extras = extras)
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.result) { state.result?.let(onDone) }
    EditSheetContent(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onPlatformChange = viewModel::onPlatformChange,
        onNotesChange = viewModel::onNotesChange,
        onStatusChange = viewModel::onStatusChange,
        onDraftChange = viewModel::onDraftChange,
        onTimeDigits = viewModel::onTimeDigits,
        onReset = viewModel::onReset,
        onSave = viewModel::save,
        onDelete = viewModel::delete,
        onClose = { onDone(null) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditSheetContent(
    state: EditUiState,
    onTitleChange: (String) -> Unit,
    onPlatformChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onStatusChange: (Status) -> Unit,
    onDraftChange: (ProgressDraft) -> Unit,
    onTimeDigits: (String) -> Unit,
    onReset: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
) {
    val sheetKind = state.draft.kind
    val kindUi = sheetKind.ui()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        if (!state.isLoaded) return@ModalBottomSheet
        Header(state, sheetKind, onDelete, onClose)
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            if (state.isNew) {
                SheetTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    label = stringResource(R.string.field_title),
                    placeholder = stringResource(kindUi.titleHint),
                    capitalize = true,
                )
            }
            ProgressCard(state, onDraftChange, onTimeDigits)
            StatusChips(state.status, sheetKind, onStatusChange)
            if (state.isNew) {
                if (kindUi.hasPlatform) {
                    SheetTextField(
                        value = state.platform,
                        onValueChange = onPlatformChange,
                        label = stringResource(R.string.field_platform),
                        placeholder = stringResource(R.string.platform_hint),
                        capitalize = true,
                    )
                }
                SheetTextField(
                    value = state.notes,
                    onValueChange = onNotesChange,
                    label = stringResource(R.string.field_notes),
                    placeholder = stringResource(R.string.notes_hint),
                    singleLine = false,
                )
            }
            if (state.changed) WasRow(state, onReset)
        }
        Button(
            onClick = onSave,
            enabled = state.canSave,
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp)
                .height(52.dp),
        ) {
            Text(stringResource(if (state.isNew) R.string.add else R.string.save), style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun Header(state: EditUiState, kind: Kind, onDelete: () -> Unit, onClose: () -> Unit) {
    val kindUi = kind.ui()
    Row(modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (state.isNew) stringResource(kindUi.newTitle) else state.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (!state.isNew) {
                Row(
                    modifier = Modifier
                        .height(28.dp)
                        .background(MaterialTheme.colorScheme.surface, SegmentShape)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(painterResource(kindUi.icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Text(stringResource(kindUi.label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (!state.isNew) {
            IconButton(onClick = onDelete) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_entry))
            }
        }
        IconButton(onClick = onClose) {
            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.close))
        }
    }
}

/** Steppers and the timecode as one grouped card. */
@Composable
private fun ProgressCard(state: EditUiState, onDraftChange: (ProgressDraft) -> Unit, onTimeDigits: (String) -> Unit) {
    Column(modifier = Modifier.clip(RoundedCornerShape(20.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ProgressSteppers(state.draft, onDraftChange)
        if (state.draft is TimedDraft) TimeRow(state.timeDigits, onTimeDigits)
    }
}

@Composable
private fun TimeRow(digits: String, onTimeDigits: (String) -> Unit) {
    val label = stringResource(R.string.field_stopped_at)
    val hint = stringResource(R.string.time_hint)
    val shown = if (digits.isEmpty()) "" else formatDigits(digits)
    Surface(color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            OutlinedTextField(
                // The caret stays at the end: digits are typed and erased from the right.
                value = TextFieldValue(shown, selection = TextRange(shown.length)),
                onValueChange = { onTimeDigits(it.text) },
                placeholder = { Text("0:00:00", style = MaterialTheme.typography.numberTile, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                textStyle = MaterialTheme.typography.numberTile.copy(textAlign = TextAlign.Center),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier.width(168.dp).semantics { contentDescription = "$label. $hint" },
            )
            ClearButton(stringResource(R.string.time_clear)) { onTimeDigits("") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusChips(selected: Status, kind: Kind, onStatusChange: (Status) -> Unit) {
    Column(modifier = Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.label_status), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(modifier = Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Status.entries.forEach { status ->
                PillChip(
                    selected = status == selected,
                    onClick = { onStatusChange(status) },
                    label = stringResource(status.label(kind)),
                    modifier = Modifier.semantics {
                        role = Role.RadioButton
                        this.selected = status == selected
                    },
                )
            }
        }
    }
}

@Composable
private fun WasRow(state: EditUiState, onReset: () -> Unit) {
    val original = state.originalDraft ?: return
    val position = original.kind.ui().position(original.toProgress(stored = null))
    Row(modifier = Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.was, position),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onReset) {
            Icon(painterResource(R.drawable.ic_undo), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.reset), modifier = Modifier.padding(start = 6.dp))
        }
    }
}

@Composable
private fun SheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true,
    capitalize: Boolean = false,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        keyboardOptions = KeyboardOptions(capitalization = if (capitalize) KeyboardCapitalization.Sentences else KeyboardCapitalization.None),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
    )
}
