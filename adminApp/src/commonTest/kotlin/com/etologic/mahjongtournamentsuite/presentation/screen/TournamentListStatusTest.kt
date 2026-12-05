package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The status, the search, the filter and the order of the tournament list of the admin app (UX review, 5-dic-2026). */
class TournamentListStatusTest {
    private val today = LocalDate(2026, 12, 5)

    private fun tournament(id: String, start: String? = null, end: String? = null, completed: Boolean = false, registration: Boolean = false, city: String = "") = Tournament(
        id = id, name = "Open $id", isTeams = false, numPlayers = 16, numRounds = 4,
        eventStartDate = start, eventEndDate = end, isCompleted = completed, hostCity = city,
        drawPending = registration, registration = if (registration) RegistrationSettings() else null,
    )

    @Test
    fun theStatusComesFromTheMarkTheRegistrationsAndTheDates() {
        assertEquals(TournamentListStatus.FINISHED, tournament("a", start = "2027-01-01", completed = true).listStatus(today))
        assertEquals(TournamentListStatus.REGISTRATION, tournament("b", start = "2026-12-05", registration = true).listStatus(today))
        assertEquals(TournamentListStatus.UPCOMING, tournament("c", start = "2026-12-20").listStatus(today))
        assertEquals(TournamentListStatus.IN_PROGRESS, tournament("d", start = "2026-12-04", end = "2026-12-06").listStatus(today))
        // A one-day tournament ends on its start.
        assertEquals(TournamentListStatus.IN_PROGRESS, tournament("e", start = "2026-12-05").listStatus(today))
        assertEquals(TournamentListStatus.FINISHED, tournament("f", start = "2026-11-01", end = "2026-11-02").listStatus(today))
        assertNull(tournament("g").listStatus(today))
        assertNull(tournament("h", start = "not a date").listStatus(today))
    }

    @Test
    fun theListPutsInPlayFirstThenTheSoonestThenTheLatestFinished() {
        val list = listOf(
            tournament("old", start = "2025-05-01"),
            tournament("nodate"),
            tournament("later", start = "2027-03-01"),
            tournament("live", start = "2026-12-05"),
            tournament("soon", start = "2026-12-12", registration = true),
            tournament("recent", start = "2026-11-20"),
        )
        assertEquals(listOf("live", "soon", "later", "recent", "old", "nodate"), list.forAdminList("", emptySet(), today).map { it.id })
    }

    @Test
    fun theSearchFindsEveryWordInTheNameTheShortNameOrTheCity() {
        val list = listOf(tournament("a", city = "Madrid"), tournament("b", city = "Berlin"))
        assertEquals(listOf("a"), list.forAdminList("  open MADRID ", emptySet(), today).map { it.id })
        assertEquals(emptyList(), list.forAdminList("open paris", emptySet(), today).map { it.id })
    }

    @Test
    fun theFilterKeepsOnlyTheChosenStatuses() {
        val list = listOf(tournament("live", start = "2026-12-05"), tournament("soon", start = "2026-12-20"), tournament("done", completed = true))
        assertEquals(listOf("soon", "done"), list.forAdminList("", setOf(TournamentListStatus.UPCOMING, TournamentListStatus.FINISHED), today).map { it.id })
    }
}
