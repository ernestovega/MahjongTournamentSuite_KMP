@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsNotEnabled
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
 * Number of players while the tournament is in play: people only leave, in groups of 4. They stay in the rankings,
 * struck through, and the rounds without data are drawn again without them. The live tournament of the seed gets its
 * data back at the end.
 */
class PlayerCountStartedTest : AdminE2eTest() {
    /** A draw of an earlier test can still be saving when its reset runs: each test starts from the seed. */
    @BeforeTest
    fun freshData() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    private fun openPlayerCount() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(LIVE)
        c.waitForTournamentScreen()
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        val direct = c.onAllNodes(hasText("Number of players") and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
        if (direct) c.clickButton("Number of players") else c.clickMoreMenuButton("Number of players")
        c.waitForInfoTip("The tournament is in play: people leave in groups of 4.", substring = true)
        c.waitForText("The tables of rounds 5 to 6 are drawn again without them.", substring = true)
    }

    private fun mark(vararg numbers: Int) = numbers.forEach {
        c.scrollListTo("#$it · ", substring = true)
        val row = c.onAllNodes(hasText("#$it · ", substring = true) and hasClickAction()).onFirst()
        runCatching { row.performScrollTo() }
        row.performSemanticsAction(SemanticsActions.OnClick)
        c.waitForIdle()
    }

    private fun withdrawn() = E2eApi.call("GET", "/public/tournaments/$LIVE_ID/players").json().getJSONArray("players").let { players ->
        (0 until players.length()).map { players.getJSONObject(it) }.filter { !it.isNull("withdrawal") }.map { it.getInt("id") }
    }

    /** The players of a table of round 5, the first round without data. */
    private fun roundFiveTable(table: Int): List<Int> {
        val ids = E2eApi.call("GET", "/tournaments/$LIVE_ID/tables/5/$table", E2eApi.signIn(E2eAccounts.ADMIN)).json().getJSONObject("table").getJSONArray("playerIds")
        return (0 until ids.length()).map { ids.getInt(it) }
    }

    @Test
    fun threePeopleAreNotAGroupOfFour() = e2e {
        openPlayerCount()
        mark(1, 2, 3)
        c.waitForText("Marked: 3. Mark 1 more or unmark 3.")
        c.onNode(hasText("Continue") and hasClickAction()).assertIsNotEnabled()
        // Unmarking one leaves 2: still not a group.
        mark(3)
        c.waitForText("Marked: 2.", substring = true)
    }

    @Test
    fun aTeamLeavesAndTheRoundsLeftAreDrawnWithoutIt() = e2e {
        openPlayerCount()
        mark(1, 2, 3, 4)
        c.scrollListTo("Continue")
        c.clickButton("Continue")
        c.waitForText("They stay in the rankings, struck through, with their account and registration:", substring = true)
        c.waitForText("The rounds played, up to round 4, as they were.")
        c.clickButton("No emails: I tell the room")
        c.scrollListTo("Make the new draw")
        c.clickButton("Make the new draw")
        c.onNodeWithTag("playerCountSureButton").performClick()
        // The draw of a team tournament can take minutes: the first way, then swaps.
        c.waitForNoText("Calculating the draw…", substring = true, timeoutMs = 600_000)
        c.waitForText("Done")
        check(withdrawn().sorted() == listOf(1, 2, 3, 4)) { "Withdrawn: ${withdrawn()}" }
        val seated = (1..9).flatMap { roundFiveTable(it) }
        check(seated.size == 36 && seated.none { it in 1..4 }) { "Round 5 seats: $seated" }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val LIVE_ID = "test-live-ongoing"
    }
}
