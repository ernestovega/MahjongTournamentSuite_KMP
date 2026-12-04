@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.etologic.mahjongtournamentsuite.player.chooseImageFile
import com.etologic.mahjongtournamentsuite.player.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.player.e2e.PlayerE2eTest
import com.etologic.mahjongtournamentsuite.player.e2e.clickButton
import com.etologic.mahjongtournamentsuite.player.e2e.clickLastButton
import com.etologic.mahjongtournamentsuite.player.e2e.openTournament
import com.etologic.mahjongtournamentsuite.player.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.player.e2e.waitForText
import java.io.File
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Share of the ranking on a computer: a preview of the image, then Share saves the PNG where the save dialog says, here
 * a test folder. Close leaves without a file.
 */
class DesktopShareRankingTest : PlayerE2eTest() {
    private val folder = File(System.getProperty("java.io.tmpdir"), "mts-e2e-ranking-${System.nanoTime()}").apply { mkdirs() }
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

    private fun openShare() {
        start(E2eAccounts.PLAYER, ready = "My tournaments")
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Me")
        c.clickButton("Ranking")
        c.waitForNoText("No ranking yet")
        c.onNodeWithTag("ranking-share").performClick()
        c.waitForText("Share the ranking")
    }

    /** The Share of the dialog. The ranking behind it has a Share button too. */
    private fun shareInTheDialog() {
        c.onNode(hasText("Share") and hasClickAction() and hasAnyAncestor(hasTestTag("ranking-share-dialog"))).performScrollTo().performClick()
    }

    private fun png() = folder.listFiles().orEmpty().singleOrNull { it.name.endsWith(".png") }

    @Test
    fun shareSavesThePngOfTheRanking() = e2e {
        openShare()
        shareInTheDialog()
        c.waitUntil(timeoutMillis = 30_000) { png() != null }
        val bytes = png()!!.readBytes()
        check(bytes.size > 1000 && bytes[1] == 'P'.code.toByte() && bytes[2] == 'N'.code.toByte()) { "Not a PNG: ${bytes.size} bytes" }
    }

    @Test
    fun closeLeavesWithoutAFile() = e2e {
        openShare()
        // The buttons are at the end of the preview.
        c.onNode(hasText("Close") and hasClickAction() and hasAnyAncestor(hasTestTag("ranking-share-dialog"))).performScrollTo().performClick()
        c.waitForNoText("Share the ranking")
        check(png() == null) { "Close saved a file" }
    }

    @Test
    fun theRankingOfAPastRoundSaysWhichRoundItIs() = e2e {
        start(E2eAccounts.PLAYER, ready = "My tournaments")
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Me")
        c.clickButton("Ranking")
        c.waitForNoText("No ranking yet")
        c.onNodeWithTag("ranking-round").performClick()
        c.clickLastButton("After round 1")
        c.onNodeWithTag("ranking-share").performClick()
        c.waitForText("Share the ranking")
        c.waitForText("Ranking after round 1")
        shareInTheDialog()
        c.waitUntil(timeoutMillis = 30_000) { png() != null }
    }
}
