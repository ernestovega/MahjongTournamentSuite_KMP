package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.TableState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The own list of tables opens on the round in play (UX review, 5-dic-2026). */
class TablesCurrentRoundTest {
    private fun table(roundId: Int, tableId: Int, completed: Boolean) = PlayerTable(
        TableState(
            roundId = roundId, tableId = tableId, playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1", playerSouthId = "2", playerWestId = "3", playerNorthId = "4",
            playerEastScore = "", playerSouthScore = "", playerWestScore = "", playerNorthScore = "",
            isCompleted = completed, useTotalsOnly = false,
        ),
        emptyList(),
    )

    private val rounds = linkedMapOf(
        1 to listOf(table(1, 3, completed = true)),
        2 to listOf(table(2, 1, completed = true), table(2, 5, completed = true)),
        3 to listOf(table(3, 2, completed = false)),
        4 to listOf(table(4, 4, completed = false)),
    )

    @Test
    fun theCurrentRoundIsTheFirstWithATableNotComplete() {
        assertEquals(3, currentRoundOf(rounds))
        assertNull(currentRoundOf(rounds.mapValues { (round, tables) -> tables.map { table(round, it.tableId, completed = true) } }))
        assertNull(currentRoundOf(emptyMap()))
    }

    @Test
    fun theIndexOfARoundCountsTheTitleAndTheTablesBeforeIt() {
        assertEquals(0, itemIndexOfRound(rounds, 1))
        // Round 1: its title and one table. Round 2: its title and two tables.
        assertEquals(2, itemIndexOfRound(rounds, 2))
        assertEquals(5, itemIndexOfRound(rounds, 3))
        assertEquals(-1, itemIndexOfRound(rounds, 9))
    }
}
