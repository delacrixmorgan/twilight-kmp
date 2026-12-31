package ui.who

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_tick
import ui.component.Edge
import ui.component.FilledButton
import ui.component.TouchTarget
import ui.component.bottomEdge
import ui.component.focusOutline
import ui.component.iconSize
import ui.theme.Faded
import ui.theme.TwilightColors
import ui.theme.opacity
import ui.theme.twilightTextStyle

private const val TITLE = "Who\u2019s it for?"
private const val LINE_OPACITY = 0.7f
private val CornerSize = 28.dp

/** With less height than this, the shared time scrolls along with the boxes. Larger text needs more. */
private val RoomToPin = 440.dp

/**
 * Says who counts. It's a sheet that leaves the screen under it in use, so nothing is dimmed.
 *
 * @param isOpen it's for the caller to change, when [onClose] asks for it
 * @param isPanel it doesn't reach the sides of the screen, so it needs a line there too
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhoItsForSheet(
    state: WhoItsForUiState,
    sheet: WhoItsForSheetState,
    isOpen: Boolean,
    isPanel: Boolean,
    colors: () -> TwilightColors,
    onEveryoneClick: () -> Unit,
    onPersonClick: (id: String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnClose by rememberUpdatedState(onClose)
    LaunchedEffect(sheet, isOpen) {
        if (isOpen) {
            sheet.openUntilSwipedAway()
            currentOnClose()
        } else {
            sheet.close()
        }
    }

    val isVisible by remember(sheet) { derivedStateOf { sheet.covered > 0 } }
    val contentColor = LocalContentColor.current
    BottomSheetScaffold(
        sheetContent = { if (isOpen || isVisible) Content(state, isOpen, isPanel, colors, onEveryoneClick, onPersonClick, onClose) },
        modifier = modifier.onSizeChanged { sheet.roomHeight = it.height },
        scaffoldState = rememberBottomSheetScaffoldState(sheet.material),
        sheetPeekHeight = 0.dp,
        sheetMaxWidth = Dp.Unspecified,
        sheetShape = RectangleShape,
        sheetContainerColor = Color.Transparent,
        sheetContentColor = contentColor,
        sheetShadowElevation = 0.dp,
        sheetDragHandle = null,
        snackbarHost = {},
        containerColor = Color.Transparent,
        contentColor = contentColor,
        content = {},
    )
}

@Composable
private fun Content(
    state: WhoItsForUiState,
    isOpen: Boolean,
    isPanel: Boolean,
    colors: () -> TwilightColors,
    onEveryoneClick: () -> Unit,
    onPersonClick: (id: String) -> Unit,
    onClose: () -> Unit,
) = BoxWithConstraints(
    Modifier
        .fillMaxWidth()
        .drawBehind { drawSheet(colors(), isPanel) }
        .semantics {
            paneTitle = TITLE
            dismiss {
                onClose()
                true
            }
        }
) {
    val isPinned = maxHeight >= RoomToPin * LocalDensity.current.fontScale.coerceAtLeast(1f)
    Column {
        Top(hasDone = !state.isNobody, isOpen, colors, onClose)
        val everyone = @Composable {
            WhoBox("Everyone", beside = null, state.isEveryone, colors, onEveryoneClick)
            Hairline(colors, Modifier.padding(vertical = 3.dp))
        }
        if (isPinned) everyone()
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (!isPinned) everyone()
            state.people.forEach { person ->
                WhoBox(person.label, person.beside, person.isChosen, colors, onClick = { onPersonClick(person.id) })
            }
            if (!isPinned) Bottom(state, colors)
        }
        if (isPinned) Bottom(state, colors)
    }
    Handle(colors, onClose, Modifier.align(Alignment.TopCenter))
}

/** On a phone its sides and bottom are just outside the screen, so that the line only shows along the top. */
private fun DrawScope.drawSheet(colors: TwilightColors, isPanel: Boolean) {
    val line = 1.dp.toPx()
    val beside = if (isPanel) line / 2 else -line / 2
    val topLeft = Offset(beside, line / 2)
    val size = Size(size.width - beside * 2, size.height + CornerSize.toPx() * 2)
    val corners = CornerRadius(CornerSize.toPx())
    drawRoundRect(colors.background, topLeft, size, corners)
    drawRoundRect(colors.text.copy(alpha = LINE_OPACITY), topLeft, size, corners, Stroke(line))
}

