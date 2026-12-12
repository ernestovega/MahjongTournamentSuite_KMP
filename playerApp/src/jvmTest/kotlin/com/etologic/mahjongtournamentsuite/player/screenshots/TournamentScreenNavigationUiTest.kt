package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.player.RANKING_KIND_CHOICE_TAG
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentTeamRoute
import com.etologic.mahjongtournamentsuite.player.TournamentTeamScreen
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import kotlin.test.Test

/** A tap on a player or a team of the ranking opens its page, and a player of a team page opens the page of that player. */
@OptIn(ExperimentalTestApi::class)
class TournamentScreenNavigationUiTest {
    private fun ComposeUiTest.show(content: @Composable (NavHostController) -> Unit = { nav -> TournamentScreen(nav, ONGOING) }) {
        setContent {
            PlayerFrame(
                modules = { playerModules() },
                dark = false,
                destinations = {
                    composable<TournamentPlayerRoute> {
                        val route = it.toRoute<TournamentPlayerRoute>()
                        Text("Player ${route.slotId} page")
                    }
                    composable<TournamentTeamRoute> {
                        val route = it.toRoute<TournamentTeamRoute>()
                        Text("Team ${route.teamId} page")
                    }
                },
                content = content,
            )
        }
        waitForText("Madrid Open 2026", substring = true)
    }

    private fun ComposeUiTest.tap(text: String) {
        val matcher = hasText(text, substring = true, ignoreCase = true) and hasClickAction()
        waitUntil(timeoutMillis = 10_000) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        // The tables of a team page are below the window: they scroll into view first. The tabs do not scroll.
        onAllNodes(matcher).onFirst().apply { runCatching { performScrollTo() } }.performClick()
        waitForIdle()
    }

    @Test
    fun aPlayerOfTheRankingOpensItsScreen() = runComposeUiTest {
        show()
        tap("Ranking")
        // The first line of the ranking: the lines further down are not drawn until the list scrolls.
        tap("Jonas Becker")
        waitForText("Player ", substring = true)
    }

    @Test
    fun aTeamOfTheRankingOpensItsPage() = runComposeUiTest {
        show()
        tap("Ranking")
        // The list of the rankings goes to the teams.
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(RANKING_KIND_CHOICE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(RANKING_KIND_CHOICE_TAG).performClick()
        waitForIdle()
        onAllNodesWithText("Teams").onLast().performClick()
        waitForIdle()
        tap("Red Dragons")
        waitForText("Team ", substring = true)
    }

    @Test
    fun aPlayerOfATeamOpensItsScreen() = runComposeUiTest {
        show { nav -> TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 1)) }
        waitForText(playerText("team_members"))
        tap("Lucía Martín")
        waitForText("Player ", substring = true)
    }
}
