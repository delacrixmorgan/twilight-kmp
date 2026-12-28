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
import twilight.composeapp.generated.resources.lato_bold
import twilight.composeapp.generated.resources.lato_regular
import twilight.composeapp.generated.resources.league_spartan_semibold
import kotlin.time.Duration.Companion.seconds

private val FontTimeout = 5.seconds

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    loadTimeZones()
    val form = initKoin().koin.get<LocationFormRepository>()

    ComposeViewport(document.body!!) {
        if (fontsReady()) {
            App(onNavHostReady = { it.bindToBrowserHistory(form) })
            // The loading screen is plain HTML in index.html, so it shows while this code downloads.
            LaunchedEffect(Unit) { document.getElementById("loading")?.remove() }
        }
    }
}

/** Waits for the fonts so the text doesn't change its look, but not forever if they fail to load. */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun fontsReady(): Boolean {
    val title by preloadFont(Res.font.league_spartan_semibold, FontWeight.SemiBold)
    val body by preloadFont(Res.font.lato_regular, FontWeight.Normal)
    val bodyBold by preloadFont(Res.font.lato_bold, FontWeight.Bold)
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(FontTimeout)
        timedOut = true
    }
    return timedOut || (title != null && body != null && bodyBold != null)
}
