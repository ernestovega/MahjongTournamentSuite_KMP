package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.RoundControl
import com.etologic.mahjongtournamentsuite.domain.model.RoundControlChange
import com.etologic.mahjongtournamentsuite.domain.model.TABLE_HAS_ALL_HANDS
import com.etologic.mahjongtournamentsuite.domain.model.TableKey
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRoundTablesAction
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.RowOrStack
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.boldHelpTitles
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.enter_remaining_time_in_minutes
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.remaining_time
import mahjongtournamentsuite.adminapp.generated.resources.reset_timer
import mahjongtournamentsuite.adminapp.generated.resources.results_hidden_notice
import mahjongtournamentsuite.adminapp.generated.resources.results_revealed_notice
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.round_control_auto
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock_elsewhere
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_closed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_complete_selected
import mahjongtournamentsuite.adminapp.generated.resources.round_control_completed_notice
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_badge
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_notice
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_review
import mahjongtournamentsuite.adminapp.generated.resources.round_control_hands
import mahjongtournamentsuite.adminapp.generated.resources.round_control_hands_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_manual_warning
import mahjongtournamentsuite.adminapp.generated.resources.round_control_no_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_not_started
import mahjongtournamentsuite.adminapp.generated.resources.round_control_open
import mahjongtournamentsuite.adminapp.generated.resources.round_control_over
import mahjongtournamentsuite.adminapp.generated.resources.round_control_paused
import mahjongtournamentsuite.adminapp.generated.resources.round_control_players
import mahjongtournamentsuite.adminapp.generated.resources.round_control_round_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_control_running
import mahjongtournamentsuite.adminapp.generated.resources.round_control_seats
import mahjongtournamentsuite.adminapp.generated.resources.round_control_seats_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_select_open_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_select_table
import mahjongtournamentsuite.adminapp.generated.resources.round_control_start_blocked
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_all_hands_done
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_completed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_hands
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_round
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_status
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_completed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_dialog_title
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_open
import mahjongtournamentsuite.adminapp.generated.resources.round_control_title
import mahjongtournamentsuite.adminapp.generated.resources.set_time
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_resume
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_late_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_offline
import mahjongtournamentsuite.adminapp.generated.resources.timer_pause
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/** How often the screen reads the clocks and the tables, to follow the other admins and the players. */
private const val ROUND_CONTROL_POLL_MS = 5_000L

/** From this width the clock and the rules of the players sit side by side. */
private val TWO_COLUMNS_MIN_WIDTH = 760.dp

private enum class RoundControlPrompt { SetTime, StartedAgo, ConfirmStop, ConfirmReveal, ConfirmHideAgain }

