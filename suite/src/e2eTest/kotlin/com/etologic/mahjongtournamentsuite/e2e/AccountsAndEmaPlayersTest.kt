@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import kotlin.test.Test

/**
 * Users and EMA players after the redesign of 2-dic: a row opens its details (beside the list on a wide window, as a
 * page on a narrow one), and the account and the EMA player are edited in forms with sections, like the organization.
 * The account form finds the EMA player as you type (Ernesto, 2026-12-01). These tests save nothing.
 */
class AccountsAndEmaPlayersTest : AdminE2eTest() {
    private fun openAccount(email: String) {
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.scrollListTo(email)
        c.clickButton(email)
        c.waitForText("Send password-reset email")
    }

    /** Leaves a form without saving: an untouched form closes at once, a touched one asks first. */
    private fun leaveForm(title: String) {
        c.clickBackOf(title)
        c.waitForAnyText("Discard", "Send password-reset email", "New user", "New player")
        if (c.isOnScreen("Discard")) c.clickButton("Discard")
    }

    @Test
    fun anAccountShowsItsDetailsAndItsActions() = e2e {
        openAccount("outsider@e2e.test")
        listOf("Permissions", "Disable account", "Delete account", "Edit").forEach { c.scrollListTo(it) }
    }

    @Test
    fun editOpensTheFormOfTheAccountAndBackClosesIt() = e2e {
        openAccount("outsider@e2e.test")
        c.clickButton("Edit")
        c.waitForText("Edit account")
        c.waitForText("outsider@e2e.test")
        c.scrollListTo("Role")
        leaveForm("Edit account")
        c.waitForNoText("Edit account")
    }

    @Test
    fun theEmaNumberOfAnAccountIsFoundAsYouType() = e2e {
        // The account has no EMA number, so its form shows the search of the EMA registry.
        openAccount("stranger@e2e.test")
        c.clickButton("Edit")
        c.waitForText("Edit account")
        c.scrollListTo("Player")
        c.onNodeWithTag("user-ema-search").performTextInputText("carmen alv")
        c.waitForText("CARMEN ALVAREZ", substring = true)
        leaveForm("Edit account")
        c.waitForNoText("Edit account")
    }

    @Test
    fun newUserOpensAnEmptyFormThatClosesWithoutAsking() = e2e {
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.clickButton("New user")
        c.waitForText("Add account")
        leaveForm("Add account")
        c.waitForNoText("Add account")
        c.waitForText("New user")
    }

    @Test
    fun anEmaPlayerOpensItsDetailsAndItsForm() = e2e {
        start(E2eAccounts.ADMIN)
        c.clickButton("EMA players")
        c.waitForText("160 players · 8 countries")
        c.onNode(hasTestTag("admin-search")).performTextInputText("10000119")
        c.clickButton("CARMEN ALVAREZ")
        c.clickButton("Edit")
        c.waitForText("Edit player")
        leaveForm("Edit player")
        c.waitForNoText("Edit player")
    }

    @Test
    fun newPlayerOpensTheFormOfAnEmaPlayer() = e2e {
        start(E2eAccounts.ADMIN)
        c.clickButton("EMA players")
        c.waitForText("160 players · 8 countries")
        c.clickButton("New player")
        // The form has the same title as the button under it.
        c.waitUntil(timeoutMillis = 30_000) { c.onAllNodes(androidx.compose.ui.test.hasText("New player")).fetchSemanticsNodes().size > 1 }
        leaveForm("New player")
        c.waitForText("160 players · 8 countries")
    }
}
