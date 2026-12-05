package com.animarkode.lida.feature.details

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.enums.Status
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.components.AnimatedCounterText
import com.animarkode.lida.ui.components.RatingStars
import com.animarkode.lida.ui.theme.HeroShape
import com.animarkode.lida.ui.theme.LidaShapes
import com.animarkode.lida.ui.theme.numberLarge
import java.text.DateFormat
import java.util.Date

@Composable
fun DetailsScreen(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: DetailsViewModel = viewModel(factory = DetailsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DetailsContent(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
    )
}

/**
 * Read-only view of one title. [onBack] is also called once when [state] becomes
 * [DetailsUiState.Missing], because there is nothing left to show.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailsContent(
    state: DetailsUiState,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnBack by rememberUpdatedState(onBack)
    val isMissing = state is DetailsUiState.Missing
    LaunchedEffect(isMissing) { if (isMissing) currentOnBack() }

    val item = (state as? DetailsUiState.Content)?.item
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = item?.title.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.back))
                    }
                },
                actions = {
                    if (item != null) {
                        IconButton(onClick = { onEdit(item.id) }) {
                            Icon(
                                painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.edit_entry),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        if (item != null) {
            DetailsBody(item, Modifier.padding(padding))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetailsBody(item: WatchItem, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        FlowRow(
            modifier = Modifier.padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val statusLabel = when (item.status) {
                Status.WATCHING -> R.string.status_watching
                Status.PLANNED -> R.string.status_planned
                Status.FINISHED -> R.string.status_finished
            }
            // Details.dc.html shows the play glyph on the "Watching" chip only.
            MetaChip(
                stringResource(statusLabel),
                highlighted = true,
                icon = if (item.status == Status.WATCHING) R.drawable.ic_play else null,
            )
            MetaChip(stringResource(if (item.kind == Kind.SERIES) R.string.kind_series else R.string.kind_movie))
            item.platform?.takeIf { it.isNotBlank() }?.let { MetaChip(it) }
        }

        item.rating?.takeIf { it in 1..5 }?.let { rating ->
            RatingStars(rating, Modifier.padding(horizontal = 4.dp))
        }

        WhereIStopped(item)

        item.notes?.takeIf { it.isNotBlank() }?.let { notes ->
            Section(stringResource(R.string.field_notes)) {
                Surface(
                    shape = LidaShapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaChip(text: String, highlighted: Boolean = false, @DrawableRes icon: Int? = null) {
    Surface(
        shape = LidaShapes.small,
        color = if (highlighted) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        border = if (highlighted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.height(32.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun WhereIStopped(item: WatchItem) {
    // Transitional (Task 4 replaces this with per-kind progress UI).
    val series = item.progress as? SeriesProgress
    val season = series?.season
    val episode = series?.episode
    val timestamp = series?.timestamp ?: (item.progress as? MovieProgress)?.timestamp
    val none = stringResource(R.string.value_none)
    Surface(
        shape = HeroShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.details_where_stopped),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (item.kind == Kind.SERIES) {
                    StopValue(stringResource(R.string.field_season), season?.toString() ?: none, Modifier.weight(1f), accent = true)
                    StopValue(stringResource(R.string.field_episode), episode?.toString() ?: none, Modifier.weight(1f), accent = true)
                }
                StopValue(stringResource(R.string.field_timestamp), timestamp ?: none, Modifier.weight(1f))
            }
            val date = remember(item.updatedAt) { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(item.updatedAt)) }
            Text(
                stringResource(R.string.details_last_watched, date),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StopValue(label: String, value: String, modifier: Modifier = Modifier, accent: Boolean = false) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        AnimatedCounterText(
            value,
            style = MaterialTheme.typography.numberLarge,
            color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        content()
    }
}
