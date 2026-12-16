package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.HandPreview
import com.etologic.mahjongtournamentsuite.domain.model.HandProposal
import com.etologic.mahjongtournamentsuite.domain.model.PenaltyEntry
import com.etologic.mahjongtournamentsuite.domain.model.canBeChickenHand
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BottomNotice
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.FitNumber
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.SelfDrawIcon
import com.etologic.mahjongtournamentsuite.presentation.components.WindIcon
import com.etologic.mahjongtournamentsuite.presentation.components.chairOf
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableHeaderStyle
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.playerNumber
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusOnOpen
import com.etologic.mahjongtournamentsuite.presentation.components.signedColor
import com.etologic.mahjongtournamentsuite.presentation.components.signedText
import com.etologic.mahjongtournamentsuite.presentation.components.windOfChair
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.action_cancel
import mahjongtournamentsuite.playerapp.generated.resources.changed_already
import mahjongtournamentsuite.playerapp.generated.resources.changed_call_staff
import mahjongtournamentsuite.playerapp.generated.resources.changed_close
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_chicken
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_from
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_self
import mahjongtournamentsuite.playerapp.generated.resources.changed_last_hand_from
import mahjongtournamentsuite.playerapp.generated.resources.changed_last_hand_self
import mahjongtournamentsuite.playerapp.generated.resources.changed_not_saved
import mahjongtournamentsuite.playerapp.generated.resources.changed_saved_hands
import mahjongtournamentsuite.playerapp.generated.resources.changed_table_now
import mahjongtournamentsuite.playerapp.generated.resources.changed_title
import mahjongtournamentsuite.playerapp.generated.resources.changed_your_hand
import mahjongtournamentsuite.playerapp.generated.resources.chicken_hand
import mahjongtournamentsuite.playerapp.generated.resources.details_col_hand
import mahjongtournamentsuite.playerapp.generated.resources.entry_add_draw
import mahjongtournamentsuite.playerapp.generated.resources.entry_add_penalty
import mahjongtournamentsuite.playerapp.generated.resources.entry_add_win
import mahjongtournamentsuite.playerapp.generated.resources.entry_back
import mahjongtournamentsuite.playerapp.generated.resources.entry_check_hand
import mahjongtournamentsuite.playerapp.generated.resources.entry_check_penalty
import mahjongtournamentsuite.playerapp.generated.resources.entry_chicken_limit
import mahjongtournamentsuite.playerapp.generated.resources.entry_closed_by_organizer
import mahjongtournamentsuite.playerapp.generated.resources.entry_confirm_save
import mahjongtournamentsuite.playerapp.generated.resources.entry_edit
import mahjongtournamentsuite.playerapp.generated.resources.entry_extra_time
import mahjongtournamentsuite.playerapp.generated.resources.entry_hand_saved
import mahjongtournamentsuite.playerapp.generated.resources.entry_hand_score
import mahjongtournamentsuite.playerapp.generated.resources.entry_loser
import mahjongtournamentsuite.playerapp.generated.resources.entry_numpad_clear
import mahjongtournamentsuite.playerapp.generated.resources.entry_numpad_delete
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalized_player
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalized_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalty_saved
import mahjongtournamentsuite.playerapp.generated.resources.entry_points
import mahjongtournamentsuite.playerapp.generated.resources.entry_points_abbr
import mahjongtournamentsuite.playerapp.generated.resources.entry_review
import mahjongtournamentsuite.playerapp.generated.resources.entry_review_pays
import mahjongtournamentsuite.playerapp.generated.resources.entry_review_wins
import mahjongtournamentsuite.playerapp.generated.resources.entry_round_not_started
import mahjongtournamentsuite.playerapp.generated.resources.entry_saving_hand
import mahjongtournamentsuite.playerapp.generated.resources.entry_saving_penalty
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_first
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_not_assigned
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_open_soon
import mahjongtournamentsuite.playerapp.generated.resources.entry_self_draw
import mahjongtournamentsuite.playerapp.generated.resources.entry_share_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_shared_multiple
import mahjongtournamentsuite.playerapp.generated.resources.entry_time_over
import mahjongtournamentsuite.playerapp.generated.resources.entry_total
import mahjongtournamentsuite.playerapp.generated.resources.entry_totals_only
import mahjongtournamentsuite.playerapp.generated.resources.entry_updating_table
import mahjongtournamentsuite.playerapp.generated.resources.entry_winner
import mahjongtournamentsuite.playerapp.generated.resources.hand_draw
import mahjongtournamentsuite.playerapp.generated.resources.hand_penalty
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** A penalty that the player is writing. The amount is a positive number. The app shows the minus sign. */
private data class PenaltyDraft(val seat: Int? = null, val amount: String = "", val shared: Boolean = false) {
    fun toEntry() = PenaltyEntry(seat ?: -1, amount.toIntOrNull() ?: 0, shared)
}

/** The three things that a player can add to the table. */
private enum class EntryMode { WIN, DRAW, PENALTY }

/** The steps of a win: one small dialog each. The review comes after the score. */
private enum class WinStep { WINNER, LOSER, SCORE }

/**
 * The steps of a penalty, like the steps of a win: who is penalized, then the points and whether the others share them
 * (Ernesto, 2026-12-15). The check comes after the points.
 */
private enum class PenaltyStep { PLAYER, POINTS }

/**
 * Entry for the player who writes the scores down. It has three buttons: add a win, add a draw and add a penalty.
 * A win or a draw ends the hand in play. A penalty does not end it.
 * The player enters the data, reviews it with everyone at the table and then confirms.
 * Before the first hand, a player of the table sets the seats ([SeatsAssignment]). The hand buttons appear with the
 * Play of the Timer, the starting gong.
 */
