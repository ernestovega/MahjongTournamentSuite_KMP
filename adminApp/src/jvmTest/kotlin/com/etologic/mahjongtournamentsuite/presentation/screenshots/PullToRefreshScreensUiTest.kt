package com.etologic.mahjongtournamentsuite.presentation.screenshots

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPullToRefreshEnabled
import com.etologic.mahjongtournamentsuite.presentation.components.PULL_TO_REFRESH_INDICATOR_TAG
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayerBaseScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayersScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TournamentsScreen
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** The tournament list counts how it is read: a pull reads it again with [RefreshMode.FORCE]. */
private class CountingTournaments : ScreenshotTournamentRepository() {
    val modes = mutableListOf<RefreshMode>()

    override suspend fun listTournaments(refreshMode: RefreshMode): AppResult<List<Tournament>> {
        modes += refreshMode
        return super.listTournaments(refreshMode)
    }
}

/**
 * Pulling the lists of the admin app down loads them again. The images of the pull go to
 * build/outputs/pull-to-refresh/, for the review of the design.
 */
@OptIn(ExperimentalTestApi::class)
class PullToRefreshScreensUiTest {
    private fun pull(
        name: String,
        tournaments: ScreenshotTournamentRepository = ScreenshotTournamentRepository(),
        ready: ComposeUiTest.() -> Unit,
        /** Where the finger goes down: on the list, at its top. */
        startY: Float = 300f,
        content: @Composable (NavHostController) -> Unit,
    ) = runDesktopComposeUiTest(412, 915) {
        setContent {
            AdminFrame({ adminModules(tournaments = tournaments) }, dark = false) { nav ->
                CompositionLocalProvider(LocalPullToRefreshEnabled provides true) { TrackedScreen(name) { content(nav) } }
            }
        }
        ready()
        waitForIdle()
        // A finger goes down near the top of the list and pulls, without letting go.
        onRoot().performTouchInput {
            down(center.copy(y = startY))
            repeat(20) { moveBy(Offset(0f, 12f), delayMillis = 16) }
        }
        waitForIdle()
        save("$name-pulling")
        onNodeWithTag(PULL_TO_REFRESH_INDICATOR_TAG).assertIsDisplayed()
        onRoot().performTouchInput { up() }
        waitForIdle()
    }

    private fun ComposeUiTest.save(name: String) {
        val file = File("build/outputs/pull-to-refresh/$name.png").apply { parentFile.mkdirs() }
        ImageIO.write(onAllNodes(isRoot()).onFirst().captureToImage().toAwtImage(), "png", file)
    }

    @Test
    fun theListOfTournamentsLoadsAgain() {
        val tournaments = CountingTournaments()
        pull("admin-tournaments", tournaments, ready = { waitForText("Madrid Open 2026") }) { nav -> TournamentsScreen(nav) }
        val forced = tournaments.modes.count { it == RefreshMode.FORCE }
        assertTrue(forced >= 1, "The pull read the list again: ${tournaments.modes}")
    }

    @Test
    fun thePlayersOfATournamentLoadAgain() = pull("admin-players", ready = { waitForText("04010001", substring = true) }) { nav -> PlayersScreen(nav, ONGOING) }

    @Test
    fun thePlayerBaseLoadsAgain() = pull("admin-player-base", ready = { waitForText("FREJA NIELSEN", substring = true) }, startY = 520f) { nav -> PlayerBaseScreen(nav) }
}
