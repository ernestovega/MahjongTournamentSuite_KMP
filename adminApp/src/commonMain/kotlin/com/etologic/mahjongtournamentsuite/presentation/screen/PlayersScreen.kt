package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_REGISTRATION_CURRENCY
import com.etologic.mahjongtournamentsuite.domain.model.IdCardSheetLayout
import com.etologic.mahjongtournamentsuite.domain.model.IdCardStaffCandidate
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerAccountActionResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.domain.model.PlayerEmailItem
import com.etologic.mahjongtournamentsuite.domain.model.PlayerEmailOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.model.isAssigned
import com.etologic.mahjongtournamentsuite.domain.model.map
import com.etologic.mahjongtournamentsuite.domain.model.struckThrough
import com.etologic.mahjongtournamentsuite.domain.repository.isCacheFirst
import com.etologic.mahjongtournamentsuite.domain.repository.noteCachedRead
import com.etologic.mahjongtournamentsuite.domain.repository.showCachedThenCheck
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.TeamsRoute
import com.etologic.mahjongtournamentsuite.presentation.UsersRoute
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarActions
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.ExportFile
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.IdCardsExportDialog
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LoadMissingSession
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.SelectShownCheckbox
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.rememberBackgroundExports
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusIfAttached
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayersPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.generatedFileName
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import com.etologic.mahjongtournamentsuite.presentation.util.rememberTemplate
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account
import mahjongtournamentsuite.adminapp.generated.resources.assign
import mahjongtournamentsuite.adminapp.generated.resources.assign_all_before_id_cards
import mahjongtournamentsuite.adminapp.generated.resources.assign_all_before_id_list
import mahjongtournamentsuite.adminapp.generated.resources.clear
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.edit_account
import mahjongtournamentsuite.adminapp.generated.resources.edit_email
import mahjongtournamentsuite.adminapp.generated.resources.id
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.no_email_warning
import mahjongtournamentsuite.adminapp.generated.resources.no_generated_players
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.no_players_yet
import mahjongtournamentsuite.adminapp.generated.resources.no_tournament_players_match
import mahjongtournamentsuite.adminapp.generated.resources.not_assigned
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.player_actions
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.players_count_shown
import mahjongtournamentsuite.adminapp.generated.resources.players_filters
import mahjongtournamentsuite.adminapp.generated.resources.players_filters_count
import mahjongtournamentsuite.adminapp.generated.resources.players_hide_tables
import mahjongtournamentsuite.adminapp.generated.resources.players_not_paid
import mahjongtournamentsuite.adminapp.generated.resources.players_select_player
import mahjongtournamentsuite.adminapp.generated.resources.players_show_n
import mahjongtournamentsuite.adminapp.generated.resources.players_show_tables
import mahjongtournamentsuite.adminapp.generated.resources.players_table_n
import mahjongtournamentsuite.adminapp.generated.resources.players_without_table
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid
import mahjongtournamentsuite.adminapp.generated.resources.round
import mahjongtournamentsuite.adminapp.generated.resources.round_control_not_started
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_in_play
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.save_id_cards
import mahjongtournamentsuite.adminapp.generated.resources.save_id_list
import mahjongtournamentsuite.adminapp.generated.resources.selected_count
import mahjongtournamentsuite.adminapp.generated.resources.send_count_label
import mahjongtournamentsuite.adminapp.generated.resources.substitute
import mahjongtournamentsuite.adminapp.generated.resources.substitution
import mahjongtournamentsuite.adminapp.generated.resources.table_done
import mahjongtournamentsuite.adminapp.generated.resources.tables
import mahjongtournamentsuite.adminapp.generated.resources.team
import mahjongtournamentsuite.adminapp.generated.resources.team_n
import mahjongtournamentsuite.adminapp.generated.resources.top_bar_id_cards
import mahjongtournamentsuite.adminapp.generated.resources.top_bar_id_list
import mahjongtournamentsuite.adminapp.generated.resources.tournament_players
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/** Links generated tournament slots to players in the shared base. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
fun PlayersScreen(navController: NavHostController, tournamentId: String) {
    val playerLabel = rememberTemplate(Res.string.player_n)
    val saveIdCardsTitle = stringResource(Res.string.save_id_cards)
    val saveIdListTitle = stringResource(Res.string.save_id_list)
    val teamLabel = rememberTemplate(Res.string.team_n)
    val presenter = koinInject<PlayersPresenter>()
    val store = koinInject<AppMemoryStore>()
    val scope = rememberCoroutineScope()
    val backgroundExports = rememberBackgroundExports()
    val slots by store.tournamentPlayers.collectAsState()
    val adminStatus by store.adminStatus.collectAsState()
    val canEditAccounts = adminStatus?.canManageStaff == true
    val basePlayers by store.players.collectAsState()
    LoadMissingSession()
    val tournaments by store.tournaments.collectAsState()
    var loading by remember { mutableStateOf(false) }
    var savingId by remember { mutableStateOf<Int?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var countries by remember { mutableStateOf<List<Country>>(emptyList()) }
    var teams by remember { mutableStateOf<List<TournamentTeam>>(emptyList()) }
    var tables by remember { mutableStateOf<List<TournamentTable>>(emptyList()) }
    var assignmentSlotId by remember { mutableStateOf<Int?>(null) }
    var clearAssignmentSlotId by remember { mutableStateOf<Int?>(null) }
    var substitutionSlotId by remember { mutableStateOf<Int?>(null) }
    var accountOutcome by remember { mutableStateOf<AccountOutcome?>(null) }
    var emailSlotId by remember { mutableStateOf<Int?>(null) }
    var accountBusy by remember { mutableStateOf(false) }
    var accountError by remember { mutableStateOf<UiText?>(null) }
    var accountResults by remember { mutableStateOf<List<PlayerAccountActionResult>>(emptyList()) }
    var idCardsDialogOpen by remember { mutableStateOf(false) }
    var importDialogOpen by remember { mutableStateOf(false) }
    var assignmentSearchQuery by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    // The left panel (or the filters of a phone): how the list is grouped and what it shows.
    var groupingName by rememberSaveable(tournamentId) { mutableStateOf<String?>(null) }
    var filters by remember(tournamentId) { mutableStateOf(PlayersFilters()) }
    var filtersOpen by remember { mutableStateOf(false) }
    // The players marked with their box, for the bar of invitations, reminders and payments.
    var selectedIds by remember(tournamentId) { mutableStateOf<Set<Int>>(emptySet()) }
    // The player whose details show, beside the list or over it.
    var detailSlotId by rememberSaveable(tournamentId) { mutableStateOf<Int?>(null) }
    var sendPlan by remember { mutableStateOf<SendPlan?>(null) }
    var sendSummaryOpen by remember { mutableStateOf(false) }
    // The confirmed send that waits for the emails of the players without account nor email.
    var missingEmailsPlan by remember { mutableStateOf<SendPlan?>(null) }
    var editingTeamId by remember { mutableStateOf<Int?>(null) }
    var registrations by remember(tournamentId) { mutableStateOf<AdminRegistrations?>(null) }
    val searchFocusRequester = remember { FocusRequester() }
    val assignmentsListState = rememberPersistentLazyListState("assignments")
    var initialAssignmentScrollPending by rememberSaveable(tournamentId) { mutableStateOf(true) }
    var assignmentFocusRestoreSlotId by rememberSaveable(tournamentId) { mutableStateOf<Int?>(null) }

    suspend fun loadAll(force: Boolean) = kotlinx.coroutines.coroutineScope {
        // The requests run at the same time, so the screen waits for the slowest one and not for all of them in a row.
        val playersRequest = async { presenter.loadPlayers(tournamentId, force) }
        val basePlayersRequest = async { presenter.loadBasePlayers(force) }
        val countriesRequest = async { presenter.loadCountries(force) }
        val teamsRequest = async { presenter.loadTeams(tournamentId, force) }
        val tablesRequest = async { presenter.loadTables(tournamentId, force) }
        when (val result = playersRequest.await()) {
            is AppResult.Success -> store.upsertPlayers(tournamentId, result.value)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        when (val result = basePlayersRequest.await()) {
            is AppResult.Success -> store.upsertBasePlayers(result.value)
            is AppResult.Failure -> if (error == null) error = result.error.toUiText()
        }
        when (val result = countriesRequest.await()) {
            is AppResult.Success -> countries = result.value
            is AppResult.Failure -> if (error == null) error = result.error.toUiText()
        }
        when (val result = teamsRequest.await()) {
            is AppResult.Success -> teams = result.value
            is AppResult.Failure -> if (error == null) error = result.error.toUiText()
        }
        when (val result = tablesRequest.await()) {
            is AppResult.Success -> tables = result.value
            is AppResult.Failure -> if (error == null) error = result.error.toUiText()
        }
        // A tournament that had registrations keeps them after the draw: the payments and the extra options.
        val tournament = tournaments.firstOrNull { it.id == tournamentId }
        // They are not cached: the first read of the screen leaves them to the check right after.
        if (tournament?.registration != null && adminStatus?.can(Permission.TOURNAMENT_PLAYER_EMAILS, tournament.permissions) == true) {
            if (isCacheFirst()) {
                noteCachedRead()
            } else {
                when (val result = presenter.loadRegistrations(tournamentId)) {
                    is AppResult.Success -> registrations = result.value
                    is AppResult.Failure -> if (error == null) error = result.error.toUiText()
                    null -> Unit
                }
            }
        }
    }

    // The first read shows what the device holds at once, and checks for changes right after.
    fun refresh(force: Boolean = false, first: Boolean = false) = scope.launch {
        loading = true
        error = null
        if (first) showCachedThenCheck { loadAll(force = false) } else loadAll(force)
        loading = false
    }

    /** Marks as paid the registrations of [emaIds], then loads them again. */
    fun markPaid(emaIds: List<String>, paid: Boolean = true) = scope.launch {
        accountBusy = true
        for (emaId in emaIds) {
            val result = presenter.setPaid(tournamentId, emaId, paid)
            if (result is AppResult.Failure) {
                error = result.error.toUiText()
                break
            }
        }
        (presenter.loadRegistrations(tournamentId) as? AppResult.Success)?.let { registrations = it.value }
        accountBusy = false
    }

    /**
     * Saves the typed emails first, then sends to the players whose email was saved or that had one already.
     * A refused email shows as the failed result of its player, and that player gets no send.
     */
    fun sendToPlayers(
        playerIds: List<Int>,
        emails: Map<Int, String>,
    ) = scope.launch {
        accountBusy = true
        accountError = null
        accountResults = emptyList()
        var refused = emptyList<PlayerAccountActionResult>()
        if (emails.isNotEmpty()) {
            when (val saved = presenter.saveEmails(tournamentId, emails.map { PlayerEmailItem(it.key, it.value) })) {
                is AppResult.Success -> refused = saved.value.filter { it.outcome == PlayerEmailOutcome.FAILED }.map { it.toFailedAction() }
                is AppResult.Failure -> {
                    accountError = saved.error.toUiText()
                    accountBusy = false
                    return@launch
                }
            }
        }
        val toSend = playerIds.filter { id -> refused.none { it.playerId == id } }
        if (toSend.isEmpty()) {
            accountResults = refused
            accountBusy = false
            return@launch
        }
        when (val result = presenter.sendToPlayers(tournamentId, toSend)) {
            is AppResult.Success -> {
                accountResults = refused + result.value
                refresh(force = true).join()
            }
            is AppResult.Failure -> accountError = result.error.toUiText()
        }
        accountBusy = false
    }

    /** Sets or clears the pending email of one slot. */
    fun saveSlotEmail(slotId: Int, email: String) {
        emailSlotId = null
        scope.launch {
            accountBusy = true
            when (val saved = presenter.saveEmails(tournamentId, listOf(PlayerEmailItem(slotId, email)))) {
                is AppResult.Success -> {
                    refresh(force = true).join()
                    saved.value.firstOrNull { it.outcome == PlayerEmailOutcome.FAILED }?.let { accountOutcome = it.toFailedAction().toOutcome() }
                }
                is AppResult.Failure -> accountOutcome = AccountOutcome(saved.error.toUiText(), isError = true)
            }
            accountBusy = false
        }
    }

    fun assign(slotId: Int, player: Player?) = scope.launch {
        savingId = slotId
        error = null
        when (val result = presenter.assignPlayer(tournamentId, slotId, player?.emaId)) {
            is AppResult.Success -> refresh(force = true)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        assignmentSlotId = null
        clearAssignmentSlotId = null
        savingId = null
    }

    fun saveSubstitution(slotId: Int, substitution: PlayerSubstitution?) = scope.launch {
        savingId = slotId
        error = null
        when (val result = presenter.setSubstitution(tournamentId, slotId, substitution)) {
            is AppResult.Success -> refresh(force = true)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        substitutionSlotId = null
        savingId = null
    }

    LaunchedEffect(tournamentId) { refresh(first = true) }
    val playersByEma = basePlayers.associateBy { it.emaId }
    val players = slots[tournamentId].orEmpty()

    fun exportIdCards(sheet: IdCardSheetLayout?) {
        val unassigned = players.filterNot { it.isAssigned }
        if (unassigned.isNotEmpty()) {
            error = UiText.of(Res.string.assign_all_before_id_cards)
            return
        }

        error = null
        val tournament = tournaments.firstOrNull { it.id == tournamentId }
        backgroundExports.start("id-cards:$tournamentId", UiText.of(Res.string.top_bar_id_cards)) {
            presenter.generateIdCards(tournamentId, sheet).map { content ->
                val baseName = tournament?.shortName?.ifBlank { tournament.name.take(10) } ?: "tournament"
                val year = tournament?.eventStartDate?.take(4)?.takeIf { it.all(Char::isDigit) }
                val fileName = generatedFileName(baseName, "id-cards", "pdf", Clock.System.now(), year = year)
                ExportFile(fileName, content, "application/pdf", saveIdCardsTitle)
            }
        }
    }

    val exportPlayers = rememberPlayersExport(tournamentId) { error = it }

    fun exportIdList() {
        val unassigned = players.filterNot { it.isAssigned }
        if (unassigned.isNotEmpty()) {
            error = UiText.of(Res.string.assign_all_before_id_list)
            return
        }

        error = null
        val tournament = tournaments.firstOrNull { it.id == tournamentId }
        backgroundExports.start("id-list:$tournamentId", UiText.of(Res.string.top_bar_id_list)) {
            presenter.generateIdList(tournamentId).map { content ->
                val baseName = tournament?.shortName?.ifBlank { tournament.name.take(10) } ?: "tournament"
                val year = tournament?.eventStartDate?.take(4)?.takeIf { it.all(Char::isDigit) }
                val fileName = generatedFileName(baseName, "id-list", "xlsx", Clock.System.now(), year = year)
                ExportFile(fileName, content, "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", saveIdListTitle)
            }
        }
    }

    val isTeamsTournament = tournaments.firstOrNull { it.id == tournamentId }?.isTeams == true
    val teamNamesById = remember(teams) { teams.associate { it.id to it.name } }
    // Each player's table in every round, in round order.
    val roundTablesByPlayerId = remember(tables) { roundTablesByPlayer(tables) }
    // The rounds of the tournament that have tables, for the strip of every row and the groups by table.
    val tableRounds = remember(tables) { tables.map { it.roundId }.distinct().sorted() }
    // The round whose tables the groups by table show: the one chosen with the arrows, or the one in play.
    var chosenTablesRound by rememberSaveable(tournamentId) { mutableStateOf<Int?>(null) }
    val tablesRound = chosenTablesRound?.takeIf { it in tableRounds } ?: remember(tables) { defaultTablesRound(tables) }
    val seats = remember(tables, tablesRound) { seatsOfRound(tables, tablesRound) }
    // The search still finds a player by a table number.
    val tableNumbersByPlayerId = remember(roundTablesByPlayerId) {
        roundTablesByPlayerId.mapValues { (_, roundTables) -> roundTables.joinToString(" · ") { it.tableId.toString() } }
    }
    val filteredPlayers = remember(players, playersByEma, teamNamesById, tableNumbersByPlayerId, countries, searchQuery) {
        val query = normalizeSearchText(searchQuery.trim())
        players.filter { slot ->
            val assigned = slot.assignedEmaId?.let(playersByEma::get)
            val name = assigned?.displayName.orEmpty()
            val country = assigned?.country.orEmpty()
            val team = teamNamesById[slot.team] ?: teamLabel(slot.team)
            val tablesForPlayer = tableNumbersByPlayerId[slot.id].orEmpty()
            val matchesSearch = query.isEmpty() ||
                listOf(
                    name,
                    assigned?.emaId.orEmpty(),
                    slot.email.orEmpty(),
                    slot.id.toString(),
                    team,
                    tablesForPlayer,
                    // The country matches by its code (ESP) or by its name (Spain).
                    country,
                    countries.firstOrNull { it.code.equals(country.trim(), ignoreCase = true) }?.name.orEmpty(),
                ).any { normalizeSearchText(it).contains(query) }
            matchesSearch
        }
    }
    val paidByEmaId = remember(registrations) { registrations?.registrations?.associate { it.emaId to it.paid } }
    // What the panel knows of every slot: its country (empty for a guest or an empty slot) and its payment.
    val allFacts = remember(players, playersByEma, paidByEmaId) {
        players.map { slot ->
            val assigned = slot.assignedEmaId?.let(playersByEma::get)
            PlayerFacts(
                slot = slot,
                country = assigned?.country.orEmpty().trim().uppercase().takeUnless { it == "EU" }.orEmpty(),
                paid = assigned?.emaId?.let { paidByEmaId?.get(it) },
            )
        }
    }
    val counts = remember(allFacts) { countPlayers(allFacts) }
    val grouping = groupingName?.let { name -> PlayersGrouping.entries.firstOrNull { it.name == name } }
        ?.takeUnless { (it == PlayersGrouping.TEAM && !isTeamsTournament) || (it == PlayersGrouping.TABLE && tableRounds.isEmpty()) }
        ?: if (isTeamsTournament) PlayersGrouping.TEAM else PlayersGrouping.NONE
    val searchedIds = remember(filteredPlayers) { filteredPlayers.map { it.id }.toSet() }
    val shownFacts = remember(allFacts, searchedIds, filters) { allFacts.filter { it.slot.id in searchedIds && filters.matches(it) } }
    val groups = remember(shownFacts, grouping, countries, seats) { groupPlayers(shownFacts, grouping, seats) { code -> countryNameOf(code, countries) } }
    val showGroupHeaders = grouping != PlayersGrouping.NONE
    // The players in the order of the list, the groups one after the other.
    val orderedPlayers = remember(groups) { groups.flatMap { group -> group.players.map { it.slot } } }
    val filteredPlayerIndexes = remember(players, orderedPlayers) {
        orderedPlayers.map { shown -> players.indexOfFirst { it.id == shown.id } }
    }
    // The item of the lazy list of each slot, after the headers of the groups.
    val lazyIndexBySlotId = remember(groups, showGroupHeaders) {
        buildMap {
            var index = 0
            groups.forEach { group ->
                if (showGroupHeaders) index++
                group.players.forEach { put(it.slot.id, index++) }
            }
        }
    }
    val flatPositionBySlotId = remember(orderedPlayers) { orderedPlayers.withIndex().associate { it.value.id to it.index } }
    LaunchedEffect(counts) {
        filters = filters.keepOnly(counts.teams.keys, counts.countries.keys)
    }
    LaunchedEffect(players) {
        val ids = players.map { it.id }.toSet()
        selectedIds = selectedIds.intersect(ids)
        if (detailSlotId != null && detailSlotId !in ids) detailSlotId = null
    }
    // Every EMA player shows in the search: one already in a place of the tournament, or disabled, shows greyed out
    // with the reason. Hidden, the search said "no match" and looked like the player was missing (Ernesto, 12-dic-2026).
    val slotIdByEma = remember(players) { players.mapNotNull { slot -> slot.assignedEmaId?.let { it to slot.id } }.toMap() }
    val assignmentSlot = assignmentSlotId?.let { id -> players.firstOrNull { it.id == id } }
    val clearAssignmentSlot = clearAssignmentSlotId?.let { id -> players.firstOrNull { it.id == id } }
    emailSlotId?.let { id -> players.firstOrNull { it.id == id } }?.let { slot ->
        SlotEmailDialog(
            playerName = slot.assignedEmaId?.let { emaId -> basePlayers.firstOrNull { it.emaId == emaId }?.displayName } ?: playerLabel(slot.id),
            currentEmail = slot.email,
            hasEmail = slot.hasEmail,
            confirmLabel = stringResource(Res.string.save),
            busy = accountBusy,
            onSave = { email -> saveSlotEmail(slot.id, email) },
            onRemove = { saveSlotEmail(slot.id, "") },
            onDismiss = { emailSlotId = null },
        )
    }
    if (accountBusy) SendingDialog()
    accountOutcome?.let { AccountOutcomeDialog(it, onDismiss = { accountOutcome = null }) }
    val assignFocusRequesters = remember(players.map { it.id }) { players.map { FocusRequester() } }
    val clearFocusRequesters = remember(players.map { it.id }) { players.map { FocusRequester() } }

    fun openAssignment(slotId: Int) {
        assignmentSearchQuery = ""
        assignmentFocusRestoreSlotId = slotId
        assignmentSlotId = slotId
    }

    // A substitution matters only after the first table has data.
    val tournamentStarted = tables.any { it.hasProgress }
    val currentTournament = tournaments.firstOrNull { it.id == tournamentId }
    val canChangePlayerCount = currentTournament != null &&
        adminStatus?.can(Permission.TOURNAMENT_CONFIGURE, currentTournament.permissions) == true
    val tournamentRounds = tables.map { it.roundId }.distinct().sorted()

    fun openClearAssignment(slotId: Int) {
        assignmentFocusRestoreSlotId = slotId
        clearAssignmentSlotId = slotId
    }

    suspend fun revealPlayerAction(index: Int) {
        // Wait for the web layout pass before reading or changing the list state.
        withFrameNanos { }
        val initialLayout = assignmentsListState.layoutInfo
        val initialVisibleItems = initialLayout.visibleItemsInfo
        val initialTarget = initialVisibleItems.firstOrNull { it.index == index }

        when {
            initialTarget != null -> {
                val scrollDistance = when {
                    initialTarget.offset < initialLayout.viewportStartOffset -> {
                        initialTarget.offset - initialLayout.viewportStartOffset
                    }
                    initialTarget.offset + initialTarget.size > initialLayout.viewportEndOffset -> {
                        initialTarget.offset + initialTarget.size - initialLayout.viewportEndOffset
                    }
                    else -> 0
                }
                if (scrollDistance != 0) assignmentsListState.scrollBy(scrollDistance.toFloat())
            }
            index < assignmentsListState.firstVisibleItemIndex -> {
                assignmentsListState.scrollToItem(index)
            }
            initialVisibleItems.isNotEmpty() -> {
                val visibleItemCount = initialVisibleItems.last().index - initialVisibleItems.first().index + 1
                val firstItemToShow = (index - visibleItemCount + 1).coerceAtLeast(0)
                assignmentsListState.scrollToItem(firstItemToShow)
                withFrameNanos { }

                val updatedLayout = assignmentsListState.layoutInfo
                val updatedTarget = updatedLayout.visibleItemsInfo.firstOrNull { it.index == index }
                if (updatedTarget != null) {
                    val overflow = updatedTarget.offset + updatedTarget.size - updatedLayout.viewportEndOffset
                    if (overflow > 0) assignmentsListState.scrollBy(overflow.toFloat())
                }
            }
            else -> assignmentsListState.scrollToItem(index)
        }
        withFrameNanos { }
    }

    fun requestPlayerActionFocus(index: Int) {
        if (index !in players.indices) return
        val lazyIndex = lazyIndexBySlotId[players[index].id] ?: return
        scope.launch {
            revealPlayerAction(lazyIndex)
            if (players[index].isAssigned) {
                clearFocusRequesters[index].requestFocus()
            } else {
                assignFocusRequesters[index].requestFocus()
            }
        }
    }

    LaunchedEffect(loading, players) {
        if (initialAssignmentScrollPending && !loading && players.isNotEmpty()) {
            val firstUnassignedIndex = players.indexOfFirst { !it.isAssigned }
            val initialFocusIndex = firstUnassignedIndex.takeIf { it >= 0 } ?: 0
            revealPlayerAction(lazyIndexBySlotId[players[initialFocusIndex].id] ?: 0)
            if (!players[initialFocusIndex].isAssigned) {
                assignFocusRequesters[initialFocusIndex].requestFocus()
            } else {
                clearFocusRequesters[initialFocusIndex].requestFocus()
            }
            initialAssignmentScrollPending = false
        }
    }

    LaunchedEffect(assignmentSlotId, clearAssignmentSlotId, loading, savingId, players.map { it.id }) {
        val slotId = assignmentFocusRestoreSlotId
        if (
            assignmentSlotId == null &&
            clearAssignmentSlotId == null &&
            !loading &&
            savingId == null &&
            slotId != null
        ) {
            assignmentFocusRestoreSlotId = null
            val index = players.indexOfFirst { it.id == slotId }
            requestPlayerActionFocus(index)
        }
    }

    if (assignmentSlot != null) {
        AssignEmaPlayerDialog(
            slotId = assignmentSlot.id,
            players = basePlayers,
            slotIdByEma = slotIdByEma,
            searchQuery = assignmentSearchQuery,
            onSearchQueryChange = { assignmentSearchQuery = it },
            onAssign = { player -> assign(assignmentSlot.id, player) },
            onDismiss = { assignmentSlotId = null },
        )
    }

    val substitutionSlot = substitutionSlotId?.let { id -> players.firstOrNull { it.id == id } }
    if (substitutionSlot != null) {
        val assigned = substitutionSlot.assignedEmaId?.let(playersByEma::get)
        val firstOpenRound = tournamentRounds.firstOrNull { round ->
            tables.none { it.roundId == round && substitutionSlot.id in it.playerIds && it.isCompleted }
        } ?: tournamentRounds.lastOrNull() ?: 1
        PlayerSubstitutionDialog(
            playerName = assigned?.displayName ?: playerLabel(substitutionSlot.id).lowercase(),
            current = substitutionSlot.substitution,
            rounds = tournamentRounds,
            defaultRound = firstOpenRound,
            busy = savingId != null,
            onSave = { saveSubstitution(substitutionSlot.id, it) },
            onRemove = { saveSubstitution(substitutionSlot.id, null) },
            onDismiss = { substitutionSlotId = null },
        )
    }

    if (clearAssignmentSlot != null) {
        ClearAssignmentDialog(
            slotId = clearAssignmentSlot.id,
            assignedName = clearAssignmentSlot.assignedEmaId?.let(playersByEma::get)?.displayName,
            saving = savingId != null,
            onConfirm = { assign(clearAssignmentSlot.id, null) },
            onDismiss = { clearAssignmentSlotId = null },
        )
    }

    val showPayment = registrations != null
    val currency = registrations?.settings?.currency ?: DEFAULT_REGISTRATION_CURRENCY
    // Once the tournament has started, only an admin changes a payment.
    val statusNow = adminStatus
    val mayChangePayments = when {
        currentTournament == null || statusNow == null -> false
        tournamentStarted && !statusNow.isAdminOf(currentTournament.organizerIds) -> false
        else -> statusNow.can(Permission.TOURNAMENT_PLAYER_EMAILS, currentTournament.permissions)
    }
    val canMarkPaid = showPayment && mayChangePayments
    val nameOfSlot: (TournamentPlayer) -> String = { slot ->
        slot.assignedEmaId?.let(playersByEma::get)?.displayName ?: playerLabel(slot.id)
    }
    val currentRound = remember(tables) { tables.filter { it.hasProgress && !it.isCompleted }.maxOfOrNull { it.roundId } }
    val actionsEnabled = !loading && savingId == null && !accountBusy

    fun detailOf(slot: TournamentPlayer): PlayerDetailData {
        val assigned = slot.assignedEmaId?.let(playersByEma::get)
        return PlayerDetailData(
            slot = slot,
            player = assigned,
            teamName = if (isTeamsTournament) teamNamesById[slot.team]?.ifBlank { null } ?: teamLabel(slot.team) else null,
            teammates = if (isTeamsTournament) players.filter { it.team == slot.team && it.id != slot.id && it.isAssigned }.map(nameOfSlot) else emptyList(),
            registration = assigned?.emaId?.let { emaId -> registrations?.registrations?.firstOrNull { it.emaId == emaId } },
            extras = registrations?.settings?.extras.orEmpty(),
            currency = currency,
            roundTables = roundTablesByPlayerId[slot.id].orEmpty(),
            currentRound = currentRound,
            rivals = roundTablesByPlayerId[slot.id].orEmpty().flatMap { it.rivalIds }.distinct().associateWith { id ->
                val rival = players.firstOrNull { it.id == id }?.assignedEmaId?.let(playersByEma::get)
                (rival?.displayName ?: playerLabel(id)) to rival?.country.orEmpty()
            },
        )
    }

    fun detailActionsOf(slot: TournamentPlayer): PlayerDetailActions {
        val state = slot.accountState()
        val accountUid = slot.accountUid
        val emaId = slot.assignedEmaId
        return PlayerDetailActions(
            onAssign = { openAssignment(slot.id) },
            onClear = if (slot.isAssigned && !tournamentStarted) ({ openClearAssignment(slot.id) }) else null,
            onEditEmail = if (slot.isAssigned && !slot.hasAccount) ({ emailSlotId = slot.id }) else null,
            onEditAccount = if (canEditAccounts && slot.hasAccount && accountUid != null) navController.opening(UsersRoute(editUid = accountUid)) else null,
            onSend = if (state != SlotAccountState.NOT_ASSIGNED) ({ sendPlan = planSend(listOf(slot)) }) else null,
            onPaidChange = if (canMarkPaid && emaId != null) ({ paid -> markPaid(listOf(emaId), paid) }) else null,
            onEditTeam = if (isTeamsTournament) ({ editingTeamId = slot.team }) else null,
            // A person who left during the tournament plays no more rounds: nobody substitutes them.
            onSubstitute = if (tournamentStarted && slot.isAssigned && slot.withdrawal == null) ({ substitutionSlotId = slot.id }) else null,
        )
    }

    sendPlan?.let { plan ->
        PlayersSendConfirmDialog(
            plan = plan,
            busy = accountBusy,
            onConfirm = {
                sendPlan = null
                selectedIds = emptySet()
                if (plan.needEmail.isEmpty()) {
                    sendSummaryOpen = true
                    sendToPlayers(plan.playerIds, emails = emptyMap())
                } else {
                    missingEmailsPlan = plan
                }
            },
            onDismiss = { sendPlan = null },
        )
    }
    // The players without account nor email get their email typed here; a player left blank gets nothing.
    missingEmailsPlan?.let { plan ->
        MissingEmailsDialog(
            players = plan.needEmail,
            nameOf = nameOfSlot,
            busy = accountBusy,
            confirmLabel = stringResource(Res.string.send_count_label),
            onConfirm = { emails ->
                missingEmailsPlan = null
                sendSummaryOpen = true
                sendToPlayers(plan.playerIds + plan.needEmail.map { it.id }.filter { it in emails }, emails = emails)
            },
            onDismiss = { missingEmailsPlan = null },
        )
    }
    if (sendSummaryOpen && !accountBusy) {
        accountError?.let {
            AppErrorDialog(message = it, onDismiss = {
                accountError = null
                sendSummaryOpen = false
            })
        }
        if (accountError == null && accountResults.isNotEmpty()) {
            SendSummaryDialog(
                results = accountResults,
                nameOf = { id -> players.firstOrNull { it.id == id }?.let(nameOfSlot) ?: playerLabel(id) },
                onDismiss = {
                    accountResults = emptyList()
                    sendSummaryOpen = false
                },
            )
        }
    }

    editingTeamId?.let { id -> teams.firstOrNull { it.id == id } }?.let { team ->
        TeamEditorDialog(
            team = team,
            teams = teams,
            slots = players,
            basePlayers = basePlayers,
            assignmentsLocked = tournamentStarted,
            saving = savingId != null,
            onSave = { name, emaIds ->
                scope.launch {
                    savingId = team.playerIds.firstOrNull() ?: -1
                    error = null
                    when (val result = presenter.updateTeam(tournamentId, team.id, name, emaIds)) {
                        is AppResult.Success -> {
                            editingTeamId = null
                            refresh(force = true).join()
                        }
                        is AppResult.Failure -> error = result.error.toUiText()
                    }
                    savingId = null
                }
            },
            onDismiss = { editingTeamId = null },
        )
    }

    val compactLayout = LocalCompactLayout.current
    if (filtersOpen) {
        PlayersFullPage(
            name = "PlayersFilters",
            title = stringResource(Res.string.players_filters),
            onBack = { filtersOpen = false },
            bottomBar = {
                Button(onClick = { filtersOpen = false }, modifier = Modifier.fillMaxWidth()) {
                    ButtonText(stringResource(Res.string.players_show_n, shownFacts.size))
                }
            },
        ) {
            PlayersFilterPanel(
                grouping = grouping,
                onGroupingChange = { groupingName = it.name },
                filters = filters,
                onFiltersChange = { filters = it },
                counts = counts,
                teams = teams,
                showTeams = isTeamsTournament,
                showPayment = showPayment,
                currency = currency,
                countries = countries,
                modifier = Modifier.padding(bottom = 16.dp),
                showTables = tableRounds.isNotEmpty(),
            )
        }
    }

    AppScaffold(
        // Pulling the list down loads it again from the server (Android, iOS and the web on a touch screen).
        pullToRefresh = rememberPullToRefresh { refresh(force = true).join() },
        title = stringResource(Res.string.tournament_players),
        subtitle = tournaments.firstOrNull { it.id == tournamentId }?.name?.ifBlank { null },
        shortSubtitle = tournaments.firstOrNull { it.id == tournamentId }?.shortName,
        isLoading = loading || savingId != null,
        showBackgroundLogo = loading && players.isEmpty(),
        contentLoading = loading && players.isEmpty(),
        onBack = { navController.popBackStack() },
        // The cards and the list to print, the teams and the invitations, left of the title. On a phone they go first in the menu.
        leadingActions = {
            AppTopBarActions(
                onIdCards = { idCardsDialogOpen = true },
                onIdList = ::exportIdList,
                onTeams = if (isTeamsTournament) {
                    navController.opening(TeamsRoute(tournamentId))
                } else {
                    null
                },
                // A tournament that had registrations keeps them after the draw, for the payments and the extra options.
                onRegistrations = currentTournament
                    ?.takeIf { it.registration != null && adminStatus?.can(Permission.TOURNAMENT_PLAYER_EMAILS, it.permissions) == true }
                    ?.let { navController.opening(RegistrationsRoute(tournamentId = tournamentId)) },
            )
        },
        actions = {
            AppTopBarActions(
                onImportPlayers = { importDialogOpen = true },
                importLocked = tournamentStarted,
                onExportPlayers = exportPlayers,
                onPlayerCount = currentTournament?.takeIf { canChangePlayerCount }?.let {
                    navController.opening(PlayerCountRoute(tournamentId = tournamentId, started = tournamentStarted))
                },
                // During the tournament people can still leave, while some round has no table data yet.
                playerCountLocked = currentTournament?.let { PlayerCountRules.blockerOf(it, PlayerCountRules.firstRoundToDraw(tables)) } != null,
            )
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // A wide window shows the panel of the groups and the filters at the left, and the details at the right.
            val showPanel = !compactLayout && maxWidth >= PlayersPanelMinWidth
            val detailBeside = !compactLayout && maxWidth >= PlayersDetailBesideMinWidth
            val detailSlot = detailSlotId?.let { id -> players.firstOrNull { it.id == id } }
            // The tables on the second line of each row fold away while the details are open beside the list, and come back
            // when they close; the button above the list folds or unfolds them by hand (Ernesto, 30-nov-2026).
            val detailOpenBeside = detailSlot != null && detailBeside
            var tablesFolded by remember(tournamentId) { mutableStateOf(detailOpenBeside) }
            LaunchedEffect(detailOpenBeside) { tablesFolded = detailOpenBeside }
            if (detailSlot != null && !detailBeside) {
                PlayersFullPage(
                    name = "PlayerDetail",
                    title = playerLabel(detailSlot.id),
                    subtitle = currentTournament?.name?.ifBlank { null },
                    onBack = { detailSlotId = null },
                    scrolls = false,
                ) {
                    PlayerDetailContent(data = detailOf(detailSlot), actions = detailActionsOf(detailSlot), enabled = actionsEnabled)
                }
            }
            Row(Modifier.fillMaxSize()) {
                if (showPanel && players.isNotEmpty()) {
                    ScrollableColumnWithScrollbar(
                        state = rememberScrollState(),
                        modifier = Modifier.width(PlayersPanelWidth).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
                    ) {
                        // With the panel at the left, the search of the list goes on top of it (Ernesto, 2026-12-02).
                        AdminSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            onClear = { searchFocusRequester.requestFocusIfAttached() },
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 16.dp, end = 16.dp),
                            fieldModifier = Modifier.focusRequester(searchFocusRequester),
                        )
                        PlayersFilterPanel(
                            grouping = grouping,
                            onGroupingChange = { groupingName = it.name },
                            filters = filters,
                            onFiltersChange = { filters = it },
                            counts = counts,
                            teams = teams,
                            showTeams = isTeamsTournament,
                            showPayment = showPayment,
                            currency = currency,
                            countries = countries,
                            showTables = tableRounds.isNotEmpty(),
                        )
                    }
                    VerticalDivider()
                }
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    // The search hides when the list scrolls down and shows when it scrolls up.
                    HideOnScrollArea {
                        ScreenColumn(maxWidth = 1400.dp, contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            ShowTabsAtTop(assignmentsListState)
                            error?.let {
                                AppErrorDialog(
                                    message = it,
                                    onDismiss = { error = null },
                                )
                            }
                            if (importDialogOpen) {
                                PlayerImportDialog(
                                    tournamentId = tournamentId,
                                    playerNameOf = { emaId -> playersByEma[emaId]?.displayName },
                                    onChanged = { refresh(force = true) },
                                    onDismiss = { importDialogOpen = false },
                                )
                            }
                            if (idCardsDialogOpen) {
                                // The names of the staff saved the last time fill the dialog when they arrive.
                                var savedStaffNames by remember { mutableStateOf(emptyList<String>()) }
                                var staffCandidates by remember { mutableStateOf(emptyList<IdCardStaffCandidate>()) }
                                LaunchedEffect(tournamentId) {
                                    (presenter.loadIdCardStaffNames(tournamentId) as? AppResult.Success)?.let { savedStaffNames = it.value }
                                }
                                LaunchedEffect(tournamentId) {
                                    (presenter.loadIdCardStaffCandidates(tournamentId) as? AppResult.Success)?.let { staffCandidates = it.value }
                                }
                                IdCardsExportDialog(
                                    savedStaffNames = savedStaffNames,
                                    staffCandidates = staffCandidates,
                                    onExport = { sheet ->
                                        idCardsDialogOpen = false
                                        exportIdCards(sheet)
                                    },
                                    onDismiss = { idCardsDialogOpen = false },
                                )
                            }
                            // The gap under the search hides with it (HideOnScrollTabs), so the section adds none.
                            SectionCard(container = false, verticalSpacing = 0.dp) {
                                if (players.isNotEmpty() && !showPanel) {
                                    HideOnScrollTabs(spaceBelow = MtsTheme.spacing.md) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                                            AdminSearchField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                onClear = { searchFocusRequester.requestFocusIfAttached() },
                                                modifier = Modifier.weight(1f),
                                                fieldModifier = Modifier.focusRequester(searchFocusRequester),
                                            )
                                            // Without the panel, the groups and the filters open over the whole screen.
                                            OutlinedButton(onClick = { filtersOpen = true }) {
                                                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
                                                ButtonText(
                                                    if (filters.isEmpty) stringResource(Res.string.players_filters) else stringResource(Res.string.players_filters_count, filters.activeCount),
                                                    Modifier.padding(start = 8.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (players.isEmpty() && !loading) {
                                    AppEmptyState(Icons.Default.People, stringResource(Res.string.no_players_yet), stringResource(Res.string.no_generated_players), Modifier.padding(bottom = MtsTheme.spacing.md), compact = true)
                                }
                                if (players.isNotEmpty() && orderedPlayers.isEmpty() && !loading) {
                                    AppEmptyState(Icons.Default.Search, stringResource(Res.string.no_matches), stringResource(Res.string.no_tournament_players_match), Modifier.padding(bottom = MtsTheme.spacing.md), compact = true)
                                }
                                val compact = compactLayout
                                // Account and Paid take only the width of their titles, so the tables get the rest (Ernesto, 30-nov-2026).
                                val accountColumnWidth = headerWidth(stringResource(Res.string.account))
                                val paidColumnWidth = headerWidth(stringResource(Res.string.reg_paid))
                                // The last column holds only the menu, unless a shown player waits for the Assign button.
                                val actionColumnWidth = if (orderedPlayers.any { !it.isAssigned }) TournamentPlayerActionColumnWidth else PlayersMenuColumnWidth
                                val fontScale = LocalDensity.current.fontScale
                                BoxWithConstraints(Modifier.fillMaxWidth()) {
                                    // The tables of every round go beside the name when they fit, and under it when they do not.
                                    val stripBeside = !compact &&
                                        tableRounds.isNotEmpty() &&
                                        maxWidth - playerRoundsStripWidth(tableRounds.size, fontScale) - accountColumnWidth -
                                        (if (showPayment) paidColumnWidth + 12.dp else 0.dp) - actionColumnWidth >= PlayersRowWithoutStripMinWidth
                                    // With room to spare, Player and Tables share it in halves, so the gaps on both sides
                                    // of the tables look alike (Ernesto, 30-nov-2026).
                                    val byTable = grouping == PlayersGrouping.TABLE
                                    val columnCount = 7 + (if (byTable) 1 else 0) + (if (showPayment) 1 else 0)
                                    val fixedWidth = 24.dp + 40.dp + PlayersIdColumnWidth.withTextScale() + (if (byTable) 20.dp.withTextScale() else 0.dp) +
                                        tournamentPlayerLeadingWidth() + accountColumnWidth + (if (showPayment) paidColumnWidth else 0.dp) +
                                        actionColumnWidth + 12.dp * (columnCount - 1)
                                    val tablesColumnWidth = maxOf(playerRoundsStripWidth(tableRounds.size, fontScale), (maxWidth - fixedWidth) / 2)
                                    // Only the tables on a second line fold: beside the name they take no room of their own.
                                    val tablesOnSecondLine = !stripBeside && tableRounds.isNotEmpty() && orderedPlayers.isNotEmpty()
                                    Column(Modifier.fillMaxWidth()) {
                                        // The groups by table show the tables of one round, chosen in tabs on top of the list, as
                                        // in the tournament (Ernesto, 2026-12-14).
                                        if (grouping == PlayersGrouping.TABLE && tablesRound != null) {
                                            TablesRoundSelector(
                                                round = tablesRound,
                                                rounds = tableRounds,
                                                inPlayRound = currentRound,
                                                onRoundChange = { chosenTablesRound = it },
                                            )
                                        }
                                        if (orderedPlayers.isNotEmpty() || (grouping == PlayersGrouping.TABLE && tablesRound != null)) {
                                            FlowRow(
                                                Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                itemVerticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                if (orderedPlayers.isNotEmpty()) {
                                                    // The box selects every player that the list shows; the count says how many it shows,
                                                    // and after a "·" how many are selected (Ernesto, 2026-12-02).
                                                    // The dot goes with the count, so a folded line never starts with it (16-dic-2026).
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        SelectShownCheckbox(
                                                            shownCount = orderedPlayers.size,
                                                            selectedCount = orderedPlayers.count { it.id in selectedIds },
                                                            enabled = actionsEnabled,
                                                            onSelectAllShown = { selectedIds = selectedIds + orderedPlayers.map { it.id } },
                                                            onClear = { selectedIds = selectedIds - orderedPlayers.map { it.id }.toSet() },
                                                            label = stringResource(Res.string.players_count_shown, orderedPlayers.size),
                                                        )
                                                        Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Text(stringResource(Res.string.selected_count, selectedIds.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Spacer(Modifier.weight(1f))
                                                if (tablesOnSecondLine) {
                                                    TextButton(
                                                        onClick = { tablesFolded = !tablesFolded },
                                                        modifier = Modifier.testTag(PlayersFoldTablesTag),
                                                    ) {
                                                        Icon(
                                                            if (tablesFolded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(18.dp.withTextScale()),
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        ButtonText(stringResource(if (tablesFolded) Res.string.players_show_tables else Res.string.players_hide_tables))
                                                    }
                                                }
                                                // The actions on the selected players, at the end of the line as in Users. A phone has no
                                                // room for them while nothing is selected.
                                                if (orderedPlayers.isNotEmpty() && (!compact || selectedIds.isNotEmpty())) {
                                                    val selectedSlots = players.filter { it.id in selectedIds }
                                                    val plan = planSend(selectedSlots)
                                                    val unpaidEmaIds = selectedSlots.mapNotNull { slot -> slot.assignedEmaId?.takeIf { paidByEmaId?.get(it) == false } }
                                                    PlayersBulkActions(
                                                        unpaidCount = unpaidEmaIds.size,
                                                        plan = plan,
                                                        busy = !actionsEnabled,
                                                        onInvite = { sendPlan = plan.onlyInvitations() },
                                                        onRemind = { sendPlan = plan.onlyReminders() },
                                                        onMarkPaid = if (canMarkPaid && showPayment) ({ markPaid(unpaidEmaIds) }) else null,
                                                    )
                                                }
                                            }
                                        }
                                        // The titles of the columns stay above the list while it scrolls. A phone has no room for them.
                                        if (!compact && orderedPlayers.isNotEmpty()) {
                                            // The checkbox above keeps an empty band around its box: sm more over the line
                                            // keeps it in the middle (Ernesto, 14-dic-2026: always symmetric).
                                            DataTableDivider(Modifier.padding(top = if (LocalDensity.current.fontScale >= HUGE_LETTERS) MtsTheme.spacing.lg else MtsTheme.spacing.sm))
                                            Row(
                                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Spacer(Modifier.width(40.dp))
                                                TournamentPlayerHeader(stringResource(Res.string.id), Modifier.width(PlayersIdColumnWidth.withTextScale()))
                                                if (grouping == PlayersGrouping.TABLE) Spacer(Modifier.width(20.dp.withTextScale()))
                                                Spacer(Modifier.width(tournamentPlayerLeadingWidth()))
                                                TournamentPlayerHeader(stringResource(Res.string.player), Modifier.weight(1f), TextAlign.Start)
                                                if (stripBeside) {
                                                    TournamentPlayerHeader(stringResource(Res.string.tables), Modifier.width(tablesColumnWidth), TextAlign.Start)
                                                }
                                                TournamentPlayerHeader(stringResource(Res.string.account), Modifier.width(accountColumnWidth))
                                                if (showPayment) TournamentPlayerHeader(stringResource(Res.string.reg_paid), Modifier.width(paidColumnWidth))
                                                Spacer(Modifier.width(actionColumnWidth))
                                            }
                                        }
                                        // The titles above end close to their letters while the first row (a team, a table)
                                        // keeps more room over its own: sm more above. On a phone the switch above ends in the
                                        // empty band of its touch area: xs more below (Ernesto, 14-dic-2026: always symmetric).
                                        val titlesShown = !compact && orderedPlayers.isNotEmpty()
                                        DataTableDivider(
                                            Modifier.padding(
                                                // On a phone with players selected, the filled buttons of the selection
                                                // end at their edge, right over the line: lg more above.
                                                top = when {
                                                    titlesShown -> MtsTheme.spacing.sm
                                                    compact && selectedIds.isNotEmpty() -> MtsTheme.spacing.lg
                                                    else -> 0.dp
                                                },
                                                // A group starts with its header band, which sits right under the line: the
                                                // button above ends in its touch area, so lg + xs keeps the line in the middle.
                                                bottom = when {
                                                    titlesShown -> 0.dp
                                                    showGroupHeaders -> MtsTheme.spacing.lg + MtsTheme.spacing.xs
                                                    else -> MtsTheme.spacing.xs
                                                },
                                            ),
                                        )
                                        // No bottom margin on the screen: the list reaches the bottom of the window.
                                        LazyColumnWithScrollbar(
                                            state = assignmentsListState,
                                            // The list reaches the edges of the window, so its shadows take the whole width; the margins go inside.
                                            scrollbar = MtsScrollbar.Overlay,
                                            modifier = Modifier.weight(1f, fill = false).screenFullBleed(),
                                            // Room under the last row for the bar of the selection.
                                            contentPadding = screenListPadding(bottom = if (selectedIds.isEmpty()) 24.dp else 96.dp),
                                        ) {
                                            groups.forEach { group ->
                                                if (showGroupHeaders) {
                                                    stickyHeader(key = "header-${group.key}") {
                                                        PlayersGroupHeader(
                                                            group = group,
                                                            title = when {
                                                                group.teamId != null -> teamNamesById[group.teamId]?.ifBlank { null } ?: teamLabel(group.teamId)
                                                                group.tableId == 0 -> stringResource(Res.string.players_without_table)
                                                                group.tableId != null -> stringResource(Res.string.players_table_n, group.tableId)
                                                                else -> countryNameOf(group.country.orEmpty(), countries)
                                                            },
                                                            count = group.players.size,
                                                            onEditTeam = if (group.teamId != null && actionsEnabled) ({ editingTeamId = group.teamId }) else null,
                                                            status = group.tableId?.let { id -> tables.firstOrNull { it.roundId == tablesRound && it.tableId == id } }?.let { table ->
                                                                stringResource(
                                                                    when (table.state) {
                                                                        RoundTableState.DONE -> Res.string.table_done
                                                                        RoundTableState.IN_PLAY -> Res.string.round_control_table_in_play
                                                                        RoundTableState.PENDING -> Res.string.round_control_not_started
                                                                    },
                                                                )
                                                            },
                                                        )
                                                    }
                                                }
                                                items(group.players, key = { it.slot.id }) { facts ->
                                                    ListItemMotion {
                                                        val slot = facts.slot
                                                        val index = flatPositionBySlotId[slot.id] ?: 0
                                                        val assigned = slot.assignedEmaId?.let(playersByEma::get)
                                                        val playerName = assigned?.displayName
                                                        val roundTables = roundTablesByPlayerId[slot.id].orEmpty()
                                                        val state = slot.accountState()
                                                        val selected = slot.id in selectedIds
                                                        DataTableRow(
                                                            // A slot with a player opens its details; an empty slot opens the search of its player.
                                                            onClick = if (slot.isAssigned) ({ detailSlotId = slot.id }) else ({ openAssignment(slot.id) }),
                                                            clickFocusable = false,
                                                            highlighted = detailSlotId == slot.id || selected,
                                                            // A phone keeps the room for the name.
                                                            horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 12.dp),
                                                            // At huge letters the name on top keeps a tall empty band over its letters, while the last line ends right
                                                            // on its own: xs + xxs more under it keeps the line between the rows in the middle.
                                                            contentPadding = PaddingValues(
                                                                start = if (compact) 4.dp else 12.dp,
                                                                end = if (compact) 4.dp else 12.dp,
                                                                top = 8.dp,
                                                                bottom = if (!compact && LocalDensity.current.fontScale >= HUGE_LETTERS) 8.dp + MtsTheme.spacing.xs + MtsTheme.spacing.xxs else 8.dp,
                                                            ),
                                                            // Without room beside the name, the tables of every round go on a second line, under the name,
                                                            // inside the row: its hover, its highlight and its click cover them too (Ernesto, 30-nov-2026).
                                                            // The word Tables before them says what the numbers are.
                                                            footer = if (roundTables.isNotEmpty() && !stripBeside && !tablesFolded) {
                                                                {
                                                                    val stripStart = if (compact) PlayersStripStartCompact else PlayersStripStart
                                                                    Row(
                                                                        // The next row starts with the empty band of its checkbox and photo: lg under the tables keeps
                                                                        // the line between the rows in the middle (Ernesto, 14-dic-2026: always symmetric).
                                                                        Modifier.fillMaxWidth().padding(end = 8.dp, bottom = if (bigLetters()) MtsTheme.spacing.lg + MtsTheme.spacing.xs else MtsTheme.spacing.lg),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        Text(
                                                                            stringResource(Res.string.tables),
                                                                            style = MaterialTheme.typography.labelMedium.emphasized(),
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                            textAlign = TextAlign.End,
                                                                            // Never cut: with a big text the word takes the room it needs
                                                                            // and the strip starts after it (Ernesto, 2026-12-12).
                                                                            maxLines = 1,
                                                                            softWrap = false,
                                                                            modifier = Modifier.widthIn(min = stripStart - 8.dp).padding(start = 8.dp, end = 8.dp),
                                                                        )
                                                                        Spacer(Modifier.width(8.dp))
                                                                        PlayerRoundsStrip(
                                                                            rounds = tableRounds,
                                                                            roundTables = roundTables,
                                                                            currentRound = currentRound,
                                                                            modifier = Modifier.weight(1f),
                                                                        )
                                                                    }
                                                                }
                                                            } else {
                                                                null
                                                            },
                                                        ) {
                                                            val selectDescription = stringResource(Res.string.players_select_player, playerName ?: playerLabel(slot.id))
                                                            Box(
                                                                Modifier
                                                                    .size(40.dp)
                                                                    .clip(CircleShape)
                                                                    .toggleable(
                                                                        value = selected,
                                                                        enabled = actionsEnabled,
                                                                        role = Role.Checkbox,
                                                                        onValueChange = { on -> selectedIds = selectedIds.toggle(slot.id, on) },
                                                                    )
                                                                    .semantics { contentDescription = selectDescription },
                                                                contentAlignment = Alignment.Center,
                                                            ) { Checkbox(checked = selected, onCheckedChange = null, enabled = actionsEnabled) }
                                                            if (!compact) {
                                                                Text(
                                                                    text = slot.id.toString(),
                                                                    modifier = Modifier.width(PlayersIdColumnWidth.withTextScale()),
                                                                    textAlign = TextAlign.Center,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    style = LocalTextStyle.current.emphasized(),
                                                                )
                                                            }
                                                            // In the groups by table, the wind of the seat of the player.
                                                            if (grouping == PlayersGrouping.TABLE) {
                                                                seats[slot.id]?.seat?.let { seat -> SeatWindIcons.getOrNull(seat) }?.let { wind ->
                                                                    Image(
                                                                        painter = painterResource(wind),
                                                                        contentDescription = null,
                                                                        modifier = Modifier.size(20.dp.withTextScale()),
                                                                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurfaceVariant),
                                                                    )
                                                                }
                                                            }
                                                            TournamentPlayerPhoto(
                                                                photoUrl = assigned?.publicPhotoUrl,
                                                                playerName = playerName.orEmpty(),
                                                                columnWidth = tournamentPlayerLeadingWidth(),
                                                                size = TournamentPlayerPhotoSize.photoWithTextScale(),
                                                            )
                                                            // The name, and under it the flag, the EMA number and what else matters.
                                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                Text(
                                                                    text = (assigned?.let { "${it.firstName.trim()} ${it.lastName.trim()}" } ?: stringResource(Res.string.not_assigned)) +
                                                                        (slot.withdrawal?.let { " (${it.label()})" } ?: slot.substitution?.let { " (${it.label()})" } ?: ""),
                                                                    style = MaterialTheme.typography.bodyLarge,
                                                                    color = if (assigned == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                                                    textDecoration = if (slot.struckThrough) TextDecoration.LineThrough else null,
                                                                    maxLines = 2,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                )
                                                                // The warning goes to the next line when it does not fit: beside the
                                                                // number it cut the EMA number in two (UX review 12-dic-2026).
                                                                // Each part whole on its line: the flag with the number of the player, «EMA»
                                                                // with its number, the team. With big letters a part goes whole to the next
                                                                // line, never a flag alone or «EMA» apart from its number (Ernesto, 15-dic-2026).
                                                                val parts = listOfNotNull(
                                                                    if (compact) "#${slot.id}" else null,
                                                                    assigned?.emaId?.let { "EMA $it" },
                                                                    if (isTeamsTournament && grouping != PlayersGrouping.TEAM) teamNamesById[slot.team]?.ifBlank { null } ?: teamLabel(slot.team) else null,
                                                                )
                                                                // No « · » between the parts: one that went to the next line started with it.
                                                                FlowRow(
                                                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                                                    itemVerticalAlignment = Alignment.CenterVertically,
                                                                ) {
                                                                    val partStyle = MaterialTheme.typography.bodySmall
                                                                    val partColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                                        if (assigned != null) CountryFlag(code = facts.country, width = 16.dp)
                                                                        parts.firstOrNull()?.let { Text(it, style = partStyle, color = partColor, maxLines = 1, softWrap = false) }
                                                                    }
                                                                    parts.drop(1).forEach { part ->
                                                                        // The team may need two lines with a big text; the numbers never break.
                                                                        Text(part, style = partStyle, color = partColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                                                    }
                                                                    if (state == SlotAccountState.NO_EMAIL) {
                                                                        Text(
                                                                            stringResource(Res.string.no_email_warning),
                                                                            style = MaterialTheme.typography.bodySmall.emphasized(),
                                                                            color = MaterialTheme.colorScheme.error,
                                                                            maxLines = 1,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                            // Fixed widths, so every column lines up under its title.
                                                            if (stripBeside) {
                                                                Box(Modifier.width(tablesColumnWidth)) {
                                                                    if (roundTables.isNotEmpty()) {
                                                                        PlayerRoundsStrip(rounds = tableRounds, roundTables = roundTables, currentRound = currentRound)
                                                                    }
                                                                }
                                                            }
                                                            Box(Modifier.width(if (compact) 24.dp else accountColumnWidth), contentAlignment = Alignment.Center) {
                                                                if (state != SlotAccountState.NOT_ASSIGNED) {
                                                                    Icon(
                                                                        state.icon(),
                                                                        contentDescription = stringResource(state.label()),
                                                                        tint = state.tint(),
                                                                        modifier = Modifier.size(20.dp.withTextScale()),
                                                                    )
                                                                }
                                                            }
                                                            if (showPayment) {
                                                                Box(Modifier.width(if (compact) 24.dp else paidColumnWidth), contentAlignment = Alignment.Center) {
                                                                    if (facts.paid == false) NotPaidMark(stringResource(Res.string.players_not_paid), currency)
                                                                }
                                                            }
                                                            Box(
                                                                modifier = if (compact) Modifier else Modifier.width(actionColumnWidth),
                                                                contentAlignment = Alignment.CenterEnd,
                                                            ) {
                                                                if (!slot.isAssigned) {
                                                                    Box {
                                                                        Button(
                                                                            enabled = !loading && savingId == null,
                                                                            onClick = { openAssignment(slot.id) },
                                                                            modifier = Modifier
                                                                                .focusRequester(assignFocusRequesters[filteredPlayerIndexes[index]])
                                                                                .onPreviewKeyEvent { event ->
                                                                                    if (event.type != KeyEventType.KeyDown) {
                                                                                        return@onPreviewKeyEvent false
                                                                                    }
                                                                                    when (event.key) {
                                                                                        Key.DirectionLeft, Key.DirectionRight -> true
                                                                                        Key.DirectionUp -> {
                                                                                            requestPlayerActionFocus(filteredPlayerIndexes.getOrNull(index - 1) ?: -1)
                                                                                            true
                                                                                        }
                                                                                        Key.DirectionDown -> {
                                                                                            requestPlayerActionFocus(filteredPlayerIndexes.getOrNull(index + 1) ?: -1)
                                                                                            true
                                                                                        }
                                                                                        else -> false
                                                                                    }
                                                                                },
                                                                        ) { ButtonText(stringResource(Res.string.assign), maxLines = 1, overflow = TextOverflow.Clip) }
                                                                    }
                                                                }
                                                                if (slot.isAssigned) {
                                                                    var actionsMenuOpen by remember { mutableStateOf(false) }
                                                                    Box {
                                                                        IconButton(
                                                                            enabled = !loading && savingId == null,
                                                                            onClick = { actionsMenuOpen = true },
                                                                            modifier = Modifier
                                                                                .focusRequester(clearFocusRequesters[filteredPlayerIndexes[index]])
                                                                                .onPreviewKeyEvent { event ->
                                                                                    if (event.type != KeyEventType.KeyDown) {
                                                                                        return@onPreviewKeyEvent false
                                                                                    }
                                                                                    when (event.key) {
                                                                                        Key.DirectionLeft, Key.DirectionRight -> true
                                                                                        Key.DirectionUp -> {
                                                                                            requestPlayerActionFocus(filteredPlayerIndexes.getOrNull(index - 1) ?: -1)
                                                                                            true
                                                                                        }
                                                                                        Key.DirectionDown -> {
                                                                                            requestPlayerActionFocus(filteredPlayerIndexes.getOrNull(index + 1) ?: -1)
                                                                                            true
                                                                                        }
                                                                                        else -> false
                                                                                    }
                                                                                },
                                                                        ) { Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.player_actions)) }
                                                                        MtsDropdownMenu(
                                                                            expanded = actionsMenuOpen,
                                                                            onDismissRequest = { actionsMenuOpen = false },
                                                                        ) {
                                                                            // Once the tournament has started, a player is substituted, not cleared (Ernesto, 30-nov-2026).
                                                                            if (!tournamentStarted) {
                                                                                DropdownMenuItem(
                                                                                    text = { Text(stringResource(Res.string.clear)) },
                                                                                    onClick = {
                                                                                        actionsMenuOpen = false
                                                                                        openClearAssignment(slot.id)
                                                                                    },
                                                                                )
                                                                            }
                                                                            val accountActionsEnabled = !accountBusy && !loading && savingId == null
                                                                            // Invitations and reminders go out from the Invitations dialog only. The menu keeps the edit
                                                                            // of the email, because that dialog asks only for the emails that are missing.
                                                                            if (slot.isAssigned && !slot.hasAccount) {
                                                                                DropdownMenuItem(
                                                                                    enabled = accountActionsEnabled,
                                                                                    text = { Text(stringResource(Res.string.edit_email)) },
                                                                                    onClick = {
                                                                                        actionsMenuOpen = false
                                                                                        emailSlotId = slot.id
                                                                                    },
                                                                                )
                                                                            }
                                                                            // Super admins and club admins edit an account. The edit dialog has the button to reset the password.
                                                                            val accountUid = slot.accountUid
                                                                            if (canEditAccounts && slot.hasAccount && accountUid != null) {
                                                                                DropdownMenuItem(
                                                                                    enabled = accountActionsEnabled,
                                                                                    text = { Text(stringResource(Res.string.edit_account)) },
                                                                                    // The account also opens in a new tab of the browser (wheel or Ctrl+click).
                                                                                    modifier = Modifier.opensInNewTab(UsersRoute(editUid = accountUid)),
                                                                                    onClick = {
                                                                                        actionsMenuOpen = false
                                                                                        navController.navigate(UsersRoute(editUid = accountUid))
                                                                                    },
                                                                                )
                                                                            }
                                                                            if (tournamentStarted && slot.withdrawal == null) {
                                                                                DropdownMenuItem(
                                                                                    text = { Text(stringResource(if (slot.substitution == null) Res.string.substitute else Res.string.substitution)) },
                                                                                    onClick = {
                                                                                        actionsMenuOpen = false
                                                                                        substitutionSlotId = slot.id
                                                                                    },
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        DataTableDivider()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (detailSlot != null && detailBeside) {
                    VerticalDivider()
                    PlayerDetailContent(
                        data = detailOf(detailSlot),
                        actions = detailActionsOf(detailSlot),
                        enabled = actionsEnabled,
                        onClose = { detailSlotId = null },
                        modifier = Modifier.width(PlayersDetailWidth).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

// The panel of the groups and the filters shows from this width of the window; the details beside the list from this one.
private val PlayersPanelMinWidth = 900.dp
private val PlayersDetailBesideMinWidth = 1240.dp
private val PlayersPanelWidth = 272.dp
private val PlayersDetailWidth = 440.dp

/** Two digits at the normal letters; grown with them, so a number never breaks (Ernesto, 15-dic-2026). */
private val PlayersIdColumnWidth = 32.dp

// The row keeps this width for the box, the number, the photo and the name, besides the strip, the icons and the menu;
// the strip of tables goes beside the name only when that much is left. Without it, the strip goes under the name, from these starts.
private val PlayersRowWithoutStripMinWidth = 420.dp
private val PlayersMenuColumnWidth = 48.dp
private val PlayersStripStart = 164.dp
private val PlayersStripStartCompact = 96.dp

/** The width of a column that shows only an icon: its title, and never less than the icon. */
@Composable
private fun headerWidth(title: String): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.emphasized()
    val density = LocalDensity.current
    return remember(title, style, density) {
        with(density) { measurer.measure(title, style, maxLines = 1).size.width.toDp() }
    }.coerceAtLeast(24.dp)
}
