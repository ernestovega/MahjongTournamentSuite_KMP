package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.SubstitutionReason
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PlayersListModelTest {
    private fun slot(id: Int, team: Int = 1, ema: String? = "ema$id", account: Boolean = false, email: Boolean = true, sub: Boolean = false) = TournamentPlayer(
        id = id,
        name = "",
        team = team,
        assignedEmaId = ema,
        hasAccount = account,
        hasEmail = email,
        substitution = if (sub) PlayerSubstitution(SubstitutionReason.LATE, fromRound = 2) else null,
    )

    private val ready = slot(1, team = 1, account = true)
    private val noAccount = slot(2, team = 2)
    private val noEmail = slot(3, team = 1, email = false, sub = true)
    private val empty = slot(4, team = 2, ema = null)

    private val facts = listOf(
        PlayerFacts(ready, "ES", paid = true),
        PlayerFacts(noAccount, "FR", paid = false),
        PlayerFacts(noEmail, "", paid = null),
        PlayerFacts(empty, ""),
    )

    @Test
    fun theStateOfTheAccountGoesFromTheSlot() {
        assertEquals(SlotAccountState.READY, ready.accountState())
        assertEquals(SlotAccountState.NO_ACCOUNT, noAccount.accountState())
        assertEquals(SlotAccountState.NO_EMAIL, noEmail.accountState())
        assertEquals(SlotAccountState.NOT_ASSIGNED, empty.accountState())
    }

    @Test
    fun anEmptyFilterKeepsEverySlot() {
        val filters = PlayersFilters()
        assertTrue(filters.isEmpty)
        assertEquals(0, filters.activeCount)
        assertEquals(facts, facts.filter(filters::matches))
    }

    @Test
    fun eachSectionKeepsItsMarkedValuesAndTheSectionsAddUp() {
        assertEquals(listOf(noAccount, noEmail), facts.filter(PlayersFilters(accounts = setOf(SlotAccountState.NO_ACCOUNT, SlotAccountState.NO_EMAIL))::matches).map { it.slot })
        assertEquals(listOf(noAccount), facts.filter(PlayersFilters(paid = setOf(false))::matches).map { it.slot })
        assertEquals(listOf(noEmail), facts.filter(PlayersFilters(withSubstitute = true)::matches).map { it.slot })
        assertEquals(listOf(ready, noEmail), facts.filter(PlayersFilters(teams = setOf(1))::matches).map { it.slot })
        assertEquals(listOf(noEmail, empty), facts.filter(PlayersFilters(countries = setOf(""))::matches).map { it.slot })
        val both = PlayersFilters(teams = setOf(1), countries = setOf("ES"), paid = setOf(true), accounts = setOf(SlotAccountState.READY))
        assertEquals(4, both.activeCount)
        assertFalse(both.isEmpty)
        assertEquals(listOf(ready), facts.filter(both::matches).map { it.slot })
        assertEquals(5, both.copy(withSubstitute = true).activeCount)
    }

    @Test
    fun theValuesThatNoSlotHasAnyMoreAreDropped() {
        val filters = PlayersFilters(teams = setOf(1, 9), countries = setOf("ES", "XX"))
        assertEquals(PlayersFilters(teams = setOf(1), countries = setOf("ES")), filters.keepOnly(setOf(1, 2), setOf("ES", "FR")))
    }

    @Test
    fun theListWithoutGroupsIsOneGroupOrNone() {
        assertEquals(listOf("all"), groupPlayers(facts, PlayersGrouping.NONE).map { it.key })
        assertEquals(emptyList(), groupPlayers(emptyList(), PlayersGrouping.NONE))
    }

    @Test
    fun teamsGoByTheirNumberAndKeepTheOrderOfTheirSlots() {
        val groups = groupPlayers(facts.reversed(), PlayersGrouping.TEAM)
        assertEquals(listOf(1, 2), groups.map { it.teamId })
        assertEquals(listOf(listOf(3, 1), listOf(4, 2)), groups.map { group -> group.players.map { it.slot.id } })
    }

    @Test
    fun countriesGoByTheirNameAndTheGuestsGoLast() {
        val names = mapOf("ES" to "Spain", "FR" to "France")
        val groups = groupPlayers(facts, PlayersGrouping.COUNTRY) { names[it] ?: it }
        assertEquals(listOf("FR", "ES", ""), groups.map { it.country })
        assertEquals(listOf("country-FR", "country-ES", "country-"), groups.map { it.key })
    }

    @Test
    fun tablesGoByTheirNumberWithTheirPlayersBySeatAndThoseWithoutATableLast() {
        val seats = mapOf(1 to SlotSeat(2, 3), 2 to SlotSeat(1, 0), 3 to SlotSeat(2, 1))
        val groups = groupPlayers(facts, PlayersGrouping.TABLE, seats)
        assertEquals(listOf("table-1", "table-2", "table-0"), groups.map { it.key })
        assertEquals(listOf(1, 2, 0), groups.map { it.tableId })
        assertEquals(listOf(listOf(2), listOf(3, 1), listOf(4)), groups.map { group -> group.players.map { it.slot.id } })
    }

    private fun table(round: Int, id: Int, done: Boolean = false, progress: Boolean = false, players: List<Int> = emptyList()) = TournamentTable(
        roundId = round,
        tableId = id,
        playerIds = players,
        isCompleted = done,
        useTotalsOnly = false,
        hasProgress = progress,
    )

    @Test
    fun theGroupsByTableStartOnTheRoundInPlayElseTheFirstOpenElseTheLast() {
        assertEquals(2, defaultTablesRound(listOf(table(1, 1, done = true), table(2, 1, progress = true), table(3, 1))))
        assertEquals(2, defaultTablesRound(listOf(table(1, 1, done = true), table(2, 1), table(3, 1))))
        assertEquals(3, defaultTablesRound(listOf(table(1, 1, done = true), table(3, 1, done = true))))
        assertEquals(null, defaultTablesRound(emptyList()))
    }

    @Test
    fun theSeatsOfARoundComeFromTheOrderOfTheTable() {
        val tables = listOf(table(1, 4, players = listOf(7, 8, 9, 10)), table(2, 1, players = listOf(10, 9, 8, 7)))
        assertEquals(mapOf(7 to SlotSeat(4, 0), 8 to SlotSeat(4, 1), 9 to SlotSeat(4, 2), 10 to SlotSeat(4, 3)), seatsOfRound(tables, 1))
        assertEquals(emptyMap(), seatsOfRound(tables, null))
    }

    @Test
    fun theCountsCoverEveryValue() {
        val counts = countPlayers(facts)
        assertEquals(mapOf(SlotAccountState.READY to 1, SlotAccountState.NO_ACCOUNT to 1, SlotAccountState.NO_EMAIL to 1, SlotAccountState.NOT_ASSIGNED to 1), counts.accounts)
        assertEquals(mapOf(true to 1, false to 1), counts.paid)
        assertEquals(1, counts.withSubstitute)
        assertEquals(mapOf(1 to 2, 2 to 2), counts.teams)
        assertEquals(mapOf("ES" to 1, "FR" to 1, "" to 2), counts.countries)
    }

    @Test
    fun theSendInvitesThoseWithoutAccountRemindsTheOthersAndAsksForTheMissingEmails() {
        val plan = planSend(listOf(ready, noAccount, noEmail, empty))
        assertEquals(listOf(noAccount), plan.invitations)
        assertEquals(listOf(ready), plan.reminders)
        assertEquals(listOf(noEmail), plan.needEmail)
        assertEquals(listOf(empty), plan.skipped)
        assertEquals(listOf(2, 1), plan.playerIds)
        assertEquals(3, plan.total)
        assertEquals(2, plan.invitationCount)
        assertEquals(listOf(noAccount), plan.onlyInvitations().invitations)
        assertEquals(listOf(noEmail), plan.onlyInvitations().needEmail)
        assertEquals(emptyList(), plan.onlyInvitations().reminders)
        assertEquals(1, plan.onlyReminders().total)
    }

    @Test
    fun aMarkedValueIsAddedOrTakenOut() {
        assertEquals(setOf(1, 2), setOf(1).toggle(2, true))
        assertEquals(setOf(1), setOf(1, 2).toggle(2, false))
    }

    @Test
    fun aCountryShowsByItsNameOrItsCode() {
        val countries = listOf(Country("ES", "Spain"))
        assertEquals("Spain", countryNameOf("es", countries))
        assertEquals("XX", countryNameOf("XX", countries))
        assertEquals("—", countryNameOf("", countries))
    }
}