@Composable
fun HandEntryPanel(
    tournamentId: String,
    roundId: Int,
    tableId: Int,
    view: PlayerTournamentView,
    table: PlayerTable,
    now: LocalDateTime,
    /** A player that the table screen chose as the winner. The win dialog opens with this player selected. */
    preselectWinner: Int? = null,
    onPreselectHandled: () -> Unit = {},
    onSaved: () -> Unit,
) {
    val presenter = koinInject<PlayerTablePresenter>()
    val scope = rememberCoroutineScope()
    val mine = view.mySlotId
    val seats = table.seatIds()
    // After a save, a large notice says it went well, also for the last hand, when the buttons go away.
    // It waits for the table to show the new data, so it never says "saved" before the screen has it.
    val savedKey = table.doneHands * 100 + table.penaltyCount
    var pendingNotice by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var savedNotice by remember { mutableStateOf<String?>(null) }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(savedKey, pendingNotice) {
        val (before, text) = pendingNotice ?: return@LaunchedEffect
        if (savedKey != before) {
            pendingNotice = null
            savedNotice = text
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }
    savedNotice?.let { text ->
        BottomNotice(text, Modifier.testTag(SAVED_NOTICE_TAG), icon = Icons.Default.CheckCircle, large = true)
        LaunchedEffect(text) {
            delay(SAVED_NOTICE_MILLIS)
            savedNotice = null
        }
    }
    // Only a player of the table can write for it. A table takes hands only while it is ongoing.
    if (mine == null || mine !in table.table.playerIds) return
    if (table.isComplete) {
        // The app closes a table with hands left when its time is over. The player learns why the buttons are gone.
        val closedByTime = table.doneHands < table.hands.size && view.matchPhaseOf(table.roundId, now, table.table.tableId) == MatchPhase.OVER
        if (closedByTime) Text(stringResource(Res.string.entry_time_over), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val seatsAssigned = seats.none { it == null }
    val seatIds = seats.filterNotNull()

    var conflict by remember { mutableStateOf<UiText?>(null) }
    var winner by remember { mutableStateOf<Int?>(null) }
    var loser by remember { mutableStateOf<Int?>(null) }
    var selfDraw by remember { mutableStateOf(false) }
    val penaltyDrafts = remember { mutableStateListOf<PenaltyDraft>() }
    var penaltyReview by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf("") }
    var chicken by remember { mutableStateOf(false) }
    // When the time is over, the players can record the hand in play. That hand is the last hand of the table.
    val phase = view.matchPhaseOf(table.roundId, now, table.table.tableId)
    val extraTime = phase == MatchPhase.EXTRA_TIME
    var preview by remember { mutableStateOf<HandPreview?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<UiText?>(null) }
    var modeName by rememberSaveable { mutableStateOf("") }
    var winStep by remember { mutableStateOf(WinStep.WINNER) }
    var penaltyStep by remember { mutableStateOf(PenaltyStep.PLAYER) }
    val mode = EntryMode.entries.firstOrNull { it.name == modeName }
    val isDraw = mode == EntryMode.DRAW
    // What the table shows when the server accepted the data. The dialog stays open until the table shows something new.
    val progressKey = table.doneHands * 100 + table.penaltyCount
    var awaitingKey by remember { mutableStateOf<Int?>(null) }

    val parsed = score.trim().toIntOrNull()
    val chickenAllowed = canBeChickenHand(parsed)

    // More than 16 points is never a chicken hand: the box turns off and clears (Ernesto, 2026-12-01).
    fun updateScore(value: String) {
        score = value
        if (!canBeChickenHand(value.trim().toIntOrNull())) chicken = false
    }
    val chickenTooHigh = chicken && !chickenAllowed
    val penaltyEntries = penaltyDrafts.map { it.toEntry() }
    val valid = isDraw ||
        winner != null &&
        parsed != null &&
        parsed >= 8 &&
        (selfDraw || (loser != null && loser != winner)) &&
        (!chicken || (!selfDraw && !chickenTooHigh))
    fun proposal() = if (isDraw) {
        HandProposal(winnerSlotId = null, loserSlotId = null, score = 0, isLastHand = extraTime)
    } else {
        HandProposal(
            winnerSlotId = winner!!,
            loserSlotId = if (selfDraw) null else loser,
            score = parsed!!,
            isChickenHand = chicken,
            isLastHand = extraTime,
        )
    }

    fun finishEntry() {
        preview = null
        penaltyReview = false
        winner = null
        loser = null
        selfDraw = false
        penaltyDrafts.clear()
        score = ""
        chicken = false
        awaitingKey = null
        message = null
        modeName = ""
        winStep = WinStep.WINNER
        penaltyStep = PenaltyStep.PLAYER
    }

    // The table is not what the player saw, for example because a staff member saved a hand.
    // The entered data stays in the form, so it is not lost. The screen loads the server data and
    // the dialog shows both. The player closes it to go on, or calls a staff member first.
    fun tableChanged(text: UiText) {
        conflict = text
        preview = null
        penaltyReview = false
        onSaved()
    }

    conflict?.let { text ->
        TableChangedDialog(
            serverMessage = text.asString(),
            view = view,
            table = table,
            enteredHand = if (mode == EntryMode.PENALTY) {
                null
            } else if (isDraw) {
                EnteredHand(null, null, 0, false)
            } else if (winner != null && parsed != null) {
                EnteredHand(winner!!, if (selfDraw) null else loser, parsed, chicken)
            } else {
                null
            },
            onClose = { conflict = null },
        )
    }

    // The winds turn after every hand, so the wind follows the hand in play.
    val handInPlay = minOf(table.doneHands + 1, 16)
    val handSavedText = stringResource(Res.string.entry_hand_saved, handInPlay)
    val penaltySavedText = stringResource(Res.string.entry_penalty_saved)

    if (table.table.useTotalsOnly) {
        Text(stringResource(Res.string.entry_totals_only), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    // The players set the seats from a few minutes before the planned start until the first hand or penalty.
    val seatsEditable = table.doneHands == 0 && table.penaltyCount == 0 && view.tournament.seatingIsOpen(table.roundId, now)
    if (phase == MatchPhase.NOT_STARTED) {
        // A round that never got its gong and whose time is over was not played in time: nothing can change any more,
        // unless an organizer opened the seats by hand.
        if (!seatsEditable && view.tournament.unstartedRoundIsPast(table.roundId, now)) {
            RoundNotStartedNote(stringResource(Res.string.entry_time_over))
            return
        }
        val seatsSoon = !seatsEditable && !seatsAssigned && view.tournament.seatingState(table.roundId, now) == SeatingState.NOT_YET
        val note = if (seatsSoon) {
            stringResource(Res.string.entry_round_not_started) + "\n" + stringResource(Res.string.entry_seats_open_soon)
        } else {
            stringResource(Res.string.entry_round_not_started)
        }
        // No gap of the column between the note and the seats button: the button has room of its own around its text,
        // so the note has the same space above and below (Ernesto, 2026-11-25).
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            RoundNotStartedNote(note)
            if (seatsEditable) SeatsAssignment(tournamentId, view, table, onSaved)
        }
        return
    }
    if (phase == MatchPhase.OVER || phase == MatchPhase.CLOSED) {
        Text(
            stringResource(if (phase == MatchPhase.CLOSED) Res.string.entry_closed_by_organizer else Res.string.entry_time_over),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (phase == MatchPhase.CLOSED && seatsEditable) SeatsAssignment(tournamentId, view, table, onSaved)
        return
    }
    if (!seatsAssigned) {
        if (seatsEditable) {
            Text(stringResource(Res.string.entry_seats_first), color = MaterialTheme.colorScheme.onSurfaceVariant)
            SeatsAssignment(tournamentId, view, table, onSaved)
        } else {
            // Hands need the winds, so the table takes hands only once the four seats are set. The player learns why.
            Text(stringResource(Res.string.entry_seats_not_assigned), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    if (seatsEditable) SeatsAssignment(tournamentId, view, table, onSaved)
    if (extraTime) {
        Text(
            stringResource(Res.string.entry_extra_time),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // The win is the main action: alone on the first row, across the whole width and tall. The draw and the penalty
    // share the row under it. Every button is at least 56 dp high and its text never gets small (UX review for older
    // players, 5-dic-2026; before, three narrow buttons in one row with their text at 9 to 11 sp).
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Button(
            onClick = { modeName = EntryMode.WIN.name },
            modifier = Modifier.fillMaxWidth().heightIn(min = ChoiceMinHeight),
        ) { ButtonText(stringResource(Res.string.entry_add_win), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium.inTextFont()) }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            OutlinedButton(
                onClick = { modeName = EntryMode.DRAW.name },
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = ChoiceMinHeight),
                contentPadding = PaddingValues(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm),
            ) { ButtonText(stringResource(Res.string.entry_add_draw), textAlign = TextAlign.Center) }
            OutlinedButton(
                onClick = {
                    if (penaltyDrafts.isEmpty()) penaltyDrafts.add(PenaltyDraft())
                    modeName = EntryMode.PENALTY.name
                },
                modifier = Modifier.weight(1f).fillMaxHeight().heightIn(min = ChoiceMinHeight),
                contentPadding = PaddingValues(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm),
            ) { ButtonText(stringResource(Res.string.entry_add_penalty), textAlign = TextAlign.Center) }
        }
    }
    // The new totals arrive after a short time. The dialog shows progress until the table has the new data.
    LaunchedEffect(progressKey, awaitingKey) {
        val before = awaitingKey ?: return@LaunchedEffect
        if (progressKey != before) finishEntry()
    }
    LaunchedEffect(awaitingKey) {
        if (awaitingKey == null) return@LaunchedEffect
        delay(15_000)
        finishEntry()
        onSaved()
    }
    LaunchedEffect(preselectWinner) {
        val slot = preselectWinner ?: return@LaunchedEffect
        if (slot in seatIds && preview == null && awaitingKey == null) {
            winner = slot
            if (loser == slot) loser = null
            modeName = EntryMode.WIN.name
            // The tap on the seat already says who won.
            winStep = WinStep.LOSER
        }
        onPreselectHandled()
    }

    val review = preview
    // The notice of a changed table goes first. The entry dialogs wait behind it with the data kept, so a tap on the
    // notice never lands on them, and they come back when the player closes it.
    val showEntry = conflict == null
    val saving = busy || awaitingKey != null

    // The server computes the result of the hand. The review shows it, and a change of "last hand" asks again,
    // because the last hand also gives the points of the table.
    fun requestPreview() {
        scope.launch {
            busy = true
            message = null
            when (val result = presenter.preview(tournamentId, roundId, tableId, proposal())) {
                is AppResult.Success -> preview = result.value
                is AppResult.Failure ->
                    if (result.error is AppError.Conflict) {
                        tableChanged(result.error.toUiText())
                    } else {
                        message = result.error.toUiText()
                    }
            }
            busy = false
        }
    }

    val entryTitle: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            Text(stringResource(if (isDraw) Res.string.entry_add_draw else Res.string.entry_add_win), Modifier.weight(1f, fill = false), textAlign = TextAlign.Center)
            HandNumberLabel(handInPlay)
        }
    }
    val cancelButton: @Composable () -> Unit = {
        TextButton(onClick = { finishEntry() }) { ButtonText(stringResource(Res.string.action_cancel)) }
    }
    fun backButton(to: WinStep): @Composable () -> Unit = {
        OutlinedButton(onClick = { winStep = to }) { ButtonText(stringResource(Res.string.entry_back)) }
    }
    // A draw has nothing to ask: "Add draw" opens the check of the hand at once (Ernesto, 2026-11-25). An error of the
    // preview shows alone, and closing it ends the entry.
    val drawPending = showEntry && mode == EntryMode.DRAW && review == null
    LaunchedEffect(drawPending) {
        if (drawPending && !busy) requestPreview()
    }
    if (drawPending) {
        message?.let { AppErrorDialog(it, onDismiss = { finishEntry() }) }
    }
    // A win is asked in small steps: who won, who discarded, and the score. A tap on a player goes to the next step.
    if (showEntry && mode == EntryMode.WIN && review == null) {
        TrackedDialog(
            when (winStep) {
                WinStep.WINNER -> "EntryWinWinner"
                WinStep.LOSER -> "EntryWinLoser"
                WinStep.SCORE -> "EntryWinScore"
            },
        ) {
            AlertDialog(
                onDismissRequest = { finishEntry() },
                title = entryTitle,
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        when (winStep) {
                            WinStep.WINNER -> {
                                StepQuestion(stringResource(Res.string.entry_winner))
                                PlayerChoices(byWind(seats, handInPlay), winner, view, seats = seats, handNumber = handInPlay) { slot ->
                                    winner = slot
                                    if (loser == slot) loser = null
                                    winStep = WinStep.LOSER
                                }
                            }
                            WinStep.LOSER -> {
                                WinSoFar(view, winner)
                                StepQuestion(stringResource(Res.string.entry_loser))
                                SelfDrawButton(stringResource(Res.string.entry_self_draw)) {
                                    selfDraw = true
                                    loser = null
                                    chicken = false
                                    winStep = WinStep.SCORE
                                }
                                PlayerChoices(
                                    byWind(seats, handInPlay).filter { it != winner },
                                    if (selfDraw) null else loser,
                                    view,
                                    seats = seats,
                                    handNumber = handInPlay,
                                ) {
                                    selfDraw = false
                                    loser = it
                                    winStep = WinStep.SCORE
                                }
                            }
                            WinStep.SCORE -> {
                                WinSoFar(view, winner, loser = if (selfDraw) null else loser, selfDraw = selfDraw)
                                // On a phone or a tablet app the numpad below types the score, so the system keyboard never
                                // opens: the field cannot take the focus.
                                val numpad = LocalNumpadEntry.current
                                // Elsewhere the field takes the focus as the step opens, so the keyboard is up at once
                                // (Ernesto, 2026-12-15).
                                val scoreFocus = rememberOpenFocus(enabled = !numpad)
                                // The title above the field, never inside its border, and the score big (UX review for older
                                // players, 5-dic-2026).
                                FieldTitlesAbove {
                                    MtsOutlinedTextField(
                                        value = score,
                                        onValueChange = { updateScore(it.filter(Char::isDigit)) },
                                        title = stringResource(Res.string.entry_hand_score),
                                        singleLine = true,
                                        readOnly = numpad,
                                        isError = chickenTooHigh,
                                        supportingText = if (chickenTooHigh) {
                                            { Text(stringResource(Res.string.entry_chicken_limit)) }
                                        } else {
                                            null
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        // A short field in the middle: a score has a few digits (Ernesto, 2026-11-25).
                                        textStyle = MaterialTheme.typography.headlineSmall.inTextFont().copy(textAlign = TextAlign.Center).emphasized().holdingTitle(),
                                        modifier = Modifier.width(ScoreFieldWidth).align(Alignment.CenterHorizontally),
                                        fieldModifier = if (numpad) Modifier.focusProperties { canFocus = false } else Modifier.focusRequester(scoreFocus),
                                    )
                                }
                                // A self-drawn hand is never a chicken hand.
                                // The box at the end of the line, where the thumb reaches it on a phone (Ernesto, 2026-11-25).
                                // In the middle, under the score (Ernesto, 2026-11-25).
                                if (!selfDraw) {
                                    // The whole row is a big target (UX review for older players, 5-dic-2026). No text of the
                                    // limit: the box turns off by itself (Ernesto, 2026-12-06).
                                    CheckRow(
                                        stringResource(Res.string.chicken_hand),
                                        chicken,
                                        icon = { ChickenIcon(24.dp) },
                                        boxLast = true,
                                        modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = ChoiceMinHeight),
                                        fillWidth = false,
                                        // More than 16 points is never a chicken hand (Ernesto, 2026-12-01).
                                        enabled = chickenAllowed,
                                    ) { chicken = it && chickenAllowed }
                                }
                                if (numpad) ScoreNumpad(score) { updateScore(it) }
                            }
                        }
                        message?.let { AppErrorDialog(it, onDismiss = { message = null }) }
                        MtsDialogScrollButtons {
                            if (winStep == WinStep.SCORE) {
                                Button(enabled = valid && !busy, onClick = { requestPreview() }) { ButtonText(stringResource(Res.string.entry_review)) }
                            }
                            when (winStep) {
                                WinStep.WINNER -> cancelButton()
                                // Back goes one step back, and Cancel below it ends the whole entry (Ernesto, 2026-11-25).
                                WinStep.LOSER -> {
                                    backButton(WinStep.WINNER)()
                                    cancelButton()
                                }
                                WinStep.SCORE -> {
                                    backButton(WinStep.LOSER)()
                                    cancelButton()
                                }
                            }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }
    if (showEntry && (mode == EntryMode.WIN || mode == EntryMode.DRAW) && review != null) {
        TrackedDialog("EntryCheckHand") {
            AlertDialog(
                onDismissRequest = {
                    if (!saving) {
                        // A draw has no step before the check, so going back ends the entry.
                        if (isDraw) {
                            finishEntry()
                        } else {
                            preview = null
                            message = null
                        }
                    }
                },
                // Wider than a usual dialog on a phone, so the summary and the table of the hand have room.
                modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 560.dp),
                properties = DialogProperties(usePlatformDefaultWidth = false),
                title = {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                        Text(stringResource(Res.string.entry_check_hand), Modifier.weight(1f, fill = false), style = LocalTextStyle.current.holdingTitle(), textAlign = TextAlign.Center)
                        HandNumberLabel(review.handId)
                    }
                },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ReviewHand(review, view, isDraw, selfDraw, winner, loser, parsed ?: 0, chicken, extraTime)
                        if (saving) SavingRow(waitingForTable = awaitingKey != null, text = stringResource(Res.string.entry_saving_hand))
                        message?.let { AppErrorDialog(it, onDismiss = { message = null }) }
                        MtsDialogScrollButtons {
                            Button(
                                enabled = !saving,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        message = null
                                        when (val result = presenter.record(tournamentId, roundId, tableId, proposal(), review.tableVersion)) {
                                            is AppResult.Success -> {
                                                pendingNotice = progressKey to handSavedText
                                                awaitingKey = progressKey
                                                onSaved()
                                            }
                                            is AppResult.Failure ->
                                                if (result.error is AppError.Conflict) {
                                                    tableChanged(result.error.toUiText())
                                                } else {
                                                    message = result.error.toUiText()
                                                    preview = null
                                                }
                                        }
                                        busy = false
                                    }
                                },
                            ) { ButtonText(stringResource(Res.string.entry_confirm_save)) }
                            // Edit goes back to the score of a win. A draw has nothing to edit. Cancel ends the entry.
                            if (!isDraw) {
                                // Edit is a secondary step back, outlined like Back (Ernesto, 2026-12-01).
                                OutlinedButton(enabled = !saving, onClick = {
                                    preview = null
                                    message = null
                                }) { ButtonText(stringResource(Res.string.entry_edit)) }
                            }
                            TextButton(enabled = !saving, onClick = { finishEntry() }) { ButtonText(stringResource(Res.string.action_cancel)) }
                        }
                    }
                },
                // Hand 16 and a hand in the extra time end the table on their own. No other hand is the last one.
                // The buttons centered, one under the other: Confirm, and below it Edit (Cancel for a draw) (Ernesto, 2026-11-25).
                confirmButton = ButtonsInContent,
            )
        }
    }
    if (showEntry && mode == EntryMode.PENALTY && !penaltyReview) {
        TrackedDialog(
            when (penaltyStep) {
                PenaltyStep.PLAYER -> "EntryAddPenalty"
                PenaltyStep.POINTS -> "EntryPenaltyPoints"
            },
        ) {
            AlertDialog(
                onDismissRequest = { finishEntry() },
                title = { MtsDialogTitle(stringResource(Res.string.entry_add_penalty)) },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // One penalty per entry: for another one, the player adds it again (Ernesto, 2026-11-25).
                        penaltyDrafts.firstOrNull()?.let { draft ->
                            when (penaltyStep) {
                                // A tap on the player goes on to the points, with no OK button, as in a win.
                                PenaltyStep.PLAYER -> PenaltyPlayerStep(draft, seats, view) { seat ->
                                    penaltyDrafts[0] = draft.copy(seat = seat)
                                    penaltyStep = PenaltyStep.POINTS
                                }
                                PenaltyStep.POINTS -> PenaltyPointsStep(draft, seats, view) { penaltyDrafts[0] = it }
                            }
                        }
                        MtsDialogScrollButtons {
                            when (penaltyStep) {
                                PenaltyStep.PLAYER -> cancelButton()
                                // Back goes one step back, and Cancel below it ends the whole entry, as in a win.
                                PenaltyStep.POINTS -> {
                                    Button(
                                        enabled = penaltyEntries.isNotEmpty() && penaltyEntries.all { it.isValid },
                                        onClick = { penaltyReview = true },
                                    ) { ButtonText(stringResource(Res.string.entry_review)) }
                                    OutlinedButton(onClick = { penaltyStep = PenaltyStep.PLAYER }) { ButtonText(stringResource(Res.string.entry_back)) }
                                    cancelButton()
                                }
                            }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }
    if (showEntry && mode == EntryMode.PENALTY && penaltyReview) {
        TrackedDialog("EntryCheckPenalty") {
            AlertDialog(
                onDismissRequest = {
                    if (!saving) {
                        penaltyReview = false
                        message = null
                    }
                },
                title = { MtsDialogTitle(stringResource(Res.string.entry_check_penalty)) },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        ReviewPenalty(penaltyEntries, view, table, seats, handInPlay)
                        if (saving) SavingRow(waitingForTable = awaitingKey != null, text = stringResource(Res.string.entry_saving_penalty))
                        message?.let { AppErrorDialog(it, onDismiss = { message = null }) }
                        MtsDialogScrollButtons {
                            Button(
                                enabled = !saving,
                                onClick = {
                                    scope.launch {
                                        busy = true
                                        message = null
                                        when (val result = presenter.addPenalties(tournamentId, roundId, tableId, penaltyEntries, table.table.version)) {
                                            is AppResult.Success -> {
                                                pendingNotice = progressKey to penaltySavedText
                                                awaitingKey = progressKey
                                                onSaved()
                                            }
                                            is AppResult.Failure ->
                                                if (result.error is AppError.Conflict) {
                                                    tableChanged(result.error.toUiText())
                                                } else {
                                                    message = result.error.toUiText()
                                                }
                                        }
                                        busy = false
                                    }
                                },
                            ) { ButtonText(stringResource(Res.string.entry_confirm_save)) }
                            OutlinedButton(enabled = !saving, onClick = {
                                penaltyReview = false
                                message = null
                            }) { ButtonText(stringResource(Res.string.entry_edit)) }
                            TextButton(enabled = !saving, onClick = { finishEntry() }) { ButtonText(stringResource(Res.string.action_cancel)) }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }
}

/** The progress of a save. After the server accepted the data, the app waits for the new table data. */
@Composable
private fun SavingRow(waitingForTable: Boolean, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        Text(if (waitingForTable) stringResource(Res.string.entry_updating_table) else text)
    }
}

/** True where the score of a hand is typed on [ScoreNumpad]: the phone and tablet apps, not the web. */
val LocalNumpadEntry = staticCompositionLocalOf { false }

/** The longest score the numpad types. */
private const val NUMPAD_MAX_DIGITS = 4

/**
 * A numpad for the score of a hand: 1 to 9, then clear, 0 and delete. The keys answer at once, with no debounce,
 * so fast typing keeps every digit.
 */
@Composable
private fun ScoreNumpad(value: String, maxDigits: Int = NUMPAD_MAX_DIGITS, onChange: (String) -> Unit) {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", NUMPAD_CLEAR, "0", NUMPAD_DELETE)
    Column(Modifier.fillMaxWidth().testTag(SCORE_NUMPAD_TAG), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        keys.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    val isDigit = key.first().isDigit()
                    MtsCard(
                        onClick = {
                            onChange(
                                when (key) {
                                    NUMPAD_CLEAR -> ""
                                    NUMPAD_DELETE -> value.dropLast(1)
                                    // No leading zero, and no more digits than a score has.
                                    else -> if (value.length >= maxDigits || (value.isEmpty() && key == "0")) value else value + key
                                },
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        style = MtsCardStyle.Outlined,
                        containerColor = if (isDigit) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            when (key) {
                                NUMPAD_DELETE -> Icon(
                                    Icons.AutoMirrored.Filled.Backspace,
                                    contentDescription = stringResource(Res.string.entry_numpad_delete),
                                    Modifier.size(24.dp),
                                )
                                NUMPAD_CLEAR -> Text(stringResource(Res.string.entry_numpad_clear), style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
                                else -> Text(key, style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle())
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val NUMPAD_CLEAR = "C"
private const val NUMPAD_DELETE = "DEL"

/** The tag of the numpad of the score, for the tests. */
const val SCORE_NUMPAD_TAG = "score-numpad"

/** The number of the hand in the title of the dialogs, without the wind: "#5". */
@Composable
private fun HandNumberLabel(handId: Int) {
    // In the text font, like every number of the table and its dialogs (Ernesto, 2026-11-25).
    // The number never breaks: "#1 / 2" read as two numbers. The title beside it wraps instead.
    Text("#$handId", color = MaterialTheme.colorScheme.onSurfaceVariant, style = LocalTextStyle.current.inTextFont().holdingTitle(), softWrap = false, maxLines = 1)
}

/** The tag of each player to choose in the dialogs of a hand, for the tests. */
const val PLAYER_CHOICE_TAG = "player-choice"

/** The test tag of the notice that a hand or a penalty was saved. */
const val SAVED_NOTICE_TAG = "saved-notice"

/** How long the "saved" notice stays: long enough to read it calmly. */
private const val SAVED_NOTICE_MILLIS = 3_000L

/** The question of a step of a win. */
@Composable
private fun StepQuestion(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
}

/** What the steps before chose, in the boxes of the review of the hand: who wins, and on the score step who pays. */
@Composable
private fun WinSoFar(view: PlayerTournamentView, winner: Int?, loser: Int? = null, selfDraw: Boolean = false) {
    WinnerPayerBoxes(view, winner, loser, selfDraw, score = null)
}

/**
 * Self-draw, above the players who could have discarded, in the same card as a player: the mushroom cloud and the word
 * take the place of the wind, the flag and the name (Ernesto, 2026-11-25).
 */
@Composable
private fun SelfDrawButton(label: String, onClick: () -> Unit) {
    ChoiceButton(label, color = MtsTheme.colors.selfPick, icon = { SelfDrawIcon(28.dp) }, onClick = onClick)
}

/** The wind of [slot] in hand [handNumber]. [seats] are the slots in the order east, south, west, north of hand 1. */
private fun currentWindOf(seats: List<Int?>, slot: Int, handNumber: Int): SeatWind? {
    val index = seats.indexOf(slot).takeIf { it >= 0 } ?: return null
    return windOfChair(chairOf(index, handNumber), handNumber)
}

/** The players of the table in the order of their winds in hand [handNumber]: East first. */
private fun byWind(seats: List<Int?>, handNumber: Int): List<Int> = seats.filterNotNull().sortedBy { currentWindOf(seats, it, handNumber)?.ordinal ?: 0 }

/** The players to choose from, one per row: the common [PlayerChoiceButton] with the whole name. */
@Composable
private fun PlayerChoices(
    slots: List<Int>,
    selected: Int?,
    view: PlayerTournamentView,
    /** The seats of the table in the order east, south, west, north of hand 1. With them, each choice shows its wind. */
    seats: List<Int?>? = null,
    /** The hand in play, for the wind of each player now. */
    handNumber: Int = 1,
    onSelect: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        slots.forEach { slot ->
            PlayerChoiceButton(
                slot = slot,
                name = view.nameOf(slot),
                country = view.players[slot]?.country,
                selected = slot == selected,
                modifier = Modifier.testTag(PLAYER_CHOICE_TAG),
                wind = seats?.let { currentWindOf(it, slot, handNumber) },
            ) { onSelect(slot) }
        }
    }
}

/** The first step of a penalty: who is penalized. A tap on a player goes on to the points. */
@Composable
private fun PenaltyPlayerStep(
    draft: PenaltyDraft,
    seats: List<Int?>,
    view: PlayerTournamentView,
    onSeat: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        StepQuestion(stringResource(Res.string.entry_penalized_player))
        // One player per row, so the flag and the number leave the whole name visible.
        PlayerChoices(seats.filterNotNull(), draft.seat?.let { seats.getOrNull(it) }, view) { slot -> onSeat(seats.indexOf(slot)) }
    }
}

/**
 * The second step of a penalty: the red box of the penalized player, the points and whether the other three share them.
 * The amount is positive and the app shows the minus sign. A shared penalty gives a third of the amount to each of the
 * other players. On a phone or a tablet app the numpad types the points, as the score of a win; elsewhere the field
 * takes the focus as the step opens (Ernesto, 2026-12-15).
 */
@Composable
private fun PenaltyPointsStep(
    draft: PenaltyDraft,
    seats: List<Int?>,
    view: PlayerTournamentView,
    onChange: (PenaltyDraft) -> Unit,
) {
    val amount = draft.amount.toIntOrNull()
    val notSplittable = draft.shared && amount != null && amount % 3 != 0
    val numpad = LocalNumpadEntry.current
    val pointsFocus = rememberOpenFocus(enabled = !numpad)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        draft.seat?.let { seats.getOrNull(it) }?.let { slot ->
            ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_penalized_short)) {
                SmallFlagAndNumber(view.players[slot]?.country, slot, large = true)
                ReviewSideName(view.nameOf(slot))
            }
        }
        FieldTitlesAbove {
            MtsOutlinedTextField(
                value = draft.amount,
                onValueChange = { onChange(draft.copy(amount = it.filter(Char::isDigit).take(PENALTY_MAX_DIGITS))) },
                title = stringResource(Res.string.entry_points),
                // The minus goes with the number, in the middle of the field.
                visualTransformation = MinusPrefix,
                singleLine = true,
                readOnly = numpad,
                isError = notSplittable,
                // Only the error goes under the field, no explanation (Ernesto, 2026-11-25).
                supportingText = if (notSplittable) {
                    { Text(stringResource(Res.string.entry_shared_multiple)) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                // A short field in the middle, and the box on the right with its short label (Ernesto, 2026-11-25).
                textStyle = MaterialTheme.typography.headlineSmall.inTextFont().copy(textAlign = TextAlign.Center).emphasized().holdingTitle(),
                modifier = Modifier.width(ScoreFieldWidth).align(Alignment.CenterHorizontally),
                fieldModifier = if (numpad) Modifier.focusProperties { canFocus = false } else Modifier.focusRequester(pointsFocus),
            )
        }
        // The short line goes in the middle, under the field (Ernesto, 2026-11-25).
        CheckRow(
            stringResource(Res.string.entry_share_short),
            draft.shared,
            boxLast = true,
            modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = ChoiceMinHeight),
            fillWidth = false,
        ) { onChange(draft.copy(shared = it)) }
        if (numpad) ScoreNumpad(draft.amount, maxDigits = PENALTY_MAX_DIGITS) { onChange(draft.copy(amount = it)) }
    }
}

/** The longest penalty: three digits. */
private const val PENALTY_MAX_DIGITS = 3

/**
 * A focus requester that the field of the points of a step takes as the step opens, so the keyboard comes up at once.
 * Off where the numpad types the points: there the field never takes the focus.
 */
@Composable
private fun rememberOpenFocus(enabled: Boolean): FocusRequester {
    val requester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(enabled) {
        if (!enabled) return@LaunchedEffect
        requester.requestFocusOnOpen()
        keyboard?.show()
    }
    return requester
}

@Composable
private fun CheckRow(
    label: String,
    checked: Boolean,
    icon: (@Composable () -> Unit)? = null,
    boxLast: Boolean = false,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = true,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    MtsCheckboxRow(
        checked = checked,
        onCheckedChange = onChange,
        enabled = enabled,
        modifier = if (fillWidth) modifier.fillMaxWidth() else modifier,
        gap = MtsTheme.spacing.none,
        contentPadding = if (boxLast) PaddingValues(start = MtsTheme.spacing.md) else PaddingValues(),
        boxLast = boxLast,
        // No gray background on the line after a tap, only the box changes (Ernesto, 2026-11-25).
        indication = null,
    ) {
        // With the box at the end, the icon, the text and the box go together on the right (Ernesto, 2026-11-25).
        // Without the whole width the text still gives way, so a big text wraps it and never pushes the box out.
        Column(Modifier.weight(1f, fill = fillWidth), horizontalAlignment = if (boxLast) Alignment.End else Alignment.Start) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                if (boxLast) icon?.invoke()
                Text(label, Modifier.weight(1f, fill = false))
                if (!boxLast) icon?.invoke()
            }
        }
    }
}

/**
 * Who wins and who pays, side by side: a green box "Wins" on the left and a red box "Pays" on the right (or a
 * self-draw, with its mushroom cloud). With [score], the score goes in a circle between them, as in the review of a
 * hand; the steps of a win show the boxes without it (Ernesto, 2026-11-25). No step shows a box with nothing chosen.
 */
@Composable
private fun WinnerPayerBoxes(view: PlayerTournamentView, winner: Int?, loser: Int?, selfDraw: Boolean, score: Int?, chicken: Boolean = false) {
    val winnerSlot = winner ?: return
    val hasSecond = selfDraw || loser != null
    // The boxes keep room for the circle in their inner side.
    val circleRoom = if (score != null) CircleRoom else 0.dp
    // With a big text and no circle between them, the boxes go one under the other, so each name has the whole width.
    if (score == null && LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MtsTheme.colors.gain, word = stringResource(Res.string.entry_review_wins)) {
                SmallFlagAndNumber(view.players[winnerSlot]?.country, winnerSlot)
                ReviewSideName(view.nameOf(winnerSlot))
            }
            if (selfDraw) {
                ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_self_draw), icon = { SelfDrawIcon(28.dp) }) {}
            } else if (loser != null) {
                ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_review_pays)) {
                    SmallFlagAndNumber(view.players[loser]?.country, loser)
                    ReviewSideName(view.nameOf(loser))
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Row(Modifier.fillMaxWidth().fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            ReviewSideBox(
                Modifier.weight(1f).fillMaxHeight(),
                color = MtsTheme.colors.gain,
                word = stringResource(Res.string.entry_review_wins),
                endRoom = if (hasSecond) circleRoom else 0.dp,
            ) {
                SmallFlagAndNumber(view.players[winnerSlot]?.country, winnerSlot)
                ReviewSideName(view.nameOf(winnerSlot), small = score != null)
            }
            if (selfDraw) {
                ReviewSideBox(
                    Modifier.weight(1f).fillMaxHeight(),
                    // Red as the box of who pays: the other three pay (Ernesto, 2026-11-25).
                    color = MaterialTheme.colorScheme.error,
                    word = stringResource(Res.string.entry_self_draw),
                    startRoom = circleRoom,
                    icon = { SelfDrawIcon(28.dp) },
                ) {}
            } else if (loser != null) {
                ReviewSideBox(
                    Modifier.weight(1f).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.error,
                    word = stringResource(Res.string.entry_review_pays),
                    startRoom = circleRoom,
                ) {
                    SmallFlagAndNumber(view.players[loser]?.country, loser)
                    ReviewSideName(view.nameOf(loser), small = score != null)
                }
            }
        }
        if (score != null && hasSecond) {
            ScoreCircle("$score", Modifier.align(Alignment.Center))
            // A chicken hand adds a small circle with the chicken under the score (Ernesto, 2026-11-25).
            if (chicken) ChickenCircle(Modifier.align(Alignment.Center).offset(y = CircleSize / 2 + ChickenCircleSize / 2 - 6.dp))
        }
    }
}

/** A box of [WinnerPayerBoxes]: the word on top in the color of the side, then [content], centered. */
@Composable
private fun ReviewSideBox(
    modifier: Modifier,
    color: Color,
    word: String,
    startRoom: Dp = 0.dp,
    endRoom: Dp = 0.dp,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    MtsCard(modifier, style = MtsCardStyle.Flat, containerColor = color.copy(alpha = 0.12f), border = MtsCardDefaults.accentBorder(color.copy(alpha = 0.5f))) {
        // The same room on both sides, so the text is centered in its box; the circle of the points simply goes on
        // top (Ernesto, 2026-11-25).
        val side = 8.dp + maxOf(startRoom, endRoom) * 0.75f
        // The word at the top of every box, so the words of the two boxes line up; below it, the icon and the
        // content in the middle of the room that is left (Ernesto, 2026-11-25).
        Column(
            Modifier.fillMaxSize().padding(start = side, top = 12.dp, end = side, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        ) {
            Text(word, style = MaterialTheme.typography.labelLarge, color = color, textAlign = TextAlign.Center)
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs, Alignment.CenterVertically),
            ) {
                icon?.invoke()
                content()
            }
        }
    }
}

/** The name of a player in a box of [WinnerPayerBoxes]: the common [NameText], two lines and no word cut. */
@Composable
private fun ReviewSideName(name: String, small: Boolean = false) {
    NameText(
        name,
        style = (if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).inTextFont(),
        textAlign = TextAlign.Center,
    )
}

/**
 * The score of the hand in the check, on its own card under the boxes: the number big and the word "Points", and the
 * chicken (Ernesto, 2026-12-06: "give it the look of a card too").
 */
@Composable
private fun HandScoreLine(score: Int, chicken: Boolean) {
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Outlined) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
        ) {
            FitNumber("$score", style = MaterialTheme.typography.displaySmall.inTextFont().emphasized().holdingTitle())
            Text(stringResource(Res.string.entry_points), style = MaterialTheme.typography.titleMedium.inTextFont(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (chicken) ChickenIcon(28.dp)
        }
    }
}

/** The flag and the number of a player, small and not bold: they help but are not the message (Ernesto, 2026-11-25). */
@Composable
private fun SmallFlagAndNumber(country: String?, slot: Int, large: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
        // [large]: as big as on the tags of the players to choose, in the boxes as wide as the dialog (Ernesto, 2026-12-15).
        PlayerFlag(country, width = if (large) 22.dp else 16.dp)
        Text(
            playerNumber(slot),
            style = (if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium).inTextFont(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1,
        )
    }
}

/**
 * Shows the result clearly so that the player can show it to the table before saving.
 * The table points show only when the table ends with this hand.
 */
@Composable
private fun ReviewHand(
    preview: HandPreview,
    view: PlayerTournamentView,
    isDraw: Boolean,
    selfDraw: Boolean,
    winner: Int?,
    loser: Int?,
    score: Int,
    chicken: Boolean,
    lastHand: Boolean,
) {
    val showPoints = preview.handId >= 16 || lastHand
    if (isDraw) {
        MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Flat, containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                stringResource(Res.string.hand_draw),
                Modifier.fillMaxWidth().padding(16.dp),
                style = MaterialTheme.typography.headlineSmall.emphasized().holdingTitle(),
                textAlign = TextAlign.Center,
            )
        }
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            // The score on its own line under the boxes, big: a circle between them covered the names and was cut with a
            // big system text ("24" read "2") (UX review for older players, 5-dic-2026).
            WinnerPayerBoxes(view, winner, loser, selfDraw, score = null)
            HandScoreLine(score, chicken)
        }
    }
    ReviewScoreTable(
        view = view,
        seats = preview.seatSlotIds,
        handNumber = preview.handId,
        changeHeader = stringResource(Res.string.details_col_hand),
        changes = preview.handScores,
        totals = preview.tableScores,
        points = preview.tablePoints.takeIf { showPoints },
    )
}

