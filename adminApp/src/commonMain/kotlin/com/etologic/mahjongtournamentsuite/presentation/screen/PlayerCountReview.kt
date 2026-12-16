package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountBlocker
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.DrawBackupRunningNote
import com.etologic.mahjongtournamentsuite.presentation.components.DrawExplanationButton
import com.etologic.mahjongtournamentsuite.presentation.components.DrawExplanationDialog
import com.etologic.mahjongtournamentsuite.presentation.components.InfoNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_slots
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_waiting
import mahjongtournamentsuite.adminapp.generated.resources.pc_back
import mahjongtournamentsuite.adminapp.generated.resources.pc_confirm
import mahjongtournamentsuite.adminapp.generated.resources.pc_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_extra_meetings
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_tell_room
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_text
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_text_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_done_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_drawn_again_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_drawn_again_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_failed
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_send
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_sent
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_skip
import mahjongtournamentsuite.adminapp.generated.resources.pc_emails_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_from_to
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_people_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_played_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_rounds
import mahjongtournamentsuite.adminapp.generated.resources.pc_kept_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_struck
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_completed
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_no_rounds_left
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_pending
import mahjongtournamentsuite.adminapp.generated.resources.pc_locked_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_note
import mahjongtournamentsuite.adminapp.generated.resources.pc_note_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_annul
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_keep
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_leave_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_by_round
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_new
import mahjongtournamentsuite.adminapp.generated.resources.pc_points_team_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_label
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_registrations
import mahjongtournamentsuite.adminapp.generated.resources.pc_removed_tables
import mahjongtournamentsuite.adminapp.generated.resources.pc_round_one
import mahjongtournamentsuite.adminapp.generated.resources.pc_rounds_span
import mahjongtournamentsuite.adminapp.generated.resources.pc_sure_text
import mahjongtournamentsuite.adminapp.generated.resources.pc_sure_text_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_team_changes
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/**
 * The second step: what the new draw deletes, adds and keeps, and how the draw works. During the tournament, also
 * what the head referee chooses for the points ([form]).
 */
@Composable
internal fun ColumnScope.ReviewContent(
    summary: PlayerCountSummary,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
    form: PlayerCountForm = PlayerCountForm(),
    onFormChange: (PlayerCountForm) -> Unit = {},
) {
    val rounds = summary.roundsLeft
    if (rounds != null) {
        DuringReviewContent(summary, rounds, form, onFormChange, onConfirm, onBack)
        return
    }
    var showDrawExplanation by remember { mutableStateOf(false) }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountConfirm"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_confirm_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, summary.from, summary.to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_removed_label),
            buildList {
                add(stringResource(Res.string.pc_removed_tables, summary.rounds))
                if (summary.leaving.isNotEmpty()) {
                    // Each person and each team on its own line, under its bullet (Ernesto, 24-nov).
                    add(BulletItem(stringResource(Res.string.pc_removed_people), summary.leaving, "playerCountLeaving"))
                    if (summary.teamChanges.isNotEmpty()) {
                        add(BulletItem(stringResource(Res.string.pc_team_changes), summary.teamChanges, "playerCountTeamChanges"))
                    }
                    if (summary.hasRegistrations) add(stringResource(Res.string.pc_removed_registrations))
                }
            },
        )
        if (summary.newSlots > 0) {
            BulletGroup(
                stringResource(Res.string.pc_added_label),
                buildList {
                    val empty = summary.newSlots - summary.fromWaiting.size
                    if (summary.isTeams) {
                        add(pluralStringResource(Res.plurals.pc_added_teams, summary.newSlots / PlayerCountRules.STEP, summary.newSlots / PlayerCountRules.STEP))
                    } else if (empty > 0) {
                        add(pluralStringResource(Res.plurals.pc_added_slots, empty, empty))
                    }
                    if (summary.fromWaiting.isNotEmpty()) {
                        add(BulletItem(stringResource(Res.string.pc_added_waiting), summary.fromWaiting, "playerCountFromWaiting"))
                    }
                },
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_kept_label),
            buildList {
                add(stringResource(Res.string.pc_kept_people))
                if (summary.isTeams) add(stringResource(Res.string.pc_kept_teams))
                add(stringResource(Res.string.pc_kept_rounds))
            },
        )
        Text(
            stringResource(Res.string.pc_note),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DrawExplanationButton(onClick = { showDrawExplanation = true })
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onConfirm,
            colors = MtsButtons.destructiveColors(),
            buttonModifier = Modifier.testTag("playerCountConfirmButton"),
        ) { ButtonText(stringResource(Res.string.pc_confirm)) }
        TextButton(onClick = onBack, modifier = Modifier.testTag("playerCountBack")) { ButtonText(stringResource(Res.string.pc_back)) }
    }
    if (showDrawExplanation) {
        DrawExplanationDialog(onDismiss = { showDrawExplanation = false })
    }
}

