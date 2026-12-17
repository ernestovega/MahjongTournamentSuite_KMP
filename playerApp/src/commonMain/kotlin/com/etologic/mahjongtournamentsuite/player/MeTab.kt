package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStandingCard
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.me_not_drawn
import mahjongtournamentsuite.playerapp.generated.resources.me_team
import mahjongtournamentsuite.playerapp.generated.resources.player_position
import mahjongtournamentsuite.playerapp.generated.resources.team_n
import mahjongtournamentsuite.playerapp.generated.resources.team_see
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The test tag of the summary of the own rounds in the Me tab. */
const val ME_TABLE_TAG = "me-table"

/**
 * The Me tab of a tournament, for the signed-in player who plays it: all the own rounds in one table, with the table of
 * the round in play (or the next one) marked, the place and the team (navigation review, 9-dic-2026). The floating
 * Share button of the tournament screen shares that table as an image, and the own statistics are in the Stats tab
 * (Ernesto, 17-dic-2026).
 */
@Composable
internal fun MeTab(
    view: PlayerTournamentView,
    onOpenTable: (PlayerTable) -> Unit,
    onOpenTeam: (Int) -> Unit,
    /** Records the summary of the rounds, for the floating Share button of the tournament screen. */
    summaryLayer: GraphicsLayer,
) {
    val slot = view.mySlotId ?: return
    val myTables = remember(view) { view.myTables.sortedBy { it.roundId } }
    // The table of the round in play, or of the next one: the first that is not complete.
    val current = myTables.firstOrNull { !it.isComplete }
    val ranking = view.rankings.players.firstOrNull { it.playerId == slot }
    val teamId = view.players[slot]?.team?.takeIf { view.tournament.isTeams && it > 0 }
    val pad = Modifier.padding(horizontal = 16.dp)
    Column(
        Modifier.fillMaxWidth().verticalScrollWithIndicators(rememberScrollState(), MtsScrollbar.Overlay)
            .padding(top = 12.dp, bottom = 12.dp + LocalFabClearance.current),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        // First, all the own rounds in one table, as the shared image, with the table of the round in play (or the
        // next one) marked; a row opens its table (Ernesto, 17-dic-2026: in place of the card of that table). Before
        // the draw there is nothing to show yet.
        if (myTables.isEmpty()) {
            Text(
                stringResource(Res.string.me_not_drawn),
                pad,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            ShareableResultsSummary(
                view,
                slot,
                emaId = null,
                layer = summaryLayer,
                modifier = Modifier.padding(horizontal = 8.dp).testTag(ME_TABLE_TAG),
                selectedRound = current?.roundId,
                onRowClick = { row -> myTables.firstOrNull { it.roundId == row.round }?.let(onOpenTable) },
            )
        }
        // The place. Its line round by round is under the table of the rounds. Before the first hand every player is
        // first with 0.
        if (ranking != null && view.rankings.hasResults) {
            Column(pad, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                PlayerStandingCard(ranking.position, ranking.points, ranking.score, Modifier.fillMaxWidth())
            }
        }
        teamId?.let { TeamCard(view, it, onOpenTeam.forItem(it)) }
    }
}

/** The team of the player: its name, its place and its points, and the way to its page. */
@Composable
private fun TeamCard(view: PlayerTournamentView, teamId: Int, onOpen: () -> Unit) {
    val row = view.rankings.teams.firstOrNull { it.teamId == teamId }
    MtsCard(onClick = onOpen, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            Text(stringResource(Res.string.me_team), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Groups, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(1f)) {
                    NameText(view.teamNames[teamId] ?: stringResource(Res.string.team_n, teamId))
                }
                if (row != null && view.rankings.hasResults) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(Res.string.player_position, row.position), style = MaterialTheme.typography.titleMedium)
                        Text(formatPoints(row.points), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(stringResource(Res.string.team_see), Modifier.align(Alignment.End), style = MaterialTheme.typography.labelLarge, color = MtsTheme.colors.link)
        }
    }
}

/**
 * The Stats tab of a tournament, for the signed-in player who plays it: the own page, as the page of any player, with
 * the statistics of all the own tournaments behind its button. Back from those comes to this tournament.
 */
@Composable
internal fun OwnStatsTab(
    navController: NavHostController,
    view: PlayerTournamentView,
    slotId: Int,
    onLoadingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
) {
    val statistics = koinInject<PlayerStatisticsPresenter>()
    val emaId by produceState<String?>(null, view.tournament.id, slotId) {
        value = (statistics.tournament(view.tournament.id) as? AppResult.Success)?.value?.profiles?.get(slotId)?.emaId?.takeIf { it.isNotBlank() }
    }
    // 1 while the tab shows the statistics of all the tournaments of the player.
    var allTournaments by rememberPersistentInt("statsAllTournaments", 0)
    PlatformBackHandler(enabled = allTournaments == 1) { allTournaments = 0 }
    TournamentPlayerPage(
        navController,
        view,
        slotId,
        emaId = emaId,
        allTournaments = allTournaments == 1,
        onAllTournamentsChange = { allTournaments = if (it) 1 else 0 },
        onLoadingChange = onLoadingChange,
        modifier = modifier,
        contentModifier = contentModifier,
    )
}
