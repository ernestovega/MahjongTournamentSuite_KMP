import XCTest

/// The real app on the simulator, used through the screen like a person: it starts, Firebase is set up, and a link of
/// the site opens its screen in the app. The screens are the shared Compose code, which the Kotlin tests cover; these
/// tests cover the Swift side: the start of the app, FirebaseSetup and the links handler. Build · iOS runs them on an
/// iPhone and an iPad. The tests run in the order of their names.
final class AppLaunchUITests: XCTestCase {
    private let wait: TimeInterval = 60
    /// The first start of a debug build on a cold simulator of the runner can take a couple of minutes.
    private let firstStart: TimeInterval = 180

    override func setUp() {
        continueAfterFailure = false
    }

    /// The first element whose label holds [text], of any kind: Compose shows its texts to the accessibility of iOS.
    private func element(_ app: XCUIApplication, _ text: String) -> XCUIElement {
        app.descendants(matching: .any).matching(NSPredicate(format: "label CONTAINS[c] %@", text)).firstMatch
    }

    /// The analytics question shows only when FirebaseSetup found the settings of Firebase and handed Analytics to the
    /// shared code. Decline opens the app, which then shows its tournaments.
    func test1TheAppStartsWithFirebaseAndAsksForTheAnalytics() {
        let app = XCUIApplication()
        // A first start, even when the test is tried again: the app forgets the answer to the question.
        app.launchEnvironment["MTS_UI_TEST_FRESH"] = "1"
        app.launch()
        XCTAssertTrue(element(app, "Anonymous analytics").waitForExistence(timeout: firstStart), "No analytics question: Firebase is not set up")
        element(app, "Decline").tap()
        XCTAssertTrue(element(app, "Tournaments").waitForExistence(timeout: wait), "The start of the app did not show")
        XCTAssertEqual(app.state, .runningForeground)
    }

    /// A link of the site opens its screen in the app, here the support form.
    func test2ALinkOfTheSiteOpensItsScreen() {
        let app = XCUIApplication()
        app.launchEnvironment["MTS_UI_TEST_LINK"] = "https://mts.mahjongmadrid.com/support"
        app.launch()
        // The question shows again only on a fresh install.
        if element(app, "Anonymous analytics").waitForExistence(timeout: 10) {
            element(app, "Decline").tap()
        }
        XCTAssertTrue(element(app, "Write to us and we will answer you by email").waitForExistence(timeout: wait), "The link did not open the support form")
        XCTAssertEqual(app.state, .runningForeground)
    }

    /// Back in the app after a while in the background, like after reading a message: the app is still there.
    func test3TheAppComesBackFromTheBackground() {
        let app = XCUIApplication()
        app.launch()
        if element(app, "Anonymous analytics").waitForExistence(timeout: 10) {
            element(app, "Decline").tap()
        }
        XCTAssertTrue(element(app, "Tournaments").waitForExistence(timeout: wait))
        XCUIDevice.shared.press(.home)
        // The iPhone suspends the app at once and the iPad first leaves it running in the background, so the test
        // only waits for the app to leave the screen.
        let left = Date().addingTimeInterval(15)
        while app.state == .runningForeground && Date() < left {
            RunLoop.current.run(until: Date().addingTimeInterval(0.5))
        }
        XCTAssertNotEqual(app.state, .runningForeground, "The app did not go to the background")
        app.activate()
        XCTAssertTrue(app.wait(for: .runningForeground, timeout: wait), "The app did not come back to the screen")
        XCTAssertTrue(element(app, "Tournaments").waitForExistence(timeout: wait), "The app did not come back")
    }
}
