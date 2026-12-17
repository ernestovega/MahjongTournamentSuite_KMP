package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.usecase.PlayerProfile
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRoundTabs
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTitledDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerCountryAndEma
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.StatCard
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.bleedHorizontally
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentText
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.navigation.openingEach
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.player_all_tournaments_button
import mahjongtournamentsuite.playerapp.generated.resources.player_all_tournaments_title
import mahjongtournamentsuite.playerapp.generated.resources.player_position
import mahjongtournamentsuite.playerapp.generated.resources.player_tables_title
import mahjongtournamentsuite.playerapp.generated.resources.players_search_empty
import mahjongtournamentsuite.playerapp.generated.resources.ranking_teams
import mahjongtournamentsuite.playerapp.generated.resources.scope_me
import mahjongtournamentsuite.playerapp.generated.resources.scope_player
import mahjongtournamentsuite.playerapp.generated.resources.stats_title
import mahjongtournamentsuite.playerapp.generated.resources.tab_info
import mahjongtournamentsuite.playerapp.generated.resources.tab_ranking
import mahjongtournamentsuite.playerapp.generated.resources.tab_registrations
import mahjongtournamentsuite.playerapp.generated.resources.tab_tables
import mahjongtournamentsuite.playerapp.generated.resources.tables_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.tables_player_empty_message
import mahjongtournamentsuite.playerapp.generated.resources.tables_team_empty
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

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
    // Before the first hand every player is first with 0 points: no place then (Ernesto, 17-dic-2026).
    val positions = if (rankings.hasResults) rankings.players.associate { it.playerId to it.position } else emptyMap()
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
            MtsSearchBox(
                value = query.orEmpty(),
                onValueChange = { query = it },
                searchDescription = stringResource(Res.string.filter_search_label),
                clearDescription = stringResource(Res.string.filter_clear),
                tag = PLAYER_SEARCH_TAG,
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
    MtsCard(
        onClick = onClick,
        modifier = Modifier.entrance().fillMaxWidth(),
        // The own line is filled with the green of a selected item, as the own line of the ranking (Ernesto, 15-dic-2026).
        containerColor = if (row.mine) MtsTheme.colors.selection else MtsCardDefaults.containerColor(MtsCardStyle.Raised),
        contentColor = if (row.mine) colors.onPrimary else colors.onSurface,
    ) {
        val soft = if (row.mine) colors.onPrimary else colors.onSurfaceVariant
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
                    Text(it, style = MaterialTheme.typography.bodySmall, color = soft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            row.position?.let {
                Text(stringResource(Res.string.player_position, it), style = MaterialTheme.typography.labelLarge.inTextFont(), color = soft)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = soft)
        }
    }
}

/** The parts of the old tabs of the screen of a player. The route keeps the value, so saved links still open. */
internal object PlayerTab {
    const val TABLES = 0
    const val STATISTICS = 1
    const val SUMMARY = 2
}

/** The test tag of the button of the screen of a player that shows the statistics of all the tournaments. */
const val PLAYER_ALL_TOURNAMENTS_TAG = "player-all-tournaments"

/** The test tag of the name of the tournament over the statistics of a player in it. */
const val PLAYER_TOURNAMENT_TITLE_TAG = "player-tournament-title"

/** The test tag of the title "All tournaments" over the statistics of a player in all the tournaments. */
const val PLAYER_ALL_TOURNAMENTS_TITLE_TAG = "player-all-tournaments-title"

/**
 * A title separator over a part of the page of a player, as big as the title "Tournaments" of the statistics
 * (Ernesto, 16-dic-2026), in its own letters.
 */
@Composable
private fun SectionTitle(title: String, titleModifier: Modifier) {
    MtsTitledDivider(title, titleModifier = titleModifier, style = MaterialTheme.typography.headlineMedium.holdingTitle(), color = Color.Unspecified, allCaps = false)
}

/** The photo in the top bar is as tall as the name and the line under it. */
private val TopBarPhotoSize = 40.dp

/**
 * The screen of one player of a tournament, over the tournament screen, in one page with no tabs (navigation review,
 * 9-dic-2026): the place, all the rounds in one table, the statistics and the tables. A button at the end shows the
 * statistics of the player over all the tournaments. Back goes to the screen that opened it, as it was.
 */
