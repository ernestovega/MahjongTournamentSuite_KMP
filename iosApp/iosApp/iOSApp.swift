import Shared
import SwiftUI

/// The iOS app of the suite. The screens are the shared Compose code of the `suite` module, like the Android app.
/// See docs/ios-release.md.
@main
struct IOSApp: App {
    init() {
        // The interface tests (iosAppUITests) ask for a first start this way, so that a retried test sees the analytics
        // question again: the app forgets its saved settings. The app itself never has this variable.
        if ProcessInfo.processInfo.environment["MTS_UI_TEST_FRESH"] == "1", let id = Bundle.main.bundleIdentifier {
            UserDefaults.standard.removePersistentDomain(forName: id)
        }
        FirebaseSetup.configure()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                // A link of the site that opens the app: the QR of a table, a tournament, a registration...
                .onOpenURL(perform: openLink)
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL { openLink(url) }
                }
                // The interface tests (iosAppUITests) hand the app a link this way: on the simulator a test cannot open a
                // universal link of the site in the app. The app itself never has this variable.
                .onAppear {
                    if let link = ProcessInfo.processInfo.environment["MTS_UI_TEST_LINK"], let url = URL(string: link) {
                        openLink(url)
                    }
                }
        }
    }

    /// The app shows the link. A page of the site that is not the app (the privacy policy...) opens in Safari.
    private func openLink(_ url: URL) {
        if !IosSuite.shared.openUrl(url: url.absoluteString) {
            UIApplication.shared.open(url)
        }
    }
}
