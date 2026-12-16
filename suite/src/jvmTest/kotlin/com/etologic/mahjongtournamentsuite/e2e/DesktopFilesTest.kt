@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import com.etologic.mahjongtournamentsuite.presentation.platform.chooseSaveFile
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The files that the desktop app saves: the score sheets, the cards of the tables, the ID cards and the ID list, and the
 * EMA report. Each one is made in the background, offers Save on a card at the bottom, and goes where the save dialog
 * says, here a folder of the test.
 */
class DesktopFilesTest : AdminE2eTest() {
    private val folder = File(System.getProperty("java.io.tmpdir"), "mts-e2e-files-${System.nanoTime()}").apply { mkdirs() }
    private val system = chooseSaveFile

    @BeforeTest
    fun saveIntoTheFolder() {
        chooseSaveFile = { _, name -> File(folder, name) }
    }

    @AfterTest
    fun restore() {
        chooseSaveFile = system
        folder.deleteRecursively()
    }

    private fun openTournament(tournament: String = LIVE) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        c.waitForTournamentScreen()
    }

    /** Waits for the card of the export, saves it, and returns the file. */
    private fun saveExport(label: String): File {
        c.waitForText("$label: ready", timeoutMs = 120_000)
        c.clickButton("Save")
        c.waitUntil(timeoutMillis = 30_000) { folder.listFiles().orEmpty().isNotEmpty() }
        return folder.listFiles()!!.single()
    }

    private fun File.pdfPages(): Int {
        val text = readBytes().toString(Charsets.ISO_8859_1)
        check(text.startsWith("%PDF")) { "$name is not a PDF" }
        return Regex("/Type\\s*/Page[^s]").findAll(text).count()
    }

    @Test
    fun aBlankScoreSheetIsAOnePagePdf() = e2e {
        openTournament()
        c.clickMoreMenuButton("Score sheets")
        c.clickButton("Create PDF")
        val file = saveExport("Score sheets")
        check(file.name.endsWith(".pdf")) { file.name }
        check(file.pdfPages() == 1) { "${file.pdfPages()} pages" }
    }

    @Test
    fun theScoreSheetsWithRoundAndTableHaveAPageForEveryTableOfEveryRound() = e2e {
        openTournament()
        c.clickMoreMenuButton("Score sheets")
        c.clickButton("With round and table")
        c.clickButton("Create PDF")
        val file = saveExport("Score sheets")
        check(file.pdfPages() == 60) { "${file.pdfPages()} pages" }
    }

    @Test
    fun theCardsOfTheTablesAreAPdf() = e2e {
        openTournament()
        c.clickMoreMenuButton("Tables IDs")
        c.clickButton("Create PDF")
        val file = saveExport("Tables IDs")
        check(file.pdfPages() >= 1) { "${file.pdfPages()} pages" }
    }

    @Test
    fun theEmaReportOfATournamentWithOpenTablesSaysWhichOnesToFix() = e2e {
        openTournament()
        c.clickMoreMenuButton("EMA report")
        c.waitForText("Official results cannot be exported.", substring = true)
        c.waitForText("Round 4, Table 5: the table is not marked Completed.", substring = true)
        c.clickButton("Close")
        c.waitForNoText("Official results cannot be exported.", substring = true)
        check(folder.listFiles().orEmpty().isEmpty()) { "A report was saved" }
    }

    @Test
    fun theEmaReportIsAWorkbook() = e2e {
        openTournament("Test - Draws and penalties")
        c.clickMoreMenuButton("EMA report")
        val file = saveExport("EMA report")
        check(file.name.endsWith(".xlsx")) { file.name }
        // An xlsx is a zip.
        check(file.readBytes().take(2) == listOf('P'.code.toByte(), 'K'.code.toByte())) { "${file.name} is not a workbook" }
    }

    @Test
    fun theIdListIsAWorkbook() = e2e {
        openTournament()
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.clickButton("ID list")
        val file = saveExport("ID list")
        check(file.readBytes().take(2) == listOf('P'.code.toByte(), 'K'.code.toByte())) { "${file.name} is not a workbook" }
    }

    @Test
    fun theIdCardsAreAPdf() = e2e {
        openTournament()
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.clickButton("ID cards")
        c.waitForText("Create ID cards")
        c.clickButton("Create PDF")
        val file = saveExport("ID cards")
        check(file.pdfPages() >= 1) { "${file.pdfPages()} pages" }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
    }
}
