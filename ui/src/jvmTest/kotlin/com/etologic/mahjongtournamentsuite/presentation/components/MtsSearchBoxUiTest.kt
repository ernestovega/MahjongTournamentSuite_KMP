package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The one search field of both apps (2026-12-09): open while it fits, folded into a magnifier button when it does not. */
@OptIn(ExperimentalTestApi::class)
class MtsSearchBoxUiTest {
    private var query by mutableStateOf("")
    private var cleared = 0

    private fun ComposeUiTest.show(width: Int, withButton: Boolean = true) = setContent {
        MtsTheme(useDarkTheme = false) {
            Column {
                Box(Modifier.width(width.dp)) {
                    MtsSearchBox(
                        value = query,
                        onValueChange = { query = it },
                        hint = "Search by name",
                        searchDescription = "Search",
                        clearDescription = "Clear search",
                        tag = "search",
                        onClear = { cleared++ },
                    ) { iconOnly ->
                        if (withButton) DebouncedOutlinedButton(onClick = {}) { ButtonText(if (iconOnly) "F" else "Filters") }
                    }
                }
                // Something else that can take the focus.
                DebouncedButton(onClick = {}, modifier = Modifier.testTag("other")) { ButtonText("Other") }
            }
        }
    }

    /** The caret stays after the last letter: on the web the letters after the first one went before it ("iveL"). */
    @Test
    fun theLettersGoAfterTheOnesAlreadyTyped() = runComposeUiTest {
        show(width = 400)
        onNodeWithTag("search").performTextInput("L")
        waitForIdle()
        onNodeWithTag("search").performTextInput("ive")
        waitForIdle()
        assertEquals("Live", query)
    }

    @Test
    fun aFieldThatFitsIsAlwaysOpenAndItsXOnlyShowsWithText() = runComposeUiTest {
        show(width = 400)
        onNodeWithTag("search").assertExistsOnce()
        onNodeWithText("Filters").assertExistsOnce()
        onNode(hasContentDescription("Clear search")).assertDoesNotExist()
        onNodeWithTag("search").performTextInput("ana")
        waitForIdle()
        onNode(hasContentDescription("Clear search")).performClick()
        waitForIdle()
        assertEquals("", query)
        assertEquals(1, cleared)
        // It stays open: it fits.
        onNodeWithTag("search").assertExistsOnce()
    }

    @Test
    fun aFieldAloneIsOpenEvenWhenNarrow() = runComposeUiTest {
        show(width = 200, withButton = false)
        onNodeWithTag("search").assertExistsOnce()
        onNodeWithTag("search-open").assertDoesNotExist()
    }

    @Test
    fun aFieldThatDoesNotFitFoldsOpensWithItsButtonAndFoldsWithTheX() = runComposeUiTest {
        show(width = 230)
        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText("Filters").assertExistsOnce()
        onNodeWithTag("search-open").performClick()
        waitForIdle()
        // Open: the buttons beside it show only their short form.
        onNodeWithText("F").assertExistsOnce()
        onNodeWithTag("search").performTextInput("ana")
        waitForIdle()
        assertEquals("ana", query)
        // Deleting the text does not fold it.
        onNodeWithTag("search").performTextReplacement("")
        waitForIdle()
        onNodeWithTag("search").assertExistsOnce()
        onNode(hasContentDescription("Clear search")).performClick()
        waitForIdle()
        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText("Filters").assertExistsOnce()
    }

    @Test
    fun anEmptyFoldingFieldFoldsWhenItLosesTheFocus() = runComposeUiTest {
        show(width = 230)
        onNodeWithTag("search-open").performClick()
        waitForIdle()
        onNodeWithTag("search").assertExistsOnce()
        onNodeWithTag("other").performClick()
        waitForIdle()
        onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun aFoldingFieldWithTextStaysOpen() = runComposeUiTest {
        query = "ana"
        show(width = 230)
        onNodeWithTag("search").assertExistsOnce()
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.assertExistsOnce() = assertExists()
}
