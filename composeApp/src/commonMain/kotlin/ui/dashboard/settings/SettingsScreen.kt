package ui.dashboard.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import data.preferences.model.DateFormatPreference
import data.preferences.model.ThemePreference
import rateUsStoreLink
import ui.ClearFocusOnKeyboardHidden
import ui.component.AwakeHoursLabels
import ui.component.AwakeHoursPicker
import ui.component.BackRow
import ui.component.ClearOfFades
import ui.component.Edge
import ui.component.ScreenTitle
import ui.component.TouchTarget
import ui.component.TypedAwakeHours
import ui.component.bottomEdge
import ui.component.fadeOutAbove
import ui.component.fadeOutBelow
import ui.component.focusOutline
import ui.formMargins
import ui.theme.LocalTwilightColors
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle

private val YourHours = AwakeHoursLabels("You\u2019re usually awake", wakesUp = "Wake up", goesToSleep = "Go to sleep")

private val Links = listOf(
    "Send feedback" to "mailto:delacrixmorgan@gmail.com?subject=Twilight%20-%20App%20Feedback",
    "Privacy policy" to "https://github.com/delacrixmorgan/twilight-kmp/blob/main/PRIVACY_POLICY.md",
    "Rate Twilight" to rateUsStoreLink,
    "Source code" to "https://github.com/delacrixmorgan/twilight-kmp",
)

@Composable
fun SettingsScreen(state: SettingsUiState, onAction: (SettingsAction) -> Unit, onBack: () -> Unit) {
    if (!state.isLoaded) return

    val colors = LocalTwilightColors.current
    val typedHours = remember { TypedAwakeHours() }
    val focusManager = LocalFocusManager.current
    ClearFocusOnKeyboardHidden()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } }
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
            .imePadding()
    ) {
        val margins = formMargins(maxWidth)
        Column(Modifier.fillMaxSize()) {
            BackRow(colors, Modifier.padding(margins), onBack = {
                // A time that's still being typed counts too.
                val hours = typedHours.finish(state.awakeHours)
                if (hours != state.awakeHours) onAction(SettingsAction.OnHoursChanged(hours))
                onBack()
            })
            BoxWithConstraints(Modifier.weight(1f)) {
                val height = maxHeight
                val scrollState = rememberScrollState()
                ClearOfFades {
                    Column(
                        Modifier
                            .fadeOutAbove { scrollState.canScrollBackward }
                            .fadeOutBelow { scrollState.canScrollForward }
                            .verticalScroll(scrollState)
                            .heightIn(min = height)
                            .padding(margins)
                            .padding(bottom = bottomEdge(30.dp))
                    ) {
                        ScreenTitle("Settings", colors)
                        AwakeHoursPicker(
                            hours = state.awakeHours,
                            typed = typedHours,
                            is24Hour = state.is24Hour,
                            labels = YourHours,
                            colors = colors,
                            onChange = { onAction(SettingsAction.OnHoursChanged(it)) },
                            modifier = Modifier.padding(top = 20.dp, bottom = 20.dp),
                        )
                        Choices(state, colors, onAction)
                        Links(colors, Modifier.padding(top = 28.dp))
                        // The version is at the bottom, or after the rest when that takes up more than the screen.
                        Spacer(Modifier.weight(1f))
                        BasicText(
                            text = state.version,
                            modifier = Modifier.padding(start = Edge, top = 28.dp, end = Edge),
                            style = twilightTextStyle(14),
                            color = { colors.text },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Choices(state: SettingsUiState, colors: TwilightColors, onAction: (SettingsAction) -> Unit) {
    SettingChoice(
        name = "Clock",
        options = DateFormatPreference.entries.map { it to it.label },
        chosen = state.clock,
        colors = colors,
        onChoose = { onAction(SettingsAction.OnClockChosen(it)) },
    )
    SettingChoice(
        name = "Show people by",
        options = listOf(true to "Name", false to "City"),
        chosen = state.locationFormat.showsNames,
        colors = colors,
        onChoose = { onAction(SettingsAction.OnShowNamesChosen(it)) },
    )
    SettingSwitch(
        name = "Show GMT offset",
        isOn = state.locationFormat.showsOffset,
        colors = colors,
        onChange = { onAction(SettingsAction.OnShowOffsetChanged(it)) },
    )
    SettingChoice(
        name = "Theme",
        options = ThemePreference.entries.map { it to it.label },
        chosen = state.theme,
        colors = colors,
        onChoose = { onAction(SettingsAction.OnThemeChosen(it)) },
    )
}

@Composable
private fun Links(colors: TwilightColors, modifier: Modifier) = Column(modifier) {
    val uriHandler = LocalUriHandler.current
    Links.forEach { (name, address) ->
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .focusOutline({ colors.text }, inset = 4.dp)
                .clickable(role = Role.Button) {
                    // Without an app for it, such as one for email, Android throws this.
                    try {
                        uriHandler.openUri(address)
                    } catch (_: IllegalArgumentException) {
                    }
                }
                .heightIn(min = TouchTarget)
                .padding(horizontal = Edge),
            contentAlignment = Alignment.CenterStart,
        ) {
            BasicText(name, style = twilightTextStyle(17), color = { colors.text })
        }
    }
}
