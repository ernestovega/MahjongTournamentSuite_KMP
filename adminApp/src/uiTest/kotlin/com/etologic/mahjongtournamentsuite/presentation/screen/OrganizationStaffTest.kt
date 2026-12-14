package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import kotlin.test.Test
import kotlin.test.assertEquals

/** Who and what the page of an organization lists. */
class OrganizationStaffTest {
    private fun user(
        uid: String,
        alias: String,
        role: GlobalUserRole,
        orgs: Set<String> = emptySet(),
        assignments: List<TournamentAssignment> = emptyList(),
        emailHidden: Boolean = false,
    ) = ManagedUser(uid, "$uid@test", alias, role, false, assignments, roles = setOf(role), adminOrganizations = orgs, emailHidden = emailHidden)

    @Test
    fun adminsAndEditorsAreSortedByNameAndAnAdminIsNotAlsoAnEditor() {
        val open = TournamentAssignment("t1", "Open", listOf("club"))
        val staff = organizationStaff(
            "club",
            listOf(
                user("b", "beatriz", GlobalUserRole.CLUB_ADMIN, setOf("club"), listOf(open)),
                user("a", "Alberto", GlobalUserRole.CLUB_ADMIN, setOf("club")),
                user("h", "", GlobalUserRole.EDITOR, assignments = listOf(open), emailHidden = true),
                user("z", "Zoe", GlobalUserRole.EDITOR, assignments = listOf(open, TournamentAssignment("t2", "Other", listOf("other")))),
                user("s", "Super", GlobalUserRole.SUPER_ADMIN, assignments = listOf(open)),
                user("o", "Outsider", GlobalUserRole.EDITOR, assignments = listOf(TournamentAssignment("t2", "Other", listOf("other")))),
            ),
        )
        assertEquals(listOf("a", "b"), staff.admins.map { it.uid })
        // The account without a name to show goes last.
        assertEquals(listOf("z", "h"), staff.editors.map { it.user.uid })
        assertEquals(listOf("Open"), staff.editors.first().tournaments.map { it.tournamentName })
    }

    @Test
    fun tournamentsGoNewestFirstAndTheOnesWithoutDateLast() {
        val list = organizationTournaments(
            "club",
            listOf(
                Tournament("old", "Old", false, 16, 4, organizerIds = listOf("club"), eventStartDate = "2025-01-01"),
                Tournament("none", "No date", false, 16, 4, organizerIds = listOf("other", "club")),
                Tournament("new", "New", false, 16, 4, organizerIds = listOf("club"), eventStartDate = "2026-06-01"),
                Tournament("x", "Not ours", false, 16, 4, organizerIds = listOf("other")),
            ),
        )
        assertEquals(listOf("new", "old", "none"), list.map { it.id })
    }
}
