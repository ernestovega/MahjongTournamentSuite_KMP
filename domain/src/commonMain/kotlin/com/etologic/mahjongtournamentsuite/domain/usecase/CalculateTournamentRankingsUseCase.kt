package com.etologic.mahjongtournamentsuite.domain.usecase

import com.etologic.mahjongtournamentsuite.domain.model.BestHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestHandScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestTableScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.ChickenHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.pointsTeamIn
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.domain.model.isSelfDraw
import com.etologic.mahjongtournamentsuite.domain.model.winnerPoints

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
        val playersById = players.associateBy { it.id }
        // The points of a round go to the team of the player in that round (a player who changed team during the
        // tournament may count for the team of before in the rounds played there).
        val teamTotals = HashMap<Int, MutableTotal>()

        tables.forEach { rankingTable ->
            val table = rankingTable.table
            // The points of a table come only from its scores.
            val points = table.seatPoints
            val scores = table.seatScores
            // The result of a slot does not count in a round that a substitute played, or when the player is disqualified.
            val seatIds = listOf(table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId)
            seatIds.forEachIndexed { seat, id ->
                val playerId = id.toIntOrNull()
                val substitution = playerId?.let(substitutions::get)
                val player = playerId?.let(playersById::get)
                // A player who left during the tournament keeps the rounds played, unless the head referee annulled them.
                val ignored = substitution?.ignoresRound(table.roundId) == true || player?.withdrawal?.ignoresRound(table.roundId) == true
                if (!ignored) {
                    add(totals, id, points[seat], scores[seat])
                    if (player != null) add(teamTotals.getOrPut(player.pointsTeamIn(table.roundId)) { MutableTotal() }, points[seat], scores[seat])
                }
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
                    withdrawal = player.withdrawal,
                )
            }
            .sortedWith(compareByDescending<PlayerRanking> { it.points }.thenByDescending { it.score })
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        val byPlayerId = playerRankings.associateBy { it.playerId }
        val teamRankings = if (includeTeams) {
            val teamIds = (players.map { it.team } + teamTotals.keys).toSet()
            teamIds.map { teamId ->
                val total = teamTotals[teamId] ?: MutableTotal()
                val members = players.filter { it.team == teamId }
                TeamRanking(
                    position = 0,
                    teamId = teamId,
                    points = total.points,
                    score = total.score,
                    withdrawn = members.all { it.withdrawal != null },
                )
            }
                .sortedWith(compareByDescending<TeamRanking> { it.points }.thenByDescending { it.score })
                .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }
        } else {
            emptyList()
        }

        // A hand won by a substitute does not count for the person that the substitute replaced.
        val playedTableHands = tables.flatMap { rankingTable ->
            rankingTable.hands
                .filterNot { hand ->
                    val winner = hand.playerWinnerId.toIntOrNull()
                    winner != null && substitutions[winner]?.substitutePlays(rankingTable.table.roundId) == true
                }
                .map { rankingTable.table to it }
        }
        val playedHands = playedTableHands.map { it.second }

        // Chicken hands: the most, then table points, then score. Every tie goes by table points, then score
        // (Ernesto, 2026-11-29).
        val chickenRankings = playedHands
            .filter { it.isDone && it.isChickenHand }
            .mapNotNull { it.playerWinnerId.toIntOrNull() }
            .groupingBy { it }
            .eachCount()
            .mapNotNull { (playerId, count) ->
                byPlayerId[playerId]?.let { player ->
                    ChickenHandRanking(
                        position = 0,
                        playerId = playerId,
                        chickenHands = count,
                        points = player.points,
                        score = player.score,
                    )
                }
            }
            .sortedWith(
                compareByDescending<ChickenHandRanking> { it.chickenHands }
                    .thenByDescending { it.points }
                    .thenByDescending { it.score },
            )
            // The ten best, like the best hands (Ernesto, 2026-11-29).
            .take(MAX_CHICKEN_HANDS)
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        // Best hands: the highest, then table points, then score (Ernesto, 2026-11-29).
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
                )
            }
            .sortedWith(
                compareByDescending<BestHandRanking> { it.handScore }
                    .thenByDescending { it.points }
                    .thenByDescending { it.score },
            )
            .take(MAX_BEST_HANDS)
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        // Best table scores: the highest score of a player in one table, then table points, then score, like the best
        // hands. Only a positive score is a prize, and a table that a substitute played does not count for the person
        // that the substitute replaced.
        val bestTableScores = tables
            .filter { it.hasResult }
            .flatMap { rankingTable ->
                val table = rankingTable.table
                val seatIds = listOf(table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId)
                val scores = table.seatScores
                seatIds.mapIndexedNotNull { seat, id ->
                    val playerId = id.toIntOrNull() ?: return@mapIndexedNotNull null
                    val tableScore = scores[seat].toIntOrNull()?.takeIf { it > 0 } ?: return@mapIndexedNotNull null
                    if (substitutions[playerId]?.substitutePlays(table.roundId) == true) return@mapIndexedNotNull null
                    val player = byPlayerId[playerId] ?: return@mapIndexedNotNull null
                    BestTableScoreRanking(
                        position = 0,
                        playerId = playerId,
                        roundId = table.roundId,
                        tableId = table.tableId,
                        tableScore = tableScore,
                        points = player.points,
                        score = player.score,
                    )
                }
            }
            .sortedWith(
                compareByDescending<BestTableScoreRanking> { it.tableScore }
                    .thenByDescending { it.points }
                    .thenByDescending { it.score },
            )
            .take(MAX_BEST_TABLE_SCORES)
            .mapIndexed { index, ranking -> ranking.copy(position = index + 1) }

        // Best hand scores: the points that the winner got from the others (a self-draw is paid by three), then table
        // points, then score (Ernesto, 2026-12-01).
        val bestHandScores = playedTableHands
            .filter { (_, hand) -> hand.isDone }
            .mapNotNull { (table, hand) ->
                val playerId = hand.playerWinnerId.toIntOrNull() ?: return@mapNotNull null
                val handValue = hand.handScore.toIntOrNull() ?: return@mapNotNull null
                val handScore = hand.winnerPoints ?: return@mapNotNull null
                val player = byPlayerId[playerId] ?: return@mapNotNull null
                BestHandScoreRanking(
                    position = 0,
                    playerId = playerId,
                    roundId = table.roundId,
                    tableId = table.tableId,
                    handId = hand.handId,
                    handValue = handValue,
                    handScore = handScore,
                    selfDraw = hand.isSelfDraw,
                    points = player.points,
                    score = player.score,
                )
            }
            .sortedWith(
                compareByDescending<BestHandScoreRanking> { it.handScore }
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
            bestTableScores = bestTableScores,
            bestHandScores = bestHandScores,
        )
    }

    private fun add(
        totals: MutableMap<Int, MutableTotal>,
        playerId: String,
        points: String,
        score: String,
    ) {
        val total = totals[playerId.toIntOrNull()] ?: return
        add(total, points, score)
    }

    private fun add(total: MutableTotal, points: String, score: String) {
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
        const val MAX_BEST_TABLE_SCORES = 10
    }
}
