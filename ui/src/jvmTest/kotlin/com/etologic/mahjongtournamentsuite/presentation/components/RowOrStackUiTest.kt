package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.findUnreachableContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** «TERMINER LE TOUR» went letter by letter in the timer control (UX review, 12-dic-2026). */
@OptIn(ExperimentalTestApi::class)
class RowOrStackUiTest {
    @Composable
    private fun TwoButtons(width: Int) = MtsTheme {
        // An intrinsic height around it, like the two column layout of the round control.
        Row(Modifier.width(width.dp).height(IntrinsicSize.Min)) {
            RowOrStack(Modifier.fillMaxWidth()) {
                Button(onClick = {}, Modifier.testTag("first")) { ButtonText("Pause") }
                Button(onClick = {}, Modifier.testTag("second")) { ButtonText("Terminer le tour") }
            }
        }
    }

    @Test
    fun buttonsThatFitGoSideBySide() = runDesktopComposeUiTest(600, 400) {
        setContent { TwoButtons(560) }
        val first = onNodeWithTag("first").getBoundsInRoot()
        val second = onNodeWithTag("second").getBoundsInRoot()
        assertEquals(first.top, second.top)
        assertTrue(second.left > first.right)
        assertEquals(emptyList(), findUnreachableContent().map { it.key })
    }

    @Test
    fun buttonsThatDoNotFitGoOneUnderTheOtherWhole() = runDesktopComposeUiTest(600, 400) {
        setContent { TwoButtons(180) }
        val first = onNodeWithTag("first").getBoundsInRoot()
        val second = onNodeWithTag("second").getBoundsInRoot()
        assertTrue(second.top >= first.bottom, "$first / $second")
        assertEquals(emptyList(), findUnreachableContent().map { it.key })
    }
}
