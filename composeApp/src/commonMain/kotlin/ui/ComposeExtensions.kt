package ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager

/**
 * Clears the focus when the on-screen keyboard goes away. It has to react to the change rather than
 * to the keyboard being hidden, as with a physical keyboard (desktop browsers) it never shows.
 */
@Composable
fun ClearFocusOnKeyboardHidden() {
    val focusManager = LocalFocusManager.current
    val isKeyboardShown = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    var wasKeyboardShown by remember { mutableStateOf(false) }

    LaunchedEffect(isKeyboardShown) {
        if (wasKeyboardShown && !isKeyboardShown) focusManager.clearFocus()
        wasKeyboardShown = isKeyboardShown
    }
}

/**
 * Scrolls what's being typed in back into view while the keyboard comes up. Lists only do that by
 * themselves for a field that was well clear of the bottom before.
 */
@Composable
fun Modifier.keepAboveKeyboard(isTyping: Boolean): Modifier {
    val requester = remember { BringIntoViewRequester() }
    val keyboardHeight = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(isTyping, keyboardHeight) {
        if (!isTyping || keyboardHeight == 0) return@LaunchedEffect
        withFrameNanos {} // The list has to have its new height first.
        requester.bringIntoView()
    }
    return bringIntoViewRequester(requester)
}
