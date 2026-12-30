package ui.person

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.window.Dialog
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import data.kairos.City
import twilight.composeapp.generated.resources.Res
import twilight.composeapp.generated.resources.ic_back
import ui.ClearFocusOnKeyboardHidden
import ui.component.AwakeHoursLabels
import ui.component.AwakeHoursPicker
import ui.component.Edge
import ui.component.FilledButton
import ui.component.IconAction
import ui.component.TouchTarget
import ui.component.TypedAwakeHours
import ui.component.UnderlinedText
import ui.component.fadeOutAbove
import ui.component.fadeOutBelow
import ui.theme.LocalTwilightColors
import ui.theme.TwilightColors
import ui.theme.twilightTextStyle

private val TheirHours = AwakeHoursLabels("Usually awake", wakesUp = "Wakes up", goesToSleep = "Goes to sleep")

/** Where the city is in the list, after the title and the name. */
private const val CITY_INDEX = 2

/** With less than this left above the keyboard, what you're typing needs the room more than the button. */
private val RoomForButton = 400.dp

/** Brings what's being typed in all the way out of the fades at the top and the bottom. */
@OptIn(ExperimentalFoundationApi::class)
private fun clearOfFades(density: Density) = object : BringIntoViewSpec {
    private val above = with(density) { 16.dp.toPx() }
    private val below = with(density) { 44.dp.toPx() }

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val hiddenAbove = offset - above
        val hiddenBelow = offset + size + below - containerSize
        return when {
            hiddenAbove < 0 -> hiddenAbove
            // The start matters more when there's no room for all of it.
            hiddenBelow > 0 -> minOf(hiddenBelow, hiddenAbove)
            else -> 0f
        }
    }
}

/** Adds someone, or edits them. */
@Composable
fun PersonScreen(
    state: PersonUiState,
    onAction: (PersonAction) -> Unit,
    onBack: () -> Unit,
    onDone: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val currentOnDone by rememberUpdatedState(onDone)
    LaunchedEffect(state.isDone) {
        if (state.isDone) {
            focusManager.clearFocus()
            currentOnDone()
        }
    }
    if (!state.isLoaded) return

    val colors = LocalTwilightColors.current
    val typedHours = remember { TypedAwakeHours() }

    /** A time that's still being typed counts too. Gives whether it was another one. */
    fun finishTyping(): Boolean {
        val hours = typedHours.finish(state.awakeHours)
        if (hours == state.awakeHours) return false
        onAction(PersonAction.OnHoursChanged(hours))
        return true
    }

    var isAskingToDiscard by rememberSaveable { mutableStateOf(false) }
    fun goBack() {
        val isTimeChanged = finishTyping()
        when {
            state.canKeepCity -> onAction(PersonAction.OnKeepCity)
            state.isChanged || isTimeChanged -> isAskingToDiscard = true
            else -> onBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = state.canKeepCity || state.isChanged,
        onBackCompleted = ::goBack,
    )

    val density = LocalDensity.current
    val keyboardHeight = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val isKeyboardShown = keyboardHeight > 0.dp
    ClearFocusOnKeyboardHidden()

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(focusManager) { detectTapGestures { focusManager.clearFocus() } }
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
            )
    ) {
        val showsButton = state.canSave && (!isKeyboardShown || maxHeight - keyboardHeight >= RoomForButton)
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.heightIn(min = 56.dp).padding(start = 18.dp)) {
                IconAction(Res.drawable.ic_back, "Back", { colors }, ::goBack)
            }
            Form(
                state = state,
                colors = colors,
                typedHours = typedHours,
                bottomPadding = if (showsButton) 8.dp else bottomEdge(24.dp),
                onAction = onAction,
                modifier = Modifier.weight(1f),
            )
            if (showsButton) {
                val labelStyle = twilightTextStyle(17, FontWeight.SemiBold)
                FilledButton(
                    text = state.saveLabel,
                    style = labelStyle,
                    height = with(density) { (labelStyle.fontSize * 1.2).toDp() + 23.dp }.coerceAtLeast(56.dp),
                    padding = 24.dp,
                    colors = { colors },
                    onClick = {
                        finishTyping()
                        onAction(PersonAction.OnSave)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = Edge,
                            top = 16.dp,
                            end = Edge,
                            bottom = maxOf(bottomEdge(28.dp), if (isKeyboardShown) keyboardHeight + 12.dp else 0.dp),
                        ),
                )
            } else {
                Spacer(Modifier.height(keyboardHeight))
            }
        }
    }

    if (isAskingToDiscard) {
        DiscardDialog(
            colors = colors,
            onDiscard = {
                isAskingToDiscard = false
                onBack()
            },
            onKeepEditing = { isAskingToDiscard = false },
        )
    }
}

