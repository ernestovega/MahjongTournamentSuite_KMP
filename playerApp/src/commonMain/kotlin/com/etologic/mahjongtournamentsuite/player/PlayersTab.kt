package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Info
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.usecase.PlayerProfile
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.CompactTab
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTabRow
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerCountryAndEma
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.hideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberHideOnScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentText
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.player_position
import mahjongtournamentsuite.playerapp.generated.resources.player_tournaments_all
import mahjongtournamentsuite.playerapp.generated.resources.players_search_empty
import mahjongtournamentsuite.playerapp.generated.resources.players_search_hint
import mahjongtournamentsuite.playerapp.generated.resources.ranking_teams
import mahjongtournamentsuite.playerapp.generated.resources.scope_player
import mahjongtournamentsuite.playerapp.generated.resources.scope_players
import mahjongtournamentsuite.playerapp.generated.resources.scope_tournament
import mahjongtournamentsuite.playerapp.generated.resources.tab_info
import mahjongtournamentsuite.playerapp.generated.resources.tab_my_results
import mahjongtournamentsuite.playerapp.generated.resources.tab_ranking
import mahjongtournamentsuite.playerapp.generated.resources.tab_results
import mahjongtournamentsuite.playerapp.generated.resources.tab_stats
import mahjongtournamentsuite.playerapp.generated.resources.tab_tables
import mahjongtournamentsuite.playerapp.generated.resources.tables_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.tables_player_empty_message
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton

/** The test tag of the search field of the player list. */
const val PLAYER_SEARCH_TAG = "player-search"

/** One line of the player list of a tournament. */
internal data class PlayerListRow(
    val slotId: Int,
    val name: String,
    val country: String?,
    val team: String?,
    val position: Int?,
    val mine: Boolean,
)

/** The players of the tournament by name, each with the place in the ranking and the team. */
internal fun PlayerTournamentView.playerRows(): List<PlayerListRow> {
    val positions = rankings.players.associate { it.playerId to it.position }
    return players.values
        .map { entry ->
            PlayerListRow(
                slotId = entry.slotId,
                name = nameOf(entry.slotId),
                country = entry.country.takeIf { it.isNotBlank() },
                team = if (tournament.isTeams) teamNames[entry.team] else null,
                position = positions[entry.slotId],
                mine = entry.slotId == mySlotId,
            )
        }
        .sortedWith(compareBy<PlayerListRow> { it.name.lowercase() }.thenBy { it.slotId })
}

/** True when the line has every word of [query] in the name, the country or the team. Accents and case do not count. */
internal fun PlayerListRow.matches(query: String): Boolean {
    val words = query.split(' ', '\t').map(::normalizeSearchText).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val text = listOfNotNull(name, country, team).joinToString(" ") { normalizeSearchText(it) }
    return words.all { it in text }
}

/** The Players tab of a tournament: the players, with a search on top. A tap opens the screen of the player ([onSelect]). */
@Composable
internal fun PlayersTab(view: PlayerTournamentView, onSelect: (Int) -> Unit) {
    PlayerList(view, onSelect)
}

@Composable
private fun PlayerList(view: PlayerTournamentView, onSelect: (Int) -> Unit) {
    var query by rememberPersistentText("players-search", "")
    val rows = remember(view) { view.playerRows() }
    val shown = rows.filter { it.matches(query.orEmpty()) }
    val listState = rememberPersistentLazyListState("players")
    ShowTabsAtTop(listState)
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalFabClearance.current),
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = query.orEmpty(),
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().testTag(PLAYER_SEARCH_TAG),
                singleLine = true,
                // The title is short. The hint, which is longer, shows while the person types.
                label = { Text(stringResource(Res.string.filter_search_label)) },
                placeholder = { Text(stringResource(Res.string.players_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (query.isNullOrEmpty()) {
                    null
                } else {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = stringResource(Res.string.filter_clear))
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.players_search_empty),
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
        items(shown, key = { it.slotId }) { row -> ListItemMotion { PlayerListCard(row) { onSelect(row.slotId) } } }
    }
}