@Composable
internal fun TournamentPlayerScreen(navController: NavHostController, route: TournamentPlayerRoute) {
    val (view, message) = rememberTournamentView(route.tournamentId)
    val slotId = route.slotId
    // The photo, the country and the EMA number of the player, for the top bar.
    val statistics = koinInject<PlayerStatisticsPresenter>()
    val profile by produceState<PlayerProfile?>(null, route.tournamentId, slotId) {
        value = (statistics.tournament(route.tournamentId) as? AppResult.Success)?.value?.profiles?.get(slotId)
    }
    // 1 once the page shows the statistics of the player over all the tournaments, under those of this one.
    var allTournaments by rememberPersistentInt("playerAllTournaments", 0)
    // The statistics tell this screen when they load, so the progress bar stays until the content shows.
    var statisticsLoading by remember { mutableStateOf(false) }
    // Back and the contact button: the profile stays on the screens of the tournaments and of the tournament.
    AppScaffold(
        title = view?.takeIf { slotId in it.players }?.nameOf(slotId) ?: profile?.name ?: stringResource(Res.string.scope_player),
        // Photo on the left, name as the title, flag and EMA number under it.
        titleLeading = profile?.let { { PlayerPhoto(it.photoUrl, it.name, size = TopBarPhotoSize) } },
        subtitleContent = profile?.takeIf { it.country.isNotBlank() || it.emaId.isNotBlank() }?.let { { PlayerCountryAndEma(it.country, it.emaId) } },
        isLoading = (view == null && message == null) || statisticsLoading,
        contentLoading = view == null && message == null,
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        actions = { ContactTopBarButton(navController) },
    ) {
        ScreenColumn(maxWidth = Dp.Infinity, contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            if (view == null) {
                MessageDialog(message)
                return@ScreenColumn
            }
            MessageDialog(message)
            TournamentPlayerPage(
                navController,
                view,
                slotId,
                emaId = profile?.emaId?.takeIf { it.isNotBlank() },
                allTournaments = allTournaments == 1,
                onShowAllTournaments = { allTournaments = 1 },
                onLoadingChange = { statisticsLoading = it },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * The page of a player in a tournament: under the name of the tournament, the place, the rounds, the statistics and the
 * tables; then the statistics of all the tournaments of the player, under the title "All tournaments", once
 * [allTournaments] is true (Ernesto, 17-dic-2026: they follow in the same scroll, in place of their button). Its own screen for any player, and the Stats tab of the
 * tournament for the signed-in player (Ernesto, 17-dic-2026: a tab in place of the button "See all your stats" of Me).
 * The floating button "Share my results" goes with it once the player has a result.
 */
@Composable
internal fun TournamentPlayerPage(
    navController: NavHostController,
    view: PlayerTournamentView,
    slotId: Int,
    emaId: String?,
    allTournaments: Boolean,
    onShowAllTournaments: () -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
    /** Above the page, such as the choice of the player in the Stats tab. */
    top: (@Composable () -> Unit)? = null,
) {
    // The rounds of the player in one table, to share, from a floating button (Ernesto, 15-dic-2026).
    val withFab = slotId in view.players && view.hasResultsOf(slotId)
    Box(modifier.fillMaxWidth()) {
        ShareResultsFabClearance(withFab) {
            Column(contentModifier.fillMaxHeight().align(Alignment.TopCenter).widthIn(max = PlayerStatisticsWidth).fillMaxWidth()) {
                if (slotId !in view.players) {
                    // A saved screen of a player that the tournament no longer has.
                    Box(Modifier.padding(16.dp)) {
                        AppEmptyState(Icons.Default.People, stringResource(Res.string.tables_empty_title), stringResource(Res.string.tables_player_empty_message))
                    }
                    return@Column
                }
                val ranking = view.rankings.players.firstOrNull { it.playerId == slotId }
                val tables = view.tables.filter { slotId in it.playerSlots() }.sortedBy { it.roundId }
                val places = remember(view, slotId) { view.rankingsByRound().placesOfPlayer(slotId) }
                PlayerSlotStatisticsTab(
                    view.tournament.id,
                    slotId,
                    ranking = ranking,
                    places = places,
                    playerCount = view.players.size,
                    onLoadingChange = onLoadingChange,
                    top = {
                        top?.invoke()
                        // The statistics above are of this tournament only: its name heads them (Ernesto, 17-dic-2026).
                        SectionTitle(view.tournament.name, Modifier.testTag(PLAYER_TOURNAMENT_TITLE_TAG))
                    },
                    // One table at a time, chosen by its round (Ernesto, 15-dic-2026: not all of them in the scroll).
                    trailing = tables.takeIf { it.isNotEmpty() }?.let {
                        { modifier ->
                            TablesByRoundCard(
                                view,
                                tables,
                                key = "player-$slotId",
                                highlight = { slotId },
                                modifier = modifier,
                                onOpen = navController.openingEach { table: PlayerTable -> TableRoute(view.tournament.id, table.roundId, table.tableId) },
                            )
                        }
                    },
                    bottom = {
                        when {
                            emaId == null -> Unit
                            allTournaments -> {
                                SectionTitle(stringResource(Res.string.player_all_tournaments_title), Modifier.testTag(PLAYER_ALL_TOURNAMENTS_TITLE_TAG))
                                PersonStatisticsSection(emaId, onLoadingChange = onLoadingChange)
                            }
                            else -> OutlinedButton(onClick = onShowAllTournaments, modifier = Modifier.fillMaxWidth().testTag(PLAYER_ALL_TOURNAMENTS_TAG)) {
                                ButtonText(stringResource(Res.string.player_all_tournaments_button))
                            }
                        }
                    },
                )
            }
        }
        if (withFab) ShareResultsFab(view, slotId, emaId, Modifier.align(Alignment.BottomEnd))
    }
}

/**
 * The statistics of a player go in columns on a wide screen (Ernesto, 15-dic-2026): up to three columns of cards, not
 * the single column of the tournament screen.
 */
private val PlayerStatisticsWidth = 1520.dp

/** The test tag of the card of the tables of a player or of a team. */
internal const val TABLES_CARD_TAG = "tables-card"

/**
 * The tables of a player or of a team, one round at a time: the round tabs choose which (Ernesto, 15-dic-2026: not all
 * of them in the scroll). It opens on the round in play, or the next one, and on the last one when all are played.
 * [highlight] gives the seat to mark in each table.
 */
@Composable
private fun TablesByRoundCard(
    view: PlayerTournamentView,
    tables: List<PlayerTable>,
    key: String,
    highlight: (PlayerTable) -> Int?,
    modifier: Modifier = Modifier,
    onOpen: (PlayerTable) -> Unit,
) {
    val rounds = tables.map { it.roundId }.distinct().sorted()
    val start = (tables.filter { !it.isComplete }.minOfOrNull { it.roundId } ?: rounds.last())
    var chosen by rememberSaveable(key) { mutableStateOf(start) }
    val round = chosen.takeIf { it in rounds } ?: start
    StatCard(stringResource(Res.string.player_tables_title), modifier.testTag(TABLES_CARD_TAG)) {
        // The tabs reach both sides of the card, over its margins (Ernesto, 15-dic-2026).
        MtsRoundTabs(
            rounds = rounds,
            selected = round,
            onSelect = { it?.let { r -> chosen = r } },
            modifier = Modifier.bleedHorizontally(MtsTheme.spacing.lg),
        )
        tables.filter { it.roundId == round }.sortedBy { it.tableId }.forEach { table ->
            TableSummaryCard(view, table, highlightSlot = highlight(table), showRound = true, onClick = onOpen.forItem(table))
        }
    }
}

/**
 * The screen of one team of a tournament, in one page (navigation review, 9-dic-2026): its place, its players, its
 * statistics and its tables. The ranking of the teams opens it. Back goes to the screen that opened it.
 */
@Composable
internal fun TournamentTeamScreen(navController: NavHostController, route: TournamentTeamRoute) {
    val (view, message) = rememberTournamentView(route.tournamentId)
    val teamId = route.teamId
    var statisticsLoading by remember { mutableStateOf(false) }
    AppScaffold(
        title = view?.teamNameOf(teamId) ?: stringResource(Res.string.ranking_teams),
        subtitle = view?.tournament?.name,
        shortSubtitle = view?.tournament?.shortName,
        isLoading = (view == null && message == null) || statisticsLoading,
        contentLoading = view == null && message == null,
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        actions = { ContactTopBarButton(navController) },
    ) {
        ScreenColumn(maxWidth = Dp.Infinity, contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            if (view == null) {
                MessageDialog(message)
                return@ScreenColumn
            }
            Column(Modifier.weight(1f).align(Alignment.CenterHorizontally).widthIn(max = TournamentColumnWidth).fillMaxWidth()) {
                MessageDialog(message)
                val members = view.membersOf(teamId)
                if (members.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        AppEmptyState(Icons.Default.Groups, stringResource(Res.string.tables_empty_title), stringResource(Res.string.tables_team_empty))
                    }
                    return@Column
                }
                val tables = remember(view, teamId) { view.tablesOfTeam(teamId) }
                TeamStatisticsTab(
                    tournamentId = view.tournament.id,
                    members = members,
                    ranking = view.rankings.teams.firstOrNull { it.teamId == teamId },
                    places = remember(view, teamId) { view.rankingsByRound().placesOfTeam(teamId) },
                    teamCount = view.rankings.teams.size,
                    onOpenPlayer = navController.openingEach { slot: Int -> TournamentPlayerRoute(route.tournamentId, slot) },
                    onLoadingChange = { statisticsLoading = it },
                    bottom = {
                        if (tables.isNotEmpty()) {
                            val members = members.toSet()
                            TablesByRoundCard(
                                view,
                                tables,
                                key = "team-$teamId",
                                highlight = { table -> table.playerSlots().firstOrNull { it in members } },
                                modifier = Modifier.fillMaxWidth(),
                                onOpen = navController.openingEach { table: PlayerTable -> TableRoute(route.tournamentId, table.roundId, table.tableId) },
                            )
                        }
                    },
                )
            }
        }
    }
}

/** The tabs of the tournament screen. The values are fixed ids, saved through a page refresh. [visible] gives the order. */
internal object MainTab {
    const val TABLES = 0
    const val RANKING = 1

    /** The registrations, before the draw. The players of a drawn tournament are in the ranking. */
    const val PLAYERS = 2
    const val INFO = 4

    /** What the signed-in player has in the tournament: the own table, place, rounds and team. */
    const val ME = 6

    /** The page of the signed-in player: the place, the rounds, the statistics and the tables (Ernesto, 17-dic-2026). */
    const val STATS = 7

    /**
     * The tabs in their order, one row of five at most, all with their words on a phone (navigation review, 9-dic-2026).
     * A player of the tournament gets Me first, and the own Stats between Tables and Info (Ernesto, 17-dic-2026: in place
     * of the button "See all your stats" of Me, one click less). Anyone else gets Info first. Before the draw, while the tournament takes
     * registrations, only Info and the registrations have content. The teams are a ranking and the statistics of the
     * tournament are at the end of Info.
     */
    fun visible(plays: Boolean, inRegistration: Boolean = false): List<Int> = when {
        inRegistration -> listOf(INFO, PLAYERS)
        plays -> listOf(ME, RANKING, TABLES, STATS, INFO)
        else -> listOf(INFO, RANKING, TABLES)
    }

    /** The tab that a tournament opens on, and that the back returns to before it leaves: the first one. */
    fun start(visible: List<Int>): Int = visible.first()

    fun title(id: Int): StringResource = when (id) {
        ME -> Res.string.scope_me
        TABLES -> Res.string.tab_tables
        RANKING -> Res.string.tab_ranking
        STATS -> Res.string.stats_title
        PLAYERS -> Res.string.tab_registrations
        else -> Res.string.tab_info
    }

    /** The icon of a tab, over its word in the row. */
    fun icon(id: Int): ImageVector = when (id) {
        ME -> Icons.Default.AccountCircle
        TABLES -> Icons.Default.TableRestaurant
        RANKING -> Icons.Default.Leaderboard
        STATS -> StatisticsIcon
        PLAYERS -> Icons.Default.HowToReg
        // Outlined, so the round "i" reads lighter than a full circle (Ernesto, 2026-11-26).
        else -> Icons.Outlined.Info
    }

    /** A fixed name for the analytics. It does not change with the language. */
    fun trackingName(id: Int): String = when (id) {
        ME -> "Me"
        TABLES -> "Tables"
        RANKING -> "Ranking"
        STATS -> "Stats"
        PLAYERS -> "Registrations"
        else -> "Info"
    }
}
