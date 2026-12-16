package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The dialog that assigns an EMA player to a tournament place with the shared EMA search, and the dialog that clears the assignment. */
@OptIn(ExperimentalTestApi::class)
class PlayerAssignmentDialogsUiTest {
    private val ana = Player(emaId = "01000001", firstName = "Ana", lastName = "Lopez", country = "ES")
    private val ben = Player(emaId = "02000002", firstName = "Ben", lastName = "Smith", country = "GB")
    private val cai = Player(emaId = "03000003", firstName = "Cai", lastName = "Wong", country = "")

    private class AssignHost {
        var query by mutableStateOf("")
        val assigned = mutableListOf<Player>()
        var dismissed = 0
    }

    private fun ComposeUiTest.showAssign(
        players: List<Player> = listOf(ana, ben, cai),
        query: String = "",
    ): AssignHost {
        val host = AssignHost().also { it.query = query }
        setContent {
            MtsTheme(useDarkTheme = false) {
                AssignEmaPlayerDialog(
                    slotId = 7,
                    players = players,
                    searchQuery = host.query,
                    onSearchQueryChange = { host.query = it },
                    onAssign = { host.assigned += it },
                    onDismiss = { host.dismissed++ },
                )
            }
        }
        waitForIdle()
        // The test window has no system focus, so the start focus of the dialog does not apply here: give it by hand.
        search().requestFocus()
        waitForIdle()
        return host
    }

    private fun ComposeUiTest.search() = onNode(hasSetTextAction())
    private fun ComposeUiTest.cancel() = onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast()
    private fun ComposeUiTest.focused() = onNode(isFocused())

    private fun ComposeUiTest.press(key: Key, shift: Boolean = false) {
        focused().performKeyInput {
            if (shift) withKeyDown(Key.ShiftLeft) { pressKey(key) } else pressKey(key)
        }
        waitForIdle()
    }

    private fun SemanticsNodeInteraction.isTheFocus() = assertIsFocused()

    @Test
    fun theDialogNamesThePlaceAndSuggestsNobodyBeforeTyping() = runComposeUiTest {
        showAssign()
        onNodeWithText("ASSIGN EMA PLAYER TO PLAYER 7").assertExists()
        onNodeWithText("Search EMA players").assertExists()
        assertEquals(0, onAllNodesWithText("ANA LOPEZ").fetchSemanticsNodes().size)
    }

    @Test
    fun typingGivesTheTextToTheScreenAndSuggestsThePlayers() = runComposeUiTest {
        val host = showAssign()
        search().performTextInput("smi")
        waitForIdle()
        assertEquals("smi", host.query)
        onNodeWithText("BEN SMITH").assertExists()
        assertEquals(0, onAllNodesWithText("ANA LOPEZ").fetchSemanticsNodes().size)
        // The number finds the player too.
        search().performTextReplacement("0300")
        waitForIdle()
        onNodeWithText("CAI WONG").assertExists()
    }

    @Test
    fun aClickOnASuggestionAssignsThatPlayer() = runComposeUiTest {
        val host = showAssign(query = "ben")
        onNodeWithTag("ema-suggestion-${ben.emaId}").performClick()
        waitForIdle()
        assertEquals(listOf(ben), host.assigned)
    }

    @Test
    fun enterInTheSearchFieldAssignsTheFirstSuggestion() = runComposeUiTest {
        val host = showAssign(query = "o")
        press(Key.Enter)
        assertEquals(listOf(ana), host.assigned)
    }

    @Test
    fun enterWithoutSuggestionsAssignsNobody() = runComposeUiTest {
        val host = showAssign(query = "zz")
        onNodeWithText("No EMA players match this search.").assertExists()
        press(Key.Enter)
        assertEquals(emptyList(), host.assigned)
    }

    @Test
    fun cancelClosesTheDialogWithoutAnAssignment() = runComposeUiTest {
        val host = showAssign()
        cancel().performClick()
        waitForIdle()
        assertEquals(1, host.dismissed)
        assertEquals(emptyList(), host.assigned)
    }

    private class ClearHost {
        var confirmed = 0
        var dismissed = 0
    }

    private fun ComposeUiTest.showClear(assignedName: String?, saving: Boolean = false): ClearHost {
        val host = ClearHost()
        setContent {
            MtsTheme(useDarkTheme = false) {
                ClearAssignmentDialog(
                    slotId = 4,
                    assignedName = assignedName,
                    saving = saving,
                    onConfirm = { host.confirmed++ },
                    onDismiss = { host.dismissed++ },
                )
            }
        }
        waitForIdle()
        if (!saving) {
            confirm().requestFocus()
            waitForIdle()
        }
        return host
    }

    private fun ComposeUiTest.confirm() = onNode(hasClickAction() and hasText("Clear assignment"))

    @Test
    fun theClearDialogNamesThePlayerAndThePlace() = runComposeUiTest {
        showClear("ANA LOPEZ")
        onNodeWithText("Clear assignment?").assertExists()
        onNodeWithText("Remove ANA LOPEZ from tournament player 4?").assertExists()
    }

    @Test
    fun withoutANameTheClearDialogSpeaksOfThisAssignment() = runComposeUiTest {
        showClear(null)
        onNodeWithText("Remove this assignment from tournament player 4?").assertExists()
    }

    @Test
    fun inTheClearDialogEveryArrowOrTabGoesToTheCrossAndTabComesBack() = runComposeUiTest {
        showClear("ANA LOPEZ")
        confirm().isTheFocus()
        listOf(Key.Tab, Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown).forEach { key ->
            press(key)
            cancel().isTheFocus()
            press(Key.Tab)
            confirm().isTheFocus()
        }
    }

    @Test
    fun confirmClearsAndCancelCloses() = runComposeUiTest {
        val host = showClear("ANA LOPEZ")
        confirm().assertIsEnabled().performClick()
        waitForIdle()
        cancel().performClick()
        waitForIdle()
        assertEquals(1, host.confirmed)
        assertEquals(1, host.dismissed)
    }

    @Test
    fun whileSavingTheConfirmButtonIsOff() = runComposeUiTest {
        val host = showClear("ANA LOPEZ", saving = true)
        confirm().assertIsNotEnabled().performClick()
        waitForIdle()
        assertEquals(0, host.confirmed)
    }
}
