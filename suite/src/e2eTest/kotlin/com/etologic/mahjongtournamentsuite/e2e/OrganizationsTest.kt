@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import kotlin.test.Test

/**
 * The Organizations screen of a Super Admin (the Clubs button of the tournament list): the list of the seed, its search,
 * the page of an organization, and its form (EDIT on the page), which saves with the floating button and asks before it
 * loses changes.
 */
class OrganizationsTest : AdminE2eTest() {
    private fun openOrganizations() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Clubs")
        c.waitForText("New organization")
        c.waitForText("Test Mahjong Club")
    }

    /** An organization opens its page from the list; EDIT on the page opens its form. */
    private fun openEditorOf(name: String) {
        c.clickButton(name)
        c.waitForText("Edit")
        c.clickButton("Edit")
        c.waitForText("Edit organization")
    }

    /** Leaves the page of an organization for the list. */
    private fun closePageOf(name: String) {
        c.waitForNoText("Edit organization")
        // The page is a window over the list: its Back is the one of the top window.
        c.clickBackOf(name)
        c.waitForNoText("Edit")
        c.waitForText("New organization")
    }

    @Test
    fun theListShowsTheOrganizationsOfTheSeed() = e2e {
        openOrganizations()
        // The test backend has two clubs, both in Spain: the country filter counts them.
        c.waitForText("Test Club With A Broken Logo")
        c.waitForText("ES (2)")
        // The items show the flag and only the type.
        c.waitForText("Club")
    }

    @Test
    fun theSearchFiltersTheList() = e2e {
        openOrganizations()
        c.field("Search").performTextInputText("Broken")
        c.waitForText("Test Club With A Broken Logo")
        c.waitForNoText("Test Mahjong Club")
        // The hint "Search" goes away with the text: the X empties the field, and then it has the hint again.
        c.clickButton("Clear search")
        c.waitForText("Test Mahjong Club")
        c.field("Search").performTextInputText("no such club")
        c.waitForText("No matches")
    }

    @Test
    fun aNewOrganizationAsksForItsNameAndCountry() = e2e {
        openOrganizations()
        c.clickButton("New organization")
        c.waitForText("Federation")
        // Create works once the form has a change.
        c.assertNoEnabledButton("Create")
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
        // Its form opens from its page, with the Delete button at the end (it has no tournaments).
        openEditorOf(name)
        c.scrollListTo("Delete")
        c.clickButton("Delete")
        c.waitForText("Delete the organization?")
        c.clickLastButton("Delete")
        c.waitForNoText("Delete the organization?")
        c.waitForText("Test Mahjong Club")
        c.waitForNoText(name)
    }

    @Test
    fun backWithChangesAsksAndDiscardKeepsTheOrganization() = e2e {
        openOrganizations()
        openEditorOf("Test Club With A Broken Logo")
        c.field("Name").performTextReplacementText("Club renamed by a test")
        c.clickBackOf("Edit organization")
        c.waitForText("Unsaved changes")
        // Cancel stays in the form with the change.
        c.clickButton("Close")
        c.waitForNoText("Unsaved changes")
        c.waitForText("Club renamed by a test")
        // Right after a dialog closes, a press can be lost: press Back again until the warning shows.
        repeat(3) {
            if (!c.isOnScreen("Unsaved changes")) {
                c.clickBackOf("Edit organization")
                E2ePlatform.sleep(1_000)
            }
        }
        c.waitForText("Unsaved changes")
        c.clickButton("Discard")
        closePageOf("Test Club With A Broken Logo")
        c.waitForText("Test Club With A Broken Logo")
        c.assertNoText("Club renamed by a test")
    }

    @Test
    fun anUntouchedFormClosesWithoutAsking() = e2e {
        openOrganizations()
        openEditorOf("Test Mahjong Club")
        c.assertNoEnabledButton("Save")
        c.clickBackOf("Edit organization")
        closePageOf("Test Mahjong Club")
        c.assertNoText("Unsaved changes")
    }

    @Test
    fun anEditorSeesTheOrganizationsButCannotCreateOne() = e2e {
        start(E2eAccounts.EDITOR)
        c.clickButton("Clubs")
        c.waitForText("Organizations")
        c.waitForText("Test Mahjong Club")
        c.assertNoText("New organization")
    }
}
