@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.assertIsNotEnabled
import com.etologic.mahjongtournamentsuite.presentation.platform.chooseOpenSpreadsheet
import com.etologic.mahjongtournamentsuite.presentation.platform.chooseSpreadsheetFile
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The players of a tournament that a file brings, and the file of its players that Export saves. The open and save
 * dialogs of the desktop are replaced: the open one gives the file of the test, the save one a folder of the test.
 */
class DesktopPlayerImportTest : AdminE2eTest() {
    private val folder = File(System.getProperty("java.io.tmpdir"), "mts-e2e-import-${System.nanoTime()}").apply { mkdirs() }
    private val systemOpen = chooseOpenSpreadsheet
    private val systemSave = chooseSpreadsheetFile

    /** The file that the open dialog gives; null closes it without a file. */
    private var chosen: File? = null

    @BeforeTest
    fun replaceTheDialogs() {
        chooseOpenSpreadsheet = { _, _ -> chosen }
        chooseSpreadsheetFile = { _, name -> File(folder, name) }
    }

    @AfterTest
    fun restore() {
        chooseOpenSpreadsheet = systemOpen
        chooseSpreadsheetFile = systemSave
        folder.deleteRecursively()
        onlyWithBackend { E2eApi.reset(UPCOMING_ID) }
    }

    private fun csv(text: String) {
        chosen = File(folder, "players.csv").apply { writeText(text) }
    }

    private fun openPlayers(tournament: String = UPCOMING) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
    }

    private fun slot(id: Int) = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/players").json().getJSONArray("players").let { players ->
        (0 until players.length()).map { players.getJSONObject(it) }.first { it.getInt("id") == id }
    }

    @Test
    fun aFileShowsWhatChangesAndReplaceSavesIt() = e2e {
        csv("id,ema id\n1,10000119\n")
        openPlayers()
        c.clickButton("Import")
        c.waitForText("Import players from a file")
        c.waitForText("Players: 1 · Changed: 1 · Errors: 0 · Removed: 27")
        // The buttons are at the end of the table.
        c.scrollListTo("Import (1)")
        c.clickButton("Import (1)")
        c.waitForText("Replace all players?")
        c.clickButton("Replace")
        c.waitForText("Import finished")
        c.waitForText("Players saved: 1")
        c.clickButton("Close")
        c.waitForNoText("Import finished")
        c.waitUntil(timeoutMillis = 30_000) { slot(1).optString("assignedEmaId") == "10000119" }
    }

    @Test
    fun cancelOfReplaceKeepsThePlayers() = e2e {
        csv("id,ema id\n1,10000119\n")
        openPlayers()
        c.clickButton("Import")
        c.scrollListTo("Import (1)")
        c.clickButton("Import (1)")
        c.waitForText("Replace all players?")
        c.clickLastButton("Close")
        c.waitForNoText("Replace all players?")
        c.scrollListTo("Choose another file")
        c.clickButton("Close")
        c.waitForNoText("Import players from a file")
        check(slot(1).optString("assignedEmaId") == "10000084") { "Cancel changed the players" }
    }

    @Test
    fun aRowWithAnUnknownEmaNumberIsAnErrorAndNothingIsImported() = e2e {
        csv("id,ema id\n1,99999998\n")
        openPlayers()
        c.clickButton("Import")
        c.waitForText("Import players from a file")
        c.waitForText("Players: 0 · Changed: 0 · Errors: 1 · Removed: 28")
        c.scrollListTo("Choose another file")
        c.onNode(androidx.compose.ui.test.hasText("Import (0)") and androidx.compose.ui.test.hasClickAction()).assertIsNotEnabled()
        c.clickButton("Close")
        check(slot(1).optString("assignedEmaId") == "10000084")
    }

    @Test
    fun aFileWithoutTheColumnsSaysWhatItNeeds() = e2e {
        csv("name,email\nAna,ana@example.test\n")
        openPlayers()
        c.clickButton("Import")
        c.waitForText("The first line of the file needs these columns:", substring = true)
        c.clickButton("Close")
        c.waitForNoText("The first line of the file needs these columns:", substring = true)
    }

    @Test
    fun closingTheChooserWithoutAFileDoesNothing() = e2e {
        chosen = null
        openPlayers()
        c.clickButton("Import")
        c.settle()
        c.assertNoText("Import players from a file")
        c.waitForText("Tournament players")
    }

    @Test
    fun aTournamentThatStartedCannotImport() = e2e {
        openPlayers(LIVE)
        c.clickButton("Import")
        c.waitForText("The tournament has data")
        c.clickButton("Close")
        c.waitForNoText("The tournament has data")
    }

    @Test
    fun exportSavesTheFileOfThePlayers() = e2e {
        openPlayers()
        c.clickButton("Export")
        c.waitUntil(timeoutMillis = 60_000) { folder.listFiles().orEmpty().any { it.name.endsWith(".xlsx") } }
        val file = folder.listFiles()!!.single { it.name.endsWith(".xlsx") }
        check(file.readBytes().take(2) == listOf('P'.code.toByte(), 'K'.code.toByte())) { "${file.name} is not an Excel file" }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
