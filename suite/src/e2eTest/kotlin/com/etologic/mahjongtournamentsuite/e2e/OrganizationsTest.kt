@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.Test

/**
 * The Organizations screen of a Super Admin (the Clubs button of the tournament list): the list of the seed, its search,
 * and the form of an organization, which saves with the floating button and asks before it loses changes.
 */
class OrganizationsTest : AdminE2eTest() {
    private fun openOrganizations() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Clubs")
        c.waitForText("New organization")
        c.waitForText("Madrid Mahjong Club")
    }

    @Test
    fun theListShowsTheOrganizationsOfTheSeed() = e2e {
        openOrganizations()
        listOf("Uppsala Mahjong Club", "Barcelona Mahjong Club", "Asturias Mahjong Club").forEach { c.scrollListTo(it) }
        c.scrollListTo("Federación Española de Mahjong")
    }

    @Test
    fun theSearchFiltersTheList() = e2e {
        openOrganizations()
        c.field("Search").performTextInputText("Uppsala")
        c.waitForText("Uppsala Mahjong Club")
        c.waitForNoText("Madrid Mahjong Club")
        c.field("Search").performTextReplacementText("no such club")
        c.waitForText("No matches")
    }

    @Test
    fun aNewOrganizationAsksForItsNameAndCountry() = e2e {
        openOrganizations()
        c.clickButton("New organization")
        c.waitForText("Type")
        // Create shows once the form has a change.
        c.assertNoText("Create")
        c.clickButton("Federation")
        c.clickButton("Create")
        c.waitForText("Write the name of the organization.")
        c.waitForText("Choose the country of the organization.")
    }

    @Test
    fun anOrganizationIsCreatedAndDeleted() = e2e {
        val name = "E2E Club ${currentTimeMillis() % 100_000}"
        openOrganizations()
        c.clickButton("New organization")
        c.field("Name").performTextInputText(name)
        c.chooseInSelectField("Country", "Spain")
        c.clickButton("Create")
        c.waitForNoText("Write the name of the organization.")
        c.scrollListTo(name)
        // Its form opens from the list, with the Delete button at the end.
        c.clickButton(name)
        c.waitForText("Edit organization")
        c.scrollListTo("Delete")
        c.clickButton("Delete")
        c.waitForText("Delete the organization?")
        c.clickLastButton("Delete")
        c.waitForNoText("Delete the organization?")
        c.waitForText("Madrid Mahjong Club")
        c.waitForNoText(name)
    }

    @Test
    fun backWithChangesAsksAndDiscardKeepsTheOrganization() = e2e {
        openOrganizations()
        c.clickButton("Asturias Mahjong Club")
        c.waitForText("Edit organization")
        c.field("Name").performTextReplacementText("Asturias renamed by a test")
        c.clickButton("Back")
        c.waitForText("Unsaved changes")
        // Cancel stays in the form with the change.
        c.clickButton("Cancel")
        c.waitForNoText("Unsaved changes")
        c.waitForText("Asturias renamed by a test")
        c.clickButton("Back")
        c.clickButton("Discard")
        c.waitForText("New organization")
        c.scrollListTo("Asturias Mahjong Club")
        c.assertNoText("Asturias renamed by a test")
    }

    @Test
    fun anUntouchedFormClosesWithoutAsking() = e2e {
        openOrganizations()
        c.clickButton("Madrid Mahjong Club")
        c.waitForText("Edit organization")
        c.assertNoText("Save")
        c.clickButton("Back")
        c.waitForText("New organization")
        c.assertNoText("Unsaved changes")
    }

    @Test
    fun anEditorHasNoClubsButton() = e2e {
        start(E2eAccounts.EDITOR)
        c.waitForText("EMA players")
        c.assertNoText("Clubs")
    }
}
