package com.etologic.mahjongtournamentsuite.presentation.presenter

import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.ResolvedVenueLink
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.trackAction

/** The clubs and federations that organize the tournaments. Only super admins create and delete them. */
class OrganizationsPresenter(
    private val adminRepository: AdminRepository,
    private val telemetry: Telemetry = NoTelemetry,
    /** Reads the place of a club from a Google Maps link, like the venue of a tournament. */
    private val tournamentRepository: TournamentRepository? = null,
) {
    suspend fun resolvePlaceLink(url: String): AppResult<ResolvedVenueLink> = tournamentRepository?.resolveVenueLink(url) ?: AppResult.Failure(AppError.Unexpected("No place reader"))

    suspend fun loadAdminStatus(): AppResult<AdminStatus> = adminRepository.whoAmI(RefreshMode.IF_CHANGED)

    suspend fun loadOrganizations(): AppResult<List<Organization>> = adminRepository.listOrganizations()

    /** The accounts that the signed-in account sees, for the club admins and the editors of an organization. */
    suspend fun loadUsers(force: Boolean = false): AppResult<List<ManagedUser>> = adminRepository.listUsers(if (force) RefreshMode.FORCE else RefreshMode.IF_CHANGED)

    /** The tournaments that the signed-in account sees, for the tournaments of an organization. */
    suspend fun loadTournaments(force: Boolean = false): AppResult<List<Tournament>> = tournamentRepository?.listTournaments(if (force) RefreshMode.FORCE else RefreshMode.IF_CHANGED)
        ?: AppResult.Success(emptyList())

    suspend fun createOrganization(draft: OrganizationDraft): AppResult<Organization> = adminRepository.createOrganization(draft)
        .trackAction(telemetry, TelemetryAction.ORGANIZATION_CREATED)

    suspend fun updateOrganization(id: String, draft: OrganizationDraft): AppResult<Organization> = adminRepository.updateOrganization(id, draft)
        .trackAction(telemetry, TelemetryAction.ORGANIZATION_UPDATED)

    suspend fun deleteOrganization(id: String): AppResult<Unit> = adminRepository.deleteOrganization(id)
        .trackAction(telemetry, TelemetryAction.ORGANIZATION_DELETED)

    /** Deactivates an organization, or activates it again: one with tournaments is never deleted (Ernesto, 14-dic-2026). */
    suspend fun setOrganizationDisabled(id: String, disabled: Boolean): AppResult<Unit> = adminRepository.setOrganizationDisabled(id, disabled)
        .trackAction(telemetry, TelemetryAction.ORGANIZATION_UPDATED)
}
