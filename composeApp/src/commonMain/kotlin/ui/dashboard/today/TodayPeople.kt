package ui.dashboard.today

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ui.component.Edge
import ui.component.FilledButton
import ui.component.fadeOutBelow
import ui.theme.twilightTextStyle

private const val SLIDE_MILLIS = 400
private val SlideEasing = CubicBezierEasing(0.25f, 1f, 0.35f, 1f)
private val ColumnMinWidth = 280.dp

/** A list that goes on is faded out by this far above where it's cut off. */
private val FadeFromBottom = 18.dp

/** @param fadesOut false when it goes on behind a sheet, which already shows that there's more */
@Composable
internal fun TodayPeople(
    people: List<PersonRow>,
    colors: TodayColors,
    onClick: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    fadesOut: Boolean = true,
) {
    val gridState = rememberLazyGridState()
    val order = people.map { it.id }
    remember(order) {
        // Otherwise the list would follow whoever is at the top to their new place.
        Snapshot.withoutReadObservation {
            gridState.requestScrollToItem(gridState.firstVisibleItemIndex, gridState.firstVisibleItemScrollOffset)
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(ColumnMinWidth),
        modifier = modifier.fadeOutBelow(fromBottom = FadeFromBottom) { fadesOut && gridState.canScrollForward },
        state = gridState,
        contentPadding = PaddingValues(top = 12.dp),
    ) {
        items(people, key = { it.id }) { person ->
            Person(
                person = person,
                colors = colors,
                onClick = onClick,
                modifier = Modifier.animateItem(
                    fadeInSpec = null,
                    placementSpec = tween(SLIDE_MILLIS, easing = SlideEasing),
                    fadeOutSpec = null,
                ),
            )
        }
    }
}

@Composable
private fun Person(person: PersonRow, colors: TodayColors, onClick: (id: String) -> Unit, modifier: Modifier) {
    val nameStyle = twilightTextStyle(17, FontWeight.Medium)
    val timeStyle = twilightTextStyle(50, letterSpacing = -0.04, lineHeight = 1.1)
    val besideStyle = twilightTextStyle(14, FontWeight.Medium)
    val nameColor = ColorProducer {
        colors.palette.text.let { if (person.isAsleep) it.copy(alpha = colors.asleepName) else it }
    }

    Column(
        modifier
            .fillMaxWidth()
            .clickable { onClick(person.id) }
            .heightIn(min = 92.dp)
            .padding(start = Edge, top = 8.dp, bottom = 8.dp)
    ) {
        Row {
            BasicText(
                text = person.name,
                modifier = Modifier.weight(1f, fill = false),
                style = nameStyle,
                color = nameColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BasicText(person.words, style = nameStyle, color = nameColor, softWrap = false)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BasicText(
                text = person.time.digits,
                style = timeStyle,
                color = {
                    colors.palette.text.let { if (person.isAsleep) it.copy(alpha = colors.asleepTime) else it }
                },
                softWrap = false,
            )
            val half = person.time.half?.label
            if (half != null || person.offset != null) {
                // Level with the top and the bottom of the digits.
                Column(
                    modifier = Modifier.heightIn(min = 55.dp).padding(top = 10.dp, bottom = 9.dp),
                    verticalArrangement = if (half == null) Arrangement.Bottom else Arrangement.SpaceBetween,
                ) {
                    half?.let { BasicText(it, style = besideStyle, color = nameColor, softWrap = false) }
                    person.offset?.let { BasicText(it, style = besideStyle, color = nameColor, softWrap = false) }
                }
            }
        }
    }
}

/** Where the list goes until someone is added. */
@Composable
internal fun FirstOpen(colors: TodayColors, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(start = Edge, top = 32.dp, bottom = 16.dp)) {
        BasicText(
            text = "Who do you want to keep up with?",
            modifier = Modifier.widthIn(max = 230.dp),
            style = twilightTextStyle(30, letterSpacing = -0.02, lineHeight = 1.15),
            color = { colors.palette.text },
        )
        Spacer(Modifier.height(57.dp))
        FilledButton(
            text = "Add someone",
            style = twilightTextStyle(17, FontWeight.SemiBold),
            height = 52.dp,
            padding = 24.dp,
            colors = { colors.palette },
            onClick = onAdd,
        )
    }
}
