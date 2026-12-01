package com.etologic.mahjongtournamentsuite.domain.model

data class TournamentPlayer(
    val id: Int,
    val name: String,
    val team: Int,
    val country: String = "",
    /** EMA number of the shared player assigned to this tournament slot, if any. */
    val assignedEmaId: String? = null,
    /** Player account linked to this slot. */
    val accountUid: String? = null,
    /** True when an account owns the EMA id of the slot. */
    val hasAccount: Boolean = false,
    /**
     * The email of the account, or the pending email of the import when the slot has no account.
     * The server sends it to admins only. Everyone else gets null.
     */
    val email: String? = null,
    /** True when the slot has an email, so an invitation can go out. Editors get it without the email. */
    val hasEmail: Boolean = false,
    /** Set when a substitute plays for this person from a round on. The substitute is never recorded. */
    val substitution: PlayerSubstitution? = null,
    /**
     * Set when the person left the tournament after it started (docs/player-count-change.md): the slot has no table
     * from [PlayerWithdrawal.fromRound] on, and stays in the rankings, struck through.
     */
    val withdrawal: PlayerWithdrawal? = null,
    /** With teams, the teams the person played for before moving to [team] during the tournament. */
    val formerTeams: List<FormerTeam> = emptyList(),
    /**
     * With [formerTeams], true when the head referee chose that every round counts for [team]; false when the points
     * of each round go to the team of that round ([pointsTeamIn]).
     */
    val teamPointsToCurrent: Boolean = false,
    /** The name of the assigned EMA player, as [Player.displayName] gives it. The server sends it to editors only. */
    val displayName: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

enum class SubstitutionReason {
    /** The player came late. The round starts when the substitute is at the table. */
    LATE,

    /** The player is ill. */
    ILLNESS,

    /** The player is disqualified. The player gets 0 table points for the whole tournament. */
    DISQUALIFIED,
}

/**
 * A substitute plays for the player from [fromRound]. By the EMA rules the player gets no result for those rounds.
 * A disqualified player gets no result in any round, and the result still counts for the EMA ranking.
 */
data class PlayerSubstitution(
    val reason: SubstitutionReason,
    val fromRound: Int,
    /** The player leaves after the session has started. The substitute then gets 0 table points in [fromRound]. */
    val duringSession: Boolean = false,
    /**
     * The head referee excluded the player. The EMA report and the statistics leave out the player.
     * The player stays in the ranking, struck through. This protects the player. Only for [SubstitutionReason.ILLNESS].
     */
    val excludedFromEma: Boolean = false,
) {
    /** True when the result of the player in [roundId] does not count for the player. */
    fun ignoresRound(roundId: Int): Boolean = reason == SubstitutionReason.DISQUALIFIED || roundId >= fromRound

    /** True when the substitute plays in [roundId]. The person has no personal statistics from that round. */
    fun substitutePlays(roundId: Int): Boolean = roundId >= fromRound

    /** True when rankings show the player struck through: a disqualified or an excluded player. */
    val struckThrough: Boolean get() = reason == SubstitutionReason.DISQUALIFIED || excludedFromEma

    /** True when the player has no personal statistics at all. Only an excluded player. */
    val excludedFromStatistics: Boolean get() = excludedFromEma
}

/**
 * The person left the tournament after it started, with the tables of the rounds left drawn again without the person
 * (docs/player-count-change.md, "During the tournament"). The person stays in the rankings, struck through, with 0 in
 * the rounds from [fromRound] on.
 */
data class PlayerWithdrawal(
    /** The first round that the person does not play. */
    val fromRound: Int,
    /** True when the rounds played still count; false when the head referee annulled them all (0 in every round). */
    val keepsResults: Boolean = true,
) {
    /** True when the result of the person in [roundId] does not count. */
    fun ignoresRound(roundId: Int): Boolean = !keepsResults || roundId >= fromRound
}

/** A team the person played for in the rounds up to [untilRound], before a change of team during the tournament. */
data class FormerTeam(val team: Int, val untilRound: Int)

/** The team of the person in [roundId]: a former team for the rounds it covers, else [TournamentPlayer.team]. */
fun TournamentPlayer.teamIn(roundId: Int): Int =
    formerTeams.sortedBy { it.untilRound }.firstOrNull { roundId <= it.untilRound }?.team ?: team

/** The team that gets the points of the person in [roundId]: the team of that round, or always the current one. */
fun TournamentPlayer.pointsTeamIn(roundId: Int): Int = if (teamPointsToCurrent) team else teamIn(roundId)

/** True when rankings show the person struck through: disqualified, excluded, or left during the tournament. */
val TournamentPlayer.struckThrough: Boolean
    get() = withdrawal != null || substitution?.struckThrough == true

/** True when the person still plays: not withdrawn. */
val TournamentPlayer.isActive: Boolean
    get() = withdrawal == null

val TournamentPlayer.isAssigned: Boolean
    get() = !assignedEmaId.isNullOrBlank()

/** A named group of the fixed schedule slots that share the same team id. */
data class TournamentTeam(
    val id: Int,
    val name: String,
    val playerIds: List<Int>,
)

/** A real player that is independent of every tournament. */
data class Player(
    /** Unique EMA number. This is the shared-player primary key. */
    val emaId: String,
    val firstName: String,
    val lastName: String,
    val country: String = "",
    /** The photo of the EMA player: the one of the EMA website, or the one an admin uploaded. */
    val photoUrl: String? = null,
    /**
     * The photo that everyone sees of the person in rankings, statistics and registrations: the own photo of its
     * account, or else [photoUrl]. Null when there is neither, or when the person chose not to show a photo publicly.
     */
    val publicPhotoUrl: String? = photoUrl,
    /** The person asked not to be shown publicly: everyone without an account sees "#<slot>" and no profile. */
    val hiddenFromPublic: Boolean = false,
    /** An admin deleted the player, but it has data in tournaments, so it stays deactivated. */
    val disabled: Boolean = false,
    val createdAt: String? = null,
    val updatedAt: String? = null,
)

val Player.displayName: String
    get() = listOf(firstName, lastName)
        .filter(String::isNotBlank)
        .joinToString(" ")
        .uppercase()

data class Country(
    val code: String,
    val name: String,
)

/** The place that Google Places found for a map link. A value is null when Places does not hold it. */
data class VenueLinkPlace(
    val name: String?,
    val address: String?,
    val city: String?,
    /** Two-letter country code. */
    val countryCode: String?,
    /** IANA time zone name of the place. */
    val timeZone: String? = null,
)

/** A map link as the full Google Maps link, with the place when Google Places found it. */
data class ResolvedVenueLink(
    val url: String,
    val place: VenueLinkPlace?,
)

data class TournamentRound(
    val roundId: Int,
)

data class TournamentTable(
    val roundId: Int,
    val tableId: Int,
    val playerIds: List<Int>,
    val isCompleted: Boolean,
    val useTotalsOnly: Boolean,
    val hasProgress: Boolean,
    val hasValidManualTotals: Boolean = false,
    /** Server status: `empty`, `incomplete`, `partial` or `completed`. */
    val completionStatus: String = "",
    /** Scores of the best done hands of the table, from highest to lowest. See [topHandScores]. */
    val bestHandScores: List<Int> = emptyList(),
    val chickenHandCount: Int = 0,
    val version: Long = 0,
)
