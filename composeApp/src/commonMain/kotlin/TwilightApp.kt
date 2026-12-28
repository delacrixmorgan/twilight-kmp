import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import nav.TwilightNavHost

@Composable
fun TwilightApp(onNavHostReady: suspend (NavHostController) -> Unit = {}) {
    TwilightNavHost(onNavHostReady = onNavHostReady)
}
