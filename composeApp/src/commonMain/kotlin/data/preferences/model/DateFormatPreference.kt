package data.preferences.model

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
            TwentyFour -> "24-hour"
            Twelve -> "12-hour"
        }

    fun is24Hour(deviceIs24Hour: Boolean): Boolean = when (this) {
        System -> deviceIs24Hour
        TwentyFour -> true
        Twelve -> false
    }
}
