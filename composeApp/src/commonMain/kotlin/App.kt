import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import data.daylight.AppPresence
import data.preferences.DeviceClock
import data.preferences.PreferencesRepository
import data.preferences.model.ThemePreference
import nav.BackStack
import org.koin.compose.koinInject
import ui.theme.AppTheme
import ui.theme.isDark
import ui.theme.rememberTwilightColors

/** @param onDarkBarIconsChange whether the system bars need dark icons to stand out, as they sit on our background */
@Composable
fun App(
    onDarkBarIconsChange: (Boolean) -> Unit = {},
    onBackStackReady: suspend (BackStack) -> Unit = {},
) {
    val deviceClock = koinInject<DeviceClock>()
    LifecycleResumeEffect(deviceClock) {
        deviceClock.refresh()
        onPauseOrDispose {}
    }
    val presence = koinInject<AppPresence>()
    LifecycleStartEffect(presence) {
        presence.onShown()
        onStopOrDispose { presence.onHidden() }
    }
    val isDark = rememberThemePreference().isDark()
    AppTheme(rememberTwilightColors(isDark)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            TwilightApp(isDark, onDarkBarIconsChange, onBackStackReady)
        }
    }
}

@Composable
internal fun rememberThemePreference(): ThemePreference {
    val preferences = koinInject<PreferencesRepository>()
    val theme by remember(preferences) { preferences.getTheme() }
        .collectAsStateWithLifecycle(ThemePreference.Default)
    return theme
}
