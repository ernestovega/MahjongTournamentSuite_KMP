package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * The dialog of a calendar, like the DatePickerDialog of Material, with the buttons one under the other and centered
 * (Ernesto, 2026-12-01): [buttons] go in [MtsDialogButtons], the main one first. Material keeps a line for its buttons
 * in a container of 568 dp; the stack takes more, and the title grows with the letters, so the container has no top
 * height: a squeezed calendar drew its first week over the days of the week (Ernesto, 14-dic-2026). On a short screen
 * the calendar scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MtsDatePickerDialog(
    onDismissRequest: () -> Unit,
    buttons: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = DatePickerDefaults.colors().containerColor,
    content: @Composable () -> Unit,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier.wrapContentHeight(),
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.requiredWidth(360.dp),
            shape = DatePickerDefaults.shape,
            color = containerColor,
            tonalElevation = DatePickerDefaults.TonalElevation,
        ) {
            Column(verticalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.weight(1f, fill = false).verticalScrollWithIndicators()) { content() }
                MtsDialogButtons(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), content = buttons)
            }
        }
    }
}
