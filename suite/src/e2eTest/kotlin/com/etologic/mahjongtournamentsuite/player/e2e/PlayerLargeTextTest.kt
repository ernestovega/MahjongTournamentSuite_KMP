@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import com.etologic.mahjongtournamentsuite.player.PLAYER_CHOICE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.PODIUM_ROWS_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.THEME_OPTIONS_LIST_TAG
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The player app with the largest text of the system (200 %), on every phone platform: the main ways of a player still
 * work, and the screens that change their layout for a big text take it (Ernesto, 2026-12-09: the app is also for
 * older players). These tests change the live tournament and restore it afterwards.
 */
class PlayerLargeTextTest : PlayerE2eTest() {
    @BeforeTest
    fun freshRound() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID) }

    private fun openLive(account: String) {
        start(account, ready = "Mine")
        c.openTournament(LIVE)
        c.waitForText("Me")
    }

    @Test
    fun aWinIsSavedWithTheLargestText() = e2eLargeText {
        openLive(E2eAccounts.PLAYER)
        c.scrollListTo("11/16 hands")
        c.clickButton("11/16 hands")
        c.waitForText("Add win")
        c.clickButton("Add win")
        c.waitForText("Who won?")
        c.pickPlayer(1)
        c.waitForText("Who discarded?")
        c.pickPlayer(0)
        c.typeHandScore("10")
        c.clickButton("Review")
        c.waitForText("Check hand")
        c.clickButton("Confirm")
        c.waitForText("13/16", substring = true)
    }

    @Test
    fun thePenaltyDialogOpensWithTheLargestText() = e2eLargeText {
        openLive(E2eAccounts.PLAYER)
        c.scrollListTo("11/16 hands")
        c.clickButton("11/16 hands")
        c.waitForText("Add penalty")
        c.clickButton("Add penalty")
        // First who is penalized; a tap on a player opens the points and the share (Ernesto, 2026-12-15).
        c.waitForText("Penalized player")
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasTestTag(PLAYER_CHOICE_TAG)).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(hasTestTag(PLAYER_CHOICE_TAG)).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        listOf("Points", "Paid to the others").forEach { c.waitForText(it) }
    }

    /** A finished table shows one row per place instead of the podium in columns, which is too narrow on a phone. */
    @Test
    fun aFinishedTableIsOneRowPerPlace() = e2eLargeText {
        openLive(E2eAccounts.SEATED)
        c.clickButton("Me")
        // The finished tables are on the own page of the player, from Me.
        c.openOwnPage()
        c.scrollListTo("Table 6", substring = true)
        // With big letters the card can sit under the floating "Go to my table": its click action, not a touch.
        c.onAllNodes(hasText("Table 6", substring = true) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        c.waitForText("Hands")
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasTestTag(PODIUM_ROWS_TAG)).fetchSemanticsNodes().isNotEmpty() }
    }

    /** The words of the themes do not fit side by side at 200 %: they go one below the other, and a tap still picks one. */
    @Test
    fun theThemesAreOneBelowTheOtherAndCanBeChosen() = e2eLargeText {
        start(E2eAccounts.PLAYER, ready = "Mine")
        c.clickButton("Profile")
        c.waitForText("Alias")
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasTestTag(THEME_OPTIONS_LIST_TAG)).fetchSemanticsNodes().isNotEmpty() }
        c.clickButton("Dark")
        c.clickButton("System")
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val LIVE_ID = "test-live-ongoing"
    }
}
