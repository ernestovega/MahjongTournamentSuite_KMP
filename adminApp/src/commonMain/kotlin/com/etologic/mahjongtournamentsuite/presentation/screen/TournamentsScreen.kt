package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.isAssigned
import com.etologic.mahjongtournamentsuite.domain.repository.cacheFirst
import com.etologic.mahjongtournamentsuite.presentation.ActivityRoute
import com.etologic.mahjongtournamentsuite.presentation.DesignSystemRoute
import com.etologic.mahjongtournamentsuite.presentation.ErrorsRoute
import com.etologic.mahjongtournamentsuite.presentation.OrganizationsRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerBaseRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.StatisticsRoute
import com.etologic.mahjongtournamentsuite.presentation.TimerControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.UsersRoute
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AppCreditsDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarActions
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarLeadingActions
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarMoreMenu
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarTimerAction
import com.etologic.mahjongtournamentsuite.presentation.components.AppVersionLabel
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CompactScreenSidePadding
import com.etologic.mahjongtournamentsuite.presentation.components.CreditsTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DevMenuActions
import com.etologic.mahjongtournamentsuite.presentation.components.DraggableScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.EditTournamentDialog
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.components.TopBarPrimaryButton
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusIfAttached
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusOnOpen
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenScreen
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.openTimer
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.sync.TournamentListPoll
import com.etologic.mahjongtournamentsuite.presentation.sync.waitOrUntilHidden
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.create_the_first_tournament_to_see
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.new_tournament
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_match_filters
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_yet
import mahjongtournamentsuite.adminapp.generated.resources.status
import mahjongtournamentsuite.adminapp.generated.resources.timer_control_button
import mahjongtournamentsuite.adminapp.generated.resources.tournaments
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.FilterGroup as TitledFilterGroup
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as StatusFilterChip

