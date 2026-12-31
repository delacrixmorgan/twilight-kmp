package com.delacrixmorgan.twilight.android.widget

import android.content.Context
import android.os.Build
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.wrapContentSize
import com.delacrixmorgan.twilight.android.MainActivity
import com.delacrixmorgan.twilight.android.R
import data.daylight.HalfOfDay
import data.daylight.awakeUntilText
import data.daylight.minuteOfDay
import data.daylight.peopleOnWidget
import data.daylight.schedule
import data.daylight.timeState
import data.location.model.Location
import data.preferences.model.ThemePreference
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import ui.theme.Faded
import ui.theme.TwilightColors
import ui.theme.darkColors
import ui.theme.lightColors
import ui.theme.marigold
import ui.theme.mixChannels
import ui.theme.opacity
import ui.theme.widgetMinute
import ui.who.label

/** Who was picked for a widget, saved with each one. */
internal val PickedPeople = stringSetPreferencesKey("people")

/** The system makes these, so they have to find what they need by themselves. */
abstract class PeopleWidget(private val kind: WidgetKind) : GlanceAppWidget(), KoinComponent {
    private val source: WidgetSource by inject()

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val saved = source.input.first()
        provideContent {
            val input by remember { source.input }.collectAsState(saved)
            WidgetContent(kind, input, picked = currentState<Preferences>()[PickedPeople].orEmpty())
        }
    }
}

class LargeWidget : PeopleWidget(WidgetKind.Large)
class WideWidget : PeopleWidget(WidgetKind.Wide)
class SmallWidget : PeopleWidget(WidgetKind.Small)

@Composable
private fun WidgetContent(kind: WidgetKind, input: WidgetInput, picked: Set<String>) {
    val context = LocalContext.current
    val size = LocalSize.current
    val sizes = widgetSizes(
        kind = kind,
        width = size.width.value,
        height = size.height.value,
        timeWidth = timeWidth(input.is24Hour),
        textScale = context.resources.configuration.fontScale,
    )
    val look = WidgetLook(input, sizes)
    val people = peopleOnWidget(input.settings.people, picked, kind.room, input.now)
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .widgetBackground(look)
            .clickable(actionStartActivity(MainActivity.openToday(context)))
            .padding(horizontal = sizes.side.dp, vertical = sizes.top.dp)
    ) {
        if (kind.hasYou) Everyone(people, kind, look) else OnePerson(people.firstOrNull(), look)
    }
}

/** You first, then the others. Each row is in the middle of its share of the height, so they stay together on a tall one. */
@Composable
private fun Everyone(people: List<Location>, kind: WidgetKind, look: WidgetLook) = Column(GlanceModifier.fillMaxSize()) {
    (listOf(null) + people).chunked(kind.columns).forEach { row ->
        Row(GlanceModifier.fillMaxWidth().defaultWeight(), verticalAlignment = Alignment.CenterVertically) {
            for (column in 0 until kind.columns) {
                val gap = if (column == kind.columns - 1) 0f else WIDGET_GAP
                Column(GlanceModifier.defaultWeight().padding(end = gap.dp)) {
                    if (column < row.size) {
                        Name(row[column], look)
                        Time(row[column], look)
                    }
                }
            }
        }
    }
}

/** The small widget. Until someone's been added, it's your own time. */
@Composable
private fun OnePerson(person: Location?, look: WidgetLook) = Column(GlanceModifier.fillMaxSize()) {
    val context = LocalContext.current
    // The line at the bottom already says so.
    Name(person, look, saysAsleep = false)
    Spacer(GlanceModifier.defaultWeight())
    Time(person, look)
    Spacer(GlanceModifier.defaultWeight())
    val line = person?.let { awakeUntilText(it.schedule, look.input.now, look.input.is24Hour, HalfOfDay::systemLabel) } ?: "Add someone"
    SystemText(lineText(context, line, look.sizes.name, look.color { text }))
}

/** @param person null for you */
@Composable
private fun Name(person: Location?, look: WidgetLook, saysAsleep: Boolean = look.isAsleep(person)) {
    val name = person?.let { look.input.settings.locationFormat.label(it) } ?: "You"
    val color = look.color { if (look.isAsleep(person)) faded(Faded.AsleepName) else text }
    SystemText(nameText(LocalContext.current, name, if (saysAsleep) ", asleep" else "", look.sizes.name, color))
}

/** @param person null for you */
@Composable
private fun Time(person: Location?, look: WidgetLook) {
    val color = look.color {
        when {
            person == null -> accent
            look.isAsleep(person) -> faded(Faded.AsleepTime)
            else -> text
        }
    }
    SystemText(timeText(LocalContext.current, person?.zoneId, look.input.settings.clock, look.sizes.time, color))
}

/** From Android 13 it would fill the whole widget, unless it's told how big to be. */
@Composable
private fun SystemText(views: RemoteViews) = AndroidRemoteViews(views, GlanceModifier.wrapContentSize())

/** What every part of a widget needs to know. */
private class WidgetLook(val input: WidgetInput, val sizes: WidgetSizes) {
    private val minute = widgetMinute(input.now.minuteOfDay(input.yourZone))
    private val light = if (input.settings.theme == ThemePreference.Dark) darkColors(minute) else lightColors(marigold(minute))
    private val dark = if (input.settings.theme == ThemePreference.Light) light else darkColors(minute)

    fun color(pick: TwilightColors.() -> Color) = ThemedColor(light.pick(), dark.pick())

    fun isAsleep(person: Location?) =
        person != null && person.schedule.timeState(input.now, input.yourZone).isAsleep
}

private fun TwilightColors.faded(how: Faded) = mixChannels(background, text, how.opacity(text, background))

@Composable
private fun GlanceModifier.widgetBackground(look: WidgetLook): GlanceModifier {
    val color = look.color { background }.let { ColorProvider(day = it.light, night = it.dark) }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        background(color).cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        background(ImageProvider(R.drawable.widget_background), colorFilter = ColorFilter.tint(color))
    }
}
