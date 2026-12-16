package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TournamentFilterTest {
    private fun tournament(id: String, name: String = id, teams: Boolean = false, country: String = "ES", start: String? = null) = Tournament(id = id, name = name, isTeams = teams, numPlayers = 16, numRounds = 4, hostCountry = country, eventStartDate = start)

    @Test
    fun encodeAndDecodeKeepEveryFilter() {
        val filter = TournamentFilter(
            query = "open madrid",
            status = TournamentStatus.UPCOMING,
            country = "IT",
            period = DatePeriod.Month(2026, 5),
        )
        assertEquals(filter, TournamentFilter.decode(filter.encode()))
        assertEquals(TournamentFilter(), TournamentFilter.decode(TournamentFilter().encode()))
        assertEquals(TournamentFilter(), TournamentFilter.decode("garbage"))
        assertEquals(TournamentFilter(), TournamentFilter.decode(null))
        // A filter saved before the My tournaments tab had a fifth part, its chip: it is left out.
        // A bare year, as the filter kept it before the months and the dates (16-dic-2026), reads as that year.
        assertEquals(TournamentFilter(query = "open", period = DatePeriod.Year(2026)), TournamentFilter.decode("open|||2026|true"))
        assertEquals(TournamentFilter(period = DatePeriod.Dates("2026-01-10", null)), TournamentFilter.decode(TournamentFilter(period = DatePeriod.Dates("2026-01-10", null)).encode()))
    }

    @Test
    fun filtersCombine() {
        val open = tournament("a", name = "Madrid Open", country = "es", start = "2026-05-01")
        val teams = tournament("b", name = "Copa Equipos", teams = true, country = "IT", start = "2025-03-01")
        val filter = TournamentFilter(query = "madrid", status = TournamentStatus.FINISHED, country = "ES", period = DatePeriod.Year(2026))
        assertTrue(filter.accepts(open, TournamentStatus.FINISHED))
        assertFalse(filter.accepts(teams, TournamentStatus.FINISHED))
        assertFalse(TournamentFilter(status = TournamentStatus.IN_PROGRESS).accepts(open, TournamentStatus.FINISHED))
        assertFalse(filter.accepts(open, TournamentStatus.UPCOMING))
        // A month and exact dates, by the first day of the tournament.
        assertTrue(TournamentFilter(period = DatePeriod.Month(2026, 5)).accepts(open, null))
        assertFalse(TournamentFilter(period = DatePeriod.Month(2026, 4)).accepts(open, null))
        assertTrue(TournamentFilter(period = DatePeriod.Dates("2025-03-01", "2026-04-30")).accepts(teams, null))
        assertFalse(TournamentFilter(period = DatePeriod.Dates("2025-03-01", "2026-04-30")).accepts(open, null))
    }

    /** The one search box of the list (2026-12-09): every word must be in the name, the short name, the city or the venue. */
    @Test
    fun theSearchFindsEveryWordInTheNameTheCityOrTheVenueInAnyOrder() {
        val open = tournament("a", name = "Riichi Open").copy(hostCity = "Madrid", venue = TournamentVenue(name = "Hotel Puerta"))
        assertTrue(TournamentFilter(query = "madrid open").accepts(open, null))
        assertTrue(TournamentFilter(query = "  PUERTA   riichi ").accepts(open, null))
        assertFalse(TournamentFilter(query = "madrid barcelona").accepts(open, null))
        // A bar in the search does not break the saved state.
        val withBar = TournamentFilter(query = "a|b")
        assertEquals(TournamentFilter(query = "a b"), TournamentFilter.decode(withBar.encode()))
    }

    @Test
    fun listShowsOwnLiveFirstThenEveryOtherByDateFromTheLatest() {
        val status = mapOf(
            "mine-live" to TournamentStatus.IN_PROGRESS,
            "other-live" to TournamentStatus.IN_PROGRESS,
            "soon" to TournamentStatus.UPCOMING,
            "later" to TournamentStatus.UPCOMING,
            "old" to TournamentStatus.FINISHED,
            "recent" to TournamentStatus.FINISHED,
            "mine-old" to TournamentStatus.FINISHED,
            "mine-soon" to TournamentStatus.UPCOMING,
        )
        val list = listOf(
            tournament("old", start = "2024-01-01"),
            tournament("later", start = "2027-06-01"),
            tournament("recent", start = "2026-01-01"),
            tournament("nodate"),
            tournament("other-live", start = "2026-11-15"),
            tournament("soon", start = "2026-12-01"),
            tournament("mine-old", start = "2025-05-01"),
            tournament("mine-soon", start = "2026-11-28"),
            tournament("mine-live", start = "2026-11-10"),
        )
        val mine = setOf("mine-live", "mine-old", "mine-soon")
        assertEquals(
            listOf("mine-live", "later", "soon", "mine-soon", "other-live", "recent", "mine-old", "old", "nodate"),
            list.sortedForList(mine) { status[it.id] }.map { it.id },
        )
        // Without an own tournament in play, the whole list goes by date.
        assertEquals(
            listOf("later", "soon", "mine-soon", "other-live", "mine-live", "recent", "mine-old", "old", "nodate"),
            list.sortedForList(emptySet()) { status[it.id] }.map { it.id },
        )
    }
}
