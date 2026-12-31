package com.delacrixmorgan.twilight.android

import App
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import nav.BackStack
import nav.Routes
import nav.goBackToToday

class MainActivity : ComponentActivity() {
    private var backStack: BackStack? = null

    /** A widget was tapped before the screens were there. */
    private var shouldOpenToday = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        styleSystemBars(darkIcons = false) // The splash screen is dark in both themes.
        setContent {
            App(
                onDarkBarIconsChange = ::styleSystemBars,
                onBackStackReady = {
                    backStack = it
                    if (shouldOpenToday) openToday()
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == OPEN_TODAY) openToday()
    }

    /** Someone who's halfway through adding or editing a person keeps what they've typed. */
    private fun openToday() {
        val backStack = backStack
        shouldOpenToday = backStack == null
        if (backStack != null && backStack.last() !is Routes.Person) backStack.goBackToToday()
    }

    companion object {
        private const val OPEN_TODAY = "com.delacrixmorgan.twilight.android.OPEN_TODAY"

        /** For a tap on a widget. It goes to the app that's already open, if there is one. */
        fun openToday(context: Context): Intent = Intent(context, MainActivity::class.java)
            .setAction(OPEN_TODAY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
