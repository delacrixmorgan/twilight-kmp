package com.delacrixmorgan.twilight.android

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge

/** Navigation icons are always light before Android 8, so they need something dark behind them. */
private val UnderLightIcons = Color.argb(0x80, 0x1B, 0x1B, 0x1B)

/** @param darkIcons whether they need to be, to stand out on our background */
internal fun ComponentActivity.styleSystemBars(darkIcons: Boolean) {
    val style = if (darkIcons) {
        SystemBarStyle.light(scrim = Color.TRANSPARENT, darkScrim = UnderLightIcons)
    } else {
        SystemBarStyle.dark(scrim = Color.TRANSPARENT)
    }
    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
}
