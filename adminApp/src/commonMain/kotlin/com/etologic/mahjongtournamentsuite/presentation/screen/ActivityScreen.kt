package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.ActivityEntry
import com.etologic.mahjongtournamentsuite.domain.model.ActivityFieldChange
import com.etologic.mahjongtournamentsuite.domain.model.ActivityFilter
import com.etologic.mahjongtournamentsuite.domain.model.ActivityOrigin
import com.etologic.mahjongtournamentsuite.domain.model.ActivitySource
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyableText
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderRow
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderText
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.PullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentDatePickerDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentTimePickerDialog
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.components.toDisplayTournamentDate
import com.etologic.mahjongtournamentsuite.presentation.components.toIsoTournamentDateOrNull
import com.etologic.mahjongtournamentsuite.presentation.presenter.ActivityPresenter
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.localizedDateTimeOrNull
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_account_send
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_member_add
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_member_remove
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_assign
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_clear_substitution
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_email
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_import
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_substitute
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registration_draw
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registration_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_photo
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_round_clock
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_round_control
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_script_run
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_conflict
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_reset
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_save
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_team_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_player_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_rename
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_disable
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_enable
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_password_reset
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_permissions
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_photo
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_photo_remove
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_all_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.activity_changes
import mahjongtournamentsuite.adminapp.generated.resources.activity_changes_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_what
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_when
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_who
import mahjongtournamentsuite.adminapp.generated.resources.activity_details
import mahjongtournamentsuite.adminapp.generated.resources.activity_filter_kind
import mahjongtournamentsuite.adminapp.generated.resources.activity_filter_origin
import mahjongtournamentsuite.adminapp.generated.resources.activity_filter_period
import mahjongtournamentsuite.adminapp.generated.resources.activity_filter_person
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_editor
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_player
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_system
import mahjongtournamentsuite.adminapp.generated.resources.activity_hand
import mahjongtournamentsuite.adminapp.generated.resources.activity_load_more
import mahjongtournamentsuite.adminapp.generated.resources.activity_loaded_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_no_changes
import mahjongtournamentsuite.adminapp.generated.resources.activity_none
import mahjongtournamentsuite.adminapp.generated.resources.activity_none_match
import mahjongtournamentsuite.adminapp.generated.resources.activity_none_message
import mahjongtournamentsuite.adminapp.generated.resources.activity_only_person
import mahjongtournamentsuite.adminapp.generated.resources.activity_origin_all
import mahjongtournamentsuite.adminapp.generated.resources.activity_period_clear
import mahjongtournamentsuite.adminapp.generated.resources.activity_period_from_short
import mahjongtournamentsuite.adminapp.generated.resources.activity_period_to_short
import mahjongtournamentsuite.adminapp.generated.resources.activity_person_filter
import mahjongtournamentsuite.adminapp.generated.resources.activity_search_clear
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_all
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_other
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_tables
import mahjongtournamentsuite.adminapp.generated.resources.activity_table
import mahjongtournamentsuite.adminapp.generated.resources.activity_tournament
import mahjongtournamentsuite.adminapp.generated.resources.activity_unknown_person
import mahjongtournamentsuite.adminapp.generated.resources.activity_version
import mahjongtournamentsuite.adminapp.generated.resources.app_activity
import mahjongtournamentsuite.adminapp.generated.resources.errors_reload
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import kotlin.time.Instant
import com.etologic.mahjongtournamentsuite.presentation.components.FilterGroup as TitledFilterGroup
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip

private val WhenColumnWidth = 150.dp

/**
 * From this width, the filters take two columns. Below it, for example on a phone, they take one. The filters page is
 * at most 720 dp wide and has margins, so its chips show from a medium width.
 */
private val WIDE_FILTERS_MIN_WIDTH = 560.dp
private val FILTER_COLUMN_GAP = 24.dp
private const val MILLIS_PER_MINUTE = 60_000L

/** The search reads the list again only after the typing stops for this long. */
private const val SEARCH_DELAY_MILLIS = 400L

/** The uid of the activity records of the maintenance scripts. */
private const val SCRIPT_UID = "script"

