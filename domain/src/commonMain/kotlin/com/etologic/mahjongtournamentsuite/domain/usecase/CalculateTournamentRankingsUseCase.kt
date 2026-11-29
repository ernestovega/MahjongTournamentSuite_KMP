package com.etologic.mahjongtournamentsuite.domain.usecase

import com.etologic.mahjongtournamentsuite.domain.model.BestHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.ChickenHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings

class CalculateTournamentRankingsUseCase {
    /** The rankings at the end of each of [rounds]: only the tables of that round and of the rounds before it count. */
    fun afterEachRound(
        players: List<TournamentPlayer>,
        tables: List<RankingTable>,
        includeTeams: Boolean,
        rounds: List<Int>,
    ): Map<Int, TournamentRankings> = rounds.associateWith { roundId ->
        invoke(players, tables.filter { it.table.roundId <= roundId }, includeTeams)
    }

    operator fun invoke(
        players: List<TournamentPlayer>,
        tables: List<RankingTable>,
        includeTeams: Boolean,
    ): TournamentRankings {
        val totals = players.associate { it.id to MutableTotal() }.toMutableMap()
        val substitutions = players.mapNotNull { player -> player.substitution?.let { player.id to it } }.toMap()

        tables.forEach { rankingTable ->
            val table = rankingTable.table
            // The points of a table come only from its scores.
            val points = table.seatPoints
            val scores = table.seatScores
            // The result of a slot does not count in a round that a substitute played, or when the player is disqualified.
            val seatIds = listOf(table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId)
            seatIds.forEachIndexed { seat, id ->
                val substitution = id.toIntOrNull()?.let(substitutions::get)
                if (substitution?.ignoresRound(table.roundId) != true) add(totals, id, points[seat], scores[seat])
            }
        }

        val playerRankings = players
            .map { player ->
                val total = totals.getValue(player.id)
                PlayerRanking(
                    position = 0,
                    playerId = player.id,
                    teamId = player.team,
                    points = total.points,
                    score = total.score,
                    substitution = player.substitution,
                )
            }
            .sortedWith(compareByDescending<PlayerRanking> { it.points }.thenByDescending { it.score })
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        val byPlayerId = playerRankings.associateBy { it.playerId }
        val teamRankings = if (includeTeams) {
            players.groupBy { it.team }
                .map { (teamId, teamPlayers) ->
                    val teamTotals = teamPlayers.mapNotNull { byPlayerId[it.id] }
                    TeamRanking(
                        position = 0,
                        teamId = teamId,
                        points = teamTotals.sumOf { it.points },
                        score = teamTotals.sumOf { it.score },
                    )
                }
                .sortedWith(compareByDescending<TeamRanking> { it.points }.thenByDescending { it.score })
                .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }
        } else {
            emptyList()
        }

        // A hand won by a substitute does not count for the person that the substitute replaced.
        val playedHands = tables.flatMap { rankingTable ->
            rankingTable.hands.filterNot { hand ->
                val winner = hand.playerWinnerId.toIntOrNull()
                winner != null && substitutions[winner]?.substitutePlays(rankingTable.table.roundId) == true
            }
        }

        // Chicken hands: the most, then the most hand points in them, then table points, then score (Ernesto, 2026-11-29).
        val chickenRankings = playedHands
            .filter { it.isDone && it.isChickenHand }
            .mapNotNull { hand -> hand.playerWinnerId.toIntOrNull()?.let { it to (hand.handScore.toIntOrNull() ?: 0) } }
            .groupBy({ it.first }, { it.second })
            .mapNotNull { (playerId, handPoints) ->
                byPlayerId[playerId]?.let { player ->
                    ChickenHandRanking(
                        position = 0,
                        playerId = playerId,
                        chickenHands = handPoints.size,
                        points = player.points,
                        score = player.score,
                        chickenHandPoints = handPoints.sum(),
                    )
                }
            }
            .sortedWith(
                compareByDescending<ChickenHandRanking> { it.chickenHands }
                    .thenByDescending { it.chickenHandPoints }
                    .thenByDescending { it.points }
                    .thenByDescending { it.score },
            )
            // The ten best, like the best hands (Ernesto, 2026-11-29).
            .take(MAX_CHICKEN_HANDS)
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        // Best hands: the highest, then a self-draw before a discard, then table points, then score (Ernesto, 2026-11-29).
        val bestHands = playedHands
            .filter { it.isDone }
            .mapNotNull { hand ->
                val playerId = hand.playerWinnerId.toIntOrNull() ?: return@mapNotNull null
                val handScore = hand.handScore.toIntOrNull() ?: return@mapNotNull null
                val player = byPlayerId[playerId] ?: return@mapNotNull null
                BestHandRanking(
                    position = 0,
                    playerId = playerId,
                    handScore = handScore,
                    points = player.points,
                    score = player.score,
                    selfDrawn = hand.playerLooserId.trim().let { it.isEmpty() || it == "-" },
                )
            }
            .sortedWith(
                compareByDescending<BestHandRanking> { it.handScore }
                    .thenByDescending { it.selfDrawn }
                    .thenByDescending { it.points }
                    .thenByDescending { it.score },
            )
            .take(MAX_BEST_HANDS)
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        return TournamentRankings(
            players = playerRankings,
            teams = teamRankings,
            chickenHands = chickenRankings,
            bestHands = bestHands,
        )
    }

    private fun add(
        totals: MutableMap<Int, MutableTotal>,
        playerId: String,
        points: String,
        score: String,
    ) {
        val total = totals[playerId.toIntOrNull()] ?: return
        total.points += points.replace(',', '.').toDoubleOrNull() ?: 0.0
        total.score += score.toIntOrNull() ?: 0
    }

    private data class MutableTotal(
        var points: Double = 0.0,
        var score: Int = 0,
    )

    private companion object {
        const val MAX_BEST_HANDS = 10
        const val MAX_CHICKEN_HANDS = 10
    }
}
