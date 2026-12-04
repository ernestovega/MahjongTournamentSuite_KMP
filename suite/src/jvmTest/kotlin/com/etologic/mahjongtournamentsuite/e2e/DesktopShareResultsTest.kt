@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.player.chooseImageFile
import com.etologic.mahjongtournamentsuite.player.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.player.e2e.PlayerE2eTest
import com.etologic.mahjongtournamentsuite.player.e2e.clickButton
import com.etologic.mahjongtournamentsuite.player.e2e.openTournament
import com.etologic.mahjongtournamentsuite.player.e2e.waitForText
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/** Share of the card of the results on a computer: the image goes where the save dialog says, here a test folder. */
class DesktopShareResultsTest : PlayerE2eTest() {
    private val folder = File(System.getProperty("java.io.tmpdir"), "mts-e2e-share-${System.nanoTime()}").apply { mkdirs() }
    private val system = chooseImageFile

    @BeforeTest
    fun saveIntoTheFolder() {
        chooseImageFile = { _, name -> File(folder, name) }
    }

    @AfterTest
    fun restore() {
        chooseImageFile = system
        folder.deleteRecursively()
    }

    @Test
    fun shareSavesThePngOfTheResults() = e2e {
        start(E2eAccounts.SEATED, ready = "My tournaments")
        c.openTournament("Test - Live ongoing tournament")
        c.clickButton("Me")
        c.clickButton("My results")
        c.waitForText("Rank after each round")
        c.onNodeWithTag("share-results").performClick()
        c.waitUntil(timeoutMillis = 30_000) { folder.listFiles().orEmpty().any { it.name.endsWith(".png") } }
        val png = folder.listFiles()!!.single { it.name.endsWith(".png") }.readBytes()
        check(png.size > 1000 && png[1] == 'P'.code.toByte() && png[2] == 'N'.code.toByte()) { "Not a PNG: ${png.size} bytes" }
    }
}