@Composable
internal fun PlayerListCard(row: PlayerListRow, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.entrance().fillMaxWidth(),
        border = if (row.mine) BorderStroke(2.dp, colors.primary) else null,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlayerFlag(row.country)
            Column(Modifier.weight(1f)) {
                // The names of the players are always bold, on two lines when they are long.
                NameText(row.name)
                row.team?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            row.position?.let {
                Text(stringResource(Res.string.player_position, it), style = MaterialTheme.typography.labelLarge.inTextFont(), color = colors.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colors.onSurfaceVariant)
        }
    }
}

/** The tabs of the screen of a player. The values are fixed ids, used in [TournamentPlayerRoute]. */
internal object PlayerTab {
    const val TABLES = 0
    const val STATISTICS = 1
    const val SUMMARY = 2

    /** The tabs in the order of the tab row. */
    val order: List<Int> = listOf(TABLES, SUMMARY, STATISTICS)
}

/** The photo in the top bar is as tall as the name and the line under it. */
private val TopBarPhotoSize = 40.dp

/**
 * The screen of one player of a tournament, over the tournament screen: the tables and the statistics of the player,
 * in two tabs. Back goes to the screen that opened it, with its tab and its scroll as they were.
 */
@Composable
internal fun TournamentPlayerScreen(navController: NavHostController, route: TournamentPlayerRoute) {
    val (view, message) = rememberTournamentView(route.tournamentId)
    val slotId = route.slotId
    // The photo, the country and the EMA number of the player, for the top bar.
    val statistics = koinInject<PlayerStatisticsPresenter>()
    val scope = rememberCoroutineScope()
    val profile by produceState<PlayerProfile?>(null, route.tournamentId, slotId) {
        value = (statistics.tournament(route.tournamentId) as? AppResult.Success)?.value?.profiles?.get(slotId)
    }
    var tab by rememberPersistentInt("playerTab", route.tab)
    // 1 when the choice "All" shows the statistics of the player over all the tournaments.
    var allTournaments by rememberPersistentInt("playerAllTournaments", 0)
    // The statistics tell this screen when they load, so the progress bar stays until the content shows.
    var statisticsLoading by remember { mutableStateOf(false) }
    // The tab row hides when the content scrolls down and shows when it scrolls up.
    val hideOnScroll = rememberHideOnScrollState()
    // Back and the contact button: the profile stays on the screens of the tournaments and of the tournament.
    AppScaffold(
        title = view?.takeIf { slotId in it.players }?.nameOf(slotId) ?: profile?.name ?: stringResource(Res.string.scope_player),
        // Photo on the left, name as the title, flag and EMA number under it.
        titleLeading = profile?.let { { PlayerPhoto(it.photoUrl, it.name, size = TopBarPhotoSize) } },
        subtitleContent = profile?.takeIf { it.country.isNotBlank() || it.emaId.isNotBlank() }?.let { { PlayerCountryAndEma(it.country, it.emaId) } },
        isLoading = (view == null && message == null) || (tab == PlayerTab.STATISTICS && statisticsLoading),
        contentLoading = view == null && message == null,
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        actions = { ContactTopBarButton(navController) },
    ) {
        CompositionLocalProvider(LocalHideOnScroll provides hideOnScroll) {
            ScreenColumn(maxWidth = Dp.Infinity, contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (view == null) {
                    MessageDialog(message)
                    return@ScreenColumn
                }
                HideOnScrollTabs(tab) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        MtsTabRow(selectedTabIndex = PlayerTab.order.indexOf(tab).coerceAtLeast(0), modifier = Modifier.widthIn(max = TournamentColumnWidth)) {
                            PlayerTab.order.forEach { id ->
                                CompactTab(
                                    selected = tab == id,
                                    onClick = { tab = id },
                                    title = when (id) {
                                        PlayerTab.TABLES -> stringResource(Res.string.tab_tables)
                                        PlayerTab.SUMMARY -> stringResource(if (slotId == view.mySlotId) Res.string.tab_my_results else Res.string.tab_results)
                                        else -> stringResource(Res.string.tab_stats)
                                    },
                                    trackingName = when (id) {
                                        PlayerTab.TABLES -> "PlayerTables"
                                        PlayerTab.SUMMARY -> "PlayerResults"
                                        else -> "PlayerStatistics"
                                    },
                                    icon = {
                                        val icon = when (id) {
                                            PlayerTab.TABLES -> Icons.Default.TableRestaurant
                                            PlayerTab.SUMMARY -> Icons.Default.TableChart
                                            else -> StatisticsIcon
                                        }
                                        Icon(icon, contentDescription = null, Modifier.size(20.dp))
                                    },
                                )
                            }
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).align(Alignment.CenterHorizontally).hideOnScroll(hideOnScroll)
                        .widthIn(max = TournamentColumnWidth).fillMaxWidth(),
                ) {
                    MessageDialog(message)
                    if (slotId !in view.players) {
                        // A saved screen of a player that the tournament no longer has.
                        Box(Modifier.padding(16.dp)) {
                            AppEmptyState(Icons.Default.People, stringResource(Res.string.tables_empty_title), stringResource(Res.string.tables_player_empty_message))
                        }
                        return@Column
                    }
                    // The choice of another tournament of the player opens the same player there, in place of this screen.
                    val selector: (@Composable () -> Unit)? = profile?.emaId?.takeIf { it.isNotBlank() }?.let { emaId ->
                        {
                            PlayerTournamentSelector(emaId, view.tournament, all = allTournaments == 1 && tab == PlayerTab.STATISTICS) { otherId ->
                                when (otherId) {
                                    ALL_TOURNAMENTS -> {
                                        allTournaments = 1
                                        tab = PlayerTab.STATISTICS
                                        return@PlayerTournamentSelector
                                    }
                                    view.tournament.id -> {
                                        allTournaments = 0
                                        return@PlayerTournamentSelector
                                    }
                                }
                                scope.launch {
                                    val data = (statistics.tournament(otherId) as? AppResult.Success)?.value ?: return@launch
                                    val otherSlot = data.profiles.entries.firstOrNull { it.value.emaId == emaId }?.key ?: return@launch
                                    navController.navigate(TournamentPlayerRoute(otherId, otherSlot, tab)) {
                                        popUpTo<TournamentPlayerRoute> { inclusive = true }
                                    }
                                }
                            }
                        }
                    }
                    val allOf = profile?.emaId?.takeIf { allTournaments == 1 && it.isNotBlank() }
                    if (tab == PlayerTab.SUMMARY && view.tables.any { slotId in it.playerSlots() }) {
                        PlayerSummaryTab(view, slotId, emaId = profile?.emaId, top = selector)
                    } else {
                        PlayerContent(view, slotId, tab, allOf, { statisticsLoading = it }, selector) { table ->
                            navController.navigate(TableRoute(route.tournamentId, table.roundId, table.tableId))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.PlayerContent(
    view: PlayerTournamentView,
    slotId: Int,
    tab: Int,
    /** The EMA number of the player when the choice "All" shows the statistics over all the tournaments. */
    allOf: String?,
    onStatisticsLoading: (Boolean) -> Unit,
    /** Above the tables and above the statistics: the choice of another tournament of the player. */
    top: (@Composable () -> Unit)?,
    onOpenTable: (PlayerTable) -> Unit,
) {
    val ranking = view.rankings.players.firstOrNull { it.playerId == slotId }
    val tables = view.tables.filter { slotId in it.playerSlots() }.sortedBy { it.roundId }
    if (tab == PlayerTab.STATISTICS && allOf != null) {
        PersonStatisticsTab(allOf, onLoadingChange = onStatisticsLoading, top = top)
    } else if (tab == PlayerTab.STATISTICS) {
        val places = remember(view, slotId) { view.rankingsByRound().placesOfPlayer(slotId) }
        PlayerSlotStatisticsTab(
            view.tournament.id,
            slotId,
            ranking = ranking,
            places = places,
            playerCount = view.players.size,
            onLoadingChange = onStatisticsLoading,
            top = top,
        )
    } else if (tables.isEmpty()) {
        top?.let { Box(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) { it() } }
        Box(Modifier.padding(16.dp)) {
            AppEmptyState(Icons.Default.People, stringResource(Res.string.tables_empty_title), stringResource(Res.string.tables_player_empty_message))
        }
    } else {
        // Each player has its own scroll position.
        val state = rememberPersistentLazyListState("player-tables-$slotId")
        Box(Modifier.weight(1f)) {
            LazyColumn(
                state = state,
                // The draggable scrollbar of the tables is the scrollbar of this list.
                modifier = Modifier.fillMaxSize().scrollIndicators(state, scrollbar = MtsScrollbar.None),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalFabClearance.current),
            ) {
                top?.let { item(key = "tournament") { it() } }
                items(tables, key = { "${it.roundId}_${it.tableId}" }) { table ->
                    TableSummaryCard(view, table, highlightSlot = slotId, showRound = true) { onOpenTable(table) }
                }
            }
            TableScrollbar(state, tables, Modifier.align(Alignment.CenterEnd))
        }
    }
}

/**
 * The tournaments of the player with the EMA number [emaId], the newest first, after the choice "All" ([ALL_TOURNAMENTS]).
 * [current] is chosen, or "All" when [all]. A choice gives its id to [onSelect]. Until the list loads, only [current] is in it.
 */
@Composable
private fun PlayerTournamentSelector(emaId: String, current: Tournament, all: Boolean, onSelect: (String) -> Unit) {
    val presenter = koinInject<PlayerStatisticsPresenter>()
    val tournaments by produceState(listOf(current), emaId, current.id) {
        val played = (presenter.person(emaId) as? AppResult.Success)?.value?.tournaments?.map { it.first } ?: return@produceState
        value = (if (played.any { it.id == current.id }) played else played + current).reversed()
    }
    // The title goes above the dropdown, as in the forms (Ernesto, 2026-12-02).
    FieldTitlesAbove {
        SelectField(
            label = stringResource(Res.string.scope_tournament),
            // "All" goes first: the statistics of the player over all the tournaments.
            options = listOf(ALL_TOURNAMENTS to stringResource(Res.string.player_tournaments_all)) + tournaments.map { it.id to it.name },
            selected = if (all) ALL_TOURNAMENTS else current.id,
            onSelect = onSelect,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The key of the choice "All" of the tournaments of a player. A tournament id is never empty. */
private const val ALL_TOURNAMENTS = ""

/** The tabs of the tournament screen. The values are fixed ids, saved through a page refresh. [visible] gives the order. */
internal object MainTab {
    const val TABLES = 0
    const val RANKING = 1
    const val PLAYERS = 2
    const val STATISTICS = 3
    const val INFO = 4
    const val TEAMS = 5

    /**
     * The tabs in their order. Teams shows only in a tournament with teams, after Players. Before the draw, while the
     * tournament takes registrations, only Players (the registrations) and Info have content.
     */
    fun visible(isTeams: Boolean, inRegistration: Boolean = false): List<Int> = if (inRegistration) {
        listOf(PLAYERS, INFO)
    } else if (isTeams) {
        listOf(TABLES, RANKING, PLAYERS, TEAMS, STATISTICS, INFO)
    } else {
        listOf(TABLES, RANKING, PLAYERS, STATISTICS, INFO)
    }

    fun title(id: Int): StringResource = when (id) {
        TABLES -> Res.string.tab_tables
        RANKING -> Res.string.tab_ranking
        PLAYERS -> Res.string.scope_players
        TEAMS -> Res.string.ranking_teams
        STATISTICS -> Res.string.tab_stats
        else -> Res.string.tab_info
    }

    /** The icon of a tab, over its word in the row and beside it in the three-dots menu. */
    fun icon(id: Int): ImageVector = when (id) {
        TABLES -> Icons.Default.TableRestaurant
        RANKING -> Icons.Default.Leaderboard
        PLAYERS -> Icons.Default.Person
        TEAMS -> Icons.Default.Groups
        STATISTICS -> StatisticsIcon
        // Outlined, so the round "i" reads lighter than a full circle (Ernesto, 2026-11-26).
        else -> Icons.Outlined.Info
    }

    /** A fixed name for the analytics. It does not change with the language. */
    fun trackingName(id: Int): String = when (id) {
        TABLES -> "Tables"
        RANKING -> "Ranking"
        PLAYERS -> "Players"
        TEAMS -> "Teams"
        STATISTICS -> "Statistics"
        else -> "Info"
    }
}