@Composable
internal fun RoundControlContent(
    controller: RoundTimerController,
    /** Every table of the tournament: the round strip shows the status of each round. */
    loadTables: suspend (mode: RefreshMode) -> AppResult<List<TournamentTable>>,
    onBack: () -> Unit,
    /** The prize giving: reveals the hidden results, or hides them again. */
    setResultsRevealed: suspend (revealed: Boolean) -> AppResult<Unit> = { AppResult.Success(Unit) },
    deviceNowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    /** Which parts the screen shows: the clock of the round, what the players and the tables can do, or both. */
    parts: RoundControlParts = RoundControlParts.ALL,
    /** The title of the top bar. Round control by default. */
    title: String? = null,
    /** The buttons of the top bar, such as "Open projection" of the Timer control. */
    actions: @Composable (() -> Unit)? = null,
    /** Cards over the clock, such as the notice of a Timer control without a projection open. */
    topContent: @Composable () -> Unit = {},
    /** The card beside the clock when the screen does not show the players: the Timer control puts its display there. */
    sideCard: (@Composable (Modifier) -> Unit)? = null,
    /**
     * Inside another screen, such as the tournament screen, with no top bar and no round strip: that screen picks the
     * round, [round].
     */
    embedded: Boolean = false,
    round: Int? = null,
    /** Inside another screen: the round that Review goes to is picked there. */
    onSelectRound: ((Int) -> Unit)? = null,
    /** A table opened or closed here, so the screen around reads its tables again. */
    onTablesChanged: () -> Unit = {},
    /**
     * Without the clock ([RoundControlParts.TABLES]): opens Timer control, the screen with the clock. A card
     * with the time and this button stands in place of the clock, so the clock has one home (UX review, 5-dic-2026).
     */
    onOpenClock: (() -> Unit)? = null,
    /** The text of the button of [onOpenClock], such as "Timer Control". */
    openClockLabel: String = "",
) {
    val scope = rememberCoroutineScope()
    val showClock = parts != RoundControlParts.TABLES
    val showTables = parts != RoundControlParts.CLOCK
    LaunchedEffect(round) { round?.let { controller.selectRound(it) } }
    val state by controller.state.collectAsState()
    var allTables by remember { mutableStateOf<List<TournamentTable>?>(null) }
    var error by remember { mutableStateOf<AppError?>(null) }
    var prompt by remember { mutableStateOf<RoundControlPrompt?>(null) }
    var busy by remember { mutableStateOf(false) }
    // A confirmation whose action waits for the server: it stays open with a spinner in its button (Ernesto, 15-dic-2026).
    var confirming by remember { mutableStateOf(false) }
    val telemetry = LocalTelemetry.current
    // The first open table of the finished rounds, to scroll to after Review.
    var scrollToTable by remember { mutableStateOf<TableKey?>(null) }
    // The tables of the selected round checked to complete at once. A new round starts with none.
    var selectedTables by remember(state.roundId) { mutableStateOf(emptySet<Int>()) }
    // Bumped after a table changes its completed mark, so the tables load again at once.
    var tablesRevision by remember { mutableStateOf(0) }
    // Inside another screen the tables of the round open in a dialog, so the control never scrolls inside the screen
    // (Ernesto, 2026-12-14: a scroll inside another one is an anti-pattern).
    var tablesDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(controller) {
        while (true) {
            controller.refresh()
            delay(ROUND_CONTROL_POLL_MS)
        }
    }
    LaunchedEffect(controller, state.roundId) { controller.refreshPreviousTables() }
    LaunchedEffect(state.tournament != null, tablesRevision) {
        if (state.tournament == null) return@LaunchedEffect
        var mode = if (tablesRevision > 0) RefreshMode.FORCE else RefreshMode.IF_CHANGED
        while (true) {
            (loadTables(mode) as? AppResult.Success)?.let { result -> allTables = result.value }
            mode = RefreshMode.IF_CHANGED
            delay(ROUND_CONTROL_POLL_MS)
        }
    }
    val now by produceState(deviceNowMs()) {
        while (true) {
            delay(500)
            value = deviceNowMs()
        }
    }

    fun change(change: RoundControlChange) {
        if (busy) return
        busy = true
        scope.launch {
            val result = controller.changeControl(change)
            busy = false
            if (result is AppResult.Failure) error = result.error
            if (change.reopenTables.isNotEmpty() || change.completeTables.isNotEmpty()) {
                tablesRevision += 1
                if (result is AppResult.Success) onTablesChanged()
            }
        }
    }

    fun reveal(revealed: Boolean) {
        if (busy) return
        busy = true
        confirming = true
        scope.launch {
            val result = setResultsRevealed(revealed)
            controller.refresh(reloadTournament = true)
            busy = false
            confirming = false
            prompt = null
            if (result is AppResult.Failure) error = result.error
        }
    }

    // Runs the action of a confirmation and closes it once the server answered.
    fun confirmAndClose(action: suspend () -> Unit) {
        if (confirming) return
        confirming = true
        scope.launch {
            action()
            confirming = false
            prompt = null
        }
    }

    // Busy until the tables load again, so the list never shows a closed table as open.
    fun closeTables(tables: List<TableKey>) {
        if (busy) return
        busy = true
        scope.launch {
            val result = controller.completeTables(tables)
            (loadTables(RefreshMode.FORCE) as? AppResult.Success)?.let { loaded -> allTables = loaded.value }
            busy = false
            if (result is AppResult.Failure) error = result.error else onTablesChanged()
            tablesRevision += 1
        }
    }

    val remaining = state.remainingSeconds(now)
    val finished = state.isStarted && remaining <= 0L
    // The round whose clock runs now, if any.
    val runningRound = state.clocks.runningRound(state.durationMinutes, state.serverNow(now))
    // Another round in play keeps the Start of this one off, as the server would refuse it.
    val startBlockedBy = startBlockedBy(state.roundId, state.isStarted, runningRound, allTables)
    // The tables that stayed open in the rounds that are over: a badge on their rounds and a button closes them.
    val finishedOpenTables = allTables?.let { tables ->
        val finished = finishedRounds(
            numRounds = state.numRounds,
            tables = tables,
            clocks = state.clocks,
            durationMinutes = state.durationMinutes,
            extraMs = state.extraMs,
            serverNowMs = state.serverNow(now),
            tournamentCompleted = state.tournamentCompleted,
        )
        openTablesOf(finished, tables)
    }.orEmpty()

    error?.let {
        // A table with every hand done always stays completed. The text says how to open it.
        if (it == AppError.Conflict(TABLE_HAS_ALL_HANDS)) {
            AppErrorDialog(stringResource(Res.string.round_control_table_all_hands_done), onDismiss = { error = null })
        } else {
            AppErrorDialog(it.toUiText(), onDismiss = { error = null })
        }
    }
    when (prompt) {
        RoundControlPrompt.SetTime -> MinutesDialog(
            name = "RoundControlSetTime",
            title = stringResource(Res.string.remaining_time),
            message = stringResource(Res.string.enter_remaining_time_in_minutes),
            initialMinutes = ((remaining + 59) / 60).coerceAtLeast(1),
            allowZero = false,
            onApply = { minutes ->
                prompt = null
                scope.launch { controller.setRemainingMinutes(minutes) }
            },
            onDismiss = { prompt = null },
        )
        RoundControlPrompt.StartedAgo -> MinutesDialog(
            name = "RoundControlStartedAgo",
            title = stringResource(Res.string.timer_started_ago_title),
            message = stringResource(Res.string.timer_started_ago_message),
            initialMinutes = 0,
            allowZero = true,
            onApply = { minutes ->
                prompt = null
                scope.launch { controller.startedMinutesAgo(minutes.toInt()) }
            },
            onDismiss = { prompt = null },
        )
        RoundControlPrompt.ConfirmStop -> ConfirmDialog(
            name = "RoundControlConfirmStop",
            title = stringResource(Res.string.timer_stop_confirm_title),
            message = stringResource(Res.string.timer_stop_confirm_message),
            confirm = stringResource(Res.string.timer_stop_confirm),
            busy = confirming,
            onConfirm = { confirmAndClose { controller.stop() } },
            onDismiss = { prompt = null },
        )
        RoundControlPrompt.ConfirmReveal -> ConfirmDialog(
            name = "RoundControlConfirmReveal",
            title = stringResource(Res.string.reveal_results_confirm_title),
            message = stringResource(Res.string.reveal_results_confirm_message),
            confirm = stringResource(Res.string.reveal_results),
            busy = confirming,
            onConfirm = { reveal(true) },
            onDismiss = { prompt = null },
        )
        RoundControlPrompt.ConfirmHideAgain -> ConfirmDialog(
            name = "RoundControlConfirmHideAgain",
            title = stringResource(Res.string.hide_results_again_confirm_title),
            message = stringResource(Res.string.hide_results_again_confirm_message),
            confirm = stringResource(Res.string.hide_results_again),
            busy = confirming,
            onConfirm = { reveal(false) },
            onDismiss = { prompt = null },
        )
        null -> Unit
    }
    // Review goes straight to the first round that still has open tables, and to its first open table (Ernesto, 2026-11-29).
    fun reviewOpenTables() {
        val first = firstOpenTable(finishedOpenTables) ?: return
        telemetry.event(TelemetryEvent.ROUND_CONTROL_TABLES, mapOf(TelemetryParam.ACTION to TelemetryRoundTablesAction.REVIEWED))
        controller.selectRound(first.roundId)
        onSelectRound?.invoke(first.roundId)
        scrollToTable = first
        if (embedded) tablesDialogOpen = true
    }
    PreviousRoundDialogs(state, controller)
    if (state.confirmReset) {
        ConfirmDialog(
            name = "RoundControlConfirmReset",
            title = stringResource(Res.string.timer_reset_confirm_title),
            message = stringResource(Res.string.timer_reset_confirm_message),
            confirm = stringResource(Res.string.timer_reset_confirm),
            busy = confirming,
            onConfirm = {
                if (!confirming) {
                    confirming = true
                    scope.launch {
                        controller.reset(force = true)
                        confirming = false
                    }
                }
            },
            onDismiss = { controller.dismissResetConfirmation() },
        )
    }

    val compact = LocalCompactLayout.current
    val loading = !state.independent && state.tournament == null
    // Timer control (Ernesto, 2026-11-30): the rounds are tabs joined to the top bar, like Ranking control, and the cards
    // go in one column: with so few, a grid does not pay.
    val clockColumn: @Composable () -> Unit = {
        Column(Modifier.fillMaxSize()) {
            RoundStrip(
                numRounds = state.numRounds,
                selected = state.roundId,
                runningRound = runningRound,
                allTables = allTables,
                openTablesByRound = emptyMap(),
                onSelect = controller::selectRound,
            )
            ScreenColumn(
                modifier = Modifier.weight(1f),
                maxWidth = 760.dp,
                contentPadding = PaddingValues(MtsTheme.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                scrollable = true,
            ) {
                if (state.tournamentCompleted) Notice(stringResource(Res.string.round_control_completed_notice), warning = false)
                if (state.control.isManual) Notice(stringResource(Res.string.round_control_manual_warning), warning = true)
                topContent()
                ClockCard(state, now, remaining, finished, startBlockedBy, Modifier.fillMaxWidth(), onPrompt = { prompt = it }, scope = scope, controller = controller)
                sideCard?.invoke(Modifier.fillMaxWidth())
            }
        }
    }
    val roundTables = allTables?.filter { it.roundId == state.roundId }?.sortedBy { it.tableId }
    val tablesList: @Composable () -> Unit = {
        TablesList(
            tables = roundTables,
            control = state.control,
            enabled = !busy,
            onChange = ::change,
            selected = selectedTables,
            onSelectedChange = { selectedTables = it },
            onSelectAll = {
                telemetry.event(TelemetryEvent.ROUND_CONTROL_TABLES, mapOf(TelemetryParam.ACTION to TelemetryRoundTablesAction.ALL_SELECTED))
            },
            onCompleteSelected = { ids -> closeTables(ids.map { TableKey(state.roundId, it) }) },
            scrollTo = scrollToTable?.takeIf { it.roundId == state.roundId }?.tableId,
            onScrolled = { scrollToTable = null },
        )
    }
    if (embedded && showTables && tablesDialogOpen) {
        TablesDialog(roundId = state.roundId, onDismiss = { tablesDialogOpen = false }, content = tablesList)
    }
    val roundBody: @Composable () -> Unit = {
        BoxWithConstraints(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
            val gutter = MtsTheme.layout.screenGutter
            // The notices line up with the cards.
            val side = ((maxWidth - ROUND_CONTROL_MAX_WIDTH) / 2).coerceAtLeast(0.dp) + gutter
            Column(if (embedded) Modifier.fillMaxWidth() else Modifier.fillMaxSize()) {
                // The rounds are tabs joined to the top bar, as in Timer control and Ranking control (Ernesto,
                // 2026-12-14: one way to choose the round in every control screen). They stay while the rest scrolls.
                if (!embedded) {
                    RoundStrip(
                        numRounds = state.numRounds,
                        selected = state.roundId,
                        runningRound = runningRound,
                        allTables = allTables,
                        openTablesByRound = if (showTables) finishedOpenTables.groupingBy { it.roundId }.eachCount() else emptyMap(),
                        onSelect = controller::selectRound,
                    )
                }
                // Under the rounds: it is about the whole tournament, not the selected round.
                if (showTables && finishedOpenTables.isNotEmpty()) {
                    Box(Modifier.padding(start = side, end = side, top = MtsTheme.spacing.md)) {
                        FinishedRoundsNotice(
                            openTables = finishedOpenTables,
                            enabled = !busy,
                            onReview = ::reviewOpenTables,
                        )
                    }
                }
                // The prize giving: about the whole tournament too.
                if (showTables) {
                    state.tournament?.hideResultsFromRound?.let { fromRound ->
                        Box(Modifier.padding(start = side, end = side, top = MtsTheme.spacing.md)) {
                            HiddenResultsNotice(
                                fromRound = fromRound,
                                revealed = state.tournament?.resultsRevealed == true,
                                enabled = !busy,
                                onReveal = { prompt = RoundControlPrompt.ConfirmReveal },
                                onHideAgain = { prompt = RoundControlPrompt.ConfirmHideAgain },
                            )
                        }
                    }
                }
                val controls: @Composable ColumnScope.() -> Unit = {
                    topContent()
                    if (state.tournamentCompleted) Notice(stringResource(Res.string.round_control_completed_notice), warning = false)
                    if (state.control.isManual) Notice(stringResource(Res.string.round_control_manual_warning), warning = true)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        val clock: @Composable (Modifier) -> Unit = { modifier ->
                            ClockCard(state, now, remaining, finished, startBlockedBy, modifier, onPrompt = { prompt = it }, scope = scope, controller = controller)
                        }
                        val rules: (@Composable (Modifier) -> Unit)? = if (showTables) {
                            { modifier ->
                                PlayersCard(
                                    state.control.hands,
                                    state.control.seats,
                                    enabled = !busy,
                                    // A wide window gives each card half the width, still room for both groups.
                                    groupsSideBySide = maxWidth >= RADIO_GROUPS_SIDE_BY_SIDE_MIN_WIDTH,
                                    modifier = modifier,
                                    onChange = ::change,
                                )
                            }
                        } else {
                            null
                        }
                        val clockLink: (@Composable (Modifier) -> Unit)? = onOpenClock?.takeIf { !showClock }?.let { open ->
                            { modifier ->
                                // Timer control also opens in a new tab of the browser (wheel or Ctrl+click).
                                ClockLinkCard(state, now, remaining, finished, startBlockedBy, openClockLabel, modifier.opensInNewTab(open.screenRoute)) {
                                    telemetry.event(TelemetryEvent.ROUND_CONTROL_TABLES, mapOf(TelemetryParam.ACTION to TelemetryRoundTablesAction.CLOCK_OPENED))
                                    open()
                                }
                            }
                        }
                        val cards = listOfNotNull(clock.takeIf { showClock } ?: clockLink, rules ?: sideCard)
                        if (cards.size == 2 && maxWidth >= TWO_COLUMNS_MIN_WIDTH) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.height(IntrinsicSize.Min)) {
                                cards.forEach { card -> card(Modifier.weight(1f).fillMaxHeight()) }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp)) {
                                cards.forEach { card -> card(Modifier.fillMaxWidth()) }
                            }
                        }
                    }
                    if (showTables) {
                        if (embedded) {
                            TablesLinkCard(tables = roundTables, onOpen = { tablesDialogOpen = true })
                        } else {
                            RoundControlSection(
                                title = stringResource(Res.string.round_control_tables),
                                info = stringResource(Res.string.round_control_tables_help),
                                modifier = Modifier.fillMaxWidth(),
                            ) { tablesList() }
                        }
                    }
                }
                if (embedded) {
                    // Inside another screen the control has no scroll of its own: it shows whole and the screen scrolls.
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                        Column(
                            Modifier.widthIn(max = ROUND_CONTROL_MAX_WIDTH).fillMaxWidth()
                                .padding(start = gutter, end = gutter, top = MtsTheme.spacing.md, bottom = MtsTheme.spacing.lg),
                            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
                            content = controls,
                        )
                    }
                } else {
                    ScreenColumn(
                        modifier = Modifier.weight(1f),
                        maxWidth = ROUND_CONTROL_MAX_WIDTH,
                        contentPadding = PaddingValues(start = gutter, end = gutter, top = MtsTheme.spacing.md, bottom = MtsTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
                        scrollable = true,
                        content = controls,
                    )
                }
            }
        }
    }
    val body = if (parts == RoundControlParts.CLOCK) clockColumn else roundBody
    if (embedded) {
        body()
        return
    }
    AppScaffold(
        title = title ?: stringResource(Res.string.round_control_title),
        subtitle = state.tournament?.name?.ifBlank { null },
        shortSubtitle = state.tournament?.shortName,
        isLoading = loading,
        contentLoading = loading,
        showProgress = !loading && busy,
        // Pulling the content down reads the round clocks and the tables again at once.
        pullToRefresh = if (state.independent) {
            null
        } else {
            rememberPullToRefresh {
                controller.refresh(reloadTournament = true)
                (loadTables(RefreshMode.FORCE) as? AppResult.Success)?.let { result -> allTables = result.value }
            }
        },
        onBack = onBack,
        actions = actions,
        content = body,
    )
}

