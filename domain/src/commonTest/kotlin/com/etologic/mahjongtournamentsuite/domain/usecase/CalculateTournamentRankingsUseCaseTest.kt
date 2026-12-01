package com.etologic.mahjongtournamentsuite.domain.usecase

import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.SubstitutionReason
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.haveResults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CalculateTournamentRankingsUseCaseTest {
    private val calculate = CalculateTournamentRankingsUseCase()

    @Test
    fun sortsPlayersTeamsAndSpecialHandsLikeTheWindowsApp() {
        val players = listOf(
            TournamentPlayer(id = 1, name = "Old name", team = 1),
            TournamentPlayer(id = 2, name = "Old name", team = 1),
            TournamentPlayer(id = 3, name = "Old name", team = 2),
            TournamentPlayer(id = 4, name = "Old name", team = 2),
        )
        val table = TableState(
            roundId = 1,
            tableId = 1,
            playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1",
            playerSouthId = "2",
            playerWestId = "3",
            playerNorthId = "4",
            playerEastScore = "12000",
            playerSouthScore = "18000",
            playerWestScore = "9000",
            playerNorthScore = "21000",
            isCompleted = true,
            useTotalsOnly = false,
        )
        val hands = listOf(
            hand(id = 1, winner = "2", score = "8000", chicken = true),
            hand(id = 2, winner = "1", score = "12000", chicken = false),
        )

        val result = calculate(players, listOf(RankingTable(table, hands)), includeTeams = true)

        assertEquals(listOf(4, 2, 1, 3), result.players.map { it.playerId })
        assertEquals(listOf(2, 1), result.teams.map { it.teamId })
        assertEquals(2, result.chickenHands.single().playerId)
        assertEquals(1, result.bestHands.first().playerId)
    }

    @Test
    fun chickenHandsKeepTheTenBestLikeTheBestHands() {
        // Twelve players on three tables, each with chicken hands: player p wins p of them, so the ten with most stay.
        val players = (1..12).map { TournamentPlayer(id = it, name = "Player $it", team = 1) }
        var handId = 0
        val tables = (0 until 3).map { t ->
            val ids = (1..4).map { t * 4 + it }
            val table = TableState(
                roundId = 1,
                tableId = t + 1,
                playerIds = ids,
                playerEastId = ids[0].toString(),
                playerSouthId = ids[1].toString(),
                playerWestId = ids[2].toString(),
                playerNorthId = ids[3].toString(),
                playerEastScore = "0",
                playerSouthScore = "0",
                playerWestScore = "0",
                playerNorthScore = "0",
                isCompleted = true,
                useTotalsOnly = false,
            )
            RankingTable(table, ids.flatMap { id -> List(id) { hand(id = ++handId, winner = id.toString(), score = "8", chicken = true) } })
        }

        val result = calculate(players, tables, includeTeams = false)

        assertEquals((12 downTo 3).toList(), result.chickenHands.map { it.playerId })
        assertEquals((1..10).toList(), result.chickenHands.map { it.position })
    }

    @Test
    fun specialRankingsBreakTiesByTablePointsThenScore() {
        val players = (1..4).map { TournamentPlayer(id = it, name = "Player $it", team = 1) }
        val table = TableState(
            roundId = 1,
            tableId = 1,
            playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1",
            playerSouthId = "2",
            playerWestId = "3",
            playerNorthId = "4",
            // Table points: player 4 first, then 3, 1 and 2.
            playerEastScore = "0",
            playerSouthScore = "-50",
            playerWestScore = "50",
            playerNorthScore = "100",
            isCompleted = true,
            useTotalsOnly = false,
        )
        val hands = listOf(
            // Two chicken hands each for players 1 and 4: the more table points of player 4 go first, not the hand
            // points of player 1.
            hand(id = 1, winner = "1", score = "12", chicken = true),
            hand(id = 2, winner = "1", score = "10", chicken = true),
            hand(id = 3, winner = "4", score = "8", chicken = true),
            hand(id = 4, winner = "4", score = "8", chicken = true),
            // Two hands of 40: the more table points of player 3 go first, not the self-draw of player 2.
            hand(id = 5, winner = "3", score = "40", chicken = false, loser = "1"),
            hand(id = 6, winner = "2", score = "40", chicken = false, loser = ""),
        )

        val result = calculate(players, listOf(RankingTable(table, hands)), includeTeams = false)

        assertEquals(listOf(4, 1), result.chickenHands.map { it.playerId })
        assertEquals(listOf(3, 2), result.bestHands.take(2).map { it.playerId })
    }

    @Test
    fun ignoresHandsThatAreNotDoneInSpecialRankings() {
        val players = listOf(
            TournamentPlayer(id = 1, name = "Player 1", team = 1),
            TournamentPlayer(id = 2, name = "Player 2", team = 1),
        )
        val table = TableState(
            roundId = 1,
            tableId = 1,
            playerIds = listOf(1, 2),
            playerEastId = "1",
            playerSouthId = "2",
            playerWestId = "",
            playerNorthId = "",
            playerEastScore = "100",
            playerSouthScore = "100",
            playerWestScore = "",
            playerNorthScore = "",
            isCompleted = false,
            useTotalsOnly = false,
        )
        val hands = listOf(
            hand(id = 1, winner = "1", score = "80", chicken = true, isDone = false),
            hand(id = 2, winner = "2", score = "90", chicken = false, isDone = false),
        )

        val result = calculate(players, listOf(RankingTable(table, hands)), includeTeams = false)

        assertEquals(emptyList(), result.chickenHands)
        assertEquals(emptyList(), result.bestHands)
    }

    private val fourPlayers = listOf(
        TournamentPlayer(id = 1, name = "P1", team = 1),
        TournamentPlayer(id = 2, name = "P2", team = 1),
        TournamentPlayer(id = 3, name = "P3", team = 2),
        TournamentPlayer(id = 4, name = "P4", team = 2),
    )

    private fun completedTable(round: Int, scores: List<String>, forcedZero: String = "") = RankingTable(
        TableState(
            roundId = round,
            tableId = 1,
            playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1",
            playerSouthId = "2",
            playerWestId = "3",
            playerNorthId = "4",
            playerEastScore = scores[0],
            playerSouthScore = scores[1],
            playerWestScore = scores[2],
            playerNorthScore = scores[3],
            isCompleted = true,
            useTotalsOnly = false,
            forcedZeroPlayerId = forcedZero,
        ),
        emptyList(),
    )

    @Test
    fun aSubstitutedSlotKeepsEarlierRoundsAndGetsNothingFromTheRoundsOfTheSubstitute() {
        val players = fourPlayers.map {
            if (it.id == 1) it.copy(substitution = PlayerSubstitution(SubstitutionReason.ILLNESS, fromRound = 2)) else it
        }
        val tables = listOf(
            completedTable(1, listOf("30000", "10000", "-10000", "-30000")),
            completedTable(2, listOf("30000", "10000", "-10000", "-30000")),
        )

        val result = calculate(players, tables, includeTeams = true)

        val first = result.players.first { it.playerId == 1 }
        assertEquals(4.0, first.points)
        assertEquals(30000, first.score)
        assertEquals(4.0, result.players.first { it.playerId == 2 }.points)
        assertEquals(20000, result.players.first { it.playerId == 2 }.score)
        assertEquals(PlayerSubstitution(SubstitutionReason.ILLNESS, 2), first.substitution)
        assertEquals(8.0, result.teams.first { it.teamId == 1 }.points)
    }

    @Test
    fun aDisqualifiedSlotHasNoResultInAnyRound() {
        val players = fourPlayers.map {
            if (it.id == 1) it.copy(substitution = PlayerSubstitution(SubstitutionReason.DISQUALIFIED, fromRound = 2)) else it
        }
        val tables = listOf(
            completedTable(1, listOf("30000", "10000", "-10000", "-30000")),
            completedTable(2, listOf("30000", "10000", "-10000", "-30000")),
        )

        val first = calculate(players, tables, includeTeams = false).players.first { it.playerId == 1 }

        assertEquals(0.0, first.points)
        assertEquals(0, first.score)
    }

    @Test
    fun handsWonByASubstituteDoNotCountForThePerson() {
        val players = fourPlayers.map {
            if (it.id == 1) it.copy(substitution = PlayerSubstitution(SubstitutionReason.LATE, fromRound = 2)) else it
        }
        val round1 = completedTable(1, listOf("30000", "10000", "-10000", "-30000"))
        val round2 = completedTable(2, listOf("30000", "10000", "-10000", "-30000"))
        val tables = listOf(
            round1.copy(hands = listOf(hand(1, winner = "1", score = "20", chicken = false))),
            round2.copy(hands = listOf(hand(1, winner = "1", score = "40", chicken = true))),
        )

        val result = calculate(players, tables, includeTeams = false)

        assertEquals(listOf(20), result.bestHands.map { it.handScore })
        assertEquals(emptyList(), result.chickenHands)
    }

    @Test
    fun aSubstituteWhoLeftDuringTheSessionGetsZeroAndTheOthersShareFourTwoOne() {
        val tables = listOf(completedTable(1, listOf("30000", "20000", "10000", "-60000"), forcedZero = "2"))

        val result = calculate(fourPlayers, tables, includeTeams = false)

        assertEquals(listOf(4.0, 0.0, 2.0, 1.0), listOf(1, 2, 3, 4).map { id -> result.players.first { it.playerId == id }.points })
    }

    @Test
    fun aTournamentHasResultsOnlyAfterAHandIsDoneOrAScoreIsKept() {
        val waiting = completedTable(1, listOf("", "", "", ""))
        val empty = RankingTable(waiting.table.copy(isCompleted = false), emptyList())

        assertFalse(listOf(empty).haveResults)
        assertFalse(listOf(RankingTable(empty.table, listOf(hand(1, "1", "8", chicken = false, isDone = false)))).haveResults)
        assertFalse(listOf(RankingTable(empty.table.copy(playerEastScore = "0", playerSouthScore = "0"), emptyList())).haveResults)
        assertTrue(listOf(empty, RankingTable(empty.table, listOf(hand(1, "1", "8", chicken = false)))).haveResults)
        assertTrue(listOf(RankingTable(empty.table.copy(playerEastScore = "24"), emptyList())).haveResults)
        assertTrue(listOf(waiting).haveResults)
    }

    @Test
    fun aRankingHasResultsOnlyWhenSomePlayerHasPointsOrScore() {
        assertFalse(calculate(fourPlayers, emptyList(), includeTeams = true).hasResults)
        assertTrue(calculate(fourPlayers, listOf(completedTable(1, listOf("30", "10", "-10", "-30"))), includeTeams = true).hasResults)
    }

    @Test
    fun specialRankingsSkipHandsOfUnknownSlotsAndScoresThatAreNotNumbers() {
        val table = completedTable(1, listOf("30", "10", "-10", "-30")).copy(
            hands = listOf(
                hand(1, winner = "9", score = "10", chicken = true),
                hand(2, winner = "9", score = "10", chicken = false),
                hand(3, winner = "1", score = "x", chicken = false),
                hand(4, winner = "2", score = "12", chicken = false),
            ),
        )

        val result = calculate(fourPlayers, listOf(table), includeTeams = false)

        assertEquals(emptyList(), result.chickenHands)
        assertEquals(listOf(2), result.bestHands.map { it.playerId })
    }

    @Test
    fun bestTableScoresListThePositiveScoresOfEachTableFromTheHighest() {
        val tables = listOf(
            completedTable(1, listOf("120", "30", "-50", "-100")),
            completedTable(2, listOf("-10", "150", "10", "-150")),
        )

        val result = calculate(fourPlayers, tables, includeTeams = false)

        assertEquals(listOf(150, 120, 30, 10), result.bestTableScores.map { it.tableScore })
        assertEquals(listOf(2, 1, 2, 3), result.bestTableScores.map { it.playerId })
        assertEquals(listOf(1, 2, 3, 4), result.bestTableScores.map { it.position })
        assertEquals(listOf(2, 1, 1, 2), result.bestTableScores.map { it.roundId })
        // Each row has the totals of its player, for the ties.
        val first = result.bestTableScores.first()
        assertEquals(result.players.first { it.playerId == 2 }.points, first.points)
        assertEquals(result.players.first { it.playerId == 2 }.score, first.score)
    }

    @Test
    fun bestTableScoresKeepTheTenBestAndBreakTiesByTablePoints() {
        val tables = (1..4).map { round -> completedTable(round, listOf("${round * 10 + 50}", "50", "40", "-200")) }

        val result = calculate(fourPlayers, tables, includeTeams = false)

        assertEquals(10, result.bestTableScores.size)
        assertEquals(listOf(90, 80, 70, 60), result.bestTableScores.take(4).map { it.tableScore })
        assertEquals(List(4) { 50 }, result.bestTableScores.drop(4).take(4).map { it.tableScore })
        assertTrue(result.bestTableScores.drop(4).take(4).all { it.playerId == 2 })
    }

    @Test
    fun bestTableScoresSkipTheRoundsOfASubstituteTablesWithoutResultsAndUnknownSlots() {
        val players = fourPlayers.map {
            if (it.id == 1) it.copy(substitution = PlayerSubstitution(SubstitutionReason.ILLNESS, fromRound = 2)) else it
        }
        val waiting = completedTable(3, listOf("", "", "", "")).let { it.copy(table = it.table.copy(isCompleted = false)) }
        val unknown = completedTable(4, listOf("500", "1", "-1", "-500")).let { it.copy(table = it.table.copy(playerEastId = "9")) }
        val tables = listOf(
            completedTable(1, listOf("40", "20", "-20", "-40")),
            completedTable(2, listOf("90", "10", "-50", "-50")),
            waiting,
            unknown,
        )

        val result = calculate(players, tables, includeTeams = false)

        assertEquals(listOf(40 to 1, 20 to 1, 10 to 2, 1 to 4), result.bestTableScores.map { it.tableScore to it.roundId })
        assertEquals(listOf(1, 2, 2, 2), result.bestTableScores.map { it.playerId })
    }

    private fun hand(
        id: Int,
        winner: String,
        score: String,
        chicken: Boolean,
        isDone: Boolean = true,
        loser: String = "",
    ) = TableHand(
        handId = id,
        playerWinnerId = winner,
        playerLooserId = loser,
        handScore = score,
        isChickenHand = chicken,
        isDone = isDone,
        playerEastPenalty = "",
        playerSouthPenalty = "",
        playerWestPenalty = "",
        playerNorthPenalty = "",
    )
}