internal enum class PeriodEnd { FROM, TO }

/** Asks for a day and then for a time. The result is a local time of this device, in milliseconds since the epoch. */
@Composable
private fun PeriodPicker(initialMillis: Long?, onDismiss: () -> Unit, onPicked: (Long) -> Unit) {
    val zone = remember { TimeZone.currentSystemDefault() }
    val initial = remember(initialMillis) {
        Instant.fromEpochMilliseconds(initialMillis ?: Clock.System.now().toEpochMilliseconds()).toLocalDateTime(zone)
    }
    var pickedDate by remember { mutableStateOf<LocalDate?>(null) }
    val date = pickedDate
    if (date == null) {
        TournamentDatePickerDialog(
            selectedDisplayDate = initial.date.toString().toDisplayTournamentDate(),
            onDismiss = onDismiss,
            onDateSelected = { display -> pickedDate = display.toIsoTournamentDateOrNull()?.let(LocalDate::parse) },
        )
    } else {
        val hour = initial.hour.toString().padStart(2, '0')
        val minute = initial.minute.toString().padStart(2, '0')
        TournamentTimePickerDialog(
            selectedTime = "$hour:$minute",
            onDismiss = onDismiss,
            onTimeSelected = { time ->
                val parts = time.split(':')
                val localTime = LocalTime(parts[0].toInt(), parts.getOrNull(1)?.toIntOrNull() ?: 0)
                onPicked(LocalDateTime(date, localTime).toInstant(zone).toEpochMilliseconds())
            },
        )
    }
}

/** The key of the "all tournaments" option of the tournament filter. */
private const val ALL_TOURNAMENTS = ""

