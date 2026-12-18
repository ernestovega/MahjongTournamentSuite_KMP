package com.etologic.mahjongtournamentsuite.domain.repository

import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable

/**
 * The registrations of the tournaments, before their draw. See docs/registrations.md.
 * The calls of a person work with the signed-in account, or with the token of the links of the emails. The
 * repository keeps the token of each tournament on the device, from the link ([confirm]) or from [register].
 */
interface RegistrationRepository {
    /** The public list: places, waiting list and teams, without emails. */
    suspend fun loadPublicList(tournamentId: String): AppResult<TournamentRegistrations>

    /** The tournament of a public link, `/<slug>` (or the old `/inscripcion/<slug>`). */
    suspend fun resolveLink(slug: String): AppResult<String>

    /** Whether an account owns [emaId]: then the person must sign in to register it. See [RegistrationAccount]. */
    suspend fun loadAccount(tournamentId: String, emaId: String): AppResult<RegistrationAccount>

    suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult>

    /** The link of the email confirms a pending registration. */
    suspend fun confirm(tournamentId: String, token: String): AppResult<OwnRegistration>

    /** The registration of the person, or null when the person is not registered (or it has no account and no link). */
    suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?>

    /**
     * Saves the food restrictions and, when [extras] is not null, all the answers to the extra options. The food
     * restrictions go to the profile of the account too unless [saveFoodToProfile] is false: the person keeps them
     * only for this tournament.
     */
    suspend fun updateOwn(
        tournamentId: String,
        foodRestrictions: String,
        consent: Boolean,
        extras: Map<String, RegistrationExtraAnswer>? = null,
        saveFoodToProfile: Boolean = true,
    ): AppResult<OwnRegistration>

    suspend fun cancelOwn(tournamentId: String): AppResult<Unit>

    suspend fun createTeam(tournamentId: String, name: String): AppResult<OwnRegistration>

    suspend fun renameTeam(tournamentId: String, name: String): AppResult<OwnRegistration>

    suspend fun leaveTeam(tournamentId: String): AppResult<OwnRegistration>

    suspend fun addTeamMember(tournamentId: String, emaId: String): AppResult<OwnRegistration>

    suspend fun removeTeamMember(tournamentId: String, emaId: String): AppResult<OwnRegistration>

    /** Registers a person without an EMA number, with the number pending. See [NoEmaRegistrationRequest]. */
    suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult>

    /** The person from another country writes the EMA number that its federation gave it. */
    suspend fun setOwnEmaNumber(tournamentId: String, emaId: String): AppResult<OwnRegistration>

    // The organizers.

    suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations>

    suspend fun adminAdd(tournamentId: String, registration: NewRegistration): AppResult<AdminRegistration>

    suspend fun adminUpdate(tournamentId: String, emaId: String, update: RegistrationUpdate): AppResult<AdminRegistration>

    suspend fun adminRemove(tournamentId: String, emaId: String, notify: Boolean): AppResult<Unit>

    /** The organization of the tournament commits to use the food restrictions only for the food. Once per organization. */
    suspend fun acceptFoodTerms(tournamentId: String): AppResult<Unit> = AppResult.Failure(AppError.Unexpected("Not supported"))

    suspend fun updateSettings(tournamentId: String, settings: RegistrationSettings): AppResult<RegistrationSettings>

    /** The fee and the extra options. They change at any time, also after the draw. */
    suspend fun updateOptions(tournamentId: String, options: RegistrationOptions): AppResult<RegistrationOptionsResult>

    /** Reads the answers of the old Google Form (CSV or Excel) and checks them. It changes nothing. */
    suspend fun previewImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport>

    /** Registers every answer without problems, in the order of the form. It sends no email. */
    suspend fun applyImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport>

    /** Makes the draw with the confirmed people. The tournament is a normal one after it. */
    suspend fun makeDraw(
        tournamentId: String,
        numTries: Long,
        players: List<TournamentPlayer>,
        tables: List<TournamentTable>,
        assignments: List<DrawAssignment>,
    ): AppResult<Tournament>
}
