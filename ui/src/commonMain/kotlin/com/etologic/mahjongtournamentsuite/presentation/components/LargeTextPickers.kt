package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.time_input_hour
import mahjongtournamentsuite.ui.generated.resources.time_input_minute
import org.jetbrains.compose.resources.stringResource

/**
 * True with big letters (the user's font at [LARGE_TEXT_SCALE] or more). The calendar and the clock of Material draw
 * their days and hours in cells of a fixed size, so big letters cut them ("2" for 20, 12-dic-2026). Then the pickers open
 * to type the date or the time, which grows with the letters, and hide the switch back to the calendar or the clock.
 */
@Composable
fun pickersTypeTheValue(): Boolean = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE

/**
 * The chosen date at the top of a date picker, on more lines when it does not fit one. The headline of Material keeps it
 * on one line and cuts the year with big letters. It takes the text style and the color that the picker gives it.
 */
@Composable
fun PickerHeadline(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp), maxLines = 3, overflow = TextOverflow.Ellipsis)
}

/**
 * The time typed in two fields, the hour over the minute, for big letters: the time input of Material keeps its boxes at
 * a fixed size and cuts the numbers. Each valid value goes to [state] at once, so the dialog reads it as from the clock.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypedTimeInput(state: TimePickerState, modifier: Modifier = Modifier) {
    var hour by remember { mutableStateOf(state.hour.toString().padStart(2, '0')) }
    var minute by remember { mutableStateOf(state.minute.toString().padStart(2, '0')) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MtsOutlinedTextField(
            value = hour,
            onValueChange = { typed ->
                hour = typed.filter { it.isDigit() }.take(2)
                hour.toIntOrNull()?.takeIf { it in 0..23 }?.let { state.hour = it }
            },
            title = stringResource(Res.string.time_input_hour),
            singleLine = true,
            isError = hour.toIntOrNull() !in 0..23,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            fieldModifier = Modifier.testTag(TYPED_HOUR_TAG),
        )
        MtsOutlinedTextField(
            value = minute,
            onValueChange = { typed ->
                minute = typed.filter { it.isDigit() }.take(2)
                minute.toIntOrNull()?.takeIf { it in 0..59 }?.let { state.minute = it }
            },
            title = stringResource(Res.string.time_input_minute),
            singleLine = true,
            isError = minute.toIntOrNull() !in 0..59,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            fieldModifier = Modifier.testTag(TYPED_MINUTE_TAG),
        )
    }
}

const val TYPED_HOUR_TAG = "typed-time-hour"
const val TYPED_MINUTE_TAG = "typed-time-minute"
