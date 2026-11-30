@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasParent
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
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

    /**
     * Opens the players and selects the first player whose account is in [state]: "No email" (no account and no email)
     * or "No account" (an email but no account yet). An invitation that went out in another test leaves an account
     * behind, so the test picks the row by its state and not by its place in the list.
     */
    private fun openPlayersWithOnePlayerSelected(state: String = "No email") {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Players & results")
        c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.waitForText("Select all shown (", substring = true)
        // The check box of a row that shows the state. The row shows it as the description of its badge.
        val box = rowCheckbox and hasParent(hasClickAction() and hasAnyDescendant(hasText(state) or hasContentDescription(state)))
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(box, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        c.onAllNodes(box, useUnmergedTree = true).onFirst().performSemanticsAction(SemanticsActions.OnClick)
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
        // The account stays after the test, so a run again of the test needs another email.
        val email = "typed.guest.${kotlin.random.Random.nextInt(1_000_000)}@example.test"
        openPlayersWithOnePlayerSelected()
        c.clickButton("Send 1 emails")
        c.waitForText("Emails are missing")
        c.onAllNodes(androidx.compose.ui.test.hasSetTextAction() and androidx.compose.ui.test.hasText("")).onLast()
            .performTextInput(email)
        c.clickLastButton("Send (1)")
        // When the send ends, a summary counts what happened.
        c.waitForText("Done")
        c.waitForText("Invited")
        val mails = E2eApi.sentEmails()
        check(mails.size == 1 && mails[0].getString("to") == email) { "Unexpected emails: $mails" }
    }

    @Test
    fun aPlayerWithAnEmailGetsTheAccountAndTheResetEmail() = e2e {
        E2eApi.setSlotEmails("test-live-ongoing")
        openPlayersWithOnePlayerSelected("No account")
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
        openPlayersWithOnePlayerSelected("No account")
        c.clickButton("Send 1 emails")
        // The summary lists the player that got no email, with the reason.
        // The section "Not sent" has the count in a badge beside its title.
        c.waitForText("Not sent")
        c.waitForText("The email could not be sent. Try again.", substring = true)
        check(E2eApi.sentEmails().isEmpty()) { "An email left although the mailbox refused it." }
    }
}
