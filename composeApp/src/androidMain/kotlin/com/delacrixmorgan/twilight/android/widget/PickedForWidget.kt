package com.delacrixmorgan.twilight.android.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition

/** Who was picked for each widget, by the id Android gave it. Nobody means the usual order. */
interface PickedForWidget {
    /** Null when there's no such widget of ours. */
    fun kindOf(widgetId: Int): WidgetKind?
    suspend fun get(widgetId: Int): Set<String>

    /** Shows it on the widget too. */
    suspend fun save(widgetId: Int, people: Set<String>)
}

/** Glance keeps something for each widget, and deletes it along with the widget. */
class SavedPickedForWidget(private val context: Context) : PickedForWidget {
    private val manager = GlanceAppWidgetManager(context)

    override fun kindOf(widgetId: Int): WidgetKind? {
        val receiver = AppWidgetManager.getInstance(context)?.getAppWidgetInfo(widgetId)?.provider?.className
        return WidgetKind.entries.firstOrNull { it.receiver.name == receiver }
    }

    override suspend fun get(widgetId: Int): Set<String> =
        getAppWidgetState(context, PreferencesGlanceStateDefinition, manager.getGlanceIdBy(widgetId))[PickedPeople].orEmpty()

    override suspend fun save(widgetId: Int, people: Set<String>) {
        val id = manager.getGlanceIdBy(widgetId)
        updateAppWidgetState(context, id) { it[PickedPeople] = people }
        kindOf(widgetId)?.widget()?.update(context, id)
    }
}
