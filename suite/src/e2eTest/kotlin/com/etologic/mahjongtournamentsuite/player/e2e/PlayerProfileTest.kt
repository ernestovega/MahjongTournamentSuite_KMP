@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.performTextReplacementText
import com.etologic.mahjongtournamentsuite.e2e.text
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

/** The profile of a player: the data of the account, the private alias, the version that copies with a tap, and the delete. */
class PlayerProfileTest : PlayerE2eTest() {
    private fun openProfile() {
        start(E2eAccounts.PLAYER, ready = "Mine")
        c.clickButton("Profile")
        c.waitForText("Alias")
    }

    private fun aliasText(): String = c.field("Alias").fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    @Test
    fun theProfileShowsTheDataOfTheAccount() = e2e {
        openProfile()
        c.waitForText(E2eAccounts.PLAYER)
        listOf("Email", "EMA number", "Theme", "Show my photo publicly").forEach { c.scrollListTo(it) }
    }

    @Test
    fun aNewAliasIsSavedAndStays() = e2e {
        openProfile()
        val before = aliasText()
        // A test stopped halfway may have left its alias: the new one is always another.
        val next = if (before == "E2E alias") "E2E alias 2" else "E2E alias"
        // Save works only for a change.
        c.onNode(hasText("Save") and hasClickAction()).assertIsNotEnabled()
        c.field("Alias").performTextReplacementText(next)
        // Saving closes the profile.
        c.clickButton("Save")
        c.waitForNoText("Alias")
        // The same Profile button: a second press within half a second does nothing.
        E2ePlatform.sleep(700)
        c.clickButton("Profile")
        c.waitForText(next)
        // The alias of the account goes back for the other tests.
        c.field("Alias").performTextReplacementText(before)
        c.clickButton("Save")
        c.waitForNoText("Alias")
    }

    @Test
    fun anEmptyAliasCannotBeSaved() = e2e {
        openProfile()
        c.field("Alias").performTextReplacementText("")
        c.onNode(hasText("Save") and hasClickAction()).assertIsNotEnabled()
    }

    @Test
    fun theVersionIsCopiedWithATap() = e2e {
        openProfile()
        val version = SemanticsMatcher("the version of the app") { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { Regex("^v\\d+\\.\\d+\\.\\d+").containsMatchIn(it.text) } == true
        }
        // The notice shows for 2 seconds: the clock of the test stops, or it would pass them at once.
        c.mainClock.autoAdvance = false
        try {
            c.onAllNodes(version and hasClickAction()).onFirst().performClick()
            c.mainClock.advanceTimeBy(300)
            c.waitForText("Copied: 1.", substring = true)
        } finally {
            c.mainClock.autoAdvance = true
        }
    }

    /** The EMA number is read only and a tap copies it (Ernesto, 2026-12-01). */
    @Test
    fun theEmaNumberIsCopiedWithATap() = e2e {
        openProfile()
        c.waitForText("EMA number")
        c.mainClock.autoAdvance = false
        try {
            c.onNodeWithTag("profile-ema-number").performClick()
            c.mainClock.advanceTimeBy(300)
            c.waitForText("Copied: 1000", substring = true)
        } finally {
            c.mainClock.autoAdvance = true
        }
    }

    @Test
    fun anAccountWithoutAnEmaNumberSaysSo() = e2e {
        start(E2eAccounts.STRANGER, ready = "Mine")
        c.clickButton("Profile")
        c.waitForText("Alias")
        c.waitForText("No EMA number")
    }

    /**
     * The food restrictions belong to the profile (Ernesto, 2026-12-02): new ones need the consent of the person, and
     * they stay for the next time. The account plays in no tournament, so no registration asks to change too.
     */
    @Test
    fun foodRestrictionsNeedTheConsentAndStayInTheProfile() = e2e {
        start(E2eAccounts.STRANGER, ready = "Mine")
        c.clickButton("Profile")
        c.waitForText("Alias")
        c.scrollListTo("Food restrictions")
        c.onNodeWithTag("profile-food").performTextReplacementText("E2E vegetarian")
        c.scrollListTo("I agree that the app keeps this information to fill in my registrations.")
        c.onNode(hasText("Save") and hasClickAction()).assertIsNotEnabled()
        c.onNodeWithTag("profile-food-consent").performClick()
        c.clickButton("Save")
        c.waitForNoText("Alias")
        E2ePlatform.sleep(700)
        c.clickButton("Profile")
        c.scrollListTo("E2E vegetarian")
        // Empty again for the other tests: no restrictions need no consent.
        c.onNodeWithTag("profile-food").performTextReplacementText("")
        c.clickButton("Save")
        c.waitForNoText("Alias")
    }

    @Test
    fun deletingTheAccountAsksFirstAndCancelKeepsIt() = e2e {
        openProfile()
        c.scrollListTo("Delete my account")
        c.clickButton("Delete my account")
        c.waitForText("Delete your account?")
        c.clickButton("Close")
        c.waitForNoText("Delete your account?")
        c.waitForText("Alias")
    }

    @Test
    fun theCrossClosesTheProfile() = e2e {
        openProfile()
        c.clickButton("Close")
        c.waitForNoText("Alias")
        c.waitForText("Mine")
    }
}
