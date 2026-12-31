package com.delacrixmorgan.twilight.android.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.delacrixmorgan.twilight.android.R
import data.daylight.HalfOfDay
import data.preferences.model.DateFormatPreference
import java.text.DateFormatSymbols

/** "am" or "pm" beside the time, as on Today. */
private const val HALF_SIZE = 0.44f
private const val LETTER_SPACING = -0.04f

/** One colour for each theme, for the home screen to pick from. They're the same when Twilight's own theme isn't System. */
internal data class ThemedColor(val light: Color, val dark: Color)

/** @param after stays visible when the [name] is too long */
internal fun nameText(context: Context, name: String, after: String, size: Float, color: ThemedColor) =
    RemoteViews(context.packageName, R.layout.widget_name).apply {
        for ((id, text) in listOf(R.id.widget_name to name, R.id.widget_name_after to after)) {
            setTextViewText(id, text)
            style(context, id, size, color)
        }
    }

internal fun lineText(context: Context, text: String, size: Float, color: ThemedColor) =
    RemoteViews(context.packageName, R.layout.widget_line).apply {
        setTextViewText(R.id.widget_line, text)
        style(context, R.id.widget_line, size, color)
    }

/** @param zoneId null for the phone's own, which it then keeps following when you travel */
internal fun timeText(context: Context, zoneId: String?, clock: DateFormatPreference, size: Float, color: ThemedColor) =
    RemoteViews(context.packageName, R.layout.widget_time).apply {
        // The phone's own setting picks one of the two, so a choice made in Twilight has to be both.
        val twentyFour: CharSequence = "H:mm"
        val twelve = twelveHourFormat()
        setCharSequence(R.id.widget_time, "setFormat24Hour", if (clock == DateFormatPreference.Twelve) twelve else twentyFour)
        setCharSequence(R.id.widget_time, "setFormat12Hour", if (clock == DateFormatPreference.TwentyFour) twentyFour else twelve)
        // Null too: the clock that's already on the home screen is used again, with the zone of whoever it was for.
        setString(R.id.widget_time, "setTimeZone", zoneId)
        style(context, R.id.widget_time, size, color)
    }

private fun twelveHourFormat() = SpannableString("h:mm a").apply {
    setSpan(RelativeSizeSpan(HALF_SIZE), indexOf(' '), length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
}

/** What the clocks say, which depends on the phone's language and region. */
internal val HalfOfDay.systemLabel: String get() = DateFormatSymbols.getInstance().amPmStrings[ordinal]

/** How wide the widest time is, for each dp of its size. Phone makers use fonts of their own, so it's measured. */
internal fun timeWidth(is24Hour: Boolean): Float {
    val size = 100f
    val paint = Paint().apply {
        textSize = size
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        fontFeatureSettings = "tnum"
        letterSpacing = LETTER_SPACING
    }
    val digits = paint.measureText("00:00")
    paint.textSize = size * HALF_SIZE
    val half = if (is24Hour) 0f else HalfOfDay.entries.maxOf { paint.measureText(" ${it.systemLabel}") }
    return (digits + half) / size
}

private fun RemoteViews.style(context: Context, id: Int, size: Float, color: ThemedColor) {
    setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, size)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        setColorInt(id, "setTextColor", color.light.toArgb(), color.dark.toArgb())
    } else {
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        setTextColor(id, (if (night == Configuration.UI_MODE_NIGHT_YES) color.dark else color.light).toArgb())
    }
}