/**
 * The review during the tournament: the rounds drawn again, the rounds kept as they were played, the people who leave
 * (struck through in the rankings, never deleted), and the two choices of the head referee (Ernesto, 22-nov): whether
 * the rounds played by the people who leave count, and, with team changes, which team gets the points of each round.
 */
@Composable
private fun ColumnScope.DuringReviewContent(
    summary: PlayerCountSummary,
    rounds: IntRange,
    form: PlayerCountForm,
    onFormChange: (PlayerCountForm) -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit,
) {
    var showDrawExplanation by remember { mutableStateOf(false) }
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountConfirm"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_confirm_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, summary.from, summary.to),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BulletGroup(
            stringResource(Res.string.pc_drawn_again_label),
            listOf(stringResource(Res.string.pc_drawn_again_rounds, roundsText(rounds))),
            "playerCountDrawnAgain",
        )
        BulletGroup(
            stringResource(Res.string.pc_leave_label),
            buildList {
                add(BulletItem(stringResource(Res.string.pc_leave_struck), summary.leaving, "playerCountLeaving"))
                if (summary.teamChanges.isNotEmpty()) {
                    add(BulletItem(stringResource(Res.string.pc_team_changes), summary.teamChanges, "playerCountTeamChanges"))
                }
            },
        )
        BulletGroup(
            stringResource(Res.string.pc_kept_label),
            buildList {
                if (rounds.first > 1) add(stringResource(Res.string.pc_kept_played_rounds, rounds.first - 1))
                add(stringResource(Res.string.pc_kept_people_during))
                if (summary.isTeams) add(stringResource(Res.string.pc_kept_teams))
                add(stringResource(Res.string.pc_kept_rounds))
            },
        )
        PointsChoice(
            title = stringResource(Res.string.pc_points_leave_title),
            first = stringResource(Res.string.pc_points_keep),
            second = stringResource(Res.string.pc_points_annul),
            firstChosen = form.keepResults,
            tag = "playerCountKeepResults",
            onChoose = { onFormChange(form.copy(keepResults = it)) },
        )
        if (summary.teamChanges.isNotEmpty()) {
            PointsChoice(
                title = stringResource(Res.string.pc_points_team_title),
                first = stringResource(Res.string.pc_points_team_by_round),
                second = stringResource(Res.string.pc_points_team_new),
                firstChosen = form.teamPointsByRound,
                tag = "playerCountTeamPoints",
                onChoose = { onFormChange(form.copy(teamPointsByRound = it)) },
            )
        }
        PointsChoice(
            title = stringResource(Res.string.pc_emails_title),
            first = stringResource(Res.string.pc_emails_send),
            second = stringResource(Res.string.pc_emails_skip),
            firstChosen = form.sendEmails,
            tag = "playerCountSendEmails",
            onChoose = { onFormChange(form.copy(sendEmails = it)) },
        )
        Text(
            stringResource(Res.string.pc_note_during),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            DrawExplanationButton(onClick = { showDrawExplanation = true })
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onConfirm,
            colors = MtsButtons.destructiveColors(),
            buttonModifier = Modifier.testTag("playerCountConfirmButton"),
        ) { ButtonText(stringResource(Res.string.pc_confirm)) }
        TextButton(onClick = onBack, modifier = Modifier.testTag("playerCountBack")) { ButtonText(stringResource(Res.string.pc_back)) }
    }
    if (showDrawExplanation) {
        DrawExplanationDialog(onDismiss = { showDrawExplanation = false })
    }
}

/** A choice of the head referee between two ways, as two radio lines under a title. [onChoose] gets true for [first]. */
@Composable
private fun PointsChoice(title: String, first: String, second: String, firstChosen: Boolean, tag: String, onChoose: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth().selectableGroup().testTag(tag), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyMedium.emphasized())
        listOf(true to first, false to second).forEach { (value, label) ->
            MtsRadioRow(
                selected = firstChosen == value,
                onClick = { onChoose(value) },
                modifier = Modifier.fillMaxWidth().testTag("$tag-$value"),
                gap = 12.dp,
                contentPadding = PaddingValues(vertical = 6.dp),
                controlPadding = 0.dp,
            ) {
                Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** The last word before the draw: it cannot be undone. [rounds]: during the tournament, the rounds drawn again. */
@Composable
internal fun SureDialog(rounds: IntRange? = null, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    TrackedDialog("PlayerCountSure") {
        AlertDialog(
            modifier = Modifier.appFocusGroup().testTag("playerCountSure"),
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.pc_confirm_title), onClose = onDismiss) },
            text = {
                MtsDialogText(
                    if (rounds == null) stringResource(Res.string.pc_sure_text) else stringResource(Res.string.pc_sure_text_during, roundsText(rounds)),
                )
            },
            confirmButton = {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Button(
                        onClick = onConfirm,
                        colors = MtsButtons.destructiveColors(),
                        buttonModifier = Modifier.testTag("playerCountSureButton"),
                    ) { ButtonText(stringResource(Res.string.pc_confirm)) }
                }
            },
        )
    }
}

