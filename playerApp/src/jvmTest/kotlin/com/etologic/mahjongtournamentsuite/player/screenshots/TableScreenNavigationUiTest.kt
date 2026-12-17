package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.material3.Text
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.player.TableScreen
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import kotlin.test.Test

/** The server gives table 1 of round 1 changed by [change]. */
private class ChangedTable(private val change: (Pair<TableState, List<TableHand>>) -> Pair<TableState, List<TableHand>>) : ScreenshotTournamentRepository() {
    private fun table(tournamentId: String, roundId: Int, tableId: Int) = ScreenshotData.table(tournamentId, roundId, tableId).let { if (roundId == 1 && tableId == 1) change(it) else it }

    override suspend fun getTableWithHands(tournamentId: String, roundId: Int, tableId: Int, refreshMode: RefreshMode) = AppResult.Success(table(tournamentId, roundId, tableId))

    override suspend fun getRoundTablesWithHands(tournamentId: String, roundId: Int, refreshMode: RefreshMode) = AppResult.Success((1..4).map { table(tournamentId, roundId, it) })

    override suspend fun getAllTablesWithHands(tournamentId: String, refreshMode: RefreshMode) = AppResult.Success((1..4).flatMap { round -> (1..4).map { table(tournamentId, round, it) } })
}

/** A tap on a player of a finished table opens the screen of that player. */
@OptIn(ExperimentalTestApi::class)
class TableScreenNavigationUiTest {
    private fun ComposeUiTest.show(roundId: Int, tournaments: TournamentRepository = ScreenshotTournamentRepository()) {
        setContent {
            PlayerFrame(
                modules = { playerModules(tournaments = tournaments) },
                dark = false,
                destinations = {
                    composable<TournamentPlayerRoute> { Text("Player ${it.toRoute<TournamentPlayerRoute>().slotId}") }
                },
            ) { nav -> TableScreen(nav, ONGOING, roundId = roundId, tableId = 1) }
        }
    }

    private fun ComposeUiTest.tap(text: String) {
        val matcher = hasText(text, substring = true, ignoreCase = true) and hasClickAction()
        waitUntil(timeoutMillis = 10_000) { onAllNodes(matcher).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(matcher).onFirst().performClick()
        waitForIdle()
    }

    @Test
    fun aPlayerOfAFinishedTableOpensItsScreen() = runComposeUiTest {
        show(roundId = 1)
        tap("Jonas Becker")
        waitForText("Player ", substring = true)
    }

    @Test
    fun aTableWithItsResultsHiddenSaysSo() = runComposeUiTest {
        show(roundId = 1, tournaments = ChangedTable { (table, hands) -> table.copy(resultsHidden = true) to hands })
        waitForText("Results hidden until the prize giving")
    }

    @Test
    fun aTableWithoutHandsSaysSo() = runComposeUiTest {
        show(roundId = 1, tournaments = ChangedTable { (table, _) -> table to emptyList() })
        waitForText("No hands yet")
    }
}
