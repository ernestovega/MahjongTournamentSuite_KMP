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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerStandingCard
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.forItem
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.me_not_drawn
import mahjongtournamentsuite.playerapp.generated.resources.me_table_next
import mahjongtournamentsuite.playerapp.generated.resources.me_table_now
import mahjongtournamentsuite.playerapp.generated.resources.me_tables_and_stats
import mahjongtournamentsuite.playerapp.generated.resources.me_team
import mahjongtournamentsuite.playerapp.generated.resources.player_position
import mahjongtournamentsuite.playerapp.generated.resources.team_n
import mahjongtournamentsuite.playerapp.generated.resources.team_see
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

/** The test tag of the card of the own table in the Me tab. */
const val ME_TABLE_TAG = "me-table"

/** The test tag of the button of the Me tab that opens the own tables and statistics. */
const val ME_PLAYER_BUTTON_TAG = "me-player"

/**
 * The Me tab of a tournament, for the signed-in player who plays it: the own table of the round in play (or the next
 * one), the place, the team and the way to the own tables and statistics. Everything of
 * the player is here, in one place (navigation review, 9-dic-2026). All the rounds in one table, to share, open from
 * the floating button "Share my results" of the tournament screen (Ernesto, 15-dic-2026).
 */
@Composable
internal fun MeTab(
    view: PlayerTournamentView,
    onOpenTable: (PlayerTable) -> Unit,
    onOpenTeam: (Int) -> Unit,
    onOpenPlayer: (Int) -> Unit,
) {
    val slot = view.mySlotId ?: return
    val myTables = remember(view) { view.myTables.sortedBy { it.roundId } }
    // The table of the round in play, or of the next one: the first that is not complete.
    val current = myTables.firstOrNull { !it.isComplete }
    val ranking = view.rankings.players.firstOrNull { it.playerId == slot }
    val places = remember(view, slot) { view.rankingsByRound().placesOfPlayer(slot) }
    val teamId = view.players[slot]?.team?.takeIf { view.tournament.isTeams && it > 0 }
    val pad = Modifier.padding(horizontal = 16.dp)
    Column(
        Modifier.fillMaxWidth().verticalScrollWithIndicators(rememberScrollState(), MtsScrollbar.Overlay)
            .padding(top = 12.dp, bottom = 12.dp + LocalFabClearance.current),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        // First, where to sit. Before the draw of the round there is nothing to show yet.
        if (current != null) {
            Column(pad.testTag(ME_TABLE_TAG), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                // "Now" once a hand of the round is played; before, it is the next table.
                val playing = view.tables.any { it.roundId == current.roundId && it.doneHands > 0 }
                SectionTitle(stringResource(if (playing) Res.string.me_table_now else Res.string.me_table_next))
                TableSummaryCard(view, current, highlightSlot = slot, showRound = true, onClick = onOpenTable.forItem(current))
            }
        } else if (myTables.isEmpty()) {
            Text(
                stringResource(Res.string.me_not_drawn),
                pad,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // The place, with the line of the place round by round. Before the first hand every player is first with 0.
        if (ranking != null && view.rankings.hasResults) {
            Column(pad, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                PlayerStandingCard(ranking.position, ranking.points, ranking.score, Modifier.fillMaxWidth(), places = places, of = view.players.size)
            }
        }
        // All the own statistics, right under the place (Ernesto, 15-dic-2026: in place of "See ranking").
        SeeAllStatsButton(pad, onOpenPlayer.forItem(slot))
        teamId?.let { TeamCard(view, it, onOpenTeam.forItem(it)) }
    }
}

/** The button that opens the page of the own statistics and tables in the tournament. */
@Composable
private fun SeeAllStatsButton(modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = modifier.fillMaxWidth().testTag(ME_PLAYER_BUTTON_TAG).opensInNewTab(onClick.screenRoute)) {
        ButtonText(stringResource(Res.string.me_tables_and_stats))
    }
}

/** The title of a part of the Me tab: big and centred over its card, as the titles of the cards (Ernesto, 15-dic-2026). */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth(),
        // Like the titles of the cards, it grows with the letters only a little (Ernesto, 15-dic-2026).
        style = MaterialTheme.typography.headlineMedium.holdingTitle(),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
    )
}

/** The team of the player: its name, its place and its points, and the way to its page. */
@Composable
private fun TeamCard(view: PlayerTournamentView, teamId: Int, onOpen: () -> Unit) {
    val row = view.rankings.teams.firstOrNull { it.teamId == teamId }
    MtsCard(onClick = onOpen, modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(), border = MtsCardDefaults.ownBorder()) {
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