/**
 * Every player of the table with what changes now ([changes], under [changeHeader]) and the total after it, and the
 * table points when the table ends. The players go from the best total to the worst. Used by the check
 * of a hand and of a penalty (Ernesto, 2026-11-25).
 */
@Composable
private fun ReviewScoreTable(
    view: PlayerTournamentView,
    seats: List<Int?>,
    handNumber: Int,
    changeHeader: String,
    changes: List<Int>,
    totals: List<String>,
    points: List<String>?,
) {
    // The number columns are as wide as their widest text, so the name keeps the rest of the row (Ernesto, 2026-11-25).
    // From the best total to the worst, like a ranking; players with the same total keep the order of their winds
    // (Ernesto, 2026-11-25).
    val order = seats.indices.filter { seats[it] != null }
        .sortedBy { index -> seats[index]?.let { currentWindOf(seats, it, handNumber)?.ordinal } ?: index }
        .sortedByDescending { index -> totals.getOrNull(index)?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY }
    val headerStyle = dataTableHeaderStyle(MaterialTheme.typography.labelMedium)
    val valueStyle = LocalTextStyle.current.emphasized()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    fun columnWidth(header: String, values: List<String>): Dp = with(density) {
        maxOf(measurer.measure(header, headerStyle).size.width, values.maxOfOrNull { measurer.measure(it, valueStyle).size.width } ?: 0).toDp()
    }
    val totalHeader = stringResource(Res.string.entry_total)
    val pointsHeader = stringResource(Res.string.entry_points)
    val changeWidth = columnWidth(changeHeader, changes.map(::signedText))
    val totalWidth = columnWidth(totalHeader, totals)
    val pointsWidth = columnWidth(pointsHeader, points.orEmpty())
    val columnGap = MtsTheme.spacing.md
    val numbersOnTop = bigLetters()
    Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
            Spacer(Modifier.weight(1f))
            HeaderText(changeHeader, Modifier.width(changeWidth))
            HeaderText(totalHeader, Modifier.width(totalWidth))
            if (points != null) HeaderText(pointsHeader, Modifier.width(pointsWidth))
        }
        order.forEach { index ->
            val slot = seats[index] ?: return@forEach
            val change = changes.getOrNull(index) ?: 0
            val numbers: @Composable () -> Unit = {
                FitNumber(
                    signedText(change),
                    Modifier.width(changeWidth),
                    textAlign = TextAlign.End,
                    emphasized = true,
                    color = signedColor(change),
                )
                FitNumber(totals.getOrNull(index).orEmpty(), Modifier.width(totalWidth), textAlign = TextAlign.End)
                if (points != null) {
                    FitNumber(
                        points.getOrNull(index).orEmpty(),
                        Modifier.width(pointsWidth),
                        textAlign = TextAlign.End,
                        emphasized = true,
                    )
                }
            }
            // Small and above the name, the wind, the flag and the number: they help to find the player but are not
            // the message (Ernesto, 2026-11-25).
            val windAndNumber: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    currentWindOf(seats, slot, handNumber)?.let { WindIcon(it, size = 16.dp) }
                    SmallFlagAndNumber(view.players[slot]?.country, slot)
                }
            }
            // A line between players, so each row reads as one (Ernesto, 2026-12-06).
            if (index != order.first()) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // The wind, the flag and the number above; under them the name, in two lines at most with "…" at the end,
            // and the numbers on its line, centered on it: never on a third line (Ernesto, 2026-12-06).
            Column(Modifier.fillMaxWidth()) {
                if (numbersOnTop) {
                    // With big letters the numbers go up, on the line of the wind and the number, and the name has the
                    // whole width: beside the numbers "MAXIMILIANO" broke in the middle (UX review 13-dic-2026).
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                        windAndNumber()
                        Spacer(Modifier.weight(1f))
                        numbers()
                    }
                    NameText(view.nameOf(slot), Modifier.fillMaxWidth())
                } else {
                    windAndNumber()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                        NameText(view.nameOf(slot), Modifier.weight(1f))
                        numbers()
                    }
                }
            }
        }
    }
}

