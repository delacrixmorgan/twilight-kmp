package ui

import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable

/** Material reads this from `WindowInfoTracker`. */
@Composable
actual fun windowPosture(): WindowPosture {
    val posture = currentWindowAdaptiveInfoV2().windowPosture
    return WindowPosture(
        isTabletop = posture.isTabletop,
        hinges = posture.hingeList.map { HingeRect(it.bounds, it.isVertical, it.isSeparating) },
    )
}
