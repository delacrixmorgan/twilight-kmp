package ui.component

import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import data.daylight.HalfOfDay
import data.daylight.TimeText
import ui.ClearFocusOnKeyboardHidden

/**
 * A time while another one is typed over it. It's done when you press Done or leave the field, see
 * [TypedTimeField].
 */
@Stable
internal class TypedTime {
    var field by mutableStateOf<TextFieldState?>(null)
        private set
    var half by mutableStateOf<HalfOfDay?>(null)
        private set
    private var before = TimeText("", null)

    val isTyping get() = field != null

    fun start(time: TimeText) {
        before = time
        half = time.half
        field = TextFieldState(time.digits, initialSelection = TextRange(0, time.digits.length))
    }

    fun switchHalf() {
        half = half?.other
    }

    /** What was typed, which may not be a time. Null if it was left as it was, or nothing was being typed. */
    fun finish(): TimeText? {
        val typed = TimeText(field?.text?.toString() ?: return null, half)
        discard()
        return typed.takeIf { it != before }
    }

    fun discard() {
        field = null
    }
}

/**
 * Takes the place of a time while it's being typed.
 *
 * @param onLeave after Done, a tap somewhere else or closing the keyboard: time to [TypedTime.finish]
 */
@Composable
internal fun TypedTimeField(
    field: TextFieldState,
    description: String,
    style: TextStyle,
    color: Color,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    var wasFocused by remember { mutableStateOf(false) }
    ClearFocusOnKeyboardHidden()
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    BasicTextField(
        state = field,
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged {
                if (wasFocused && !it.isFocused) onLeave()
                wasFocused = it.isFocused
            }
            .semantics { contentDescription = description },
        textStyle = style.copy(color = color),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        // Leaving the field is what finishes it.
        onKeyboardAction = { focusManager.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(color),
    )
}
