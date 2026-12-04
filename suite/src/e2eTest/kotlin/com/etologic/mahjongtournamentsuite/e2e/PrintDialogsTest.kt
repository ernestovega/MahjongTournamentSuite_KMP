@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.Test

/**
 * The papers that a tournament prints from the More menu: the score sheets for the tables and the cards with the ID of
 * every table. Their dialogs say what the PDF has, and Cancel closes them. The files themselves are checked on the
 * desktop (DesktopFilesTest) and on the web (e2e/web/tests/documents.test.mjs).
 */
class PrintDialogsTest : AdminE2eTest() {
    private fun openMenuItem(item: String, tournament: String = LIVE) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreen()
        c.clickMoreMenuButton(item)
    }

    @Test
    fun theScoreSheetsOfferABlankSheetOrOneForEveryTable() = e2e {
        openMenuItem("Score sheets")
        c.waitForText("Score sheets to print on A4 and fill in at the tables. They are always in English.")
        c.waitForText("Blank")
        c.waitForText("One sheet to copy as many times as needed.")
        c.waitForText("With round and table")
        // 10 tables a round and 6 rounds.
        c.waitForText("One sheet for each table of each round, with its round and table written in (60 sheets).")
        c.waitForText("EMA logo")
        c.waitForText("Create PDF")
    }

    @Test
    fun theScoreSheetsSayWhetherTheyHaveAColumnForChickenHands() = e2e {
        openMenuItem("Score sheets", "Test - One table left, broken logo, chicken hands off")
        c.waitForText("It has no column for chicken hands, because the tournament does not count them.", substring = true)
    }

    @Test
    fun cancelClosesTheScoreSheets() = e2e {
        openMenuItem("Score sheets")
        c.waitForText("Blank")
        c.clickButton("With round and table")
        c.clickButton("Cancel")
        c.waitForNoText("One sheet to copy as many times as needed.")
        c.waitForTournamentScreen()
    }

    @Test
    fun theTablesIdsMakeOneCardForEveryTable() = e2e {
        openMenuItem("Tables IDs")
        c.waitForText("One card for each table (10 tables): the number of the table in big and the code of the tournament.")
        c.waitForText("Cards per sheet")
        c.waitForText("Size of each card:", substring = true)
        c.waitForText("Create PDF")
        c.clickButton("Cancel")
        c.waitForNoText("Cards per sheet")
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
    }
}
