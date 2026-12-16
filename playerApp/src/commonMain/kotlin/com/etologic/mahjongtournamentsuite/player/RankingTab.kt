package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestTableScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRoundTabs
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.NumberAndFlagEdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.PodiumStep
import com.etologic.mahjongtournamentsuite.presentation.components.PositionTrophy
import com.etologic.mahjongtournamentsuite.presentation.components.SelectMenu
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.positionColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberSelectMenuState
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.tileEdge
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRouteFor
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import com.etologic.mahjongtournamentsuite.presentation.util.matchesSearch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.jump_to_me
import mahjongtournamentsuite.playerapp.generated.resources.players_search_empty
import mahjongtournamentsuite.playerapp.generated.resources.ranking_before_start
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_hand_scores
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_hands
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_short
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_table_scores
import mahjongtournamentsuite.playerapp.generated.resources.ranking_chicken_hands
import mahjongtournamentsuite.playerapp.generated.resources.ranking_chicken_short
import mahjongtournamentsuite.playerapp.generated.resources.ranking_empty
import mahjongtournamentsuite.playerapp.generated.resources.ranking_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.ranking_frozen_notice
import mahjongtournamentsuite.playerapp.generated.resources.ranking_hand_score_short
import mahjongtournamentsuite.playerapp.generated.resources.ranking_hidden_message
import mahjongtournamentsuite.playerapp.generated.resources.ranking_hidden_title
import mahjongtournamentsuite.playerapp.generated.resources.ranking_now
import mahjongtournamentsuite.playerapp.generated.resources.ranking_points_score
import mahjongtournamentsuite.playerapp.generated.resources.ranking_table_score_short
import mahjongtournamentsuite.playerapp.generated.resources.ranking_teams
import mahjongtournamentsuite.playerapp.generated.resources.ranking_title_after_round
import mahjongtournamentsuite.playerapp.generated.resources.ranking_title_now
import mahjongtournamentsuite.playerapp.generated.resources.scope_me
import mahjongtournamentsuite.playerapp.generated.resources.scope_players
import mahjongtournamentsuite.playerapp.generated.resources.stats_round_table
import mahjongtournamentsuite.playerapp.generated.resources.team_n
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton

/** [short] is the label of the tab of the ranking. It is short because the tabs share one row. */
private enum class RankingKind(val title: StringResource, val short: StringResource) {
    PLAYERS(Res.string.scope_players, Res.string.scope_players),
    TEAMS(Res.string.ranking_teams, Res.string.ranking_teams),
    CHICKEN(Res.string.ranking_chicken_hands, Res.string.ranking_chicken_short),
    BEST(Res.string.ranking_best_hands, Res.string.ranking_best_short),
    HAND_SCORE(Res.string.ranking_best_hand_scores, Res.string.ranking_hand_score_short),
    TABLE_SCORE(Res.string.ranking_best_table_scores, Res.string.ranking_table_score_short),
}

/** One line of a ranking list. The chip is the main number, outlined. The score is the plain number next to it. */
private data class RankingRow(
    val key: String,
    val position: Int,
    val title: String,
    val subtitle: String?,
    /** The team of the player, in a tournament with teams. The line shows it under the name, smaller and softer. */
    val team: String? = null,
    /** The country code of the player. The line shows its flag next to the name. */
    val country: String? = null,
    /** The photo of the player. A team line has none and shows no photo. */
    val photoUrl: String? = null,
    val chip: String,
    val chipChicken: Boolean = false,
    /** A row of the best hands: the first three show a gold, silver or bronze hand instead of a trophy. */
    val bestHand: Boolean = false,
    /** A row of the best table scores: the first three show a gold, silver or bronze table instead of a trophy. */
    val bestTableScore: Boolean = false,
    /** A row of the best hand scores: the first three show a gold, silver or bronze coin instead of a trophy. */
    val bestHandScore: Boolean = false,
    val score: String? = null,
    val mine: Boolean = false,
    val playerId: Int? = null,
    /** The team of a team line. A tap opens the page of the team. */
    val teamId: Int? = null,
    /** The player is excluded from the EMA ranking. The name shows with strikethrough. */
    val excluded: Boolean = false,
)

/**
 * The ranking tab. The arrows on top go through the rankings that the tournament has. Before the first hand it lists
 * the players, so the tab is also the list of the players of the tournament (navigation review, 9-dic-2026).
 */
