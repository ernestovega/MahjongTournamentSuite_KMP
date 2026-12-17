package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.components.UnsavedChangesDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** A tap outside a dialog closes it as its cross does, but not while it saves. */
@OptIn(ExperimentalTestApi::class)
class DialogsTapOutsideUiTest {
    private fun ComposeUiTest.tapOutside() {
        onAllNodes(isRoot())[0].performTouchInput { click(Offset(2f, 2f)) }
        waitForIdle()
    }

    @Test
    fun aTapOutsideTheUnsavedChangesCancels() = runDesktopComposeUiTest(800, 900) {
        var cancels = 0
        setContent {
            MtsTheme(useDarkTheme = false) {
                UnsavedChangesDialog(isSaving = false, onSave = {}, onDiscard = {}, onCancel = { cancels++ })
            }
        }
        waitForIdle()
        tapOutside()
        assertEquals(1, cancels)
    }

    @Test
    fun aTapOutsideTheUnsavedChangesDoesNothingWhileSaving() = runDesktopComposeUiTest(800, 900) {
        var cancels = 0
        setContent {
            MtsTheme(useDarkTheme = false) {
                UnsavedChangesDialog(isSaving = true, onSave = {}, onDiscard = {}, onCancel = { cancels++ })
            }
        }
        waitForIdle()
        tapOutside()
        assertEquals(0, cancels)
    }

    @Test
    fun aTapOutsideTheHandsNotDoneClosesIt() = runDesktopComposeUiTest(800, 900) {
        var dismissed = 0
        setContent {
            MtsTheme(useDarkTheme = false) {
                HandsNotDoneDialog(hands = listOf(HandNotDone(1, 1, 1)), onMarkDoneAndSave = {}, onSave = {}, onDismiss = { dismissed++ })
            }
        }
        waitForIdle()
        tapOutside()
        assertEquals(1, dismissed)
    }
}
