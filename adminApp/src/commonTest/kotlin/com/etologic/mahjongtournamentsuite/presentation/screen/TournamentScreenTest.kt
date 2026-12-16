package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TournamentScreenTest {

    @Test
    fun manualScoresTakePriorityOverCompletedFlag() {
        val table = tournamentTable(
            roundId = 2,
            tableId = 2,
            isCompleted = true,
            hasProgress = true,
            hasValidManualTotals = true,
        )

        assertEquals(CompletionStatus.Manual, tableCompletionStatus(table))
    }

    @Test
    fun nextTableToOpenPrefersTablesThatNeedData() {
        val needsData = setOf(1, 4)
        assertEquals(4, nextTableToOpen(listOf(1, 2, 3, 4), currentId = 2) { it in needsData })
        assertEquals(1, nextTableToOpen(listOf(1, 2, 3, 4), currentId = 4) { it in needsData })
    }

    @Test
    fun nextTableToOpenFollowsOrderWhenEveryTableHasData() {
        assertEquals(3, nextTableToOpen(listOf(1, 2, 3), currentId = 2) { false })
        assertNull(nextTableToOpen(listOf(1, 2, 3), currentId = 3) { false })
    }

    @Test
    fun firstTableToOpenUsesFirstTableNeedingAttention() {
        val tables = listOf(
            tournamentTable(roundId = 2, tableId = 1, isCompleted = true, hasProgress = true),
            tournamentTable(roundId = 1, tableId = 2, isCompleted = true, hasProgress = true),
            tournamentTable(roundId = 1, tableId = 1, isCompleted = false, hasProgress = true),
        )

        val selected = firstTournamentTableToOpen(tables)

        assertEquals(1, selected?.roundId)
        assertEquals(1, selected?.tableId)
    }

    @Test
    fun firstTableToOpenFallsBackToFirstTableWhenAllAreComplete() {
        val tables = listOf(
            tournamentTable(roundId = 2, tableId = 1, isCompleted = false, hasProgress = true, hasValidManualTotals = true),
            tournamentTable(roundId = 1, tableId = 2, isCompleted = true, hasProgress = true),
        )

        val selected = firstTournamentTableToOpen(tables)

        assertEquals(1, selected?.roundId)
        assertEquals(2, selected?.tableId)
    }

    @Test
    fun firstTableToOpenSkipsManualTablesWithSingleTick() {
        val tables = listOf(
            tournamentTable(roundId = 1, tableId = 1, isCompleted = false, hasProgress = true, hasValidManualTotals = true),
            tournamentTable(roundId = 1, tableId = 2, isCompleted = false, hasProgress = true),
        )

        val selected = firstTournamentTableToOpen(tables)

        assertEquals(2, selected?.tableId)
    }

    @Test
    fun tableStatusFollowsServerStatus() {
        assertEquals(CompletionStatus.Empty, tableCompletionStatus(statusTable("empty")))
        assertEquals(CompletionStatus.InProgress, tableCompletionStatus(statusTable("incomplete")))
        assertEquals(CompletionStatus.Manual, tableCompletionStatus(statusTable("partial")))
        assertEquals(CompletionStatus.Completed, tableCompletionStatus(statusTable("completed")))
    }

    @Test
    fun roundWithSomeTablesWithDataIsIncomplete() {
        val tables = listOf(statusTable("partial"), statusTable("incomplete"), statusTable("empty"), statusTable("empty"))

        assertEquals(CompletionStatus.InProgress, roundCompletionStatus(tables))
    }

    @Test
    fun roundIsCompleteOnlyWhenEveryTableIsFinished() {
        assertEquals(CompletionStatus.Completed, roundCompletionStatus(listOf(statusTable("completed"), statusTable("completed"))))
        assertEquals(CompletionStatus.Manual, roundCompletionStatus(listOf(statusTable("completed"), statusTable("partial"))))
        assertEquals(CompletionStatus.Empty, roundCompletionStatus(listOf(statusTable("empty"), statusTable("empty"))))
    }

    @Test
    fun aRoundWithEveryTableClosedButSomeWithoutResultsShowsTheOrangeCheck() {
        val closedEmpty = statusTable("empty", closed = true)
        assertEquals(CompletionStatus.ClosedIncomplete, roundCompletionStatus(listOf(closedEmpty, statusTable("completed", closed = true))))
        assertEquals(CompletionStatus.ClosedIncomplete, roundCompletionStatus(listOf(closedEmpty, statusTable("incomplete", closed = true))))
        // One table still open: the round is still in progress.
        assertEquals(CompletionStatus.InProgress, roundCompletionStatus(listOf(closedEmpty, statusTable("incomplete"))))
        // Complete results keep the green check, closed or not.
        assertEquals(CompletionStatus.Completed, roundCompletionStatus(listOf(statusTable("completed", closed = true), statusTable("completed"))))
    }

    @Test
    fun everyStatusIconExplainsItselfForATableAndForARound() {
        val shown = CompletionStatus.entries - CompletionStatus.Empty
        assertEquals(shown.size, shown.map { it.description }.toSet().size)
        assertEquals(shown.size, shown.map { it.roundDescription }.toSet().size)
        shown.forEach { assertTrue(it.description != it.label && it.roundDescription != it.description, "$it") }
    }

    @Test
    fun aClosedTableWithoutResultsShowsTheOrangeCheck() {
        assertEquals(CompletionStatus.ClosedIncomplete, CompletionStatus.Empty.shownFor(closed = true))
        assertEquals(CompletionStatus.ClosedIncomplete, CompletionStatus.InProgress.shownFor(closed = true))
        assertEquals(CompletionStatus.Completed, CompletionStatus.Completed.shownFor(closed = true))
        assertEquals(CompletionStatus.Manual, CompletionStatus.Manual.shownFor(closed = true))
        assertEquals(CompletionStatus.Empty, CompletionStatus.Empty.shownFor(closed = false))
    }

    private fun statusTable(status: String, closed: Boolean = false) = tournamentTable(roundId = 1, tableId = 1, isCompleted = closed, hasProgress = false).copy(completionStatus = status)

    private fun tournamentTable(
        roundId: Int,
        tableId: Int,
        isCompleted: Boolean,
        hasProgress: Boolean,
        hasValidManualTotals: Boolean = false,
    ) = TournamentTable(
        roundId = roundId,
        tableId = tableId,
        playerIds = listOf(1, 2, 3, 4),
        isCompleted = isCompleted,
        useTotalsOnly = false,
        hasProgress = hasProgress,
        hasValidManualTotals = hasValidManualTotals,
        // The server sets the status from the flags in this order.
        completionStatus = when {
            hasValidManualTotals -> "partial"
            isCompleted -> "completed"
            hasProgress -> "incomplete"
            else -> "empty"
        },
    )
}
