@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.json.JSONArray
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Round control, the plan B of the Timer: in the card of the rounds of the tournament (30-nov, folded by default) an
 * admin decides by hand what the players can do and marks tables as completed or in play. The clock of a round runs
 * from Timer Control.
 */
class RoundControlTest : AdminE2eTest() {
    private fun openRoundControl(tournament: String = LIVE) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForText("Players & results")
        c.clickButton("Round control")
        c.waitForText("What the players can do")
    }

    private fun controls(tournamentId: String): JSONArray = E2eApi.call("GET", "/public/tournaments/$tournamentId/round-clocks", null).json().getJSONArray("roundControls")

    private fun clocks(tournamentId: String): JSONArray = E2eApi.call("GET", "/public/tournaments/$tournamentId/round-clocks", null).json().getJSONArray("roundClocks")

    // One sign-in for the whole test: the polls below would pass the limit of sign-ins per minute.
    private val adminToken by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

    private fun isCompleted(round: Int, table: Int): Boolean = E2eApi.call("GET", "/tournaments/$LIVE_ID/tables/$round/$table", adminToken).json()
        .getJSONObject("table").getBoolean("isCompleted")

    private fun click(tag: String) {
        c.onNodeWithTag(tag).performScrollTo().performClick()
        c.waitForIdle()
    }

    private fun waitSelected(tag: String) = c.waitUntil(timeoutMillis = SERVER_WAIT_MS) {
        runCatching { c.onNodeWithTag(tag).assertIsSelected().assertIsEnabled() }.isSuccess
    }

    @Test
    fun roundControlOpensOnTheRoundInPlayWithItsTables() = e2e {
        openRoundControl()
        // Round 4 of the live tournament runs, so the tournament opens on it, and Round control shows its tables.
        c.waitForText("Round 4")
        c.waitForText("Table 1")
        c.onNodeWithTag("hands_auto").assertIsSelected()
        c.onNodeWithTag("seats_auto").assertIsSelected()
    }

    @Test
    fun closingTheHandEntryReachesTheServerAndFollowTheClockUndoesIt() = e2e {
        openRoundControl()
        click("hands_closed")
        c.waitForText("This round is in manual mode", substring = true)
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) {
            val list = controls(LIVE_ID)
            (0 until list.length()).any { list.getJSONObject(it).let { control -> control.getInt("roundId") == 4 && control.getString("hands") == "closed" } }
        }

        click("hands_auto")
        c.waitForNoText("This round is in manual mode", substring = true)
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { controls(LIVE_ID).length() == 0 }
    }

    @Test
    fun aTableTakesItsOwnModeOnTheServer() = e2e {
        openRoundControl()
        click("table_1_closed")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) {
            val list = controls(LIVE_ID)
            (0 until list.length()).any { index ->
                val tables = list.getJSONObject(index).getJSONArray("tables")
                (0 until tables.length()).any { tables.getJSONObject(it).let { t -> t.getInt("tableId") == 1 && t.getString("hands") == "closed" } }
            }
        }
        c.onNodeWithTag("table_1_closed").assertIsSelected()
        c.onNodeWithTag("table_2_auto").assertIsSelected()
    }

    /** Table 5 of round 4 has 11 of its 16 hands done, so it is in play and can be completed and opened again. */
    @Test
    fun completedAndInPlayChangeTheTableLikeTheSwitchOfTheEditor() = e2e {
        openRoundControl()
        check(!isCompleted(4, 5)) { "Table 5 of round 4 should start in play" }
        // The chips act on the mark that the dialog shows, so each press waits until the dialog has the new mark.
        waitSelected("table_5_in_play")
        click("table_5_completed")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { isCompleted(4, 5) }
        waitSelected("table_5_completed")
        click("table_5_in_play")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { !isCompleted(4, 5) }
        waitSelected("table_5_in_play")
    }

    /** Table 1 of round 4 has every hand done. It stays completed, and the dialog says why. */
    @Test
    fun aTableWithEveryHandDoneStaysCompletedAndTheDialogSaysWhy() = e2e {
        openRoundControl()
        check(isCompleted(4, 1)) { "Table 1 of round 4 should start completed" }
        waitSelected("table_1_completed")
        click("table_1_in_play")
        c.waitForText("This table has every hand done, so it stays completed.", substring = true)
        check(isCompleted(4, 1)) { "Table 1 of round 4 opened" }
    }

    /** Timer Control runs the clock of the rounds. Its round chips say "Round N". */
    private fun openTimerControl(tournament: String = LIVE) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForText("Players & results")
        c.clickButton("Timer Control")
        c.waitForText("Timer control")
    }

    @Test
    fun startRunsTheClockOfARound() = e2e {
        openTimerControl(UPCOMING)
        c.waitForText("Not started")
        c.waitForText("2:00:00")
        c.clickButton("Start")
        c.waitForNoText("Not started")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { clocks(UPCOMING_ID).length() == 1 }
        c.waitForText("Stop the round")
    }

    private fun hasClock(round: Int): Boolean {
        val list = clocks(LIVE_ID)
        return (0 until list.length()).any { list.getJSONObject(it).getInt("roundId") == round }
    }

    /** One round at a time: round 5 cannot start while round 4 is in play, and the screen says to stop round 4 first. */
    @Test
    fun aStartWhileTheRoundBeforePlaysIsRefusedAndSaysWhy() = e2e {
        openTimerControl()
        c.waitForText("Running")
        c.clickButton("Round 5")
        c.waitForText("Not started")
        // The screen says it before the Start: the round before plays.
        c.waitForText("Round 4 is in play.", substring = true)
        c.waitForText("Stop it before starting this one.", substring = true)
        check(!hasClock(5)) { "Round 5 started while round 4 played" }
    }

    /**
     * After a Stop the server closes the tables of round 4 with hands. Tables 8 (seats only), 9 and 10 (empty) stay
     * open: the Start of round 5 lists them, and "Close them and start" completes them and starts the round.
     */
    @Test
    fun afterAStopTheStartOfTheNextRoundClosesTheOpenTablesFirst() = e2e {
        openTimerControl()
        c.waitForText("Stop the round")
        c.clickButton("Stop the round")
        c.waitForText("Stop the round?")
        c.clickButton("Stop")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { isCompleted(4, 5) }
        check(!isCompleted(4, 9)) { "Table 9 of round 4 has no hands and should stay open after the Stop" }

        c.clickButton("Round 5")
        c.waitForText("Not started")
        c.clickButton("Start")
        c.waitForText("Start round 5?")
        c.waitForText("Round 4 still has open tables: 8, 9, 10.", substring = true)
        c.clickButton("Close them and start")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { hasClock(5) }
        listOf(8, 9, 10).forEach { table -> check(isCompleted(4, table)) { "Table $table of round 4 is still open" } }
        c.waitForText("Stop the round")
    }

    @Test
    fun anEditorOfTheTournamentHasRoundControl() = e2e {
        // The editors of a tournament also open and close its rounds (tournament.roundControl, docs/user-roles-matrix.md).
        start(E2eAccounts.EDITOR)
        c.openTournament(LIVE)
        c.waitForText("Players & results")
        c.waitForText("Timer Control")
        c.clickButton("Round control")
        c.waitForText("What the players can do")
    }

    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID, UPCOMING_ID) }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val LIVE_ID = "test-live-ongoing"
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
        const val SERVER_WAIT_MS = 20_000L
    }
}
