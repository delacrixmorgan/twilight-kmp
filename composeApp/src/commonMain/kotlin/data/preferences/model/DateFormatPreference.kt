package data.preferences.model

import data.utils.DateFormat
import data.utils.now
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.format

/** Saved by name, so renaming [TwentyFour] or [Twelve] would lose what people have chosen. */
enum class DateFormatPreference {
    System,
    TwentyFour,
    Twelve;

    companion object {
        val Default = System
    }

    val label: String
        get() = when (this) {
            System -> "System"
            TwentyFour -> "24-hour clock"
            Twelve -> "12-hour clock"
        }

    fun is24Hour(deviceIs24Hour: Boolean): Boolean = when (this) {
        System -> deviceIs24Hour
        TwentyFour -> true
        Twelve -> false
    }

    fun description(deviceIs24Hour: Boolean): String =
        LocalDateTime.now().format(DateFormat.hourMinute(is24Hour(deviceIs24Hour)))
}
