package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.byRound
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.usecase.TournamentStatisticsData
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.BigNumber
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStandingCard
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStatisticsPanel
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.StatCard
import com.etologic.mahjongtournamentsuite.presentation.components.StatGrid
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.TeamRoundsCard
import com.etologic.mahjongtournamentsuite.presentation.components.hasResults
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRouteFor
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.stats_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.team_member_points
import mahjongtournamentsuite.playerapp.generated.resources.team_member_score
import mahjongtournamentsuite.playerapp.generated.resources.team_member_win_rate
import mahjongtournamentsuite.playerapp.generated.resources.team_members
import mahjongtournamentsuite.playerapp.generated.resources.team_statistics_empty
import mahjongtournamentsuite.playerapp.generated.resources.team_statistics_note
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.math.roundToInt

/**
 * The statistics of a team: one player made of all the tables of its [members]. The tables are in play order, round by
 * round. Null when no member has statistics.
 */
internal fun teamStatistics(teamId: Int, members: Collection<Int>, players: List<PlayerStatistics>): PlayerStatistics? {
    val results = players.filter { it.playerId in members }.flatMap { it.results }
    if (results.isEmpty()) return null
    return PlayerStatistics(playerId = -teamId, results = results.sortedWith(compareBy({ it.roundId }, { it.tableId })))
}

/**
 * The Stats tab of a team: the place of the team, one line for each player, and the statistics of all the tables of the
 * team together. A tap on a player opens that player.
 */
@Composable
internal fun TeamStatisticsTab(
    tournamentId: String,
    members: List<Int>,
    ranking: TeamRanking?,
    /** The place of the team at the end of each round. */
    places: Map<Int, Int>?,
    teamCount: Int,
    onOpenPlayer: (Int) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    /** After the statistics, for example the tables of the team. */
    bottom: (@Composable () -> Unit)? = null,
) {
    val presenter = koinInject<PlayerStatisticsPresenter>()
    var data by remember(tournamentId) { mutableStateOf<TournamentStatisticsData?>(null) }
    var message by remember(tournamentId) { mutableStateOf<UiText?>(null) }
    suspend fun load(mode: RefreshMode) {
        when (val result = presenter.tournament(tournamentId, mode, track = mode != RefreshMode.FORCE)) {
            is AppResult.Success -> data = result.value
            is AppResult.Failure -> if (data == null) message = result.error.toUiText()
        }
    }
    LaunchedEffect(tournamentId) { load(RefreshMode.IF_CHANGED) }
    // Pulling the statistics down reads them again.
    ProvidePullToRefresh(rememberPullToRefresh { load(RefreshMode.FORCE) })
    val loading = data == null && message == null
    LaunchedEffect(loading) { onLoadingChange(loading) }
    DisposableEffect(Unit) { onDispose { onLoadingChange(false) } }
    Column(
        Modifier.fillMaxSize().verticalScrollWithIndicators(rememberPersistentScrollState("team-statistics-" + members.joinToString("-")), MtsScrollbar.Overlay)
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        message?.let { AppErrorDialog(it, onDismiss = { message = null }) }
        val loaded = data ?: run {
            if (message == null) AppLoadingCompact()
            return@Column
        }
        val teamId = loaded.slots.firstOrNull { it.id in members }?.team ?: 0
        // Before the first hand the place says nothing: every team is first with 0 points.
        val standing: (@Composable (Modifier) -> Unit)? = ranking?.takeIf { loaded.hasResults }?.let { { modifier -> PlayerStandingCard(it.position, it.points, it.score, modifier, places = places, of = teamCount) } }
        val combined = teamStatistics(teamId, members, loaded.statistics.players)
        // The place of the team first, then its players, then the statistics of all their tables together.
        standing?.invoke(Modifier.fillMaxWidth())
        MembersCard(loaded, members, onOpenPlayer)
        if (combined == null) {
            AppEmptyState(StatisticsIcon, stringResource(Res.string.stats_empty_title), stringResource(Res.string.team_statistics_empty))
        } else {
            val roundIds = loaded.tournament.roundIds()
            val memberRounds = members.mapNotNull { slot ->
                loaded.statistics.players.firstOrNull { it.playerId == slot }?.let { (loaded.names[slot] ?: "-") to it.byRound(roundIds) }
            }
            // By round goes under Places, like in the stats of a player (Ernesto, 15-dic-2026); the note on how the team
            // adds up goes in the info icon of the card (14-dic-2026). No Best rivals: they say nothing for a team.
            PlayerStatisticsPanel(
                combined,
                tournaments = listOf(loaded.tournament),
                showRivals = false,
                afterPlaces = { modifier ->
                    TeamRoundsCard(combined.byRound(roundIds), memberRounds, places, teamCount, modifier, info = stringResource(Res.string.team_statistics_note))
                },
            )
        }
        bottom?.invoke()
    }
}

/** One line for each player of the team: the name, then the points, the score and the win rate in the tournament. */
@Composable
private fun MembersCard(data: TournamentStatisticsData, members: List<Int>, onOpenPlayer: (Int) -> Unit) {
    val stats = data.statistics.players.associateBy { it.playerId }
    val rows = members.sortedByDescending { stats[it]?.totalPoints ?: 0.0 }
    StatCard(stringResource(Res.string.team_members), Modifier.fillMaxWidth()) {
        rows.forEach { slot ->
            val player = stats[slot]
            Column(
                Modifier.fillMaxWidth().opensInNewTab(onOpenPlayer.screenRouteFor(slot)).clickable { onOpenPlayer(slot) }.padding(vertical = MtsTheme.spacing.xs),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    PlayerFlag(data.profiles[slot]?.country?.takeIf { it.isNotBlank() } ?: data.slots.firstOrNull { it.id == slot }?.country)
                    NameText(data.names[slot] ?: "-")
                }
                // Three small cells, like the numbers of the standing but smaller (Ernesto, 10-dic-2026): they go in one
                // line on a phone, and under each other when the letters are big.
                StatGrid(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.xs), minCellWidth = 72.dp, maxCellWidth = 160.dp, gap = 8.dp) {
                    BigNumber(stringResource(Res.string.team_member_points), player?.let { formatPoints(it.totalPoints) } ?: "-", small = true)
                    BigNumber(stringResource(Res.string.team_member_score), player?.totalScore?.toString() ?: "-", small = true)
                    BigNumber(
                        stringResource(Res.string.team_member_win_rate),
                        player?.winRate?.let { "${(it * 100).roundToInt()}%" } ?: "-",
                        small = true,
                    )
                }
            }
        }
    }
}
