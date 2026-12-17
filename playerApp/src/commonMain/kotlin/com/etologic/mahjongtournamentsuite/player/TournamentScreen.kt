package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.CompactTab
import com.etologic.mahjongtournamentsuite.presentation.components.DraggableScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTagged
import com.etologic.mahjongtournamentsuite.presentation.components.EntranceScope
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LastPlaceIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTabRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTableCard
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.NumberAndFlagEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.PositionTrophy
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SeatDisplay
import com.etologic.mahjongtournamentsuite.presentation.components.SeatLevelMedal
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.components.WindEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.hideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberHideOnScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentText
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.tileEdge
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.navigation.openingEach
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDateRange
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import kotlinx.coroutines.flow.map
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.round_n
import mahjongtournamentsuite.playerapp.generated.resources.scope_tournament
import mahjongtournamentsuite.playerapp.generated.resources.stats_round_table
import mahjongtournamentsuite.playerapp.generated.resources.status_finished
import mahjongtournamentsuite.playerapp.generated.resources.table_hands_done
import mahjongtournamentsuite.playerapp.generated.resources.table_n
import mahjongtournamentsuite.playerapp.generated.resources.tables_all_empty
import mahjongtournamentsuite.playerapp.generated.resources.tables_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.tables_no_match
import org.jetbrains.compose.resources.stringResource

/** The width of the tab rows and of the tabs of a tournament, except the statistics, on a wide screen. */
internal val TournamentColumnWidth = 720.dp