@Composable
internal fun RankingTab(view: PlayerTournamentView, onTeamClick: (Int) -> Unit = {}, onPlayerClick: (Int) -> Unit) {
    // The ranking of now, or the one at the end of a past round, like it was then.
    val byRound = remember(view) { view.rankingsByRound() }
    val playedRounds = remember(byRound) { byRound.keys.sorted() }
    var afterRound by rememberSaveable { mutableStateOf<Int?>(null) }
    // While the results are hidden, the ranking stays as it was after the last visible round, and says so.
    val hiddenFrom = view.tournament.resultsHiddenFromRound
    val round = afterRound?.takeIf { it in byRound } ?: hiddenFrom?.let { it - 1 }?.takeIf { it in byRound }
    val rankings = round?.let(byRound::getValue) ?: view.rankings
    var sharing by remember { mutableStateOf(false) }
    // Before the first hand every player has 0 points: the tab says that the ranking comes later, without the rows.
    val started = view.rankings.hasResults
    val kinds = buildList {
        add(RankingKind.PLAYERS)
        if (!started) return@buildList
        if (view.tournament.isTeams && rankings.teams.isNotEmpty()) add(RankingKind.TEAMS)
        if (view.tournament.countChickenHands && rankings.chickenHands.isNotEmpty()) add(RankingKind.CHICKEN)
        if (view.tournament.countBestHands && rankings.bestHands.isNotEmpty()) add(RankingKind.BEST)
        if (view.tournament.countBestHandScores && rankings.bestHandScores.isNotEmpty()) add(RankingKind.HAND_SCORE)
        if (view.tournament.countBestTableScores && rankings.bestTableScores.isNotEmpty()) add(RankingKind.TABLE_SCORE)
    }
    var chosen by remember { mutableStateOf(RankingKind.PLAYERS) }
    val kind = chosen.takeIf { it in kinds } ?: RankingKind.PLAYERS
    val myTeam = rankings.players.firstOrNull { it.playerId == view.mySlotId }?.teamId

    val allRows = when (kind) {
        RankingKind.PLAYERS -> rankings.players.map { row ->
            RankingRow(
                key = "p${row.playerId}",
                position = row.position,
                title = view.nameOf(row.playerId),
                subtitle = row.withdrawal?.label() ?: row.substitution?.label(),
                country = view.players[row.playerId]?.country?.takeIf { it.isNotBlank() },
                photoUrl = view.players[row.playerId]?.photoUrl,
                team = view.rankingTeamOf(row.playerId),
                chip = formatPoints(row.points),
                score = "${row.score}",
                mine = row.playerId == view.mySlotId,
                playerId = row.playerId,
                excluded = row.struckThrough,
            )
        }
        RankingKind.TEAMS -> rankings.teams.map { row ->
            RankingRow(
                key = "t${row.teamId}",
                position = row.position,
                title = view.teamNames[row.teamId] ?: stringResource(Res.string.team_n, row.teamId),
                subtitle = null,
                chip = formatPoints(row.points),
                score = "${row.score}",
                mine = row.teamId == myTeam,
                teamId = row.teamId,
                // Every person of the team left during the tournament.
                excluded = row.withdrawn,
            )
        }
        RankingKind.CHICKEN -> rankings.chickenHands.map { row ->
            RankingRow(
                key = "c${row.playerId}",
                position = row.position,
                title = view.nameOf(row.playerId),
                subtitle = stringResource(Res.string.ranking_points_score, formatPoints(row.points), row.score),
                country = view.players[row.playerId]?.country?.takeIf { it.isNotBlank() },
                photoUrl = view.players[row.playerId]?.photoUrl,
                team = view.rankingTeamOf(row.playerId),
                chip = "${row.chickenHands}",
                chipChicken = true,
                mine = row.playerId == view.mySlotId,
                playerId = row.playerId,
            )
        }
        RankingKind.BEST -> rankings.bestHands.mapIndexed { index, row ->
            RankingRow(
                key = "b${index}_${row.playerId}",
                position = row.position,
                title = view.nameOf(row.playerId),
                subtitle = stringResource(Res.string.ranking_points_score, formatPoints(row.points), row.score),
                country = view.players[row.playerId]?.country?.takeIf { it.isNotBlank() },
                photoUrl = view.players[row.playerId]?.photoUrl,
                team = view.rankingTeamOf(row.playerId),
                chip = "${row.handScore}",
                bestHand = true,
                mine = row.playerId == view.mySlotId,
                playerId = row.playerId,
            )
        }
        RankingKind.TABLE_SCORE -> rankings.bestTableScores.mapIndexed { index, row ->
            RankingRow(
                key = "s${index}_${row.playerId}",
                position = row.position,
                title = view.nameOf(row.playerId),
                // Where the player made it: the round and the table.
                subtitle = stringResource(Res.string.stats_round_table, row.roundId, row.tableId),
                country = view.players[row.playerId]?.country?.takeIf { it.isNotBlank() },
                photoUrl = view.players[row.playerId]?.photoUrl,
                team = view.rankingTeamOf(row.playerId),
                chip = "${row.tableScore}",
                bestTableScore = true,
                mine = row.playerId == view.mySlotId,
                playerId = row.playerId,
            )
        }
        RankingKind.HAND_SCORE -> rankings.bestHandScores.mapIndexed { index, row ->
            RankingRow(
                key = "h${index}_${row.playerId}",
                position = row.position,
                title = view.nameOf(row.playerId),
                // Where the player made it: the round and the table.
                subtitle = stringResource(Res.string.stats_round_table, row.roundId, row.tableId),
                country = view.players[row.playerId]?.country?.takeIf { it.isNotBlank() },
                photoUrl = view.players[row.playerId]?.photoUrl,
                team = view.rankingTeamOf(row.playerId),
                chip = "${row.handScore}",
                bestHandScore = true,
                mine = row.playerId == view.mySlotId,
                playerId = row.playerId,
            )
        }
    }
    if (!started && hiddenFrom == null) {
        // Before the first hand every player has 0 points: the tab lists the players and says when the ranking starts.
        Column {
            MtsNotice(
                stringResource(Res.string.ranking_before_start),
                tone = MtsNoticeTone.Info,
                modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp).testTag(RANKING_BEFORE_START_TAG),
                icon = Icons.Outlined.Info,
            )
            PlayersTab(view, onPlayerClick)
        }
        return
    }
    val rows = if (started) allRows else emptyList()

    if (sharing) {
        val which = if (round == null) stringResource(Res.string.ranking_title_now) else stringResource(Res.string.ranking_title_after_round, round)
        val subtitle = if (kind == RankingKind.PLAYERS) which else "$which · ${stringResource(kind.title)}"
        RankingShareDialog(
            tournament = view.tournament.name,
            subtitle = subtitle,
            lines = rows.map { SharedRankingLine(it.position, it.title, it.country.orEmpty().takeIf { _ -> it.playerId != null }, it.chip, it.score, it.mine, it.excluded) },
            pastRound = round != null,
            onDismiss = { sharing = false },
        )
    }

    RankingRows(
        rows,
        emptyTitle = if (hiddenFrom != null) stringResource(Res.string.ranking_hidden_title) else stringResource(Res.string.ranking_empty_title),
        emptyText = if (hiddenFrom != null) stringResource(Res.string.ranking_hidden_message) else stringResource(Res.string.ranking_empty),
        emptyIcon = if (hiddenFrom != null) Icons.Default.VisibilityOff else Icons.Default.Leaderboard,
        onPlayerClick = onPlayerClick,
        onTeamClick = onTeamClick,
        // A swipe on the list goes to the previous or the next ranking, as the arrows do.
        onSwipe = if (kinds.size > 1) ({ step -> chosen = kinds[(kinds.indexOf(kind) + step + kinds.size) % kinds.size] }) else null,
        onShare = { sharing = true },
        // The first three players stand on a podium (Ernesto, 2026-12-14): only the players have photos, and only while
        // the ranking shows; while the results are hidden the top three is the secret of the prize giving.
        podium = kind == RankingKind.PLAYERS && hiddenFrom == null,
        tabs = {
            // The rounds as tabs, joined to the tabs of the tournament as in Tables (Ernesto, 2026-12-14): Now, or the
            // ranking at the end of a past round. They show once a round has a ranking.
            if (playedRounds.isNotEmpty() || kinds.size > 1) {
                HideOnScrollTabs(kinds.size) {
                    Column {
                        if (playedRounds.isNotEmpty()) {
                            MtsRoundTabs(
                                rounds = playedRounds,
                                selected = round,
                                onSelect = { afterRound = it },
                                allLabel = stringResource(Res.string.ranking_now),
                                // Now goes last, after the past rounds, and stays chosen by default (Ernesto, 2026-12-14).
                                allLast = true,
                            )
                        }
                        if (kinds.size > 1) {
                            RankingKindStepper(kinds, kind, { chosen = it }, Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp))
                        }
                    }
                }
            }
            // Under the tabs (Ernesto, 2026-11-27): it is about the list below them.
            if (hiddenFrom != null && rows.isNotEmpty()) RankingFrozenNotice(hiddenFrom - 1)
        },
    )
}

