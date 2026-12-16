package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRound
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.isAssigned
import com.etologic.mahjongtournamentsuite.domain.model.map
import com.etologic.mahjongtournamentsuite.domain.model.of
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.ActivityRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayersRoute
import com.etologic.mahjongtournamentsuite.presentation.RankingControlRoute
import com.etologic.mahjongtournamentsuite.presentation.StatisticsRoute
import com.etologic.mahjongtournamentsuite.presentation.TableQrControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TimerControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentsRoute
import com.etologic.mahjongtournamentsuite.presentation.components.AppCreditsDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarLeadingActions
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarMenuNote
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarMoreMenu
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyableText
import com.etologic.mahjongtournamentsuite.presentation.components.CreditsTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ExportFile
import com.etologic.mahjongtournamentsuite.presentation.components.HandStatOptions
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHandStatOptions
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.components.SuiteAppSwitchButton
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentEditDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentEditTitleAction
import com.etologic.mahjongtournamentsuite.presentation.components.UnsavedChangesDialog
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.rememberBackgroundExports
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentOptionalInt
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenScreen
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.openRankings
import com.etologic.mahjongtournamentsuite.presentation.platform.openTimer
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TableManagerPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TablesPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.sync.ActivityTracker
import com.etologic.mahjongtournamentsuite.presentation.sync.PollSchedule
import com.etologic.mahjongtournamentsuite.presentation.sync.TableSyncPoller
import com.etologic.mahjongtournamentsuite.presentation.sync.trackActivity
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsSpacing
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.dataRevisionLabel
import com.etologic.mahjongtournamentsuite.presentation.util.dataStatus
import com.etologic.mahjongtournamentsuite.presentation.util.generatedFileName
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import com.etologic.mahjongtournamentsuite.presentation.util.tournamentDataRevision
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.assign_all_before_export
import mahjongtournamentsuite.adminapp.generated.resources.ema_report
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_button
import mahjongtournamentsuite.adminapp.generated.resources.round_control_auto
import mahjongtournamentsuite.adminapp.generated.resources.round_control_closed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_hands
import mahjongtournamentsuite.adminapp.generated.resources.round_control_open
import mahjongtournamentsuite.adminapp.generated.resources.round_control_seats
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_completed
import mahjongtournamentsuite.adminapp.generated.resources.save_ema_report
import mahjongtournamentsuite.adminapp.generated.resources.scope_tournament
import mahjongtournamentsuite.adminapp.generated.resources.score_sheets_title
import mahjongtournamentsuite.adminapp.generated.resources.statistics
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_button
import mahjongtournamentsuite.adminapp.generated.resources.table_qr_show
import mahjongtournamentsuite.adminapp.generated.resources.timer_control_button
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

private sealed class RoundEditorAction {
    data object Back : RoundEditorAction()
    data class SelectRound(val roundId: Int) : RoundEditorAction()
    data class SelectTable(val tableId: Int) : RoundEditorAction()

    /** Opens the next table that needs data. It runs after the current table is saved. */
    data class NextTable(val fromTableId: Int) : RoundEditorAction()
    data object Players : RoundEditorAction()
    data object Rankings : RoundEditorAction()
    data object Statistics : RoundEditorAction()
    data object Timer : RoundEditorAction()
    data object Activity : RoundEditorAction()
    data object RoundControl : RoundEditorAction()
    data object Export : RoundEditorAction()
    data object TableQr : RoundEditorAction()
    data object TableQrControl : RoundEditorAction()
}

