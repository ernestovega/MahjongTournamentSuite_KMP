@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Results hidden until the prize giving (Ernesto, 2026-11-27): from a round on, the players and the public see the
 * tables without their results. Round control says so, and Reveal results shows them again, with a confirmation; Hide
 * again undoes a reveal by mistake. Each test hides the results through the API and puts the tournament back after.
 */
class HiddenResultsTest : AdminE2eTest() {
    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    private val adminToken by lazy { E2eApi.signIn(E2eAccounts.ADMIN) }

    private fun hideFrom(round: Int) {
        val reply = E2eApi.call("POST", "/tournaments/$LIVE_ID/results-visibility", adminToken, """{"hideResultsFromRound":$round}""")
        check(reply.status == 200) { "Hiding the results failed: ${reply.status}" }
    }

    private fun revealed(): Boolean = E2eApi.call("GET", "/public/tournaments/$LIVE_ID", null).json().optBoolean("resultsRevealed")

    /**
     * Presses [button], which opens a dialog titled [title] whose confirm button has the same text, and confirms it. A
     * tap could land on the button under the dialog: the confirm button is the one inside the dialog, and it is pressed
     * by its click action.
     */
    private fun pressAndConfirm(button: String, title: String) {
        c.scrollListTo(button)
        c.clickButton(button)
        c.waitForText(title)
        val inTheDialog = hasText(button, ignoreCase = true) and hasClickAction() and hasAnyAncestor(isDialog())
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { c.onAllNodes(inTheDialog).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(inTheDialog).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        c.waitForNoText(title)
    }

    private fun openRoundControl() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(LIVE)
        c.waitForTournamentScreen()
        c.openRoundControl()
    }

    @Test
    fun roundControlRevealsTheHiddenResultsAndHidesThemAgain() = e2e {
        hideFrom(2)
        openRoundControl()
        c.scrollListTo("Players and the public do not see the results from round 2 on.", substring = true)
        pressAndConfirm("Reveal results", "Reveal the results?")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { revealed() }
        pressAndConfirm("Hide again", "Hide the results again?")
        c.waitUntil(timeoutMillis = SERVER_WAIT_MS) { !revealed() }
        c.scrollListTo("Reveal results")
    }

    @Test
    fun cancelingTheRevealKeepsTheResultsHidden() = e2e {
        hideFrom(2)
        openRoundControl()
        c.scrollListTo("Reveal results")
        c.clickButton("Reveal results")
        c.waitForText("Reveal the results?")
        c.clickLastButton("Cancel")
        c.waitForNoText("Reveal the results?")
        c.assertNoText("Hide again")
        check(!revealed()) { "A canceled reveal showed the results" }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val LIVE_ID = "test-live-ongoing"
        const val SERVER_WAIT_MS = 30_000L
    }
}
