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
import ui.dashboard.settings.SettingsScreen
import ui.dashboard.settings.SettingsViewModel
import ui.dashboard.settings.appinfo.AppInfoScreen
import ui.dashboard.settings.appinfo.AppInfoViewModel
import ui.dashboard.today.TodayScreen
import ui.dashboard.today.TodayViewModel
import ui.form.name.SetupNameScreen
import ui.form.name.SetupNameViewModel
import ui.form.summary.SummaryScreen
import ui.form.summary.SummaryViewModel
import ui.form.zone.SelectZoneScreen
import ui.form.zone.SelectZoneViewModel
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
                    onOpenForm = { backStack.open(Routes.FormSelectZone) },
                    onDarkTextChange = { todayHasDarkText = it },
                )
            }
            settingsEntries(backStack)
            formEntries(backStack)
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

private fun EntryProviderScope<Routes>.formEntries(backStack: BackStack) {
    entry<Routes.FormSelectZone> {
        val viewModel = koinViewModel<SelectZoneViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SelectZoneScreen(
            state = state,
            onAction = viewModel::onAction,
            onSaved = { backStack.open(Routes.FormSetupName) },
            onBack = backStack::goBack,
        )
    }
    entry<Routes.FormSetupName> {
        val viewModel = koinViewModel<SetupNameViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SetupNameScreen(
            state = state,
            onAction = viewModel::onAction,
            onSaved = { backStack.open(Routes.FormSummary) },
            onBack = backStack::goBack,
        )
    }
    entry<Routes.FormSummary> {
        val viewModel = koinViewModel<SummaryViewModel>()
        val state by viewModel.state.collectAsStateWithLifecycle()
        SummaryScreen(
            state = state,
            onAction = viewModel::onAction,
            onSaved = backStack::goBackToToday,
            onBack = backStack::goBack,
        )
    }
}
