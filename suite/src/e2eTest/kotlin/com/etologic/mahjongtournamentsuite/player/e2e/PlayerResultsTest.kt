@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.Test

/**
 * What a player sees of the results: its own results round by round with the card to share, the results of another
 * player, the statistics of a team, and the details of every hand of a table. Elena MARTIN (seated@e2e.test) plays the
 * live tournament of the seed in the team Aces.
 */
class PlayerResultsTest : PlayerE2eTest() {
    private fun open() {
        start(E2eAccounts.SEATED, ready = "My tournaments")
        c.openTournament(LIVE, tab = "Tables")
        c.waitForText("Me")
    }

    private fun openMyResults() {
        open()
        c.clickButton("Me")
        c.clickButton("My results")
        c.waitForText("Rank after each round")
    }

    @Test
    fun myResultsShowEveryRoundAndTheCardToShare() = e2e {
        openMyResults()
        listOf("Round", "Table", "Seat", "Points", "Score", "Total points", "Total score", "Rank").forEach { c.waitForText(it) }
        c.waitForText("ELENA MARTIN")
        c.waitForText("EMA 10000029")
        c.waitForText("Share")
    }

    @Test
    fun theTournamentChoiceOpensTheStatisticsOfAllTournaments() = e2e {
        openMyResults()
        // The choice of the tournament, not the title: both show its name.
        c.onAllNodes(hasText(LIVE, substring = true) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        c.clickLastButton("All")
        c.waitForNoText("Rank after each round")
        c.waitForText("Stats")
    }

    @Test
    fun anotherPlayerHasItsResults() = e2e {
        open()
        c.clickButton("Players")
        c.scrollListTo("CARMEN ALVAREZ")
        c.onAllNodes(hasText("CARMEN ALVAREZ") and hasClickAction()).onFirst().performClick()
        c.clickButton("Results")
        c.waitForText("Rank after each round")
        c.waitForText("CARMEN ALVAREZ")
    }

    @Test
    fun aTeamHasItsMembersAndItsStatistics() = e2e {
        open()
        c.clickButton("Teams")
        c.scrollListTo("Aces")
        c.clickButton("Aces")
        listOf("LUCIA DIAZ", "JORGE MARTIN", "LUCIA PEREZ", "ELENA MARTIN").forEach { c.waitForText(it) }
        c.clickLastButton("Stats")
        c.waitForText("The statistics add up the tables of every player of the team.", substring = true)
        c.waitForText("Members")
        listOf("Win rate", "Points", "Score").forEach { c.waitForText(it) }
    }

    @Test
    fun theDetailsOfATableShowEveryHandWithItsPoints() = e2e {
        open()
        c.clickButton("Me")
        c.clickButton("Table 6")
        c.waitForText("Hands")
        c.waitForText("Self-draw")
        c.clickButton("Details")
        // The table of the hands: their number and the points of each seat.
        c.waitForText("#1")
        c.waitForText("+35")
        c.clickButton("Details")
        c.waitForText("Self-draw")
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
    }
}
