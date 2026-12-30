import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.ThemePreference
import org.koin.compose.koinInject
import ui.theme.AppTheme
import ui.theme.rememberTwilightColors

/** @param onDarkBarIconsChange whether the system bars need dark icons to stand out, as they sit on our background */
@Composable
fun App(
    onDarkBarIconsChange: (Boolean) -> Unit = {},
    onNavHostReady: suspend (NavHostController) -> Unit = {},
) {
    val deviceClock = koinInject<DeviceClock>()
    LifecycleResumeEffect(deviceClock) {
        deviceClock.refresh()
        onPauseOrDispose {}
    }
    val colors = rememberTwilightColors(rememberThemePreference())
    val currentOnDarkBarIconsChange by rememberUpdatedState(onDarkBarIconsChange)
    LaunchedEffect(colors.hasDarkText) { currentOnDarkBarIconsChange(colors.hasDarkText) }
    AppTheme(colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            TwilightApp(onNavHostReady)
        }
    }
}

@Composable
private fun rememberThemePreference(): ThemePreference {
    val preferences = koinInject<PreferencesRepository>()
    val theme by remember(preferences) { preferences.getTheme() }
        .collectAsStateWithLifecycle(ThemePreference.Default)
    return theme
}
