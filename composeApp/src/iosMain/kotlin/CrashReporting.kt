import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.apps
import dev.gitlive.firebase.crashlytics.crashlytics
import dev.gitlive.firebase.initialize
import platform.Foundation.NSBundle
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform
import kotlin.native.setUnhandledExceptionHook
import kotlin.native.terminateWithUnhandledException

/**
 * Configures Firebase from `GoogleService-Info.plist` and enables Crashlytics for release builds.
 *
 * Call once from `iOSApp.init()`, before anything else touches Firebase.
 */
@OptIn(ExperimentalNativeApi::class)
fun initCrashReporting() {
    // FirebaseApp.configure() throws an Obj-C exception (crashing the app) when the plist is missing.
    if (NSBundle.mainBundle.pathForResource("GoogleService-Info", "plist") == null) {
        println("CrashReporting: GoogleService-Info.plist not found in the app bundle, Firebase is not configured.")
        return
    }

    if (Firebase.apps().isEmpty()) {
        Firebase.initialize()
    }

    val isReleaseBuild = !Platform.isDebugBinary
    Firebase.crashlytics.setCrashlyticsCollectionEnabled(isReleaseBuild)

    if (isReleaseBuild) {
        // Crashlytics only sees an uncaught Kotlin exception as a native abort without Kotlin frames,
        // so record it as a non-fatal (with the Kotlin stack trace) before the runtime terminates the app.
        setUnhandledExceptionHook { throwable ->
            Firebase.crashlytics.recordException(throwable)
            terminateWithUnhandledException(throwable)
        }
    }
}
