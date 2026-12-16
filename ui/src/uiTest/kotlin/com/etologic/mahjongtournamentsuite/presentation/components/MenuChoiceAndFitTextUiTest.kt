package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The round choice of the ranking and the statistics (MenuChoiceButton, 9-dic-2026) and the texts that never get
 * smaller for big letters (NameText and FitNumber, 6-dic-2026).
 */
@OptIn(ExperimentalTestApi::class)
class MenuChoiceAndFitTextUiTest {
    private val rounds = listOf(SelectOption(0, "Whole tournament")) + (1..3).map { SelectOption(it, "Round $it") }
    private var selected by mutableStateOf(0)

    private fun ComposeUiTest.count(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().size

    private fun ComposeUiTest.showChoice() = setContent {
        MtsTheme(useDarkTheme = false) {
            MenuChoiceButton(options = rounds, selected = selected, onSelect = { selected = it }, tag = "rounds")
        }
    }

    @Test
    fun theButtonShowsOnlyTheChosenOption() = runComposeUiTest {
        showChoice()
        assertEquals(1, count("Whole tournament"))
        assertEquals(0, count("Round 1"))
    }

    @Test
    fun aChoiceFromTheMenuChangesTheButton() = runComposeUiTest {
        showChoice()
        onNodeWithTag("rounds").performClick()
        waitUntil(timeoutMillis = 5_000) { count("Round 2") > 0 }
        onNodeWithText("Round 2").performClick()
        waitForIdle()
        assertEquals(2, selected)
        waitUntil(timeoutMillis = 5_000) { count("Whole tournament") == 0 }
        assertEquals(1, count("Round 2"))
    }

    @Test
    fun anUnknownChoiceShowsTheFirstOption() = runComposeUiTest {
        selected = 99
        showChoice()
        assertEquals(1, count("Whole tournament"))
    }

    /** The layout of the text of a node, as the text draws it. */
    private fun ComposeUiTest.layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        onNodeWithText(text).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action!!.invoke(results)
        return results.single()
    }

    @Test
    fun aNumberInANarrowSlotStillShowsWhole() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(8.dp).testTag("slot")) { FitNumber("-12345", Modifier.testTag("number")) }
            }
        }
        waitForIdle()
        val slot = onNodeWithTag("slot").getBoundsInRoot()
        val number = onNodeWithTag("number").getBoundsInRoot()
        // It reports the width of the slot, so the screen around it does not move.
        assertEquals(slot.right - slot.left, number.right - number.left)
        // It draws whole on one line, without an ellipsis.
        val layout = layoutOf("-12345")
        assertEquals(1, layout.lineCount)
        assertEquals("-12345".length, layout.getLineEnd(0, visibleEnd = true))
        assertTrue(layout.size.width >= layout.multiParagraph.maxIntrinsicWidth.toInt())
    }

    @Test
    fun aLongNameTakesTwoLinesAtMostAndEndsInAnEllipsis() = runComposeUiTest {
        val name = "María de los Ángeles Fernández de la Concepción Rodríguez Etxeberria"
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(120.dp)) { NameText(name) }
            }
        }
        waitForIdle()
        val layout = layoutOf(name)
        assertEquals(NAME_MAX_LINES, layout.lineCount)
        // The rest of the name does not show: the second line ends before the end of the name.
        assertTrue(layout.getLineEnd(NAME_MAX_LINES - 1, visibleEnd = true) < name.length)
    }

    @Test
    fun aShortNameTakesOneLine() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Box(Modifier.width(300.dp)) { NameText("Ana Ruiz") }
            }
        }
        waitForIdle()
        val layout = layoutOf("Ana Ruiz")
        assertEquals(1, layout.lineCount)
        assertEquals("Ana Ruiz".length, layout.getLineEnd(0, visibleEnd = true))
    }
}
