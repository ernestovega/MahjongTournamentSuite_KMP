package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
) {
    DialogBackHandler(properties.dismissOnBackPress, onDismissRequest)
    // With the buttons inside the content, the space that Material keeps under the text for them goes to the content.
    val content = if (confirmButton === ButtonsInContent && dismissButton == null && text != null) {
        { Box(Modifier.intoButtonSpace()) { text() } }
    } else {
        text
    }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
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
