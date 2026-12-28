/** The app loads the time zones in main(), which tests don't run. */
@Suppress("unused")
@OptIn(ExperimentalStdlibApi::class)
@EagerInitialization
private val timeZones = loadTimeZones()
