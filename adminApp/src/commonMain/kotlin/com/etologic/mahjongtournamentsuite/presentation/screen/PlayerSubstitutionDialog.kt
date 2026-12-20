package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.SubstitutionReason
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDividedColumn
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.a_disqualified_player_gets_0_table
import mahjongtournamentsuite.adminapp.generated.resources.first_round_of_the_substitute
import mahjongtournamentsuite.adminapp.generated.resources.reason
import mahjongtournamentsuite.adminapp.generated.resources.reason_disqualified
import mahjongtournamentsuite.adminapp.generated.resources.reason_ill
import mahjongtournamentsuite.adminapp.generated.resources.reason_late
import mahjongtournamentsuite.adminapp.generated.resources.remove_substitution
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.substitute
import mahjongtournamentsuite.adminapp.generated.resources.substitution
import mahjongtournamentsuite.adminapp.generated.resources.substitution_explanation
import mahjongtournamentsuite.adminapp.generated.resources.the_head_referee_excluded_the_player
import mahjongtournamentsuite.adminapp.generated.resources.the_player_leaves_after_the_session
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip

/**
 * The editor sets here that a substitute plays for a player from a round on.
 * The EMA rules decide the table points. The substitute is never recorded.
 */
@Composable
fun PlayerSubstitutionDialog(
    playerName: String,
    current: PlayerSubstitution?,
    rounds: List<Int>,
    defaultRound: Int,
    busy: Boolean,
    onSave: (PlayerSubstitution) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    var reason by remember { mutableStateOf(current?.reason ?: SubstitutionReason.ILLNESS) }
    var fromRound by remember { mutableStateOf(current?.fromRound ?: defaultRound) }
    var duringSession by remember { mutableStateOf(current?.duringSession ?: false) }
    var excluded by remember { mutableStateOf(current?.excludedFromEma ?: false) }
    var pressed by remember { mutableStateOf<String?>(null) }

    TrackedDialog("SubstitutePlayerQuestion") {
        AlertDialog(
            onDismissRequest = onDismiss,
            // A short title fits one line on a phone. The player goes under it.
            // What a substitution means is in the info icon of the title (Ernesto, 14-dic-2026: no explanatory text on screen).
            title = {
                ClosableDialogTitle(
                    stringResource(Res.string.substitution),
                    onClose = onDismiss,
                    subtitle = playerName,
                    info = stringResource(Res.string.substitution_explanation),
                )
            },
            // The same gap between the sections, parted by a plain line with no diamond (Ernesto, 14-dic-2026), and the
            // same height for every radio and checkbox line.
            text = {
                MtsDividedColumn(Modifier.dialogVerticalScroll()) {
                    SubstitutionSection(stringResource(Res.string.reason)) {
                        SubstitutionReason.entries.forEach { option ->
                            MtsRadioRow(
                                selected = reason == option,
                                onClick = {
                                    reason = option
                                    if (option == SubstitutionReason.LATE) duringSession = false
                                    if (option != SubstitutionReason.ILLNESS) excluded = false
                                },
                                modifier = Modifier.fillMaxWidth(),
                                gap = 12.dp,
                                contentPadding = ChoiceLinePadding,
                                controlPadding = 0.dp,
                            ) {
                                ChoiceText(
                                    when (option) {
                                        SubstitutionReason.LATE -> stringResource(Res.string.reason_late)
                                        SubstitutionReason.ILLNESS -> stringResource(Res.string.reason_ill)
                                        SubstitutionReason.DISQUALIFIED -> stringResource(Res.string.reason_disqualified)
                                    },
                                )
                            }
                        }
                    }
                    SubstitutionSection(stringResource(Res.string.first_round_of_the_substitute)) {
                        // Every round in sight: with many rounds they go on in more lines, centered (Ernesto, 14-dic-2026:
                        // a row that scrolled sideways hid the rounds after the fourth).
                        FlowRow(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            rounds.forEach { round ->
                                FilterChip(selected = fromRound == round, onClick = { fromRound = round }, label = { Text("$round") })
                            }
                        }
                    }
                    if (reason != SubstitutionReason.DISQUALIFIED) {
                        Column {
                            if (reason != SubstitutionReason.LATE) {
                                MtsCheckboxRow(
                                    checked = duringSession,
                                    onCheckedChange = { duringSession = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    gap = 12.dp,
                                    contentPadding = ChoiceLinePadding,
                                    controlPadding = 0.dp,
                                ) { ChoiceText(stringResource(Res.string.the_player_leaves_after_the_session)) }
                            }
                            if (reason == SubstitutionReason.ILLNESS) {
                                MtsCheckboxRow(
                                    checked = excluded,
                                    onCheckedChange = { excluded = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    gap = 12.dp,
                                    contentPadding = ChoiceLinePadding,
                                    controlPadding = 0.dp,
                                ) { ChoiceText(stringResource(Res.string.the_head_referee_excluded_the_player)) }
                            }
                        }
                    } else {
                        Text(
                            stringResource(Res.string.a_disqualified_player_gets_0_table),
                            Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                    MtsDialogScrollButtons {
                        // The pressed button shows the spinner; the other one waits, off (busy-confirm-buttons).
                        Button(
                            enabled = !busy || pressed == "save",
                            onClick = {
                                if (!busy) {
                                    pressed = "save"
                                    onSave(PlayerSubstitution(reason, fromRound, duringSession, excluded))
                                }
                            },
                        ) { BusyButtonText(stringResource(if (current == null) Res.string.substitute else Res.string.save), busy = busy && pressed == "save") }
                        if (current != null) {
                            OutlinedButton(
                                enabled = !busy || pressed == "remove",
                                onClick = {
                                    if (!busy) {
                                        pressed = "remove"
                                        onRemove()
                                    }
                                },
                                colors = MtsButtons.destructiveOutlinedColors(),
                                border = MtsButtons.destructiveBorder(!busy || pressed == "remove"),
                            ) { BusyButtonText(stringResource(Res.string.remove_substitution), busy = busy && pressed == "remove") }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** A labelled part of the substitution dialog: a small centered title and its content close under it. */
@Composable
private fun SubstitutionSection(label: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.fillMaxWidth(), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        content()
    }
}

/** The text of a radio or checkbox line. It takes the rest of the line and wraps when it is long. */
@Composable
private fun RowScope.ChoiceText(text: String) {
    Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
}

/** The padding inside a line of a choice, so the whole line is the touch target. */
private val ChoiceLinePadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
