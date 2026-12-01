package com.etologic.mahjongtournamentsuite.domain.usecase

import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/**
 * The draw of the rounds left when people leave during the tournament (docs/player-count-change.md, "During the
 * tournament"): only the rounds left, only the people who stay, and nobody meets a rival of the rounds played again.
 */
class DrawRoundsLeftTest {
    private val draw = DrawTournamentScheduleUseCase()

    /** Round 1 of 20 players by groups of 4: slots 1-4, 5-8… */
    private val round1 = (0 until 5).map { t ->
        TournamentTable(roundId = 1, tableId = t + 1, playerIds = (1..4).map { t * 4 + it }, isCompleted = true, useTotalsOnly = false, hasProgress = true)
    }

    private fun pairs(tables: List<TournamentTable>) = tables.flatMap { table ->
        val ids = table.playerIds.sorted()
        ids.indices.flatMap { a -> (a + 1 until ids.size).map { b -> ids[a] to ids[b] } }
    }

    @Test
    fun theRoundsLeftHaveOnlyThePeopleWhoStayAndNoRivalOfTheRoundsPlayed() = runTest {
        val left = setOf(1, 6, 11, 16)
        val stay = (1..20).filter { it !in left }.map { TournamentPlayer(id = it, name = "", team = 0) }

        val result = assertNotNull(draw.roundsLeft(stay, round1, fromRound = 2, numRounds = 4, isTeams = false, maxConcurrency = 1) {})

        assertEquals(12, result.tables.size)
        assertEquals(setOf(2, 3, 4), result.tables.map { it.roundId }.toSet())
        assertEquals(setOf(1, 2, 3, 4), result.tables.map { it.tableId }.toSet())
        assertEquals(stay.map { it.id }, result.players.map { it.id })
        for (round in 2..4) {
            val seated = result.tables.filter { it.roundId == round }.flatMap { it.playerIds }
            assertEquals(stay.map { it.id }.toSet(), seated.toSet())
            assertEquals(16, seated.size)
        }
        val played = pairs(round1).toSet()
        val drawn = pairs(result.tables)
        assertTrue(drawn.none { it in played })
        assertEquals(drawn.size, drawn.toSet().size)
        assertEquals(0, result.extraMeetings)
    }

    @Test
    fun withTeamsNoTwoPeopleOfOneTeamOfNowShareATable() = runTest {
        // Teams are the columns of round 1, so round 1 never seats two of one team. Slots 1, 5, 9 of team 1 and 2 of team 2
        // leave, and 13 moves from team 1 to team 2.
        val teamOf = (1..20).associateWith { (it - 1) % 4 + 1 + if (it > 16) 4 else 0 }
        val left = setOf(1, 5, 9, 2)
        val stay = (1..20).filter { it !in left }.map { TournamentPlayer(id = it, name = "", team = if (it == 13) 2 else teamOf.getValue(it)) }
        val teams = stay.associate { it.id to it.team }

        val result = assertNotNull(draw.roundsLeft(stay, round1, fromRound = 2, numRounds = 3, isTeams = true, maxConcurrency = 1) {})

        assertTrue(result.tables.none { table -> table.playerIds.map { teams.getValue(it) }.toSet().size < 4 })
        assertTrue(pairs(result.tables).none { it in pairs(round1).toSet() })
    }

    @Test
    fun aDrawThatDoesNotFitIsRefused() = runTest {
        val stay = (1..16).map { TournamentPlayer(id = it, name = "", team = 0) }
        assertNull(draw.roundsLeft(stay, round1, fromRound = 5, numRounds = 4, isTeams = false, maxConcurrency = 1) {})
        assertNull(draw.roundsLeft(stay, round1, fromRound = 0, numRounds = 4, isTeams = false, maxConcurrency = 1) {})
        assertNull(draw.roundsLeft(stay.drop(1), round1, fromRound = 2, numRounds = 4, isTeams = false, maxConcurrency = 1) {})
        assertNull(draw.roundsLeft(stay.dropLast(1) + stay.first(), round1, fromRound = 2, numRounds = 4, isTeams = false, maxConcurrency = 1) {})
    }

    @Test
    fun whenNoDrawFitsTheLimitItAllowsOneMoreMeetingAfterItsSearchAndSaysSo() = runTest {
        // Two groups of 4 that met twice: round 2 cannot avoid a third meeting.
        val metTwice = (1..2).flatMap {
            listOf(listOf(1, 2, 3, 4), listOf(5, 6, 7, 8)).mapIndexed { index, ids ->
                TournamentTable(roundId = 1, tableId = index + 1, playerIds = ids, isCompleted = true, useTotalsOnly = false, hasProgress = true)
            }
        }
        val quick = DrawTournamentScheduleUseCase(
            blocks = DrawRoundsInBlocksUseCase(blockTry = 50.milliseconds),
            roundsLeftStrictSearch = 200.milliseconds,
        )
        val stay = (1..8).map { TournamentPlayer(id = it, name = "", team = 0) }

        val result = assertNotNull(quick.roundsLeft(stay, metTwice, fromRound = 2, numRounds = 2, isTeams = false, maxConcurrency = 1) {})

        assertEquals(2, result.tables.size)
        assertTrue(result.extraMeetings >= 1)
    }

    @Test
    fun aSearchThatRunsOutOfItsWholeTimeGivesNoDraw() = runTest {
        val metTwice = (1..2).flatMap {
            listOf(listOf(1, 2, 3, 4), listOf(5, 6, 7, 8)).mapIndexed { index, ids ->
                TournamentTable(roundId = 1, tableId = index + 1, playerIds = ids, isCompleted = true, useTotalsOnly = false, hasProgress = true)
            }
        }
        val noTime = DrawTournamentScheduleUseCase(
            blocks = DrawRoundsInBlocksUseCase(blockTry = 50.milliseconds),
            roundsLeftStrictSearch = 10_000.milliseconds,
            roundsLeftLimit = 300.milliseconds,
        )
        val stay = (1..8).map { TournamentPlayer(id = it, name = "", team = 0) }

        assertNull(noTime.roundsLeft(stay, metTwice, fromRound = 2, numRounds = 2, isTeams = false, maxConcurrency = 1) {})
    }
}
