import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import data.preferences.PreferencesRepository
import data.preferences.model.ThemePreference
import org.koin.compose.koinInject
import ui.theme.AppTheme

@Composable
fun App(
    theme: ThemePreference = rememberThemePreference(),
    onNavHostReady: suspend (NavHostController) -> Unit = {},
) {
    AppTheme(theme) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            TwilightApp(onNavHostReady)
        }
    }
}

@Composable
fun rememberThemePreference(): ThemePreference {
    val preferences = koinInject<PreferencesRepository>()
    val theme by remember(preferences) { preferences.getTheme() }
        .collectAsStateWithLifecycle(ThemePreference.Default)
    return theme
}
