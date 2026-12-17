package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The web offers the apps: a button that opens their page, and a notice that closes for this visit or for good. */
@OptIn(ExperimentalTestApi::class)
class WebAppsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    @Test
    fun theButtonOpensTheDialogOfTheAppsOnlyOnTheWeb() = runComposeUiTest {
        var web: WebApps? by mutableStateOf(null)
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) {
                    AppsTopBarButton()
                    AppsDialog()
                }
            }
        }
        onAllNodesWithText("Get the app").assertCountEquals(0)
        web = WebApps(AppPlatform.ANDROID, { false }, {})
        waitForIdle()
        onNodeWithText("Get the app").performClick()
        waitForIdle()
        onNodeWithText("MTS apps").assertExists()
        // Opened on purpose, it only closes: no "Don't show again", no hint of where to find it.
        onAllNodesWithText("Don't show again").assertCountEquals(0)
        onNodeWithTag(DIALOG_CLOSE_TAG).performClick()
        waitForIdle()
        onAllNodesWithText("MTS apps").assertCountEquals(0)
        assertTrue(web!!.showsNotice, "closing the requested dialog leaves the notice as it was")
    }

    @Test
    fun theNoticeClosesForThisVisitOrForGood() = runComposeUiTest {
        var hidden = 0
        val web = WebApps(AppPlatform.ANDROID, { false }, { hidden++ })
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) { AppsNotice() }
            }
        }
        onNodeWithText("MTS apps").assertExists()
        // The buttons scroll with the apps: down to them first.
        onNodeWithText("Don't show again").performScrollTo().performClick()
        waitForIdle()
        onAllNodesWithText("MTS apps").assertCountEquals(0)
        assertEquals(1, hidden)
    }

    @Test
    fun aHiddenNoticeAndTheAppsShowNoNotice() = runComposeUiTest {
        var web: WebApps? by mutableStateOf(WebApps(AppPlatform.IOS, { true }, {}))
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) { AppsNotice() }
            }
        }
        onAllNodesWithText("MTS apps").assertCountEquals(0)
        web = null
        waitForIdle()
        onAllNodesWithText("MTS apps").assertCountEquals(0)
    }

    @Test
    fun theAppsShowTheirPublishedVersion() = runComposeUiTest {
        val web = WebApps(AppPlatform.WINDOWS, { false }, {}, loadVersions = {
            mapOf(AppPlatform.ANDROID to "1.0.540", AppPlatform.WINDOWS to "1.0.535", AppPlatform.IOS to "1.0.1")
        })
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) { AppList(web.device) }
            }
        }
        waitForIdle()
        // The version goes over the button (Ernesto, 30-nov-2026). Only the Macs have a line under their name (Ernesto, 15-dic-2026).
        onNodeWithText("Windows").assertExists()
        onNodeWithText("version 1.0.540").assertExists()
        onNodeWithText("version 1.0.535").assertExists()
        // The device has its big button; each other app is a card that is the button itself.
        onAllNodesWithText("Download").assertCountEquals(1)
        onNodeWithText("Android").assertIsEnabled()
        onNodeWithText("Linux").assertIsEnabled()
        // The iPhone app is not out yet: no version, its card disabled and "Coming soon" under it.
        onNodeWithText("iOS").assertIsNotEnabled()
        // The iPhone: only its button disabled, no "Coming soon". The Intel Mac is on since every release has its DMG.
        onAllNodesWithText("Coming soon").assertCountEquals(0)
        onNodeWithText("Mac").performClick()
        onNodeWithText("Intel").assertIsEnabled()
        onAllNodesWithText("version 1.0.1").assertCountEquals(0)
    }

    @Test
    fun theMacOffersTheIntelDmgOnceAReleaseHasIt() = runComposeUiTest {
        var device: AppPlatform? by mutableStateOf(AppPlatform.MACOS)
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides WebApps(device, { false }, {})) {
                    AppList(device, macIntelUrl = "https://example.com/intel.dmg")
                }
            }
        }
        // Apple silicon and Intel, each with its own button (Ernesto, 30-nov-2026).
        onNodeWithText("Apple Silicon").assertExists()
        onNodeWithText("Intel").assertExists()
        onAllNodesWithText("Download").assertCountEquals(2)
        // The Mac as one of the other systems is one card that opens the choice of both (Ernesto, 15-dic-2026).
        device = AppPlatform.WINDOWS
        waitForIdle()
        onAllNodesWithText("Apple Silicon").assertCountEquals(0)
        onNodeWithText("Mac").performClick()
        onNodeWithText("Apple Silicon").assertIsEnabled()
        onNodeWithText("Intel").assertIsEnabled()
    }

    @Test
    fun withoutTheIntelDmgTheMacSaysItComesSoon() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides WebApps(AppPlatform.MACOS, { false }, {})) {
                    AppList(AppPlatform.MACOS, macIntelUrl = null)
                }
            }
        }
        onNodeWithText("Intel").assertExists()
        // The Intel Mac is a disabled big "Coming soon"; the iPhone only has its button disabled.
        onAllNodesWithText("Coming soon").assertCountEquals(1)
        onNodeWithText("iOS").assertIsNotEnabled()
    }

    private fun ComposeUiTest.showNotice(versions: Map<AppPlatform, String>) {
        val web = WebApps(AppPlatform.MACOS, { false }, {}, loadVersions = { versions })
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) { AppsNotice() }
            }
        }
    }

    @Test
    fun theNoticeOfAMacShowsBothDownloadsSideBySideAndOneVersionUnderTheTitle() = runDesktopComposeUiTest(1280, 1000) {
        showNotice(mapOf(AppPlatform.ANDROID to "1.0.540", AppPlatform.MACOS to "1.0.540", AppPlatform.WINDOWS to "1.0.540"))
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("version 1.0.540").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Apple Silicon").assertExists()
        onNodeWithText("Intel").assertExists()
        onAllNodesWithText("Download").assertCountEquals(2)
    }

    @Test
    fun theNoticeWithDifferentVersionsShowsEachUnderTheNameOfItsApp() = runDesktopComposeUiTest(1280, 1000) {
        showNotice(mapOf(AppPlatform.ANDROID to "1.0.541", AppPlatform.MACOS to "1.0.540", AppPlatform.WINDOWS to "1.0.540"))
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("v1.0.541").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText("v1.0.540").fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
        onAllNodesWithText("version 1.0.540").assertCountEquals(0)
    }

    @Test
    fun theDownloadsOfAMacGoOneUnderTheOtherWhenTheirTextsDoNotFitSideBySide() = runDesktopComposeUiTest(330, 900) {
        Locale.setDefault(Locale.GERMAN)
        showNotice(emptyMap())
        waitForIdle()
        onAllNodesWithText("Intel").fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
    }

    @Test
    fun eachDownloadCountsItsAppAndWhereItsButtonWas() = runComposeUiTest {
        val telemetry = AppsTelemetry()
        val opened = mutableListOf<String>()
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(
                    LocalWebApps provides WebApps(AppPlatform.WINDOWS, { false }, {}),
                    LocalTelemetry provides telemetry,
                    LocalUriHandler provides object : UriHandler {
                        override fun openUri(uri: String) {
                            opened += uri
                        }
                    },
                ) { AppList(AppPlatform.WINDOWS, macIntelUrl = "https://example.com/intel.dmg") }
            }
        }
        onAllNodesWithText("Download")[0].performClick()
        onNodeWithText("Android").performClick()
        onNodeWithText("Mac").performClick()
        onNodeWithText("Intel").performClick()
        waitForIdle()
        assertEquals(
            listOf(
                mapOf("action" to "download", "kind" to "windows", "scope" to "featured"),
                mapOf("action" to "download", "kind" to "android", "scope" to "other"),
                mapOf("action" to "download", "kind" to "mac_intel", "scope" to "other"),
            ),
            telemetry.apps,
        )
        assertEquals(3, opened.size)
        assertEquals(3, telemetry.links)
    }

    @Test
    fun theNoticeCountsCloseAndDontShowAgain() = runComposeUiTest {
        val telemetry = AppsTelemetry()
        var shown by mutableStateOf(true)
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalTelemetry provides telemetry) {
                    if (shown) AppsNoticeDialog(device = null, onClose = { shown = false })
                }
            }
        }
        onNodeWithTag(DIALOG_CLOSE_TAG).performClick()
        waitForIdle()
        shown = true
        waitForIdle()
        // The buttons scroll with the apps: down to them first.
        onNodeWithText("Don't show again").performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf(mapOf("action" to "notice_closed"), mapOf("action" to "notice_hidden")), telemetry.apps)
    }

    @Test
    fun anAddressOfNoAppHasNoKind() {
        assertEquals(null, appDownloadKind("https://example.com/other", macIntelUrl = null))
        assertEquals("mac_intel", appDownloadKind("https://example.com/intel.dmg", "https://example.com/intel.dmg"))
        // Each published app is known by its address.
        AppPlatform.entries.forEach { platform ->
            AppDownloads.url(platform)?.let { url -> assertTrue(appDownloadKind(url, macIntelUrl = null) != null, "$platform has a kind") }
        }
    }

    /** Keeps the events `apps` and counts `link_opened`. */
    private class AppsTelemetry : Telemetry {
        val apps = mutableListOf<Map<String, String>>()
        var links = 0
        override fun event(name: String, params: Map<String, Any>) {
            if (name == TelemetryEvent.APPS) apps += params.mapValues { it.value.toString() }
            if (name == TelemetryEvent.LINK_OPENED) links++
        }
        override fun screen(name: String) = Unit
        override fun error(throwable: Throwable, area: String) = Unit
        override fun userProperty(name: String, value: String?) = Unit
        override val requiresConsent: Boolean = false
        override fun hasConsent(): Boolean = true
        override fun setConsent(granted: Boolean) = Unit
    }
}
