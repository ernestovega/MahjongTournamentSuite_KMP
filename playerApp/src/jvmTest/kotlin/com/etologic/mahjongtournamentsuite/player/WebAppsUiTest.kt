package com.etologic.mahjongtournamentsuite.player

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web offers the apps: a button that opens their page, and a notice that closes for this visit or for good. */
@OptIn(ExperimentalTestApi::class)
class WebAppsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    @Test
    fun theButtonOpensThePageOfTheAppsOnlyOnTheWeb() = runComposeUiTest {
        var web: WebApps? by mutableStateOf(null)
        setContent {
            MtsTheme(useDarkTheme = false) {
                CompositionLocalProvider(LocalWebApps provides web) {
                    val nav = rememberNavController()
                    NavHost(nav, startDestination = "home") {
                        composable("home") { AppsTopBarButton(nav) }
                        composable<AppsRoute> { Text("Apps page") }
                    }
                }
            }
        }
        onAllNodesWithText("Get the app").assertCountEquals(0)
        web = WebApps(AppPlatform.ANDROID, { false }, {})
        waitForIdle()
        onNodeWithText("Get the app").performClick()
        waitForIdle()
        onNodeWithText("Apps page").assertExists()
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
        onNodeWithText("Don't show again").performClick()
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
        onNodeWithText("Google Play · version 1.0.540").assertExists()
        onNodeWithText("Installer for Windows 10 and 11 · version 1.0.535").assertExists()
        onNodeWithText("Debian and Ubuntu").assertExists()
        // A store opens its page; an installer downloads.
        onNodeWithText("Go to Google Play").assertExists()
        onAllNodesWithText("Download").assertCountEquals(3)
        // The iPhone app is not out yet: no version beside "Coming soon", a disabled button.
        onNodeWithText("App Store").assertExists()
        onNodeWithText("Coming soon").assertIsNotEnabled()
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
        onNodeWithText("Download for Intel Macs").assertExists()
        // The Mac as one of the other systems also offers it.
        device = AppPlatform.WINDOWS
        waitForIdle()
        onNodeWithText("Download for Intel Macs").assertExists()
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
        onNodeWithText("Intel Macs: coming soon").assertExists()
        onAllNodesWithText("Download for Intel Macs").assertCountEquals(0)
    }
}
