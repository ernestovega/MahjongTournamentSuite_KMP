package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlin.test.Test
import kotlin.test.assertEquals

class RoundTablesByPlayerTest {
    private fun table(roundId: Int, tableId: Int, vararg playerIds: Int, done: Boolean = false, progress: Boolean = false) = TournamentTable(
        roundId = roundId,
        tableId = tableId,
        playerIds = playerIds.toList(),
        isCompleted = done,
        useTotalsOnly = false,
        hasProgress = progress,
    )

    @Test
    fun eachPlayerGetsTheTableOfEveryRoundInRoundOrder() {
        val tables = listOf(
            table(2, 1, 1, 3, progress = true),
            table(1, 2, 1, 4, done = true),
            table(1, 1, 2, 3, done = true),
            table(2, 2, 2, 4),
        )

        val result = roundTablesByPlayer(tables)

        // The seat is the place of the player in the table; the rivals are the others, and the state comes from the table.
        assertEquals(
            listOf(PlayerRoundTable(1, 2, 0, listOf(4), RoundTableState.DONE), PlayerRoundTable(2, 1, 0, listOf(3), RoundTableState.IN_PLAY)),
            result[1],
        )
        assertEquals(
            listOf(PlayerRoundTable(1, 1, 1, listOf(2), RoundTableState.DONE), PlayerRoundTable(2, 1, 1, listOf(1), RoundTableState.IN_PLAY)),
            result[3],
        )
        assertEquals(listOf(PlayerRoundTable(1, 1, 0, listOf(3), RoundTableState.DONE), PlayerRoundTable(2, 2, 0, listOf(4), RoundTableState.PENDING)), result[2])
        assertEquals(null, result[5])
    }
}
