@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import com.etologic.mahjongtournamentsuite.e2e.E2eAccounts
import com.etologic.mahjongtournamentsuite.e2e.field
import com.etologic.mahjongtournamentsuite.e2e.isOnScreen
import com.etologic.mahjongtournamentsuite.e2e.waitForNoText
import com.etologic.mahjongtournamentsuite.e2e.waitForText
import kotlin.test.Test

/** The Rules of the player part: the list of the combinations, with its search and its folds, and the penalties. */
class PlayerRulesTest : PlayerE2eTest() {
    private fun isShown(label: String) = c.onAllNodes((hasText(label) or hasContentDescription(label)) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()

    /** The rules are buttons of the top bar on a wide screen, and a group of the Menu on a phone. */
    private fun openRule(option: String) {
        start(E2eAccounts.PLAYER, ready = "Mine")
        if (!isShown(option)) {
            if (isShown("Rules")) c.clickButton("Rules") else c.clickButton("Menu")
            if (!isShown(option) && isShown("Rules")) c.clickButton("Rules")
        }
        c.clickButton(option)
    }

    @Test
    fun theCombinationsListEndsWithTheBiggestOnes() = e2e {
        openRule("Combinations")
        // The list goes from 1 point up: the biggest ones are at its end.
        c.scrollListTo("Big four winds")
        c.waitForText("Pungs or kongs of all four winds.", substring = true)
    }

    @Test
    fun theSearchFindsACombinationByItsName() = e2e {
        openRule("Combinations")
        c.waitForText("1 point (13)")
        c.field("Search").performTextInputText("chicken")
        c.waitForText("Chicken hand")
        c.waitForNoText("1 point (13)")
    }

    @Test
    fun aSearchWithoutMatchesSaysSo() = e2e {
        openRule("Combinations")
        c.field("Search").performTextInputText("no such combination")
        c.waitForText("No combination matches the search.")
    }

    @Test
    fun foldAllAndUnfoldAllChangeTheList() = e2e {
        openRule("Combinations")
        c.waitForText("1 point (13)")
        if (c.isOnScreen("Unfold all")) {
            c.clickButton("Unfold all")
            c.waitForText("Fold all")
        } else {
            c.clickButton("Fold all")
            c.waitForText("Unfold all")
        }
    }

    @Test
    fun theOverviewOfThePenaltiesHasItsSections() = e2e {
        openRule("Penalties overview")
        c.waitForText("Warning and progressive penalty")
        c.scrollListTo("Dead hand")
        c.scrollListTo("Mahjong Competition Rules of the EMA", substring = true)
    }

    @Test
    fun backFromTheCombinationsReturnsHome() = e2e {
        openRule("Combinations")
        c.waitForText("1 point (13)")
        c.clickButton("Back")
        c.waitForText("Mine")
    }
}
