package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.isAssigned

/** How the list of the tournament players is split in groups, under a header each. */
enum class PlayersGrouping { TEAM, COUNTRY, TABLE, NONE }

/** What a slot needs before its player can sign in. */
enum class SlotAccountState { READY, NO_ACCOUNT, NO_EMAIL, NOT_ASSIGNED }

fun TournamentPlayer.accountState(): SlotAccountState = when {
    !isAssigned -> SlotAccountState.NOT_ASSIGNED
    hasAccount -> SlotAccountState.READY
    !hasEmail -> SlotAccountState.NO_EMAIL
    else -> SlotAccountState.NO_ACCOUNT
}

/** What the list knows of one slot to filter and group it: its country code (upper case, empty for none) and its payment. */
data class PlayerFacts(
    val slot: TournamentPlayer,
    val country: String,
    /** Null when the person has no registration: a tournament without registrations, or a person added by hand. */
    val paid: Boolean? = null,
)

/**
 * The filters of the panel. Each section keeps the slots that match one of its marked values; an empty section keeps all.
 * The sections add up: a slot must match all of them.
 */
data class PlayersFilters(
    val accounts: Set<SlotAccountState> = emptySet(),
    val paid: Set<Boolean> = emptySet(),
    val withSubstitute: Boolean = false,
    val teams: Set<Int> = emptySet(),
    val countries: Set<String> = emptySet(),
) {
    /** How many values are marked, for the FILTERS button of a phone. */
    val activeCount: Int get() = accounts.size + paid.size + (if (withSubstitute) 1 else 0) + teams.size + countries.size

    val isEmpty: Boolean get() = activeCount == 0

    fun matches(facts: PlayerFacts): Boolean {
        val slot = facts.slot
        return (accounts.isEmpty() || slot.accountState() in accounts) &&
            (paid.isEmpty() || facts.paid in paid) &&
            (!withSubstitute || slot.substitution != null) &&
            (teams.isEmpty() || slot.team in teams) &&
            (countries.isEmpty() || facts.country in countries)
    }

    /** Drops the values that no slot has any more, such as a country whose only player left. */
    fun keepOnly(teamIds: Set<Int>, countryCodes: Set<String>): PlayersFilters = copy(
        teams = teams.intersect(teamIds),
        countries = countries.intersect(countryCodes),
    )
}

/** One header of the list and its slots. [teamId] or [country] says what the header is; both null for the list without groups. */
data class PlayersGroup(
    val key: String,
    val teamId: Int? = null,
    val country: String? = null,
    /** The table of the round chosen for the groups by table; 0 for the players without a table in that round. */
    val tableId: Int? = null,
    val players: List<PlayerFacts>,
)

/** Where a slot sits in one round: its table and its seat (0 East, 1 South, 2 West, 3 North). */
data class SlotSeat(val tableId: Int, val seat: Int)

/**
 * Splits [players] (already filtered) in groups. Teams go by their id; countries by the name that [countryName] gives,
 * with the players without a country at the end; tables by their number in one round, from [seats], each table in the
 * order of its seats and the players without a table at the end. Inside a team or a country the slots keep their order.
 */
fun groupPlayers(
    players: List<PlayerFacts>,
    grouping: PlayersGrouping,
    seats: Map<Int, SlotSeat> = emptyMap(),
    countryName: (String) -> String = { it },
): List<PlayersGroup> = when (grouping) {
    PlayersGrouping.NONE -> if (players.isEmpty()) emptyList() else listOf(PlayersGroup(key = "all", players = players))
    PlayersGrouping.TEAM -> players.groupBy { it.slot.team }
        .toList()
        .sortedBy { it.first }
        .map { (team, rows) -> PlayersGroup(key = "team-$team", teamId = team, players = rows) }
    PlayersGrouping.COUNTRY -> players.groupBy { it.country }
        .toList()
        .sortedWith(compareBy<Pair<String, List<PlayerFacts>>> { it.first.isEmpty() }.thenBy { countryName(it.first).lowercase() })
        .map { (country, rows) -> PlayersGroup(key = "country-$country", country = country, players = rows) }
    PlayersGrouping.TABLE -> players.groupBy { seats[it.slot.id]?.tableId ?: 0 }
        .toList()
        .sortedWith(compareBy<Pair<Int, List<PlayerFacts>>> { it.first == 0 }.thenBy { it.first })
        .map { (table, rows) ->
            PlayersGroup(key = "table-$table", tableId = table, players = rows.sortedBy { seats[it.slot.id]?.seat ?: 0 })
        }
}

/** The round that the groups by table show first: the one in play, else the first with an open table, else the last. */
fun defaultTablesRound(tables: List<TournamentTable>): Int? = tables.filter { it.hasProgress && !it.isCompleted }.maxOfOrNull { it.roundId }
    ?: tables.filter { !it.isCompleted }.minOfOrNull { it.roundId }
    ?: tables.maxOfOrNull { it.roundId }

/** Where each slot sits in [round]: its table and its seat, the order of the players of the table. */
fun seatsOfRound(tables: List<TournamentTable>, round: Int?): Map<Int, SlotSeat> = tables
    .filter { it.roundId == round }
    .flatMap { table -> table.playerIds.mapIndexed { seat, id -> id to SlotSeat(table.tableId, seat) } }
    .toMap()

/** How many slots have each value, over the whole tournament, for the numbers of the panel. */
data class PlayersCounts(
    val accounts: Map<SlotAccountState, Int>,
    val paid: Map<Boolean, Int>,
    val withSubstitute: Int,
    val teams: Map<Int, Int>,
    val countries: Map<String, Int>,
)

fun countPlayers(players: List<PlayerFacts>): PlayersCounts = PlayersCounts(
    accounts = players.groupingBy { it.slot.accountState() }.eachCount(),
    paid = players.mapNotNull { it.paid }.groupingBy { it }.eachCount(),
    withSubstitute = players.count { it.slot.substitution != null },
    teams = players.groupingBy { it.slot.team }.eachCount(),
    countries = players.groupingBy { it.country }.eachCount(),
)

/**
 * The slots of a selection that can get an email: an invitation for those without an account, a reminder for those
 * with one. Those without account nor email get an invitation once the admin types their email. A slot without player
 * gets nothing.
 */
data class SendPlan(
    val invitations: List<TournamentPlayer>,
    val reminders: List<TournamentPlayer>,
    val needEmail: List<TournamentPlayer>,
    val skipped: List<TournamentPlayer>,
) {
    /** The slots that go out without asking anything more. */
    val playerIds: List<Int> get() = (invitations + reminders).map { it.id }
    val total: Int get() = invitations.size + reminders.size + needEmail.size
    val invitationCount: Int get() = invitations.size + needEmail.size
    fun onlyInvitations(): SendPlan = copy(reminders = emptyList())
    fun onlyReminders(): SendPlan = copy(invitations = emptyList(), needEmail = emptyList())
}

fun planSend(selected: List<TournamentPlayer>): SendPlan = SendPlan(
    invitations = selected.filter { it.accountState() == SlotAccountState.NO_ACCOUNT },
    reminders = selected.filter { it.accountState() == SlotAccountState.READY },
    needEmail = selected.filter { it.accountState() == SlotAccountState.NO_EMAIL },
    skipped = selected.filter { it.accountState() == SlotAccountState.NOT_ASSIGNED },
)
