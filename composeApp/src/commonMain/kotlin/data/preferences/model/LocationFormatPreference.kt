package data.preferences.model

/**
 * What people go by, and whether their GMT offset is shown. In Settings they're two choices.
 *
 * Saved by name as one value, so renaming any of these would lose what people have chosen.
 */
enum class LocationFormatPreference(val showsNames: Boolean, val showsOffset: Boolean) {
    Place(showsNames = false, showsOffset = false),
    PlaceWithGMT(showsNames = false, showsOffset = true),
    Person(showsNames = true, showsOffset = false),
    PersonWithGMT(showsNames = true, showsOffset = true);

    fun with(showsNames: Boolean = this.showsNames, showsOffset: Boolean = this.showsOffset): LocationFormatPreference =
        entries.first { it.showsNames == showsNames && it.showsOffset == showsOffset }

    companion object {
        val Default = Person
    }
}
