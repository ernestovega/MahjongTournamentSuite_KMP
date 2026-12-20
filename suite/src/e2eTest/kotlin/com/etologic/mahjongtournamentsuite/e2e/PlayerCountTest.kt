@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Number of players (Players > Number of players): whole tables leave or come before the tournament starts. The tests
 * stop before the new draw, so the seed stays as it is; the web tests make a whole draw.
 */
class PlayerCountTest : AdminE2eTest() {
    // Other tests change the players of this tournament (a test that fails halfway cannot undo it): start from the seed.
    @BeforeTest
    fun freshData() = onlyWithBackend { E2eApi.reset(UPCOMING_ID) }

    private fun openPlayerCount() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(UPCOMING)
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        val direct = c.onAllNodes(hasText("Number of players") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        if (direct) c.clickButton("Number of players") else c.clickMoreMenuButton("Number of players")
        c.waitForText("Now: 28 players, 7 tables per round.")
    }

    private fun mark(vararg numbers: Int) = numbers.forEach {
        // The list of the people is a short scroll inside the screen, partly under the buttons. A touch there can reach
        // the system and not the row, so the row gets its click action: once, as a second press would unmark it.
        c.scrollListTo("#$it · ", substring = true)
        val row = c.onAllNodes(hasText("#$it · ", substring = true) and hasClickAction()).onFirst()
        runCatching { row.performScrollTo() }
        row.performSemanticsAction(SemanticsActions.OnClick)
        c.waitForIdle()
    }

    @Test
    fun theScreenSaysHowManyPlayersThereAreAndAsksWhoLeaves() = e2e {
        openPlayerCount()
        c.waitForText("Who leaves or comes")
        c.waitForText("Mark the people who leave, in groups of 4.")
        c.waitForText("Who comes?")
    }

    @Test
    fun peopleLeaveOnlyInGroupsOfFour() = e2e {
        openPlayerCount()
        mark(1)
        c.waitForText("Marked: 1. Mark 3 more", substring = true)
        mark(2, 3, 4)
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
    }

    @Test
    fun theReviewSaysWhatChangesAndBackGoesToTheChoice() = e2e {
        openPlayerCount()
        mark(1, 2, 3, 4)
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
        c.clickButton("Continue")
        c.waitForText("Make a new draw?")
        c.waitForText("From 28 to 24 players")
        c.waitForText("The tables of all 5 rounds. They are drawn again.")
        c.waitForText("#1 · RAUL RUIZ")
        c.waitForText("Make the new draw")
        c.clickButton("Back")
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
    }

    @Test
    fun anAddedTableTakesAwayTheMarks() = e2e {
        openPlayerCount()
        c.clickButton("Add a table")
        c.waitForText("Tables added: 1")
        c.waitForText("To mark who leaves, first take away the tables added.", substring = true)
        c.clickButton("Take away a table")
        c.waitForText("Tables added: 0")
    }

    @Test
    fun cancelLeavesTheTournamentAsItWas() = e2e {
        openPlayerCount()
        mark(1)
        c.clickButton("Cancel")
        c.waitForText("Tournament players")
    }

    @Test
    fun aFinishedTournamentCannotChangeItsPlayers() = e2e {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament("Test - Draws and penalties")
        c.waitForTournamentScreen()
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        val direct = c.onAllNodes(hasText("Number of players") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        if (direct) c.clickButton("Number of players") else c.clickMoreMenuButton("Number of players")
        c.waitForText("The number of players cannot change")
        c.waitForText("The tournament is finished.", substring = true)
    }

    private companion object {
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
