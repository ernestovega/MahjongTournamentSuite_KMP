@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2eApi
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.clickLastButton
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test
import kotlin.test.assertTrue

/** The More menu of the player part: how the draw works, Support with its form, and the Credits. */
class PlayerInfoMenuTest : PlayerE2eTest() {
    private fun isShown(label: String) = c.onAllNodes((hasText(label) or hasContentDescription(label)) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()

    /** The options are in the More menu on a wide screen, and in the Menu of the top bar on a phone. */
    private fun openOption(option: String) {
        start(E2eAccounts.PLAYER, ready = "Mine")
        if (!isShown(option)) c.clickButton(if (isShown("More")) "More" else "Menu")
        c.clickButton(option)
    }

    @Test
    fun theCreditsNameTheTilesTheGongAndTheFlags() = e2e {
        openOption("Credits")
        c.waitForText("By Martin Persson.")
        c.waitForText("Gong sound")
        c.scrollListTo("Flags and icons")
        c.clickLastButton("Close")
        c.waitForNoText("By Martin Persson.")
        c.waitForText("Mine")
    }

    @Test
    fun theDrawIsExplained() = e2e {
        openOption("How does the draw work?")
        c.waitForText("How the draw works")
        c.scrollListTo("What it guarantees")
    }

    @Test
    fun supportAsksForTheEmailAndTheMessageBeforeSending() = e2e {
        openOption("Support")
        c.waitForText("Write to us and we will answer you by email.")
        c.clickLastButton("Send")
        c.waitForText("Enter your email, so we can answer you.")
        c.clickLastButton("Close")
        c.field("Email").performTextInputText(E2eAccounts.PLAYER)
        // The same button: a second press within half a second does nothing.
        E2ePlatform.sleep(700)
        c.clickLastButton("Send")
        c.waitForText("Write your message.")
    }

    @Test
    fun aSupportMessageReachesTheMailboxAndTheFormCloses() = e2e {
        E2eApi.clearEmails()
        openOption("Support")
        c.field("Email").performTextInputText(E2eAccounts.PLAYER)
        c.field("Message").performTextInputText("E2E support message")
        c.clickLastButton("Send")
        c.waitForText("Message sent. We will answer you by email as soon as we can.")
        c.clickLastButton("Close")
        c.waitForText("Mine")
        val mail = E2eApi.sentEmails().map { it.toString() }
        assertTrue(mail.any { "E2E support message" in it }, "The support message did not reach the mailbox: $mail")
    }

    @Test
    fun backFromSupportReturnsHome() = e2e {
        openOption("Support")
        c.waitForText("Write to us and we will answer you by email.")
        c.clickButton("Back")
        c.waitForText("Mine")
    }
}