@Composable
fun TournamentScreen(navController: NavHostController, tournamentId: String, myTables: Boolean = false, registrations: Boolean = false) {
    val (view, message) = rememberTournamentView(tournamentId)
    // The chosen tab. A negative value means that the player did not choose one: the tournament shows its start tab.
    var tab by rememberPersistentInt("tournamentTab", -1)

    // A player or a team opens on its own screen, over the tournament. Back comes to the same tab, with the same scroll.
    // On the web the wheel or Ctrl+click opens them in a new tab of the browser.
    val openPlayer = navController.openingEach { slot: Int -> TournamentPlayerRoute(tournamentId, slot) }
    val openTeam = navController.openingEach { teamId: Int -> TournamentTeamRoute(tournamentId, teamId) }
    // One row of tabs (navigation review, 9-dic-2026): Me (a player of the tournament), Ranking, Tables, the own Stats
    // and Info. Before the draw, Info and the registrations.
    val inRegistration = view?.tournament?.inRegistration == true
    val mainTabs = MainTab.visible(plays = view?.mySlotId != null, inRegistration = inRegistration)
    val startTab = MainTab.start(mainTabs)
    val shownTab = tab.takeIf { it in mainTabs } ?: startTab
    // The back leaves the tournament from its start tab only. From any other tab it opens that one.
    PlatformBackHandler(enabled = shownTab != startTab) { tab = startTab }
    // The QR of the tournament opens the own table one time: it is the first card of Me. Later the player moves freely.
    var myTablesOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(myTables) {
        if (myTables && !myTablesOpened) {
            tab = MainTab.ME
            myTablesOpened = true
        }
    }
    // The Register button of a tournament card opens its registrations, one time.
    var registrationsOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(registrations) {
        if (registrations && !registrationsOpened) {
            tab = MainTab.PLAYERS
            registrationsOpened = true
        }
    }
    // The dialog that the registration card of Info asks the Registrations tab to open, once.
    var registrationRequest by remember { mutableStateOf<RegistrationRequest?>(null) }
    // The own statistics tell this screen when they load, so the progress bar stays until they show.
    var statisticsLoading by remember { mutableStateOf(false) }
    // The tab row hides when the content scrolls down and shows when it scrolls up.
    val hideOnScroll = rememberHideOnScrollState()

    val account = rememberAccountActions(navController)
    account.Dialogs()
    val infoDialogs = rememberInfoDialogsState()
    infoDialogs.Show()
    AppScaffold(
        rootLeadingActions = { account.Buttons(withAppSwitch = false) },
        // Admins and editors keep the button to the admin app in sight, also on a phone, and it opens this tournament
        // there (Ernesto, 2026-12-14).
        pinnedActions = { account.AppSwitchButton(tournamentId) },
        title = view?.tournament?.name ?: stringResource(Res.string.scope_tournament),
        // The short name of the tournament when the long one does not fit.
        shortTitle = view?.tournament?.shortName,
        isLoading = (view == null && message == null) || (shownTab == MainTab.STATS && statisticsLoading),
        contentLoading = view == null && message == null,
        autoFocusFirst = false,
        onBack = { navController.popBackStack() },
        // The same buttons as the list of tournaments. On a phone they go into the menu.
        actions = { InfoTopBarButtons(navController, infoDialogs) },
    ) {
        // The tab row touches the top bar, so the screen has no padding. The content under the tabs has its own.
        // The provider is outside the column, so all the rows that hide use the same state.
        CompositionLocalProvider(LocalHideOnScroll provides hideOnScroll) {
            ScreenColumn(maxWidth = Dp.Infinity, contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (view == null) {
                    MessageDialog(message)
                    return@ScreenColumn
                }
                HideOnScrollTabs(shownTab) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        MtsTabRow(
                            selectedTabIndex = mainTabs.indexOf(shownTab),
                            modifier = Modifier.widthIn(max = TournamentColumnWidth),
                        ) {
                            mainTabs.forEach { id ->
                                CompactTab(
                                    selected = shownTab == id,
                                    onClick = { tab = id },
                                    title = stringResource(MainTab.title(id)),
                                    trackingName = MainTab.trackingName(id),
                                    icon = {
                                        // Me shows the photo of the player when there is one (Ernesto, 2026-12-09).
                                        val me = view.mySlotId?.let { view.players[it] }
                                        if (id == MainTab.ME && !me?.photoUrl.isNullOrBlank()) {
                                            PlayerPhoto(me.photoUrl, view.nameOf(view.mySlotId), size = 24.dp.withTextScale())
                                        } else {
                                            Icon(MainTab.icon(id), contentDescription = null, Modifier.size(20.dp.withTextScale()))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
                // The rounds of the player in one table are in Me, and its floating button shares them (Ernesto,
                // 17-dic-2026).
                val summaryLayer = rememberGraphicsLayer()
                val shareSlot = view.mySlotId?.takeIf { shownTab == MainTab.ME && view.hasResultsOf(it) }
                // The own page goes wider than the other tabs, with its statistics in columns, and brings its own
                // floating button "Share my results".
                if (shownTab == MainTab.STATS && view.mySlotId != null) {
                    MessageDialog(message)
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        EntranceScope(key = shownTab) {
                            OwnStatsTab(
                                navController,
                                view,
                                view.mySlotId,
                                onLoadingChange = { statisticsLoading = it },
                                modifier = Modifier.fillMaxHeight(),
                                contentModifier = Modifier.hideOnScroll(hideOnScroll),
                            )
                        }
                    }
                    return@ScreenColumn
                }
                // The rows and cards of a tab enter when the tab opens.
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    ShareResultsFabClearance(shareSlot != null) {
                        EntranceScope(key = shownTab) {
                            Column(
                                Modifier.fillMaxHeight().align(Alignment.TopCenter).hideOnScroll(hideOnScroll)
                                    .widthIn(max = TournamentColumnWidth).fillMaxWidth(),
                            ) {
                                MessageDialog(message)
                                val open = navController.openingEach { table: PlayerTable -> TableRoute(tournamentId, table.roundId, table.tableId) }
                                when (shownTab) {
                                    MainTab.ME -> MeTab(
                                        view = view,
                                        onOpenTable = open,
                                        onOpenTeam = openTeam,
                                        summaryLayer = summaryLayer,
                                    )
                                    // All the tables, the round in play at the top. The own seat is green in its table.
                                    MainTab.TABLES -> TableList(view, view.tables, stringResource(Res.string.tables_all_empty), open, filterName = "all", startAtCurrentRound = true)
                                    MainTab.RANKING -> RankingTab(view, onPlayerClick = openPlayer, onTeamClick = openTeam)
                                    MainTab.PLAYERS -> RegistrationsTab(
                                        view.tournament,
                                        onSignIn = { navController.navigate(SignInRoute()) },
                                        request = registrationRequest,
                                        onRequestHandled = { registrationRequest = null },
                                    )
                                    else -> TournamentInfoTab(
                                        view,
                                        onOpenStatistics = navController.opening(StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = tournamentId)),
                                        onOpenRegistration = { request ->
                                            registrationRequest = request
                                            tab = MainTab.PLAYERS
                                        },
                                    )
                                }
                            }
                        }
                    }
                    shareSlot?.let { ShareSummaryFab(view, it, summaryLayer, Modifier.align(Alignment.BottomEnd)) }
                }
            }
        }
    }
}

internal fun datesOf(tournament: Tournament): String? = formatLocalizedDateRange(tournament.eventStartDate, tournament.eventEndDate)

/**
 * The four players of a table in the order of hand 1 (East, South, West, North).
 * Before the players set the seats, the list has the players of the draw and the order has no meaning.
 */
internal fun PlayerTable.seatsFor(view: PlayerTournamentView, withLevelChange: Boolean = false): List<SeatDisplay> {
    val t = table
    fun penalty(select: (TableHand) -> String) = hands.sumOf { select(it).trim().toIntOrNull() ?: 0 }
    fun seat(id: String, score: String, points: String, penalty: Int): SeatDisplay {
        val slot = id.toIntOrNull()
        val after = if (withLevelChange) view.statisticsAfter(slot, roundId) else null
        return SeatDisplay(
            name = view.nameOf(slot),
            country = slot?.let { view.players[it]?.country }.orEmpty(),
            score = score,
            points = points,
            penalty = penalty,
            isMine = slot != null && slot == view.mySlotId,
            slotId = slot,
            // The table screen shows the level after this round. The table list shows the level now.
            level = after?.level ?: if (withLevelChange) null else view.levelOf(slot),
            skillScore = after?.skillScore ?: if (withLevelChange) null else view.skillScoreOf(slot),
            levelProvisional = after?.isLevelProvisional ?: view.isLevelProvisional(slot),
            levelChange = if (withLevelChange && table.isCompleted) view.levelChangeAt(slot, roundId) else null,
        )
    }
    if (!seatsAssigned) {
        return (0 until 4).map { seat(t.playerIds.getOrNull(it)?.toString().orEmpty(), "", "", 0) }
    }
    // The table points come only from the scores of the table.
    val scores = t.seatScores
    val points = t.seatPoints
    return listOf(
        seat(t.playerEastId, scores[0], points[0], penalty { it.playerEastPenalty }),
        seat(t.playerSouthId, scores[1], points[1], penalty { it.playerSouthPenalty }),
        seat(t.playerWestId, scores[2], points[2], penalty { it.playerWestPenalty }),
        seat(t.playerNorthId, scores[3], points[3], penalty { it.playerNorthPenalty }),
    )
}

@Composable
internal fun TableList(
    view: PlayerTournamentView,
    tables: List<PlayerTable>,
    emptyText: String,
    onOpen: (PlayerTable) -> Unit,
    filterName: String? = null,
    startAtCurrentRound: Boolean = false,
) {
    if (tables.isEmpty()) {
        Box(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) { EmptyState(Icons.Default.People, stringResource(Res.string.tables_empty_title), emptyText) }
        return
    }
    // A long list has filters on top. They hide with the tabs when the list scrolls down.
    var filterText by rememberPersistentText("table-filter-" + filterName.orEmpty(), null)
    val filter = if (filterName == null) TableFilter() else TableFilter.decode(filterText)
    val shown = filter.apply(view, tables)
    val rounds = shown.sortedBy { it.roundId }.groupBy { it.roundId }
    Column {
        if (filterName != null) {
            HideOnScrollTabs(spaceBelow = 8.dp) {
                TableFilterBar(
                    filter = filter,
                    onChange = { filterText = it.encode() },
                    rounds = tables.map { it.roundId }.distinct().sorted(),
                )
            }
        }
        if (shown.isEmpty()) {
            Box(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) {
                EmptyState(Icons.Default.People, stringResource(Res.string.tables_no_match), "")
            }
            return@Column
        }
        val state = rememberPersistentLazyListState("tables-" + emptyText)
        ShowTabsAtTop(state)
        // A new filter starts the list at the top. The restored filter keeps the restored position.
        var lastFilter by remember { mutableStateOf(filter) }
        LaunchedEffect(filter) {
            if (filter != lastFilter) {
                lastFilter = filter
                state.scrollToItem(0)
            }
        }
        if (startAtCurrentRound) {
            // My tables open on the round in play, or the next one, at the top: in round 3 the table that matters was
            // under the two finished ones. It moves there once for each round, so a player who scrolls away stays
            // where they are (UX review, 5-dic-2026).
            val currentRound = currentRoundOf(rounds)
            var shownRound by rememberPersistentInt("tables-current-round", -1)
            LaunchedEffect(currentRound) {
                if (currentRound != null && currentRound != shownRound) {
                    shownRound = currentRound
                    val index = itemIndexOfRound(rounds, currentRound)
                    if (index > 0) state.scrollToItem(index)
                }
            }
        }
        Box(Modifier.weight(1f)) {
            // The list uses all the width. Its padding is inside, so it ends at the tabs and at the bottom of the screen.
            LazyColumn(
                state = state,
                // The draggable scrollbar of the tables is the scrollbar of this list.
                modifier = Modifier.fillMaxSize().scrollIndicators(state, scrollbar = MtsScrollbar.None),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
            ) {
                rounds.forEach { (roundId, roundTables) ->
                    // The title of a round stays at the top while its tables scroll under it.
                    stickyHeader(key = "round_$roundId") { RoundHeader(roundId, view.roundStartOf(roundId)) }
                    items(roundTables, key = { "${it.roundId}_${it.tableId}" }) { table ->
                        ListItemMotion {
                            TableSummaryCard(view, table, highlightSlot = view.mySlotId, onClick = onOpen.forItem(table))
                        }
                    }
                }
            }
            TableScrollbar(state, shown, Modifier.align(Alignment.CenterEnd))
        }
    }
}

/** The round in play, or the next one: the first with a table that is not complete. Null when all are complete. */
internal fun currentRoundOf(rounds: Map<Int, List<PlayerTable>>): Int? = rounds.entries.firstOrNull { (_, tables) -> tables.any { !it.isComplete } }?.key

/** The position in the table list of the title of [roundId]: each round is its title and then its tables. */
internal fun itemIndexOfRound(rounds: Map<Int, List<PlayerTable>>, roundId: Int): Int {
    var index = 0
    for ((id, tables) in rounds) {
        if (id == roundId) return index
        index += 1 + tables.size
    }
    return -1
}

/** The scrollbar of a table list. While the person drags it, a bubble says which round and table show. */
@Composable
internal fun TableScrollbar(state: LazyListState, tables: List<PlayerTable>, modifier: Modifier = Modifier) {
    val roundNames = tables.map { it.roundId }.distinct().associateWith { stringResource(Res.string.round_n, it) }
    val tableNames = tables.map { it.tableId }.distinct().associateWith { stringResource(Res.string.table_n, it) }
    DraggableScrollbar(state, modifier) { item ->
        val ids = (item.key as? String)?.split('_')?.mapNotNull { it.toIntOrNull() }
        if (ids == null || ids.size != 2) return@DraggableScrollbar null
        listOfNotNull(roundNames[ids[0]], tableNames[ids[1]]).joinToString(" · ").ifEmpty { null }
    }
}

/** The title of a group of tables. It has a solid background, so the tables do not show through it. */
@Composable
private fun RoundHeader(roundId: Int, start: String?) {
    val colors = MaterialTheme.colorScheme
    // The start goes beside the round name when it fits in one line, and in a line of its own under it when it does not
    // (big letters): never squeezed into two lines beside it (Ernesto, 10-dic-2026).
    FlowRow(
        Modifier
            .layout { measurable, constraints ->
                // The content padding of the list narrows the header, so it grows back to the full width.
                val extra = 32.dp.roundToPx()
                val placeable = measurable.measure(constraints.copy(minWidth = constraints.maxWidth + extra, maxWidth = constraints.maxWidth + extra))
                layout(constraints.maxWidth, placeable.height) { placeable.place(-16.dp.roundToPx(), 0) }
            }
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        Text(
            stringResource(Res.string.round_n, roundId),
            Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
            maxLines = 1,
            softWrap = false,
            style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle(),
            color = colors.onSurface,
        )
        if (start != null) {
            // The clock is part of the text, so it stays next to the start also when the start wraps to two lines.
            val clock = "clock"
            Text(
                buildAnnotatedString {
                    appendInlineContent(clock, "\u23F0")
                    append("\u00A0")
                    append(start)
                },
                Modifier.align(Alignment.CenterVertically),
                style = MaterialTheme.typography.titleMedium.inTextFont(),
                color = colors.onSurfaceVariant,
                inlineContent = mapOf(
                    clock to InlineTextContent(Placeholder(1.25.em, 1.25.em, PlaceholderVerticalAlign.TextCenter)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, Modifier.fillMaxSize(), tint = colors.onSurfaceVariant)
                    },
                ),
            )
        }
    }
}

/**
 * A table with its four players: a mahjong table seen from above, its felt with a wooden rim and legs, and each player a
 * small tile on it (Ernesto, 2026-12-11/12). The points of the table show only for a complete table.
 */
@Composable
internal fun TableSummaryCard(
    view: PlayerTournamentView,
    table: PlayerTable,
    highlightSlot: Int?,
    /** True in a list without round headers, such as the tables of one player: the header names the round too. */
    showRound: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val complete = table.isComplete
    MtsTableCard(onClick = onClick, modifier = Modifier.entrance().fillMaxWidth()) {
        Column(
            // The last tile keeps 2 dp of its edge room free under its back, so 10 dp more leave the same 12 dp of felt
            // under it as on the sides (Ernesto, 2026-12-12).
            Modifier.padding(start = MtsTheme.spacing.md, top = MtsTheme.spacing.md, end = MtsTheme.spacing.md, bottom = MtsTheme.spacing.sm + MtsTheme.spacing.xxs),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            // The name of the table and its state on the felt. The state goes under the name when both do not fit.
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
            ) {
                Text(
                    if (showRound) stringResource(Res.string.stats_round_table, table.roundId, table.tableId) else stringResource(Res.string.table_n, table.tableId),
                    Modifier.align(Alignment.CenterVertically).padding(end = 8.dp),
                    style = MaterialTheme.typography.titleMedium.emphasized(),
                    color = Color.White,
                )
                TableStatusPill(table, Modifier.align(Alignment.CenterVertically))
            }
            // Seat order (east to north) while the table is open. Winner to last when it is complete.
            val seats = table.seatsFor(view).let { all ->
                if (complete) {
                    // The table points come from the scores and use a decimal comma ("1,5"), so sort by score.
                    all.sortedByDescending { it.score.trim().toIntOrNull() ?: Int.MIN_VALUE }
                } else {
                    all
                }
            }
            seats.forEachIndexed { position, seat ->
                val highlighted = seat.slotId != null && seat.slotId == highlightSlot
                val teammate = !highlighted && view.isTeammate(seat.slotId)
                // My tile: the green of a selected item with white text. The other members of my team: the grey of the
                // containers. The rest: the face of a card.
                val face = when {
                    highlighted -> MtsTheme.colors.selection
                    teammate -> colors.surfaceVariant
                    else -> MtsCardDefaults.containerColor(MtsCardStyle.Raised)
                }
                val ink = if (highlighted) colors.onPrimary else colors.onSurface
                // The wind of hand 1 while the seats are set and the table is open (Ernesto, 2026-12-11).
                val wind = if (!complete && table.seatsAssigned) SeatWind.entries[position] else null
                // The number and the flag of the player as a tag on the top edge of the tile, the wind on the right
                // one, so the name has the room (Ernesto, 2026-12-06).
                EdgeTagged(
                    modifier = Modifier.fillMaxWidth(),
                    startTags = { NumberAndFlagEdgeTag(seat.slotId, seat.country) },
                    endTags = wind?.let { { WindEdgeTag(it) } },
                ) { topInset ->
                    Row(
                        Modifier.fillMaxWidth()
                            .tileEdge(face, colored = highlighted || teammate, back = MtsTheme.colors.tableTileBack, small = true)
                            .clip(MtsCardDefaults.shape)
                            .background(face)
                            .padding(start = MtsTheme.spacing.md, top = MtsTheme.spacing.sm + topInset, end = MtsTheme.spacing.md, bottom = MtsTheme.spacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    ) {
                        if (complete) {
                            // Seats are sorted by result here. The fourth place has a sad face.
                            if (position < 3) PositionTrophy(position + 1, size = 24.dp) else LastPlaceIcon(size = 24.dp)
                        }
                        SeatLevelMedal(seat, size = 24.dp)
                        // The names of the players are always bold, in up to two rows, a word never cut.
                        NameText(seat.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge, color = ink)
                        if (complete && seat.points.isNotBlank()) {
                            // The table points have the same outlined style as in the ranking.
                            Surface(
                                shape = MtsTheme.shapes.pill,
                                color = Color.Transparent,
                                border = BorderStroke(1.5.dp, ink),
                            ) {
                                Text(
                                    formatPoints(seat.points),
                                    Modifier.padding(horizontal = MtsTheme.spacing.sm, vertical = 2.dp),
                                    style = MaterialTheme.typography.titleMedium.inTextFont().emphasized(),
                                    color = ink,
                                    maxLines = 1,
                                )
                            }
                        }
                        Text(
                            seat.score.ifBlank { "-" },
                            // At least 48 dp, so the scores line up; wider with a big system text, so "-266" is not cut.
                            Modifier.widthIn(min = 48.dp),
                            style = MaterialTheme.typography.titleLarge.inTextFont().emphasized().holdingTitle(),
                            color = ink,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/** The state of a table as a pill on its felt: finished, the hands of an ongoing table, or not started. */
@Composable
private fun TableStatusPill(table: PlayerTable, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val complete = table.isComplete
    val ongoing = !complete && table.doneHands > 0
    val (fill, ink) = when {
        complete -> colors.primaryContainer to colors.onPrimaryContainer
        ongoing -> colors.tertiaryContainer to colors.onTertiaryContainer
        // Not started: a see-through white, so the felt shows through.
        else -> Color.White.copy(alpha = 0.16f) to Color.White
    }
    Row(
        modifier.clip(MtsTheme.shapes.pill).background(fill).padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
    ) {
        val statusIcon = when {
            complete -> Icons.Default.CheckCircle
            ongoing -> Icons.Default.PlayArrow
            else -> Icons.Default.HourglassEmpty
        }
        Icon(statusIcon, contentDescription = null, Modifier.size(18.dp.withTextScale()), tint = ink)
        Text(
            when {
                complete -> stringResource(Res.string.status_finished)
                else -> stringResource(Res.string.table_hands_done, table.doneHands, table.hands.size)
            },
            style = MaterialTheme.typography.labelLarge.emphasized(),
            color = ink,
            maxLines = 1,
        )
    }
}
