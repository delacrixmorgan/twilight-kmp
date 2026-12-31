@file:OptIn(ExperimentalWasmJsInterop::class)

package ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale

internal actual val browserMotionScale: MotionDurationScale? = BrowserMotionScale

private object BrowserMotionScale : MotionDurationScale {
    private var isReduced by mutableStateOf(false)
    override val scaleFactor get() = if (isReduced) 0f else 1f

    init {
        onReducedMotion { isReduced = it }
    }
}

/** Calls [onChange] right away, and again when someone changes it. */
private fun onReducedMotion(onChange: (Boolean) -> Unit): Unit = js(
    """{
        const query = window.matchMedia('(prefers-reduced-motion: reduce)');
        onChange(query.matches);
        query.addEventListener('change', () => onChange(query.matches));
    }"""
)
