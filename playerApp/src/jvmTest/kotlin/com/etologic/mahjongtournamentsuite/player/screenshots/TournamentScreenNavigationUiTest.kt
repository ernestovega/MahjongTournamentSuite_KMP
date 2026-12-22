package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.player.REGISTRATION_ACTION_TAG
import com.etologic.mahjongtournamentsuite.player.REGISTRATION_INFO_CARD_TAG
import com.etologic.mahjongtournamentsuite.player.PlayerSlotStatisticsTab
import com.etologic.mahjongtournamentsuite.player.RANKING_NEXT_TAG
import com.etologic.mahjongtournamentsuite.player.RankingKind
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentTeamRoute
import com.etologic.mahjongtournamentsuite.player.TournamentTeamScreen
import com.etologic.mahjongtournamentsuite.player.chooseRankingKind
import com.etologic.mahjongtournamentsuite.player.rankingKindTabTag
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.UPCOMING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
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
        // The tab of the teams, or on a phone the arrow after the players.
        waitUntil(timeoutMillis = 10_000) {
            onAllNodesWithTag(RANKING_NEXT_TAG).fetchSemanticsNodes().isNotEmpty() ||
                onAllNodesWithTag(rankingKindTabTag(RankingKind.TEAMS)).fetchSemanticsNodes().isNotEmpty()
        }
        chooseRankingKind(RankingKind.TEAMS)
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

    /** A team without members (a number that the tournament no longer has) says that its tables show up later. */
    @Test
    fun aTeamWithoutMembersSaysSo() = runComposeUiTest {
        show { nav -> TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 99)) }
        waitForText("The tables of the members of your team", substring = true)
    }

    /** The page of a team of a tournament that does not load says why, in place of the page. */
    @Test
    fun theTeamOfATournamentThatDoesNotLoadSaysWhy() = runComposeUiTest {
        setContent {
            val failing = object : ScreenshotTournamentRepository() {
                override suspend fun listTournamentPlayers(tournamentId: String, refreshMode: RefreshMode): AppResult<List<TournamentPlayer>> = AppResult.Failure(AppError.Network)
            }
            PlayerFrame(modules = { playerModules(tournaments = failing) }, dark = false) { nav -> TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 1)) }
        }
        waitUntil(timeoutMillis = 10_000) { onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty() }
    }

    /** A player without statistics in the tournament reads so, between the place and the last card. */
    @Test
    fun aPlayerWithoutStatisticsSaysSo() = runComposeUiTest {
        setContent {
            PlayerFrame(modules = { playerModules() }, dark = false) {
                PlayerSlotStatisticsTab(ONGOING, slotId = 99, trailing = { Text("The last card", it) })
            }
        }
        waitForText("This player has no statistics in this tournament yet.")
        waitForText("The last card")
    }

    /** Before the draw the tournament is one page without tabs, and its pink button takes a guest to the form in one tap. */
    @Test
    fun theMainButtonOfThePageOpensTheFormToRegister() = runComposeUiTest {
        setContent {
            PlayerFrame(modules = { playerModules(account = null, tournaments = RegistrationTournamentRepository()) }, dark = false) { nav ->
                TournamentScreen(nav, UPCOMING)
            }
        }
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(REGISTRATION_ACTION_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(REGISTRATION_INFO_CARD_TAG).assertExists()
        onNodeWithTag(REGISTRATION_ACTION_TAG).performClick()
        // The form of the registration, over the page.
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("registration-ema-search").fetchSemanticsNodes().isNotEmpty() }
    }
}
