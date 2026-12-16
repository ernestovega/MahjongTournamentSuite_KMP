package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.RoundControlChange
import com.etologic.mahjongtournamentsuite.domain.model.TableKey
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.RowOrStack
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.boldHelpTitles
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again
import mahjongtournamentsuite.adminapp.generated.resources.reset_timer
import mahjongtournamentsuite.adminapp.generated.resources.results_hidden_notice
import mahjongtournamentsuite.adminapp.generated.resources.results_revealed_notice
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results
import mahjongtournamentsuite.adminapp.generated.resources.round_control_auto
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_closed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_notice
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_review
import mahjongtournamentsuite.adminapp.generated.resources.round_control_hands
import mahjongtournamentsuite.adminapp.generated.resources.round_control_hands_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_not_started
import mahjongtournamentsuite.adminapp.generated.resources.round_control_open
import mahjongtournamentsuite.adminapp.generated.resources.round_control_over
import mahjongtournamentsuite.adminapp.generated.resources.round_control_paused
import mahjongtournamentsuite.adminapp.generated.resources.round_control_players
import mahjongtournamentsuite.adminapp.generated.resources.round_control_running
import mahjongtournamentsuite.adminapp.generated.resources.round_control_seats
import mahjongtournamentsuite.adminapp.generated.resources.round_control_seats_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_start_blocked
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_completed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_round
import mahjongtournamentsuite.adminapp.generated.resources.set_time
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_resume
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_offline
import mahjongtournamentsuite.adminapp.generated.resources.timer_pause
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/** The time left and the state of the round, centered, in red once the time is over, like the Timer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClockTimeRow(state: RoundTimerState, remaining: Long, finished: Boolean) {
    val status = when {
        !state.isStarted -> Res.string.round_control_not_started
        finished -> Res.string.round_control_over
        !state.isRunning -> Res.string.round_control_paused
        else -> Res.string.round_control_running
    }
    val color = if (finished) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    // With large text the state goes under the time instead of breaking inside a word (Ernesto, 2026-12-06: never cut
    // or shrink a text).
    FlowRow(
        Modifier.fillMaxWidth(),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(formatHms(remaining), style = MaterialTheme.typography.headlineMedium.inTextFont().emphasized().holdingTitle(), color = color)
        Text(
            stringResource(status),
            style = MaterialTheme.typography.titleMedium,
            color = if (finished) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun ClockCard(
    state: RoundTimerState,
    now: Long,
    remaining: Long,
    finished: Boolean,
    /** The round in play that keeps this one from starting, or null. */
    startBlockedBy: Int?,
    modifier: Modifier,
    onPrompt: (RoundControlPrompt) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    controller: RoundTimerController,
) {
    val canClock = state.canControl && !state.isOffline
    RoundControlSection(
        title = stringResource(Res.string.round_control_clock),
        info = stringResource(Res.string.round_control_clock_help),
        modifier = modifier,
    ) {
        // Like the Timer: an ended round shows its time and its state in red.
        ClockTimeRow(state, remaining, finished)
        if (state.isOffline) {
            Text(stringResource(Res.string.timer_offline), Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
        }
        state.latePlannedStart(now)?.let { LateStartNotice(it) }
        // Centered rows of buttons: the main action first and the others under it. They go one under the other when they
        // do not fit whole (big text, long languages). Not a FlowRow: the two column layout measures with intrinsics.
        val buttonRow: @Composable (@Composable () -> Unit) -> Unit = { buttons ->
            RowOrStack(Modifier.fillMaxWidth(), content = buttons)
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                !state.isStarted -> {
                    // The restriction of the round before shows before the start, as on the Timer, whose gong waits
                    // for it (Ernesto, 15-dic-2026).
                    val block = state.startBlock(now)
                    val canStart = canClock && startBlockedBy == null && block == null && state.startChecked
                    if (block != null) {
                        StartBlockNotice(
                            block = block,
                            closing = state.closingPreviousTables,
                            failure = state.closePreviousTablesFailure,
                            onClose = { scope.launch { controller.closePreviousTables() } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        startBlockedBy?.let {
                            Text(
                                stringResource(Res.string.round_control_start_blocked, it),
                                Modifier.fillMaxWidth().testTag("start_blocked"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    buttonRow {
                        FocusedButton(enabled = canStart, onClick = { scope.launch { controller.play() } }) {
                            ButtonText(stringResource(Res.string.timer_gong_start))
                        }
                    }
                    buttonRow {
                        FocusedOutlinedButton(enabled = canStart, onClick = { onPrompt(RoundControlPrompt.StartedAgo) }) {
                            ButtonText(stringResource(Res.string.timer_started_ago))
                        }
                    }
                }
                !finished -> buttonRow {
                    if (state.isRunning) {
                        FocusedButton(enabled = canClock, onClick = { scope.launch { controller.pause() } }) {
                            ButtonText(stringResource(Res.string.timer_pause))
                        }
                    } else {
                        FocusedButton(enabled = canClock, onClick = { scope.launch { controller.play() } }) {
                            ButtonText(stringResource(Res.string.timer_gong_resume))
                        }
                    }
                    // A Timer without a tournament has no round to end.
                    if (!state.independent) {
                        FocusedOutlinedButton(enabled = canClock, onClick = { onPrompt(RoundControlPrompt.ConfirmStop) }) {
                            ButtonText(stringResource(Res.string.timer_stop))
                        }
                    }
                }
            }
            if (state.isStarted) {
                buttonRow {
                    FocusedOutlinedButton(enabled = canClock, onClick = { onPrompt(RoundControlPrompt.SetTime) }) {
                        ButtonText(stringResource(Res.string.set_time))
                    }
                    FocusedOutlinedButton(enabled = canClock, onClick = { scope.launch { controller.askReset() } }) {
                        ButtonText(stringResource(Res.string.reset_timer))
                    }
                }
            }
        }
    }
}

/** What the players of the round can do: add hands and set the seats. */
@Composable
internal fun PlayersCard(
    hands: ControlMode,
    seats: ControlMode,
    enabled: Boolean,
    groupsSideBySide: Boolean,
    modifier: Modifier,
    onChange: (RoundControlChange) -> Unit,
) {
    RoundControlSection(title = stringResource(Res.string.round_control_players), info = null, modifier = modifier) {
        val handsGroup: @Composable (Modifier) -> Unit = { groupModifier ->
            LabeledModes(
                label = stringResource(Res.string.round_control_hands),
                info = stringResource(Res.string.round_control_hands_help),
                modifier = groupModifier,
            ) { ModeRadios(tag = "hands", selected = hands, enabled = enabled) { onChange(RoundControlChange(hands = it)) } }
        }
        val seatsGroup: @Composable (Modifier) -> Unit = { groupModifier ->
            LabeledModes(
                label = stringResource(Res.string.round_control_seats),
                info = stringResource(Res.string.round_control_seats_help),
                modifier = groupModifier,
            ) { ModeRadios(tag = "seats", selected = seats, enabled = enabled) { onChange(RoundControlChange(seats = it)) } }
        }
        // Three options as radio buttons, one under the other: they read the same on a phone and on a big screen.
        // The two groups sit side by side when the dialog is wide enough. No BoxWithConstraints here: the two column
        // layout measures the cards with intrinsics.
        if (groupsSideBySide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                handsGroup(Modifier.weight(1f))
                seatsGroup(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                handsGroup(Modifier.fillMaxWidth())
                seatsGroup(Modifier.fillMaxWidth())
            }
        }
    }
}

/** A small label above its segmented buttons. */
@Composable
internal fun LabeledSegments(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

/** In play or Completed: the same mark as the Completed switch of the table editor. A completed table takes no hand. */
@Composable
internal fun StatusSegments(table: TournamentTable, enabled: Boolean, modifier: Modifier, onChange: (RoundControlChange) -> Unit) {
    ChoiceSegments(
        choices = listOf(
            Choice(stringResource(Res.string.round_control_table_in_play), !table.isCompleted, "table_${table.tableId}_in_play") {
                if (table.isCompleted) onChange(RoundControlChange(reopenTables = listOf(table.tableId)))
            },
            Choice(stringResource(Res.string.round_control_table_completed), table.isCompleted, "table_${table.tableId}_completed") {
                if (!table.isCompleted) onChange(RoundControlChange(completeTables = listOf(table.tableId)))
            },
        ),
        enabled = enabled,
        modifier = modifier,
    )
}

/** Like the round, Open or Closed: the hand entry of one table. */
@Composable
internal fun HandsSegments(tableId: Int, selected: ControlMode, enabled: Boolean, modifier: Modifier, onChange: (RoundControlChange) -> Unit) {
    ChoiceSegments(
        choices = ControlMode.entries.map { mode ->
            val label = when (mode) {
                ControlMode.AUTO -> Res.string.round_control_table_round
                ControlMode.OPEN -> Res.string.round_control_open
                ControlMode.CLOSED -> Res.string.round_control_closed
            }
            Choice(stringResource(label), mode == selected, "table_${tableId}_${mode.name.lowercase()}") {
                if (mode != selected) onChange(RoundControlChange(table = tableId to mode))
            }
        },
        enabled = enabled,
        modifier = modifier,
    )
}

/** One option of [ChoiceSegments]: its text, whether it is the chosen one, its test tag and what choosing it does. */
private class Choice(val label: String, val selected: Boolean, val tag: String, val onClick: () -> Unit)

/**
 * Segmented buttons, one beside the other. With big letters a radio button under the other, each with its whole line:
 * three segments on a phone broke "Closed" and "Completed" in the middle (UX review 13-dic-2026).
 */
@Composable
private fun ChoiceSegments(choices: List<Choice>, enabled: Boolean, modifier: Modifier) {
    if (bigLetters()) {
        Column(modifier) {
            choices.forEach { choice ->
                MtsRadioRow(
                    selected = choice.selected,
                    onClick = choice.onClick,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth().testTag(choice.tag),
                ) { Text(choice.label) }
            }
        }
        return
    }
    // Every label is as tall as the tallest one, so all the segments are as tall, with the short labels centered.
    var labelHeight by remember { mutableIntStateOf(0) }
    SingleChoiceSegmentedButtonRow(modifier) {
        choices.forEachIndexed { index, choice ->
            SegmentedButton(
                selected = choice.selected,
                enabled = enabled,
                onClick = choice.onClick,
                shape = SegmentedButtonDefaults.itemShape(index, choices.size),
                icon = {},
                label = { SegmentLabel(choice.label, labelHeight) { labelHeight = maxOf(labelHeight, it) } },
                modifier = Modifier.testTag(choice.tag),
            )
        }
    }
}

/**
 * A segment label that fits: one line when it can, more centered lines when the text is long or the font is big.
 * It is at least [minHeight] pixels tall, centered, and reports its own text height to [onHeight], so the labels of a
 * group match.
 */
@Composable
private fun SegmentLabel(text: String, minHeight: Int, onHeight: (Int) -> Unit) {
    val density = LocalDensity.current
    Box(Modifier.heightIn(min = with(density) { minHeight.toDp() }), contentAlignment = Alignment.Center) {
        Text(
            text,
            maxLines = SEGMENT_MAX_LINES,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelLarge,
            onTextLayout = { onHeight(it.size.height) },
        )
    }
}

private const val SEGMENT_MAX_LINES = 3

/**
 * A centered label above its options, with an info icon that explains what the options do (Ernesto, 14-dic-2026:
 * explanatory texts go in tooltips). The titles of [info] go in bold.
 */
@Composable
private fun LabeledModes(label: String, info: String, modifier: Modifier = Modifier, options: @Composable () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextWithInfo(label, boldHelpTitles(info), style = MaterialTheme.typography.titleSmall)
        options()
    }
}

/** The three modes as radio buttons, one per line. The block is centered and its lines read from the left. */
@Composable
private fun ModeRadios(
    tag: String,
    selected: ControlMode,
    enabled: Boolean,
    onSelect: (ControlMode) -> Unit,
) {
    Column(Modifier.selectableGroup()) {
        ControlMode.entries.forEach { mode ->
            val label = when (mode) {
                ControlMode.AUTO -> Res.string.round_control_auto
                ControlMode.OPEN -> Res.string.round_control_open
                ControlMode.CLOSED -> Res.string.round_control_closed
            }
            MtsRadioRow(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                modifier = Modifier.testTag("${tag}_${mode.name.lowercase()}"),
                enabled = enabled,
                contentPadding = PaddingValues(end = 12.dp),
                controlPadding = 8.dp,
            ) {
                Text(stringResource(label), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/**
 * A white card with a centred title. [info] explains the card in the tooltip of an info icon right after the title
 * (Ernesto, 14-dic-2026: explanatory texts go in tooltips). Its titles go in bold.
 */
@Composable
internal fun RoundControlSection(title: String, info: String?, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    SectionCard(
        modifier = modifier,
        title = title,
        titleStyle = MaterialTheme.typography.titleLarge.holdingTitle(),
        centerTitle = true,
        verticalSpacing = 12.dp,
        titleAction = info?.let { { InfoTip(boldHelpTitles(it)) } },
        content = content,
    )
}

/** The open tables of the rounds that are over, with the button that opens their review. About the whole tournament. */
@Composable
internal fun FinishedRoundsNotice(openTables: List<TableKey>, enabled: Boolean, onReview: () -> Unit) {
    MtsNotice(
        text = pluralStringResource(Res.plurals.round_control_finished_notice, openTables.size, openTables.size),
        tone = MtsNoticeTone.Error,
        modifier = Modifier.testTag("finished_rounds_open_tables"),
        action = {
            FocusedButton(enabled = enabled, onClick = onReview) {
                ButtonText(stringResource(Res.string.round_control_finished_review))
            }
        },
    )
}

/**
 * The results that the public cannot see from [fromRound] on, with the button of the prize giving. After the reveal it
 * offers to hide them again, for a reveal by mistake.
 */
@Composable
internal fun HiddenResultsNotice(fromRound: Int, revealed: Boolean, enabled: Boolean, onReveal: () -> Unit, onHideAgain: () -> Unit) {
    // Amber with a warning icon: the public does not see what the admins see (Ernesto, 2026-11-27).
    MtsNotice(
        text = if (revealed) {
            stringResource(Res.string.results_revealed_notice)
        } else {
            stringResource(Res.string.results_hidden_notice, fromRound)
        },
        tone = MtsNoticeTone.Warning,
        modifier = Modifier.testTag("hidden_results_notice"),
        icon = Icons.Outlined.WarningAmber,
        action = {
            // On a phone the button text goes on two lines, so the text on the left keeps its room. A wide screen has room
            // for one line (Ernesto, 2026-11-27). With big letters the button goes under the text and has the whole width.
            val buttonModifier = if (LocalCompactLayout.current && !bigLetters()) Modifier.widthIn(max = HIDDEN_RESULTS_BUTTON_MAX_WIDTH) else Modifier
            if (revealed) {
                FocusedButton(enabled = enabled, onClick = onHideAgain, modifier = buttonModifier) {
                    ButtonText(stringResource(Res.string.hide_results_again), textAlign = TextAlign.Center)
                }
            } else {
                FocusedButton(enabled = enabled, onClick = onReveal, modifier = buttonModifier) {
                    ButtonText(stringResource(Res.string.reveal_results), textAlign = TextAlign.Center)
                }
            }
        },
    )
}

/** Narrow enough to break "Reveal results" and "Hide results again" into two lines. */
private val HIDDEN_RESULTS_BUTTON_MAX_WIDTH = 140.dp

@Composable
internal fun Notice(text: String, warning: Boolean) {
    MtsNotice(text, tone = if (warning) MtsNoticeTone.Error else MtsNoticeTone.Neutral)
}

@Composable
internal fun ConfirmDialog(
    name: String,
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    /**
     * The action waits for the server: a spinner in the confirm button, and the dialog stays open until it answers
     * (Ernesto, 15-dic-2026). [onConfirm] must ignore a press while busy.
     */
    busy: Boolean = false,
) {
    TrackedDialog(name) {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { if (!busy) onDismiss() },
            title = { ClosableDialogTitle(title, onClose = onDismiss, enabled = !busy) },
            text = { MtsDialogText(message) },
            confirmButton = {
                // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                MtsDialogButtons {
                    FocusedButton(onClick = onConfirm) { BusyButtonText(confirm, busy = busy) }
                }
            },
        )
    }
}

/** The info icons of the sections are smaller than the default, so they do not compete with the titles. */

/** Below this content width the two radio groups of the players card go one under the other. */
internal val RADIO_GROUPS_SIDE_BY_SIDE_MIN_WIDTH = 440.dp

/** The widest the content gets: the clock and the rules of the players fit side by side. */
internal val ROUND_CONTROL_MAX_WIDTH = 1120.dp

/**
 * The round in play that keeps [roundId] from starting, or null. A round starts only once the round before it is over
 * (the server refuses the Play otherwise), so the Start of every other round waits while one plays. The one exception is
 * the round right after it when every table of the round in play is completed: the server ends that round and starts the
 * next one, so its Start stays on. [allTables] null (not loaded yet) never blocks: the server still has the last word.
 */
internal fun startBlockedBy(roundId: Int, isStarted: Boolean, runningRound: Int?, allTables: List<TournamentTable>?): Int? {
    if (isStarted || runningRound == null || runningRound == roundId) return null
    if (runningRound == roundId - 1) {
        val tables = allTables?.filter { it.roundId == runningRound } ?: return null
        if (tables.isNotEmpty() && tables.all { it.isCompleted }) return null
    }
    return runningRound
}
