package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** The gong of the Timer strikes from a screen reader (its click) and from the keyboard (Enter or Space), not only with a touch. */
@OptIn(ExperimentalTestApi::class)
class GongStageUiTest {
    private fun ComposeUiTest.show(onStrike: () -> Unit) {
        setContent {
            MtsTheme(useDarkTheme = false) {
                val gong = rememberGongStageState(key = "round-1", waiting = true)
                GongStage(
                    gong = gong,
                    enabled = true,
                    reduceMotion = true,
                    contentDescription = "Strike the gong",
                    focusRequester = FocusRequester(),
                    shadeArea = GongShadeArea(),
                    onStrike = { onStrike() },
                    stillWaiting = { true },
                )
            }
        }
        waitForIdle()
    }

    @Test
    fun aScreenReaderClickStrikesTheGong() = runComposeUiTest {
        var strikes = 0
        show { strikes++ }
        onNodeWithContentDescription("Strike the gong").performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { strikes == 1 }
    }

    @Test
    fun enterStrikesTheGongAndAnotherKeyDoesNot() = runComposeUiTest {
        var strikes = 0
        show { strikes++ }
        val gong = onNodeWithContentDescription("Strike the gong")
        gong.requestFocus()
        gong.performKeyInput { pressKey(Key.A) }
        waitForIdle()
        check(strikes == 0) { "A letter struck the gong." }
        gong.performKeyInput { pressKey(Key.Enter) }
        waitUntil(timeoutMillis = 5_000) { strikes == 1 }
    }
}
