@file:OptIn(ExperimentalWasmJsInterop::class)

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsModule

/** Importing the module is what registers the named time zones and the browser's own zone. */
@JsModule("@js-joda/timezone")
private external object JsJodaTimeZoneModule

/** Referenced from main() so the import can't be dropped as unused from production builds. */
internal fun loadTimeZones() {
    JsJodaTimeZoneModule
}
