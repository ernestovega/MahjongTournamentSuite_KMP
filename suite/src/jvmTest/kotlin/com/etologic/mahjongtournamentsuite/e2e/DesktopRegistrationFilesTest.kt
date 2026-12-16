@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.onNodeWithTag
import com.etologic.mahjongtournamentsuite.presentation.platform.chooseOpenSpreadsheet
import com.etologic.mahjongtournamentsuite.presentation.platform.chooseSaveFile
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The files of the registrations on the desktop: the answers of the old Google Form that Import brings into the list,
 * and the CSV that Export CSV saves. The open and save dialogs are replaced by files of a folder of the test.
 */
class DesktopRegistrationFilesTest : AdminE2eTest() {
    private val folder = File(System.getProperty("java.io.tmpdir"), "mts-e2e-reg-${System.nanoTime()}").apply { mkdirs() }
    private val systemOpen = chooseOpenSpreadsheet
    private val systemSave = chooseSaveFile
    private var tournamentId = ""

    @BeforeTest
    fun replaceTheDialogs() {
        chooseOpenSpreadsheet = { _, _ -> File(folder, "form.csv") }
        chooseSaveFile = { _, name -> File(folder, "out-$name") }
    }

    @AfterTest
    fun restore() {
        chooseOpenSpreadsheet = systemOpen
        chooseSaveFile = systemSave
        folder.deleteRecursively()
        onlyWithBackend { E2eApi.deleteTournamentsNamed(NAME) }
    }

    private fun openRegistrations(vararg emaIds: String) {
        tournamentId = E2eRegistrationTournament.create(NAME)
        emaIds.forEach { E2eRegistrationTournament.add(tournamentId, it) }
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.scrollListTo(NAME)
        c.clickButton(NAME)
        c.waitForText("Registrations open")
    }

    private fun form(vararg rows: String) {
        File(folder, "form.csv").writeText((listOf("Timestamp,Email,First name,Last name,EMA number,Country,Food restrictions") + rows).joinToString("\n"))
    }

    @Test
    fun theGoogleFormBringsItsRowsAndMarksTheOnesWithProblems() = e2e {
        form(
            "2026/11/01 10:00:00,carmen@example.test,Carmen,Alvarez,10000119,Switzerland,",
            "2026/11/01 11:00:00,not-an-email,Raul,Ruiz,10000084,Spain,Vegan",
        )
        openRegistrations()
        c.clickButton("Import")
        c.waitForText("Import the Google Form")
        c.waitForText("2 rows will be imported.")
        c.waitForText("The rows with problems are imported too", substring = true)
        c.waitForText("The email is not valid.", substring = true)
        c.clickButton("Import 2")
        c.waitForText("2 people were imported.")
        c.clickButton("Close")
        c.waitUntil(timeoutMillis = 30_000) { E2eRegistrationTournament.registrations(tournamentId).size == 2 }
        c.waitForText("With problems (1)")
    }

    @Test
    fun aFileThatReplacesTheListSaysSoAndCancelKeepsIt() = e2e {
        form("2026/11/01 10:00:00,raul@example.test,Raul,Ruiz,10000084,Spain,")
        openRegistrations("10000119")
        c.clickButton("Import")
        c.waitForText("Import the Google Form")
        c.onNodeWithTag("registrations-import-replaces").assertExists()
        c.waitForText("The file replaces the current list", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Import the Google Form")
        check(E2eRegistrationTournament.registrations(tournamentId).map { it.getString("emaId") } == listOf("10000119")) { "Cancel changed the list" }
    }

    @Test
    fun exportCsvSavesTheRegistrations() = e2e {
        openRegistrations("10000119")
        c.waitForText("1 of 4 places taken")
        c.clickButton("Export CSV")
        c.waitUntil(timeoutMillis = 30_000) { folder.listFiles().orEmpty().any { it.name.startsWith("out-") } }
        val text = folder.listFiles()!!.single { it.name.startsWith("out-") }.readText()
        check("10000119" in text && "ALVAREZ" in text.uppercase()) { "Unexpected CSV: $text" }
    }

    private companion object {
        const val NAME = "Test - Registration files UI"
    }
}
