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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.component.FilledButton
import ui.component.fadeOutBelow
import ui.component.focusOutline
import ui.rememberAnimationsOff
import ui.theme.twilightTextStyle

private const val SLIDE_MILLIS = 400
private val SlideEasing = CubicBezierEasing(0.25f, 1f, 0.35f, 1f)

/** A list that goes on is faded out by this far above where it's cut off. */
private val FadeFromBottom = 18.dp

/**
 * @param middle where the right half of the screen starts, for a list that's wide enough for both
 * @param startsAt what to keep free above the first row
 * @param endsAt and under the last
 * @param fadesOut false when it goes on behind a sheet, which already shows that there's more
 */
@Composable
internal fun TodayPeople(
    people: List<PersonRow>,
    colors: TodayColors,
    onClick: (id: String) -> Unit,
    modifier: Modifier = Modifier,
    sizes: TodaySizes = TodaySizes.Phone,
    middle: Dp? = null,
    startsAt: Dp = if (sizes.isLarge) 20.dp else 12.dp,
    endsAt: Dp = 0.dp,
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

    val animationsOff = rememberAnimationsOff()
    val start = sizes.edge - sizes.columnEdge
    LazyVerticalGrid(
        columns = PeopleColumns(middle?.minus(start), LocalDensity.current.fontScale.coerceAtLeast(1f)),
        modifier = modifier.fadeOutBelow(fromBottom = FadeFromBottom) { fadesOut && gridState.canScrollForward },
        state = gridState,
        contentPadding = PaddingValues(start = start, top = startsAt, bottom = endsAt),
    ) {
        items(people, key = { it.id }) { person ->
            Person(
                person = person,
                colors = colors,
                sizes = sizes,
                onClick = onClick,
                modifier = Modifier.animateItem(
                    fadeInSpec = null,
                    placementSpec = if (animationsOff) null else tween(SLIDE_MILLIS, easing = SlideEasing),
                    fadeOutSpec = null,
                ),
            )
        }
    }
}

/** @see columnWidths */
private data class PeopleColumns(val middle: Dp?, val textScale: Float) : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> =
        columnWidths(availableSize, middle?.roundToPx(), density, textScale)
}

@Composable
private fun Person(
    person: PersonRow,
    colors: TodayColors,
    sizes: TodaySizes,
    onClick: (id: String) -> Unit,
    modifier: Modifier,
) {
    val nameStyle = twilightTextStyle(17, FontWeight.Medium)
    val timeStyle = twilightTextStyle(sizes.people, letterSpacing = -0.04, lineHeight = 1.1)
    val besideStyle = twilightTextStyle(14, FontWeight.Medium)
    val nameColor = ColorProducer {
        colors.palette.text.let { if (person.isAsleep) it.copy(alpha = colors.asleepName) else it }
    }

    Column(
        modifier
            .fillMaxWidth()
            .focusOutline({ colors.palette.text }, inset = 4.dp)
            .clickable(role = Role.Button, onClickLabel = "Edit") { onClick(person.id) }
            .clearAndSetSemantics { contentDescription = person.spoken }
            .heightIn(min = sizes.rowHeight)
            .padding(start = sizes.columnEdge, top = 8.dp, end = if (sizes.isLarge) sizes.columnEdge else 0.dp, bottom = 8.dp)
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
            val grown = sizes.people.toFloat() / TodaySizes.Phone.people
            if (half != null || person.offset != null) {
                // Level with the top and the bottom of the digits.
                Column(
                    modifier = Modifier.heightIn(min = 55.dp * grown).padding(top = 10.dp * grown, bottom = 9.dp * grown),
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
internal fun FirstOpen(colors: TodayColors, edge: Dp, onAdd: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(start = edge, top = 32.dp, bottom = 16.dp)) {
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
