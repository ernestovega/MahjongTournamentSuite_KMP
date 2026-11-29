package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StartBlockedByTest {

    private fun table(roundId: Int, tableId: Int, completed: Boolean) = TournamentTable(roundId = roundId, tableId = tableId, playerIds = listOf(1, 2, 3, 4), isCompleted = completed, useTotalsOnly = false, hasProgress = true)

    @Test
    fun noRoundInPlayNeverBlocks() = assertNull(startBlockedBy(roundId = 2, isStarted = false, runningRound = null, allTables = emptyList()))

    @Test
    fun theRoundInPlayItselfIsNotBlocked() = assertNull(startBlockedBy(roundId = 2, isStarted = false, runningRound = 2, allTables = emptyList()))

    @Test
    fun aStartedRoundIsNotBlocked() = assertNull(startBlockedBy(roundId = 1, isStarted = true, runningRound = 2, allTables = emptyList()))

    @Test
    fun theNextRoundWaitsWhileTheRoundInPlayHasOpenTables() {
        val tables = listOf(table(1, 1, completed = true), table(1, 2, completed = false))
        assertEquals(1, startBlockedBy(roundId = 2, isStarted = false, runningRound = 1, allTables = tables))
    }

    @Test
    fun theNextRoundCanStartWhenEveryTableOfTheRoundInPlayIsCompleted() {
        val tables = listOf(table(1, 1, completed = true), table(1, 2, completed = true), table(2, 1, completed = false))
        assertNull(startBlockedBy(roundId = 2, isStarted = false, runningRound = 1, allTables = tables))
    }

    @Test
    fun theNextRoundIsNotBlockedBeforeTheTablesLoad() = assertNull(startBlockedBy(roundId = 2, isStarted = false, runningRound = 1, allTables = null))

    @Test
    fun theNextRoundWaitsWhenTheRoundInPlayHasNoTables() = assertEquals(1, startBlockedBy(roundId = 2, isStarted = false, runningRound = 1, allTables = emptyList()))

    @Test
    fun otherRoundsWaitWhileOneIsInPlay() {
        val tables = listOf(table(2, 1, completed = true))
        assertEquals(2, startBlockedBy(roundId = 4, isStarted = false, runningRound = 2, allTables = tables))
        assertEquals(2, startBlockedBy(roundId = 1, isStarted = false, runningRound = 2, allTables = tables))
    }
}