@Composable
fun TournamentScreen(
    navController: NavHostController,
    tournamentId: String,
    openPlayers: Boolean = false,
    // Tests replace these to control the clock and the polling pace.
    activity: ActivityTracker = remember { ActivityTracker() },
    pollSchedule: PollSchedule = PollSchedule.TOURNAMENT_SCREEN,
    /** Whether the Round control fold starts open. It starts folded (Ernesto, 2026-11-30); screenshots open it. */
    roundControlInitiallyExpanded: Boolean = false,
) {
    val tablesPresenter = koinInject<TablesPresenter>()
    val tablePresenter = koinInject<TableManagerPresenter>()
    val tournamentsPresenter = koinInject<TournamentsPresenter>()
    val rankingPresenter = koinInject<RankingPresenter>()
    val store = koinInject<AppMemoryStore>()
    val scope = rememberCoroutineScope()
    // Once: back from the players shows the tournament, and it is saved with the screen.
    var playersOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (openPlayers && !playersOpened) {
            playersOpened = true
            navController.navigate(PlayersRoute(tournamentId))
        }
    }
    val backgroundExports = rememberBackgroundExports()
    val profile by store.profile.collectAsState()
    val adminStatus by store.adminStatus.collectAsState()
    LoadMissingSession()
    val tournaments by store.tournaments.collectAsState()
    val tournament = tournaments.firstOrNull { it.id == tournamentId }

    var selectedRoundId by rememberPersistentOptionalInt("round", tournamentId)
    // Round control folds between the round picker and the tables, folded by default (Ernesto, 2026-11-30).
    var roundControlExpanded by rememberSaveable { mutableStateOf(roundControlInitiallyExpanded) }
    var selectedTableId by rememberPersistentOptionalInt("table", tournamentId)
    // The tables and the rules that keep them in step with the server live in this object.
    val sync = remember(tournamentId) {
        RoundEditorSync(
            tournamentId,
            tablePresenter,
            tablesPresenter,
            { selectedRoundId },
            { selectedTableId },
            reloadTournaments = {
                // Another user changed the tournament settings. The screen reads them from the store.
                val result = tournamentsPresenter.loadTournaments(force = true)
                if (result is AppResult.Success) store.upsertTournaments(result.value)
                result is AppResult.Success
            },
        )
    }
    var isLoading by sync::isLoading
    // True while the tables of the selected round load in the background. It only keeps the progress bar on.
    var isLoadingRest by sync::isLoadingRest
    var restJob by remember { mutableStateOf<Job?>(null) }
    var errorMessage by sync::errorMessage
    var rounds by remember { mutableStateOf<List<TournamentRound>>(emptyList()) }
    var allTables by sync::allTables
    var tableEditors by sync::tableEditors
    var playerNamesById by sync::playerNamesById
    var pendingAction by remember { mutableStateOf<RoundEditorAction?>(null) }
    // The table the admin asked to empty. A dialog asks before the server clears it.
    var tableToReset by remember { mutableStateOf<Int?>(null) }
    var editingTournament by remember { mutableStateOf(false) }
    var tablesIdsOpen by remember { mutableStateOf(false) }
    var scoreSheetsOpen by remember { mutableStateOf(false) }
    // Out of the More menu, which leaves the screen when it closes on a phone.
    var creditsOpen by remember { mutableStateOf(false) }
    var restoreSaveFocus by remember { mutableStateOf(false) }
    var handsNotDoneSave by remember { mutableStateOf<HandsNotDoneSave?>(null) }
    val poller = remember(activity, pollSchedule) { TableSyncPoller(pollSchedule, activity) }

    val saveFocusRequester = remember { FocusRequester() }
    val roundFocusRequester = remember { FocusRequester() }
    val scoreFocusRequester = remember { FocusRequester() }
    val selectedRoundTables = allTables.filter { it.roundId == selectedRoundId }.sortedBy { it.tableId }
    val hasUnsavedChanges = tableEditors.values.any { it.hasUnsavedChanges }
    val saveEmaReportTitle = stringResource(Res.string.save_ema_report)
    val roleLabel = adminStatus?.role?.label()
    val tournamentPermissions = tournament?.permissions.orEmpty()
    fun canHere(permission: Permission): Boolean = adminStatus?.can(permission, tournamentPermissions) == true

    /**
     * Loads the table summaries of the round, then selects a table.
     * The details of all tables load in the background in one request. The selectors work as soon as the summaries arrive.
     */
    suspend fun loadRound(
        roundId: Int,
        force: Boolean = false,
        firstTableId: Int? = null,
        summaries: List<TournamentTable>? = null,
    ) {
        restJob?.cancel()
        restJob = null
        isLoadingRest = false
        isLoading = true
        errorMessage = null
        tableEditors = emptyMap()
        val roundTables = if (summaries != null) {
            summaries
        } else {
            when (val result = tablesPresenter.loadTables(tournamentId, roundId, force)) {
                is AppResult.Failure -> {
                    errorMessage = result.error.toUiText()
                    isLoading = false
                    return
                }
                is AppResult.Success -> result.value
            }
        }.sortedBy { it.tableId }
        val tableIds = roundTables.map { it.tableId }
        val firstId = firstTableId?.takeIf { it in tableIds }
            ?: selectedTableId?.takeIf { it in tableIds }
            ?: roundTables.firstOrNull {
                tableCompletionStatus(it).let { s -> s == CompletionStatus.Empty || s == CompletionStatus.InProgress }
            }?.tableId
            ?: tableIds.firstOrNull()
        selectedTableId = firstId
        if (firstId == null) {
            isLoading = false
            return
        }
        isLoadingRest = true
        isLoading = false
        val job = scope.launch(start = CoroutineStart.LAZY) {
            val self = currentCoroutineContext()[Job]
            try {
                fun add(tableId: Int, detail: Pair<TableState, List<TableHand>>) {
                    // A table that is already in the map has newer data, for example after a save.
                    if (tableId !in tableEditors) {
                        tableEditors = tableEditors + (tableId to TableManagerEditorState.from(detail.first, detail.second))
                    }
                }
                // All tables of the round come in one request.
                when (val batch = tablePresenter.loadRoundTablesWithHands(tournamentId, roundId, force)) {
                    is AppResult.Success -> if (selectedRoundId == roundId) {
                        batch.value.forEach { (table, hands) -> add(table.tableId, table to hands) }
                    }
                    is AppResult.Failure -> {
                        // Fall back to one request per table, for example if the backend is older.
                        for (tableId in tableIds) {
                            val detail = tablePresenter.loadTableWithHands(tournamentId, roundId, tableId, force)
                            if (selectedRoundId != roundId) return@launch
                            when (detail) {
                                is AppResult.Success -> add(tableId, detail.value)
                                is AppResult.Failure -> errorMessage = detail.error.toUiText()
                            }
                        }
                    }
                }
            } finally {
                if (restJob === self) {
                    restJob = null
                    isLoadingRest = false
                }
            }
        }
        restJob = job
        job.start()
    }

    suspend fun refresh(force: Boolean = false) {
        isLoading = true
        errorMessage = null
        sync.loadPlayerNames(force)?.let { errorMessage = it }
        val newRounds = when (val result = tablesPresenter.loadRounds(tournamentId, force)) {
            is AppResult.Success -> result.value.sortedBy { it.roundId }
            is AppResult.Failure -> {
                errorMessage = result.error.toUiText()
                isLoading = false
                return
            }
        }
        rounds = newRounds
        val allTablesResult = tablesPresenter.loadTables(tournamentId, null, force)
        allTables = when (allTablesResult) {
            is AppResult.Success -> allTablesResult.value.sortedWith(compareBy(TournamentTable::roundId, TournamentTable::tableId))
            is AppResult.Failure -> {
                errorMessage = allTablesResult.error.toUiText()
                emptyList()
            }
        }
        // On the first open, start at the first table that is not completed. A later refresh keeps the selection.
        val firstToOpen = firstTournamentTableToOpen(allTables)
        val isFirstOpen = selectedRoundId == null
        val nextRound = selectedRoundId?.takeIf { id -> newRounds.any { it.roundId == id } }
            ?: firstToOpen?.roundId
            ?: newRounds.firstOrNull()?.roundId
        selectedRoundId = nextRound
        if (nextRound == null) {
            tableEditors = emptyMap()
            isLoading = false
            return
        }
        loadRound(
            roundId = nextRound,
            force = force,
            firstTableId = firstToOpen?.takeIf { isFirstOpen && it.roundId == nextRound }?.tableId,
            summaries = if (allTablesResult is AppResult.Success) allTables.filter { it.roundId == nextRound } else null,
        )
    }

    LaunchedEffect(tournamentId) { refresh() }
    // Whether the projected ranking of this tournament is still open in another window, for the ranking button.
    LaunchedEffect(tournamentId) { if (rankingControlsInSeparateScreen) RankingDisplayLink.refreshProjection(tournamentId) }
    DisposableEffect(Unit) { onDispose { restJob?.cancel() } }
    val selectedTableLoaded = selectedTableId in tableEditors
    LaunchedEffect(selectedRoundId, selectedTableId, isLoading, selectedTableLoaded, sync.focusToken) {
        if (isLoading || selectedTableId == null || !selectedTableLoaded) return@LaunchedEffect
        // Wait for the first layout pass. Then the first score field takes the focus, so the keyboard flow can start.
        withFrameNanos { }
        runCatching { scoreFocusRequester.requestFocus() }
    }

    LaunchedEffect(tournamentId) {
        poller.run(
            hasUnsavedEdits = { sync.hasUnsavedChanges },
            check = { sync.checkForChanges() },
        )
    }

    suspend fun exportResults() {
        if (isLoading || isLoadingRest) return
        // The export uses what the app holds, like the ranking. One check first catches a change that is
        // newer than the last poll.
        sync.checkForChanges()
        isLoading = true
        errorMessage = null
        when (val result = rankingPresenter.load(tournamentId)) {
            is AppResult.Failure -> errorMessage = result.error.toUiText()
            is AppResult.Success -> {
                val snapshot = result.value
                officialResultsExportError(snapshot.rankingTables)?.let {
                    errorMessage = it
                    isLoading = false
                    return
                }
                if (snapshot.tournamentPlayers.any { !it.isAssigned }) {
                    errorMessage = UiText.of(Res.string.assign_all_before_export)
                    isLoading = false
                    return
                }
                // The file is made in the background, so the user can keep working while the server builds it.
                val rankings = snapshot.rankings.players
                val revision = snapshot.dataRevision
                backgroundExports.start("ema-report:$tournamentId", UiText.of(Res.string.ema_report)) {
                    rankingPresenter.generateEmaReport(tournamentId, rankings).map { content ->
                        ExportFile(
                            // The name tells which results the file holds: the revision, and when it was made.
                            fileName = generatedFileName(
                                tournamentName = tournament?.shortName?.ifBlank { tournament.name.take(10) } ?: "tournament",
                                kind = "ema-report",
                                year = tournament?.eventStartDate?.take(4)?.takeIf { it.all(Char::isDigit) },
                                extension = "xlsx",
                                now = Clock.System.now(),
                                revision = revision,
                            ),
                            content = content,
                            mimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            dialogTitle = saveEmaReportTitle,
                        )
                    }
                }
            }
        }
        isLoading = false
    }

    fun perform(action: RoundEditorAction) {
        // The unsaved changes dialog is done once its action runs, also after Save.
        pendingAction = null
        when (action) {
            RoundEditorAction.Back -> navController.popBackStack()
            is RoundEditorAction.SelectRound -> scope.launch {
                selectedRoundId = action.roundId
                loadRound(action.roundId)
            }
            is RoundEditorAction.SelectTable -> selectedTableId = action.tableId
            is RoundEditorAction.NextTable -> selectedTableId = nextTableToOpen(
                tableIds = selectedRoundTables.map { it.tableId },
                currentId = action.fromTableId,
                needsData = { id ->
                    tableEditors[id]?.completionStatus.let {
                        it == CompletionStatus.Empty || it == CompletionStatus.InProgress
                    }
                },
            )?.takeIf { it in tableEditors } ?: selectedTableId
            RoundEditorAction.Players -> navController.navigate(PlayersRoute(tournamentId))
            RoundEditorAction.TableQr -> tablesIdsOpen = true
            RoundEditorAction.TableQrControl -> navController.navigate(TableQrControlRoute(tournamentId))
            RoundEditorAction.Rankings -> if (rankingControlsInSeparateScreen) {
                // On the desktop and the web the button goes to the control of the ranking, and the projection opens
                // from there, with "Open projection" (Ernesto, 2026-11-30).
                navController.navigate(RankingControlRoute(tournamentId))
            } else {
                openRankings(navController, tournamentId)
            }
            RoundEditorAction.Statistics -> {
                val round = selectedRoundId
                val table = selectedTableId
                navController.navigate(
                    if (round != null && table != null) {
                        StatisticsRoute(StatisticsScope.TABLE.name, tournamentId = tournamentId, roundId = round, tableId = table)
                    } else {
                        StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = tournamentId)
                    },
                )
            }
            // On the desktop and the web the Timer button opens Timer control, and the projections open from there
            // (Ernesto, 2026-11-30). On Android and iOS the Timer opens over the app with its own buttons, as the ranking.
            RoundEditorAction.Timer -> {
                val round = tournament?.timerRound(allTables.roundsWithHands()) ?: 1
                if (timerControlsInSeparateScreen) navController.navigate(TimerControlRoute(tournamentId, round)) else openTimer(navController, tournamentId, round)
            }
            RoundEditorAction.Export -> scope.launch { exportResults() }
            RoundEditorAction.Activity -> navController.navigate(ActivityRoute(tournamentId))
            // It folds and unfolds in place, between the round picker and the tables.
            RoundEditorAction.RoundControl -> roundControlExpanded = !roundControlExpanded
        }
    }

    fun requestAction(action: RoundEditorAction) {
        if (isLoading) return
        // Choosing the table that is already open changes nothing.
        if (action is RoundEditorAction.SelectTable && action.tableId == selectedTableId) return
        // The user must save or discard the changes before leaving a table.
        if (hasUnsavedChanges) pendingAction = action else perform(action)
    }

    // A button whose action opens [route] also opens it in a new tab of the browser (wheel or Ctrl+click). The new tab
    // leaves this one as it is, so it needs no save of the changes first.
    fun actionClick(action: RoundEditorAction, route: Any?): () -> Unit = if (route == null) ({ requestAction(action) }) else OpenScreen(route) { requestAction(action) }

    /**
     * Saves the given tables, or all tables with changes. Table saves are independent, so one failure keeps the other data.
     * A changed hand with a valid result and Done off does not count: the user confirms it first ([HandsNotDoneDialog]).
     */
    fun requestSave(action: RoundEditorAction? = null, tableIds: List<Int>? = null, confirmedNotDone: Boolean = false) {
        val targets = tableIds ?: tableEditors.filterValues { it.hasUnsavedChanges }.keys.toList()
        if (!confirmedNotDone) {
            val notDone = targets.sorted().flatMap { tableId ->
                val editor = tableEditors[tableId] ?: return@flatMap emptyList()
                editor.changedValidHandsNotDone().map { handId ->
                    val canMark = editor.hands.firstOrNull { it.handId == handId }?.let(editor::canMarkDone) == true
                    HandNotDone(editor.roundId, tableId, handId, canMark)
                }
            }
            if (notDone.isNotEmpty()) {
                handsNotDoneSave = HandsNotDoneSave(action, tableIds, notDone)
                return
            }
        }
        scope.launch {
            // The save suspends. The action can navigate, and the navigation must run on the main thread.
            if (sync.saveTables(targets)) action?.let { withContext(Dispatchers.Main) { perform(it) } }
        }
    }

    fun discardAll() {
        tableEditors.values.forEach { it.discard() }
    }

    handsNotDoneSave?.let { pending ->
        HandsNotDoneDialog(
            hands = pending.hands,
            onMarkDoneAndSave = {
                handsNotDoneSave = null
                pending.hands.groupBy { it.tableId }.forEach { (tableId, hands) ->
                    tableEditors[tableId]?.markHandsDone(hands.map { it.handId })
                }
                requestSave(pending.action, pending.tableIds, confirmedNotDone = true)
            },
            onSave = {
                handsNotDoneSave = null
                requestSave(pending.action, pending.tableIds, confirmedNotDone = true)
            },
            onDismiss = { handsNotDoneSave = null },
        )
    }
    pendingAction?.let { action ->
        UnsavedChangesDialog(
            isSaving = isLoading,
            onSave = { requestSave(action) },
            onDiscard = {
                pendingAction = null
                discardAll()
                perform(action)
            },
            onCancel = { pendingAction = null },
        )
    }
    LaunchedEffect(restoreSaveFocus, isLoading) {
        if (restoreSaveFocus && !isLoading) {
            restoreSaveFocus = false
            saveFocusRequester.requestFocus()
        }
    }
    tableToReset?.let { tableId ->
        ResetTableDialog(
            roundId = selectedRoundId ?: 0,
            tableId = tableId,
            busy = isLoading,
            onConfirm = {
                scope.launch {
                    sync.resetTable(tableId)
                    tableToReset = null
                }
            },
            onDismiss = { tableToReset = null },
        )
    }
    if (sync.updateNotices.isNotEmpty()) {
        TableUpdatesDialog(notices = sync.updateNotices, onDismiss = sync::dismissNotices)
    }
    errorMessage?.let { message -> AppErrorDialog(message) { errorMessage = null } }
    if (tablesIdsOpen && tournament != null) {
        TablesIdsDialog(tournament = tournament, onDismiss = { tablesIdsOpen = false })
    }
    if (creditsOpen) AppCreditsDialog(onDismiss = { creditsOpen = false })
    if (scoreSheetsOpen && tournament != null) {
        ScoreSheetsDialog(tournament = tournament, onDismiss = { scoreSheetsOpen = false })
    }
    if (editingTournament) {
        TournamentEditDialog(
            tournamentId = tournamentId,
            onDismiss = { editingTournament = false },
            onPlayerCount = {
                editingTournament = false
                navController.navigate(PlayerCountRoute(tournamentId = it.id))
            },
            onDeleted = {
                editingTournament = false
                navController.navigate(TournamentsRoute) {
                    popUpTo(TournamentsRoute) { inclusive = true }
                }
            },
        )
    }

    // The results the screen holds, and when the server was last asked. Support can ask for this, but for an organizer
    // it says little: it goes at the end of the More menu and, on a large screen, in small faint letters in the
    // bottom right corner.
    val dataRevision = allTables.takeIf { it.isNotEmpty() }?.let { rows -> tournamentDataRevision(rows.map { it.version }) }
    val dataStatus = dataStatus(revision = dataRevision, at = sync.lastCheckedAt).asString()
    // A tap on the status copies "r123" (Ernesto, 2026-12-01).
    val dataRevisionText = dataRevisionLabel(dataRevision)
    // Pulling the content down loads the rounds and the tables again. Not while a table has unsaved changes, which the
    // load would drop: Save or Discard first.
    val pullToRefresh = rememberPullToRefresh { refresh(force = true) }
    val repositoryForControl = koinInject<TournamentRepository>()
    val controlTelemetry = LocalTelemetry.current
    val tablesController = remember(tournamentId) { RoundTimerController(repositoryForControl, tournamentId, selectedRoundId ?: 1, telemetry = controlTelemetry) }
    val roundControl: (@Composable () -> Unit)? = if (!canHere(Permission.TOURNAMENT_ROUND_CONTROL)) {
        null
    } else {
        {
            RoundControlContent(
                controller = tablesController,
                loadTables = { mode -> repositoryForControl.listTournamentTables(tournamentId, null, mode) },
                onBack = {},
                // The clock lives in one place, Timer control (UX review, 5-dic-2026). Here a card with the time opens it,
                // on the round of the tab. On Android and iOS the projected Timer keeps its own buttons, as the ranking.
                parts = RoundControlParts.TABLES,
                onOpenClock = navController.opening(TimerControlRoute(tournamentId, selectedRoundId ?: 1)),
                openClockLabel = stringResource(Res.string.timer_control_button),
                embedded = true,
                round = selectedRoundId,
                onSelectRound = { requestAction(RoundEditorAction.SelectRound(it)) },
                onTablesChanged = { scope.launch { refresh(force = true) } },
                // Reveal results and Hide again of the last round: without it the buttons did nothing (2-dic).
                setResultsRevealed = { revealed -> tournamentsPresenter.setResultsRevealed(tournamentId, revealed) },
            )
        }
    }
    // The folded Round control says how the round is, and the tab of the round in play shows it.
    LaunchedEffect(tournamentId) { tablesController.refresh(reloadTournament = true) }
    val controlState by tablesController.state.collectAsState()
    val runningRoundId = controlState.clocks.runningRound(controlState.durationMinutes, controlState.serverNow(Clock.System.now().toEpochMilliseconds()))
    val roundControlNow = controlState.controls.of(selectedRoundId ?: 1)
    val roundTablesNow = allTables.filter { it.roundId == selectedRoundId }
    val roundControlSummary = listOf(
        stringResource(Res.string.round_control_hands) + ": " + stringResource(roundControlNow.hands.label()),
        stringResource(Res.string.round_control_seats) + ": " + stringResource(roundControlNow.seats.label()),
        stringResource(Res.string.round_control_tables_completed, roundTablesNow.count { it.isCompleted }, roundTablesNow.size),
    ).joinToString(" · ")
    Box(modifier = Modifier.trackActivity(activity)) {
        AppScaffold(
            pullToRefresh = pullToRefresh.takeIf { !hasUnsavedChanges },
            title = tournament?.name?.ifBlank { null } ?: stringResource(Res.string.scope_tournament),
            shortTitle = tournament?.shortName,
            titleAction = {
                TournamentEditTitleAction(tournamentId = tournamentId, onEdit = { editingTournament = true })
            },
            isLoading = isLoading,
            showBackgroundLogo = isLoading && tournament == null,
            contentLoading = isLoading && tournament == null,
            showProgress = tournament != null && (isLoading || isLoadingRest),
            onBack = { requestAction(RoundEditorAction.Back) },
            leadingActions = {
                ProfileInfo(profile, roleLabel, navController)
            },
            // The button to the player app stays in sight, also on a phone, and opens this tournament there (Ernesto,
            // 2026-12-14).
            pinnedActions = { SuiteAppSwitchButton(SuiteApp.PLAYER, tournamentId) },
            actions = {
                // Timer, Ranking and QR at the right, before the More menu (Ernesto, 2026-11-29). Round control is no longer
                // here: it folds in the card of the rounds (Ernesto, 2026-11-30).
                AppTopBarLeadingActions(
                    onTimer = actionClick(
                        RoundEditorAction.Timer,
                        if (timerControlsInSeparateScreen) TimerControlRoute(tournamentId, tournament?.timerRound(allTables.roundsWithHands()) ?: 1) else null,
                    ),
                    timerLabel = if (timerControlsInSeparateScreen) stringResource(Res.string.timer_control_button) else null,
                    onRanking = actionClick(RoundEditorAction.Rankings, if (rankingControlsInSeparateScreen) RankingControlRoute(tournamentId) else null),
                    // On the desktop and the web it opens the control of the ranking (Ernesto, 2026-11-30).
                    rankingLabel = if (rankingControlsInSeparateScreen) stringResource(Res.string.ranking_control_button) else null,
                )
                // The code of the tournament, to project it. Like the Ranking, the button always opens its control, and the
                // projection, or several, open from there (Ernesto, 2026-11-30).
                Box(Modifier.testTag("table_qr_show")) {
                    AppTopBarButton(
                        text = stringResource(Res.string.table_qr_show),
                        icon = Icons.Default.QrCode2,
                        onClick = actionClick(RoundEditorAction.TableQrControl, TableQrControlRoute(tournamentId)),
                        enabled = tournament != null,
                    )
                }
                // Players, the screen most used on the day of the tournament, stays in the bar (UX review, 5-dic-2026).
                AppTopBarButton(
                    text = stringResource(Res.string.players),
                    icon = Icons.Default.People,
                    onClick = actionClick(RoundEditorAction.Players, PlayersRoute(tournamentId)),
                    enabled = !isLoading,
                )
                // The rest, in one menu so that the top bar stays light, the most used first and Credits apart at the end.
                AppTopBarMoreMenu {
                    AppTopBarButton(
                        text = stringResource(Res.string.table_qr_button),
                        icon = Icons.Default.Badge,
                        onClick = { requestAction(RoundEditorAction.TableQr) },
                        enabled = !isLoading,
                    )
                    // A dialog over the table: it opens also with changes not saved, as the QR window.
                    AppTopBarButton(
                        text = stringResource(Res.string.score_sheets_title),
                        icon = Icons.Default.Print,
                        onClick = { scoreSheetsOpen = true },
                        enabled = !isLoading && tournament != null,
                    )
                    AppTopBarButton(
                        text = stringResource(Res.string.statistics),
                        icon = StatisticsIcon,
                        onClick = actionClick(
                            RoundEditorAction.Statistics,
                            selectedRoundId?.let { round ->
                                selectedTableId?.let { table -> StatisticsRoute(StatisticsScope.TABLE.name, tournamentId = tournamentId, roundId = round, tableId = table) }
                            } ?: StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = tournamentId),
                        ),
                        enabled = !isLoading,
                    )
                    AppTopBarButton(
                        text = stringResource(Res.string.ema_report),
                        icon = Icons.Outlined.Assessment,
                        onClick = { requestAction(RoundEditorAction.Export) },
                        enabled = !isLoading && !isLoadingRest,
                    )
                    if (canHere(Permission.TOURNAMENT_ACTIVITY)) {
                        AppTopBarLeadingActions(onActivity = actionClick(RoundEditorAction.Activity, ActivityRoute(tournamentId)))
                    }
                    // The works of other people the app uses, like the gong of the Timer (Ernesto, 2026-12-01). Apart from the
                    // tools of the tournament.
                    MtsDivider()
                    CreditsTopBarButton(onClick = { creditsOpen = true })
                    if (dataStatus.isNotBlank()) AppTopBarMenuNote(dataStatus, copyValue = dataRevisionText)
                }
            },
        ) {
            CompositionLocalProvider(
                LocalHandStatOptions provides HandStatOptions(
                    countBestHands = tournament?.countBestHands ?: true,
                    countChickenHands = tournament?.countChickenHands ?: true,
                ),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        TournamentContent(
                            rounds = rounds,
                            allTables = allTables,
                            tableEditors = tableEditors,
                            selectedRoundId = selectedRoundId,
                            selectedTableId = selectedTableId,
                            enabled = !isLoading,
                            playerNamesById = playerNamesById,
                            roundFocusRequester = roundFocusRequester,
                            scoreFocusRequester = scoreFocusRequester,
                            saveFocusRequester = saveFocusRequester,
                            onSelectRound = { requestAction(RoundEditorAction.SelectRound(it)) },
                            onSelectTable = { requestAction(RoundEditorAction.SelectTable(it)) },
                            onSave = { requestSave(tableIds = listOf(it)) },
                            onSaveAndNext = { requestSave(RoundEditorAction.NextTable(it), listOf(it)) },
                            canResetTable = canHere(Permission.TOURNAMENT_RESET_TABLE),
                            onResetTable = { if (!isLoading) tableToReset = it },
                            roundControl = roundControl,
                            roundControlExpanded = roundControlExpanded,
                            onToggleRoundControl = { if (!isLoading) perform(RoundEditorAction.RoundControl) },
                            roundControlSummary = roundControlSummary,
                            runningRoundId = runningRoundId,
                        )
                        if (dataStatus.isNotBlank() && !LocalCompactLayout.current) {
                            CopyableText(
                                text = dataStatus,
                                value = dataRevisionText,
                                kind = CopiedValue.DATA_REVISION,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = MtsSpacing.sm - 3.dp).alpha(0.55f),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The round that the Timer opens at: the round whose clock runs (or is paused), or else the round after the last round
 * that started or has hands. A round whose time is over counts as played, even when its tables are still open, so the
 * Timer is ready for the gong of the next round. A round with hands was played, even when its clock is missing (hands
 * entered in the editor without the Timer). After the last round it opens at the last round.
 */
internal fun Tournament.timerRound(
    roundsWithHands: Set<Int> = emptySet(),
    nowMs: Long = kotlin.time.Clock.System.now().toEpochMilliseconds(),
): Int {
    val running = roundClocks.runningRound(matchDurationMinutes, nowMs)
    if (running != null) return running
    val lastPlayed = (roundClocks.map { it.roundId } + roundsWithHands).maxOrNull() ?: 0
    return (lastPlayed + 1).coerceAtMost(numRounds).coerceAtLeast(1)
}

private fun List<TournamentTable>.roundsWithHands(): Set<Int> = filter { it.hasProgress }.map { it.roundId }.toSet()

/** A save that waits for the user to confirm the hands with a valid result and Done off. */
private data class HandsNotDoneSave(
    val action: RoundEditorAction?,
    val tableIds: List<Int>?,
    val hands: List<HandNotDone>,
)

/** The name of a mode of Round control, as its radio button says it. */
private fun ControlMode.label() = when (this) {
    ControlMode.AUTO -> Res.string.round_control_auto
    ControlMode.OPEN -> Res.string.round_control_open
    ControlMode.CLOSED -> Res.string.round_control_closed
}
