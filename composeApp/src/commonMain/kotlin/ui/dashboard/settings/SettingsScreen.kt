package ui.dashboard.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.composables.core.SheetDetent.Companion.FullyExpanded
import com.composables.core.SheetDetent.Companion.Hidden
import com.composables.core.rememberModalBottomSheetState
import data.preferences.model.DateFormatPreference
import data.preferences.model.LocationFormatPreference
import data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import nav.NavEffect
import nav.NavEffectHandler
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.app_name
import twilight.composeapp.generated.resources.ic_logo_foreground
import ui.component.ListView
import ui.component.RadioGroupBottomSheet
import ui.component.RadioRowData
import ui.component.navigationIcon.NavigationBackIcon
import ui.theme.AppTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    lifecycleOwner: LifecycleOwner = LocalLifecycleOwner.current,
    effects: Flow<NavEffect>,
    state: SettingsUiState,
    onAction: (SettingsAction) -> Unit,
    onOpenAppInfo: () -> Unit,
    onBack: () -> Unit,
) {
    NavEffectHandler(effects)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", style = AppTypography.headlineMedium) },
                navigationIcon = { NavigationBackIcon(onClick = onBack) },
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    ListView(
                        data = listOf(
                            { Theme { onAction(SettingsAction.ToggleThemeVisibility(show = true)) } },
                            { DateFormat { onAction(SettingsAction.ToggleDateFormatVisibility(show = true)) } },
                            { LocationFormat { onAction(SettingsAction.ToggleLocationFormatVisibility(show = true)) } },
                        ),
                        divider = { HorizontalDivider() }
                    )
                }
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    ListView(
                        data = listOf(
                            { AppInfo(onOpenAppInfo) },
                            { PrivacyPolicy { onAction(SettingsAction.OpenPrivacyPolicy) } },
                            { SendFeedback { onAction(SettingsAction.OpenSendFeedback) } },
                            { RateUs { onAction(SettingsAction.OpenRateUs) } },
                        ),
                        divider = { HorizontalDivider() }
                    )
                }
                Spacer(Modifier.height(32.dp))

                Image(painter = painterResource(Res.drawable.ic_logo_foreground), "Twilight Logo")

                Spacer(Modifier.height(8.dp))

                Text(
                    stringResource(Res.string.app_name) + " " + state.version,
                    style = MaterialTheme.typography.labelLarge
                )

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    val themeBottomSheetState = rememberModalBottomSheetState(initialDetent = Hidden)
    RadioGroupBottomSheet(
        sheetState = themeBottomSheetState,
        title = "Theme",
        selectedIndex = state.theme.ordinal,
        items = ThemePreference.entries.map { RadioRowData(id = it.name, label = it.label) },
        onSelected = { selectedItem ->
            onAction(SettingsAction.OnThemeSelected(ThemePreference.entries.first { it.name == selectedItem.id }))
        },
        onDismissed = { onAction(SettingsAction.ToggleThemeVisibility(show = false)) }
    )

    val dateFormatBottomSheetState = rememberModalBottomSheetState(initialDetent = Hidden)
    RadioGroupBottomSheet(
        sheetState = dateFormatBottomSheetState,
        title = "Date Format",
        selectedIndex = state.dateFormat.ordinal,
        items = DateFormatPreference.entries.map { RadioRowData(id = it.name, label = it.label, description = it.description(state.deviceIs24Hour)) },
        onSelected = { selectedItem ->
            onAction(SettingsAction.OnDateFormatSelected(DateFormatPreference.entries.first { it.name == selectedItem.id }))
        },
        onDismissed = { onAction(SettingsAction.ToggleDateFormatVisibility(show = false)) }
    )

    val locationFormatBottomSheetState = rememberModalBottomSheetState(initialDetent = Hidden)
    RadioGroupBottomSheet(
        sheetState = locationFormatBottomSheetState,
        title = "Location Format",
        selectedIndex = state.locationFormat.ordinal,
        items = LocationFormatPreference.entries.map { RadioRowData(id = it.name, label = it.label, description = it.description) },
        onSelected = { selectedItem ->
            onAction(SettingsAction.OnLocationFormatSelected(LocationFormatPreference.entries.first { it.name == selectedItem.id }))
        },
        onDismissed = { onAction(SettingsAction.ToggleLocationFormatVisibility(show = false)) }
    )

    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(state = Lifecycle.State.STARTED) {
            themeBottomSheetState.targetDetent = if (state.showTheme) FullyExpanded else Hidden
            dateFormatBottomSheetState.targetDetent = if (state.showDateFormat) FullyExpanded else Hidden
            locationFormatBottomSheetState.targetDetent = if (state.showLocationFormat) FullyExpanded else Hidden
        }
    }
}