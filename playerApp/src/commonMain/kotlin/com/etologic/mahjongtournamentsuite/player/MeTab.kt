package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStandingCard
import com.etologic.mahjongtournamentsuite.presentation.components.PositionTrophy
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.me_not_drawn
import mahjongtournamentsuite.playerapp.generated.resources.me_see_more_stats
import mahjongtournamentsuite.playerapp.generated.resources.me_team
import mahjongtournamentsuite.playerapp.generated.resources.player_position
import mahjongtournamentsuite.playerapp.generated.resources.ranking_points_score
import mahjongtournamentsuite.playerapp.generated.resources.scope_player
import mahjongtournamentsuite.playerapp.generated.resources.team_n
import mahjongtournamentsuite.playerapp.generated.resources.team_see
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

/** The test tag of the summary of the own rounds in the Me tab. */
const val ME_TABLE_TAG = "me-table"

/** The test tag of the button under the summary in the Me tab that opens the Stats tab. */
const val ME_SEE_STATS_TAG = "me-see-stats"

/** The test tag of the row of a player of the own team in the Me tab, followed by the slot. */
const val ME_TEAM_MEMBER_TAG = "me-team-member-"

/** The test tag of the button to the page of the own team in the Me tab. */
const val ME_TEAM_OPEN_TAG = "me-team-open"

/** The test tag of the place, rank, points and score, at the top of the Me tab. */
const val ME_STANDING_TAG = "me-standing"

/**
 * The Me tab of a tournament, for the signed-in player who plays it: all the own rounds in one table, with the table of
 * the round in play (or the next one) marked, under the place and over the team (navigation review, 9-dic-2026). The Share button
 * in the header of that table shares it as an image, and the own statistics are in the Stats tab (Ernesto, 17-dic-2026).
 */
@Composable
internal fun MeTab(
    view: PlayerTournamentView,
    onOpenTable: (PlayerTable) -> Unit,
    onOpenTeam: (Int) -> Unit,
    onSeeStats: () -> Unit,
) {
    val slot = view.mySlotId ?: return
    val myTables = remember(view) { view.myTables.sortedBy { it.roundId } }
    // The table of the round in play, or of the next one: the first that is not complete.
    val current = myTables.firstOrNull { !it.isComplete }
    val teamId = view.players[slot]?.team?.takeIf { view.tournament.isTeams && it > 0 }
    val pad = Modifier.padding(horizontal = 16.dp)
    // The summary is recorded, so its Share button shares it as an image.
    val summaryLayer = rememberGraphicsLayer()
    val share = rememberSummaryShare(view, slot, summaryLayer)
    Column(
        Modifier.fillMaxWidth().verticalScrollWithIndicators(rememberScrollState(), MtsScrollbar.Overlay)
            .padding(top = 12.dp, bottom = 12.dp + LocalFabClearance.current),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        // First the place, only its numbers (Ernesto, 17-dic-2026). Before the first hand every player is first with 0.
        val ranking = view.rankings.players.firstOrNull { it.playerId == slot }
        if (ranking != null && view.rankings.hasResults) {
            PlayerStandingCard(ranking.position, ranking.points, ranking.score, pad.fillMaxWidth().testTag(ME_STANDING_TAG), showTitle = false)
        }
        // Then all the own rounds in one table, as the shared image, with the table of the round in play (or the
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
                onShare = share.takeIf { view.hasResultsOf(slot) },
                bottom = {
                    // Centered, outlined and with no background, only on screen (Ernesto, 17-dic-2026).
                    Box(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.xs, bottom = MtsTheme.spacing.md), contentAlignment = Alignment.Center) {
                        OutlinedButton(onSeeStats, Modifier.testTag(ME_SEE_STATS_TAG)) { ButtonText(stringResource(Res.string.me_see_more_stats)) }
                    }
                },
            )
        }
        teamId?.let { TeamCard(view, it, onOpenTeam.forItem(it)) }
    }
}

/**
 * The team of the player: its name, its place and its points, then each player of the team with their place, points
 * and score (Ernesto, 17-dic-2026), and a centred outlined button to the page of the team.
 */
