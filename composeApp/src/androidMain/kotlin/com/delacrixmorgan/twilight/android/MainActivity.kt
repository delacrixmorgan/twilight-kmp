package com.delacrixmorgan.twilight.android

import App
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        styleSystemBars(darkIcons = false) // The splash screen is dark in both themes.
        setContent {
            App(onDarkBarIconsChange = ::styleSystemBars)
        }
    }

    private fun styleSystemBars(darkIcons: Boolean) {
        val style = if (darkIcons) {
            SystemBarStyle.light(scrim = Color.TRANSPARENT, darkScrim = UnderLightIcons)
        } else {
            SystemBarStyle.dark(scrim = Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }

    private companion object {
        /** Navigation icons are always light before Android 8, so they need something dark behind them. */
        val UnderLightIcons = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
