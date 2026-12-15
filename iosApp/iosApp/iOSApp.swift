import SwiftUI
import ComposeApp

@main
struct iOSApp: App {

    init() {
        CrashReportingKt.doInitCrashReporting()
        KoinKt.doInitKoin()
    }

	var body: some Scene {
		WindowGroup {
            ContentView()
		}
	}
}
