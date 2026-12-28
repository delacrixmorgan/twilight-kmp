package ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
