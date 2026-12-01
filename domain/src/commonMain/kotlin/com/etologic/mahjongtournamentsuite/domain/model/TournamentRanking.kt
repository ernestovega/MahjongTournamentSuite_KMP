package com.etologic.mahjongtournamentsuite.domain.model

data class RankingTable(
    val table: TableState,
    val hands: List<TableHand>,
) {
    /** The table has something to rank: a hand that is done, a score typed by hand, or the table is completed. */
    val hasResult: Boolean
        get() = table.isCompleted || hands.any { it.isDone } || table.seatScores.any { (it.trim().toIntOrNull() ?: 0) != 0 }
}

/**
 * Some table has a result. Before that, for example before the first round starts, every ranking has every player
 * with 0 points, so the screens show that the ranking comes later instead.
 */
val List<RankingTable>.haveResults: Boolean get() = any { it.hasResult }

data class TournamentRankings(
    val players: List<PlayerRanking>,
    val teams: List<TeamRanking>,
    val chickenHands: List<ChickenHandRanking>,
    val bestHands: List<BestHandRanking>,
    /** The highest scores of a player in one table. See [BestTableScoreRanking]. */
    val bestTableScores: List<BestTableScoreRanking> = emptyList(),
    /** The hands that gave their winner the most points. See [BestHandScoreRanking]. */
    val bestHandScores: List<BestHandScoreRanking> = emptyList(),
) {
    /**
     * Some player has points or score. Before the first hand every player has 0 of both, and a ranking would only list
     * the players in seat order, so the screens say that the ranking comes later instead.
     */
    val hasResults: Boolean get() = players.any { it.points != 0.0 || it.score != 0 }
}

data class PlayerRanking(
    val position: Int,
    val playerId: Int,
    val teamId: Int,
    val points: Double,
    val score: Int,
    /** Set when a substitute played for this player. The ranking has the result that counts for the player. */
    val substitution: PlayerSubstitution? = null,
    /** Set when the player left during the tournament: struck through, with 0 in the rounds not played. */
    val withdrawal: PlayerWithdrawal? = null,
) {
    /** The rankings show the player struck through: disqualified, excluded, or left during the tournament. */
    val struckThrough: Boolean get() = withdrawal != null || substitution?.struckThrough == true
}

data class TeamRanking(
    val position: Int,
    val teamId: Int,
    val points: Double,
    val score: Int,
    /** Every player of the team left during the tournament: the team is struck through. */
    val withdrawn: Boolean = false,
)

data class ChickenHandRanking(
    val position: Int,
    val playerId: Int,
    val chickenHands: Int,
    val points: Double,
    val score: Int,
)

/** A best hand value: only the value of the hand ([handScore]), whoever paid it. */
data class BestHandRanking(
    val position: Int,
    val playerId: Int,
    val handScore: Int,
    val points: Double,
    val score: Int,
)

/**
 * The score of a player in one table (the sum of the hands and penalties of that session), for the prize to the highest
 * score in a table. A player can be in it several times, once per table.
 */
data class BestTableScoreRanking(
    val position: Int,
    val playerId: Int,
    val roundId: Int,
    val tableId: Int,
    val tableScore: Int,
    val points: Double,
    val score: Int,
)

/**
 * A best hand score: the points that the winner of a hand got from the other players ([handScore]), so a self-drawn hand
 * beats the same hand won on a discard (Ernesto, 2026-12-01). [handValue] is the value of the hand.
 */
data class BestHandScoreRanking(
    val position: Int,
    val playerId: Int,
    val roundId: Int,
    val tableId: Int,
    val handId: Int,
    val handValue: Int,
    val handScore: Int,
    val selfDraw: Boolean,
    val points: Double,
    val score: Int,
)
