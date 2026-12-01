package com.etologic.mahjongtournamentsuite.domain.usecase

import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.AbstractLongTimeSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit

/** The draw in blocks: what it refuses, the perfect pattern with and without teams, and a block that finds no way. */
class DrawRoundsInBlocksUseCaseTest {
    private val draw = DrawRoundsInBlocksUseCase()

    private fun pairs(tables: List<TournamentTable>) = tables.flatMap { table ->
        val ids = table.playerIds.sorted()
        ids.indices.flatMap { a -> (a + 1 until ids.size).map { b -> ids[a] to ids[b] } }
    }

    @Test
    fun aDrawWithoutPlayersRoundsOrWithRepeatedSlotsIsRefused() = runTest {
        assertNull(draw(playerIds = emptyList(), roundIds = listOf(1)))
        assertNull(draw(playerIds = (1..6).toList(), roundIds = listOf(1)))
        assertNull(draw(playerIds = listOf(1, 2, 3, 3), roundIds = listOf(1)))
        assertNull(draw(playerIds = (1..8).toList(), roundIds = emptyList()))
    }

    @Test
    fun aTeamTournamentOfOneTableHasNoRoundWithoutRepeats() = runTest {
        assertNull(draw(playerIds = (1..4).toList(), roundIds = listOf(1), teamOf = (1..4).associateWith { 1 }))
    }

    @Test
    fun sixteenPlayersPlayTheWholePatternAndThenStartAnotherBlock() = runTest {
        val result = assertNotNull(draw(playerIds = (1..16).toList(), roundIds = (1..6).toList(), seed = 1))

        assertEquals(5, result.perBlock)
        assertEquals(24, result.tables.size)
        // In the first block every pair meets once.
        val first = pairs(result.tables.filter { it.roundId <= 5 })
        assertEquals(first.size, first.toSet().size)
        assertEquals(0L, result.swaps)
    }

    @Test
    fun withTeamsOneRoundOfThePatternIsTheTeams() = runTest {
        val teamOf = (1..16).associateWith { (it - 1) / 4 + 1 }

        val result = assertNotNull(draw(playerIds = (1..16).toList(), roundIds = (1..4).toList(), teamOf = teamOf, seed = 2))

        assertTrue(result.tables.none { table -> table.playerIds.map { teamOf[it] }.toSet().size < 4 })
    }

    @Test
    fun teamsThatAreNotOfFourAreDrawnBySwaps() = runTest {
        // 8 teams of 2: the pattern does not fit, so the swaps draw the rounds.
        val teamOf = (1..16).associateWith { (it - 1) / 2 + 1 }

        val result = assertNotNull(draw(playerIds = (1..16).toList(), roundIds = listOf(1, 2), teamOf = teamOf, seed = 3))

        assertEquals(8, result.tables.size)
    }

    @Test
    fun aBlockThatFindsNoWayInItsTimeGivesNoDraw() = runTest {
        val noTime = DrawRoundsInBlocksUseCase(blockTry = Duration.ZERO)
        val played = listOf(TournamentTable(roundId = 1, tableId = 1, playerIds = listOf(1, 2, 3, 4), isCompleted = true, useTotalsOnly = false, hasProgress = true))

        assertNull(noTime(playerIds = (1..8).toList(), roundIds = listOf(2), history = played))
    }

    @Test
    fun fourTeamsOfUnevenSizesAreNotThePattern() = runTest {
        // 4 teams, as many as the pattern needs, but of 5, 3, 4 and 4 players: a team of 5 never fits 4 tables.
        val ends = listOf(0, 5, 8, 12, 16)
        val teamOf = (1..16).associateWith { id -> ends.indexOfFirst { id <= it } }
        val noTime = DrawRoundsInBlocksUseCase(blockTry = Duration.ZERO)

        assertNull(noTime(playerIds = (1..16).toList(), roundIds = listOf(1, 2), teamOf = teamOf, seed = 4))
    }

    @Test
    fun slotsWithoutATeamSitTogetherAsOneTeam() = runTest {
        // Slots 13 to 16 have no team: they are the fourth team of the pattern, and never sit together.
        val teamOf = (1..12).associateWith { (it - 1) / 4 + 1 }

        val result = assertNotNull(draw(playerIds = (1..16).toList(), roundIds = (1..4).toList(), teamOf = teamOf, seed = 5))

        assertEquals(0L, result.swaps)
        assertTrue(result.tables.none { table -> table.playerIds.count { it > 12 } > 1 })
    }

    /** A clock that moves one second each time it is read. */
    private class Ticks : AbstractLongTimeSource(DurationUnit.SECONDS) {
        private var now = 0L

        override fun read(): Long = now++
    }

    /** Two groups of 4 that already met twice: any table of 4 of these 8 repeats a pair a third time. */
    private val metTwice = (1..2).flatMap {
        listOf(listOf(1, 2, 3, 4), listOf(5, 6, 7, 8)).mapIndexed { index, ids ->
            TournamentTable(roundId = 1, tableId = index + 1, playerIds = ids, isCompleted = true, useTotalsOnly = false, hasProgress = true)
        }
    }

    @Test
    fun aStrictSearchKeepsItsLimitForItsTimeAndThenAllowsOneMoreMeeting() = runTest {
        val clocked = DrawRoundsInBlocksUseCase(blockTry = 50.milliseconds, timeSource = Ticks())

        val result = assertNotNull(clocked(playerIds = (1..8).toList(), roundIds = listOf(2), history = metTwice, seed = 6, strictSearch = 3.seconds))

        assertEquals(2, result.tables.size)
        assertTrue(result.extraMeetings >= 1)
    }

    @Test
    fun aStrictSearchThatFindsAWayAtOnceAllowsNoMoreMeetings() = runTest {
        val clocked = DrawRoundsInBlocksUseCase(blockTry = 5.seconds, timeSource = Ticks())
        val played = listOf(TournamentTable(roundId = 1, tableId = 1, playerIds = listOf(1, 2, 3, 4), isCompleted = true, useTotalsOnly = false, hasProgress = true))

        val result = assertNotNull(clocked(playerIds = (1..16).toList(), roundIds = listOf(2, 3), history = played, seed = 7, strictSearch = 100.seconds))

        assertEquals(0, result.extraMeetings)
        assertTrue(pairs(result.tables).none { it in pairs(played).toSet() })
    }
}
