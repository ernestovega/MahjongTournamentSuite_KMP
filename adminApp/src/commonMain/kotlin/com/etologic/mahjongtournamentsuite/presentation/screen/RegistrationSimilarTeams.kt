package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.REGISTRATION_TEAM_SIZE
import com.etologic.mahjongtournamentsuite.presentation.util.TeamNames

/** The problem of a person in an incomplete team whose name looks like that of another team. */
internal const val SIMILAR_TEAM_PROBLEM = "SIMILAR_TEAM"

/**
 * Teams have no captain (2026-12-23): each person writes its team, and two members may write it in other ways
 * («Los Dragones» and «Dragones», a typo). The server joins the same name but for capitals, accents, spaces and signs;
 * the rest shows here as a problem of the people in an incomplete team with a name like another, for the organization
 * to put them together.
 */
internal fun AdminRegistrations.withSimilarTeams(): AdminRegistrations {
    val similar = teams.filter { team ->
        team.members.size < REGISTRATION_TEAM_SIZE &&
            teams.any { other -> other.id != team.id && TeamNames.areSimilarTeamNames(team.name, other.name) }
    }.map { it.id }.toSet()
    if (similar.isEmpty()) return this
    return copy(registrations = registrations.map { if (it.teamId in similar) it.copy(problems = it.problems + SIMILAR_TEAM_PROBLEM) else it })
}
