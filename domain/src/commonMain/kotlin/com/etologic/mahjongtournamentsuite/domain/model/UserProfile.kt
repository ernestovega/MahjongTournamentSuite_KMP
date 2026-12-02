package com.etologic.mahjongtournamentsuite.domain.model

data class UserProfile(
    val uid: String,
    val email: String,
    val alias: String = "",
    /** EMA number of the player this account represents. Only player accounts have one. */
    val emaId: String? = null,
    /** The own photo of the account. Without it, the photo of the EMA player of the account. Can be null. */
    val photoUrl: String? = null,
    /** True when [photoUrl] is the own photo of the account and not the photo of the EMA player. */
    val hasOwnPhoto: Boolean = false,
    /**
     * False when the person chose not to show a photo publicly: rankings, statistics and registrations show no photo of
     * it, neither the own one nor the one of the EMA player. [photoUrl] stays, so the profile still shows it.
     */
    val publicPhoto: Boolean = true,
    val roles: Set<GlobalUserRole> = emptySet(),
    /**
     * The food restrictions of the person (Ernesto, 2026-12-02). Empty for a new account. Each registration starts with
     * them, and what the person writes in a registration comes back here. Only the person sees them.
     */
    val foodRestrictions: String = "",
)

/** The roles of an account. An account may hold several, see the backend `models/globalRole.ts`. */
enum class GlobalUserRole {
    EDITOR,
    CLUB_ADMIN,
    SUPER_ADMIN,
    PLAYER,
}

data class TournamentAssignment(
    val tournamentId: String,
    val tournamentName: String,
    /** The organizers of the tournament. The organizations of an editor are the organizers of its tournaments. */
    val organizerIds: List<String> = emptyList(),
)

data class ManagedUser(
    val uid: String,
    val email: String,
    val alias: String,
    /** The highest capability of the account. */
    val role: GlobalUserRole,
    val disabled: Boolean,
    val tournamentAssignments: List<TournamentAssignment>,
    val roles: Set<GlobalUserRole> = setOf(role),
    val emaId: String? = null,
    /** The own photo of the account. Without it, the photo of the EMA player of the account. Can be null. */
    val photoUrl: String? = null,
    /** True when [photoUrl] is the own photo of the account and not the photo of the EMA player. */
    val hasOwnPhoto: Boolean = false,
    /** The organizations of a club admin, as organization ids. */
    val adminOrganizations: Set<String> = emptySet(),
    /** True when the signed-in account may change the role, the organizations or the tournaments of this account. */
    val canManage: Boolean = false,
    /** True when the account has organizations or tournaments that the signed-in account does not manage. */
    val hasGrantsOutside: Boolean = false,
    /** True when the email is hidden from the signed-in account: a player of tournaments that it does not manage. */
    val emailHidden: Boolean = false,
    /** The custom role that the account uses as an editor or as a club admin, by level. */
    val customRoleIds: Map<GlobalUserRole, String> = emptyMap(),
    /** The single permissions that the account has more or less than its role, by level. */
    val permissionChanges: Map<GlobalUserRole, PermissionChange> = emptyMap(),
    /** What the account may do as an editor and as a club admin, with its custom roles and its changes. */
    val rolePermissions: Map<GlobalUserRole, Set<Permission>> = emptyMap(),
    /**
     * True when the account was disabled because it lost its last tournament, not by a super admin. A new role with a
     * tournament enables it again, also when a club admin gives it.
     */
    val disabledWithoutRole: Boolean = false,
)
