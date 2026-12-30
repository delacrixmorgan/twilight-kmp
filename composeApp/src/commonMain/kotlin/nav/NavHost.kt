package nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import ui.dashboard.settings.SettingsScreen
import ui.dashboard.settings.SettingsViewModel
import ui.dashboard.settings.appinfo.AppInfoScreen
import ui.dashboard.settings.appinfo.AppInfoViewModel
import ui.dashboard.today.TodayScreen
import ui.dashboard.today.TodayViewModel
import ui.person.PersonScreen
import ui.person.PersonViewModel
import ui.theme.LocalTwilightColors

/**
 * @param onDarkBarIconsChange whether the system bars need dark icons on the screen that's showing.
 * Today has colours of its own, for the time you've moved to.
 */
@Composable
fun TwilightNavHost(
    isDark: Boolean,
    onDarkBarIconsChange: (Boolean) -> Unit,
    backStack: BackStack = rememberBackStack(),
    onBackStackReady: suspend (BackStack) -> Unit = {},
) {
    val isTodayShowing = backStack.last() == Routes.Today
    var todayHasDarkText by remember { mutableStateOf<Boolean?>(null) }
    val hasDarkText = todayHasDarkText?.takeIf { isTodayShowing } ?: LocalTwilightColors.current.hasDarkText
    val currentOnDarkBarIconsChange by rememberUpdatedState(onDarkBarIconsChange)
    LaunchedEffect(hasDarkText) { currentOnDarkBarIconsChange(hasDarkText) }

    NavDisplay(
        backStack = backStack,
        onBack = backStack::goBack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Routes.Today> {
                val viewModel = koinViewModel<TodayViewModel>()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                TodayScreen(
                    state = state,
                    isDark = isDark,
                    onAction = viewModel::onAction,
                    onOpenSettings = { backStack.open(Routes.Settings) },
                    onOpenPerson = { backStack.open(Routes.Person(it)) },
                    onDarkTextChange = { todayHasDarkText = it },
                )
            }
            settingsEntries(backStack)
            entry<Routes.Person> { route ->
                val viewModel = koinViewModel<PersonViewModel> { parametersOf(route.id) }
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                PersonScreen(
                    state = state,
                    onAction = viewModel::onAction,
                    onBack = backStack::goBack,
                    onDone = backStack::goBackToToday,
                )
            }
        },
    )
    LaunchedEffect(backStack) { onBackStackReady(backStack) }
}

private fun EntryProviderScope<Routes>.settingsEntries(backStack: BackStack) {
    entry<Routes.Settings> {
        val viewModel = koinViewModel<SettingsViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SettingsScreen(
            effects = viewModel.effects,
            state = state,
            onAction = viewModel::onAction,
            onOpenAppInfo = { backStack.open(Routes.AppInfo) },
            onBack = backStack::goBack,
        )
    }
    entry<Routes.AppInfo> {
        val viewModel = koinViewModel<AppInfoViewModel>()
        AppInfoScreen(effects = viewModel.effects, onAction = viewModel::onAction, onBack = backStack::goBack)
    }
}