/** [wanted], or more if that's too close to the system's navigation bar. */
@Composable
private fun bottomEdge(wanted: Dp): Dp =
    (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp).coerceAtLeast(wanted)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Form(
    state: PersonUiState,
    colors: TwilightColors,
    typedHours: TypedAwakeHours,
    bottomPadding: Dp,
    onAction: (PersonAction) -> Unit,
    modifier: Modifier,
) = BoxWithConstraints(modifier.fillMaxWidth()) {
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val isKeyboardShown = WindowInsets.ime.getBottom(density) > 0
    var isTypingCity by remember { mutableStateOf(false) }
    val isSearching = state.city == null && isTypingCity && isKeyboardShown
    // The keyboard leaves room for only a few cities under the field, unless the field goes to the top.
    LaunchedEffect(isSearching) { if (isSearching) listState.animateScrollToItem(CITY_INDEX) }

    val nameStyle = twilightTextStyle(34, letterSpacing = -0.03)
    CompositionLocalProvider(LocalBringIntoViewSpec provides remember(density) { clearOfFades(density) }) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .fadeOutAbove { listState.canScrollBackward }
                .fadeOutBelow { listState.canScrollForward },
            state = listState,
            contentPadding = PaddingValues(bottom = bottomPadding),
        ) {
            item(key = "title") {
                Box(Modifier.heightIn(min = 48.dp).padding(horizontal = Edge)) {
                    BasicText(state.title, Modifier.semantics { heading() }, style = nameStyle, color = { colors.text })
                }
            }
            item(key = "name") {
                LabelledField(
                    label = "Name, optional",
                    hint = "Mum, Theo or Aya",
                    text = state.name,
                    colors = colors,
                    onTextChange = { onAction(PersonAction.OnNameChanged(it)) },
                    modifier = Modifier.padding(start = Edge, top = 20.dp, end = Edge),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        autoCorrectEnabled = false,
                        imeAction = ImeAction.Done,
                    ),
                )
            }
            if (state.city == null) {
                item(key = "search") {
                    LabelledField(
                        label = "City",
                        hint = "City, country or UTC+8",
                        text = state.query,
                        colors = colors,
                        onTextChange = { onAction(PersonAction.OnQueryChanged(it)) },
                        modifier = Modifier.padding(start = Edge, top = 30.dp, end = Edge, bottom = 12.dp),
                        // After "Change" you're about to type. When adding, you may want to start with the name.
                        takesFocus = state.canKeepCity,
                        onFocusChange = { isTypingCity = it },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            autoCorrectEnabled = false,
                            imeAction = ImeAction.Done,
                        ),
                    )
                }
                cities(state, colors, onPick = { onAction(PersonAction.OnCityPicked(it)) })
                if (isSearching) {
                    // Otherwise the field would jump down again with every shorter list.
                    item(key = "room") {
                        Spacer(Modifier.height((this@BoxWithConstraints.maxHeight - state.cities.size * 60.dp).coerceAtLeast(0.dp)))
                    }
                }
            } else {
                item(key = "city") {
                    PickedCity(
                        city = state.city,
                        time = state.city.timeAt(state.now, state.is24Hour).toString(),
                        colors = colors,
                        onChange = { onAction(PersonAction.OnChangeCity) },
                    )
                }
                item(key = "hours") {
                    AwakeHoursPicker(
                        hours = state.awakeHours,
                        typed = typedHours,
                        is24Hour = state.is24Hour,
                        labels = TheirHours,
                        colors = colors,
                        onChange = { onAction(PersonAction.OnHoursChanged(it)) },
                    )
                }
                state.removeLabel?.let { label ->
                    item(key = "remove") { Remove(label, colors, onClick = { onAction(PersonAction.OnRemove) }) }
                }
            }
        }
    }
}

private fun LazyListScope.cities(state: PersonUiState, colors: TwilightColors, onPick: (City) -> Unit) {
    if (state.hasNoMatch) {
        item(key = "no match") {
            BasicText(
                text = "No match. Try the nearest big city, or an offset such as UTC+8.",
                modifier = Modifier
                    .padding(start = Edge, top = 12.dp, end = Edge)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                style = twilightTextStyle(17, FontWeight.Medium),
                color = { colors.text },
            )
        }
    }
    items(state.cities, key = { "${it.zoneId} ${it.country} ${it.name}" }) { city ->
        CityRow(city, city.timeAt(state.now, state.is24Hour).toString(), colors, onClick = { onPick(city) })
    }
}

@Composable
private fun Remove(label: String, colors: TwilightColors, onClick: () -> Unit) = Box(
    modifier = Modifier
        .padding(top = 50.dp)
        .clickable(role = Role.Button, onClick = onClick)
        .heightIn(min = TouchTarget)
        .padding(horizontal = Edge),
    contentAlignment = Alignment.CenterStart,
) {
    UnderlinedText(label, twilightTextStyle(17, FontWeight.Medium), { colors })
}

@Composable
private fun DiscardDialog(colors: TwilightColors, onDiscard: () -> Unit, onKeepEditing: () -> Unit) =
    Dialog(onDismissRequest = onKeepEditing) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .widthIn(max = 400.dp)
                .background(colors.background, shape)
                .border(1.dp, colors.text.copy(alpha = 0.7f), shape)
                .padding(Edge)
        ) {
            BasicText(
                text = "Discard changes?",
                modifier = Modifier.padding(bottom = 28.dp).semantics { heading() },
                style = twilightTextStyle(26, letterSpacing = -0.02),
                color = { colors.text },
            )
            val style = twilightTextStyle(17, FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.clickable(role = Role.Button, onClick = onDiscard).heightIn(min = TouchTarget),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    UnderlinedText("Discard", twilightTextStyle(17, FontWeight.Medium), { colors })
                }
                FilledButton("Keep editing", style, TouchTarget, 20.dp, { colors }, onKeepEditing)
            }
        }
    }
