package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp

/**
 * The calendar and the clock of Material draw their days and hours in cells of a fixed size, so big letters overlap them
 * ("2" for 20, the days of the week over the first week) and the chosen time does not fit. Their letters grow only up
 * to [maxFontScale] (Ernesto, 13-dic-2026: the calendar and the clock as they were, with room between their parts;
 * the hour and the minute at the top are already big).
 */
@Composable
fun PickerTextScale(maxFontScale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    if (density.fontScale <= maxFontScale) {
        content()
    } else {
        CompositionLocalProvider(LocalDensity provides Density(density.density, maxFontScale), content = content)
    }
}

/** The most the letters of a calendar grow: the days of the week stay over their row and "20" shows whole. */
const val CALENDAR_MAX_FONT_SCALE = 1.5f

/** The clock does not grow: its hours already overlap at 130 %, and the chosen time at the top is big. */
const val CLOCK_MAX_FONT_SCALE = 1f

/**
 * The chosen date at the top of a calendar does not grow: it is already big, and with the letters of the calendar it
 * was cut ("MAY 16,"). Like the chosen time of the clock (Ernesto, 13-dic-2026).
 */
@Composable
fun PickerHeadline(content: @Composable () -> Unit) = PickerTextScale(1f, content)

/** The headline of a [androidx.compose.material3.DatePicker], as Material draws it, that does not grow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarHeadline(state: DatePickerState) {
    val dateFormatter = remember { DatePickerDefaults.dateFormatter() }
    PickerHeadline {
        DatePickerDefaults.DatePickerHeadline(
            selectedDateMillis = state.selectedDateMillis,
            displayMode = state.displayMode,
            dateFormatter = dateFormatter,
            // The padding of Material's own headline.
            modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
        )
    }
}
