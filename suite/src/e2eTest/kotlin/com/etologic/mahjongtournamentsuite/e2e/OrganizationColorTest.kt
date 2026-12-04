@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performTextReplacement
import kotlin.test.Test

/** The color of a new organization, chosen in the color dialog that its sample opens. Nothing is saved. */
class OrganizationColorTest : AdminE2eTest() {
    private fun openColorDialog() {
        start(E2eAccounts.ADMIN)
        c.clickButton("Clubs")
        c.clickButton("New organization")
        c.scrollListTo("Choose the color")
        c.clickButton("Choose the color")
        c.waitForText("Brightness")
    }

    /** The field of the dialog: the form behind it has a Color field too. */
    private fun dialogColorField() = c.onAllNodes(hasSetTextAction() and hasText("Color")).onLast()

    private fun formColorIs(hex: String) = c.waitUntil(timeoutMillis = 10_000) {
        c.onAllNodes(hasSetTextAction() and hasText("Color") and hasText(hex, substring = true, ignoreCase = true)).fetchSemanticsNodes().size == 1
    }

    @Test
    fun aColorTypedInTheDialogGoesToTheForm() = e2e {
        openColorDialog()
        dialogColorField().performTextReplacement("#1A7F37")
        c.clickLastButton("OK")
        c.waitForNoText("Brightness")
        formColorIs("#1A7F37")
    }

    @Test
    fun aColorWithoutItsHashCannotBeChosen() = e2e {
        openColorDialog()
        dialogColorField().performTextReplacement("1A7F37")
        c.onAllNodes(hasText("OK") and hasClickAction()).onLast().assertIsNotEnabled()
    }

    @Test
    fun cancelKeepsTheColorOfTheForm() = e2e {
        openColorDialog()
        dialogColorField().performTextReplacement("#123456")
        c.clickLastButton("Cancel")
        c.waitForNoText("Brightness")
        check(c.onAllNodes(hasText("123456", substring = true)).fetchSemanticsNodes().isEmpty()) { "Cancel kept the color" }
    }
}
