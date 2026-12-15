package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.action_close
import org.jetbrains.compose.resources.stringResource

/** The tag of the cross that closes a dialog, for the UI tests. */
const val DIALOG_CLOSE_TAG = "dialogClose"

/**
 * The title of a dialog with a cross in its top right corner that closes it. Dialogs have no Close button: the cross
 * takes its place, so the content has that height, and a scroll reaches the bottom edge of the dialog (Ernesto,
 * 15-dic-2026; the profile had it since 26-nov). Buttons for a real choice, like Cancel, stay where they were.
 *
 * The cross sits in the corner of the dialog, over its padding. The title keeps the same margin on both sides, so it
 * stays centered and never runs under the cross. [content] is the title itself; without one, the slot keeps only the
 * height that the cross needs above the text of the dialog.
 */
@Composable
fun ClosableDialogTitle(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** To give the cross the first focus of the dialog. */
    focusRequester: FocusRequester? = null,
    content: (@Composable () -> Unit)? = null,
) {
    Box(modifier.fillMaxWidth()) {
        if (content != null) {
            Box(Modifier.fillMaxWidth().padding(horizontal = DialogCloseInset)) { content() }
        } else {
            Box(Modifier.fillMaxWidth().height(DialogCloseAloneHeight))
        }
        Box(Modifier.matchParentSize()) {
            FocusedIconButton(
                onClick = onClose,
                enabled = enabled,
                focusRequester = focusRequester,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .wrapContentHeight(align = Alignment.Top, unbounded = true)
                    .offset(x = DialogCloseOutset, y = -DialogCloseOutset),
                buttonModifier = Modifier.testTag(DIALOG_CLOSE_TAG),
            ) {
                Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.action_close))
            }
        }
    }
}

/** The centered title [text] of a dialog, with its [subtitle] or an [info] icon, and the cross that closes it. */
@Composable
fun ClosableDialogTitle(
    text: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    info: String? = null,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
) {
    ClosableDialogTitle(onClose = onClose, modifier = modifier, enabled = enabled, focusRequester = focusRequester) {
        if (info != null) MtsDialogTitleWithInfo(text, info, subtitle = subtitle) else MtsDialogTitle(text, subtitle = subtitle)
    }
}

/** How far the cross goes into the padding of the dialog, to the right and up. */
private val DialogCloseOutset = 12.dp

/** The width that the 48 dp cross takes from the title, on each side, so a centered title never reaches it. */
private val DialogCloseInset = 36.dp

/** The height of the title slot with only the cross: its 36 dp under the top padding, less the gap to the text. */
private val DialogCloseAloneHeight = 20.dp
