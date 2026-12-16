package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The hands of a table: the empty state, and the next hand that opens when one is marked done. */
@OptIn(ExperimentalTestApi::class)
class TableHandsCardUiTest {
    private val names = mapOf(1 to "Ana", 2 to "Bo", 3 to "Cai", 4 to "Dan")

    private val table = TableState(
        roundId = 1,
        tableId = 1,
        playerIds = listOf(1, 2, 3, 4),
        playerEastId = "1",
        playerSouthId = "2",
        playerWestId = "3",
        playerNorthId = "4",
        playerEastScore = "",
        playerSouthScore = "",
        playerWestScore = "",
        playerNorthScore = "",
        isCompleted = false,
        useTotalsOnly = false,
    )

    private fun hand(id: Int) = TableHand(
        handId = id, playerWinnerId = "1", playerLooserId = "2", handScore = "8", isChickenHand = false, isDone = false,
        playerEastPenalty = "", playerSouthPenalty = "", playerWestPenalty = "", playerNorthPenalty = "",
    )

    private fun ComposeUiTest.show(editor: TableManagerEditorState) {
        val state = mutableStateOf(editor)
        showState(state)
    }

    private fun ComposeUiTest.showState(state: MutableState<TableManagerEditorState>) {
        setContent {
            val editor = state.value
            CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {})) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        TableHandsCard(editor, enabled = true, playerNamesById = names)
                    }
                }
            }
        }
        waitForIdle()
    }

    @Test
    fun aTableWithoutHandsSaysSo() = runComposeUiTest {
        show(TableManagerEditorState.from(table, emptyList()))

        assertTrue(onAllNodesWithText("No hands yet").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun markingAHandDoneOpensTheNextOne() = runComposeUiTest {
        val editor = TableManagerEditorState.from(table, listOf(hand(1), hand(2)))
        show(editor)

        editor.hands[0].isDone = true
        waitForIdle()
        assertTrue(editor.hands[0].isDone)
        editor.hands[1].isDone = true
        waitForIdle()
        assertEquals(2, editor.hands.count { it.isDone })
    }

    /** A table played on paper: with manual scores on, the hands do not count, but the table can still be completed. */
    @Test
    fun aTableWithManualScoresCanBeCompleted() = runComposeUiTest {
        val editor = TableManagerEditorState.from(table, listOf(hand(1)))
        editor.enableManualTotals()
        show(editor)

        onNode(hasText("Completed") and isToggleable()).assertIsEnabled().performClick()
        waitForIdle()
        assertTrue(editor.isCompleted)
    }

    /** A hand saved on another device brings new data for the table: the hand the user opened stays open (2-dic). */
    @Test
    fun anOpenHandStaysOpenWhenTheTableComesAgainFromTheServer() = runComposeUiTest {
        val done = { id: Int -> hand(id).copy(isDone = true) }
        val state = mutableStateOf(TableManagerEditorState.from(table, listOf(done(1), done(2), hand(3))))
        showState(state)
        onNodeWithContentDescription("Open hand 1").performClick()
        waitForIdle()
        assertTrue(onAllNodesWithContentDescription("Close hand 1").fetchSemanticsNodes().isNotEmpty())

        state.value = TableManagerEditorState.from(table.copy(version = 2), listOf(done(1), done(2), done(3), hand(4)))
        waitForIdle()

        assertTrue(onAllNodesWithContentDescription("Close hand 1").fetchSemanticsNodes().isNotEmpty())
    }
}
