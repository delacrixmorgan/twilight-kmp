package com.delacrixmorgan.twilight.android.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

// Widgets on people's home screens are tied to the names of these classes. Renaming one removes them.

class LargeWidgetReceiver : PeopleWidgetReceiver(LargeWidget())
class WideWidgetReceiver : PeopleWidgetReceiver(WideWidget())
class SmallWidgetReceiver : PeopleWidgetReceiver(SmallWidget())

abstract class PeopleWidgetReceiver(override val glanceAppWidget: PeopleWidget) : GlanceAppWidgetReceiver(), KoinComponent {
    private val refresher: WidgetRefresher by inject()

    /** When one is added, and for all of them after a restart or an update of the app, which both cancel the next refresh. */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        refresher.planNext()
    }
}

/** The next refresh is due, or the phone's own time, time zone or 24-hour setting has changed. */
class WidgetRefreshReceiver : BroadcastReceiver(), KoinComponent {
    private val refresher: WidgetRefresher by inject()
    private val scope: CoroutineScope by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        scope.launch {
            try {
                refresher.refresh()
            } finally {
                pending.finish()
            }
        }
    }
}
