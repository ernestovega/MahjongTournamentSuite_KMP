package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import androidx.compose.ui.platform.testTag
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.round_close_previous_confirm
import mahjongtournamentsuite.adminapp.generated.resources.round_close_previous_message
import mahjongtournamentsuite.adminapp.generated.resources.round_close_previous_never_started
import mahjongtournamentsuite.adminapp.generated.resources.round_close_previous_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_close_previous_title
import mahjongtournamentsuite.adminapp.generated.resources.round_control_start_blocked
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button

/**
 * The answers of the server to a Play whose round before is not closed (Ernesto, 2026-11-25), on the Timer and on Round
 * control. Open tables: "Close them and start" completes them and starts the round. Still in play: an error that says
 * to stop it first.
 */
@Composable
internal fun PreviousRoundDialogs(state: RoundTimerState, controller: RoundTimerController) {
    val scope = rememberCoroutineScope()
    state.closePrevious?.let { open ->
        TrackedDialog("ConfirmClosePreviousRound") {
            AlertDialog(
                modifier = Modifier.appFocusGroup(),
                onDismissRequest = { controller.dismissClosePrevious() },
                title = { MtsDialogTitle(stringResource(Res.string.round_close_previous_title, state.roundId)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                        MtsDialogText(
                            stringResource(
                                if (open.started) Res.string.round_close_previous_message else Res.string.round_close_previous_never_started,
                                open.roundId,
                                open.tables,
                            ),
                        )
                        // A failed request stays in the dialog, so "Close them and start" can be pressed again.
                        open.failure?.let { failure ->
                            MtsNotice(
                                text = failure.toUiText().asString(),
                                tone = MtsNoticeTone.Error,
                                modifier = Modifier.testTag(CLOSE_PREVIOUS_ERROR_TAG),
                            )
                        }
                    }
                },
                confirmButton = {
                    // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                    MtsDialogButtons {
                        // It closes tables of the players: a destructive action, in red. It takes seconds: the button
                        // shows a spinner and the dialog waits for the round to start (Ernesto, 15-dic-2026). It keeps
                        // its red while busy, so the spinner reads as work; the controller ignores a second press.
                        Button(
                            onClick = { scope.launch { controller.startClosingPrevious() } },
                            colors = MtsButtons.destructiveColors(),
                        ) {
                            BusyButtonText(stringResource(Res.string.round_close_previous_confirm), busy = open.closing)
                        }
                        FocusedTextButton(onClick = { controller.dismissClosePrevious() }, enabled = !open.closing) {
                            ButtonText(stringResource(Res.string.cancel))
                        }
                    }
                },
            )
        }
    }
    state.refusal?.let { error -> AppErrorDialog(error.toUiText(), onDismiss = { controller.dismissRefusal() }) }
}

/** The error of a failed "Close them and start", inside its dialog. */
internal const val CLOSE_PREVIOUS_ERROR_TAG = "close_previous_error"

/**
 * What keeps the selected round from starting, in place of the gong: the gong is for the room, so a restriction shows
 * before it (Ernesto, 15-dic-2026). Open tables of the round before come with "Close them", which completes them; then
 * the gong shows. A round before still in play says to stop it first.
 */
@Composable
internal fun StartBlockNotice(
    block: StartBlock,
    closing: Boolean,
    failure: AppError?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MtsNotice(tone = MtsNoticeTone.Warning, icon = Icons.Outlined.WarningAmber, modifier = modifier.testTag(START_BLOCK_TAG)) {
        Column(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val text = when (block) {
                is StartBlock.InPlay -> stringResource(Res.string.round_control_start_blocked, block.roundId)
                is StartBlock.OpenTables -> stringResource(
                    if (block.started) Res.string.round_close_previous_message else Res.string.round_close_previous_never_started,
                    block.roundId,
                    block.tables.joinToString(", "),
                )
            }
            Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            if (block is StartBlock.OpenTables) {
                failure?.let {
                    Text(
                        it.toUiText().asString(),
                        Modifier.fillMaxWidth().testTag(CLOSE_PREVIOUS_ERROR_TAG),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
                // It closes tables of the players: a destructive action, in red. The controller ignores a second press.
                Button(onClick = onClose, colors = MtsButtons.destructiveColors()) {
                    BusyButtonText(stringResource(Res.string.round_close_previous_tables), busy = closing)
                }
            }
        }
    }
}

/** The notice of [StartBlockNotice]. */
internal const val START_BLOCK_TAG = "start_block"