/**
 * The name of the team of a player, for the lines of the rankings of the players (Ernesto, 15-dic-2026). Null in a
 * tournament without teams.
 */
private fun PlayerTournamentView.rankingTeamOf(playerId: Int): String? = if (tournament.isTeams) players[playerId]?.team?.takeIf { it > 0 }?.let { teamNames[it] } else null

/** The ranking stays as it was after [round]: the tournament hides the later results until the prize giving. */
@Composable
private fun RankingFrozenNotice(round: Int) {
    // Blue, the color of neutral information (Ernesto, 2026-11-27).
    MtsNotice(
        stringResource(Res.string.ranking_frozen_notice, round),
        tone = MtsNoticeTone.Info,
        modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp).testTag("ranking_frozen_notice"),
        icon = Icons.Outlined.Info,
    )
}

/** The tabs of the rankings, then the list. The button that scrolls to the own line and the search are the first item of the list. */
@Composable
private fun RankingRows(
    rows: List<RankingRow>,
    emptyTitle: String,
    emptyText: String,
    emptyIcon: ImageVector,
    onPlayerClick: (Int) -> Unit,
    onTeamClick: (Int) -> Unit,
    /** Moves to the ranking [step] away (-1 or 1) after a sideways swipe on the list. Null when there is one ranking. */
    onSwipe: ((step: Int) -> Unit)?,
    tabs: @Composable () -> Unit,
    onShare: (() -> Unit)? = null,
    /** The first three lines stand on a podium above the others, unless a search filters the lines. */
    podium: Boolean = false,
) {
    if (rows.isEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            tabs()
            EmptyState(emptyIcon, emptyTitle, emptyText)
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val visible = remember(rows, query) { if (query.isBlank()) rows else rows.filter { it.title.matchesSearch(query) || it.team?.matchesSearch(query) == true } }
    val listState = rememberPersistentLazyListState("ranking")
    ShowTabsAtTop(listState)
    val scope = rememberCoroutineScope()
    val myIndex = visible.indexOfFirst { it.mine }
    val bigText = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
    Column {
        tabs()
        // On a phone the lines are narrow: less space around the position and the points, so the names keep more width.
        BoxWithConstraints {
            val narrow = maxWidth < 600.dp
            // On a phone with big letters the three columns of a podium are too narrow: the first three stay lines, as the
            // podium of a table does (Ernesto, 2026-12-09).
            val onPodium = if (podium && query.isBlank() && !(bigText && maxWidth < RANKING_PODIUM_ROWS_MAX_WIDTH)) minOf(RANKING_PODIUM_PLACES, visible.size) else 0
            val podiumRows = visible.take(onPodium)
            val lines = visible.drop(onPodium)
            // The lines start after the controls and the podium.
            val firstLine = if (onPodium > 0) 2 else 1
            val myItem = when {
                myIndex < 0 -> -1
                myIndex < onPodium -> 1
                else -> myIndex - onPodium + firstLine
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay).rankingSwipe(onSwipe),
                // The lines touch each other: together they are one card (Ernesto, 15-dic-2026). The other items keep
                // their space with their own padding.
                contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
            ) {
                item(key = "controls") {
                    // One row that scrolls with the list: "Jump to me", then the search.
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val jumpToMe = stringResource(Res.string.jump_to_me)
                        if (myItem >= 0) {
                            // No outline and no fill, so nothing rounds or cuts its text: it grows with the letters
                            // (Ernesto, 10-dic-2026).
                            Column(
                                Modifier.widthIn(min = 44.dp).heightIn(min = 44.dp)
                                    .clickable { scope.launch { listState.animateScrollToItem(myItem) } }
                                    .semantics { contentDescription = jumpToMe }
                                    .padding(horizontal = MtsTheme.spacing.xs),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, Modifier.size(20.dp.withTextScale()), tint = MtsTheme.colors.link)
                                Text(stringResource(Res.string.scope_me), style = MaterialTheme.typography.labelMedium, color = MtsTheme.colors.link, maxLines = 1)
                            }
                        }
                        // The one search box of the app (Ernesto, 2026-12-09): it filters the lines, which keep their
                        // place, and folds into a magnifier when it does not fit beside the buttons (big letters).
                        MtsSearchBox(
                            value = query,
                            onValueChange = { query = it },
                            searchDescription = stringResource(Res.string.filter_search_label),
                            clearDescription = stringResource(Res.string.filter_clear),
                            modifier = Modifier.weight(1f),
                            tag = RANKING_SEARCH_TAG,
                        ) {
                            onShare?.let { RankingShareButton(showLabel = !narrow, onClick = it) }
                        }
                    }
                }
                if (visible.isEmpty()) {
                    item(key = "no-match") {
                        Text(
                            stringResource(Res.string.players_search_empty),
                            Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                if (podiumRows.isNotEmpty()) {
                    item(key = "podium") {
                        ListItemMotion {
                            Box(Modifier.padding(bottom = 8.dp)) { RankingPodium(podiumRows, onPlayerClick) }
                        }
                    }
                }
                itemsIndexed(lines, key = { _, row -> row.key }) { index, row ->
                    ListItemMotion {
                        RankingGroupedLine(row, first = index == 0, last = index == lines.lastIndex, onPlayerClick, onTeamClick, narrow)
                    }
                }
            }
        }
    }
}

/**
 * One line of the ranking. The lines after the podium are one card, a row each with a line between them, so a screen
 * shows twice as many players (Ernesto, 15-dic-2026). The first line has the round corners on top, the last one at the
 * bottom with the edge of the tile under it. The own line and the medals fill their whole row with their color.
 */
@Composable
private fun RankingGroupedLine(
    row: RankingRow,
    first: Boolean,
    last: Boolean,
    onPlayerClick: (Int) -> Unit,
    onTeamClick: (Int) -> Unit,
    narrow: Boolean = false,
) {
    val playerId = row.playerId
    val teamId = row.teamId
    val onClick: (() -> Unit)? = when {
        teamId != null -> onTeamClick.forItem(teamId)
        playerId != null -> onPlayerClick.forItem(playerId)
        else -> null
    }
    val card = MtsCardDefaults.containerColor(MtsCardStyle.Raised)
    // The own line is filled with the green of a selected item, with white text, as the own seat of a table
    // (Ernesto, 10-dic-2026). Gold, silver and bronze for the first three places, softened so the text stays readable.
    val fill = if (row.mine) {
        MtsTheme.colors.selection
    } else if (row.position in 1..3) {
        // The first place uses a bright, light yellow so it is easy to tell from bronze.
        val medal = if (row.position == 1) MtsTheme.colors.firstPlaceHighlight else positionColor(row.position)
        medal.copy(alpha = if (row.position == 1) 0.55f else 0.35f).compositeOver(card)
    } else {
        card
    }
    val corners = MaterialTheme.shapes.medium
    val none = CornerSize(0.dp)
    val shape = corners.copy(
        topStart = if (first) corners.topStart else none,
        topEnd = if (first) corners.topEnd else none,
        bottomStart = if (last) corners.bottomStart else none,
        bottomEnd = if (last) corners.bottomEnd else none,
    )
    Column(
        Modifier
            .entrance()
            .fillMaxWidth()
            .then(if (last) Modifier.tileEdge(card) else Modifier)
            .clip(shape)
            .background(fill)
            .then(if (onClick != null) Modifier.opensInNewTab(onClick.screenRoute).clickable(onClick = onClick) else Modifier),
    ) {
        if (!first) MtsDivider()
        RankingLine(row, narrow = narrow)
    }
}

/** The place of a ranking line on the edge of its card: the trophy (or the mark of the best hand or table) of the first three, else the number. */
@Composable
private fun RankingPlaceTag(row: RankingRow) {
    EdgeTag {
        if (row.position <= 3) {
            when {
                row.bestHand -> BestHandIcon(row.position, size = 18.dp)
                row.bestTableScore -> BestTableScoreIcon(row.position, size = 18.dp)
                row.bestHandScore -> BestHandScoreIcon(row.position, size = 18.dp)
                else -> PositionTrophy(row.position, size = 18.dp)
            }
        }
        Text("#${row.position}", maxLines = 1, softWrap = false)
    }
}

/**
 * The photo of a player in a ranking line: big enough to know the face (Ernesto, 2026-12-09). It grows with the letters,
 * half as much as they do, so the name keeps its width (Ernesto, 10-dic-2026).
 */
@Composable
private fun rankingPhotoSize(): Dp = 40.dp.photoWithTextScale()

/** The least width of the place of a ranking line: "#88" and the trophy of the first three fit. */
private val RANKING_PLACE_WIDTH = 48.dp

/** How far the flag on the photo of a ranking line goes out of the photo. */
private val RANKING_FLAG_OVERHANG = 4.dp

/** The width of the flag on the photo of a ranking line. */
private val RANKING_FLAG_WIDTH = 18.dp

/** The space between the parts of a ranking line. */
private fun rankingGap(narrow: Boolean): Dp = if (narrow) 8.dp else 12.dp

/** The space at the sides of a ranking line. */
private fun rankingEdge(narrow: Boolean): Dp = if (narrow) 12.dp else 16.dp

/**
 * The content of a ranking line: the place, the photo with the flag on it, the name and, at the end, the main number
 * (the points) big and without a frame, with the score next to it (Ernesto, 2026-12-09). The numbers take one narrow
 * column, so the name keeps the width also with large letters. A team line ends with an arrow: it opens the page of the
 * team. With big letters the place and the flag go on a line of their own above the name, so the name keeps the width
 * (Ernesto, 15-dic-2026).
 */
@Composable
private fun RankingLine(row: RankingRow, narrow: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val ink = if (row.mine) colors.onPrimary else colors.onSurface
    val softInk = if (row.mine) colors.onPrimary else colors.onSurfaceVariant
    val edge = rankingEdge(narrow)
    val fontScale = LocalDensity.current.fontScale
    val tagsAbove = fontScale >= LARGE_TEXT_SCALE
    val country = row.country?.takeIf { row.playerId != null }
    // With the largest letters the line under the name (the table points and the score of the chickens and the other
    // rankings) goes under the photo, the name and the number, at the whole width of the card (Ernesto, 2026-12-11).
    val subtitleBelow = row.subtitle != null && fontScale >= RANKING_STACKED_TEXT_SCALE
    Column(
        Modifier.fillMaxWidth().padding(horizontal = edge, vertical = MtsTheme.spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        if (tagsAbove) {
            // The place and the flag, each on its own tag, side by side (Ernesto, 15-dic-2026).
            Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                RankingPlaceTag(row)
                country?.let { NumberAndFlagEdgeTag(number = null, country = it) }
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(rankingGap(narrow)),
        ) {
            if (!tagsAbove) {
                // The same width on every line, so the photos and the names stand in one column.
                Box(Modifier.widthIn(min = RANKING_PLACE_WIDTH.roomForText())) { RankingPlaceTag(row) }
            }
            // A team has no photo and no flag.
            if (row.playerId != null) {
                val photo = rankingPhotoSize()
                if (tagsAbove || country == null) {
                    PlayerPhoto(row.photoUrl, row.title, size = photo)
                } else {
                    // The flag on the lower right of the photo, as on the podium, so the name keeps its width.
                    Box(Modifier.size(photo + RANKING_FLAG_OVERHANG)) {
                        PlayerPhoto(row.photoUrl, row.title, size = photo)
                        Box(Modifier.align(Alignment.BottomEnd)) {
                            CountryFlag(country, width = RANKING_FLAG_WIDTH, modifier = Modifier.clip(MaterialTheme.shapes.extraSmall))
                        }
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                // The names of the players are always bold, in up to two lines with no word cut, so they can be told apart
                // also with a big system text (Ernesto, 5-dic-2026).
                NameText(
                    row.title,
                    style = LocalTextStyle.current.copy(textDecoration = if (row.excluded) TextDecoration.LineThrough else null),
                    color = ink,
                )
                // The team under the name, smaller and softer (Ernesto, 15-dic-2026), as in the list of the players.
                row.team?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = softInk, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (!subtitleBelow) {
                    row.subtitle?.let {
                        Text(it, style = MaterialTheme.typography.labelMedium, color = softInk)
                    }
                }
            }
            val points: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                    if (row.chipChicken) ChickenIcon()
                    Text(
                        row.chip,
                        style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle(),
                        color = ink,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            val score: @Composable () -> Unit = {
                row.score?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium.inTextFont(),
                        color = softInk,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
            if (LocalDensity.current.fontScale < RANKING_STACKED_TEXT_SCALE) {
                // Side by side, the score before the points, on their line (Ernesto, 9-dic-2026): the lines stay low. Only
                // the largest letters (200 %) put the score under the points (Ernesto, 10-dic-2026).
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    score()
                    points()
                }
            } else {
                // With the largest letters the score goes under the points, so the name keeps its width. The points are centered
                // over the score (Ernesto, 10-dic-2026).
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    points()
                    score()
                }
            }
            if (row.teamId != null) {
                Icon(Icons.Default.ChevronRight, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = softInk)
            }
        }
        if (subtitleBelow) {
            row.subtitle?.let {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelMedium,
                    color = softInk,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The places on the podium of the ranking of the players. */
private const val RANKING_PODIUM_PLACES = 3

/** Narrower than this, with big letters, the first three of the ranking are lines instead of a podium. */
private val RANKING_PODIUM_ROWS_MAX_WIDTH = 600.dp

/** The test tag of the podium of the ranking of the players. */
const val RANKING_PODIUM_TAG = "ranking-podium"

/**
 * The first three players on a podium (Ernesto, 2026-12-14): the second, the first and the third, each with the trophy,
 * the photo, the flag and the name over a step of the color of the medal with the points and the score under them, like the podium of
 * a finished table. A tap on a place opens the player.
 */
@Composable
private fun RankingPodium(top: List<RankingRow>, onPlayerClick: (Int) -> Unit) {
    MtsCard(Modifier.fillMaxWidth().entrance().testTag(RANKING_PODIUM_TAG)) {
        Row(
            Modifier.fillMaxWidth().padding(MtsTheme.spacing.md),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        ) {
            // Second on the left, first in the middle and third on the right, as on a podium.
            listOf(2, 1, 3).forEach { place ->
                val weight = Modifier.weight(if (place == 1) 1.15f else 1f)
                val row = top.getOrNull(place - 1)
                if (row == null) Spacer(weight) else RankingPodiumPlace(row, place, onPlayerClick, weight)
            }
        }
    }
}

/** A player on the podium of the ranking and the step under them. A tie keeps the trophy and the color of its place. */
@Composable
private fun RankingPodiumPlace(row: RankingRow, place: Int, onPlayerClick: (Int) -> Unit, modifier: Modifier) {
    val first = place == 1
    val medal = if (row.position == 1) MtsTheme.colors.firstPlaceHighlight else positionColor(row.position.coerceIn(1, 3))
    val photo = (if (first) 72.dp else 56.dp) * (1f + (LocalDensity.current.fontScale.coerceAtLeast(1f) - 1f) / 2f)
    val playerId = row.playerId
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (playerId != null) Modifier.opensInNewTab(onPlayerClick.screenRouteFor(playerId)).clickable { onPlayerClick(playerId) } else Modifier)
            .testTag("$RANKING_PODIUM_TAG-$place"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                // The own place has the green border of the own seat.
                .then(if (row.mine) Modifier.border(MtsCardDefaults.ownBorder(), MaterialTheme.shapes.medium) else Modifier)
                .padding(horizontal = MtsTheme.spacing.xs, vertical = MtsTheme.spacing.sm),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
        ) {
            PositionTrophy(row.position.coerceIn(1, 3), size = if (first) 36.dp else 28.dp)
            // The photo in a ring of the color of the medal, with the flag as a badge on its lower right.
            Box(Modifier.size(photo)) {
                Box(Modifier.fillMaxSize().border(3.dp, medal, CircleShape).padding(5.dp), contentAlignment = Alignment.Center) {
                    PlayerPhoto(row.photoUrl, row.title, size = photo - 10.dp)
                }
                row.country?.let { country ->
                    Box(Modifier.align(Alignment.BottomEnd)) {
                        CountryFlag(country, width = 20.dp.withTextScale(), modifier = Modifier.clip(MaterialTheme.shapes.extraSmall))
                    }
                }
            }
            // A long name takes two lines on the narrow places of a phone, and never breaks inside a word.
            NameText(
                row.title,
                style = (if (first) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).inTextFont()
                    .copy(textDecoration = if (row.excluded) TextDecoration.LineThrough else null),
                textAlign = TextAlign.Center,
            )
            row.team?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            row.subtitle?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center) }
        }
        PodiumStep(place, positionColor(row.position.coerceIn(1, 3)), Modifier.padding(top = MtsTheme.spacing.xs)) {
            // The points are as big as the place is high, never cut nor made smaller.
            Text(
                row.chip,
                Modifier.padding(horizontal = MtsTheme.spacing.xxs),
                style = when (place) {
                    // A little bigger than on a table, with the score under them (Ernesto, 2026-12-14).
                    1 -> MaterialTheme.typography.headlineLarge
                    2 -> MaterialTheme.typography.headlineSmall
                    else -> MaterialTheme.typography.titleLarge
                    // With big letters the three grow together, the first as a title (Ernesto, 2026-12-15).
                }.inTextFont().emphasized().holdingTitle(alongWith = MaterialTheme.typography.headlineLarge),
                textAlign = TextAlign.Center,
            )
            // The score under the points, smaller, on the step too (Ernesto, 2026-12-14).
            row.score?.let {
                Text(
                    it,
                    Modifier.padding(horizontal = MtsTheme.spacing.xxs),
                    style = MaterialTheme.typography.bodyLarge.inTextFont().emphasized(),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/** From this text scale (200 %) on, the score of a ranking line goes under its points. */
private const val RANKING_STACKED_TEXT_SCALE = 2f

/** The search box of the ranking. */
const val RANKING_SEARCH_TAG = "ranking-search"

/** The test tag of the arrow that shows the previous ranking. */
const val RANKING_PREVIOUS_TAG = "ranking-previous"

/** The test tag of the arrow that shows the next ranking. */
const val RANKING_NEXT_TAG = "ranking-next"

/** The test tag of the name of the ranking, which opens the list of the rankings. */
const val RANKING_KIND_CHOICE_TAG = "ranking-kind-choice"

/** The test tag of the notice of the ranking before the first hand, above the players. */
const val RANKING_BEFORE_START_TAG = "ranking-before-start"

/**
 * The choice of the ranking: its name, big, between two arrows, with one dot for each ranking under the name. Only one
 * ranking shows at a time, so it reads as one choice, and it takes one line (Ernesto, 9-dic-2026: no chips). The
 * arrows go round: after the last ranking comes the first one. A swipe on the list does the same. A tap on the name
 * opens the list of all the rankings, each with its icon (Ernesto, 12-dic-2026).
 */
@Composable
private fun RankingKindStepper(kinds: List<RankingKind>, selected: RankingKind, onSelect: (RankingKind) -> Unit, modifier: Modifier = Modifier) {
    val index = kinds.indexOf(selected).coerceAtLeast(0)
    val previous = kinds[(index - 1 + kinds.size) % kinds.size]
    val next = kinds[(index + 1) % kinds.size]
    val colors = MaterialTheme.colorScheme
    val menu = rememberSelectMenuState()
    val options = kinds.map { kind ->
        SelectOption(kind, stringResource(kind.title), leadingIcon = { RankingKindIcon(kind, Modifier.size(20.dp.withTextScale())) })
    }
    MtsCard(modifier.fillMaxWidth(), style = MtsCardStyle.Flat) {
        Row(Modifier.fillMaxWidth().padding(MtsTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onSelect(previous) }, modifier = Modifier.testTag(RANKING_PREVIOUS_TAG)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = stringResource(previous.title), tint = MtsTheme.colors.link)
            }
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium).clickable(role = Role.DropdownList, onClick = menu::open)
                        .testTag(RANKING_KIND_CHOICE_TAG).semantics(mergeDescendants = true) {}.padding(vertical = MtsTheme.spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                ) {
                    RankingKindTitle(selected)
                    // One dot for each ranking, the shown one in green: how many there are and where this one is.
                    Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        kinds.forEach { kind ->
                            Box(
                                Modifier.size(7.dp.withTextScale()).clip(CircleShape)
                                    .background(if (kind == selected) MtsTheme.colors.link else colors.outlineVariant),
                            )
                        }
                    }
                }
                SelectMenu(menu, options, selected, onSelect)
            }
            IconButton(onClick = { onSelect(next) }, modifier = Modifier.testTag(RANKING_NEXT_TAG)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = stringResource(next.title), tint = MtsTheme.colors.link)
            }
        }
    }
}

/**
 * The name of the shown ranking, centered on the card, with its icon just before its longest line and centered in height
 * (Ernesto, 10-dic-2026): the icon never moves the name off the center, and it stays next to it also when the name
 * takes two lines with big letters. A down arrow just after the longest line says that a tap opens the list of the
 * rankings (Ernesto, 12-dic-2026), the same arrow as the other menu choices.
 */
@Composable
private fun RankingKindTitle(kind: RankingKind) {
    val title = stringResource(kind.title)
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val gap = MtsTheme.spacing.sm
    Layout(
        content = {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium.emphasized(),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                onTextLayout = { layout[0] = it },
            )
            RankingKindIcon(kind, Modifier.size(20.dp.withTextScale()).clearAndSetSemantics {})
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = MtsTheme.colors.link)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val iconPlaceable = measurables[1].measure(Constraints())
        val arrowPlaceable = measurables[2].measure(Constraints())
        val side = maxOf(iconPlaceable.width, arrowPlaceable.width) + gap.roundToPx()
        val width = constraints.maxWidth
        // The same room on both sides, so the name stays in the middle of the card.
        val text = measurables[0].measure(Constraints(maxWidth = (width - 2 * side).coerceAtLeast(0)))
        val result = layout[0]
        val longest = if (result == null) {
            text.width.toFloat()
        } else {
            (0 until result.lineCount).maxOf { result.getLineRight(it) - result.getLineLeft(it) }
        }
        val height = maxOf(text.height, iconPlaceable.height, arrowPlaceable.height)
        layout(width, height) {
            val textX = (width - text.width) / 2
            text.place(textX, (height - text.height) / 2)
            val lineStart = textX + ((text.width - longest) / 2).toInt()
            val lineEnd = lineStart + longest.toInt()
            iconPlaceable.place(lineStart - gap.roundToPx() - iconPlaceable.width, (height - iconPlaceable.height) / 2)
            arrowPlaceable.place(lineEnd + gap.roundToPx() / 2, (height - arrowPlaceable.height) / 2)
        }
    }
}

/** The icon of a ranking, in color (Ernesto, 10-dic-2026): the colored chicken, the gold of the first place and the wooden table (12-dic). */
@Composable
private fun RankingKindIcon(kind: RankingKind, modifier: Modifier) {
    when (kind) {
        RankingKind.PLAYERS -> Icon(Icons.Default.People, contentDescription = null, modifier, tint = MtsTheme.colors.link)
        RankingKind.TEAMS -> Icon(Icons.Default.Groups, contentDescription = null, modifier, tint = MtsTheme.colors.link)
        RankingKind.CHICKEN -> ChickenIcon(modifier = modifier)
        RankingKind.BEST -> BestHandIcon(place = 1, modifier = modifier, contentDescription = null)
        RankingKind.TABLE_SCORE -> BestTableScoreIcon(modifier = modifier, contentDescription = null, wood = true)
        RankingKind.HAND_SCORE -> BestHandScoreIcon(place = 1, modifier = modifier, contentDescription = null)
    }
}

/** How far a finger goes sideways on the ranking list to change the ranking. */
private val SwipeDistance = 64.dp

/** A sideways swipe on the list calls [onSwipe]: to the left the next ranking (1), to the right the previous one (-1). */
private fun Modifier.rankingSwipe(onSwipe: ((Int) -> Unit)?): Modifier = if (onSwipe == null) {
    this
} else {
    pointerInput(onSwipe) {
        var dragged = 0f
        detectHorizontalDragGestures(
            onDragStart = { dragged = 0f },
            onDragEnd = {
                val limit = SwipeDistance.toPx()
                when {
                    dragged <= -limit -> onSwipe(1)
                    dragged >= limit -> onSwipe(-1)
                }
            },
        ) { _, amount -> dragged += amount }
    }
}
