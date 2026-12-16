package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertTrue

/** The info icon follows the words of its label, also when the label takes two lines (Ernesto, 2026-12-11). */
@OptIn(ExperimentalTestApi::class)
class TextWithInfoUiTest {
    @Test
    fun theIconSitsRightAfterTheLongestLineOfAWrappedLabel() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Column(Modifier.width(300.dp)) {
                    StatGrid(minCellWidth = 130.dp) {
                        BigNumber("Avg. hands per table", "16")
                        BigNumber("Avg. time per hand", "5:11", info = "Time from one hand to the next")
                    }
                }
            }
        }
        val text = onNodeWithText("Avg. time per hand", useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        text.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        assertTrue(layout.lineCount > 1, "the label should wrap")
        val lineRight = text.boundsInRoot.left + (0 until layout.lineCount).maxOf { layout.getLineRight(it) }
        val icon = onNodeWithContentDescription("More information", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val gap = icon.left - lineRight
        assertTrue(gap >= 0f && gap <= with(density) { 8.dp.toPx() }, "gap $gap between the words and the icon")
        // The value stays in its cell, under the label.
        val value = onNodeWithText("5:11").fetchSemanticsNode().boundsInRoot
        assertTrue(value.top >= icon.bottom && value.bottom <= onRoot().fetchSemanticsNode().boundsInRoot.bottom, "value $value")
    }
}
