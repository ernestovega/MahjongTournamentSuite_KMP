package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.model.isAssigned
import com.etologic.mahjongtournamentsuite.domain.repository.cacheFirst
import com.etologic.mahjongtournamentsuite.presentation.ActivityRoute
import com.etologic.mahjongtournamentsuite.presentation.DesignSystemRoute
import com.etologic.mahjongtournamentsuite.presentation.ErrorsRoute
import com.etologic.mahjongtournamentsuite.presentation.OrganizationsRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerBaseRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.SignInRoute
import com.etologic.mahjongtournamentsuite.presentation.StatisticsRoute
import com.etologic.mahjongtournamentsuite.presentation.TimerControlRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentsRoute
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
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.CreditsTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderRow
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.DevMenuActions
import com.etologic.mahjongtournamentsuite.presentation.components.DraggableScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.EditTournamentDialog
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileEmaEditor
import com.etologic.mahjongtournamentsuite.presentation.components.ProfileTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.SignOutConfirmDialog
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableColumnWidth
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableWordsWidth
import com.etologic.mahjongtournamentsuite.presentation.components.emaCountryFlagCode
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusIfAttached
import com.etologic.mahjongtournamentsuite.presentation.components.requestFocusOnOpen
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.toTournamentColorOrNull
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenScreen
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.platform.leaveAdminForPlayerApp
import com.etologic.mahjongtournamentsuite.presentation.platform.openTimer
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.UsersPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.sync.TournamentListPoll
import com.etologic.mahjongtournamentsuite.presentation.sync.waitOrUntilHidden
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDateRange
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.CoroutineScope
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
import mahjongtournamentsuite.adminapp.generated.resources.best_hand_scores_header
import mahjongtournamentsuite.adminapp.generated.resources.best_hands_header
import mahjongtournamentsuite.adminapp.generated.resources.best_table_scores_header
import mahjongtournamentsuite.adminapp.generated.resources.chicken_hands_header
import mahjongtournamentsuite.adminapp.generated.resources.city
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.create_the_first_tournament_to_see
import mahjongtournamentsuite.adminapp.generated.resources.edit_tournament_named
import mahjongtournamentsuite.adminapp.generated.resources.feature_best_off
import mahjongtournamentsuite.adminapp.generated.resources.feature_best_on
import mahjongtournamentsuite.adminapp.generated.resources.feature_chicken_off
import mahjongtournamentsuite.adminapp.generated.resources.feature_chicken_on
import mahjongtournamentsuite.adminapp.generated.resources.feature_hand_score_off
import mahjongtournamentsuite.adminapp.generated.resources.feature_hand_score_on
import mahjongtournamentsuite.adminapp.generated.resources.feature_individual
import mahjongtournamentsuite.adminapp.generated.resources.feature_table_score_off
import mahjongtournamentsuite.adminapp.generated.resources.feature_table_score_on
import mahjongtournamentsuite.adminapp.generated.resources.feature_team
import mahjongtournamentsuite.adminapp.generated.resources.from_to
import mahjongtournamentsuite.adminapp.generated.resources.logo
import mahjongtournamentsuite.adminapp.generated.resources.logo_for
import mahjongtournamentsuite.adminapp.generated.resources.name
import mahjongtournamentsuite.adminapp.generated.resources.new_tournament
import mahjongtournamentsuite.adminapp.generated.resources.no_host_country
import mahjongtournamentsuite.adminapp.generated.resources.no_logo_for
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_match_filters
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_yet
import mahjongtournamentsuite.adminapp.generated.resources.open_profile
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.short_name
import mahjongtournamentsuite.adminapp.generated.resources.status
import mahjongtournamentsuite.adminapp.generated.resources.teams
import mahjongtournamentsuite.adminapp.generated.resources.timer_control_button
import mahjongtournamentsuite.adminapp.generated.resources.tournaments
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.FilterGroup as TitledFilterGroup
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton as IconButton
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
        // New tournament is the main action of the list, so it is a floating button at the bottom right and not one
        // more button of the top bar.
        floatingActionButton = if (adminStatus?.canCreateTournaments == true) {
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
                            contentPadding = PaddingValues(start = sideMargin, top = 12.dp, end = sideMargin, bottom = FabClearance),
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
                                                    contentPadding = PaddingValues(bottom = FabClearance),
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

/**
 * The alias and role of the signed-in user. A click opens the profile, where the user can change the alias
 * and sign out, as in the player app.
 */
@Composable
fun ProfileInfo(
    profile: UserProfile?,
    roleLabel: String?,
    navController: NavHostController,
) {
    var showProfile by remember { mutableStateOf(false) }
    var confirmingSignOut by remember { mutableStateOf(false) }
    // Outlives the confirmation dialog, so that the sign out is not cancelled when the dialog closes.
    val coroutineScope = rememberCoroutineScope()
    profile?.let { user ->
        // No spacer before it: the button's own padding already lines the photo up with the other top bar buttons.
        ProfileTopBarButton(
            profile = user,
            name = user.alias.trim().ifBlank { user.toUiName() },
            clickLabel = stringResource(Res.string.open_profile),
            onClick = { showProfile = true },
            secondLine = roleLabel,
        )
        // The presenter and the store load only when the dialog opens.
        if (showProfile) {
            val presenter = koinInject<TournamentsPresenter>()
            val store = koinInject<AppMemoryStore>()
            ProfileDialog(
                profile = user,
                onSaveAlias = presenter::updateAlias,
                onSavePhoto = presenter::updatePhoto,
                onRemovePhoto = presenter::removePhoto,
                onSetPublicPhoto = presenter::setPublicPhoto,
                // Only a player registers in tournaments: an organizer without an EMA number nor the player role has no use for them.
                onSaveFood = if (user.emaId != null || GlobalUserRole.PLAYER in user.roles) {
                    { food, consent, tournaments -> presenter.setFoodRestrictions(food, consent, tournaments = tournaments) }
                } else {
                    null
                },
                loadFoodPlaces = { (presenter.foodRestrictionsPlaces() as? AppResult.Success)?.value },
                // A super admin changes the own EMA number here too (Ernesto, 2026-12-14).
                emaEditor = if (GlobalUserRole.SUPER_ADMIN in user.roles) {
                    val users = koinInject<UsersPresenter>()
                    remember(users, presenter) {
                        ProfileEmaEditor(
                            loadPlayers = { (users.loadEmaPlayers() as? AppResult.Success)?.value.orEmpty() },
                            loadOwners = {
                                (users.loadUsers() as? AppResult.Success)?.value.orEmpty()
                                    .filter { it.uid != user.uid && it.emaId != null }
                                    .associate { it.emaId!! to it.alias.ifBlank { it.email } }
                            },
                            save = presenter::updateOwnEmaId,
                        )
                    }
                } else {
                    null
                },
                onSaved = { store.profile.value = it },
                onDismiss = { showProfile = false },
                onSignOut = {
                    showProfile = false
                    confirmingSignOut = true
                },
                onDeleteAccount = presenter::deleteAccount,
                onAccountDeleted = {
                    showProfile = false
                    // As after a sign out. On the web the player app of the site takes over, without a session.
                    coroutineScope.launch {
                        if (leaveAdminForPlayerApp(signIn = false)) return@launch
                        withContext(Dispatchers.Main) {
                            navController.navigate(SignInRoute) { popUpTo(TournamentsRoute) { inclusive = true } }
                        }
                    }
                },
            )
        }
        if (confirmingSignOut) {
            SignOutConfirm(
                coroutineScope = coroutineScope,
                navController = navController,
                onDismiss = { confirmingSignOut = false },
            )
        }
    }
}

@Composable
private fun SignOutConfirm(
    coroutineScope: CoroutineScope,
    navController: NavHostController,
    onDismiss: () -> Unit,
) {
    val presenter = koinInject<TournamentsPresenter>()
    val store = koinInject<AppMemoryStore>()
    SignOutConfirmDialog(
        onConfirm = {
            onDismiss()
            coroutineScope.launch {
                presenter.signOut()
                store.clear()
                // On the web the player app of the site takes over, without a session.
                if (leaveAdminForPlayerApp(signIn = false)) return@launch
                // The sign out can suspend. The navigation must run on the main thread, also in the UI tests.
                withContext(Dispatchers.Main) {
                    navController.navigate(SignInRoute) {
                        popUpTo(TournamentsRoute) { inclusive = true }
                    }
                }
            }
        },
        onDismiss = onDismiss,
    )
}

@Composable
private fun TournamentTableHeader(
    widths: TournamentColumnWidths,
    cellMinWidth: Dp,
    actionCellMinWidth: Dp,
) {
    // The rows are as high as their logo and buttons, with their text in the middle: the titles get as much room under
    // them, so the line under the header has the same space on both sides.
    DataTableHeaderRow(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = MtsTheme.spacing.sm + MtsTheme.spacing.md)) {
        HeaderCell(text = stringResource(Res.string.logo), minWidth = 0.dp, weight = 0f, width = widths.logo)
        HeaderCell(text = stringResource(Res.string.country), minWidth = cellMinWidth, weight = 0f, width = CountryColumnWidth)
        HeaderCell(text = stringResource(Res.string.city), minWidth = 0.dp, weight = 0f, width = widths.city)
        HeaderCell(text = stringResource(Res.string.short_name), minWidth = cellMinWidth, weight = 0f, width = ShortNameColumnWidth)
        HeaderCell(text = stringResource(Res.string.name), minWidth = 0.dp, weight = 0f, width = widths.name)
        HeaderCell(text = stringResource(Res.string.status), minWidth = 0.dp, weight = 0f, width = widths.status)
        HeaderCell(text = stringResource(Res.string.players), minWidth = 0.dp, weight = 0f, width = widths.players)
        HeaderCell(text = stringResource(Res.string.from_to), minWidth = 0.dp, weight = 0f, width = widths.dates)
        Row(
            modifier = Modifier.width(widths.features),
            horizontalArrangement = Arrangement.spacedBy(FeaturesSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HeaderCell(text = stringResource(Res.string.teams), minWidth = 0.dp, weight = 0f, width = widths.teams)
            HeaderCell(text = stringResource(Res.string.best_hands_header), minWidth = 0.dp, weight = 0f, width = widths.feature, maxLines = 2)
            HeaderCell(text = stringResource(Res.string.chicken_hands_header), minWidth = 0.dp, weight = 0f, width = widths.feature, maxLines = 2)
            HeaderCell(text = stringResource(Res.string.best_hand_scores_header), minWidth = 0.dp, weight = 0f, width = widths.feature, maxLines = 2)
            HeaderCell(text = stringResource(Res.string.best_table_scores_header), minWidth = 0.dp, weight = 0f, width = widths.feature, maxLines = 2)
        }
        Text(
            text = "",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(actionCellMinWidth),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
@OptIn(ExperimentalComposeUiApi::class)
private fun TournamentTableRow(
    modifier: Modifier = Modifier,
    tournament: Tournament,
    enabled: Boolean,
    widths: TournamentColumnWidths,
    cellMinWidth: Dp,
    actionCellMinWidth: Dp,
    showEdit: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val editDescription = stringResource(Res.string.edit_tournament_named, tournament.name)
    DataTableRow(
        modifier = modifier,
        onClick = if (enabled) onClick else null,
    ) {
        TournamentLogoCell(
            logoUrl = tournament.associationLogoUrl,
            tournamentName = tournament.name,
            width = widths.logo,
        )
        TournamentCountryCell(
            countryCode = tournament.hostCountry,
            minWidth = cellMinWidth,
        )
        BodyCell(text = tournament.hostCity.ifBlank { "—" }, minWidth = 0.dp, weight = 0f, width = widths.city, maxLines = 2)
        BodyCell(
            text = tournament.shortName.ifBlank { "—" },
            minWidth = cellMinWidth,
            weight = 0f,
            width = ShortNameColumnWidth,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        BodyCell(text = tournament.name, minWidth = 0.dp, weight = 0f, width = widths.name, maxLines = 2)
        Box(Modifier.width(widths.status), contentAlignment = Alignment.Center) {
            TournamentStatusLabel(tournament)
        }
        BodyCell(
            text = tournament.playersLabel(),
            minWidth = 0.dp,
            weight = 0f,
            width = widths.players,
            textAlign = TextAlign.Center,
        )
        BodyCell(
            text = tournamentDateRange(tournament),
            minWidth = 0.dp,
            weight = 0f,
            width = widths.dates,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // Two lines, so a range of two dates is not cut on a narrow window.
            maxLines = 2,
        )
        Row(
            modifier = Modifier.width(widths.features),
            horizontalArrangement = Arrangement.spacedBy(FeaturesSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FeatureStateCell(
                enabled = tournament.isTeams,
                enabledDescription = stringResource(Res.string.feature_team),
                disabledDescription = stringResource(Res.string.feature_individual),
                width = widths.teams,
            )
            FeatureStateCell(
                enabled = tournament.countBestHands,
                enabledDescription = stringResource(Res.string.feature_best_on),
                disabledDescription = stringResource(Res.string.feature_best_off),
                width = widths.feature,
            )
            FeatureStateCell(
                enabled = tournament.countChickenHands,
                enabledDescription = stringResource(Res.string.feature_chicken_on),
                disabledDescription = stringResource(Res.string.feature_chicken_off),
                width = widths.feature,
            )
            FeatureStateCell(
                enabled = tournament.countBestHandScores,
                enabledDescription = stringResource(Res.string.feature_hand_score_on),
                disabledDescription = stringResource(Res.string.feature_hand_score_off),
                width = widths.feature,
            )
            FeatureStateCell(
                enabled = tournament.countBestTableScores,
                enabledDescription = stringResource(Res.string.feature_table_score_on),
                disabledDescription = stringResource(Res.string.feature_table_score_off),
                width = widths.feature,
            )
        }
        Row(
            modifier = Modifier.width(actionCellMinWidth),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showEdit) {
                IconButton(
                    enabled = enabled,
                    onClick = onEdit,
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = editDescription,
                    )
                }
            }
        }
    }
}

/** One tournament on a phone: its color, logo, name, place, dates, players and features, and the edit button. */
@Composable
internal fun CompactTournamentCard(
    modifier: Modifier = Modifier,
    tournament: Tournament,
    enabled: Boolean,
    showEdit: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val accent = tournament.primaryColor.toTournamentColorOrNull() ?: MaterialTheme.colorScheme.primary
    MtsCard(
        modifier = modifier.entrance().fillMaxWidth(),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // The color of the tournament marks the card.
            Box(Modifier.width(6.dp).fillMaxHeight().background(accent))
            Row(
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val shape = MaterialTheme.shapes.small
                if (tournament.associationLogoUrl.isNullOrBlank()) {
                    Box(
                        Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant, shape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    AsyncImage(
                        model = tournament.associationLogoUrl,
                        contentDescription = stringResource(Res.string.logo_for, tournament.name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(44.dp).clip(shape),
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Name, dates, place, then the players with the status beside them (Ernesto, 7-dic-2026). No short name in the
                    // card: beside the status it read as a second status (Ernesto, 5-dic-2026).
                    Text(
                        text = tournament.name,
                        style = MaterialTheme.typography.bodyLarge.emphasized(),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tournamentDateRange(tournament),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        CountryFlag(
                            code = emaCountryFlagCode(tournament.hostCountry).orEmpty(),
                            contentDescription = tournament.hostCountry.ifBlank { stringResource(Res.string.no_host_country) },
                        )
                        if (tournament.hostCity.isNotBlank()) {
                            Text(
                                text = tournament.hostCity,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    // Only the number of players. The team, best hand and chicken icons said nothing useful (Ernesto, 17-nov).
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.People, contentDescription = stringResource(Res.string.players), modifier = Modifier.size(16.dp.withTextScale()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(tournament.playersLabel(), style = MaterialTheme.typography.labelLarge)
                        TournamentStatusLabel(tournament, Modifier.padding(start = 8.dp))
                    }
                }
                if (showEdit) {
                    IconButton(enabled = enabled, onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.edit_tournament_named, tournament.name))
                    }
                }
            }
        }
    }
}

/** The players, or before the draw of a tournament with registrations the people with a place and the places. */
private fun Tournament.playersLabel(): String {
    val settings = registration
    if (!drawPending || settings == null) return numPlayers.toString()
    return settings.confirmed.toString() + (settings.maxPlayers?.let { " / $it" } ?: "") + (if (settings.waiting > 0) " (+${settings.waiting})" else "")
}

// Each date keeps its words together, so a range that takes two lines breaks between the two dates.
private fun tournamentDateRange(tournament: Tournament): String = formatLocalizedDateRange(tournament.eventStartDate, tournament.eventEndDate)?.split(" - ")?.joinToString(" - ") { it.replace(' ', '\u00A0') } ?: "—"

@Composable
private fun RowScope.TournamentCountryCell(
    countryCode: String,
    minWidth: Dp,
) {
    Box(
        modifier = Modifier.width(CountryColumnWidth),
        contentAlignment = Alignment.Center,
    ) {
        CountryFlag(
            code = emaCountryFlagCode(countryCode).orEmpty(),
            contentDescription = countryCode.ifBlank { stringResource(Res.string.no_host_country) },
        )
    }
}

@Composable
private fun RowScope.TournamentLogoCell(
    logoUrl: String?,
    tournamentName: String,
    width: Dp,
) {
    val noLogoDescription = stringResource(Res.string.no_logo_for, tournamentName)
    Box(
        modifier = Modifier
            .width(width)
            .height(32.dp.photoWithTextScale()),
        contentAlignment = Alignment.Center,
    ) {
        val shape = MaterialTheme.shapes.small
        if (logoUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(32.dp.photoWithTextScale())
                    .background(MaterialTheme.colorScheme.surfaceVariant, shape)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                    .semantics { contentDescription = noLogoDescription },
            )
        } else {
            AsyncImage(
                model = logoUrl,
                contentDescription = stringResource(Res.string.logo_for, tournamentName),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(32.dp.photoWithTextScale())
                    .clip(shape),
            )
        }
    }
}

@Composable
private fun RowScope.HeaderCell(
    text: String,
    minWidth: Dp,
    weight: Float,
    width: Dp? = null,
    maxLines: Int = 2,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.emphasized(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = if (width != null) Modifier.width(width) else Modifier.weight(weight).widthIn(min = minWidth),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun RowScope.BodyCell(
    text: String,
    minWidth: Dp,
    weight: Float,
    width: Dp? = null,
    textAlign: TextAlign = TextAlign.Start,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    maxLines: Int = 1,
) {
    Text(
        text = text,
        style = style,
        color = color,
        modifier = if (width != null) Modifier.width(width) else Modifier.weight(weight).widthIn(min = minWidth),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        textAlign = textAlign,
    )
}

/** A yes or no cell: a check for an enabled feature and a cross for a disabled one. */
@Composable
private fun RowScope.FeatureStateCell(
    enabled: Boolean,
    enabledDescription: String,
    disabledDescription: String,
    width: Dp,
) {
    Box(
        modifier = Modifier.width(width),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (enabled) Icons.Outlined.Check else Icons.Outlined.Close,
            contentDescription = if (enabled) enabledDescription else disabledDescription,
            tint = if (enabled) MtsTheme.colors.link else MaterialTheme.colorScheme.error,
        )
    }
}

/** Never narrower than this, the Best hand values, Chicken hands, Best table scores and Best hand scores columns. */
private val FeatureColumnMinWidth = 96.dp

/** The status column never narrower than this: "In progress", "Registrations open"… on up to two lines. */
private val StatusColumnMinWidth = 104.dp

// The border and the padding around a status label.
private val StatusLabelChrome = 18.dp
private val FeaturesSpacing = 12.dp

/**
 * The width of every column but the country, the short name and the actions, which are fixed. The status, the players,
 * the teams and the features are measured at the user's font size so their titles and values show whole; the logo, the
 * city, the name and the dates never go under what their words need, and share what is left by their weights. When
 * there is no room for all, the table scrolls sideways (UX audit, 12-dic-2026: "Players", "Upcoming", "Highest hand"
 * and the cities were broken in the middle of a word on a tablet, because a weight does not keep a minimum width).
 */
private data class TournamentColumnWidths(
    val logo: Dp,
    val city: Dp,
    val name: Dp,
    val status: Dp,
    val players: Dp,
    val dates: Dp,
    val teams: Dp,
    val feature: Dp,
) {
    val features: Dp get() = teams + feature * 4 + FeaturesSpacing * 4
    val total: Dp get() = logo + city + name + status + players + dates + features
}

@Composable
private fun tournamentColumnWidths(tournaments: List<Tournament>, available: Dp): TournamentColumnWidths {
    val body = MaterialTheme.typography.bodyMedium
    val statusWords = dataTableWordsWidth(
        *TournamentListStatus.entries.map { stringResource(it.label) }.toTypedArray(),
        style = MaterialTheme.typography.labelMedium.emphasized(),
    ) + StatusLabelChrome
    val status = maxOf(statusWords, dataTableWordsWidth(stringResource(Res.string.status)), StatusColumnMinWidth)
    val players = dataTableColumnWidth(stringResource(Res.string.players), *tournaments.map { it.playersLabel() }.toTypedArray())
    val teams = maxOf(dataTableColumnWidth(stringResource(Res.string.teams)), 48.dp)
    val feature = maxOf(
        dataTableWordsWidth(
            stringResource(Res.string.best_hands_header),
            stringResource(Res.string.chicken_hands_header),
            stringResource(Res.string.best_hand_scores_header),
            stringResource(Res.string.best_table_scores_header),
        ),
        FeatureColumnMinWidth,
    )
    val logo = maxOf(dataTableWordsWidth(stringResource(Res.string.logo)), 32.dp.photoWithTextScale() + 8.dp)
    val city = maxOf(dataTableWordsWidth(stringResource(Res.string.city)), dataTableWordsWidth(*tournaments.map { it.hostCity }.toTypedArray(), style = body), FlexibleColumnMinWidth)
    val name = maxOf(dataTableWordsWidth(stringResource(Res.string.name)), NameColumnMinWidth)
    // Each date keeps its words together (tournamentDateRange), so a whole date is the narrowest the column can be.
    val dates = maxOf(
        dataTableWordsWidth(stringResource(Res.string.from_to)),
        // The second date can start its line with the dash.
        dataTableWordsWidth(*tournaments.flatMap { tournamentDateRange(it).split(" - ") }.map { "-\u00A0$it" }.toTypedArray(), style = body),
        FlexibleColumnMinWidth,
    )
    val fixed = status + players + teams + feature * 4 + FeaturesSpacing * 4
    val extra = (available - fixed - logo - city - name - dates).coerceAtLeast(0.dp)
    val weights = LogoWeight + CityWeight + NameWeight + DatesWeight
    return TournamentColumnWidths(
        logo = logo + extra * (LogoWeight / weights),
        city = city + extra * (CityWeight / weights),
        name = name + extra * (NameWeight / weights),
        status = status,
        players = players,
        dates = dates + extra * (DatesWeight / weights),
        teams = teams,
        feature = feature,
    )
}

// How the logo, the city, the name and the dates share the width that is left; the name takes the most.
private const val LogoWeight = .5f
private const val CityWeight = .7f
private const val DatesWeight = 1.8f
private val FlexibleColumnMinWidth = 56.dp
private val NameColumnMinWidth = 120.dp

// The columns of the table, for the space between them: logo, country, city, short name, name, status, players,
// dates, features and actions.
private const val TournamentColumnCount = 10

/**
 * Where the tournament is, in the color of its status, as in the player app: in play, taking registrations, ahead or
 * over. Nothing for a tournament without dates.
 */
@Composable
private fun TournamentStatusLabel(tournament: Tournament, modifier: Modifier = Modifier) {
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    val status = tournament.listStatus(today) ?: return
    val color = status.color()
    Text(
        text = stringResource(status.label),
        style = MaterialTheme.typography.labelMedium.emphasized(),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .border(1.dp, color, MaterialTheme.shapes.extraSmall)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

/** The name takes the width that the removed Open button left free. */
private const val NameWeight = 3.0f

private val CountryColumnWidth = 76.dp
private val ShortNameColumnWidth = 88.dp

private fun UserProfile.toUiName(): String {
    val rawName = email
        .substringBefore("@")
        .replace('.', ' ')
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
        .split(' ')
        .filter { it.isNotBlank() }
        .joinToString(" ") { part ->
            part.lowercase().replaceFirstChar { it.uppercaseChar().toString() }
        }

    return rawName.ifBlank { email }
}

/** How far the scrollbar of the table goes past its end, into the 24 dp margin of the screen: the width of its strip. */
private val TableScrollbarEndGap = 4.dp

/** Room under the last tournament, so that the New tournament floating button does not cover it. */
