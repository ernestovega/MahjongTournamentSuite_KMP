@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Ranking Control and Timer Control (30-nov): control screens in the app that run the ranking and the clock. Each one
 * opens its projection in a window of its own (a sheet on iOS), to put it on a second screen.
 */
class RankingAndTimerTest : AdminE2eTest() {
    private fun openRanking(tournament: String = "Test - Live ongoing tournament") {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForText("Players & results")
        c.clickButton("Ranking Control")
        c.waitForText("Projected ranking control")
    }

    @Test
    fun rankingControlShowsItsSettingsBeforeTheProjectionOpens() = e2e {
        openRanking()
        listOf("The projected ranking is not open", "Open projection", "Rows per screen", "Seconds per page", "Organizer logo", "EMA logo")
            .forEach { c.waitForText(it) }
    }

    @Test
    fun rankingControlOfAFinishedTournamentOpens() = e2e {
        openRanking("Test - Draws and penalties")
        c.waitForText("Open projection")
    }

    /** The projection shows over the app in the test (a sheet on iOS). The first three rows hide; the teams below show. */
    @Test
    fun theProjectionListsPlayersWithTeams() = e2e {
        openRanking()
        c.clickButton("Open projection")
        c.waitForText("Jade")
        c.waitForText("Honors")
    }

    @Test
    fun backLeavesTheRankingControl() = e2e {
        openRanking()
        c.clickButton("Back")
        c.waitForText("Players & results")
    }

    /**
     * Timer Control opens from a tournament (30-nov: a control screen that runs the clock, and opens the projection
     * apart). Its round has not started, so it waits for the gong.
     */
    private fun openTimer(account: String = E2eAccounts.ADMIN, tournament: String = UPCOMING) {
        if (account == E2eAccounts.ADMIN) start(account, ready = PROFILE_BUTTON) else start(account)
        c.openTournament(tournament)
        c.waitForText("Players & results")
        c.clickButton("Timer Control")
        c.waitForText("Timer control")
    }

    /** The tournament list opens a Timer Control without a tournament: it lists rounds to pick and waits for no gong. */
    @Test
    fun theTournamentListOpensAnIndependentTimer() = e2e {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.clickButton("Timer Control")
        c.waitForText("Timer control")
        c.waitForText("Round 1")
        c.waitForText("Round 2")
        c.waitForText("2:00:00")
        c.waitForText("Start")
    }

    @Test
    fun timerOfARoundNotStartedWaitsForTheGong() = e2e {
        openTimer()
        listOf("Round 1", "2:00:00", "Not started", "Start", "The round started earlier", "The Timer is not projected", "Open projection")
            .forEach { c.waitForText(it) }
    }

    @Test
    fun playStartsTheRoundOnTheServerAndPauseStopsIt() = e2e {
        openTimer()
        c.waitForText("2:00:00")
        c.clickButton("Start")
        c.waitForText("Running")
        c.waitForText("This is the round in play.")
        // The server keeps the clock: the tournament carries it for every Timer and every player.
        val clocks = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/round-clocks", null).json().getJSONArray("roundClocks")
        check(clocks.length() == 1 && clocks.getJSONObject(0).getInt("roundId") == 1) { "Round 1 has no clock: $clocks" }
        c.clickButton("Pause timer")
        c.waitForNoText("Running")
        c.waitForText("Set time")
    }

    @Test
    fun stopEndsTheRoundOnTheServerAfterAConfirmation() = e2e {
        openTimer()
        c.waitForText("2:00:00")
        // A round that has not started cannot stop.
        c.assertNoText("Stop the round")
        c.clickButton("Start")
        c.waitForText("Running")
        c.clickButton("Stop the round")
        c.waitForText("Stop the round?")
        c.clickButton("Stop")
        c.waitForNoText("Stop the round?")
        c.waitForText("0:00:00")
        c.assertNoText("Stop the round")
        // The clock stays on the server, over: the round counts as played.
        val clock = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/round-clocks", null).json().getJSONArray("roundClocks").getJSONObject(0)
        check(clock.getInt("roundId") == 1 && clock.isNull("pausedAtMs")) { "Round 1 did not stop: $clock" }
    }

    @Test
    fun cancelingTheStopKeepsTheRoundRunning() = e2e {
        openTimer()
        c.clickButton("Start")
        c.waitForText("Running")
        c.clickButton("Stop the round")
        c.clickButton("Cancel")
        c.waitForNoText("Stop the round?")
        c.waitForText("Pause timer")
        c.waitForText("Running")
    }

    @Test
    fun aRoundInPlayOpensWithItsClock() = e2e {
        openTimer(tournament = "Test - Live ongoing tournament")
        // Round 4 of the live tournament started at its planned time, so the Timer opens on it and runs.
        c.waitForText("This is the round in play.")
        c.waitForText("Running")
        c.waitForText("Pause timer")
    }

    @Test
    fun editorCanOpenTheTimer() = e2e {
        openTimer(E2eAccounts.EDITOR, "Test - Live ongoing tournament")
        c.waitForText("Pause timer")
    }

    @AfterTest
    fun restoreClocks() = onlyWithBackend { E2eApi.reset(UPCOMING_ID) }

    private companion object {
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