/** A bullet line with its own list under it, one entry per line (people, teams). */
private class BulletItem(val text: String, val lines: List<String>, val tag: String)

/** A label and its bullet lines: a String, or a [BulletItem]. Each line hangs under its bullet. */
@Composable
private fun BulletGroup(label: String, items: List<Any>, tag: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = if (tag == null) Modifier else Modifier.testTag(tag)) {
        Text(label, style = MaterialTheme.typography.bodyMedium.emphasized())
        items.forEach { item ->
            Row {
                Text("•", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(16.dp))
                if (item is BulletItem) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(item.text, style = MaterialTheme.typography.bodyMedium)
                        item.lines.forEachIndexed { index, line ->
                            Row {
                                Text("◦", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(16.dp))
                                Text(line, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag("${item.tag}-$index"))
                            }
                        }
                    }
                } else {
                    Text(item.toString(), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

/** The draw and the save are running: the tries and, after the time limit of the first way, the second way. */
@Composable
internal fun WorkingContent(text: String, backup: Boolean) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.xl).testTag("playerCountWorking"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        MtsDialogText(text)
        if (backup) DrawBackupRunningNote()
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun ColumnScope.DoneContent(
    previous: Int,
    now: Int,
    emailsSent: Int,
    noEmail: List<String>,
    emailFailed: List<String>,
    onClose: () -> Unit,
    /** During the tournament, the rounds drawn again. */
    during: IntRange? = null,
    /** During the tournament: the organizer asked for the emails; without them, a reminder to tell the room. */
    emailsAsked: Boolean = true,
    /** The meetings allowed beyond the rule to draw the rounds left in time. */
    extraMeetings: Int = 0,
) {
    ScrollableColumnWithScrollbar(
        state = rememberScrollState(),
        // It reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        modifier = Modifier.weight(1f).fillMaxWidth().screenFullBleed().testTag("playerCountDone"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        scrollbar = MtsScrollbar.Overlay,
        contentPadding = screenListPadding(),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(Res.string.pc_done_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
            Text(
                stringResource(Res.string.pc_from_to, previous, now),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (during != null) {
            MtsDialogText(stringResource(Res.string.pc_done_text_during, roundsText(during)))
            if (extraMeetings > 0) InfoNotice(stringResource(Res.string.pc_done_extra_meetings), Modifier.testTag("playerCountExtraMeetings"))
            if (!emailsAsked) {
                MtsDialogText(stringResource(Res.string.pc_done_tell_room), modifier = Modifier.testTag("playerCountTellRoom"))
                return@ScrollableColumnWithScrollbar
            }
        } else {
            MtsDialogText(stringResource(Res.string.pc_done_text, now))
        }
        MtsDialogText(pluralStringResource(Res.plurals.pc_emails_sent, emailsSent, emailsSent), modifier = Modifier.testTag("playerCountEmailsSent"))
        // The organizer tells these people by hand: they have no email, or the email failed.
        if (noEmail.isNotEmpty()) BulletGroup(stringResource(Res.string.pc_emails_none), noEmail, "playerCountNoEmail")
        if (emailFailed.isNotEmpty()) BulletGroup(stringResource(Res.string.pc_emails_failed), emailFailed, "playerCountEmailFailed")
    }
    MtsDialogButtons {
        Button(onClick = onClose, buttonModifier = Modifier.testTag("playerCountClose")) { ButtonText(stringResource(Res.string.close)) }
    }
}

/** Why the number of players cannot change now. */
@Composable
internal fun ColumnScope.LockedContent(blocker: PlayerCountBlocker, onClose: () -> Unit) {
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().padding(top = MtsTheme.spacing.xl).testTag("playerCountLocked"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
    ) {
        Text(
            stringResource(Res.string.pc_locked_title),
            style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle(),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(
                when (blocker) {
                    PlayerCountBlocker.NO_ROUNDS_LEFT -> Res.string.pc_locked_no_rounds_left
                    PlayerCountBlocker.COMPLETED -> Res.string.pc_locked_completed
                    PlayerCountBlocker.DRAW_PENDING -> Res.string.pc_locked_pending
                },
            ),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(MtsTheme.spacing.sm))
        OutlinedButton(onClick = onClose) { ButtonText(stringResource(Res.string.close)) }
    }
}

/** The rounds of [rounds] after "the tables": "of rounds 3 to 5", or "of round 5" when it is only one. */
@Composable
internal fun roundsText(rounds: IntRange): String = if (rounds.first == rounds.last) {
    stringResource(Res.string.pc_round_one, rounds.first)
} else {
    stringResource(Res.string.pc_rounds_span, rounds.first, rounds.last)
}
