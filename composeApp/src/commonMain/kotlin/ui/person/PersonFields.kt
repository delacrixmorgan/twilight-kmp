package ui.person

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import data.kairos.City
import ui.component.Edge
import ui.component.TouchTarget
import ui.component.UnderlinedText
import ui.component.fieldLabelStyle
import ui.component.fieldLine
import ui.component.focusOutline
import ui.keepAboveKeyboard
import ui.theme.Faded
import ui.theme.TwilightColors
import ui.theme.opacity
import ui.theme.twilightTextStyle

private const val CHANGE = "Change"

/** With less than this between them, the city and "Change" would read as one. */
private val BesideCity = 40.dp

private val valueStyle: TextStyle
    @Composable get() = twilightTextStyle(26, letterSpacing = -0.02)

/** A label, and under it something to type on a line. Tapping the label works too. */
@Composable
internal fun LabelledField(
    label: String,
    hint: String,
    text: String,
    colors: TwilightColors,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    takesFocus: Boolean = false,
    onFocusChange: (Boolean) -> Unit = {},
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    // Kept here as well, because what's on screen can't wait for the view model.
    var value by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    if (takesFocus) LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    val style = valueStyle

    BasicTextField(
        value = value,
        onValueChange = {
            val isNewText = it.text != value.text
            value = it
            if (isNewText) onTextChange(it.text)
        },
        modifier = modifier
            .fillMaxWidth()
            .keepAboveKeyboard(isFocused)
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (it.isFocused != isFocused) onFocusChange(it.isFocused)
                isFocused = it.isFocused
            },
        textStyle = style.copy(color = colors.text),
        keyboardOptions = keyboardOptions,
        singleLine = true,
        cursorBrush = SolidColor(colors.text),
        decorationBox = { textField ->
            Column {
                BasicText(label, style = fieldLabelStyle, color = { colors.text })
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fieldLine(colors, isTyping = isFocused)
                        .heightIn(min = TouchTarget)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.text.isEmpty()) {
                        val alpha = Faded.Hint.opacity(colors.text, colors.background)
                        BasicText(
                            text = hint,
                            style = style,
                            color = { colors.text.copy(alpha = alpha) },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    textField()
                }
            }
        },
    )
}

/** The city that was chosen. All of it can be tapped to choose another one. */
@Composable
internal fun PickedCity(city: City, time: String, colors: TwilightColors, onChange: () -> Unit) =
    BoxWithConstraints(Modifier.padding(top = 20.dp)) {
        val cityStyle = valueStyle
        val changeStyle = twilightTextStyle(17, FontWeight.Medium)
        val isChangeBeside = isChangeBeside(city.name, maxWidth - Edge * 2, cityStyle, changeStyle)
        Column(
            Modifier
                .fillMaxWidth()
                .focusOutline({ colors.text }, inset = 4.dp)
                .clickable(role = Role.Button, onClick = onChange)
                .padding(start = Edge, top = 10.dp, end = Edge)
        ) {
            BasicText("City, $time there now", style = fieldLabelStyle, color = { colors.text })
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fieldLine(colors, isTyping = false)
                    .heightIn(min = TouchTarget)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(BesideCity),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicText(city.name, Modifier.weight(1f), style = cityStyle, color = { colors.text })
                if (isChangeBeside) UnderlinedText(CHANGE, changeStyle, { colors })
            }
            if (!isChangeBeside) {
                Box(Modifier.padding(top = 6.dp).heightIn(min = 52.dp), contentAlignment = Alignment.CenterStart) {
                    UnderlinedText(CHANGE, changeStyle, { colors })
                }
            }
            Spacer(Modifier.height(if (isChangeBeside) 30.dp else 18.dp))
        }
    }

@Composable
private fun isChangeBeside(city: String, width: Dp, cityStyle: TextStyle, changeStyle: TextStyle): Boolean {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    return remember(city, width, cityStyle, changeStyle, density) {
        fun widthOf(text: String, style: TextStyle) =
            with(density) { textMeasurer.measure(text, style, softWrap = false).size.width.toDp() }
        widthOf(city, cityStyle) + BesideCity + widthOf(CHANGE, changeStyle) <= width
    }
}

@Composable
internal fun CityRow(city: City, time: String, colors: TwilightColors, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .focusOutline({ colors.text }, inset = 4.dp)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = 60.dp)
        .padding(horizontal = Edge, vertical = 6.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val countryAlpha = Faded.Country.opacity(colors.text, colors.background)
    Column(Modifier.weight(1f)) {
        BasicText(city.name, style = twilightTextStyle(17, FontWeight.Medium), color = { colors.text })
        BasicText(
            text = city.country,
            style = twilightTextStyle(14, FontWeight.Medium),
            color = { colors.text.copy(alpha = countryAlpha) },
        )
    }
    BasicText(time, style = valueStyle, color = { colors.text }, softWrap = false)
}