/** What the penalties change for each seat (east, south, west, north of hand 1): minus the amount, and a third to the others when shared. */
internal fun penaltyChanges(penalties: List<PenaltyEntry>): List<Int> {
    val changes = MutableList(4) { 0 }
    penalties.forEach { penalty ->
        if (penalty.seatIndex !in 0..3) return@forEach
        changes[penalty.seatIndex] -= penalty.amount
        if (penalty.shared) (0..3).filter { it != penalty.seatIndex }.forEach { changes[it] += penalty.amount / 3 }
    }
    return changes
}

/**
 * The check of a penalty, like the check of a hand: a red box with the penalized player and the points, a green box
 * when the other three share them, and the table of every player with the penalty and the total after it.
 */
@Composable
private fun ReviewPenalty(penalties: List<PenaltyEntry>, view: PlayerTournamentView, table: PlayerTable, seats: List<Int?>, handNumber: Int) {
    val penalty = penalties.firstOrNull() ?: return
    val slot = seats.getOrNull(penalty.seatIndex) ?: return
    val changes = penaltyChanges(penalties)
    val t = table.table
    val scores = listOf(t.playerEastScore, t.playerSouthScore, t.playerWestScore, t.playerNorthScore).map { it.trim().toIntOrNull() ?: 0 }
    // One box as wide as the dialog: the whole name, and the points under it, whole. A shared penalty says so under the
    // points; the table below shows what each of the others gets (UX review for older players, 5-dic-2026).
    ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_penalized_short)) {
        SmallFlagAndNumber(view.players[slot]?.country, slot, large = true)
        ReviewSideName(view.nameOf(slot))
        FitNumber(
            "-${penalty.amount} ${stringResource(Res.string.entry_points_abbr)}",
            style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle(),
            color = MaterialTheme.colorScheme.error,
        )
        if (penalty.shared) {
            Text(stringResource(Res.string.entry_share_short), style = MaterialTheme.typography.labelLarge, color = MtsTheme.colors.gain, textAlign = TextAlign.Center)
        }
    }
    ReviewScoreTable(
        view = view,
        seats = seats,
        handNumber = handNumber,
        changeHeader = stringResource(Res.string.hand_penalty),
        changes = changes,
        totals = scores.zip(changes) { score, change -> signedText(score + change) },
        points = null,
    )
}

