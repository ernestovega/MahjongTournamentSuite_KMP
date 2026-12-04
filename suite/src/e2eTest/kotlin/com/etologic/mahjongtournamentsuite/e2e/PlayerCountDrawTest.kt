@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Number of players up to the new draw: tables that leave or come, the teams that people leave, the last question and
 * the new draw itself. The team tournament of the seed that has not started gets its data back at the end.
 */
class PlayerCountDrawTest : AdminE2eTest() {
    /** A draw of an earlier test can still be saving when its reset runs: each test starts from the seed. */
    @BeforeTest
    fun freshData() = onlyWithBackend { E2eApi.reset(UPCOMING_ID) }

    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(UPCOMING_ID) }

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
        c.scrollListTo("#$it · ", substring = true)
        val row = c.onAllNodes(hasText("#$it · ", substring = true) and hasClickAction()).onFirst()
        runCatching { row.performScrollTo() }
        row.performSemanticsAction(SemanticsActions.OnClick)
        c.waitForIdle()
    }

    private fun players() = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/players").json().getJSONArray("players").length()

    private fun makeTheNewDraw() {
        c.scrollListTo("Make the new draw")
        c.clickButton("Make the new draw")
        c.waitForText("The tables of every round are drawn again.", substring = true)
        c.onNodeWithTag("playerCountSureButton").performClick()
    }

    @Test
    fun aWholeTeamLeavesAndTheNewDrawHasFewerPlayers() = e2e {
        openPlayerCount()
        mark(1, 2, 3, 4)
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
        c.clickButton("Continue")
        c.waitForText("From 28 to 24 players")
        makeTheNewDraw()
        c.waitUntil(timeoutMillis = 120_000) { players() == 24 }
        c.waitForText("Done", timeoutMs = 60_000)
    }

    @Test
    fun cancelOfTheLastQuestionMakesNoDraw() = e2e {
        openPlayerCount()
        mark(1, 2, 3, 4)
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
        c.clickButton("Continue")
        c.scrollListTo("Make the new draw")
        c.clickButton("Make the new draw")
        c.waitForText("Make a new draw?")
        c.clickLastButton("Cancel")
        // The page of the review has the same title as the question: the text of the question goes.
        c.waitForNoText("The tables of every round are drawn again.", substring = true)
        c.waitForText("From 28 to 24 players")
        check(players() == 28) { "Cancel changed the players" }
    }

    @Test
    fun anAddedTableMakesADrawWithMorePlayers() = e2e {
        openPlayerCount()
        c.clickButton("Add a table")
        c.waitForText("Tables added: 1")
        c.scrollListTo("Continue")
        c.clickButton("Continue")
        c.waitForText("From 28 to 32 players")
        makeTheNewDraw()
        c.waitUntil(timeoutMillis = 120_000) { players() == 32 }
    }

    @Test
    fun peopleOfFourTeamsLeaveAndTheTeamsAreCompletedAgain() = e2e {
        openPlayerCount()
        mark(1, 5, 9, 13)
        c.scrollListTo("Marked: 4. Tables that leave: 1.")
        c.clickButton("Continue")
        c.waitForText("Reorganize the teams")
        c.waitForText("Incomplete teams: 4.")
        E2ePlatform.sleep(700)
        c.onNodeWithTag("playerCountPropose").performClick()
        c.waitForText("Every team has 4 players.")
        E2ePlatform.sleep(700)
        c.onNodeWithTag("playerCountTeamsReset").performClick()
        c.waitForText("Incomplete teams: 4.")
        E2ePlatform.sleep(700)
        c.onNodeWithTag("playerCountPropose").performClick()
        c.waitForText("Every team has 4 players.")
        c.scrollListTo("Continue")
        c.clickButton("Continue")
        c.waitForText("From 28 to 24 players")
        c.waitForText("The people who change team:", substring = true)
    }

    private companion object {
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
