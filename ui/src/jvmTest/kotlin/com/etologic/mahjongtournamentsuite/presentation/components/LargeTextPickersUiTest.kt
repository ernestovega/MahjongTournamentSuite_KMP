package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.findUnreachableContent
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * With big letters the calendar and the clock of Material cut their numbers, so the date and the time are typed
 * (UX review, 12-dic-2026).
 */
@OptIn(ExperimentalTestApi::class, ExperimentalMaterial3Api::class)
class LargeTextPickersUiTest {
    @Composable
    private fun BigLetters(content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) { MtsTheme { content() } }
    }

    @Test
    fun theTypedTimeGoesToTheStateOnlyWhenItIsAValidTime() = runDesktopComposeUiTest(412, 915) {
        lateinit var state: TimePickerState
        setContent {
            BigLetters {
                state = rememberTimePickerState(initialHour = 9, initialMinute = 0, is24Hour = true)
                TypedTimeInput(state)
            }
        }
        onNodeWithTag(TYPED_HOUR_TAG).performTextReplacement("18")
        onNodeWithTag(TYPED_MINUTE_TAG).performTextReplacement("45")
        waitForIdle()
        assertEquals(18 to 45, state.hour to state.minute)

        onNodeWithTag(TYPED_HOUR_TAG).performTextReplacement("25")
        onNodeWithTag(TYPED_MINUTE_TAG).performTextReplacement("7a")
        waitForIdle()
        assertEquals(18 to 7, state.hour to state.minute)
        assertEquals(emptyList(), findUnreachableContent().map { it.key })
    }

    @Test
    fun withBigLettersTheDateFieldOpensToTypeTheDateWithoutTheCalendar() = runDesktopComposeUiTest(412, 915) {
        setContent { BigLetters { DateField("Birth date", "2026-05-16", onChange = {}) } }
        onNodeWithContentDescription("Pick Birth date", substring = true, ignoreCase = true).performClick()
        waitForIdle()
        // No switch back to the calendar, and no day of the calendar on screen.
        onAllNodesWithContentDescription("Switch to calendar", substring = true, ignoreCase = true).assertCountEquals(0)
        onAllNodesWithContentDescription("Saturday, May 16, 2026", substring = true, ignoreCase = true).assertCountEquals(0)
        assertEquals(emptyList(), findUnreachableContent().map { it.key })
    }
}
