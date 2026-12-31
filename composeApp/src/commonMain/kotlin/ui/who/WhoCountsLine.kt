package ui.who

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import org.jetbrains.compose.resources.painterResource
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_choose
import ui.component.TouchTarget
import ui.component.focusOutline
import ui.component.iconSize
import ui.theme.TwilightColors

/** The arrow is drawn at 20 where other icons are 24, and grows along with them. */
internal val chooseIconSize: Dp
    @Composable get() = iconSize * (20f / 24)
internal val ChooseIconGap = 2.dp

/**
 * Says who counts and opens "Who's it for?".
 *
 * @param edge where the text starts, from the left
 * @param textBottom how far the text is from its bottom, or null for halfway up
 */
@Composable
internal fun WhoCountsLine(
    text: String,
    colors: () -> TwilightColors,
    style: TextStyle,
    edge: Dp,
    onClick: () -> Unit,
    textBottom: Dp? = null,
) {
    val inputMode = LocalInputModeManager.current
    val arrow = painterResource(Res.drawable.ic_choose)
    Row(
        modifier = Modifier
            // While touching, buttons can't be focused, and a screen reader would start again from the top.
            .focusProperties { canFocus = inputMode.inputMode == InputMode.Touch }
            .focusable()
            .focusOutline({ colors().text }, inset = 4.dp)
            .clickable(role = Role.Button, onClickLabel = "Choose who it\u2019s for", onClick = onClick)
            .heightIn(min = TouchTarget)
            .padding(start = edge, end = 8.dp, bottom = textBottom ?: 0.dp),
        verticalAlignment = if (textBottom == null) Alignment.CenterVertically else Alignment.Bottom,
    ) {
        BasicText(text, Modifier.weight(1f, fill = false), style = style, color = { colors().text })
        Spacer(
            Modifier.padding(start = ChooseIconGap).size(chooseIconSize).drawBehind {
                with(arrow) { draw(size, colorFilter = ColorFilter.tint(colors().text)) }
            }
        )
    }
}

/**
 * What a screen with "Who's it for?" does when that opens and closes. Back closes it before anything else.
 *
 * @param openedFrom gets the focus back when it closes
 */
@Composable
internal fun WhoItsForEffects(
    isOpen: Boolean,
    openedFrom: FocusRequester,
    onOpened: () -> Unit,
    onClosed: () -> Unit,
    onClose: () -> Unit,
) {
    val currentOnOpened by rememberUpdatedState(onOpened)
    val currentOnClosed by rememberUpdatedState(onClosed)
    var wasOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isOpen) {
        if (isOpen) currentOnOpened() else currentOnClosed()
        if (wasOpen && !isOpen) openedFrom.requestFocus()
        wasOpen = isOpen
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = isOpen,
        onBackCompleted = onClose,
    )
}
