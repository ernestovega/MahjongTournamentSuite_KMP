@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performClick
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The team of the Teams screen that the organizer changes: its name, and before the first results its members, with
 * the warning when a person comes from another team. The tournaments of the seed get their data back at the end.
 */
class TeamEditTest : AdminE2eTest() {
    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID, UPCOMING_ID) }

    private fun editTeamOne(tournament: String) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreenOr("Tournament players")
        if (!c.isOnScreen("Tournament players")) {
            c.clickMoreMenuButton("Players")
            c.waitForText("Tournament players")
        }
        c.clickButton("Teams")
        c.waitForText("Tournament teams")
        // A phone shows a pencil, a wide screen a button: both are the first "Edit".
        c.onAllNodes((hasContentDescription("Edit") or hasText("Edit")) and hasClickAction()).onFirst().performClick()
        c.waitForText("Edit team 1")
    }

    /** Clear slot is at the end of the list of the people. */
    private fun clearSlot() {
        c.waitForText("Select player 1")
        c.scrollListTo("Clear slot")
        c.clickButton("Clear slot")
    }

    private fun teams(id: String) = E2eApi.call("GET", "/public/tournaments/$id/teams").json().getJSONArray("teams").let { teams ->
        (0 until teams.length()).map { teams.getJSONObject(it) }
    }

    private fun slot(id: Int) = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/players").json().getJSONArray("players").let { players ->
        (0 until players.length()).map { players.getJSONObject(it) }.first { it.getInt("id") == id }
    }

    @Test
    fun aNewNameIsSaved() = e2e {
        editTeamOne(LIVE)
        c.field("Team name").performTextReplacementText("Aces renamed")
        c.clickButton("Save team")
        c.waitUntil(timeoutMillis = 30_000) { teams(LIVE_ID).first { it.getInt("id") == 1 }.getString("name") == "Aces renamed" }
        c.waitForText("Aces renamed")
    }

    @Test
    fun aTournamentWithResultsLocksTheMembers() = e2e {
        editTeamOne(LIVE)
        c.waitForText("Player assignments are locked because table results have started.")
        c.clickButton("Cancel")
        c.waitForNoText("Edit team 1")
    }

    @Test
    fun aPersonOfAnotherTeamMovesWithAWarning() = e2e {
        editTeamOne(UPCOMING)
        c.clickButton("1 - RAUL RUIZ")
        c.waitForText("Select player 1")
        // The search of the dialog, not the one of the screen behind it.
        c.onAllNodes(hasSetTextAction() and hasText("Search")).onLast().performTextInput("10000089")
        c.clickLastButton("ELENA DIAZ")
        c.waitForText("is assigned to Team 2 as player 5.", substring = true)
        c.clickButton("Save team")
        c.waitUntil(timeoutMillis = 30_000) { slot(1).optString("assignedEmaId") == "10000089" }
        // The person who was in slot 1 takes the place that the other one left.
        check(slot(5).optString("assignedEmaId") == "10000084") { "Slot 5: ${slot(5)}" }
    }

    @Test
    fun clearSlotLeavesItWithoutAPlayer() = e2e {
        editTeamOne(UPCOMING)
        c.clickButton("1 - RAUL RUIZ")
        clearSlot()
        c.waitForText("1 - Not assigned")
        c.clickButton("Save team")
        c.waitUntil(timeoutMillis = 30_000) {
            // Android's org.json gives "null" for a null value: isNull says it on every platform.
            slot(1).let { it.isNull("assignedEmaId") || it.optString("assignedEmaId").isEmpty() }
        }
    }

    @Test
    fun cancelKeepsTheTeam() = e2e {
        editTeamOne(UPCOMING)
        c.field("Team name").performTextReplacementText("Never saved")
        c.clickButton("1 - RAUL RUIZ")
        clearSlot()
        c.clickButton("Cancel")
        c.waitForNoText("Edit team 1")
        check(teams(UPCOMING_ID).first { it.getInt("id") == 1 }.getString("name") == "Team 1") { "Cancel saved the name" }
        check(slot(1).optString("assignedEmaId") == "10000084") { "Cancel changed the slot" }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val LIVE_ID = "test-live-ongoing"
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
