package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.LocalSystemTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.SystemTheme
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.player.TournamentRoute
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentsRoute
import com.etologic.mahjongtournamentsuite.player.TournamentsScreen
import com.etologic.mahjongtournamentsuite.presentation.components.EntranceScope
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAdaptiveTopBar
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogo
import com.etologic.mahjongtournamentsuite.presentation.components.LocalAppLogoOnDark
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenTransitions
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.app_logo
import mahjongtournamentsuite.playerapp.generated.resources.app_logo_dark
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** Temporary: records the frames of the entrance animations for a GIF. Not merged. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class, InternalComposeUiApi::class)
class EntranceRecordingTest {
    private var frame = 0

    private fun ComposeUiTest.capture(dir: File, millis: Int) {
        repeat(millis / FrameMillis) {
            mainClock.advanceTimeBy(FrameMillis.toLong())
            val image = onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage()
            ImageIO.write(image, "png", File(dir, "%04d.png".format(frame++)))
        }
    }

    private fun ComposeUiTest.waitText(text: String) {
        repeat(300) {
            if (onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()) return
            mainClock.advanceTimeBy(16)
            Thread.sleep(5)
        }
    }

    private fun ComposeUiTest.tap(text: String) {
        val matcher = hasText(text, substring = true, ignoreCase = true) and hasClickAction()
        waitText(text)
        onAllNodes(matcher).onFirst().performClick()
    }

    private fun record(name: String, width: Int, height: Int, dark: Boolean) {
        val dir = File("build/outputs/roborazzi/entrance/$name").apply { deleteRecursively(); mkdirs() }
        frame = 0
        Dispatchers.setMain(Dispatchers.Unconfined)
        runDesktopComposeUiTest(width * 2, height * 2) {
            lateinit var nav: NavHostController
            mainClock.autoAdvance = false
            setContent {
                val koin = remember { koinApplication { modules(playerModules()) }.koin }
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    KoinContext(koin) {
                        CompositionLocalProvider(
                            LocalThemeController provides ThemeController(if (dark) ThemePreference.Dark else ThemePreference.Light, dark, {}),
                            LocalSystemTheme provides if (dark) SystemTheme.Dark else SystemTheme.Light,
                            LocalAppLogo provides painterResource(Res.drawable.app_logo),
                            LocalAppLogoOnDark provides painterResource(Res.drawable.app_logo_dark),
                            LocalAdaptiveTopBar provides true,
                        ) {
                            MtsTheme(useDarkTheme = dark) {
                                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                                    nav = rememberNavController()
                                    NavHost(
                                        nav,
                                        startDestination = TournamentsRoute,
                                        enterTransition = { ScreenTransitions.enter },
                                        exitTransition = { ScreenTransitions.exit },
                                    ) {
                                        composable<TournamentsRoute> { EntranceScope { TournamentsScreen(nav) } }
                                        composable<TournamentRoute> {
                                            val route = it.toRoute<TournamentRoute>()
                                            EntranceScope { TournamentScreen(nav, route.tournamentId) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            capture(dir, 900)
            tap("Madrid Open 2026")
            capture(dir, 1000)
            tap("Ranking")
            capture(dir, 800)
            onAllNodes(isRoot()).onFirst().performTouchInput { swipeUp() }
            capture(dir, 700)
            onAllNodes(isRoot()).onFirst().performTouchInput { swipeDown() }
            capture(dir, 500)
            tap("Players")
            capture(dir, 800)
            tap("Teams")
            capture(dir, 800)
            runOnUiThread { nav.popBackStack() }
            capture(dir, 900)
        }
        Dispatchers.resetMain()
    }

    @Test
    fun phoneLight() = record("phone-light", 412, 915, dark = false)

    @Test
    fun desktopDark() = record("desktop-dark", 1280, 800, dark = true)

    private companion object {
        const val FrameMillis = 20
    }
}
