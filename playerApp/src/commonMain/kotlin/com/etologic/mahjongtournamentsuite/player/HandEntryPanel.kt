package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.HandPreview
import com.etologic.mahjongtournamentsuite.domain.model.HandProposal
import com.etologic.mahjongtournamentsuite.domain.model.canBeChickenHand
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BottomNotice
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.action_cancel
import mahjongtournamentsuite.playerapp.generated.resources.chicken_hand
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
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalty_saved
import mahjongtournamentsuite.playerapp.generated.resources.entry_review
import mahjongtournamentsuite.playerapp.generated.resources.entry_round_not_started
import mahjongtournamentsuite.playerapp.generated.resources.entry_saving_hand
import mahjongtournamentsuite.playerapp.generated.resources.entry_saving_penalty
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_first
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_not_assigned
import mahjongtournamentsuite.playerapp.generated.resources.entry_seats_open_soon
import mahjongtournamentsuite.playerapp.generated.resources.entry_self_draw
import mahjongtournamentsuite.playerapp.generated.resources.entry_time_over
import mahjongtournamentsuite.playerapp.generated.resources.entry_totals_only
import mahjongtournamentsuite.playerapp.generated.resources.entry_winner
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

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
