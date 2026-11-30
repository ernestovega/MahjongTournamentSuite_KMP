@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Invitations create the account of a player from the email of the import. They go out from the selection of the players
 * list (30-nov: no Invitations dialog any more). The local backend keeps the emails in memory.
 */
class InvitationsTest : AdminE2eTest() {
    private val rowCheckbox = SemanticsMatcher.keyIsDefined(SemanticsProperties.ToggleableState) and hasClickAction()

    @BeforeTest
    fun emptyMailBox() = onlyWithBackend { E2eApi.clearEmails() }

    @AfterTest
    fun restoreData() = onlyWithBackend {
        E2eApi.reset("test-live-ongoing")
        E2eApi.clearEmails()
    }

    /** Opens the players and selects the last player of the list, a player without account. */
    private fun openPlayersWithOnePlayerSelected() {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Players & results")
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.waitForText("Select all shown (", substring = true)
        c.onAllNodes(rowCheckbox).onLast().performClick()
        c.waitForText("1 selected")
        c.clickButton("Invite (1)")
    }

    @Test
    fun aPlayerWithoutEmailShowsAWarningAndTheSendAsksForTheEmail() = e2e {
        openPlayersWithOnePlayerSelected()
        // The confirmation says that the email gets typed in the next step.
        c.waitForText("Invitation, you type the email next")
        c.clickButton("Send 1 emails")
        c.waitForText("Emails are missing")
        check(E2eApi.sentEmails().isEmpty()) { "An email left although the player has no email." }
    }

    @Test
    fun theTypedEmailIsSavedAndTheInvitationGoesOut() = e2e {
        openPlayersWithOnePlayerSelected()
        c.clickButton("Send 1 emails")
        c.waitForText("Emails are missing")
        c.onAllNodes(androidx.compose.ui.test.hasSetTextAction() and androidx.compose.ui.test.hasText("")).onLast()
            .performTextInput("typed.guest@example.test")
        c.clickLastButton("Send (1)")
        // When the send ends, a summary counts what happened.
        c.waitForText("Done")
        c.waitForText("Invited")
        val mails = E2eApi.sentEmails()
        check(mails.size == 1 && mails[0].getString("to") == "typed.guest@example.test") { "Unexpected emails: $mails" }
    }

    @Test
    fun aPlayerWithAnEmailGetsTheAccountAndTheResetEmail() = e2e {
        E2eApi.setSlotEmails("test-live-ongoing")
        openPlayersWithOnePlayerSelected()
        c.waitForText("Invitation to create the account")
        c.clickButton("Send 1 emails")
        // When the send ends, a summary counts what happened.
        c.waitForText("Done")
        c.waitForText("Invited")
        val mails = E2eApi.sentEmails()
        check(mails.size == 1) { "Expected one email, found ${mails.size}." }
        check(mails[0].getString("to").endsWith("@example.test")) { "The email went to ${mails[0].getString("to")}." }
        check(mails[0].getString("subject").contains("password", ignoreCase = true)) { "The email does not ask the player to choose a password." }
    }

    @Test
    fun anEmailThatTheMailboxRefusesShowsTheFailureAndKeepsTheAccount() = e2e {
        E2eApi.setSlotEmails("test-live-ongoing", prefix = "fail.")
        openPlayersWithOnePlayerSelected()
        c.clickButton("Send 1 emails")
        // The summary lists the player that got no email, with the reason.
        // The section "Not sent" has the count in a badge beside its title.
        c.waitForText("Not sent")
        c.waitForText("The email could not be sent. Try again.", substring = true)
        check(E2eApi.sentEmails().isEmpty()) { "An email left although the mailbox refused it." }
    }
}
