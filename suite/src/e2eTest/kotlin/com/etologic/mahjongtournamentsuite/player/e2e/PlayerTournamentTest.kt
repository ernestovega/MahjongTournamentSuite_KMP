@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.pressBack
import com.etologic.mahjongtournamentsuite.e2e.waitForAnyText
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

class PlayerTournamentTest : PlayerE2eTest() {
    private fun open(email: String = E2eAccounts.PLAYER) {
        start(email, ready = "Mine")
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Me")
    }

    @Test
    fun tabsAreShown() = e2e {
        open()
        // A player of the tournament has four tabs (2026-12-09): players and teams are in the ranking, the statistics in Info.
        listOf("Me", "Ranking", "Tables", "Info").forEach { c.waitForText(it) }
    }

    /** The first line of the ranking of the seed: LUCIA DIAZ. The card merges its texts. */
    private val playerLine = hasClickAction() and hasText("LUCIA DIAZ") and !hasSetTextAction()

    @Test
    fun theRankingOpensAPlayerAndBackReturnsToTheRanking() = e2e {
        open()
        c.clickButton("Ranking")
        c.waitForText("Search")
        c.waitUntil(timeoutMillis = 20_000) { c.onAllNodes(playerLine).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(playerLine).onFirst().performClick()
        // The player opens on its own page, with its results, its statistics and its tables.
        c.waitForText("Rank after each round")
        c.waitForNoText("Something went wrong. Please try again.")
        c.clickButton("Back")
        c.waitForText("Search")
        // Back goes to the tournament, on the Ranking tab.
        c.waitForText("Test - Live ongoing tournament")
    }

    /**
     * The back from any tab of the tournament opens its first tab, Me for a player, and only from there it leaves the
     * tournament for the list (Ernesto 27-nov). The top bar arrow leaves at once.
     */
    @Test
    fun backFromAnotherTabOpensMeAndThenTheList() = e2e {
        if (!E2ePlatform.hasSystemBack) return@e2e
        open()
        val meSelected = hasText("Me", ignoreCase = true) and isSelected()
        c.clickButton("Ranking")
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(meSelected).fetchSemanticsNodes().isEmpty() }
        c.pressBack()
        c.waitUntil(timeoutMillis = 10_000) { c.onAllNodes(meSelected).fetchSemanticsNodes().isNotEmpty() }
        c.pressBack()
        c.waitForText("Mine")
    }

    @Test
    fun meShowsTheOwnTableOfTheRoundInPlay() = e2e {
        open()
        // Each own round is a row of Me, and the row of the round in play opens its table.
        c.openOwnTableOfRound(4)
        c.waitForText("Round 4 - Table 5", substring = true)
    }

    @Test
    fun tablesListsEveryTableOfTheRound() = e2e {
        open()
        c.clickButton("Tables")
        c.scrollListTo("Table 1")
        c.waitForText("Table 1")
        c.scrollListTo("Table 5")
    }

    @Test
    fun finishedTablesShowPositionsAndScores() = e2e {
        open()
        c.clickButton("Tables")
        c.scrollListTo("Finished")
        c.waitForText("Finished")
        c.waitForText("Position 1")
    }

    @Test
    fun tableInProgressShowsHandCount() = e2e {
        open()
        c.clickButton("Tables")
        c.scrollListTo("11/16 hands")
        c.waitForText("11/16 hands")
    }

    @Test
    fun rankingTabShowsTheRanking() = e2e {
        open()
        c.clickButton("Ranking")
        c.waitForNoText("No ranking yet")
        // The name of the ranking between its arrows, which are named after the ranking they open.
        listOf("Players", "Teams", "Me").forEach { c.waitForText(it) }
    }

    @Test
    fun teamRankingListsTheTeams() = e2e {
        open()
        c.clickButton("Ranking")
        c.clickButton("Teams")
        c.waitForText("Aces")
    }

    @Test
    fun infoTabShowsVenueAndAgenda() = e2e {
        open()
        c.clickButton("Info")
        c.waitForText("Eskalerria", substring = true)
        c.waitForText("Registration and breakfast")
    }

    @Test
    fun theStatisticsOfTheTournamentOpenFromInfo() = e2e {
        open()
        c.clickButton("Info")
        c.scrollListTo("Tournament statistics")
        c.clickButton("Tournament statistics")
        c.waitForNoText("Something went wrong. Please try again.")
    }

    @Test
    fun backReturnsToMyTournaments() = e2e {
        open()
        c.clickButton("Back")
        // The list keeps its scroll position, so the filters above the cards can be out of view. The cards show, with the
        // stamp of the own tournament in capitals.
        c.waitForAnyText("Playing", "Played")
        // "Ranking" is also the name of the place line on the cards, so the test looks for the Tables tab.
        c.assertNoText("Tables")
    }

    @Test
    fun tournamentTitleIsShown() = e2e {
        open()
        c.waitForText("Test - Live ongoing tournament")
    }

    @Test
    fun waitingPlayerOpensTheTournament() = e2e {
        open(E2eAccounts.WAITING)
        c.waitForText("Tables")
    }

    @Test
    fun donePlayerOpensTheTournament() = e2e {
        open(E2eAccounts.DONE)
        c.waitForText("Tables")
    }
}
