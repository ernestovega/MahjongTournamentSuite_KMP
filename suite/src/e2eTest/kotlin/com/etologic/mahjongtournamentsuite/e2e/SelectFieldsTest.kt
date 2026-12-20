@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.e2e

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import kotlin.test.Test

/**
 * The host country and time zone fields of the new tournament form.
 * A tap on the field shows all options. On a touch screen the keyboard stays closed; on a computer the search field of
 * the menu takes the focus so the user types at once (Ernesto, 19-dic-2026). The search field filters the options.
 */
@OptIn(ExperimentalTestApi::class)
class SelectFieldsTest : AdminE2eTest() {
    private fun openForm() {
        start(E2eAccounts.ADMIN, ready = "New tournament")
        c.clickButton("New tournament")
        c.waitForText("Short name")
        c.waitUntil(timeoutMillis = 5_000) { !keyboardShown() }
    }

    private fun keyboardShown() = c.keyboardShown()

    /** After opening a long menu: the search has the focus on a computer, and nothing has it on a touch screen. */
    private fun checkMenuFocus(message: String) {
        if (E2ePlatform.focusesMenuSearch) {
            val search = hasTestTag("select-search") and isFocused()
            c.waitUntil(timeoutMillis = 5_000) { c.onAllNodes(search).fetchSemanticsNodes().isNotEmpty() }
        } else {
            check(!keyboardShown()) { message }
        }
    }

    private fun count(name: String) = c.onAllNodes(hasText(name)).fetchSemanticsNodes().size

    // The menu lists the zones in order. The first ones are in Africa.
    private fun countZones() = c.onAllNodes(hasText("Africa/", substring = true)).fetchSemanticsNodes().size

    private fun pause() = E2ePlatform.sleep(1_500)

    @Test
    fun timeZoneFieldOpensTheMenuWithoutKeyboardAndOnlyPicks() = e2e {
        openForm()
        c.clickButton("Venue")
        c.selectField("Time zone").performScrollToNodeSafe()
        val others = countZones()
        pause()
        c.selectField("Time zone").performClick()
        c.waitUntil(timeoutMillis = 5_000) { countZones() > others }
        checkMenuFocus("The time zone field must not open the keyboard.")
        pause()
    }

    @Test
    fun countryFieldShowsAllCountriesWithoutKeyboard() = e2e {
        openForm()
        c.clickButton("Venue")
        val spain = count("Spain")
        pause()
        c.selectField("Country").performClick()
        c.waitUntil(timeoutMillis = 5_000) { count("Spain") > spain && count("Italy") > 0 }
        pause()
        checkMenuFocus("The keyboard must stay closed after a tap on the field.")
    }

    @Test
    fun countrySearchFieldFiltersTheMenu() = e2e {
        openForm()
        c.clickButton("Venue")
        val italy = count("Italy")
        c.selectField("Country").performClick()
        c.waitUntil(timeoutMillis = 5_000) { count("Italy") > italy }
        val spain = count("Spain")
        c.onNode(androidx.compose.ui.test.hasTestTag("select-search")).performClick()
        c.onNode(androidx.compose.ui.test.hasTestTag("select-search")).performTextInputText("ita")
        c.waitUntil(timeoutMillis = 5_000) { count("Spain") < spain }
        pause()
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.performScrollToNodeSafe() {
    runCatching { performScrollTo() }
}
