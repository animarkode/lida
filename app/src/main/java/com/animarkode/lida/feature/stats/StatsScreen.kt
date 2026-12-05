package com.animarkode.lida.feature.stats

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.LidaMotion
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.ui.components.PillChip
import com.animarkode.lida.ui.components.ScreenScaffold
import com.animarkode.lida.ui.theme.SegmentShape
import com.animarkode.lida.ui.theme.numberLarge
import com.animarkode.lida.ui.theme.numberMedium
import com.animarkode.lida.ui.theme.numberSmall
import java.time.format.TextStyle

/** Test tag of the bar chart; its content description lists every bar. */
const val STATS_CHART_TAG = "stats_chart"

@Composable
fun StatsScreen(
    bottomPadding: Dp,
    viewModel: StatsViewModel = viewModel(factory = StatsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    StatsContent(state = state, onPeriodChange = viewModel::onPeriodChange, bottomPadding = bottomPadding)
}

@Composable
fun StatsContent(
    state: StatsUiState,
    onPeriodChange: (StatsPeriod) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    ScreenScaffold(title = stringResource(R.string.stats_title), modifier = modifier) {
        PeriodChips(state.period, onPeriodChange)
        if (state.isLoading) return@ScreenScaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Totals(state.period, state.stats.totals)
            Chart(state.period, state.stats.bars)
            MostWatched(state.stats.top)
        }
    }
}

@Composable
private fun PeriodChips(selected: StatsPeriod, onPeriodChange: (StatsPeriod) -> Unit) {
    val label = stringResource(R.string.stats_periods)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 4.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatsPeriod.entries.forEach { period ->
            PillChip(selected = period == selected, onClick = { onPeriodChange(period) }, label = stringResource(period.label))
        }
    }
}

@Composable
private fun Totals(period: StatsPeriod, totals: StatsTotals) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(period.heading),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 8.dp).semantics { heading() },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(totals.episodes, pluralStringResource(R.plurals.stat_episodes, totals.episodes), Modifier.weight(1f))
            StatTile(totals.chapters, pluralStringResource(R.plurals.stat_chapters, totals.chapters), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(totals.movies, pluralStringResource(R.plurals.stat_movies, totals.movies), Modifier.weight(1f))
            StatTile(totals.finished, pluralStringResource(R.plurals.stat_finished, totals.finished), Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(value: Int, label: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // The number rolls up or down when the period changes.
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    val up = targetState > initialState
                    (slideInVertically { if (up) it else -it } + fadeIn()) togetherWith
                        (slideOutVertically { if (up) -it else it } + fadeOut()) using SizeTransform(clip = false)
                },
                label = "statValue",
            ) { shown ->
                Text(shown.toString(), style = MaterialTheme.typography.numberLarge)
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val BarAreaHeight = 92.dp

@Composable
private fun Chart(period: StatsPeriod, bars: List<StatsBar>) {
    val labels = bars.map { barLabel(it.key) }
    val parts = bars.zip(labels).map { (bar, label) -> stringResource(R.string.chart_bar_description, label, bar.count) }
    val description = parts.joinToString()
    val max = bars.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    stringResource(R.string.chart_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                Text(stringResource(period.chartBy), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .testTag(STATS_CHART_TAG)
                    .clearAndSetSemantics { contentDescription = description },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                bars.zip(labels).forEachIndexed { index, (bar, label) ->
                    // Bars spring to their new height; keyed by position so a period change regrows them in place.
                    val barHeight by key(period, index) {
                        animateDpAsState(
                            targetValue = maxOf(3.dp, BarAreaHeight * bar.count / max),
                            animationSpec = LidaMotion.slowSpatialSpec(),
                            label = "barHeight",
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom),
                    ) {
                        Text(bar.count.toString(), style = MaterialTheme.typography.numberSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 32.dp)
                                .height(barHeight)
                                .background(
                                    if (bar.count > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp),
                                ),
                        )
                        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun barLabel(key: BarKey): String {
    val locale = LocalConfiguration.current.locales[0]
    return when (key) {
        is BarKey.Day -> key.day.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
        is BarKey.Week -> stringResource(R.string.chart_week_bar, key.number)
        is BarKey.MonthOf -> key.month.getDisplayName(TextStyle.NARROW_STANDALONE, locale)
        is BarKey.Year -> key.year.toString()
    }
}

@Composable
private fun MostWatched(top: List<TopTitle>) {
    Column {
        Text(
            stringResource(R.string.most_watched),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp).semantics { heading() },
        )
        if (top.isEmpty()) {
            Text(
                stringResource(R.string.most_watched_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            )
        }
        top.forEachIndexed { index, title ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    (index + 1).toString(),
                    style = MaterialTheme.typography.numberMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(28.dp),
                )
                Text(title.title, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    unitsText(title),
                    style = MaterialTheme.typography.numberSmall,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh, SegmentShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun unitsText(title: TopTitle): String = when (title.kind) {
    Kind.SERIES -> pluralStringResource(R.plurals.units_episodes, title.units, title.units)
    Kind.MANGA -> pluralStringResource(R.plurals.units_chapters, title.units, title.units)
    Kind.MOVIE -> stringResource(R.string.units_movie)
}

@get:StringRes
private val StatsPeriod.label: Int
    get() = when (this) {
        StatsPeriod.WEEK -> R.string.period_week
        StatsPeriod.MONTH -> R.string.period_month
        StatsPeriod.YEAR -> R.string.period_year
        StatsPeriod.ALL -> R.string.period_all
    }

@get:StringRes
private val StatsPeriod.heading: Int
    get() = when (this) {
        StatsPeriod.WEEK -> R.string.stats_heading_week
        StatsPeriod.MONTH -> R.string.stats_heading_month
        StatsPeriod.YEAR -> R.string.stats_heading_year
        StatsPeriod.ALL -> R.string.stats_heading_all
    }

@get:StringRes
private val StatsPeriod.chartBy: Int
    get() = when (this) {
        StatsPeriod.WEEK -> R.string.chart_by_day
        StatsPeriod.MONTH -> R.string.chart_by_week
        StatsPeriod.YEAR -> R.string.chart_by_month
        StatsPeriod.ALL -> R.string.chart_by_year
    }
