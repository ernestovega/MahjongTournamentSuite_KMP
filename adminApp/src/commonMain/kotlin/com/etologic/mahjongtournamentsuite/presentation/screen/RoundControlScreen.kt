package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RoundControlChange
import com.etologic.mahjongtournamentsuite.domain.model.TABLE_HAS_ALL_HANDS
import com.etologic.mahjongtournamentsuite.domain.model.TableKey
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRoundTablesAction
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.enter_remaining_time_in_minutes
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.remaining_time
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock
import mahjongtournamentsuite.adminapp.generated.resources.round_control_clock_elsewhere
import mahjongtournamentsuite.adminapp.generated.resources.round_control_completed_notice
import mahjongtournamentsuite.adminapp.generated.resources.round_control_finished_badge
import mahjongtournamentsuite.adminapp.generated.resources.round_control_manual_warning
import mahjongtournamentsuite.adminapp.generated.resources.round_control_round_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_control_start_blocked
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_all_hands_done
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_late_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** How often the screen reads the clocks and the tables, to follow the other admins and the players. */
private const val ROUND_CONTROL_POLL_MS = 5_000L

/** From this width the clock and the rules of the players sit side by side. */
private val TWO_COLUMNS_MIN_WIDTH = 760.dp

internal enum class RoundControlPrompt { SetTime, StartedAgo, ConfirmStop, ConfirmReveal, ConfirmHideAgain }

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
            allTables?.let { tables -> StatusIconWithTooltip(roundCompletionStatus(tables.filter { it.roundId == round }), ofRound = true) }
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
internal fun LateStartNotice(plannedStart: String) {
    MtsNotice(
        text = stringResource(Res.string.timer_late_start, plannedStart),
        tone = MtsNoticeTone.Warning,
        icon = Icons.Outlined.WarningAmber,
        modifier = Modifier.testTag("round_control_late_start"),
    )
}
