package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.data.platform.IosFiles
import com.etologic.mahjongtournamentsuite.data.platform.IosPlatform
import com.etologic.mahjongtournamentsuite.player.PlayerProcessStateForTests
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSFileManager
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURLCache
import platform.Foundation.NSUserDefaults
import platform.Foundation.localTimeZone
import platform.posix.getenv
import platform.posix.usleep

/**
 * What the end-to-end tests of src/e2eTest need from iOS: the address of the local test backend, a clean app, a saved
 * session and the clock of the device. The workflow Build · iOS gives the address in `SIMCTL_CHILD_E2E_BACKEND_URL`:
 * the simulator passes it to the test process without the prefix. The simulator reaches the Mac at 127.0.0.1.
 */
@OptIn(ExperimentalForeignApi::class)
object E2ePlatform {
    /** The swipe from the left edge. */
    const val hasSystemBack = true

    /** A touch screen: the search of a select menu waits for a tap, so the keyboard stays closed. */
    const val focusesMenuSearch = false

    /** Null when no backend runs, as in the normal test run: then the end-to-end tests do nothing. */
    val backendUrl: String? = getenv("E2E_BACKEND_URL")?.toKString()?.ifBlank { null }

    val waitMs: Long = getenv("E2E_WAIT_MS")?.toKString()?.toLongOrNull() ?: 30_000L

    /** The screen of the test: an iPad Pro 13" on its side (1376 x 1032 dp) or an iPhone 17 Pro (402 x 874 dp). */
    class Screen(val size: Size, val density: Density)

    fun screen(tablet: Boolean): Screen {
        val form = getenv("E2E_FORM")?.toKString()
        return if (form == "tablet" || (form != "phone" && tablet)) {
            Screen(Size(2752f, 2064f), Density(2f))
        } else {
            Screen(Size(1206f, 2622f), Density(3f))
        }
    }

    private val defaults get() = NSUserDefaults.standardUserDefaults

    /**
     * A fresh app, pointed at the local backend. All the tests run in one process, unlike Android, where each test gets a
     * fresh app (clearPackageData). So the files of the app (the session, the saved tables of the player), its settings
     * and the answers that the backend lets clients keep for a few seconds (Cache-Control) go, or they would reach the
     * next test after its fresh seed: a table with the hand that the last test saved, for example.
     */
    /** Points the app at [url], the local backend or, in a test of a backend that does not answer, another address. */
    fun useBackend(url: String) {
        IosPlatform.backendUrlOverride = url
    }

    fun resetAppState() {
        IosPlatform.backendUrlOverride = backendUrl
        NSFileManager.defaultManager.contentsOfDirectoryAtPath(IosFiles.supportDirectory(), error = null)?.forEach { name ->
            NSFileManager.defaultManager.removeItemAtPath(IosFiles.child(IosFiles.supportDirectory(), name.toString()), error = null)
        }
        // Only the cache of the app. The other folders of Caches belong to the system: NSURLCache keeps its open
        // database there, and deleting it under the running process made it fail ("disk I/O error", then a bus error).
        NSFileManager.defaultManager.removeItemAtPath(IosFiles.child(IosFiles.cachesDirectory(), "repository-cache"), error = null)
        // The keys of the app. The global ones that the dictionary also lists stay, since only the app domain changes.
        defaults.dictionaryRepresentation().keys.forEach { key -> defaults.removeObjectForKey(key.toString()) }
        NSURLCache.sharedURLCache.removeAllCachedResponses()
        // A new start of the app opens the In play tab again.
        PlayerProcessStateForTests.reset()
    }

    /** The app starts already signed in with this session. */
    fun writeSession(text: String) {
        IosFiles.writeText(sessionFile(), text)
    }

    /** A build with Firebase asks for the consent of Analytics. The tests accept it before the start, like on Android. */
    fun acceptTelemetry() {
        defaults.setBool(true, "mts.telemetry.consent")
    }

    fun sleep(millis: Long) {
        usleep((millis * 1_000).toUInt())
    }

    fun timeZoneId(): String = NSTimeZone.localTimeZone.name

    private fun sessionFile() = IosFiles.child(IosFiles.supportDirectory(), "auth_session.json")
}
