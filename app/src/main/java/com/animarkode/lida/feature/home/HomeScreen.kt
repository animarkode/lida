package com.animarkode.lida.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.animarkode.lida.R
import com.animarkode.lida.data.model.WatchItem
import com.animarkode.lida.data.model.enums.Kind
import com.animarkode.lida.ui.components.ItemRow
import com.animarkode.lida.ui.components.PillChip
import com.animarkode.lida.ui.components.ScreenScaffold
import com.animarkode.lida.ui.components.groupedShape
import com.animarkode.lida.ui.kind.ui
import com.animarkode.lida.ui.theme.HeroShape
import com.animarkode.lida.ui.theme.SegmentShape
import com.animarkode.lida.ui.theme.numberTile
import kotlinx.coroutines.launch

/** Test tag of the Home pager that holds one page per kind. */
const val HOME_PAGER_TAG = "home_pager"

/** Test tag of the hero card. */
const val HOME_HERO_TAG = "home_hero"

@Composable
fun HomeScreen(
    onOpen: (String) -> Unit,
    onKindShown: (Kind) -> Unit,
    bottomPadding: Dp,
    viewModel: HomeViewModel = viewModel(factory = HomeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeContent(state = state, onOpen = onOpen, onKindShown = onKindShown, bottomPadding = bottomPadding)
}

/**
 * One page per kind behind tonal kind chips. The page shown is reported through [onKindShown], so the add
 * button outside this screen adds that kind.
 */
@Composable
fun HomeContent(
    state: HomeUiState,
    onOpen: (String) -> Unit,
    onKindShown: (Kind) -> Unit,
    bottomPadding: Dp,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) {
        ScreenScaffold(title = "", modifier = modifier) {}
        return
    }
    // Created only once the data is in, so the first page is the loaded initialKind and later
    // initialKind changes never move the user. rememberPagerState is saveable: the tab survives recreation.
    val pagerState = rememberPagerState(initialPage = state.initialKind.ordinal) { Kind.entries.size }
    val kind = Kind.entries[pagerState.currentPage]
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { onKindShown(Kind.entries[it]) }
    }
    ScreenScaffold(title = stringResource(kind.ui().continueHeading), modifier = modifier) {
        KindChips(pagerState)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize().testTag(HOME_PAGER_TAG),
            key = { page -> Kind.entries[page] },
        ) { page ->
            HomePage(kind = Kind.entries[page], tab = state.tab(Kind.entries[page]), bottomPadding = bottomPadding, onOpen = onOpen)
        }
    }
}

@Composable
private fun KindChips(pagerState: PagerState) {
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.kind_tabs)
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
        Kind.entries.forEachIndexed { index, kind ->
            PillChip(
                selected = pagerState.currentPage == index,
                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                label = stringResource(kind.ui().tabLabel),
                icon = kind.ui().icon,
            )
        }
    }
}

/** One kind's page: the latest item as the hero, then the others. */
@Composable
private fun HomePage(kind: Kind, tab: HomeTab, bottomPadding: Dp, onOpen: (String) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val hero = tab.hero
        if (hero == null) {
            item(key = "empty") { EmptyKind(kind) }
            return@LazyColumn
        }
        item(key = "hero") { HeroCard(hero, onOpen = { onOpen(hero.id) }, modifier = Modifier.padding(bottom = 12.dp)) }
        if (tab.upNext.isNotEmpty()) {
            item(key = "also-header") {
                Text(
                    stringResource(kind.ui().alsoHeading),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .semantics { heading() }
                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp),
                )
            }
            itemsIndexed(tab.upNext, key = { _, item -> item.id }) { index, item ->
                ItemRow(
                    item = item,
                    shape = groupedShape(index, tab.upNext.size),
                    onClick = { onOpen(item.id) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(item: WatchItem, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val kindUi = item.kind.ui()
    val description = stringResource(R.string.update_progress_for, item.title)
    Surface(
        onClick = onOpen,
        shape = HeroShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .fillMaxWidth()
            .testTag(HOME_HERO_TAG)
            .semantics { contentDescription = description },
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .background(MaterialTheme.colorScheme.surface, SegmentShape)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painterResource(kindUi.icon),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            item.platform?.takeIf { it.isNotBlank() } ?: stringResource(kindUi.label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    painterResource(R.drawable.ic_edit),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kindUi.tiles(item.progress).forEach { tile ->
                    Column(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            stringResource(tile.label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(tile.value, style = MaterialTheme.typography.numberTile)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyKind(kind: Kind) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painterResource(kind.ui().icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Text(
            stringResource(R.string.home_empty_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(
            stringResource(R.string.home_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
