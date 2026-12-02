@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.Test

/**
 * The Roles screen of a Super Admin (Users > Roles): the standard roles, which only open to read and duplicate, and the
 * custom ones, which are created, renamed and deleted.
 */
class RolesTest : AdminE2eTest() {
    private fun openRoles() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Users")
        c.waitForText("New user")
        c.clickButton("Roles")
        c.waitForText("Standard roles")
    }

    @Test
    fun theScreenListsTheStandardAndTheCustomRoles() = e2e {
        openRoles()
        c.waitForText("Custom roles")
        c.waitForText("New role")
        listOf("Editor", "Club Admin").forEach { c.waitForText(it) }
    }

    @Test
    fun aStandardRoleOnlyOpensToReadAndDuplicate() = e2e {
        openRoles()
        c.clickButton("Editor")
        c.waitForText("Duplicate")
        c.waitForText("See the tournament")
        c.assertNoText("Delete role")
        c.clickButton("Close")
        c.waitForNoText("Duplicate")
    }

    @Test
    fun aDuplicatedRoleIsSavedAndThenDeleted() = e2e {
        openRoles()
        c.clickButton("Editor")
        c.clickButton("Duplicate")
        c.waitForText("New role")
        c.field("Name").performTextReplacementText(ROLE)
        c.clickButton("Save")
        c.waitForNoText("Builds on")
        c.scrollListTo(ROLE)
        c.clickButton(ROLE)
        c.waitForText("Edit role")
        c.clickButton("Delete role")
        c.waitForText("Delete this role?")
        c.clickLastButton("Delete role")
        c.waitForNoText("Delete this role?")
        c.waitForNoText(ROLE)
    }

    @Test
    fun aNewRoleCannotTakeTheNameOfAnother() = e2e {
        openRoles()
        c.clickButton("Editor")
        c.clickButton("Duplicate")
        c.field("Name").performTextReplacementText(ROLE_TWICE)
        c.clickButton("Save")
        c.waitForNoText("Builds on")
        c.clickButton("New role")
        c.field("Name").performTextReplacementText(ROLE_TWICE)
        c.waitForText("Another role already has this name.")
        c.clickButton("Cancel")
        // Leaves no role behind.
        c.clickButton(ROLE_TWICE)
        c.clickButton("Delete role")
        c.clickLastButton("Delete role")
        c.waitForNoText(ROLE_TWICE)
    }

    @Test
    fun backReturnsToTheUsers() = e2e {
        openRoles()
        c.clickButton("Back")
        c.waitForText("New user")
    }

    private companion object {
        const val ROLE = "E2E role"
        const val ROLE_TWICE = "E2E role twice"
    }
}
