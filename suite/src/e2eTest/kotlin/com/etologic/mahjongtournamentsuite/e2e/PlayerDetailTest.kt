@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * The details of a player of the tournament: a tap on a row with a player opens them, beside the list on a wide screen
 * and as a page of their own on a phone. They show the account, the email, the table of every round and the team, and
 * hold the actions of that one person.
 */
class PlayerDetailTest : AdminE2eTest() {
    @BeforeTest
    fun emptyMailBox() = onlyWithBackend { E2eApi.clearEmails() }

    @AfterTest
    fun restoreData() = onlyWithBackend { E2eApi.reset(LIVE_ID, UPCOMING_ID) }

    private fun openDetailsOf(player: String, tournament: String = LIVE) {
        start(E2eAccounts.ADMIN, ready = PROFILE_BUTTON)
        c.openTournament(tournament)
        // A tournament with open slots opens on its players.
        c.waitForTournamentScreenOr("Tournament players")
        if (c.isTournamentScreen()) c.clickMoreMenuButton("Players")
        c.waitForText("Tournament players")
        c.scrollListTo(player)
        if (tournament == UPCOMING) {
            // Before the start the row also has "Select RAUL RUIZ", and a tap at its middle can land on what the row
            // holds (Android): the row, by its exact text and its own click action.
            c.onAllNodes(hasText(player) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        } else {
            c.onAllNodes(hasText(player) and hasClickAction()).onFirst().performClick()
        }
        c.waitForText("Tables by round")
    }

    @Test
    fun aPlayerShowsTheAccountTheTablesOfEveryRoundAndTheTeam() = e2e {
        // Elena MARTIN (player 3) is the EMA player of the seed account seated@e2e.test.
        openDetailsOf(WITH_ACCOUNT)
        c.waitForText("PLAYER 3")
        c.waitForText("POR · EMA 10000029")
        c.waitForText("Has account")
        c.waitForText(WITH_ACCOUNT_EMAIL)
        // Six rounds: three played, the fourth in play and two to come.
        listOf("R1", "R4", "R6").forEach { c.waitForText(it) }
        c.waitForText("In play")
        c.waitForText("Not started")
        c.waitForText("With LUCIA PEREZ, JORGE MARTIN, LUCIA DIAZ")
        // A player with an account gets a reminder, not an invitation; a tournament that started substitutes, not clears.
        listOf("Remind", "Edit account", "Substitute", "Edit team").forEach { c.waitForText(it) }
        c.assertNoText("Clear")
    }

    @Test
    fun closeHidesTheDetails() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        // A wide screen has the cross of the panel; a phone has the Back of the page.
        if (c.isOnScreen("Close")) c.clickButton("Close") else c.clickBackOf("PLAYER 3")
        c.waitForNoText("Tables by round")
        c.waitForText("Tournament players")
    }

