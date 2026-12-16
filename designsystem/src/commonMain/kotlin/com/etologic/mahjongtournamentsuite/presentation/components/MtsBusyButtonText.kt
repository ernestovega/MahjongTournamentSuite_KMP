package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale

/**
 * The text of a button whose action waits for the server, such as "Close them and start" (Ernesto, 15-dic-2026: a
 * press with seconds of silence looks like a press that did nothing). While [busy], a spinner stands in the middle of
 * the button, in the color of its text, and the text stays laid out but invisible, so the button keeps its size.
 *
 * The button keeps its colors while busy (a disabled button would grey the spinner out), so its action must ignore a
 * press while busy: a second press never sends it twice. The dialog around it stays open until the answer comes, with
 * the other buttons off, and shows the error there if it fails.
 */
@Composable
fun BusyButtonText(text: String, busy: Boolean, modifier: Modifier = Modifier) {
    Box(modifier, contentAlignment = Alignment.Center, propagateMinConstraints = true) {
        ButtonText(text, modifier = Modifier.alpha(if (busy) 0f else 1f))
        if (busy) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    modifier = Modifier.size(BusyIndicatorSize.withTextScale()).testTag(BUSY_BUTTON_PROGRESS_TAG),
                    color = LocalContentColor.current,
                    strokeWidth = 2.dp,
                )
            }
        }
    }
}

/** The tag of the spinner of a busy button, for the tests. */
const val BUSY_BUTTON_PROGRESS_TAG = "busy_button_progress"

private val BusyIndicatorSize = 18.dp