/** Who wrote what and when, for administrators: table saves and every other change, newest first, with filters. */
@Composable
fun ActivityScreen(
    navController: NavHostController,
    /** The tournament the filter starts on, for example when an administrator opens Activity from a tournament. */
    initialTournamentId: String? = null,
) {
    val presenter = koinInject<ActivityPresenter>()
    var entries by remember { mutableStateOf<List<ActivityEntry>>(emptyList()) }
    var nextCursor by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    // False until the first read ends. Only that read covers the screen with the logo; a search or a filter
    // keeps the filters on screen and shows the logo in the list, with the bar under the top bar.
    var loadedOnce by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var tournaments by remember { mutableStateOf<List<Tournament>>(emptyList()) }
    var tournamentId by rememberSaveable { mutableStateOf(initialTournamentId ?: ALL_TOURNAMENTS) }
    var sourceName by rememberSaveable { mutableStateOf(ActivitySource.ALL.name) }
    val source = ActivitySource.valueOf(sourceName)
    var originName by rememberSaveable { mutableStateOf<String?>(null) }
    val origin = originName?.let { ActivityOrigin.valueOf(it) }
    var fromMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var toMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var periodPicker by remember { mutableStateOf<PeriodEnd?>(null) }
    var personUid by rememberSaveable { mutableStateOf<String?>(null) }
    var personName by rememberSaveable { mutableStateOf<String?>(null) }
    var searchText by rememberSaveable { mutableStateOf("") }
    var appliedSearch by rememberSaveable { mutableStateOf("") }
    var openEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var restoreEntryId by remember { mutableStateOf<String?>(null) }
    var reloadCount by remember { mutableStateOf(0) }
    // Pulling the list down reads it again, like the Reload button.
    var pulled by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val reloadFocusRequester = remember { FocusRequester() }
    val rowFocusRequesters = remember(entries.map(ActivityEntry::id)) { entries.associate { it.id to FocusRequester() } }
    val filter = ActivityFilter(
        tournamentId = tournamentId.ifEmpty { null },
        uid = personUid,
        source = source,
        origin = origin,
        fromMillis = fromMillis,
        toMillis = toMillis,
        text = appliedSearch.trim().ifEmpty { null },
    )

    // Typing does not read the list on every key: the search waits until the typing stops.
    LaunchedEffect(searchText) {
        if (searchText.isNotBlank()) delay(SEARCH_DELAY_MILLIS)
        appliedSearch = searchText
    }

    LaunchedEffect(Unit) {
        when (val result = presenter.loadTournaments()) {
            // Newest first, the same order as the list of tournaments.
            is AppResult.Success -> tournaments = result.value
            // The filter then offers only "all tournaments". The list still works.
            is AppResult.Failure -> Unit
        }
    }

    suspend fun loadPage(cursor: String?) {
        loading = true
        when (val result = presenter.loadPage(filter, cursor)) {
            is AppResult.Success -> {
                entries = if (cursor == null) result.value.entries else entries + result.value.entries
                nextCursor = result.value.nextCursor
            }
            is AppResult.Failure -> error = result.error.toUiText()
        }
        loading = false
        loadedOnce = true
    }

    // A change of a filter reads the list again from the newest entry.
    LaunchedEffect(filter, reloadCount) {
        entries = emptyList()
        nextCursor = null
        loadPage(null)
        pulled = false
    }

    LaunchedEffect(openEntryId, loading) {
        if (openEntryId == null && !loading) {
            val id = restoreEntryId
            if (id != null) rowFocusRequesters[id]?.requestFocus() else reloadFocusRequester.requestFocus()
            restoreEntryId = null
        }
    }

    val filterControls: @Composable (Boolean) -> Unit = { inPanel ->
        ActivityFilterControls(
            inPanel = inPanel,
            tournaments = tournaments,
            tournamentId = tournamentId,
            onTournament = { tournamentId = it },
            source = source,
            onSource = { sourceName = it.name },
            origin = origin,
            onOrigin = { originName = it?.name },
            fromMillis = fromMillis,
            toMillis = toMillis,
            onPickPeriod = { periodPicker = it },
            onClearPeriod = {
                fromMillis = null
                toMillis = null
            },
            personName = if (personUid == null) null else personName ?: personUid,
            onClearPerson = {
                personUid = null
                personName = null
            },
        )
    }
    AppScaffold(
        pullToRefresh = PullToRefresh(pulled) {
            if (!pulled) {
                pulled = true
                reloadCount++
            }
        },
        title = stringResource(Res.string.app_activity),
        isLoading = loading && !loadedOnce,
        showProgress = loading && loadedOnce,
        showBackgroundLogo = loading && !loadedOnce,
        contentLoading = loading && !loadedOnce,
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        actions = {
            AppTopBarButton(
                text = stringResource(Res.string.errors_reload),
                icon = Icons.Default.Refresh,
                onClick = { reloadCount++ },
                focusRequester = reloadFocusRequester,
                enabled = !loading,
            )
        },
    ) {
        val openEntry = entries.firstOrNull { it.id == openEntryId }
        // As Players: the filters at the left of a wide window and the open entry at its right (Ernesto, 2026-12-02).
        ListWithSidePanels(
            filters = {
                AdminSearchField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    clearDescription = stringResource(Res.string.activity_search_clear),
                    modifier = Modifier.fillMaxWidth(),
                )
                filterControls(true)
            },
            detail = openEntry?.let { entry ->
                { beside ->
                    SideDetail(name = "ActivityEntry", title = actionLabel(entry.action), beside = beside, onClose = { openEntryId = null }) {
                        ActivityEntryContent(
                            entry = entry,
                            canFilterByPerson = entry.uid != null && entry.uid != personUid,
                            onFilterByPerson = {
                                personUid = entry.uid
                                personName = entry.name
                                restoreEntryId = null
                                openEntryId = null
                            },
                        )
                    }
                }
            },
        ) { filtersBeside ->
            HideOnScrollArea {
                ScreenColumn(
                    maxWidth = 1200.dp,
                    // No bottom margin: the list reaches the bottom of the window, and its own content padding keeps the space.
                    contentPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 24.dp),
                    // The gap under the filters hides with them (HideOnScrollTabs), so the column adds none.
                    verticalArrangement = Arrangement.Top,
                ) {
                    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
                    // The search and the FILTERS button hide when the list scrolls down and show when it scrolls up.
                    // With the panel at the left, the search goes on top of the filters (Ernesto, 2026-12-02).
                    val filtersBar: @Composable () -> Unit = {
                        if (!filtersBeside) {
                            Row(Modifier.fillMaxWidth().appFocusGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                // Any text of an entry: a player, a person, a tournament, a value.
                                AdminSearchField(
                                    value = searchText,
                                    onValueChange = { searchText = it },
                                    clearDescription = stringResource(Res.string.activity_search_clear),
                                    modifier = Modifier.weight(1f),
                                )
                                FiltersButton(activeCount = filter.activeCount(), onClick = { filtersOpen = true })
                            }
                        }
                    }
                    ActivityTable(
                        filters = filtersBar,
                        loadedCount = entries.size,
                        entries = entries,
                        showEmpty = !loading,
                        filtered = searchText.isNotBlank() || filter.activeCount() > 0,
                        rowFocusRequesters = rowFocusRequesters,
                        hasMore = nextCursor != null,
                        loading = loading,
                        openEntryId = openEntryId,
                        onLoadMore = { scope.launch { loadPage(nextCursor) } },
                        onOpen = {
                            restoreEntryId = it.id
                            openEntryId = it.id
                        },
                    )
                }
            }
        }
    }

    if (filtersOpen) {
        FiltersPage(name = "ActivityFilters", shownCount = null, onBack = { filtersOpen = false }) { filterControls(false) }
    }

    periodPicker?.let { end ->
        PeriodPicker(
            initialMillis = if (end == PeriodEnd.FROM) fromMillis else toMillis?.minus(MILLIS_PER_MINUTE),
            onDismiss = { periodPicker = null },
            onPicked = { millis ->
                // "Until 15:00" keeps the changes of the minute 15:00, so the end of the period is one minute later.
                if (end == PeriodEnd.FROM) fromMillis = millis else toMillis = millis + MILLIS_PER_MINUTE
                periodPicker = null
            },
        )
    }
}

