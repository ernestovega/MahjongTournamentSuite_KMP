@file:OptIn(androidx.compose.ui.test.ExperimentalTestApi::class)

package com.etologic.mahjongtournamentsuite.player.e2e

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.e2e.E2ePlatform
import com.etologic.mahjongtournamentsuite.e2e.keyboardShown
import kotlin.test.Test

/**
 * The search of the ranking: the one search box of the app, that filters the lines (Ernesto, 2026-12-09). The lines keep
 * their place in the ranking.
 */
@OptIn(ExperimentalTestApi::class)
class PlayerRankingSearchTest : PlayerE2eTest() {
    private fun openRanking() {
        start(E2eAccounts.PLAYER, ready = "Mine")
        c.openTournament("Test - Live ongoing tournament")
        c.waitForText("Me")
        c.clickButton("Ranking")
        c.waitForNoText("No ranking yet")
        // A keyboard from an earlier test can still be open.
        c.waitUntil(timeoutMillis = 5_000) { !c.keyboardShown() }
    }

    private fun pause() = E2ePlatform.sleep(1_500)

    private fun count(name: String) = c.onAllNodes(hasText(name)).fetchSemanticsNodes().size

    /** The texts of each line of the ranking: a line shows its place, such as "#3". */
    private fun lines(): List<String> = c.onAllNodes(hasClickAction() and hasText("#", substring = true) and !hasSetTextAction())
        .fetchSemanticsNodes()
        .map { node -> node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.joinToString(" ") { it.text } }

    @Test
    fun theRankingHasTheSearchBox() = e2e {
        openRanking()
        c.waitUntil(timeoutMillis = 5_000) { c.onAllNodes(hasTestTag(SEARCH)).fetchSemanticsNodes().isNotEmpty() }
        pause()
    }

    @Test
    fun theSearchFiltersTheLines() = e2e {
        openRanking()
        c.waitUntil(timeoutMillis = 20_000) { lines().size > 2 }
        c.onNode(hasTestTag(SEARCH)).performClick()
        c.onNode(hasTestTag(SEARCH)).performTextInputText("luc")
        // Only the lines of the names with "luc" stay, such as LUCIA DIAZ.
        c.waitUntil(timeoutMillis = 5_000) {
            val left = lines()
            left.isNotEmpty() && left.all { it.contains("LUC") } && count("LUCIA DIAZ") > 0
        }
        pause()
    }

    private companion object {
        const val SEARCH = "ranking-search"
    }
}
