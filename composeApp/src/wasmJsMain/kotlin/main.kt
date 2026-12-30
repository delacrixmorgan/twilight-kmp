import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.ComposeViewport
import data.locationform.LocationFormRepository
import di.initKoin
import kotlinx.browser.document
import kotlinx.coroutines.delay
import nav.bindToBrowserHistory
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.preloadFont
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.red_hat_display_medium
import twilight.composeapp.generated.resources.red_hat_display_regular
import twilight.composeapp.generated.resources.red_hat_display_semibold
import kotlin.time.Duration.Companion.seconds

private val FontTimeout = 5.seconds

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    loadTimeZones()
    val form = initKoin().koin.get<LocationFormRepository>()

    ComposeViewport(document.body!!) {
        if (fontsReady()) {
            App(onBackStackReady = { it.bindToBrowserHistory(form) })
            // The loading screen is plain HTML in index.html, so it shows while this code downloads.
            LaunchedEffect(Unit) { document.getElementById("loading")?.remove() }
        }
    }
}

/** Waits for the fonts so the text doesn't change its look, but not forever if they fail to load. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun fontsReady(): Boolean {
    val regular by preloadFont(Res.font.red_hat_display_regular, FontWeight.Normal)
    val medium by preloadFont(Res.font.red_hat_display_medium, FontWeight.Medium)
    val semiBold by preloadFont(Res.font.red_hat_display_semibold, FontWeight.SemiBold)
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(FontTimeout)
        timedOut = true
    }
    return timedOut || (regular != null && medium != null && semiBold != null)
}