/** How many filters are on, for the FILTERS button. The search does not count: it is beside the button. */
private fun ActivityFilter.activeCount(): Int = listOf(
    tournamentId != null,
    uid != null,
    source != ActivitySource.ALL,
    origin != null,
    fromMillis != null || toMillis != null,
).count { it }

/** The filters of Activity, in the filters page: the tournament, the period, the type, the origin and the person. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ActivityFilterControls(
    tournaments: List<Tournament>,
    tournamentId: String,
    onTournament: (String) -> Unit,
    source: ActivitySource,
    onSource: (ActivitySource) -> Unit,
    origin: ActivityOrigin?,
    onOrigin: (ActivityOrigin?) -> Unit,
    fromMillis: Long?,
    toMillis: Long?,
    onPickPeriod: (PeriodEnd) -> Unit,
    onClearPeriod: () -> Unit,
    personName: String?,
    onClearPerson: () -> Unit,
    /** True in the narrow panel at the left of the list: one column, with the chips wrapping to new lines. */
    inPanel: Boolean = false,
) {
    val allLabel = stringResource(Res.string.activity_all_tournaments)
    val options = remember(tournaments, allLabel) { listOf(ALL_TOURNAMENTS to allLabel) + tournaments.map { it.id to it.name } }
    val tournamentField: @Composable (Modifier) -> Unit = { modifier ->
        SelectField(
            label = stringResource(Res.string.activity_tournament),
            options = options,
            selected = tournamentId,
            onSelect = onTournament,
            modifier = modifier,
        )
    }
    val periodGroup: @Composable (Modifier) -> Unit = { modifier ->
        FilterGroup(stringResource(Res.string.activity_filter_period), modifier) {
            PeriodChip(Res.string.activity_period_from_short, fromMillis, selected = fromMillis != null) { onPickPeriod(PeriodEnd.FROM) }
            PeriodChip(Res.string.activity_period_to_short, toMillis?.minus(MILLIS_PER_MINUTE), selected = toMillis != null) { onPickPeriod(PeriodEnd.TO) }
            if (fromMillis != null || toMillis != null) {
                FocusedIconButton(onClick = onClearPeriod) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.activity_period_clear))
                }
            }
        }
    }
    val personGroup: @Composable () -> Unit = {
        if (personName != null) {
            FilterGroup(stringResource(Res.string.activity_filter_person), Modifier.fillMaxWidth()) {
                FilterChip(
                    selected = true,
                    onClick = onClearPerson,
                    label = { Text(stringResource(Res.string.activity_person_filter, personName), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = { Text("×") },
                )
            }
        }
    }
    if (inPanel) {
        Column(Modifier.fillMaxWidth().appFocusGroup(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            tournamentField(Modifier.fillMaxWidth())
            periodGroup(Modifier.fillMaxWidth())
            TitledFilterGroup(stringResource(Res.string.activity_filter_kind), Modifier.fillMaxWidth()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActivitySource.entries.forEach { value ->
                        FilterChip(selected = source == value, onClick = { onSource(value) }, label = { Text(sourceLabel(value)) })
                    }
                }
            }
            TitledFilterGroup(stringResource(Res.string.activity_filter_origin), Modifier.fillMaxWidth()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = origin == null, onClick = { onOrigin(null) }, label = { Text(stringResource(Res.string.activity_origin_all)) })
                    ActivityOrigin.entries.forEach { value ->
                        FilterChip(selected = origin == value, onClick = { onOrigin(value) }, label = { Text(originLabel(value.wire)) })
                    }
                }
            }
            personGroup()
        }
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().appFocusGroup()) {
        if (maxWidth >= WIDE_FILTERS_MIN_WIDTH) {
            // Two equal columns, so each row lines up: tournament over type on the left, period over origin on the right.
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(FILTER_COLUMN_GAP), verticalAlignment = Alignment.Bottom) {
                    tournamentField(Modifier.weight(1f))
                    periodGroup(Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(FILTER_COLUMN_GAP), verticalAlignment = Alignment.Bottom) {
                    FilterGroup(stringResource(Res.string.activity_filter_kind), Modifier.weight(1f)) {
                        ActivitySource.entries.forEach { value ->
                            WideChip(sourceLabel(value), selected = source == value) { onSource(value) }
                        }
                    }
                    FilterGroup(stringResource(Res.string.activity_filter_origin), Modifier.weight(1f)) {
                        WideChip(stringResource(Res.string.activity_origin_all), selected = origin == null) { onOrigin(null) }
                        ActivityOrigin.entries.forEach { value ->
                            WideChip(originLabel(value.wire), selected = origin == value) { onOrigin(value) }
                        }
                    }
                }
                personGroup()
            }
        } else {
            // One column on a phone. Each filter takes one full line, and the lists of options become menus.
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tournamentField(Modifier.fillMaxWidth())
                periodGroup(Modifier.fillMaxWidth())
                SelectField(
                    label = stringResource(Res.string.activity_filter_kind),
                    options = ActivitySource.entries.map { SelectOption(it, sourceLabel(it)) },
                    selected = source,
                    onSelect = onSource,
                    modifier = Modifier.fillMaxWidth(),
                )
                val allOrigins = stringResource(Res.string.activity_origin_all)
                val originOptions = listOf(SelectOption<ActivityOrigin?>(null, allOrigins)) +
                    ActivityOrigin.entries.map { SelectOption<ActivityOrigin?>(it, originLabel(it.wire)) }
                SelectField(
                    label = stringResource(Res.string.activity_filter_origin),
                    options = originOptions,
                    selected = origin,
                    onSelect = onOrigin,
                    modifier = Modifier.fillMaxWidth(),
                )
                personGroup()
            }
        }
    }
}

