package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.data.platform.DesktopPlatform
import com.etologic.mahjongtournamentsuite.player.PlayerProcessStateForTests
import com.etologic.mahjongtournamentsuite.presentation.platform.DesktopSuite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.setMain
import java.io.File
import java.util.TimeZone
import java.util.prefs.Preferences

/**
 * What the end-to-end tests of src/e2eTest need from the desktop: the address of the local test backend, a clean app, a
 * saved session and the clock of the computer. `E2E_BACKEND_URL=http://127.0.0.1:5055/api ./gradlew :suite:jvmTest`
 * runs them (the workflow Test · UI (desktop) does it); without it they do nothing. The build gives the test process a
 * home folder of its own (`suite/build/e2e-home`), so the files of the app never touch the ones of the person.
 */
object E2ePlatform {
    /** The desktop has no back of the system: the screens go back with their own Back button. */
    const val hasSystemBack = false

    /** The desktop has a mouse: the search of a long select menu takes the focus as the menu opens. */
    const val focusesMenuSearch = true

    /** Null when no backend runs, as in the normal test run: then the end-to-end tests do nothing. */
    val backendUrl: String? = System.getenv("E2E_BACKEND_URL")?.ifBlank { null }

    val waitMs: Long = System.getenv("E2E_WAIT_MS")?.toLongOrNull() ?: 30_000L

    /** The screen of the test: a laptop window (1376 x 1032 dp, as the iPad of iOS) or a phone-sized one (402 x 874 dp). */
    class Screen(val size: Size, val density: Density)

    fun screen(tablet: Boolean): Screen {
        val form = System.getenv("E2E_FORM")
        return if (form == "tablet" || (form != "phone" && tablet)) {
            Screen(Size(1376f, 1032f), Density(1f))
        } else {
            Screen(Size(402f, 874f), Density(1f))
        }
    }

    /** The folder of the files of the desktop app: the session, the cache and the pending crash. */
    private fun appFolder() = File(System.getProperty("user.home") ?: ".", ".mahjongtournamentsuite")

    /** Points the app at [url], the local backend or, in a test of a backend that does not answer, another address. */
    fun useBackend(url: String) {
        DesktopPlatform.backendUrlOverride = url
    }

    /** A fresh app, pointed at the local backend. All the tests run in one process, as on iOS. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun resetAppState() {
        // The test presses buttons from its own thread. The navigation library wants the main thread, so on the
        // desktop the test thread counts as the main one, like the other Compose tests of the desktop do.
        Dispatchers.setMain(Dispatchers.Unconfined)
        // Both parts in one app, as the desktop app ships (`:suite`): a player session goes to the player part.
        DesktopSuite.isSuite = true
        useBackend(backendUrl ?: return)
        check(System.getProperty("user.home").orEmpty().contains("e2e-home")) { "The end-to-end tests need the home folder of the build (suite/build.gradle.kts)" }
        appFolder().deleteRecursively()
        // The settings of the app (theme, language, analytics) are Java preferences. On Linux the build keeps them in its
        // own folder (java.util.prefs.userRoot), so they go too. macOS and Windows keep them with the ones of the person.
        if (System.getProperty("os.name").orEmpty().startsWith("Linux")) {
            val root = Preferences.userRoot()
            root.childrenNames().forEach { root.node(it).removeNode() }
            root.flush()
        }
        // A new start of the app opens the In play tab again.
        PlayerProcessStateForTests.reset()
    }

    /** The app starts already signed in with this session. */
    fun writeSession(text: String) {
        appFolder().mkdirs()
        File(appFolder(), "auth_session.json").writeText(text)
    }

    /** The desktop app of the tests has no analytics settings, so it never asks for the consent. */
    fun acceptTelemetry() = Unit

    fun sleep(millis: Long) {
        Thread.sleep(millis)
    }

    fun timeZoneId(): String = TimeZone.getDefault().id
}
