package ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import data.daylight.currentMinutes
import data.preferences.model.ThemePreference
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

val LocalTwilightColors = compositionLocalOf<TwilightColors> { error("Wrap this in AppTheme") }

@Composable
fun ThemePreference.isDark(): Boolean = when (this) {
    ThemePreference.System -> isSystemInDarkTheme()
    ThemePreference.Light -> false
    ThemePreference.Dark -> true
}

/** The colours for the time it is now, on your own day. */
@Composable
fun rememberTwilightColors(isDark: Boolean = ThemePreference.Default.isDark()): TwilightColors {
    val now by remember { currentMinutes() }.collectAsStateWithLifecycle(remember { Clock.System.now() })
    val time = now.toLocalDateTime(TimeZone.currentSystemDefault()).time
    val minuteOfDay = time.hour * 60 + time.minute
    return remember(minuteOfDay, isDark) {
        if (isDark) darkColors(minuteOfDay) else lightColors(marigold(minuteOfDay))
    }
}

@Composable
fun AppTheme(
    colors: TwilightColors = rememberTwilightColors(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalTwilightColors provides colors) {
        MaterialTheme(
            colorScheme = remember(colors) { colors.toColorScheme() },
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}

/**
 * Fills in Material's colours for the screens and components that still use them. Everything is flat
 * on the background, apart from dialogs and text fields, which need an edge to be seen.
 */
internal fun TwilightColors.toColorScheme(): ColorScheme {
    // Away from the text colour, so text is never harder to read on it. Near-black has no room for
    // that, and contrast to spare.
    val isDarkTheme = accent != text
    val raised = when {
        isDarkTheme -> mixChannels(background, text, 0.08f)
        hasDarkText -> mixChannels(background, Color.White, 0.25f)
        else -> mixChannels(background, Color.Black, 0.25f)
    }
    val faded = mixChannels(background, text, Faded.NotChosen.opacity(text, background))
    val line = mixChannels(background, text, 0.7f)

    return lightColorScheme(
        primary = button,
        onPrimary = buttonLabel,
        primaryContainer = button,
        onPrimaryContainer = buttonLabel,
        inversePrimary = background,
        secondary = button,
        onSecondary = buttonLabel,
        secondaryContainer = button,
        onSecondaryContainer = buttonLabel,
        tertiary = button,
        onTertiary = buttonLabel,
        tertiaryContainer = button,
        onTertiaryContainer = buttonLabel,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = raised,
        onSurfaceVariant = faded,
        surfaceTint = background,
        inverseSurface = text,
        inverseOnSurface = background,
        error = text,
        onError = background,
        errorContainer = raised,
        onErrorContainer = text,
        outline = line,
        outlineVariant = line,
        scrim = Color.Black,
        surfaceBright = background,
        surfaceDim = background,
        surfaceContainer = background,
        surfaceContainerLow = background,
        surfaceContainerLowest = background,
        surfaceContainerHigh = raised,
        surfaceContainerHighest = raised,
    )
}
