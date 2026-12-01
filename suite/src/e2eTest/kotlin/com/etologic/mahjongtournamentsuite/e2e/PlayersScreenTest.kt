@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.Test

class PlayersScreenTest : AdminE2eTest() {
    private fun openPlayers(tournament: String = "Test - Live ongoing tournament", account: String = E2eAccounts.ADMIN) {
        start(account, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        // A tournament with open slots opens on the players screen, so that the slots get filled first.
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
    }

    @Test
    fun listShowsTheRowsGroupedByTeam() = e2e {
        openPlayers()
        // Since 2026-11-30 the list has no column titles: each row shows the name, and under it the EMA number and the
        // team. The list groups the players by team, with the name of the team on top of each group.
        c.waitForText("Lucia PEREZ")
        c.waitForText("10000055", substring = true)
        c.waitForText("Aces", substring = true)
    }

    @Test
    fun countryFiltersShowTheNumberOfPlayers() = e2e {
        openPlayers()
        // Each country of the panel shows its name, its code and its number of players.
        listOf("SUI" to "6", "ITA" to "7", "POR" to "8").forEach { (code, count) ->
            c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(hasClickAction() and hasText(code) and hasText(count)).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    @Test
    fun searchByName() = e2e {
        openPlayers()
        c.field("Search").performTextInputText("CARMEN GOMEZ")
        c.waitForText("Carmen GOMEZ")
        c.waitForNoText("Lucia PEREZ")
    }

    @Test
    fun searchByEmaNumber() = e2e {
        openPlayers()
        c.field("Search").performTextInputText("10000055")
        c.waitForText("Lucia PEREZ")
        c.waitForNoText("Jorge MARTIN")
    }

    @Test
    fun searchByTeam() = e2e {
        openPlayers()
        c.field("Search").performTextInputText("Bamboo")
        c.waitForText("Carmen LOPEZ 142")
        c.waitForNoText("Lucia PEREZ")
    }

    @Test
    fun searchWithoutMatchesShowsNoRows() = e2e {
        openPlayers()
        c.field("Search").performTextInputText("zzzzzz")
        c.waitForNoText("Lucia PEREZ")
        c.waitForNoText("Carmen GOMEZ")
    }

    @Test
    fun filterByCountry() = e2e {
        openPlayers()
        // The countries of the panel come with the EMA players, a moment after the list. A phone opens them with Filters.
        c.waitForText("Lucia PEREZ")
        val filters = hasText("Filters") and hasClickAction()
        if (c.onAllNodes(filters).fetchSemanticsNodes().isNotEmpty()) c.onAllNodes(filters).onFirst().performClick()
        // The filter shows the name and the code; a row of the list shows only the name of the country of the player.
        val switzerland = hasText("SUI") and hasClickAction()
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(switzerland).fetchSemanticsNodes().isNotEmpty() }
        // A tap at the middle of the small chip can land beside it, so the test uses its click action.
        c.onAllNodes(switzerland).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        // The full screen of the filters closes with its button, which says how many players are left.
        val show = hasText("Show", substring = true) and hasClickAction()
        if (c.onAllNodes(show).fetchSemanticsNodes().isNotEmpty()) c.onAllNodes(show).onFirst().performClick()
        c.waitForText("Lucia PEREZ")
        c.waitForNoText("Jorge MARTIN")
    }

    @Test
    fun openSlotsOfTheTeamsTournamentAreNotAssigned() = e2e {
        openPlayers("Test - Teams with missing players")
        // The open slots show "Not assigned". Their Assign button is in the row on a narrow screen and in the detail of the
        // slot on a wide one.
        c.waitForText("Not assigned")
    }

    @Test
    fun editorCanOpenPlayersOfAssignedTournament() = e2e {
        openPlayers(account = E2eAccounts.EDITOR)
        c.waitForText("Lucia PEREZ")
    }

    @Test
    fun playerToolsAreInTheTopBar() = e2e {
        openPlayers()
        listOf("ID cards", "ID list", "Teams", "Import", "Export", "Back").forEach { c.waitForText(it) }
    }

    @Test
    fun backReturnsToTheTournament() = e2e {
        openPlayers()
        c.clickButton("Back")
        c.waitForTournamentScreen()
    }

    @Test
    fun largeTournamentListsSixtyFourPlayers() = e2e {
        openPlayers("Test - Large team tournament")
        c.waitForText("Tournament players")
        c.waitForText("64 players")
    }
}
