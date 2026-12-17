package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The round tabs bring the chosen round into view without moving the screen, and the rows of the results open. */
@OptIn(ExperimentalTestApi::class)
class RoundTabsAndSummaryRowsUiTest {
    /** A page with the round tabs low down opens at its top: only the row of the tabs scrolls (2026-12-17). */
    @Test
    fun theChosenRoundComesIntoViewWithoutScrollingTheScreen() = runComposeUiTest {
        val page = mutableStateOf<androidx.compose.foundation.ScrollState?>(null)
        setContent {
            MtsTheme(useDarkTheme = false) {
                val scroll = rememberScrollState().also { page.value = it }
                Column(Modifier.size(300.dp, 400.dp).verticalScroll(scroll)) {
                    Spacer(Modifier.height(900.dp))
                    MtsRoundTabs((1..20).toList(), selected = 20, onSelect = {}, modifier = Modifier.width(300.dp))
                    Spacer(Modifier.height(200.dp))
                }
            }
        }
        waitForIdle()
        assertEquals(0, page.value!!.value, "the screen stays at its top")
        onNodeWithTag(roundTabTag(20)).assertIsSelected()
        // Brought into view inside its row: the last round is within the width of the row.
        val row = onNodeWithTag(ROUND_TABS_TAG).getUnclippedBoundsInRoot()
        val tab = onNodeWithTag(roundTabTag(20)).getUnclippedBoundsInRoot()
        assertTrue(tab.left >= row.left && tab.right <= row.right + 1.dp, "round 20 in view: $tab in $row")
    }

    /** The marked round and a row that opens its table, as the Me tab of the player shows them. */
    @Test
    fun aRowOfTheResultsOpensItsTable() = runComposeUiTest {
        val opened = mutableListOf<Int>()
        val rows = (1..3).map { ResultsSummaryRow(it, it + 4, null, null, null, null, null, null) }
        setContent {
            MtsTheme(useDarkTheme = false) {
                ResultsSummaryCard("Madrid Open", "Lucía", "ES", null, rows, Modifier.width(360.dp), selectedRound = 2, onRowClick = { opened += it.round })
            }
        }
        onNodeWithTag("${RESULTS_ROW_TAG}2").assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(2), opened)
        assertTrue(onNodeWithTag("${RESULTS_ROW_TAG}1").fetchSemanticsNode().config.contains(SemanticsActions.OnClick))
    }

    /** Without [onRowClick], as in the shared image, the rows do nothing. */
    @Test
    fun theRowsOfTheSharedImageStayStill() = runComposeUiTest {
        val rows = listOf(ResultsSummaryRow(1, 5, null, null, null, null, null, null))
        setContent { MtsTheme(useDarkTheme = false) { ResultsSummaryCard("Madrid Open", "Lucía", "ES", null, rows, Modifier.width(360.dp)) } }
        assertTrue(!onNodeWithTag("${RESULTS_ROW_TAG}1").fetchSemanticsNode().config.contains(SemanticsActions.OnClick))
    }
}
