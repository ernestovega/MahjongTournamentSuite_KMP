package com.etologic.mahjongtournamentsuite.presentation.components

import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.StatisticsGroupFilter
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StatisticsFiltersTest {
    private fun tournament(id: String, country: String, start: String?) = Tournament(id = id, name = id, isTeams = false, numPlayers = 4, numRounds = 1, hostCountry = country, eventStartDate = start)

    @Test
    fun theViewFollowsTheFilters() {
        assertEquals(StatisticsView.GROUP, StatisticsFilters().view)
        assertEquals(StatisticsView.PERSON, StatisticsFilters(emaId = "1", tournamentId = "t").view)
        assertEquals(StatisticsView.TOURNAMENT, StatisticsFilters(tournamentId = "t").view)
        assertEquals(StatisticsView.SLOT, StatisticsFilters(tournamentId = "t", slotId = 3).view)
        assertEquals(StatisticsView.TABLE, StatisticsFilters(tournamentId = "t", roundId = 1, tableId = 2).view)
        // A country of the players turns one tournament into a group.
        assertEquals(StatisticsView.GROUP, StatisticsFilters(tournamentId = "t", playerCountry = "ESP").view)
    }

    @Test
    fun theFiltersGoToATextAndBack() {
        val filters = StatisticsFilters(
            emaId = "04000001",
            rivalEmaId = "04000002",
            tournamentId = "t-1",
            tournamentCountry = "ES",
            playerCountry = "",
            period = DatePeriod.Dates("2025-03-01", "2026-02-28"),
            roundId = 2,
            tableId = 3,
        )
        assertEquals(filters, StatisticsFilters.decode(filters.encode()))
        assertEquals(StatisticsFilters(), StatisticsFilters.decode(""))
        assertNull(StatisticsFilters.decode(null))
        // The years of before 16-dic-2026 read as a period.
        assertEquals(StatisticsFilters(period = DatePeriod.Dates("2025-01-01", "2026-12-31")), StatisticsFilters.decode("from=2025&to=2026"))
        assertEquals(StatisticsFilters(period = DatePeriod.Year(2025)), StatisticsFilters.decode("from=2025&to=2025"))
        assertEquals(StatisticsFilters(period = DatePeriod.Month(2026, 3)), StatisticsFilters.decode(StatisticsFilters(period = DatePeriod.Month(2026, 3)).encode()))
        // A period without ends is no filter.
        assertEquals("", StatisticsFilters(period = DatePeriod.Dates(null, null)).encode())
        // A rival without a player means nothing.
        assertEquals(StatisticsFilters(), StatisticsFilters.decode("rival=04000002"))
    }

    @Test
    fun theRivalStaysWithTheSamePersonOnly() {
        val filters = StatisticsFilters(emaId = "1", rivalEmaId = "2")
        assertEquals(filters, filters.withPerson("1"))
        assertEquals(StatisticsFilters(emaId = "3"), filters.withPerson("3"))
        assertEquals(StatisticsFilters(emaId = "2"), filters.withPerson("2"))
    }

    @Test
    fun aPersonKeepsTheFiltersOfTheTournamentsAndDropsTheCountryOfThePlayers() {
        val filters = StatisticsFilters(tournamentCountry = "ES", playerCountry = "ESP", slotId = 2, tournamentId = "t").withPerson("9")
        assertEquals(StatisticsFilters(emaId = "9", tournamentId = "t", tournamentCountry = "ES"), filters)
    }

    @Test
    fun theTournamentsPassByCountryAndYear() {
        val filters = StatisticsFilters(tournamentCountry = "ES", period = DatePeriod.Year(2025))
        assertTrue(filters.keeps(tournament("a", "es", "2025-05-01")))
        assertFalse(filters.keeps(tournament("b", "SE", "2025-05-01")))
        assertFalse(filters.keeps(tournament("c", "ES", "2026-01-01")))
        assertFalse(filters.keeps(tournament("d", "ES", null)))
        assertEquals(
            StatisticsGroupFilter(tournamentIds = setOf("t"), tournamentCountry = "ES", playerCountry = "", period = DatePeriod.Month(2025, 5)),
            StatisticsFilters(tournamentId = "t", tournamentCountry = "ES", playerCountry = "", period = DatePeriod.Month(2025, 5)).groupFilter(),
        )
        // A month and exact dates keep by the first day of the tournament.
        assertTrue(StatisticsFilters(period = DatePeriod.Month(2025, 5)).keeps(tournament("e", "ES", "2025-05-31")))
        assertFalse(StatisticsFilters(period = DatePeriod.Month(2025, 5)).keeps(tournament("f", "ES", "2025-06-01")))
        assertTrue(StatisticsFilters(period = DatePeriod.Dates("2025-05-10", null)).keeps(tournament("g", "ES", "2025-05-10")))
        assertFalse(StatisticsFilters(period = DatePeriod.Dates(null, "2025-05-09")).keeps(tournament("h", "ES", "2025-05-10")))
        // Without ends the period does not reach the server.
        assertEquals(StatisticsGroupFilter(), StatisticsFilters(period = DatePeriod.Dates(null, null)).groupFilter())
    }
}