@Composable
private fun TeamCard(view: PlayerTournamentView, teamId: Int, onOpen: () -> Unit) {
    val row = view.rankings.teams.firstOrNull { it.teamId == teamId }
    val results = view.rankings.hasResults
    val members = remember(view, teamId) {
        val ranking = view.rankings.players.associateBy { it.playerId }
        view.players.filterValues { it.team == teamId }.keys
            .sortedWith(compareBy({ ranking[it]?.position ?: Int.MAX_VALUE }, { view.nameOf(it) }))
            .map { it to ranking[it] }
    }
    MtsCard(modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            Text(stringResource(Res.string.me_team), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Default.Groups, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.weight(1f)) {
                    NameText(view.teamNames[teamId] ?: stringResource(Res.string.team_n, teamId))
                    if (row != null && results) PointsScore(row.points, row.score)
                }
                if (row != null && results) RankWithTrophy(row.position, MaterialTheme.typography.titleSmall)
            }
            MtsDivider()
            members.forEachIndexed { index, (slot, ranking) ->
                if (index > 0) MtsDivider()
                Row(
                    Modifier.fillMaxWidth().testTag("$ME_TEAM_MEMBER_TAG$slot"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CountryFlag(view.players[slot]?.country.orEmpty(), width = 24.dp)
                    Column(Modifier.weight(1f)) {
                        NameText(view.nameOf(slot))
                        if (ranking != null && results) PointsScore(ranking.points, ranking.score)
                    }
                    if (ranking != null && results) RankWithTrophy(ranking.position, MaterialTheme.typography.titleSmall)
                }
            }
            OutlinedButton(onOpen, Modifier.align(Alignment.CenterHorizontally).testTag(ME_TEAM_OPEN_TAG)) { ButtonText(stringResource(Res.string.team_see)) }
        }
    }
}

/** The table points and the score under a name, as in the Ranking tab (Ernesto, 17-dic-2026). */
@Composable
private fun PointsScore(points: Double, score: Int) {
    Text(
        stringResource(Res.string.ranking_points_score, formatPoints(points), score),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * The place before a small trophy, so it is not taken for the number of the player (Ernesto, 17-dic-2026): gold, silver
 * and bronze for the first three, a plain one for the others.
 */
@Composable
private fun RankWithTrophy(position: Int, style: TextStyle) {
    // The trophy at the end, so the trophies of all the lines are in one column (Ernesto, 17-dic-2026).
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
        Text(stringResource(Res.string.player_position, position), style = style)
        if (position in 1..3) {
            PositionTrophy(position, size = 18.dp)
        } else {
            Icon(Icons.Default.EmojiEvents, contentDescription = null, Modifier.size(18.dp.withTextScale()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
    mySlotId: Int,
    onLoadingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
) {
    // Any player of the tournament, the signed-in one first (Ernesto, 17-dic-2026: always within the tournament).
    var chosen by rememberSaveable(view.tournament.id) { mutableIntStateOf(mySlotId) }
    val slotId = chosen.takeIf { it in view.players } ?: mySlotId
    val statistics = koinInject<PlayerStatisticsPresenter>()
    val emaId by produceState<String?>(null, view.tournament.id, slotId) {
        value = (statistics.tournament(view.tournament.id) as? AppResult.Success)?.value?.profiles?.get(slotId)?.emaId?.takeIf { it.isNotBlank() }
    }
    // 1 while the tab shows the statistics of all the tournaments of the player.
    var allTournaments by rememberPersistentInt("statsAllTournaments", 0)
    PlatformBackHandler(enabled = allTournaments == 1) { allTournaments = 0 }
    val options = remember(view) {
        view.players.keys.sortedBy { view.nameOf(it).lowercase() }.map { slot ->
            SelectOption(slot, view.nameOf(slot), leadingIcon = { CountryFlag(view.players[slot]?.country.orEmpty(), width = 20.dp) })
        }
    }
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
        top = {
            SelectField(
                stringResource(Res.string.scope_player),
                options,
                slotId,
                { slot ->
                    chosen = slot
                    allTournaments = 0
                },
                Modifier.fillMaxWidth().testTag(STATS_PLAYER_CHOICE_TAG),
            )
        },
    )
}

/** The test tag of the choice of the player in the Stats tab. */
const val STATS_PLAYER_CHOICE_TAG = "stats-player-choice"
