import androidx.compose.runtime.Composable
import nav.BackStack
import nav.TwilightNavHost

@Composable
fun TwilightApp(
    isDark: Boolean,
    onDarkBarIconsChange: (Boolean) -> Unit,
    onBackStackReady: suspend (BackStack) -> Unit = {},
) {
    TwilightNavHost(
        isDark = isDark,
        onDarkBarIconsChange = onDarkBarIconsChange,
        onBackStackReady = onBackStackReady,
    )
}
