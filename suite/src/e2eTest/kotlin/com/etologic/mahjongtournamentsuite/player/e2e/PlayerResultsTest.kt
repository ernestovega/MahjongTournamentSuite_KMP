@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.waitForInfoTip
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

/**
 * What a player sees of the results: its own results round by round with the card to share, the results of another
 * player, the statistics of a team, and the details of every hand of a table. Elena MARTIN (seated@e2e.test) plays the
 * live tournament of the seed in the team Aces.
 */
class PlayerResultsTest : PlayerE2eTest() {
    private fun open() {
        start(E2eAccounts.SEATED, ready = "Mine")
        c.openTournament(LIVE)
        c.waitForText("Me")
    }

    private fun openMyResults() {
        open()
        // The own page is the tab Stats (2026-12-17).
        c.openOwnPage()
        c.waitForText("RANK EVOLUTION")
    }

    /** Me shows every own round in one table, each row opens its table, and Share is in its header (2026-12-17). */
    @Test
    fun meShowsEveryRoundAndEachRowOpensItsTable() = e2e {
        open()
        listOf("Round", "Table", "Seat", "Points", "Score", "Total points", "Total score", "Rank").forEach { c.waitForText(it) }
        // The card on screen is "My results", without the name of the player, which only the shared image has.
        c.waitForText("My results")
        c.onNodeWithTag("share-summary").assertExists()
        c.onNodeWithTag("results-row-1").performSemanticsAction(SemanticsActions.OnClick)
        c.waitForText("Hands")
    }

    @Test
    fun myResultsShowEveryRoundAndTheCardToShare() = e2e {
        openMyResults()
        // The table of every round opens from the floating "Share my results", in a preview with its Share (2026-12-15).
        c.clickButton("Share my results")
        listOf("Round", "Table", "Seat", "Points", "Score", "Total points", "Total score", "Rank").forEach { c.waitForText(it) }
        c.waitForText("ELENA MARTIN")
        c.waitForText("EMA 10000029")
        c.waitForText("Share")
    }

    @Test
    fun theButtonOfAllTheTournamentsOpensTheirStatistics() = e2e {
        openMyResults()
        c.scrollListTo("See all tournaments stats")
        c.clickButton("See all tournaments stats")
        // Since 18-dic-2026 the statistics of every tournament follow those of this one in the same page, under their
        // title, in place of the button.
        c.waitUntil(timeoutMillis = 45_000) { c.onAllNodes(hasTestTag("player-all-tournaments-title")).fetchSemanticsNodes().isNotEmpty() }
        c.waitForNoText("See all tournaments stats")
    }

    @Test
    fun anotherPlayerHasItsResults() = e2e {
        open()
        // The other players are in the ranking. Their page shows their results first.
        c.clickButton("Ranking")
        c.scrollListTo("CARMEN ALVAREZ")
        c.onAllNodes(hasText("CARMEN ALVAREZ") and hasClickAction()).onFirst().performClick()
        c.waitForText("RANK EVOLUTION")
        c.waitForText("CARMEN ALVAREZ")
    }

    @Test
    fun aTeamHasItsMembersAndItsStatistics() = e2e {
        open()
        // The teams are the next ranking, after the arrow named after them. A team opens its own page.
        c.clickButton("Ranking")
        c.clickButton("Teams")
        c.scrollListTo("Aces")
        c.clickButton("Aces")
        listOf("LUCIA DIAZ", "JORGE MARTIN", "LUCIA PEREZ", "ELENA MARTIN").forEach {
            c.scrollListTo(it)
            c.waitForText(it)
        }
        c.waitForInfoTip("The statistics add up the tables of every player of the team.", substring = true)
        c.waitForText("Members")
        listOf("Win rate", "Points", "Score").forEach { c.waitForText(it) }
    }

    @Test
    fun theDetailsOfATableShowEveryHandWithItsPoints() = e2e {
        open()
        // The tables of the player are at the end of the own page.
        c.openOwnPage()
        // The card "Tables" shows one round at a time, behind its round tabs (2026-12-15).
        c.openTableOfTablesCard("Table 6")
        c.waitForText("Hands")
        // "Self-draw"
        c.waitForText("Self-draw", substring = true)
        c.clickButton("Details")
        // The table of the hands: their number and the points of each seat.
        c.waitForText("#1")
        c.waitForText("+35")
        c.clickButton("Details")
        c.waitForText("Self-draw", substring = true)
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
    }
}