@Composable
@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
fun TournamentsScreen(
    navController: NavHostController,
) {
    val presenter = koinInject<TournamentsPresenter>()
    val store = koinInject<AppMemoryStore>()
    val coroutineScope = rememberCoroutineScope()

    val profile by store.profile.collectAsState()
    val adminStatus by store.adminStatus.collectAsState()
    val allTournaments by store.tournaments.collectAsState()
    // The search and the status filter of the list (UX review, 5-dic-2026): in play first, and each one says where it is.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var statusFilter by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    val chosenStatuses = statusFilter.mapNotNull { name -> TournamentListStatus.entries.firstOrNull { it.name == name } }.toSet()
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val tournaments = remember(allTournaments, searchQuery, chosenStatuses, today) {
        allTournaments.forAdminList(searchQuery, chosenStatuses, today)
    }
    var countries by remember { mutableStateOf<List<Country>>(emptyList()) }

    var isRefreshing by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<UiText?>(null) }
    var editDialogTournament by remember { mutableStateOf<Tournament?>(null) }
    // The form stays open when the activity is created again, for example after a rotation or a new window size.
    var showCreateTournamentDialog by rememberSaveable { mutableStateOf(false) }
    // Out of the More menu, which leaves the screen when it closes on a phone.
    var creditsOpen by rememberSaveable { mutableStateOf(false) }
    var createdTournament by remember { mutableStateOf<Tournament?>(null) }
    var restoreNewTournamentFocus by remember { mutableStateOf(false) }
    var tournamentFocusApplied by remember { mutableStateOf(false) }
    var lastFocusedTournamentId by rememberSaveable { mutableStateOf<String?>(null) }
    var lastFocusedControl by rememberSaveable { mutableStateOf<String?>(null) }
    val playerBaseFocusRequester = remember { FocusRequester() }
    val usersFocusRequester = remember { FocusRequester() }
    val newTournamentFocusRequester = remember { FocusRequester() }

    // The reads of the screen, at the same time. Inside cacheFirst they give what the device holds at once.
    suspend fun loadAll(force: Boolean) = kotlinx.coroutines.coroutineScope {
        val profileRequest = async { presenter.loadProfile(force) }
        val adminRequest = async { presenter.loadAdminStatus(force) }
        val tournamentsRequest = async { presenter.loadTournaments(force) }
        val countriesRequest = async { presenter.loadCountries(force) }

        when (val profileResult = profileRequest.await()) {
            is AppResult.Success -> store.profile.value = profileResult.value
            is AppResult.Failure -> errorMessage = profileResult.error.toUiText()
        }

        when (val adminResult = adminRequest.await()) {
            is AppResult.Success -> store.adminStatus.value = adminResult.value
            is AppResult.Failure -> if (errorMessage == null) errorMessage = adminResult.error.toUiText()
        }

        when (val tournamentsResult = tournamentsRequest.await()) {
            is AppResult.Success -> store.upsertTournaments(tournamentsResult.value)
            is AppResult.Failure -> if (errorMessage == null) errorMessage = tournamentsResult.error.toUiText()
        }

        when (val countriesResult = countriesRequest.await()) {
            is AppResult.Success -> countries = countriesResult.value
            is AppResult.Failure -> if (errorMessage == null) errorMessage = countriesResult.error.toUiText()
        }
    }

    fun refresh(force: Boolean = false, first: Boolean = false): Job = coroutineScope.launch {
        isRefreshing = true
        errorMessage = null
        if (first) {
            // The list shows what the device holds at once, and checks for changes right after.
            if (cacheFirst { loadAll(force = false) }.usedCache) {
                isRefreshing = false
                errorMessage = null
                loadAll(force = false)
            }
        } else {
            loadAll(force)
        }
        isRefreshing = false
    }

    // The screen that a tournament opens in a new tab of the browser (wheel or Ctrl+click), as a page refresh keeps it.
    fun newTabRoute(tournament: Tournament): Any = if (tournament.drawPending) RegistrationsRoute(tournamentId = tournament.id) else TournamentRoute(tournamentId = tournament.id)

    fun openTournament(tournament: Tournament) {
        // Before its draw a tournament with registrations has no players: it opens on its registrations.
        if (tournament.drawPending) {
            navController.navigate(RegistrationsRoute(tournamentId = tournament.id))
            return
        }
        coroutineScope.launch {
            isLoading = true
            errorMessage = null

            // The tournament screen checks its players itself, so the ones the device holds are enough to choose the tab.
            when (val result = cacheFirst { presenter.loadPlayers(tournament.id) }.value) {
                is AppResult.Success -> {
                    store.upsertPlayers(tournament.id, result.value)
                    // The load suspends. The navigation must run on the main thread, also in the UI tests.
                    withContext(Dispatchers.Main) {
                        // A tournament with open slots opens on its players, so that the slots get filled first.
                        if (result.value.any { !it.isAssigned }) {
                            navController.navigate(TournamentRoute(tournamentId = tournament.id, openPlayers = true))
                        } else {
                            navController.navigate(TournamentRoute(tournamentId = tournament.id))
                        }
                    }
                }

                is AppResult.Failure -> errorMessage = result.error.toUiText()
            }

            isLoading = false
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(presenter) {
        refresh(first = true)
        // While the list is on screen it checks for changes, quietly and without the progress bar. [TournamentListPoll] sets how often.
        // A hidden tab or an app in the background does not check. The return checks at once.
        val isStarted = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
        while (true) {
            waitOrUntilHidden(TournamentListPoll.nextDelay(store.tournaments.value), isStarted)
            isStarted.first { it }
            // A failed check shows nothing. The list on screen stays, and the next check tries again.
            (presenter.loadTournaments() as? AppResult.Success)?.let { store.upsertTournaments(it.value) }
        }
    }

    val roleLabel = adminStatus?.role?.label()

    // The edit button of a tournament shows when the account may configure or delete that tournament.
    fun canEditTournament(tournament: Tournament): Boolean = adminStatus?.let { status ->
        status.can(Permission.TOURNAMENT_CONFIGURE, tournament.permissions) || status.can(Permission.TOURNAMENT_DELETE, tournament.permissions)
    } == true

    val tournamentFocusRequesters = remember(tournaments.map { it.id }) {
        tournaments.map { FocusRequester() }
    }

    val tournamentIds = tournaments.map { it.id }
    LaunchedEffect(isRefreshing, tournamentIds) {
        // The refresh can end one frame before the new list reaches this composition. That run still holds the old
        // list and its focus requesters, so it waits, and the next run, with the new list, places the focus.
        val listIsCurrent = store.tournaments.value.forAdminList(searchQuery, chosenStatuses, today).map { it.id } == tournamentIds
        if (!tournamentFocusApplied && !isRefreshing && listIsCurrent) {
            withFrameNanos { }
            when (lastFocusedControl) {
                "player-base" -> playerBaseFocusRequester.requestFocusIfAttached()
                "users" -> if (adminStatus?.canManageUsers == true) {
                    usersFocusRequester.requestFocusIfAttached()
                } else {
                    newTournamentFocusRequester.requestFocusIfAttached()
                }
                "new-tournament" -> if (adminStatus?.canCreateTournaments == true) {
                    newTournamentFocusRequester.requestFocusIfAttached()
                } else {
                    usersFocusRequester.requestFocusIfAttached()
                }
                else -> {
                    if (tournamentFocusRequesters.isNotEmpty()) {
                        val index = tournaments.indexOfFirst { it.id == lastFocusedTournamentId }.coerceAtLeast(0)
                        tournamentFocusRequesters.getOrNull(index)?.requestFocusOnOpen()
                    } else {
                        usersFocusRequester.requestFocusIfAttached()
                    }
                }
            }
            tournamentFocusApplied = true
        }
    }

    LaunchedEffect(showCreateTournamentDialog, restoreNewTournamentFocus) {
        if (!showCreateTournamentDialog && restoreNewTournamentFocus) {
            restoreNewTournamentFocus = false
            newTournamentFocusRequester.requestFocusIfAttached()
        }
    }

    // The new tournament opens once the dialog has gone. Opened from inside the dialog, as it closes, the tournament
    // under its players stayed without a lifecycle on iOS, and the navigation library failed when it removed it.
    LaunchedEffect(createdTournament) {
        val tournament = createdTournament ?: return@LaunchedEffect
        createdTournament = null
        if (tournament.drawPending) {
            navController.navigate(RegistrationsRoute(tournamentId = tournament.id))
        } else {
            navController.navigate(TournamentRoute(tournamentId = tournament.id, openPlayers = true))
        }
    }

    if (creditsOpen) AppCreditsDialog(onDismiss = { creditsOpen = false })
    if (showCreateTournamentDialog) {
        CreateTournamentDialog(
            onDismiss = {
                showCreateTournamentDialog = false
                restoreNewTournamentFocus = true
            },
            onCreated = { tournament ->
                showCreateTournamentDialog = false
                createdTournament = tournament
            },
        )
    }

    if (filtersOpen) {
        FiltersPage(name = "TournamentsFilters", shownCount = tournaments.size, onBack = { filtersOpen = false }) {
            TitledFilterGroup(stringResource(Res.string.status)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    TournamentListStatus.entries.forEach { status ->
                        val selected = status in chosenStatuses
                        StatusFilterChip(
                            selected = selected,
                            onClick = { statusFilter = if (selected) statusFilter - status.name else statusFilter + status.name },
                            label = { Text(stringResource(status.label)) },
                        )
                    }
                }
            }
        }
    }

    editDialogTournament?.let { tournament ->
        EditTournamentDialog(
            tournament = tournament,
            onDismiss = { editDialogTournament = null },
            onPlayerCount = {
                editDialogTournament = null
                navController.navigate(PlayerCountRoute(tournamentId = it.id))
            },
        )
    }

    AppScaffold(
        // Pulling the list down loads it again from the server (Android, iOS and the web on a touch screen).
        pullToRefresh = rememberPullToRefresh { refresh(force = true).join() },
        title = stringResource(Res.string.tournaments),
        isLoading = isRefreshing || isLoading,
        contentLoading = isRefreshing && allTournaments.isEmpty(),
        showBackgroundLogo = false,
        navigationIcon = {
            ProfileInfo(profile, roleLabel, navController)
        },
        leadingActions = {
            AppTopBarLeadingActions(
                onAppUsers = if (adminStatus?.canManageUsers == true) {
                    OpenScreen(UsersRoute()) {
                        lastFocusedControl = "users"
                        navController.navigate(UsersRoute())
                    }
                } else {
                    null
                },
                devMenu = if (adminStatus?.canUseDevMenu == true) {
                    DevMenuActions(
                        onActivity = navController.opening(ActivityRoute()),
                        onAppErrors = navController.opening(ErrorsRoute),
                        onDesignSystem = navController.opening(DesignSystemRoute),
                    )
                } else {
                    null
                },
                usersFocusRequester = usersFocusRequester,
                switchTo = SuiteApp.PLAYER,
            )
        },
        actions = {
            // A Timer without a tournament, for any use apart from a tournament. It changes no data.
            AppTopBarTimerAction(
                onTimer = if (timerControlsInSeparateScreen) navController.opening(TimerControlRoute()) else ({ openTimer(navController, tournamentId = null) }),
                label = if (timerControlsInSeparateScreen) stringResource(Res.string.timer_control_button) else null,
            )
            AppTopBarActions(
                onOrganizations = navController.opening(OrganizationsRoute),
                onPlayerBase = OpenScreen(PlayerBaseRoute) {
                    lastFocusedControl = "player-base"
                    navController.navigate(PlayerBaseRoute)
                },
                onStatistics = navController.opening(StatisticsRoute(StatisticsScope.TOURNAMENT.name)),
                playerBaseFocusRequester = playerBaseFocusRequester,
            )
            // The works of other people the app uses, like the gong of the Timer (Ernesto, 2026-12-01).
            AppTopBarMoreMenu {
                CreditsTopBarButton(onClick = { creditsOpen = true })
            }
        },
        primaryAction = if (adminStatus?.canCreateTournaments == true && !LocalCompactLayout.current) {
            {
                TopBarPrimaryButton(
                    label = stringResource(Res.string.new_tournament),
                    icon = Icons.Default.Add,
                    onClick = {
                        lastFocusedControl = "new-tournament"
                        showCreateTournamentDialog = true
                    },
                    focusRequester = newTournamentFocusRequester,
                )
            }
        } else {
            null
        },
        // New tournament, the main action of the list: at the right end of the top bar, a floating button on a phone
        // (Ernesto, 2026-12-20).
        floatingActionButton = if (adminStatus?.canCreateTournaments == true && LocalCompactLayout.current) {
            {
                ExtendedFloatingActionButton(
                    onClick = {
                        lastFocusedControl = "new-tournament"
                        showCreateTournamentDialog = true
                    },
                    modifier = Modifier.focusRequester(newTournamentFocusRequester),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    ButtonText(stringResource(Res.string.new_tournament), Modifier.padding(start = 12.dp))
                }
            }
        } else {
            null
        },
    ) {
        val compact = LocalCompactLayout.current
        Box(modifier = Modifier.fillMaxSize()) {
            // No margin around the list: it reaches the top bar and the edges of the window, so it goes out of sight there and
            // its shadows take the whole width. The margins of the design go inside the list.
            val sideMargin = if (compact) CompactScreenSidePadding else 24.dp
            // The search and the FILTERS button hide when the list scrolls down and show when it scrolls up.
            HideOnScrollArea {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (allTournaments.isNotEmpty()) {
                        HideOnScrollTabs {
                            Row(
                                Modifier.fillMaxWidth().padding(start = sideMargin, top = 12.dp, end = sideMargin, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AdminSearchField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.weight(1f),
                                )
                                FiltersButton(activeCount = chosenStatuses.size, onClick = { filtersOpen = true })
                            }
                        }
                    }
                    if (compact && tournaments.isNotEmpty()) {
                        // A phone shows one card per tournament instead of the wide table.
                        val listState = rememberPersistentLazyListState("tournaments")
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            // The first card keeps its space under the top bar, and it scrolls away with the list.
                            // The floating button must not cover the last tournament.
                            contentPadding = PaddingValues(start = sideMargin, top = 12.dp, end = sideMargin, bottom = if (LocalCompactLayout.current) FabClearance else 24.dp),
                        ) {
                            itemsIndexed(tournaments, key = { _, tournament -> tournament.id }) { index, tournament ->
                                ListItemMotion {
                                    CompactTournamentCard(
                                        modifier = Modifier
                                            .opensInNewTab(newTabRoute(tournament))
                                            .then(tournamentFocusRequesters.getOrNull(index)?.let { Modifier.focusRequester(it) } ?: Modifier)
                                            .onFocusChanged {
                                                if (it.isFocused) lastFocusedTournamentId = tournament.id
                                                if (it.isFocused) lastFocusedControl = "tournament"
                                            },
                                        tournament = tournament,
                                        enabled = !isLoading,
                                        showEdit = canEditTournament(tournament),
                                        onClick = {
                                            lastFocusedTournamentId = tournament.id
                                            lastFocusedControl = "tournament"
                                            openTournament(tournament)
                                        },
                                        onEdit = {
                                            lastFocusedTournamentId = tournament.id
                                            lastFocusedControl = "tournament"
                                            editDialogTournament = tournament
                                        },
                                    )
                                }
                            }
                        }
                    } else {
                        SectionCard(
                            container = false,
                            content = {
                                when {
                                    !isRefreshing && tournaments.isEmpty() && allTournaments.isNotEmpty() -> {
                                        AppEmptyState(
                                            icon = Icons.Default.Search,
                                            title = stringResource(Res.string.no_matches),
                                            message = stringResource(Res.string.no_tournaments_match_filters),
                                            compact = true,
                                        )
                                    }

                                    !isRefreshing && tournaments.isEmpty() -> {
                                        AppEmptyState(
                                            icon = Icons.Default.EmojiEvents,
                                            title = stringResource(Res.string.no_tournaments_yet),
                                            message = stringResource(Res.string.create_the_first_tournament_to_see),
                                            compact = true,
                                        )
                                    }

                                    else -> {
                                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                            val scrollState = rememberScrollState()
                                            val listState = rememberPersistentLazyListState("tournaments")
                                            val cellMinWidth = 56.dp
                                            val actionCellMinWidth = 56.dp
                                            val columnSpacing = 12.dp
                                            val fixedWidth = CountryColumnWidth + ShortNameColumnWidth + actionCellMinWidth +
                                                columnSpacing * (TournamentColumnCount - 1) + sideMargin * 2 +
                                                // The padding of the rows, 12 dp on each side.
                                                24.dp
                                            val widths = tournamentColumnWidths(tournaments, available = maxWidth - fixedWidth)
                                            val baseMinWidth = widths.total + fixedWidth
                                            val needsHorizontalScroll = baseMinWidth > maxWidth + 0.5.dp

                                            val headerBackground = MaterialTheme.colorScheme.background
                                            val tableContent: @Composable (Modifier) -> Unit = { modifier ->
                                                LazyColumn(
                                                    state = listState,
                                                    // The draggable scrollbar is the scrollbar of this list.
                                                    modifier = modifier.scrollIndicators(listState, scrollbar = MtsScrollbar.None),
                                                    // The floating button must not cover the last tournament.
                                                    contentPadding = PaddingValues(bottom = if (LocalCompactLayout.current) FabClearance else 24.dp),
                                                ) {
                                                    stickyHeader {
                                                        // The background takes the whole width, so the rows go out of sight under it.
                                                        Column(modifier = Modifier.background(headerBackground).padding(horizontal = sideMargin)) {
                                                            TournamentTableHeader(
                                                                widths = widths,
                                                                cellMinWidth = cellMinWidth,
                                                                actionCellMinWidth = actionCellMinWidth,
                                                            )
                                                            DataTableDivider()
                                                        }
                                                    }
                                                    itemsIndexed(tournaments, key = { _, tournament -> tournament.id }) { index, tournament ->
                                                        Column(Modifier.padding(horizontal = sideMargin)) {
                                                            TournamentTableRow(
                                                                modifier = Modifier
                                                                    .opensInNewTab(newTabRoute(tournament))
                                                                    // The lazy item can compose before the requester list catches up with the tournaments list.
                                                                    .then(
                                                                        tournamentFocusRequesters.getOrNull(index)
                                                                            ?.let { Modifier.focusRequester(it) }
                                                                            ?: Modifier,
                                                                    )
                                                                    .onFocusChanged {
                                                                        if (it.isFocused) lastFocusedTournamentId = tournament.id
                                                                        if (it.isFocused) lastFocusedControl = "tournament"
                                                                    },
                                                                tournament = tournament,
                                                                enabled = !isLoading,
                                                                widths = widths,
                                                                cellMinWidth = cellMinWidth,
                                                                actionCellMinWidth = actionCellMinWidth,
                                                                showEdit = canEditTournament(tournament),
                                                                onClick = {
                                                                    lastFocusedTournamentId = tournament.id
                                                                    lastFocusedControl = "tournament"
                                                                    openTournament(tournament)
                                                                },
                                                                onEdit = {
                                                                    lastFocusedTournamentId = tournament.id
                                                                    lastFocusedControl = "tournament"
                                                                    editDialogTournament = tournament
                                                                },
                                                            )
                                                            DataTableDivider()
                                                        }
                                                    }
                                                }
                                            }

                                            if (needsHorizontalScroll) {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .horizontalScrollWithIndicators(scrollState)
                                                            .pointerInput(scrollState) {
                                                                detectHorizontalDragGestures { change, dragAmount ->
                                                                    change.consume()
                                                                    scrollState.dispatchRawDelta(-dragAmount)
                                                                }
                                                            },
                                                    ) {
                                                        tableContent(Modifier.width(baseMinWidth))
                                                    }

                                                    // The same draggable scrollbar on every platform, also for a finger. It goes in the
                                                    // end padding of the list, near the edge of the window.
                                                    DraggableScrollbar(
                                                        state = listState,
                                                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = TableScrollbarEndGap),
                                                    )
                                                }
                                            } else {
                                                Box(modifier = Modifier.fillMaxWidth()) {
                                                    tableContent(Modifier.fillMaxWidth())

                                                    // The same draggable scrollbar on every platform, also for a finger. It goes in the
                                                    // end padding of the list, near the edge of the window.
                                                    DraggableScrollbar(
                                                        state = listState,
                                                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = TableScrollbarEndGap),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    }

                    errorMessage?.let { message ->
                        AppErrorDialog(
                            message = message,
                            onDismiss = { errorMessage = null },
                        )
                    }
                }
            }

            AppVersionLabel(
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
    }
}
