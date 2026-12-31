package com.delacrixmorgan.twilight.android

import android.app.Application
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import com.delacrixmorgan.twilight.android.widget.WidgetRefresher
import com.delacrixmorgan.twilight.android.widget.widgetModule
import di.initKoin
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger

/** What widgets are drawn with that isn't in the app's own settings. */
private const val WIDGET_LOOK = ActivityInfo.CONFIG_FONT_SCALE or ActivityInfo.CONFIG_UI_MODE or ActivityInfo.CONFIG_LOCALE

class App : Application() {
    private lateinit var lastConfiguration: Configuration

    override fun onCreate() {
        super.onCreate()
        lastConfiguration = Configuration(resources.configuration)
        initKoin {
            androidContext(this@App)
            androidLogger()
            modules(widgetModule())
        }
        get<WidgetRefresher>().followSettings()
    }

    /** Only while the app is running. If it isn't, widgets follow at their next refresh. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val changes = lastConfiguration.updateFrom(newConfig)
        if (changes and WIDGET_LOOK != 0) get<WidgetRefresher>().refreshSoon()
    }
}
