package com.animarkode.lida.feature.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.ui.components.ItemRow
import com.animarkode.lida.ui.components.PillChip
import com.animarkode.lida.ui.components.ScreenScaffold
import com.animarkode.lida.ui.components.groupedShape
import com.animarkode.lida.ui.kind.emptyFilterText
import com.animarkode.lida.ui.kind.filterLabel

@Composable
fun ListScreen(
    onOpen: (String) -> Unit,
    bottomPadding: Dp,
    viewModel: ListViewModel = viewModel(factory = ListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ListContent(state = state, onFilterChange = viewModel::onFilterChange, onOpen = onOpen, bottomPadding = bottomPadding)
}

/** Every item of the selected status, newest first, behind status filters with counts. */
@Composable
fun ListContent(
    state: ListUiState,
    onFilterChange: (Status) -> Unit,
    onOpen: (String) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(title = stringResource(R.string.library_title), modifier = modifier) {
        when {
            state.isLoading -> Unit
            state.isEmptyLibrary -> EmptyLibrary(bottomPadding)
            else -> {
                StatusFilters(state, onFilterChange)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (state.items.isEmpty()) {
                        item(key = "empty-filter") {
                            Text(
                                stringResource(state.filter.emptyFilterText),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            )
                        }
                    }
                    itemsIndexed(state.items, key = { _, item -> item.id }) { index, item ->
                        ItemRow(
                            item = item,
                            shape = groupedShape(index, state.items.size),
                            onClick = { onOpen(item.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusFilters(state: ListUiState, onFilterChange: (Status) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Status.entries.forEach { status ->
            PillChip(
                selected = state.filter == status,
                onClick = { onFilterChange(status) },
                label = stringResource(status.filterLabel),
                count = state.counts[status] ?: 0,
            )
        }
    }
}

@Composable
private fun EmptyLibrary(bottomPadding: Dp) {
    Column(
        modifier = Modifier.fillMaxSize().padding(start = 40.dp, end = 40.dp, bottom = bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(
            painterResource(R.drawable.ic_library),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Text(
            stringResource(R.string.empty_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
