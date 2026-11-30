@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The ranking board and the timer open in their own window, so they can run on a second screen. On a phone and a tablet
 * (Android and iOS) each one keeps its own buttons; on the desktop and the web they run from Ranking Control and Timer
 * Control instead.
 */
class RankingAndTimerTest : AdminE2eTest() {
    private fun openRanking(tournament: String = "Test - Live ongoing tournament") {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreen()
        c.clickButton("Ranking")
    }

    @Test
    fun rankingShowsPagesAndControls() = e2e {
        openRanking()
        listOf("Start automatic paging", "Previous ranking list", "Next ranking list", "Use a longer page interval")
            .forEach { c.waitForText(it) }
        c.waitForText("1 / ", substring = true)
    }

    @Test
    fun rankingListsPlayersWithTeams() = e2e {
        openRanking()
        // The first three rows hide until the organizer shows them. Each row below says "NAME · team".
        c.waitForText("Jade", substring = true)
        c.waitForText("Honors", substring = true)
    }

    @Test
    fun nextAndPreviousPageChangeThePageNumber() = e2e {
        openRanking()
        c.waitForText("1 / ", substring = true)
        c.clickButton("Next ranking list")
        c.waitForText("2 / ", substring = true)
        c.clickButton("Previous ranking list")
        c.waitForText("1 / ", substring = true)
    }

    /** The rows of each list fit the screen by themselves, so the organizer sets only how long each page stays. */
    @Test
    fun aLongerIntervalKeepsEachPageLonger() = e2e {
        openRanking()
        c.waitForText("7 s")
        c.clickButton("Use a longer page interval")
        c.waitForText("8 s")
    }

    @Test
    fun automaticPagingCanStart() = e2e {
        openRanking()
        c.clickButton("Start automatic paging")
        c.waitForNoText("Start automatic paging")
    }

    @Test
    fun rankingOfFinishedTournamentOpens() = e2e {
        openRanking("Test - Draws and penalties")
        c.waitForText("Start automatic paging")
    }

    /** The Timer opens from a tournament. Its round has not started, so it waits for the gong. */
    private fun openTimer(account: String = E2eAccounts.ADMIN, tournament: String = UPCOMING) {
        if (account == E2eAccounts.ADMIN) start(account, ready = PROFILE_BUTTON) else start(account)
        c.openTournament(tournament)
        c.waitForTournamentScreen()
        c.clickButton("Timer")
    }

    /** The tournament list opens a Timer without a tournament. It picks its round and never waits for a gong. */
    @Test
    fun theTournamentListOpensAnIndependentTimer() = e2e {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.clickButton("Timer")
        c.waitForText("Round 1")
        c.waitForText("Start timer")
        c.assertNoText("Press Start when the starting gong sounds", substring = true)
        c.clickButton("Increase round")
        c.waitForText("Round 2")
        c.clickButton("Decrease round")
        c.waitForText("Round 1")
    }

    @Test
    fun timerOfARoundNotStartedWaitsForTheGong() = e2e {
        openTimer()
        listOf("Round 1", "2:00:00", "Start timer", "Reset timer", "The round started earlier", "Start")
            .forEach { c.waitForText(it) }
        c.waitForText("Press Start when the starting gong sounds", substring = true)
        // A stopped round lets the administrator pick another round.
        c.waitForText("Increase round")
    }

    @Test
    fun playStartsTheRoundOnTheServerAndPauseStopsIt() = e2e {
        openTimer()
        c.waitForText("2:00:00")
        c.clickButton("Start timer")
        c.waitForNoText("2:00:00")
        c.waitForNoText("Press Start when the starting gong sounds", substring = true)
        // The server keeps the clock: the tournament carries it for every Timer and every player.
        val clocks = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/round-clocks", null).json().getJSONArray("roundClocks")
        check(clocks.length() == 1 && clocks.getJSONObject(0).getInt("roundId") == 1) { "Round 1 has no clock: $clocks" }
        c.clickButton("Pause timer")
        c.waitForText("Paused. The players can still add hands.")
        c.waitForText("Set time")
    }

    @Test
    fun stopEndsTheRoundOnTheServerAfterAConfirmation() = e2e {
        openTimer()
        c.waitForText("2:00:00")
        // A round that has not started cannot stop.
        c.assertNoText("Stop the round")
        c.clickButton("Start timer")
        c.waitForNoText("2:00:00")
        c.clickButton("Stop the round")
        c.waitForText("Stop the round?")
        c.clickButton("Stop")
        c.waitForText("Time is up.")
        c.waitForText("0:00:00")
        c.assertNoText("Stop the round")
        // The clock stays on the server, over: the round counts as played.
        val clock = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/round-clocks", null).json().getJSONArray("roundClocks").getJSONObject(0)
        check(clock.getInt("roundId") == 1 && clock.isNull("pausedAtMs")) { "Round 1 did not stop: $clock" }
    }

    @Test
    fun cancelingTheStopKeepsTheRoundRunning() = e2e {
        openTimer()
        c.clickButton("Start timer")
        c.waitForNoText("2:00:00")
        c.clickButton("Stop the round")
        c.clickButton("Cancel")
        c.waitForNoText("Stop the round?")
        c.waitForText("Pause timer")
        c.assertNoText("Time is up.")
    }

    @Test
    fun aRoundInPlayOpensWithItsClock() = e2e {
        openTimer(tournament = "Test - Live ongoing tournament")
        // Round 4 of the live tournament started at its planned time, so the Timer opens on it and runs.
        c.waitForText("Round 4")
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