@Composable
private fun Handle(colors: () -> TwilightColors, onClose: () -> Unit, modifier: Modifier) = Box(
    modifier
        .size(88.dp, 24.dp)
        .focusOutline({ colors().text })
        .clickable(interactionSource = null, indication = null, role = Role.Button, onClick = onClose)
        .semantics { contentDescription = "Close" }
        .drawBehind {
            val handle = Size(36.dp.toPx(), 4.dp.toPx())
            drawRoundRect(
                color = colors().text.copy(alpha = 0.6f),
                topLeft = Offset((size.width - handle.width) / 2, 9.dp.toPx()),
                size = handle,
                cornerRadius = CornerRadius(handle.height / 2),
            )
        }
)

@Composable
private fun Top(hasDone: Boolean, isOpen: Boolean, colors: () -> TwilightColors, onClose: () -> Unit) {
    // So that a screen reader goes on from here, and not from under the sheet.
    val title = remember { FocusRequester() }
    LaunchedEffect(isOpen) { if (isOpen) title.requestFocus() }

    Row(
        modifier = Modifier.fillMaxWidth().padding(start = Edge, top = 28.dp, end = Edge, bottom = 8.dp).heightIn(min = TouchTarget),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = TITLE,
            modifier = Modifier.weight(1f).focusRequester(title).focusable().semantics { heading() },
            style = twilightTextStyle(26, letterSpacing = -0.02),
            color = { colors().text },
        )
        if (hasDone) {
            val style = twilightTextStyle(16, FontWeight.SemiBold, growsTo = 1.5f)
            FilledButton("Done", style, height = TouchTarget, padding = 18.dp, colors, onClose)
        }
    }
}

@Composable
private fun Hairline(colors: () -> TwilightColors, modifier: Modifier = Modifier) = Spacer(
    modifier
        .padding(horizontal = Edge)
        .fillMaxWidth()
        .height(1.dp)
        .drawBehind { drawRect(colors().text, alpha = LINE_OPACITY) }
)

/**
 * @param beside what goes after the [label], or under it when it doesn't fit
 * @param isEnabled when it isn't, it's as faint as a setting that isn't chosen
 */
@Composable
internal fun WhoBox(
    label: String,
    beside: String?,
    isTicked: Boolean,
    colors: () -> TwilightColors,
    onClick: () -> Unit,
    isEnabled: Boolean = true,
) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .focusOutline({ colors().text }, inset = 2.dp)
        .toggleable(isTicked, enabled = isEnabled, role = Role.Checkbox) { onClick() }
        .heightIn(min = TouchTarget)
        .padding(horizontal = Edge),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicText(
            text = label,
            style = twilightTextStyle(17, FontWeight.Medium),
            color = {
                with(colors()) { if (isEnabled) text else text.copy(alpha = Faded.NotChosen.opacity(text, background)) }
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (beside != null) {
            BasicText(
                text = beside,
                style = twilightTextStyle(17),
                color = { with(colors()) { text.copy(alpha = Faded.Country.opacity(text, background)) } },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    val tick = painterResource(Res.drawable.ic_tick)
    Spacer(
        Modifier.size(iconSize).drawBehind {
            val palette = colors()
            val line = 1.7.dp.toPx()
            if (isTicked) drawRect(palette.button)
            drawRect(
                color = palette.text,
                topLeft = Offset(line / 2, line / 2),
                size = Size(size.width - line, size.height - line),
                alpha = if (isEnabled) 1f else 0.4f,
                style = Stroke(line),
            )
            if (isTicked) with(tick) { draw(size, colorFilter = ColorFilter.tint(palette.buttonLabel)) }
        }
    )
}

/** When they're all awake, and what the choice does. */
@Composable
private fun Bottom(state: WhoItsForUiState, colors: () -> TwilightColors) = Column(
    Modifier.padding(bottom = bottomEdge(20.dp))
) {
    Hairline(colors, Modifier.padding(top = 4.dp, bottom = 12.dp))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Edge)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            text = state.shared.words,
            modifier = Modifier.alignByBaseline(),
            style = twilightTextStyle(17, FontWeight.Medium),
            color = { colors().text },
        )
        // Without a time it still takes up its height, so nothing jumps while ticking.
        BasicText(
            text = state.shared.time.orEmpty(),
            modifier = Modifier.alignByBaseline(),
            style = twilightTextStyle(34, letterSpacing = -0.04, lineHeight = 1.15),
            color = { colors().text },
        )
    }
    BasicText(
        text = "You always count. A picture you share shows only the people chosen here.",
        modifier = Modifier.padding(start = Edge, top = 5.dp, end = Edge),
        style = twilightTextStyle(15, lineHeight = 1.35),
        color = { colors().text },
    )
}
