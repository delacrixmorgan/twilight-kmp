package ui.dashboard.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ui.component.Edge
import ui.component.focusOutline
import ui.theme.Faded
import ui.theme.TwilightColors
import ui.theme.opacity
import ui.theme.twilightTextStyle

private val RowHeight = 52.dp

/** Inside each end of a choice. Its text lines up with the rest of the screen, so its pill reaches past that. */
private val PillPadding = 12.dp
private val BetweenNameAndChoices = 8.dp

private val nameStyle @Composable get() = twilightTextStyle(17)
private val choiceStyle @Composable get() = twilightTextStyle(17, FontWeight.Medium)

/** One of a few, beside the [name] or, when they don't fit there, under it and one to a line. */
@Composable
internal fun <T> SettingChoice(
    name: String,
    options: List<Pair<T, String>>,
    chosen: T,
    colors: TwilightColors,
    onChoose: (T) -> Unit,
) = BoxWithConstraints(Modifier.fillMaxWidth()) {
    val choices = @Composable {
        options.forEach { (option, label) -> Choice(label, option == chosen, colors, onClick = { onChoose(option) }) }
    }
    if (fitsBeside(maxWidth, name, options.map { it.second })) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = RowHeight).padding(start = Edge, end = Edge - PillPadding),
            Arrangement.SpaceBetween,
            Alignment.CenterVertically,
        ) {
            SettingName(name, colors)
            Row(Modifier.selectableGroup()) { choices() }
        }
    } else {
        Column(Modifier.padding(top = 20.dp)) {
            SettingName(name, colors, Modifier.padding(horizontal = Edge))
            Column(Modifier.selectableGroup().padding(start = Edge - PillPadding)) { choices() }
        }
    }
}

@Composable
private fun fitsBeside(width: Dp, name: String, labels: List<String>): Boolean {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val nameStyle = nameStyle
    val choiceStyle = choiceStyle
    return remember(width, name, labels, density, nameStyle, choiceStyle) {
        fun widthOf(text: String, style: TextStyle) =
            with(density) { textMeasurer.measure(text, style, softWrap = false).size.width.toDp() }

        var needed = Edge + widthOf(name, nameStyle) + BetweenNameAndChoices + Edge - PillPadding
        labels.forEach { needed += widthOf(it, choiceStyle) + PillPadding * 2 }
        needed <= width
    }
}

@Composable
private fun SettingName(name: String, colors: TwilightColors, modifier: Modifier = Modifier) =
    BasicText(name, modifier, style = nameStyle, color = { colors.text })

@Composable
private fun Choice(label: String, isChosen: Boolean, colors: TwilightColors, onClick: () -> Unit) = Box(
    modifier = Modifier
        .focusOutline({ colors.text }, corner = 100.dp)
        .clip(CircleShape)
        .selectable(isChosen, role = Role.RadioButton, onClick = onClick)
        .heightIn(min = 48.dp)
        .padding(vertical = 4.dp),
    contentAlignment = Alignment.Center,
) {
    BasicText(
        text = label,
        modifier = Modifier
            .clip(CircleShape)
            .drawBehind { if (isChosen) drawRect(colors.button) }
            .padding(horizontal = PillPadding, vertical = 6.dp),
        style = choiceStyle,
        color = {
            if (isChosen) colors.buttonLabel
            else colors.text.copy(alpha = Faded.NotChosen.opacity(colors.text, colors.background))
        },
        softWrap = false,
    )
}

/** Tapping anywhere on it flips the switch. */
@Composable
internal fun SettingSwitch(name: String, isOn: Boolean, colors: TwilightColors, onChange: (Boolean) -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .focusOutline({ colors.text }, inset = 4.dp)
        .toggleable(isOn, role = Role.Switch, onValueChange = onChange)
        // With large text it's under a list of choices, and needs room above it not to look like one more.
        .heightIn(min = maxOf(RowHeight, with(LocalDensity.current) { nameStyle.fontSize.toDp() } * 2.3f))
        .padding(horizontal = Edge, vertical = 10.dp),
    horizontalArrangement = Arrangement.spacedBy(16.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    SettingName(name, colors, Modifier.weight(1f))
    Switch(
        checked = isOn,
        onCheckedChange = null,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.buttonLabel,
            checkedTrackColor = colors.button,
            checkedBorderColor = colors.button,
            uncheckedThumbColor = colors.text,
            uncheckedTrackColor = Color.Transparent,
            uncheckedBorderColor = colors.text,
        ),
    )
}