/** The size of [ScoreCircle], and the room each box leaves for it on its inner side. */
private val ScoreFieldWidth = 180.dp
private val CircleSize = 60.dp
private val CircleRoom = 22.dp

/** The chicken of a chicken hand in a small circle, under the circle of the points. */
@Composable
private fun ChickenCircle(modifier: Modifier) {
    val label = stringResource(Res.string.chicken_hand)
    Surface(
        modifier.size(ChickenCircleSize).semantics { contentDescription = label },
        shape = CircleShape,
        // A light warm background, so the chicken does not get lost on the grey of the screen (Ernesto, 2026-11-25).
        color = MtsTheme.colors.warning.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MtsTheme.colors.warning),
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) { ChickenIcon(20.dp) }
    }
}

private val ChickenCircleSize = 30.dp

/** The points in a circle between the two boxes, with the short word for points below them (Ernesto, 2026-11-25). */
@Composable
private fun ScoreCircle(score: String, modifier: Modifier) {
    Surface(
        modifier.size(CircleSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
    ) {
        // A little overlap of the two lines: "pts" sits close under the number (Ernesto, 2026-11-25).
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-3).dp, Alignment.CenterVertically)) {
            // The lines are trimmed to their letters, so "pts" sits right under the number (Ernesto, 2026-11-25).
            // The number shrinks to fit the circle whole, also with a big text (UX review for older players, 5-dic-2026).
            FitNumber(
                score,
                Modifier.padding(horizontal = MtsTheme.spacing.xs),
                style = MaterialTheme.typography.headlineSmall.inTextFont().tight().emphasized().holdingTitle(),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(Res.string.entry_points_abbr),
                style = MaterialTheme.typography.labelMedium.inTextFont().tight(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeaderText(text: String, modifier: Modifier) {
    Text(
        text,
        modifier,
        style = dataTableHeaderStyle(MaterialTheme.typography.labelMedium),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private data class EnteredHand(val winner: Int?, val loser: Int?, val score: Int, val chicken: Boolean)

/**
 * Tells the player that the table changed on the server. It shows the data of the server and the hand that
 * the player entered, so nothing is lost: the table as it is now in one card, and the hand not saved in another, as
 * the warning of the hands without Done in Admin (Ernesto, 2026-12-02: it was a block of text). The player can close
 * it and go on, or call a staff member.
 */
@Composable
private fun TableChangedDialog(
    serverMessage: String,
    view: PlayerTournamentView,
    table: PlayerTable,
    enteredHand: EnteredHand?,
    onClose: () -> Unit,
) {
    val t = table.table
    val points = t.seatPoints
    val rows = listOf(
        Triple(SeatWind.EAST, t.playerEastId, t.playerEastScore to points[0]),
        Triple(SeatWind.SOUTH, t.playerSouthId, t.playerSouthScore to points[1]),
        Triple(SeatWind.WEST, t.playerWestId, t.playerWestScore to points[2]),
        Triple(SeatWind.NORTH, t.playerNorthId, t.playerNorthScore to points[3]),
    )
    val lastHand = table.hands.filter { it.isDone }.maxByOrNull { it.handId }
    TrackedDialog("EntryTableChanged") {
        AlertDialog(
            onDismissRequest = onClose,
            title = { MtsDialogTitle(stringResource(Res.string.changed_title)) },
            text = {
                // With a large font the content scrolls, and the button goes at its end, inside the scroll.
                Column(
                    Modifier.fillMaxWidth().dialogVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
                ) {
                    Text(
                        serverMessage + "\n" + stringResource(Res.string.changed_not_saved),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    val largeText = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                    ChangedCard(stringResource(Res.string.changed_table_now)) {
                        rows.forEachIndexed { index, (wind, id, result) ->
                            // A line between players (Ernesto, 2026-12-06). The wind is its icon, at the size of the text;
                            // the name takes two lines at most and the numbers stay on its line, centered on it.
                            if (index > 0) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val numbers: @Composable () -> Unit = {
                                Text(result.first.ifBlank { "—" }, style = LocalTextStyle.current.emphasized(), softWrap = false)
                                Text(
                                    result.second.ifBlank { "—" } + " " + stringResource(Res.string.entry_points_abbr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    softWrap = false,
                                )
                            }
                            if (largeText) {
                                // With a big text the card is narrow: the wind and the numbers on one line, the name under
                                // them with the whole width.
                                Column(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                        WindIcon(wind, size = 20.dp)
                                        Spacer(Modifier.weight(1f))
                                        numbers()
                                    }
                                    NameText(view.nameOf(id.toIntOrNull()), emphasized = false)
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                    WindIcon(wind, size = 20.dp)
                                    NameText(view.nameOf(id.toIntOrNull()), Modifier.weight(1f), emphasized = false)
                                    numbers()
                                }
                            }
                        }
                        MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            stringResource(Res.string.changed_saved_hands, table.doneHands, table.hands.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        lastHand?.let { hand ->
                            val loser = hand.playerLooserId.toIntOrNull()
                            Text(
                                if (loser != null) {
                                    stringResource(Res.string.changed_last_hand_from, hand.handId, view.nameOf(hand.playerWinnerId.toIntOrNull()), hand.handScore, view.nameOf(loser))
                                } else {
                                    stringResource(Res.string.changed_last_hand_self, hand.handId, view.nameOf(hand.playerWinnerId.toIntOrNull()), hand.handScore)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (enteredHand != null) {
                        ChangedCard(stringResource(Res.string.changed_your_hand)) {
                            Text(
                                if (enteredHand.winner == null) {
                                    stringResource(Res.string.hand_draw)
                                } else {
                                    val won = if (enteredHand.loser != null) {
                                        stringResource(Res.string.changed_entered_from, view.nameOf(enteredHand.winner), enteredHand.score, view.nameOf(enteredHand.loser))
                                    } else {
                                        stringResource(Res.string.changed_entered_self, view.nameOf(enteredHand.winner), enteredHand.score)
                                    }
                                    if (enteredHand.chicken) stringResource(Res.string.changed_entered_chicken, won) else won
                                },
                                style = MaterialTheme.typography.bodyLarge.emphasized(),
                            )
                            Text(
                                stringResource(Res.string.changed_already),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        stringResource(Res.string.changed_call_staff),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    MtsDialogScrollButtons {
                        Button(onClick = onClose) { ButtonText(stringResource(Res.string.changed_close)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** A card of the dialog "The table changed": a bold title in the link color, centered, above its lines. */
@Composable
private fun ChangedCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Outlined) {
        Column(
            Modifier.padding(horizontal = MtsTheme.spacing.lg, vertical = MtsTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.emphasized(),
                color = MtsTheme.colors.link,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            content()
        }
    }
}

/** Before the gong, a centered warning chip says when the hand buttons appear (Ernesto, 2026-11-25). */
@Composable
private fun RoundNotStartedNote(text: String) {
    val warning = MtsTheme.colors.warning
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        MtsCard(
            style = MtsCardStyle.Flat,
            containerColor = warning.copy(alpha = 0.16f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = MtsCardDefaults.accentBorder(warning.copy(alpha = 0.6f)),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()), tint = warning)
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/** A style whose line is as tall as its letters, without the room above and below. */
private fun TextStyle.tight(): TextStyle = copy(
    lineHeight = fontSize,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

/** Shows a minus before a number that is typed, so a penalty reads as "-30" in the middle of its field. */
private val MinusPrefix = VisualTransformation { text ->
    if (text.isEmpty()) {
        TransformedText(text, OffsetMapping.Identity)
    } else {
        TransformedText(
            AnnotatedString("-") + text,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset + 1
                override fun transformedToOriginal(offset: Int) = (offset - 1).coerceIn(0, text.length)
            },
        )
    }
}
