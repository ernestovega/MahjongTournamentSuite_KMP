@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/** Clear, substitute and team edit dialogs. These tests change the live tournament and restore it afterwards. */
class PlayerAssignmentTest : AdminE2eTest() {
    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset("test-live-ongoing", UPCOMING_ID) }

    private fun openPlayers(tournament: String = "Test - Live ongoing tournament") {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        // A tournament with open slots opens on its players.
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
    }

    /** The rows that say "Not assigned": the open slots of the tournament (and the filter of the panel, when it shows). */
    private fun slotsWithoutPlayer(): Int {
        val players = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/players").json().getJSONArray("players")
        return (0 until players.length()).count { players.getJSONObject(it).isNull("assignedEmaId") }
    }

    /** The Clear and Substitute actions are in the menu of the first assigned player. */
    private fun chooseFromPlayerMenu(action: String) {
        c.clickButton("Player actions")
        c.clickButton(action)
    }

    private fun openTeams() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament("Test - Live ongoing tournament")
        c.waitForTournamentScreen()
        // Teams opens from the top bar of the players screen.
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.clickButton("Teams")
        c.waitForText("Tournament teams")
    }

    /**
     * Once a tournament has started, its players are substituted, not cleared (Ernesto, 2026-11-30), so Clear is in the
     * menu of a tournament that has not started.
     */
    @Test
    fun clearAsksForConfirmation() = e2e {
        openPlayers(UPCOMING)
        chooseFromPlayerMenu("Clear")
        c.waitForText("Clear assignment?")
        c.waitForText("from tournament player 1?", substring = true)
        c.waitForText("Clear assignment")
        c.waitForText("Cancel")
    }

    @Test
    fun clearIsNotOfferedOnceTheTournamentStarted() = e2e {
        openPlayers()
        c.clickButton("Player actions")
        c.waitForText("Substitute")
        c.assertNoText("Clear")
    }

    @Test
    fun cancelKeepsThePlayer() = e2e {
        openPlayers(UPCOMING)
        c.waitForText("Player actions")
        val open = slotsWithoutPlayer()
        chooseFromPlayerMenu("Clear")
        c.waitForText("Clear assignment?")
        c.clickButton("Cancel")
        c.waitForNoText("Clear assignment?")
        check(slotsWithoutPlayer() == open) { "Cancel cleared a player" }
    }

    @Test
    fun confirmedClearRemovesThePlayerFromTheSlot() = e2e {
        openPlayers(UPCOMING)
        c.waitForText("Player actions")
        // The server counts the slots without a player: the screen only composes the rows in view.
        val open = slotsWithoutPlayer()
        chooseFromPlayerMenu("Clear")
        c.waitForText("Clear assignment?")
        c.clickButton("Clear assignment")
        c.waitForNoText("Clear assignment?")
        c.waitUntil(timeoutMillis = 30_000) { slotsWithoutPlayer() == open + 1 }
    }

    @Test
    fun substituteDialogShowsReasonsAndRounds() = e2e {
        openPlayers()
        chooseFromPlayerMenu("Substitute")
        // The title is "Substitution" with the player under it.
        c.waitForText("Substitution")
        c.waitForText("LUCIA PEREZ")
        listOf("The player came late.", "The player is ill.", "The player is disqualified.", "First round of the substitute", "Reason")
            .forEach { c.waitForText(it) }
        c.waitForInfoTip("The substitute is not recorded and gets no result in the ranking.", substring = true)
    }

    @Test
    fun substituteCancelClosesTheDialog() = e2e {
        openPlayers()
        chooseFromPlayerMenu("Substitute")
        c.waitForText("Substitution")
        c.clickButton("Cancel")
        c.waitForNoText("Substitution")
    }

    @Test
    fun teamEditDialogShowsNameAndLockedMembers() = e2e {
        openTeams()
        c.clickButton("Edit")
        c.waitForText("Edit team 1")
        c.waitForText("Team name")
        c.waitForText("Team members")
        c.waitForText("Player assignments are locked because table results have started.")
        c.waitForText("1 - LUCIA PEREZ")
        c.waitForText("Save team")
    }

    @Test
    fun teamEditCancelKeepsTheName() = e2e {
        openTeams()
        c.clickButton("Edit")
        c.waitForText("Edit team 1")
        c.field("Team name").performTextReplacementText("Changed name")
        c.clickButton("Cancel")
        c.waitForNoText("Edit team 1")
        c.waitForText("Aces")
    }

    @Test
    fun savedTeamNameShowsInTheList() = e2e {
        openTeams()
        c.clickButton("Edit")
        c.waitForText("Edit team 1")
        c.field("Team name").performTextReplacementText("Aces renamed")
        c.clickButton("Save team")
        c.waitForNoText("Edit team 1")
        c.waitForText("Aces renamed")
    }

    private companion object {
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
