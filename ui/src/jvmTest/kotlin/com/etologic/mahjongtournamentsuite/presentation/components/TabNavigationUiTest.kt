package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.test.withKeyDown
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Tab goes through every control of a screen and leaves every field (UX review, tanda 4, 13-dic-2026). */
@OptIn(ExperimentalTestApi::class)
class TabNavigationUiTest {
    private fun ComposeUiTest.tab(shift: Boolean = false) {
        onAllNodes(isRoot()).onLast().performKeyInput { if (shift) withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } else pressKey(Key.Tab) }
        waitForIdle()
    }

    @Test
    fun tabAfterTheLastControlGoesToTheFirstOneAndReachesTheBackButtonOnAPhone() = runDesktopComposeUiTest(412, 915) {
        setContent {
            MtsTheme {
                AppScaffold(title = "Madrid Open", onBack = {}, actions = { AppTopBarButton(text = "Players", icon = Icons.Default.Person, onClick = {}) }) {
                    Text("Content")
                }
            }
        }
        waitForIdle()
        // The screen focuses the action first; with the old focus restorer Tab stayed on it for ever.
        tab()
        tab()
        val first = onNodeWithContentDescription("Back").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        tab()
        val second = onNodeWithContentDescription("Back").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        assertEquals(true, first || second, "Tab never reached the back button")
    }

    @Test
    fun shiftTabFromTheFirstControlGoesToTheLastOne() = runDesktopComposeUiTest(412, 915) {
        setContent {
            MtsTheme {
                Column(Modifier.appFocusGroup()) {
                    FocusedButton(onClick = {}, modifier = Modifier.testTag("one")) { ButtonText("One") }
                    FocusedButton(onClick = {}, modifier = Modifier.testTag("two")) { ButtonText("Two") }
                    FocusedButton(onClick = {}, modifier = Modifier.testTag("three")) { ButtonText("Three") }
                }
            }
        }
        tab()
        tab()
        tab()
        onNodeWithTag("three", useUnmergedTree = true).assertFocusedSomewhere()
        tab()
        onNodeWithTag("one", useUnmergedTree = true).assertFocusedSomewhere()
        tab(shift = true)
        onNodeWithTag("three", useUnmergedTree = true).assertFocusedSomewhere()
    }

    @Test
    fun theFocusStillComesBackToTheControlThatHadItWhenTheGroupGetsItAgain() = runDesktopComposeUiTest(412, 915) {
        val group = FocusRequester()
        val outside = FocusRequester()
        setContent {
            MtsTheme {
                Column {
                    Column(Modifier.focusRequester(group).appFocusGroup()) {
                        FocusedButton(onClick = {}, modifier = Modifier.testTag("one")) { ButtonText("One") }
                        FocusedButton(onClick = {}, modifier = Modifier.testTag("two")) { ButtonText("Two") }
                    }
                    FocusedButton(onClick = {}, modifier = Modifier.testTag("outside"), buttonModifier = Modifier.focusRequester(outside)) {
                        ButtonText("Outside")
                    }
                }
            }
        }
        tab()
        tab()
        onNodeWithTag("two", useUnmergedTree = true).assertFocusedSomewhere()
        runOnIdle { outside.requestFocus() }
        waitForIdle()
        onNodeWithTag("outside", useUnmergedTree = true).assertFocusedSomewhere()
        runOnIdle { group.requestFocus() }
        waitForIdle()
        onNodeWithTag("two", useUnmergedTree = true).assertFocusedSomewhere()
    }

    @Test
    fun tabLeavesAFieldOfSeveralLinesInsteadOfTypingATab() = runDesktopComposeUiTest(412, 915) {
        var message by mutableStateOf("")
        setContent {
            MtsTheme {
                Column {
                    val requester = remember { FocusRequester() }
                    MtsOutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        title = "Message",
                        minLines = 3,
                        modifier = Modifier.testTag("message"),
                        fieldModifier = Modifier.focusRequester(requester),
                    )
                    FocusedButton(onClick = {}, modifier = Modifier.testTag("send")) { ButtonText("Send") }
                }
            }
        }
        onNodeWithTag("message").performClick()
        waitForIdle()
        tab()
        assertEquals("", message, "Tab typed in the field")
        onNodeWithTag("send", useUnmergedTree = true).assertFocusedSomewhere()
        tab(shift = true)
        onNodeWithTag("message").assertIsFocused()
    }

    @Test
    fun aDialogTakesTheFocusAndGivesItBackToTheButtonThatOpenedIt() = runDesktopComposeUiTest(412, 915) {
        var open by mutableStateOf(false)
        setContent {
            MtsTheme {
                AppScaffold(title = "Table 1") {
                    Column {
                        FocusedButton(onClick = {}, modifier = Modifier.testTag("before")) { ButtonText("Before") }
                        FocusedButton(onClick = { open = true }, modifier = Modifier.testTag("open")) { ButtonText("Add win") }
                        FocusedButton(onClick = {}, modifier = Modifier.testTag("after")) { ButtonText("After") }
                    }
                }
                if (open) {
                    AlertDialog(
                        onDismissRequest = { open = false },
                        title = { Text("Winner") },
                        text = { FocusedButton(onClick = {}, modifier = Modifier.testTag("inside")) { ButtonText("Lucía") } },
                        confirmButton = { FocusedTextButton(onClick = { open = false }, modifier = Modifier.testTag("close")) { ButtonText("Close") } },
                    )
                }
            }
        }
        waitForIdle()
        while (!onNodeWithTag("open", useUnmergedTree = true).isFocusedSomewhere()) tab()
        onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        tab()
        val insideDialog = onNodeWithTag("inside", useUnmergedTree = true).isFocusedSomewhere() ||
            onNodeWithTag("close", useUnmergedTree = true).isFocusedSomewhere()
        assertEquals(true, insideDialog, "Tab went to the screen behind the dialog")
        while (!onNodeWithTag("close", useUnmergedTree = true).isFocusedSomewhere()) tab()
        onAllNodes(isRoot()).onLast().performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        assertEquals(false, open)
        onNodeWithTag("open", useUnmergedTree = true).assertFocusedSomewhere()
    }

    /** True when the node or one of its descendants has the focus: a button's focus is on its inner clickable. */
    private fun SemanticsNodeInteraction.assertFocusedSomewhere() {
        assertEquals(true, isFocusedSomewhere(), "${fetchSemanticsNode().config} is not focused")
    }

    private fun SemanticsNodeInteraction.isFocusedSomewhere(): Boolean {
        fun focused(n: SemanticsNode): Boolean = n.config.getOrNull(SemanticsProperties.Focused) == true || n.children.any(::focused)
        return focused(fetchSemanticsNode())
    }
}
