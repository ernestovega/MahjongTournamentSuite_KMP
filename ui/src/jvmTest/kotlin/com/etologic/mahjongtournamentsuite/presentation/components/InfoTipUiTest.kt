package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** The info icon of both apps opens its tooltip with the keyboard too, and screen readers read it as a button. */
@OptIn(ExperimentalTestApi::class)
class InfoTipUiTest {
    @Test
    fun theFocusedIconShowsTheTooltipAndEnterKeepsIt() = runDesktopComposeUiTest(400, 300) {
        setContent { MtsTheme(useDarkTheme = false) { TextWithInfo("Open", "Players add hands at any time.") } }
        onNodeWithText("Players add hands at any time.").assertDoesNotExist()
        val icon = onNodeWithContentDescription("More information")
        icon.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        icon.performSemanticsAction(SemanticsActions.RequestFocus)
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        // The focus of the keyboard opens it, and Enter keeps it open.
        onNodeWithText("Players add hands at any time.").assertExists()
        icon.performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onNodeWithText("Players add hands at any time.").assertExists()
    }
}
