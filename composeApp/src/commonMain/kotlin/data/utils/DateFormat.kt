package data.utils

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format.char

object DateFormat {
    // 04:19 PM
    val twelveHour = LocalDateTime.Format {
        amPmHour()
        char(':')
        minute()
        char(' ')
        amPmMarker("AM", "PM")
    }

    // 22:20
    val twentyFourHour = LocalDateTime.Format {
        hour()
        char(':')
        minute()
    }

    fun hourMinute(is24Hour: Boolean) = if (is24Hour) twentyFourHour else twelveHour
}
