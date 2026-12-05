package com.animarkode.lida.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.progress.MovieProgress
import com.animarkode.lida.data.model.progress.SeriesProgress
import com.animarkode.lida.ui.components.AnimatedCounterText
import com.animarkode.lida.ui.components.metaText
import com.animarkode.lida.ui.theme.HeroShape
import com.animarkode.lida.ui.theme.numberLarge
import com.animarkode.lida.ui.theme.numberMedium
import com.animarkode.lida.ui.theme.numberSmall

@Composable
fun HomeScreen(
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(
        state = state,
        onIncrement = viewModel::onAdvance,
        onOpen = onOpen,
        onAdd = onAdd,
    )
}

@Composable
fun HomeContent(
    state: HomeUiState,
    onIncrement: (String) -> Unit,
    onOpen: (String) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val showFab = !state.isLoading && state.hero != null
    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(
                    onClick = onAdd,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.add_title))
                }
            }
        },
    ) { padding ->
        if (state.isLoading) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 24.dp,
                bottom = padding.calculateBottomPadding() + 88.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "title") {
                Text(
                    stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .semantics { heading() }
                        .padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
                )
            }
            item(key = "hero") {
                val hero = state.hero
                Box(modifier = Modifier.padding(bottom = 10.dp)) {
                    if (hero != null) {
                        HeroCard(hero, onIncrement = { onIncrement(hero.id) }, onOpen = { onOpen(hero.id) })
                    } else {
                        EmptyHero(onAdd)
                    }
                }
            }
            if (state.upNext.isNotEmpty()) {
                item(key = "up-next-header") {
                    Text(
                        stringResource(R.string.home_up_next),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .semantics { heading() }
                            .padding(start = 4.dp, bottom = 6.dp),
                    )
                }
                itemsIndexed(state.upNext, key = { _, item -> item.id }) { index, item ->
                    val round = 20.dp
                    val small = 4.dp
                    val shape = RoundedCornerShape(
                        topStart = if (index == 0) round else small,
                        topEnd = if (index == 0) round else small,
                        bottomStart = if (index == state.upNext.lastIndex) round else small,
                        bottomEnd = if (index == state.upNext.lastIndex) round else small,
                    )
                    UpNextRow(item, shape, onClick = { onOpen(item.id) }, modifier = Modifier.animateItem())
                }
            }
            item(key = "month-header") {
                Text(
                    stringResource(R.string.home_this_month),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .semantics { heading() }
                        .padding(start = 4.dp, top = 22.dp, bottom = 10.dp),
                )
            }
            item(key = "stats") { StatsRow(state.stats) }
        }
    }
}

@Composable
private fun HeroCard(item: WatchItem, onIncrement: () -> Unit, onOpen: () -> Unit) {
    // Transitional (Task 4 replaces this with per-kind progress UI).
    val series = item.progress as? SeriesProgress
    val season = series?.season
    val episode = series?.episode
    val timestamp = series?.timestamp ?: (item.progress as? MovieProgress)?.timestamp
    Surface(
        shape = HeroShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.home_continue).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    item.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                item.platform?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium)
                }
            }
            val isSeries = item.kind == Kind.SERIES
            if (isSeries || timestamp != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Bottom) {
                    if (isSeries) {
                        key(item.id) {
                            AnimatedCounterText(
                                if (episode != null) {
                                    stringResource(R.string.season_episode, season ?: 1, episode)
                                } else {
                                    stringResource(R.string.season_episode_empty)
                                },
                                style = MaterialTheme.typography.numberLarge,
                            )
                        }
                    }
                    timestamp?.let { Text(it, style = MaterialTheme.typography.numberMedium) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isSeries) {
                    Button(
                        onClick = onIncrement,
                        contentPadding = PaddingValues(start = 16.dp, end = 20.dp),
                    ) {
                        Icon(painterResource(R.drawable.ic_check), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            if (episode != null) {
                                stringResource(R.string.watched_episode, episode)
                            } else {
                                stringResource(R.string.start_episode)
                            },
                        )
                    }
                }
                OutlinedButton(
                    onClick = onOpen,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onPrimaryContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(stringResource(R.string.home_details))
                }
            }
        }
    }
}

@Composable
private fun EmptyHero(onAdd: () -> Unit) {
    Surface(
        shape = HeroShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.home_empty_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.home_empty_hint), style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onAdd, contentPadding = PaddingValues(start = 16.dp, end = 24.dp)) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.add_title), modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun UpNextRow(
    item: WatchItem,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Transitional (Task 4 replaces this with per-kind progress UI).
    val series = item.progress as? SeriesProgress
    val season = series?.season
    val episode = series?.episode
    val timestamp = series?.timestamp ?: (item.progress as? MovieProgress)?.timestamp
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    metaText(item),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val trailing = if (item.kind == Kind.SERIES && episode != null) {
                stringResource(R.string.season_episode, season ?: 1, episode)
            } else {
                timestamp
            }
            trailing?.let {
                Text(it, style = MaterialTheme.typography.numberSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun StatsRow(stats: MonthStats) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        StatTile(
            stats.episodes,
            pluralStringResource(R.plurals.stat_episodes, stats.episodes),
            Modifier.weight(1f),
            highlighted = true,
        )
        StatTile(stats.movies, pluralStringResource(R.plurals.stat_movies, stats.movies), Modifier.weight(1f))
        StatTile(stats.finished, pluralStringResource(R.plurals.stat_finished, stats.finished), Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(value: Int, label: String, modifier: Modifier = Modifier, highlighted: Boolean = false) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (highlighted) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.numberLarge)
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
