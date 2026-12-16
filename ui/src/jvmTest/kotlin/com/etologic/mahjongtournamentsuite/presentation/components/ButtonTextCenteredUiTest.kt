package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** The text of a button is centred, also on two lines (Ernesto, 14-dic-2026). */
@OptIn(ExperimentalTestApi::class)
class ButtonTextCenteredUiTest {
    @Test
    fun aButtonTextOnTwoLinesIsCentred() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                MtsTheme(useDarkTheme = false) { ButtonText("Go to Google Play", Modifier.width(240.dp)) }
            }
        }
        waitForIdle()
        val results = mutableListOf<TextLayoutResult>()
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true).fetchSemanticsNodes().single().config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.single()
        assertTrue(layout.lineCount >= 2, "lines: ${layout.lineCount}")
        val width = layout.size.width
        (0 until layout.lineCount).forEach { line ->
            val left = layout.getLineLeft(line)
            val right = width - layout.getLineRight(line)
            assertTrue(abs(left - right) <= 2f, "line $line: $left on the left, $right on the right")
        }
    }
}
