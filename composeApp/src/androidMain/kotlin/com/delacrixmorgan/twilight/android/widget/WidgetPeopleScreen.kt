package com.delacrixmorgan.twilight.android.widget

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ui.component.BackRow
import ui.component.Edge
import ui.component.FilledButton
import ui.component.ScreenTitle
import ui.component.bottomEdge
import ui.component.fadeOutAbove
import ui.component.fadeOutBelow
import ui.component.wideButtonHeight
import ui.formMargins
import ui.theme.LocalTwilightColors
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle
import ui.who.WhoBox

/** Opened from the home screen, to pick who's on one widget. */
@Composable
internal fun WidgetPeopleScreen(
    state: WidgetPeopleUiState,
    onAction: (WidgetPeopleAction) -> Unit,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val currentOnSaved by rememberUpdatedState(onSaved)
    LaunchedEffect(state.isSaved) { if (state.isSaved) currentOnSaved() }
    if (!state.isLoaded) return

    val colors = LocalTwilightColors.current
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        Column(Modifier.fillMaxSize().padding(formMargins(maxWidth))) {
            BackRow(colors, onBack = onBack)
            val scrollState = rememberScrollState()
            Column(
                Modifier
                    .weight(1f)
                    .fadeOutAbove { scrollState.canScrollBackward }
                    .fadeOutBelow { scrollState.canScrollForward }
                    .verticalScroll(scrollState)
                    .padding(bottom = 16.dp)
            ) {
                ScreenTitle("Who\u2019s on this widget?", colors)
                Explanation(state.explanation, colors)
                state.people.forEach { person ->
                    WhoBox(
                        label = person.label,
                        beside = person.beside,
                        isTicked = person.isChosen,
                        colors = { colors },
                        onClick = { onAction(WidgetPeopleAction.OnPersonClick(person.id)) },
                        isEnabled = person.isChosen || !state.isFull,
                    )
                }
            }
            val labelStyle = twilightTextStyle(17, FontWeight.SemiBold)
            FilledButton(
                text = "Done",
                style = labelStyle,
                height = wideButtonHeight(labelStyle),
                padding = 24.dp,
                colors = { colors },
                onClick = { onAction(WidgetPeopleAction.OnDone) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Edge, top = 8.dp, end = Edge, bottom = bottomEdge(28.dp)),
            )
        }
    }
}

private val WidgetPeopleUiState.explanation: String
    get() = when {
        people.isEmpty() -> "Nobody\u2019s been added yet. Once they are, they\u2019ll show up here."
        room == 1 -> "Pick one person. Until you do, it\u2019s whoever comes first in Twilight."
        else -> "You, and up to ${if (room == 2) "two" else "five"} people. " +
                "Until you pick any, it\u2019s whoever comes first in Twilight."
    }

@Composable
private fun Explanation(text: String, colors: TwilightColors) = BasicText(
    text = text,
    modifier = Modifier.padding(start = Edge, top = 8.dp, end = Edge, bottom = 16.dp),
    style = twilightTextStyle(15, lineHeight = 1.35),
    color = { colors.text },
)