/** The parts of [RoundControlContent]. */
internal enum class RoundControlParts {
    /** The clock, what the players can do and the tables: the Round control. */
    ALL,

    /** The clock only: the Timer control. */
    CLOCK,

    /** What the players can do and the tables, without the clock. */
    TABLES,
}

/**
 * The rounds as the tabs of the control screens ([ControlRoundTabs]): the play mark on the round whose clock runs, the
 * status of its tables and, on a finished round with open tables, a badge with their count.
 */
@Composable
internal fun RoundStrip(
    numRounds: Int,
    selected: Int,
    runningRound: Int?,
    allTables: List<TournamentTable>?,
    /** Open tables of each finished round. A round with any gets a badge with the count. */
    openTablesByRound: Map<Int, Int>,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    ControlRoundTabs(
        numRounds = numRounds.coerceAtLeast(1),
        selected = selected,
        onSelect = onSelect,
        modifier = modifier,
        leading = { round ->
            if (round == runningRound) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = stringResource(Res.string.round_control_round_in_play),
                    modifier = Modifier.size(18.dp.withTextScale()),
                )
            }
        },
        trailing = { round ->
            allTables?.let { tables -> StatusIconWithTooltip(roundCompletionStatus(tables.filter { it.roundId == round })) }
            openTablesByRound[round]?.takeIf { it > 0 }?.let { count ->
                val description = stringResource(Res.string.round_control_finished_badge, count)
                Badge(
                    modifier = Modifier.testTag("round_tab_${round}_open_tables").semantics { contentDescription = description },
                ) { Text(count.toString()) }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
/**
 * The time of the round and a button to the screen with the clock, in place of the clock: Start, Pause and Stop live
 * in one place, Timer control (UX review, 5-dic-2026).
 */
@Composable
private fun ClockLinkCard(
    state: RoundTimerState,
    now: Long,
    remaining: Long,
    finished: Boolean,
    /** The round in play that keeps this one from starting, or null. */
    startBlockedBy: Int?,
    buttonLabel: String,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    RoundControlSection(
        title = stringResource(Res.string.round_control_clock),
        info = stringResource(Res.string.round_control_clock_elsewhere, buttonLabel),
        modifier = modifier,
    ) {
        ClockTimeRow(state, remaining, finished)
        if (!state.isStarted && startBlockedBy != null) {
            Text(
                stringResource(Res.string.round_control_start_blocked, startBlockedBy),
                Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        state.latePlannedStart(now)?.let { LateStartNotice(it) }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FocusedButton(onClick = onOpen, buttonModifier = Modifier.testTag("round_control_open_clock")) { ButtonText(buttonLabel) }
        }
    }
}

/**
 * The round should have started: a warning card, not a plain red text (Ernesto, 2026-12-14). It is a warning, not an
 * error: nothing failed, the organizer has to press Start.
 */
@Composable
private fun LateStartNotice(plannedStart: String) {
    MtsNotice(
        text = stringResource(Res.string.timer_late_start, plannedStart),
        tone = MtsNoticeTone.Warning,
        icon = Icons.Outlined.WarningAmber,
        modifier = Modifier.testTag("round_control_late_start"),
    )
}

/** The time left and the state of the round, centered, in red once the time is over, like the Timer. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClockTimeRow(state: RoundTimerState, remaining: Long, finished: Boolean) {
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
private fun ClockCard(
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
private fun PlayersCard(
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

/**
 * The tables of the round inside another screen: how many are completed and a button that opens them in a dialog
 * ([TablesDialog]), so the control never scrolls inside the screen (Ernesto, 2026-12-14).
 */
@Composable
private fun TablesLinkCard(tables: List<TournamentTable>?, onOpen: () -> Unit) {
    RoundControlSection(
        title = stringResource(Res.string.round_control_tables),
        info = stringResource(Res.string.round_control_tables_help),
        modifier = Modifier.fillMaxWidth(),
    ) {
        when {
            tables == null -> AppLoadingCompact()
            tables.isEmpty() -> Text(stringResource(Res.string.round_control_no_tables), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            else -> Text(
                stringResource(Res.string.round_control_tables_completed, tables.count { it.isCompleted }, tables.size),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FocusedButton(onClick = onOpen, enabled = !tables.isNullOrEmpty(), buttonModifier = Modifier.testTag("round_control_open_tables")) {
                ButtonText(stringResource(Res.string.round_control_tables_open))
            }
        }
    }
}

/** The tables of the round, from [TablesLinkCard]. The list scrolls in the dialog, with its help in the title. */
@Composable
private fun TablesDialog(roundId: Int, onDismiss: () -> Unit, content: @Composable () -> Unit) = TrackedDialog("RoundControlTables") {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            ClosableDialogTitle(
                stringResource(Res.string.round_control_tables_dialog_title, roundId),
                onClose = onDismiss,
                info = stringResource(Res.string.round_control_tables_help),
            )
        },
        text = content,
        // A table of controls: on a phone the dialog takes the width of the screen less a small margin, so the
        // segments of each table keep their words whole (the platform width broke "Geschlossen"). Material caps it at 560 dp.
        modifier = Modifier.padding(horizontal = MtsTheme.spacing.md).testTag("round_control_tables_dialog"),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        // The cross of the title closes it: the list scrolls to the bottom edge (Ernesto, 2026-12-15).
        confirmButton = NoDialogButtons,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TablesList(
    tables: List<TournamentTable>?,
    control: RoundControl,
    enabled: Boolean,
    onChange: (RoundControlChange) -> Unit,
    /** The open tables checked to complete at once. Only open tables can be checked. */
    selected: Set<Int> = emptySet(),
    onSelectedChange: (Set<Int>) -> Unit = {},
    /** "Select open tables" checked every open table of the round. */
    onSelectAll: () -> Unit = {},
    onCompleteSelected: (List<Int>) -> Unit = {},
    /** A table to bring into view once, after Review. */
    scrollTo: Int? = null,
    onScrolled: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth()) {
        when {
            tables == null -> AppLoadingCompact()
            tables.isEmpty() -> Text(stringResource(Res.string.round_control_no_tables))
            else -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= TABLE_ROW_WIDE_MIN_WIDTH
                val openIds = tables.filterNot { it.isCompleted }.map { it.tableId }.toSet()
                // A table that closed (here, by another admin or by the players) leaves the selection.
                val checked = selected intersect openIds
                Column(Modifier.fillMaxWidth()) {
                    if (openIds.isNotEmpty()) {
                        SelectionBar(
                            openCount = openIds.size,
                            selectedCount = checked.size,
                            enabled = enabled,
                            onSelectAll = { all ->
                                onSelectedChange(if (all) openIds else emptySet())
                                if (all) onSelectAll()
                            },
                            onComplete = { onCompleteSelected(checked.sorted()) },
                        )
                    }
                    if (wide) TableRowsHeader()
                    tables.forEachIndexed { index, table ->
                        if (index > 0 || wide || openIds.isNotEmpty()) {
                            // Under the bar of the open tables on a narrow card, the first row starts with the empty band
                            // of its box: sm more over the line keeps it in the middle (Ernesto, 14-dic-2026: always symmetric).
                            val underTheBar = index == 0 && !wide && openIds.isNotEmpty()
                            // Between narrow rows the buttons above end at their border and the box below keeps an empty
                            // band around it: xs more over the line. With big letters the buttons keep a band too.
                            val afterButtons = index > 0 && !wide && !bigLetters()
                            MtsDivider(
                                Modifier.padding(
                                    top = when {
                                        underTheBar -> MtsTheme.spacing.sm
                                        afterButtons -> MtsTheme.spacing.xs
                                        else -> 0.dp
                                    },
                                    // With big letters the buttons above keep a wider band than the box below: sm under the line.
                                    bottom = if (index > 0 && !wide && bigLetters()) MtsTheme.spacing.sm else 0.dp,
                                ),
                            )
                        }
                        val requester = remember { BringIntoViewRequester() }
                        if (scrollTo == table.tableId) {
                            LaunchedEffect(scrollTo) {
                                // Let the round's tables lay out first.
                                delay(100)
                                requester.bringIntoView()
                                onScrolled()
                            }
                        }
                        TableRow(
                            table = table,
                            handsMode = control.tables[table.tableId] ?: ControlMode.AUTO,
                            enabled = enabled,
                            wide = wide,
                            checked = table.tableId in checked,
                            onCheckedChange = { on -> onSelectedChange(if (on) checked + table.tableId else checked - table.tableId) },
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester).testTag("table_row_${table.tableId}"),
                            onChange = onChange,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Above the tables of a round with open tables: a box that checks every open table, and the button that completes the
 * checked ones at once (Ernesto, 2026-11-29). On a narrow card the button goes under the box.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionBar(openCount: Int, selectedCount: Int, enabled: Boolean, onSelectAll: (Boolean) -> Unit, onComplete: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        MtsCheckboxRow(
            text = stringResource(Res.string.round_control_select_open_tables, openCount),
            checked = selectedCount == openCount,
            onCheckedChange = onSelectAll,
            enabled = enabled,
            modifier = Modifier.testTag("tables_select_open"),
        )
        FocusedButton(enabled = enabled && selectedCount > 0, onClick = onComplete, buttonModifier = Modifier.testTag("tables_complete_selected")) {
            ButtonText(stringResource(Res.string.round_control_complete_selected, selectedCount))
        }
    }
}

/** The column titles of the rows, on a wide card. */
@Composable
private fun TableRowsHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = TABLE_COLUMNS_ARRANGEMENT) {
        val style = MaterialTheme.typography.labelLarge
        Spacer(Modifier.width(TABLE_CHECK_WIDTH))
        Text(stringResource(Res.string.table), style = style.emphasized(), modifier = Modifier.width(TABLE_NAME_WIDTH), textAlign = TextAlign.Center)
        Text(stringResource(Res.string.round_control_table_status), style = style.emphasized(), modifier = Modifier.width(TABLE_STATUS_WIDTH), textAlign = TextAlign.Center)
        Text(stringResource(Res.string.round_control_table_hands), style = style.emphasized(), modifier = Modifier.width(TABLE_HANDS_WIDTH), textAlign = TextAlign.Center)
    }
}

/**
 * One line per table, like a table with columns under [TableRowsHeader]. A narrow card puts the name, centered, on a first line and
 * the status and the hand entry under it, each with its label. The box before the name checks an open table, to
 * complete it with others; a tap on the name checks it too. A completed table has its box off.
 */
@Composable
private fun TableRow(
    table: TournamentTable,
    handsMode: ControlMode,
    enabled: Boolean,
    wide: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier,
    onChange: (RoundControlChange) -> Unit,
) {
    val name = "${stringResource(Res.string.table)} ${table.tableId}"
    val selectable = enabled && !table.isCompleted
    val selectDescription = stringResource(Res.string.round_control_select_table, table.tableId)
    if (wide) {
        Row(modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = TABLE_COLUMNS_ARRANGEMENT) {
            // The box has a column of its own, before the names, so each name sits right under the Table title (Ernesto, 2026-11-30).
            Box(
                Modifier
                    .size(TABLE_CHECK_WIDTH)
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = checked, enabled = selectable, role = Role.Checkbox, onValueChange = onCheckedChange)
                    .testTag("table_${table.tableId}_select")
                    .semantics { contentDescription = selectDescription },
                contentAlignment = Alignment.Center,
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = selectable)
            }
            Text(name, style = MaterialTheme.typography.titleSmall.emphasized(), modifier = Modifier.width(TABLE_NAME_WIDTH), textAlign = TextAlign.Center, maxLines = 1)
            StatusSegments(table, enabled, Modifier.width(TABLE_STATUS_WIDTH), onChange)
            HandsSegments(table.tableId, handsMode, enabled, Modifier.width(TABLE_HANDS_WIDTH), onChange)
        }
    } else {
        // The 48dp line of the name already has 14dp of air above its box, so 8dp on top leave a bit more space above
        // the box than the 16dp below the last buttons (Ernesto, 2026-12-12: same padding above and below; 2026-12-14:
        // a bit more space above the separators). Spacing scale only.
        Column(
            modifier.padding(top = MtsTheme.spacing.sm, bottom = MtsTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            // The name stays centered (Ernesto, 2026-11-29) and the box sits at the start; the whole line checks it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = checked, enabled = selectable, role = Role.Checkbox, onValueChange = onCheckedChange)
                    .testTag("table_${table.tableId}_select")
                    .semantics { contentDescription = selectDescription },
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = selectable, modifier = Modifier.align(Alignment.CenterStart).padding(12.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall.emphasized(),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
                    textAlign = TextAlign.Center,
                )
            }
            LabeledSegments(stringResource(Res.string.round_control_table_status)) { StatusSegments(table, enabled, Modifier.fillMaxWidth(), onChange) }
            LabeledSegments(stringResource(Res.string.round_control_table_hands)) { HandsSegments(table.tableId, handsMode, enabled, Modifier.fillMaxWidth(), onChange) }
        }
    }
}

/** A small label above its segmented buttons. */
@Composable
private fun LabeledSegments(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

/** In play or Completed: the same mark as the Completed switch of the table editor. A completed table takes no hand. */
@Composable
private fun StatusSegments(table: TournamentTable, enabled: Boolean, modifier: Modifier, onChange: (RoundControlChange) -> Unit) {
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
private fun HandsSegments(tableId: Int, selected: ControlMode, enabled: Boolean, modifier: Modifier, onChange: (RoundControlChange) -> Unit) {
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
private fun RoundControlSection(title: String, info: String?, modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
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
private fun FinishedRoundsNotice(openTables: List<TableKey>, enabled: Boolean, onReview: () -> Unit) {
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
private fun HiddenResultsNotice(fromRound: Int, revealed: Boolean, enabled: Boolean, onReveal: () -> Unit, onHideAgain: () -> Unit) {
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
private fun Notice(text: String, warning: Boolean) {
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
            title = { MtsDialogTitle(title) },
            text = { MtsDialogText(message) },
            confirmButton = {
                // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                MtsDialogButtons {
                    FocusedButton(onClick = onConfirm) { BusyButtonText(confirm, busy = busy) }
                    FocusedTextButton(onClick = onDismiss, enabled = !busy) { ButtonText(stringResource(Res.string.cancel)) }
                }
            },
        )
    }
}

/** The info icons of the sections are smaller than the default, so they do not compete with the titles. */

/** Below this content width the two radio groups of the players card go one under the other. */
private val RADIO_GROUPS_SIDE_BY_SIDE_MIN_WIDTH = 440.dp

/** The widest the content gets: the clock and the rules of the players fit side by side. */
private val ROUND_CONTROL_MAX_WIDTH = 1120.dp

/** From this width of the card, each table is one line with columns. */
private val TABLE_ROW_WIDE_MIN_WIDTH = 920.dp

/** The column of the boxes that check the tables, before the names. */
private val TABLE_CHECK_WIDTH = 48.dp

/** The column of the table names. */
private val TABLE_NAME_WIDTH = 96.dp

/** The columns of the status and the hand entry: narrow buttons, with wide gaps between the columns. */
private val TABLE_STATUS_WIDTH = 240.dp
private val TABLE_HANDS_WIDTH = 420.dp

/** The columns of the tables, centered with a wide gap between them. */
private val TABLE_COLUMNS_ARRANGEMENT = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)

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
