package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle

/*
 * The dialogs of the suite (Ernesto, 2026-11-17):
 * - no icon above the title;
 * - the title, the text and the buttons are centered;
 * - the buttons go one under the other and centered, the main one on top, on every window size (Ernesto,
 *   2026-12-01: "ponlos en vertical centrados"): always through [MtsDialogButtons] or [MtsDialogScrollButtons], never
 *   in a row of their own nor in the dismiss slot of the dialog;
 * - a destructive action is red: filled when it is the main button, outlined when it is a secondary one;
 * - when the content scrolls and there is more than one button, the buttons go at the end of the content, inside its
 *   scroll, and not fixed under it (Ernesto, 2026-11-29): [MtsDialogScrollButtons], with
 *   `confirmButton = ButtonsInContent` (ui).
 */

/** The colors of the buttons of the suite that are not in the Material defaults. */
object MtsButtons {
    /** A text button: its text is the green of [MtsColors.link][com.etologic.mahjongtournamentsuite.presentation.theme.MtsColors.link], which reads at 4.5:1. */
    @Composable
    fun textColors(): ButtonColors = ButtonDefaults.textButtonColors(contentColor = MtsTheme.colors.link)

    /** An outlined button: its text is the green of the links, like [textColors]. */
    @Composable
    fun outlinedColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(contentColor = MtsTheme.colors.link)

    /**
     * A filled button: the button green in the light theme, the darker green of the top bar in the dark one, like the
     * selected items (Ernesto, 2026-12-05).
     */
    @Composable
    fun filledColors(): ButtonColors = ButtonDefaults.buttonColors(containerColor = MtsTheme.colors.selection, contentColor = MtsTheme.colors.onHeader)

    /** A destructive action that is the main button of its place, like "Delete" in a delete confirmation. */
    @Composable
    fun destructiveColors(): ButtonColors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    )

    /** A destructive action that is a secondary button, like "Discard" next to "Save". Use it with [destructiveBorder]. */
    @Composable
    fun destructiveOutlinedColors(): ButtonColors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)

    /** A rare destructive action that is only text, without a border, like "Delete my account" under a form. */
    @Composable
    fun destructiveTextColors(): ButtonColors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)

    /** A pill that a filter toggles on and off (a country, a value): filled with the primary color while on. */
    @Composable
    fun toggleColors(selected: Boolean): ButtonColors = if (selected) {
        ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
    } else {
        ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    /** The border of a secondary destructive button. A disabled one keeps the usual soft border. */
    @Composable
    fun destructiveBorder(enabled: Boolean = true): BorderStroke = if (enabled) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.error)
    } else {
        ButtonDefaults.outlinedButtonBorder(enabled = false)
    }
}

/** The title of a dialog, centered. [subtitle] is a short detail under it, like the round of a table. */
@Composable
fun MtsDialogTitle(text: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, textAlign = TextAlign.Center, style = LocalTextStyle.current.holdingTitle())
        subtitle?.let {
            Text(
                it,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** A paragraph of a dialog, centered. */
@Composable
fun MtsDialogText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

/**
 * The buttons of a dialog. Put them in the confirm slot of the AlertDialog, the main one first, and leave the dismiss
 * slot empty. They go one under the other and centered, the main one on top, on a phone and on a big window alike
 * (Ernesto, 2026-12-01).
 */
@Composable
fun MtsDialogButtons(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val placeables = measurables.map { it.measure(loose) }
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else placeables.maxOfOrNull { it.width } ?: 0
        // The text buttons of Material have little height, so a small gap keeps the stack together.
        val stackGap = 4.dp.roundToPx()
        val height = placeables.sumOf { it.height } + stackGap * (placeables.size - 1).coerceAtLeast(0)
        layout(width, height) {
            var y = 0
            placeables.forEach {
                it.place((width - it.width) / 2, y)
                y += it.height + stackGap
            }
        }
    }
}

/**
 * The buttons of a dialog whose content scrolls, at the end of that content and inside its scroll (Ernesto,
 * 2026-11-29): the last item of the scrolling column, or of the lazy list, of the text slot. The confirm slot of the
 * AlertDialog is `ButtonsInContent` (ui), which gives the content the space Material keeps for the buttons. A dialog
 * with only one button keeps it in the confirm slot.
 * [top] is the space over the buttons, added to the spacing of the column. Under them goes the bottom padding of the
 * dialog, inside the scroll, so the scroll and its fading edge reach the bottom edge of the dialog.
 */
@Composable
fun MtsDialogScrollButtons(
    modifier: Modifier = Modifier,
    top: Dp = MtsTheme.spacing.sm,
    content: @Composable () -> Unit,
) {
    MtsDialogButtons(modifier.padding(top = top, bottom = MtsDialogPadding), content = content)
}
