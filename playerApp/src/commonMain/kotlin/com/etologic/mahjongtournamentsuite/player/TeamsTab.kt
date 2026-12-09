package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** The name of a team, or null when the tournament has no team with that id. */
internal fun PlayerTournamentView.teamNameOf(teamId: Int?): String? = teamId?.let { teamNames[it] }

/** The players of a team, by slot. */
internal fun PlayerTournamentView.membersOf(teamId: Int): List<Int> = players.values.filter { it.team == teamId }.map { it.slotId }.sorted()

/** The tables where at least one player of the team plays, by round and table. */
internal fun PlayerTournamentView.tablesOfTeam(teamId: Int): List<PlayerTable> {
    val members = membersOf(teamId).toSet()
    return tables.filter { table -> table.playerSlots().any { it in members } }.sortedWith(compareBy({ it.roundId }, { it.tableId }))
}
