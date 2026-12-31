package com.delacrixmorgan.twilight.android.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import data.daylight.nextWidgetRefresh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Android 12 and newer give at least this much room anyway, so that phones wake up less often. */
private val Leeway = TimeUnit.MINUTES.toMillis(10)

/**
 * Keeps widgets up to date with the app, and with who's awake and the light outside. The times on them
 * don't need it: the system keeps those going.
 */
class WidgetRefresher(
    private val context: Context,
    private val source: WidgetSource,
    private val scope: CoroutineScope,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    /** For as long as the app runs. The first time counts too, in case it was stopped before it got to a change. */
    fun followSettings() {
        scope.launch { source.settings.collect { refresh() } }
    }

    suspend fun refresh() {
        source.lookAgain()
        val glance = GlanceAppWidgetManager(context)
        placedWidgets().forEach { (id, kind) -> kind.widget().update(context, glance.getGlanceIdBy(id)) }
        plan()
    }

    fun refreshSoon() {
        scope.launch { refresh() }
    }

    fun planNext() {
        scope.launch { plan() }
    }

    /**
     * It doesn't wake the phone, because nobody would see it: it waits until the phone is in use. So a
     * whole night costs nothing, and in the morning it's done as soon as the screen turns on.
     */
    private suspend fun plan() {
        val refresh = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, WidgetRefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (placedWidgets().isEmpty()) return alarms.cancel(refresh)
        val input = source.input.first()
        val next = nextWidgetRefresh(input.now, input.yourZone, input.settings.people)
        alarms.setWindow(AlarmManager.RTC, next.toEpochMilliseconds(), Leeway, refresh)
    }

    private fun placedWidgets(): Map<Int, WidgetKind> {
        // Null on the few devices that have no home screen widgets.
        val manager: AppWidgetManager = AppWidgetManager.getInstance(context) ?: return emptyMap()
        return WidgetKind.entries.flatMap { kind ->
            manager.getAppWidgetIds(ComponentName(context, kind.receiver)).map { it to kind }
        }.toMap()
    }
}

internal val WidgetKind.receiver: Class<out PeopleWidgetReceiver>
    get() = when (this) {
        WidgetKind.Large -> LargeWidgetReceiver::class.java
        WidgetKind.Wide -> WideWidgetReceiver::class.java
        WidgetKind.Small -> SmallWidgetReceiver::class.java
    }

internal fun WidgetKind.widget(): PeopleWidget = when (this) {
    WidgetKind.Large -> LargeWidget()
    WidgetKind.Wide -> WideWidget()
    WidgetKind.Small -> SmallWidget()
}
