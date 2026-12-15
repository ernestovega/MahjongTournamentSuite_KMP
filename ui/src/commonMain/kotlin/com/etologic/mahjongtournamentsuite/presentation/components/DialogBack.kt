package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/**
 * The back closes the dialog that calls this, and only the dialog, when [dismissOnBack]. Without it the back does
 * nothing while the dialog shows. Android, iOS and the desktop already do that for every dialog. On the web the
 * browser back and the back gesture of a phone go through the browser history, so the dialog adds an entry there.
 * Call it next to the dialog, with its `onDismissRequest`.
 */
@Composable
expect fun DialogBackHandler(dismissOnBack: Boolean = true, onDismiss: () -> Unit)

/**
 * The `AlertDialog` of Material 3, with the back of [DialogBackHandler]. The screens use this one, so the browser
 * back closes the dialog on the web too.
 *
 * Its text always scrolls (Ernesto, 2026-12-05): with large letters, a small phone or both, a dialog never cuts its
 * text or squeezes its buttons, it scrolls. The text goes in [dialogVerticalScroll] on its own, so a dialog needs
 * nothing for it. A dialog whose text scrolls by itself (a lazy list, its own `verticalScroll`, buttons in the content)
 * says so with [textScrolls] = true or `confirmButton = ButtonsInContent`, because a scroll inside another one in the
 * same direction cannot be measured. `DialogScrollButtonsConventionTest` checks both.
 */
@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    shape: Shape = AlertDialogDefaults.shape,
    containerColor: Color = AlertDialogDefaults.containerColor,
    iconContentColor: Color = AlertDialogDefaults.iconContentColor,
    titleContentColor: Color = AlertDialogDefaults.titleContentColor,
    textContentColor: Color = AlertDialogDefaults.textContentColor,
    tonalElevation: Dp = AlertDialogDefaults.TonalElevation,
    properties: DialogProperties = DialogProperties(),
    textScrolls: Boolean = false,
) {
    DialogBackHandler(properties.dismissOnBackPress, onDismissRequest)
    // A dialog that does not focus a control of its own takes the focus itself, so Tab goes through its controls and
    // not through the screen behind it (UX review, tanda 4, 13-dic-2026). The dialog, not its first control: a text
    // field would open the keyboard of a phone.
    val dialogFocus = remember { FocusRequester() }
    var holdsFocus by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        repeat(DIALOG_FOCUS_FRAMES) { withFrameNanos { } }
        if (!holdsFocus) runCatching { dialogFocus.requestFocus() }
    }
    val content: (@Composable () -> Unit)? = when {
        text == null -> null
        // Closed by the cross of its title, with no buttons: the content takes their space, and the padding of the
        // dialog goes under it inside the scroll, so the fading edge reaches the bottom edge (Ernesto, 15-dic-2026).
        confirmButton === NoDialogButtons && dismissButton == null -> if (textScrolls) {
            { Box(Modifier.intoButtonSpace()) { text() } }
        } else {
            { Box(Modifier.intoButtonSpace()) { Column(Modifier.dialogVerticalScroll().padding(bottom = MtsDialogPadding)) { text() } } }
        }
        // With the buttons inside the content, the space that Material keeps under the text for them goes to the content.
        confirmButton === ButtonsInContent && dismissButton == null -> {
            { Box(Modifier.intoButtonSpace()) { text() } }
        }
        textScrolls || confirmButton === ButtonsInContent -> text
        else -> {
            { Column(Modifier.dialogVerticalScroll()) { text() } }
        }
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.focusRequester(dialogFocus).onFocusChanged { holdsFocus = it.hasFocus }.focusable(),
        dismissButton = dismissButton,
        icon = icon,
        title = title,
        text = content,
        shape = shape,
        containerColor = containerColor,
        iconContentColor = iconContentColor,
        titleContentColor = titleContentColor,
        textContentColor = textContentColor,
        tonalElevation = tonalElevation,
        properties = properties,
    )
}

/**
 * The confirm slot of a dialog whose buttons are at the end of its content, inside its scroll
 * ([MtsDialogScrollButtons]): `confirmButton = ButtonsInContent`. The dialog then gives the content the space under
 * it that Material keeps for the buttons and its bottom padding, so the fading edge of the scroll reaches the bottom
 * edge of the dialog. The buttons keep that padding under them, inside the scroll.
 */
val ButtonsInContent: @Composable () -> Unit = {}

/**
 * The confirm slot of a dialog without buttons, closed by the cross of its title ([ClosableDialogTitle]):
 * `confirmButton = NoDialogButtons`. Its content takes the space of the buttons and reaches the bottom edge of the
 * dialog. A text that scrolls by itself ([textScrolls]) ends with [MtsDialogPadding] inside its scroll; any other
 * text gets the scroll and that padding from the dialog.
 */
val NoDialogButtons: @Composable () -> Unit = {}

/** The frames a dialog waits for its content to focus a control of its own. */
private const val DIALOG_FOCUS_FRAMES = 3

/**
 * The space that Material keeps under the text of an AlertDialog: the gap to its buttons and the padding of the
 * dialog. The content reaches the bottom edge of the dialog over it, so its fading edge touches that edge (Ernesto,
 * 29-nov-2026), and the end of the scroll keeps the same space under the buttons ([MtsDialogScrollButtons]).
 */
private val MaterialSpaceUnderText = 48.dp

/** The content takes [MaterialSpaceUnderText] more than its place, over the space under it. */
private fun Modifier.intoButtonSpace(): Modifier = layout { measurable, constraints ->
    val extra = MaterialSpaceUnderText.roundToPx()
    val maxHeight = if (constraints.hasBoundedHeight) constraints.maxHeight + extra else Constraints.Infinity
    val placeable = measurable.measure(constraints.copy(maxHeight = maxHeight))
    val height = (placeable.height - extra).coerceIn(constraints.minHeight, maxOf(constraints.minHeight, placeable.height))
    layout(placeable.width, height) { placeable.place(0, 0) }
}
