package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentText
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.players_search_empty
import mahjongtournamentsuite.playerapp.generated.resources.team_n
import org.jetbrains.compose.resources.stringResource

/** The name of a team, or null when the tournament has no team with that id. */
internal fun PlayerTournamentView.teamNameOf(teamId: Int?): String? = teamId?.let { teamNames[it] }

/** The players of a team, by slot. */
internal fun PlayerTournamentView.membersOf(teamId: Int): List<Int> = players.values.filter { it.team == teamId }.map { it.slotId }.sorted()

/** The tables where at least one player of the team plays, by round and table. */
internal fun PlayerTournamentView.tablesOfTeam(teamId: Int): List<PlayerTable> {
    val members = membersOf(teamId).toSet()
    return tables.filter { table -> table.playerSlots().any { it in members } }.sortedWith(compareBy({ it.roundId }, { it.tableId }))
}

/** One team of the list of the teams: its name, null when it has none, and its players by name. */
internal data class TeamListRow(val teamId: Int, val name: String?, val members: List<PlayerListRow>, val mine: Boolean)

/** The teams that have players, by name (the ones without a name last, by number), each with its players by name. The list of the teams before the first hand. */
internal fun PlayerTournamentView.teamRows(): List<TeamListRow> {
    val byTeam = playerRows().groupBy { players[it.slotId]?.team ?: 0 }.filterKeys { it > 0 }
    return byTeam.map { (teamId, members) -> TeamListRow(teamId, teamNames[teamId], members, members.any { it.mine }) }
        .sortedWith(compareBy<TeamListRow> { it.name == null }.thenBy { it.name?.lowercase() }.thenBy { it.teamId })
}

/** True when the team has every word of [query] in its name or in the names and countries of its players. */
internal fun TeamListRow.matches(query: String, name: String): Boolean {
    val words = query.split(' ', '\t').map(::normalizeSearchText).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val text = (listOf(name) + members.flatMap { listOfNotNull(it.name, it.country) }).joinToString(" ") { normalizeSearchText(it) }
    return words.all { it in text }
}

/** The test tag of the search of the list of the teams. */
const val TEAM_SEARCH_TAG = "team-search"

/**
 * The teams of the tournament before the first hand (Ernesto, 17-dic-2026): one card for each team with its players,
 * without points. A search on top, as in the list of the players. A tap opens the page of the team ([onSelect]).
 */
@Composable
internal fun TeamList(view: PlayerTournamentView, onSelect: (Int) -> Unit) {
    var query by rememberPersistentText("teams-search", "")
    val rows = remember(view) { view.teamRows() }
    val names = rows.associate { it.teamId to (it.name ?: stringResource(Res.string.team_n, it.teamId)) }
    val shown = rows.filter { it.matches(query.orEmpty(), names.getValue(it.teamId)) }
    val listState = rememberPersistentLazyListState("teams")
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
                tag = TEAM_SEARCH_TAG,
            )
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                Text(
                    stringResource(Res.string.players_search_empty),
                    Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        items(shown, key = { it.teamId }) { row -> ListItemMotion { TeamListCard(row, names.getValue(row.teamId)) { onSelect(row.teamId) } } }
    }
}

/** The card of a team: its name, then one line for each player with the flag. The own team is green, as the own player. */
@Composable
private fun TeamListCard(row: TeamListRow, name: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    MtsCard(
        onClick = onClick,
        modifier = Modifier.entrance().fillMaxWidth().testTag("team-${row.teamId}"),
        containerColor = if (row.mine) MtsTheme.colors.selection else MtsCardDefaults.containerColor(MtsCardStyle.Raised),
        contentColor = if (row.mine) colors.onPrimary else colors.onSurface,
    ) {
        val soft = if (row.mine) colors.onPrimary else colors.onSurfaceVariant
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                NameText(name, style = MaterialTheme.typography.titleMedium)
                row.members.forEach { member ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        PlayerFlag(member.country)
                        NameText(member.name, style = MaterialTheme.typography.bodyMedium, color = soft, emphasized = false)
                    }
                }
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = soft)
        }
    }
}
