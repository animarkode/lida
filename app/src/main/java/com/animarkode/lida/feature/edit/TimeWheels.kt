package com.animarkode.lida.feature.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.animarkode.lida.R
import com.animarkode.lida.ui.theme.numberTile
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.abs
import kotlin.math.roundToInt

private val RowHeight = 40.dp
private val WheelWidth = 64.dp

/** Three rows show: the chosen value in the middle, its neighbours faded above and below. */
private const val VISIBLE_ROWS = 3

/**
 * Hours, minutes and seconds as three snapping wheels, no keyboard. [seconds] is the whole time;
 * a turned wheel reports the new whole time through [onSecondsChange] once it settles.
 */
@Composable
internal fun TimeWheels(seconds: Int, onSecondsChange: (Int) -> Unit, modifier: Modifier = Modifier) {
    val parts = splitTimestamp(seconds)
    val current by rememberUpdatedState(parts)
    val report by rememberUpdatedState(onSecondsChange)
    Box(modifier = modifier.fillMaxWidth().height(RowHeight * VISIBLE_ROWS), contentAlignment = Alignment.Center) {
        // The band behind the chosen row, across all three wheels.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(RowHeight)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Wheel(parts.hours, 0..99, stringResource(R.string.time_hours)) { report(current.copy(hours = it).totalSeconds) }
            Colon()
            Wheel(parts.minutes, 0..59, stringResource(R.string.time_minutes)) { report(current.copy(minutes = it).totalSeconds) }
            Colon()
            Wheel(parts.seconds, 0..59, stringResource(R.string.time_seconds)) { report(current.copy(seconds = it).totalSeconds) }
        }
    }
}

@Composable
private fun Colon() {
    Text(":", style = MaterialTheme.typography.numberTile, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Wheel(value: Int, range: IntRange, label: String, onValueChange: (Int) -> Unit) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = value - range.first)
    val centered by remember(state) { derivedStateOf { state.centeredIndex() } }
    val latestValue by rememberUpdatedState(value)
    val latestOnChange by rememberUpdatedState(onValueChange)

    // A wheel the finger let go of reports where it settled.
    LaunchedEffect(state) {
        snapshotFlow { if (state.isScrollInProgress) null else centered }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { index -> if (range.first + index != latestValue) latestOnChange(range.first + index) }
    }
    // A value set from outside (Reset, clear, a semantics action) turns the wheel to it.
    LaunchedEffect(value) {
        val target = value - range.first
        if (!state.isScrollInProgress && centered != target) state.scrollToItem(target)
    }

    val textColor = MaterialTheme.colorScheme.onSurface
    val dimColor = MaterialTheme.colorScheme.onSurfaceVariant
    LazyColumn(
        state = state,
        flingBehavior = rememberSnapFlingBehavior(state),
        contentPadding = PaddingValues(vertical = RowHeight * (VISIBLE_ROWS / 2)),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(WheelWidth)
            .height(RowHeight * VISIBLE_ROWS)
            .nestedScroll(KeepScrollInside)
            .fadeEdges()
            .clearAndSetSemantics {
                contentDescription = label
                stateDescription = "%02d".format(value)
                progressBarRangeInfo = ProgressBarRangeInfo(
                    current = value.toFloat(),
                    range = range.first.toFloat()..range.last.toFloat(),
                    steps = range.last - range.first - 1,
                )
                setProgress { target ->
                    latestOnChange(target.roundToInt().coerceIn(range))
                    true
                }
            },
    ) {
        items(count = range.last - range.first + 1) { index ->
            Text(
                "%02d".format(range.first + index),
                style = MaterialTheme.typography.numberTile,
                color = if (index == centered) textColor else dimColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.height(RowHeight).wrapContentHeight(),
            )
        }
    }
}

/** The row whose middle is nearest the middle of the wheel. */
private fun LazyListState.centeredIndex(): Int {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index ?: firstVisibleItemIndex
}

/** Rows fade out towards the top and bottom edges. */
private fun Modifier.fadeEdges(): Modifier = this
    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, 0.34f to Color.Black, 0.66f to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

/** A wheel at its end does not hand the leftover drag to the sheet, so the sheet never moves under it. */
private object KeepScrollInside : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = available

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available
}
