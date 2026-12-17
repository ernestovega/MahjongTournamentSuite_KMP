package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.player.PLAYER_ALL_TOURNAMENTS_TAG
import com.etologic.mahjongtournamentsuite.player.PLAYER_ALL_TOURNAMENTS_TITLE_TAG
import com.etologic.mahjongtournamentsuite.player.PLAYER_TOURNAMENT_TITLE_TAG
import com.etologic.mahjongtournamentsuite.player.RESULTS_SHARE_DIALOG_TAG
import com.etologic.mahjongtournamentsuite.player.SHARE_RESULTS_FAB_TAG
import com.etologic.mahjongtournamentsuite.player.TableRoute
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerScreen
import com.etologic.mahjongtournamentsuite.presentation.components.roundTabTag
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import kotlin.test.Test

/** The screen of a player: a player that the tournament no longer has, a tap on a table and the statistics of all the tournaments. */
@OptIn(ExperimentalTestApi::class)
class TournamentPlayerScreenUiTest {
    private fun ComposeUiTest.show(content: @Composable (NavHostController) -> Unit) = setContent {
        PlayerFrame(
            modules = { playerModules() },
            dark = false,
            destinations = {
                composable<TableRoute> { Text("Table ${it.toRoute<TableRoute>().roundId}-${it.toRoute<TableRoute>().tableId}") }
                composable<TournamentPlayerRoute> { Text("Player in ${it.toRoute<TournamentPlayerRoute>().tournamentId}") }
            },
            content = content,
        )
    }

    @Test
    fun aPlayerThatTheTournamentNoLongerHasSaysSo() = runComposeUiTest {
        show { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 99)) }
        waitForText(playerText("tables_player_empty_message"))
    }

    @Test
    fun aTapOnATableOpensIt() = runComposeUiTest {
        show { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }
        waitForText("EMA 04010001", substring = true)
        // The card of the tables, at the end of the page of the player, shows one round at a time.
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(roundTabTag(1)).fetchSemanticsNodes().isNotEmpty() }
        // The page opens at its top, so what it scrolls to ends at the bottom edge, under the floating button: their
        // click actions.
        onNodeWithTag(roundTabTag(1)).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasClickAction() and hasText("Round 1 - Table 1", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasClickAction() and hasText("Round 1 - Table 1", substring = true)).onFirst().performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForText("Table 1-1")
    }

    /**
     * The name of the tournament heads the page. The button at the end shows the statistics of every tournament of the
     * player under those of this one, with the title "All tournaments", in place of the button.
     */
    @Test
    fun theButtonOfAllTheTournamentsShowsTheirStatistics() = runComposeUiTest {
        show { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }
        waitForText("EMA 04010001", substring = true)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(PLAYER_ALL_TOURNAMENTS_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(PLAYER_TOURNAMENT_TITLE_TAG).assertTextEquals(ScreenshotData.tournament(ONGOING).name)
        onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TITLE_TAG).assertDoesNotExist()
        onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TAG).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        waitForText(uiText("stat_tournaments"))
        onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TITLE_TAG).assertTextEquals(uiText("stats_all_tournaments"))
        onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TAG).assertDoesNotExist()
        // The statistics of this tournament stay above.
        onNodeWithTag(PLAYER_TOURNAMENT_TITLE_TAG).assertExists()
    }

    /** The floating button "Share my results" opens the preview of the rounds of the player, with its Share button. */
    @Test
    fun theFloatingButtonOpensTheResultsToShare() = runComposeUiTest {
        show { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }
        waitForText("EMA 04010001", substring = true)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(SHARE_RESULTS_FAB_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(SHARE_RESULTS_FAB_TAG).performClick()
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(RESULTS_SHARE_DIALOG_TAG).fetchSemanticsNodes().isNotEmpty() }
        waitForText(uiText("summary_place_chart").uppercase(), substring = true)
    }
}
