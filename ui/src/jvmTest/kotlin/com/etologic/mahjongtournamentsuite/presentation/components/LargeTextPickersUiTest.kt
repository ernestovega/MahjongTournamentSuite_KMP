package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The calendar and the clock of Material keep their look with big letters: their letters grow only up to a limit, so
 * the days of the week do not cover the first week and the hours do not overlap (Ernesto, 13-dic-2026).
 */
@OptIn(ExperimentalTestApi::class, ExperimentalMaterial3Api::class)
class LargeTextPickersUiTest {
    @Composable
    private fun Letters(fontScale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) { MtsTheme { content() } }
    }

    @Test
    fun theLettersOfAPickerGrowOnlyUpToItsLimit() = runDesktopComposeUiTest {
        var big = 0f
        var small = 0f
        var clock = 0f
        setContent {
            Letters(2f) {
                PickerTextScale(CALENDAR_MAX_FONT_SCALE) { big = LocalDensity.current.fontScale }
                PickerTextScale(CLOCK_MAX_FONT_SCALE) { clock = LocalDensity.current.fontScale }
            }
            Letters(1.15f) { PickerTextScale(CALENDAR_MAX_FONT_SCALE) { small = LocalDensity.current.fontScale } }
        }
        waitForIdle()
        assertEquals(CALENDAR_MAX_FONT_SCALE, big)
        assertEquals(1f, clock)
        assertEquals(1.15f, small)
    }

    @Test
    fun theChosenDateOfTheCalendarDoesNotGrow() = runDesktopComposeUiTest(412, 915) {
        var headline = 0f
        var inside = 0f
        setContent {
            Letters(2f) {
                PickerTextScale(CALENDAR_MAX_FONT_SCALE) {
                    val state = rememberDatePickerState(initialSelectedDateMillis = 1_778_889_600_000)
                    DatePicker(
                        state = state,
                        headline = {
                            headline = LocalDensity.current.fontScale
                            PickerHeadline { inside = LocalDensity.current.fontScale }
                            CalendarHeadline(state)
                        },
                    )
                }
            }
        }
        waitForIdle()
        // The headline is called with the letters of the calendar, and draws the date at the normal size.
        assertEquals(CALENDAR_MAX_FONT_SCALE, headline)
        assertEquals(1f, inside)
        onNodeWithText("May 16, 2026").assertExists()
    }
}
