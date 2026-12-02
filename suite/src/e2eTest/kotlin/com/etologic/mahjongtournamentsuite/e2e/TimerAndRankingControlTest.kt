@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Timer Control, Ranking Control and QR Control: on the desktop and the web the Timer, the ranking and the QR open a
 * control screen, and the projections, without buttons, open from there. On a phone and a tablet each one keeps its own
 * buttons instead (RankingAndTimerTest), so these tests end at once there.
 */
class TimerAndRankingControlTest : AdminE2eTest() {
    @AfterTest
    fun restoreClocks() = onlyWithBackend { E2eApi.reset(UPCOMING_ID) }

    /** Opens a control screen of [tournament] with [button]. False where the app has no control screens. */
    private fun openControl(button: String, tournament: String = UPCOMING): Boolean {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreen()
        c.waitForAnyText("Timer", "Timer Control")
        if (!c.isOnScreen("Timer Control")) return false
        c.clickButton(button)
        return true
    }

    @Test
    fun timerControlSaysThatTheTimerIsNotProjectedYet() = e2e {
        if (!openControl("Timer Control")) return@e2e
        c.waitForText("Timer control")
        c.waitForText("The Timer is not projected")
        c.waitForText("Open projection")
        c.waitForText("Round 1")
    }

    @Test
    fun theProjectionOfTheTimerWaitsForTheGong() = e2e {
        if (!openControl("Timer Control")) return@e2e
        c.waitForText("The Timer is not projected")
        c.clickLastButton("Open projection")
        // The projection, over the control here: the round, its time and the gong to start it.
        c.waitForText("Start timer")
        c.waitForText("2:00:00")
    }

    @Test
    fun startOnTheControlStartsTheRoundOnTheServer() = e2e {
        if (!openControl("Timer Control")) return@e2e
        c.waitForText("Timer control")
        c.clickButton("Start")
        c.waitForText("Pause timer")
        val clocks = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/round-clocks", null).json().getJSONArray("roundClocks")
        check(clocks.length() == 1 && clocks.getJSONObject(0).getInt("roundId") == 1) { "Round 1 has no clock: $clocks" }
        c.clickButton("Stop the round")
        c.waitForText("Stop the round?")
        c.clickButton("Cancel")
        c.waitForNoText("Stop the round?")
        c.waitForText("Pause timer")
    }

    @Test
    fun theAlertsOfTheTimerAreOnlyTheOnesThatTheTournamentCounts() = e2e {
        // This tournament counts the highest hands, the biggest payouts and the best table scores, not the chicken hands.
        if (!openControl("Timer Control", LAST_TABLE)) return@e2e
        c.scrollListTo("Alerts on screen")
        c.scrollListTo("New highest hand of the tournament")
        c.scrollListTo("New biggest payout of the tournament (what the others pay)")
        c.scrollListTo("New best table score of the tournament (when the table closes)")
        c.assertNoText("Every chicken hand")
    }

    @Test
    fun backFromTimerControlReturnsToTheTournament() = e2e {
        if (!openControl("Timer Control")) return@e2e
        c.waitForText("Timer control")
        c.clickButton("Back")
        c.waitForTournamentScreen()
    }

    @Test
    fun rankingControlSaysThatTheRankingIsNotProjectedYet() = e2e {
        if (!openControl("Ranking Control", LIVE)) return@e2e
        c.waitForText("Projected ranking control")
        c.waitForText("The projected ranking is not open")
        c.waitForText("Open projection")
        listOf("Hide the last round from players", "Rows per screen", "Seconds per page").forEach { c.scrollListTo(it) }
    }

    @Test
    fun theProjectionOfTheRankingShowsThePlayers() = e2e {
        if (!openControl("Ranking Control", LIVE)) return@e2e
        c.waitForText("The projected ranking is not open")
        c.clickLastButton("Open projection")
        // Each row below the top 3 says "NAME · team".
        c.waitForText("Jade", substring = true)
    }

    @Test
    fun qrControlSaysThatTheQrIsNotProjectedYet() = e2e {
        if (!openControl("QR", LIVE)) return@e2e
        c.waitForText("QR Control")
        c.waitForText("The QR is not projected")
        c.waitForText("Open projection")
    }

    private companion object {
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
        const val LIVE = "Test - Live ongoing tournament"
        const val LAST_TABLE = "Test - One table left, broken logo, chicken hands off"
    }
}