/** A titled line of filter chips. The chips share the width of the line. */
@Composable
private fun FilterGroup(title: String, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    TitledFilterGroup(title, modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            content()
        }
    }
}

@Composable
private fun RowScope.WideChip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        modifier = Modifier.weight(1f),
    )
}

/** "From" or "Until", with the chosen day and time when there is one. */
@Composable
private fun RowScope.PeriodChip(word: StringResource, millis: Long?, selected: Boolean, onClick: () -> Unit) {
    val text = stringResource(word) + (millis?.let { " ${shortDateTime(it)}" } ?: "")
    WideChip(text, selected, onClick)
}

/** A short local date and time, with the year only when it is not this year. */
private fun shortDateTime(millis: Long): String {
    val zone = TimeZone.currentSystemDefault()
    val time = Instant.fromEpochMilliseconds(millis).toLocalDateTime(zone)
    val thisYear = Clock.System.now().toLocalDateTime(zone).year
    val day = time.day.toString().padStart(2, '0')
    val month = time.month.number.toString().padStart(2, '0')
    val year = if (time.year == thisYear) "" else "/${time.year % 100}"
    return "$day/$month$year ${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"
}

@Composable
private fun ColumnScope.ActivityTable(
    filters: @Composable () -> Unit,
    loadedCount: Int,
    entries: List<ActivityEntry>,
    showEmpty: Boolean,
    filtered: Boolean,
    rowFocusRequesters: Map<String, FocusRequester>,
    hasMore: Boolean,
    loading: Boolean,
    openEntryId: String?,
    onLoadMore: () -> Unit,
    onOpen: (ActivityEntry) -> Unit,
) {
    val compact = LocalCompactLayout.current
    val listState = rememberPersistentLazyListState("activity")
    ShowTabsAtTop(listState)
    // The filters hide when the list scrolls down and show when it scrolls up or is back at its top.
    HideOnScrollTabs(spaceBelow = 16.dp) { filters() }
    LazyColumnWithScrollbar(
        state = listState,
        // The list reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        scrollbar = MtsScrollbar.Overlay,
        modifier = Modifier.fillMaxWidth().weight(1f).screenFullBleed().appFocusGroup(),
        contentPadding = screenListPadding(bottom = 24.dp),
    ) {
        item(key = "title") {
            // No title over the list, only how many entries it has (Ernesto, 2026-12-02): the bar already says Activity.
            Text(
                pluralStringResource(Res.plurals.activity_loaded_count, loadedCount, loadedCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MtsTheme.spacing.lg, bottom = 8.dp),
            )
        }
        if (entries.isEmpty()) {
            if (showEmpty) {
                // The same empty state as the player app: an icon, a title and a sentence (UX review, 5-dic-2026).
                item(key = "empty") {
                    if (filtered) {
                        AppEmptyState(Icons.Default.Search, stringResource(Res.string.no_matches), stringResource(Res.string.activity_none_match), compact = true)
                    } else {
                        AppEmptyState(Icons.Default.History, stringResource(Res.string.activity_none), stringResource(Res.string.activity_none_message), compact = true)
                    }
                }
            } else {
                // A search or a filter reads the list again: the logo shows here and the filters stay on screen.
                item(key = "loading") { AppLoadingCompact(Modifier.fillMaxWidth()) }
            }
            return@LazyColumnWithScrollbar
        }
        if (!compact) {
            item(key = "header") {
                DataTableHeaderRow {
                    DataTableHeaderText(stringResource(Res.string.activity_col_when), modifier = Modifier.width(WhenColumnWidth))
                    DataTableHeaderText(stringResource(Res.string.activity_col_who), modifier = Modifier.weight(0.6f))
                    DataTableHeaderText(stringResource(Res.string.activity_col_what), modifier = Modifier.weight(1f))
                }
                DataTableDivider()
            }
        }
        items(entries, key = { it.id }) { entry ->
            ListItemMotion {
                DataTableRow(
                    modifier = rowFocusRequesters[entry.id]?.let { Modifier.focusRequester(it) } ?: Modifier,
                    onClick = { onOpen(entry) },
                    highlighted = entry.id == openEntryId,
                ) {
                    if (compact) {
                        // A phone shows what happened first, then where, then when and who on one small line.
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                actionLabel(entry.action),
                                style = LocalTextStyle.current.emphasized(),
                                color = if (entry.action == "table.conflict") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val where = whereLabel(entry)
                            if (where.isNotBlank()) {
                                Text(where, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            PlayersLine(entry)
                            MtsDotSeparatedText(
                                listOf(dateTime(entry.at), personLabel(entry), originLabel(originOf(entry))).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (entry.isTableSave && entry.changes.isNotEmpty()) {
                                Text(pluralStringResource(Res.plurals.activity_changes_count, entry.changes.size, entry.changes.size), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        return@DataTableRow
                    }
                    Text(dateTime(entry.at), modifier = Modifier.width(WhenColumnWidth), style = MaterialTheme.typography.bodySmall)
                    Column(Modifier.weight(0.6f)) {
                        Text(personLabel(entry), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(originLabel(originOf(entry)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            actionLabel(entry.action),
                            style = LocalTextStyle.current.emphasized(),
                            color = if (entry.action == "table.conflict") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val where = whereLabel(entry)
                        if (where.isNotBlank()) {
                            Text(where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        PlayersLine(entry)
                        if (entry.isTableSave && entry.changes.isNotEmpty()) {
                            Text(pluralStringResource(Res.plurals.activity_changes_count, entry.changes.size, entry.changes.size), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                DataTableDivider()
            }
        }
        if (hasMore) {
            item {
                FocusedOutlinedButton(onClick = onLoadMore, enabled = !loading, modifier = Modifier.padding(12.dp)) {
                    ButtonText(stringResource(Res.string.activity_load_more))
                }
            }
        }
    }
}

/**
 * What an entry of the log says: when, who and from where, the tournament and the table, the details and the changes.
 * It shows in the panel at the right of the list, or over the whole screen on a narrow window.
 */
@Composable
private fun ColumnScope.ActivityEntryContent(
    entry: ActivityEntry,
    canFilterByPerson: Boolean,
    onFilterByPerson: () -> Unit,
) {
    SelectionContainer {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(dateTime(entry.at), style = MaterialTheme.typography.bodyMedium)
            MtsDotSeparatedText(
                listOf(personLabel(entry), originLabel(originOf(entry))).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium.emphasized(),
            )
            entry.uid?.let { CopyableText(it, kind = CopiedValue.USER_ID, fontFamily = FontFamily.Monospace) }
            val where = whereLabel(entry)
            if (where.isNotBlank()) Text(where, style = MaterialTheme.typography.bodyMedium)
            PlayersLine(entry)
            entry.version?.let { CopyableText(stringResource(Res.string.activity_version, it), kind = CopiedValue.TABLE_VERSION, value = it.toString()) }
            if (entry.details.isNotEmpty()) {
                Text(stringResource(Res.string.activity_details), style = MaterialTheme.typography.titleSmall)
                entry.details.forEach { (key, value) -> KeyValueRow(key, value) }
            }
            if (entry.isTableSave) {
                Text(stringResource(Res.string.activity_changes), style = MaterialTheme.typography.titleSmall)
                if (entry.changes.isEmpty()) {
                    Text(stringResource(Res.string.activity_no_changes), style = MaterialTheme.typography.bodySmall)
                } else {
                    entry.changes.forEach { ChangeRow(it) }
                }
            }
        }
    }
    if (canFilterByPerson) {
        FocusedOutlinedButton(onClick = onFilterByPerson, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            ButtonText(stringResource(Res.string.activity_only_person))
        }
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    Text("$key: $value", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ChangeRow(change: ActivityFieldChange) {
    MtsCard(style = MtsCardStyle.Tile) {
        Column(Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm)) {
            val field = change.handId?.let { "${stringResource(Res.string.activity_hand, it)} · ${change.field}" } ?: change.field
            Text(field, style = MaterialTheme.typography.bodySmall.emphasized())
            Text("${change.from ?: "–"} → ${change.to ?: "–"}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

/** A change of the activity log comes from the admin app, or from a maintenance script. */
private fun originOf(entry: ActivityEntry): String = entry.source ?: if (entry.uid == SCRIPT_UID) ActivityOrigin.AUTOMATIC.wire else ActivityOrigin.ADMIN_APP.wire

@Composable
private fun personLabel(entry: ActivityEntry): String = entry.name ?: entry.uid ?: stringResource(Res.string.activity_unknown_person)

/** The tournament, and the table or the target of the change. */
@Composable
private fun whereLabel(entry: ActivityEntry): String {
    val roundId = entry.roundId
    val tableId = entry.tableId
    val table = if (roundId != null && tableId != null) stringResource(Res.string.activity_table, roundId, tableId) else null
    return listOfNotNull(entry.tournamentName ?: entry.tournamentId, table, entry.target).joinToString(" · ")
}

/** The players of the table, or the player that the change names. */
@Composable
private fun PlayersLine(entry: ActivityEntry) {
    if (entry.players.isEmpty()) return
    Text(
        entry.players.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall.emphasized(),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun sourceLabel(source: ActivitySource): String = stringResource(
    when (source) {
        ActivitySource.ALL -> Res.string.activity_source_all
        ActivitySource.TABLES -> Res.string.activity_source_tables
        ActivitySource.OTHER -> Res.string.activity_source_other
    },
)

@Composable
private fun originLabel(source: String): String = when (source) {
    "editor", "admin" -> stringResource(Res.string.activity_from_editor)
    "player" -> stringResource(Res.string.activity_from_player)
    "system" -> stringResource(Res.string.activity_from_system)
    else -> source
}

private val ACTION_LABELS: Map<String, StringResource> = mapOf(
    "tournament.create" to Res.string.activity_action_tournament_create,
    "tournament.update" to Res.string.activity_action_tournament_update,
    "tournament.rename" to Res.string.activity_action_tournament_rename,
    "round.clock" to Res.string.activity_action_round_clock,
    "round.control" to Res.string.activity_action_round_control,
    "tournament.delete" to Res.string.activity_action_tournament_delete,
    "player.assign" to Res.string.activity_action_player_assign,
    "player.import" to Res.string.activity_action_player_import,
    "player.substitute" to Res.string.activity_action_player_substitute,
    "player.clearSubstitution" to Res.string.activity_action_player_clear_substitution,
    "team.update" to Res.string.activity_action_team_update,
    "member.add" to Res.string.activity_action_member_add,
    "member.remove" to Res.string.activity_action_member_remove,
    "account.send" to Res.string.activity_action_account_send,
    "player.email" to Res.string.activity_action_player_email,
    "user.create" to Res.string.activity_action_user_create,
    "user.passwordReset" to Res.string.activity_action_user_password_reset,
    "user.update" to Res.string.activity_action_user_update,
    "user.disable" to Res.string.activity_action_user_disable,
    "user.delete" to Res.string.activity_action_user_delete,
    "user.enable" to Res.string.activity_action_user_enable,
    "user.photo" to Res.string.activity_action_user_photo,
    "user.photo.remove" to Res.string.activity_action_user_photo_remove,
    "user.permissions" to Res.string.activity_action_user_permissions,
    "role.create" to Res.string.activity_action_role_create,
    "role.update" to Res.string.activity_action_role_update,
    "role.delete" to Res.string.activity_action_role_delete,
    "registry.create" to Res.string.activity_action_registry_create,
    "registry.update" to Res.string.activity_action_registry_update,
    "registry.photo" to Res.string.activity_action_registry_photo,
    "registry.delete" to Res.string.activity_action_registry_delete,
    "table.save" to Res.string.activity_action_table_save,
    "table.reset" to Res.string.activity_action_table_reset,
    "table.conflict" to Res.string.activity_action_table_conflict,
    "script.run" to Res.string.activity_action_script_run,
    "registration.update" to Res.string.activity_action_registration_update,
    "registration.draw" to Res.string.activity_action_registration_draw,
    "tournament.playerCount" to Res.string.activity_action_tournament_player_count,
)

/** A new action of the server shows its code until the app has a text for it. */
@Composable
private fun actionLabel(action: String): String = ACTION_LABELS[action]?.let { stringResource(it) } ?: action

private fun dateTime(millis: Long): String = localizedDateTimeOrNull(Instant.fromEpochMilliseconds(millis).toString()).orEmpty()
