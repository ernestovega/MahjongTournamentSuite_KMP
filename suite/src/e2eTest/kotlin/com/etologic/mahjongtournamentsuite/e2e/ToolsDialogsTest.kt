@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.Test

/** The ID card dialog of the players screen, and its selection for the invitations. */
class ToolsDialogsTest : AdminE2eTest() {
    private fun openPlayers(tournament: String = "Test - Live ongoing tournament") {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        // A tournament with open slots opens on the players screen, so that the slots get filled first.
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
    }

    @Test
    fun idCardsDialogShowsItsSettings() = e2e {
        openPlayers()
        c.clickButton("ID cards")
        listOf(
            "Create ID cards", "Cards per sheet", "Card size", "Width (mm)", "Height (mm)", "Portrait", "Landscape",
            "Front sheet", "Back sheet", "Restore settings",
        ).forEach { c.waitForText(it) }
    }

    @Test
    fun idCardsDialogClosesWithCancel() = e2e {
        openPlayers()
        c.clickButton("ID cards")
        c.waitForText("Create ID cards")
        c.clickButton("Close")
        c.waitForNoText("Create ID cards")
    }

    @Test
    fun selectAllShownSelectsThePlayersAndOffersTheirInvitations() = e2e {
        openPlayers()
        c.waitForText("40 players")
        c.clickButton("Select all shown (40)")
        c.waitForAllShownSelected(40)
        c.waitForText("Invite (", substring = true)
        c.waitForText("Remind (", substring = true)
        // The same box clears the selection. A second press of the same button within half a second does nothing.
        E2ePlatform.sleep(700)
        c.clickButton("Select all shown (40)")
        c.waitForAllShownSelected(40, selected = false)
    }
}
