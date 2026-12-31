package com.delacrixmorgan.twilight.android.widget

/** The three widgets, as drawn in the design. Android decides how big they really are. */
enum class WidgetKind(val room: Int, val columns: Int, internal val drawnWidth: Float, internal val drawnHeight: Float) {
    /** You and up to five people. */
    Large(room = 5, columns = 3, drawnWidth = 376f, drawnHeight = 176f),

    /** You and two people. */
    Wide(room = 2, columns = 3, drawnWidth = 376f, drawnHeight = 96f),

    /** One person. */
    Small(room = 1, columns = 1, drawnWidth = 176f, drawnHeight = 176f);

    /** Whether your own time is on it, before everyone else's. */
    val hasYou: Boolean get() = this != Small

    internal val rows: Int get() = (if (hasYou) room + 1 else room) / columns
}

/** In dp, text too: it's the size on screen, after following the system's text size. */
internal data class WidgetSizes(val top: Float, val side: Float, val name: Float, val time: Float)

private const val NAME = 15f

/** "Theo, asleep" or "Asleep until", for each dp of its size. */
private const val ASLEEP_WIDTH = 6.1f
private const val NAME_LINE = 1.2f
private const val TIME_LINE = 1.2f
private const val TOP = 20f
private const val SIDE = 22f

/** Between two columns, and between two rows. */
internal const val WIDGET_GAP = 8f

/**
 * The design's proportions, at the size this widget has. Times are as big as fits, because one that's
 * cut off is a wrong time.
 *
 * @param timeWidth how wide the widest time is, for each dp of its size
 * @param textScale the system's text size. Names follow it as far as there's room
 */
internal fun widgetSizes(kind: WidgetKind, width: Float, height: Float, timeWidth: Float, textScale: Float): WidgetSizes {
    val scale = minOf(width / kind.drawnWidth, height / kind.drawnHeight).coerceIn(0.6f, 1.6f)
    val top = TOP * scale
    val side = SIDE * scale
    val columnWidth = (width - side * 2 - WIDGET_GAP * (kind.columns - 1)) / kind.columns
    val drawnName = NAME * scale.coerceIn(0.8f, 1.2f)
    val grownName = drawnName * textScale.coerceIn(0.85f, if (kind.hasYou) 1.3f else 1.5f)
    // Any bigger, and there would be more of "asleep" than of who it is, or only part of the time in the small one's line.
    val name = minOf(grownName, maxOf(drawnName, columnWidth / ASLEEP_WIDTH))

    val rowHeight = (height - top * 2 - WIDGET_GAP * (kind.rows - 1)) / kind.rows
    // The small one has a line under the time, which can wrap.
    val besideTime = name * NAME_LINE * (if (kind.hasYou) 1 else 3)
    val drawnTime = (if (kind.hasYou) 34f else 56f) * scale
    val time = minOf(drawnTime, columnWidth / timeWidth, (rowHeight - besideTime) / TIME_LINE)
    return WidgetSizes(top = top, side = side, name = name, time = time.coerceAtLeast(12f))
}