    @Test
    fun remindAsksFirstAndCancelSendsNothing() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        c.clickButton("Remind")
        c.waitForText("Send emails")
        c.waitForText("Reminder, they already have an account")
        c.clickButton("Cancel")
        c.waitForNoText("Send emails")
        check(E2eApi.sentEmails().isEmpty()) { "Cancel sent an email" }
    }

    @Test
    fun aConfirmedReminderGoesToTheEmailOfTheAccount() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        c.clickButton("Remind")
        c.clickButton("Send 1 emails")
        c.waitUntil(timeoutMillis = 30_000) { E2eApi.sentEmails().isNotEmpty() }
        val mails = E2eApi.sentEmails()
        check(mails.size == 1 && mails[0].getString("to") == WITH_ACCOUNT_EMAIL) { "Unexpected emails: $mails" }
    }

    @Test
    fun aPlayerWithoutEmailSaysSoAndTheEmailIsTypedFromTheDetails() = e2e {
        openDetailsOf(WITHOUT_EMAIL)
        c.waitForText("No email yet")
        // Without an account, the action is the invitation.
        c.waitForText("Invite")
        c.clickButton("Edit email")
        c.waitForText(WITHOUT_EMAIL.uppercase())
        c.field("Email").performTextInputText("luis.perez@example.test")
        c.clickButton("Save")
        c.waitForText("luis.perez@example.test")
        c.waitForNoText("No email yet")
    }

    @Test
    fun cancelOfTheEmailKeepsThePlayerWithoutEmail() = e2e {
        openDetailsOf(WITHOUT_EMAIL)
        c.clickButton("Edit email")
        c.field("Email").performTextInputText("never.saved@example.test")
        c.clickButton("Cancel")
        c.waitForText("No email yet")
        c.assertNoText("never.saved@example.test")
    }

    @Test
    fun anInvitationThatTheMailboxRefusesSaysSoAndNamesThePlayer() = e2e {
        // The test mailbox refuses the addresses that start with "fail.".
        E2eApi.setSlotEmails(LIVE_ID, prefix = "fail.")
        openDetailsOf(WITHOUT_EMAIL)
        c.waitForText("fail.slot39@example.test")
        c.clickButton("Invite")
        c.clickButton("Send 1 emails")
        c.waitForText("Not all emails were sent")
        c.waitForText("The email could not be sent. Try again.")
        c.clickButton("OK")
        c.waitForNoText("Not all emails were sent")
    }

    @Test
    fun editAccountOpensTheAccountOfThePlayerInUsers() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        c.clickButton("Edit account")
        c.waitForText("10000029 · Elena MARTIN")
        listOf("Send password-reset email", "Disable account", "Delete account").forEach { c.waitForText(it) }
    }

    @Test
    fun editTeamOpensTheTeamOfThePlayer() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        c.clickButton("Edit team")
        c.waitForText("Edit team 1")
        c.waitForText("Team name")
        c.clickButton("Cancel")
        c.waitForNoText("Team name")
    }

    @Test
    fun substituteOpensTheSubstitutionOfThePlayer() = e2e {
        openDetailsOf(WITH_ACCOUNT)
        c.clickButton("Substitute")
        c.waitForText("Substitution")
        c.waitForText("First round of the substitute")
        c.clickButton("Cancel")
        c.waitForText("Tables by round")
    }

    @Test
    fun beforeTheStartTheDetailsChangeOrClearThePlayer() = e2e {
        openDetailsOf("Raul RUIZ", UPCOMING)
        c.waitForText("Change player")
        c.assertNoText("Substitute")
        c.clickButton("Clear")
        c.waitForText("Clear assignment?")
        c.clickButton("Cancel")
        c.waitForNoText("Clear assignment?")
        c.waitForText("Raul RUIZ")
    }

    @Test
    fun changePlayerPutsAnotherEmaPlayerInTheSlot() = e2e {
        openDetailsOf("Raul RUIZ", UPCOMING)
        c.clickButton("Change player")
        c.waitForText("ASSIGN EMA PLAYER TO PLAYER 1")
        // Carmen ALVAREZ (10000119) is in the registry but not in this tournament.
        c.field("Search EMA players").performTextInputText("10000119")
        c.clickButton("CARMEN ALVAREZ")
        c.waitUntil(timeoutMillis = 30_000) { slotOne().optString("assignedEmaId") == "10000119" }
        c.waitForText("Carmen ALVAREZ")
    }

    @Test
    fun cancelOfChangePlayerKeepsThePlayer() = e2e {
        openDetailsOf("Raul RUIZ", UPCOMING)
        c.clickButton("Change player")
        c.waitForText("ASSIGN EMA PLAYER TO PLAYER 1")
        c.clickButton("Cancel")
        c.waitForNoText("ASSIGN EMA PLAYER TO PLAYER 1")
        check(slotOne().optString("assignedEmaId") == "10000084") { "Cancel changed the player" }
    }

    private fun slotOne() = E2eApi.call("GET", "/public/tournaments/$UPCOMING_ID/players").json().getJSONArray("players").let { players ->
        (0 until players.length()).map { players.getJSONObject(it) }.first { it.getInt("id") == 1 }
    }

    private companion object {
        const val LIVE = "Test - Live ongoing tournament"
        const val WITH_ACCOUNT = "Elena MARTIN"
        const val WITH_ACCOUNT_EMAIL = "seated@e2e.test"

        /** Player 39, far from the first players without email that the invitation tests take. */
        const val WITHOUT_EMAIL = "Luis PEREZ"
        const val LIVE_ID = "test-live-ongoing"
        const val UPCOMING = "Test - Registered, not started"
        const val UPCOMING_ID = "test-registration-open"
    }
}
