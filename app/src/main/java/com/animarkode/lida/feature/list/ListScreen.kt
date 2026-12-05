package com.animarkode.lida.feature.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.ui.components.AddKindSheet
import com.animarkode.lida.ui.components.WatchItemCard
import com.animarkode.lida.ui.theme.numberSmall

@Composable
fun ListScreen(
    onAdd: (Kind) -> Unit,
    onOpen: (String) -> Unit,
    viewModel: ListViewModel = viewModel(factory = ListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ListContent(
        state = state,
        onAdd = onAdd,
        onOpen = onOpen,
        onIncrement = viewModel::onAdvance,
        onFilterChange = viewModel::onFilterChange,
    )
}

private val FilterOrder = listOf(Status.WATCHING, Status.PLANNED, Status.FINISHED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListContent(
    state: ListUiState,
    onAdd: (Kind) -> Unit,
    onOpen: (String) -> Unit,
    onIncrement: (String) -> Unit,
    onFilterChange: (Status) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showKindSheet by rememberSaveable { mutableStateOf(false) }
    if (showKindSheet) {
        AddKindSheet(
            onPick = { kind ->
                showKindSheet = false
                onAdd(kind)
            },
            onDismiss = { showKindSheet = false },
        )
    }
    val showFab = !state.isLoading && !state.isEmptyLibrary
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.library_title), style = MaterialTheme.typography.headlineLarge) },
            )
        },
        floatingActionButton = {
            if (showFab) {
                // ExtendedFloatingActionButton clears its content semantics, so expose the label explicitly.
                val addLabel = stringResource(R.string.add_title)
                ExtendedFloatingActionButton(
                    onClick = { showKindSheet = true },
                    modifier = Modifier.semantics { text = AnnotatedString(addLabel) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                    text = { Text(addLabel) },
                )
            }
        },
    ) { padding ->
        when {
            state.isLoading -> Unit
            state.isEmptyLibrary -> EmptyLibrary(onAdd = { showKindSheet = true }, modifier = Modifier.fillMaxSize().padding(padding))
            else -> Column(modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding())) {
                FilterRow(state = state, onFilterChange = onFilterChange)
                if (state.items.isEmpty()) {
                    Text(
                        stringResource(emptyFilterText(state.filter)),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 48.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = padding.calculateBottomPadding() + 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            WatchItemCard(
                                item = item,
                                onClick = { onOpen(item.id) },
                                onIncrement = { onIncrement(item.id) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterRow(state: ListUiState, onFilterChange: (Status) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterOrder.forEach { status ->
            StatusFilterChip(
                label = stringResource(filterLabel(status)),
                count = state.counts[status] ?: 0,
                selected = status == state.filter,
                onClick = { onFilterChange(status) },
            )
        }
    }
}

/** One chip; owns its colour animation so only this chip recomposes while it runs. */
@Composable
private fun StatusFilterChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    // M3 swaps chip colours instantly, so animate them here (the leading icon width is already animated by M3).
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (selected) scheme.secondaryContainer else scheme.secondaryContainer.copy(alpha = 0f),
        label = "chipContainer",
    )
    val content by animateColorAsState(
        if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
        label = "chipContent",
    )
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label)
                Text(count.toString(), style = MaterialTheme.typography.numberSmall)
            }
        },
        leadingIcon = if (selected) {
            { Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = container,
            labelColor = content,
            selectedContainerColor = container,
            selectedLabelColor = content,
            selectedLeadingIconColor = content,
        ),
    )
}

@Composable
private fun EmptyLibrary(onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(start = 40.dp, end = 40.dp, bottom = 80.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.size(120.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_library),
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.empty_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(R.string.empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Button(onClick = onAdd, contentPadding = PaddingValues(start = 16.dp, end = 24.dp)) {
            Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(R.string.add_title), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

private fun filterLabel(status: Status): Int = when (status) {
    Status.WATCHING -> R.string.filter_watching
    Status.PLANNED -> R.string.filter_planned
    Status.FINISHED -> R.string.filter_finished
}

private fun emptyFilterText(status: Status): Int = when (status) {
    Status.WATCHING -> R.string.empty_filter_watching
    Status.PLANNED -> R.string.empty_filter_planned
    Status.FINISHED -> R.string.empty_filter_finished
}
