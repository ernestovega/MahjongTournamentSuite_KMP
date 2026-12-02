@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The Activity screen: every change of the data, of one tournament (its More menu) or of all of them (DEV menu), with
 * its filters and the details of a change.
 */
class ActivityTest : AdminE2eTest() {
    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LAST_TABLE_ID) }

    private fun openTournamentActivity() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(LAST_TABLE)
        c.waitForTournamentScreen()
        c.clickMoreMenuButton("Activity")
    }

    @Test
    fun aTableSavedOnTheServerShowsInTheActivityOfTheTournament() = e2e {
        // Another editor saves the last hand of round 3, table 6.
        E2eApi.otherEditorFinishesLastHand()
        openTournamentActivity()
        c.waitForText("Table saved")
        c.waitForText("Round 3 · Table 6", substring = true)
        listOf("When", "Who", "What").forEach { c.waitForText(it) }
    }

    @Test
    fun theDetailsOfATableSaveListTheChangedValues() = e2e {
        E2eApi.otherEditorFinishesLastHand()
        openTournamentActivity()
        c.waitForText("Table saved")
        c.clickButton("Table saved")
        c.waitForText("Changes")
        c.waitForText("Hand 16", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Changes")
    }

    @Test
    fun theActivityOfAllTournamentsHasItsFilters() = e2e {
        start(E2eAccounts.ADMIN)
        c.clickButton("DEV")
        c.clickButton("Activity")
        c.waitForText("All tournaments")
        listOf("Type", "Origin", "Period").forEach { c.waitForText(it) }
    }

    @Test
    fun theTypeFilterOfTableSavesKeepsOnlyThem() = e2e {
        E2eApi.otherEditorFinishesLastHand()
        start(E2eAccounts.ADMIN)
        c.clickButton("DEV")
        c.clickButton("Activity")
        c.waitForText("Table saved")
        // The filters are buttons in a row.
        c.clickButton("Other changes")
        c.waitForNoText("Table saved")
        c.clickButton("Table saves")
        c.waitForText("Table saved")
    }

    @Test
    fun backReturnsToTheTournament() = e2e {
        openTournamentActivity()
        c.waitForText("loaded", substring = true)
        c.clickButton("Back")
        c.waitForTournamentScreen()
    }

    private companion object {
        const val LAST_TABLE = "Test - One table left, broken logo, chicken hands off"
        const val LAST_TABLE_ID = "test-last-table"
    }
}
