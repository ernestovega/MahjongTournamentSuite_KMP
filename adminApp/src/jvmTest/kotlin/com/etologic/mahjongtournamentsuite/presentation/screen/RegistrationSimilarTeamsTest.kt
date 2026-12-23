package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationTeam
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class RegistrationSimilarTeamsTest {
    private fun person(emaId: String, teamId: String?) = AdminRegistration(emaId, emaId, "ES", RegistrationStatus.CONFIRMED, 1, teamId = teamId)

    private fun list(teams: List<RegistrationTeam>) = AdminRegistrations(
        settings = RegistrationSettings(),
        isTeams = true,
        drawPending = false,
        registrations = teams.flatMap { team -> team.members.map { person(it, team.id) } } + person("alone", null),
        teams = teams,
    )

    @Test
    fun peopleInAnIncompleteTeamWithANameLikeAnotherHaveAProblem() {
        val checked = list(
            listOf(
                RegistrationTeam("full", "Los Dragones", listOf("1", "2", "3", "4")),
                RegistrationTeam("short", "Dragones", listOf("5")),
                RegistrationTeam("other", "Blue Winds", listOf("6")),
            ),
        ).withSimilarTeams()

        assertEquals(listOf("5"), checked.registrations.filter { SIMILAR_TEAM_PROBLEM in it.problems }.map { it.emaId })
    }

    @Test
    fun teamsWithNamesNotAlikeStayAsTheyAre() {
        val original = list(listOf(RegistrationTeam("a", "Red Dragons", listOf("1")), RegistrationTeam("b", "Blue Winds", listOf("2"))))
        assertSame(original, original.withSimilarTeams())
    }
}
