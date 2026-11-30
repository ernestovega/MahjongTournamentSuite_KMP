package com.etologic.mahjongtournamentsuite.presentation.presenter

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.IdCardSheetLayout
import com.etologic.mahjongtournamentsuite.domain.model.IdCardStaffCandidate
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerAccountActionResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerEmailItem
import com.etologic.mahjongtournamentsuite.domain.model.PlayerEmailResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerAccountRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.track
import com.etologic.mahjongtournamentsuite.domain.telemetry.trackAction

class PlayersPresenter(
    private val tournamentRepository: TournamentRepository,
    private val playerRepository: PlayerRepository,
    private val accountRepository: PlayerAccountRepository,
    private val logger: Logger,
    private val telemetry: Telemetry = NoTelemetry,
    /** The registrations of the tournament, for the payments and the extra options. Null where they are not wired. */
    private val registrationRepository: RegistrationRepository? = null,
) {
    suspend fun loadPlayers(tournamentId: String, force: Boolean = false): AppResult<List<TournamentPlayer>> {
        logger.i { "Loading tournament players." }
        return tournamentRepository.listTournamentPlayers(tournamentId, force.mode())
    }

    suspend fun loadBasePlayers(force: Boolean = false): AppResult<List<Player>> = playerRepository.listPlayers(force.mode())

    suspend fun loadCountries(force: Boolean = false): AppResult<List<Country>> = tournamentRepository.listCountries(force.mode())

    suspend fun loadTeams(tournamentId: String, force: Boolean = false): AppResult<List<TournamentTeam>> = tournamentRepository.listTournamentTeams(tournamentId, force.mode())

    suspend fun loadTables(tournamentId: String, force: Boolean = false): AppResult<List<TournamentTable>> = tournamentRepository.listTournamentTables(tournamentId, refreshMode = force.mode())

    /** The names of the staff ID cards saved the last time, to start the dialog with them. */
    suspend fun loadIdCardStaffNames(tournamentId: String): AppResult<List<String>> = tournamentRepository.loadIdCardStaffNames(tournamentId)

    /** The accounts of the app, by name, to choose the staff of the ID cards. */
    suspend fun loadIdCardStaffCandidates(tournamentId: String): AppResult<List<IdCardStaffCandidate>> = tournamentRepository.listIdCardStaffCandidates(tournamentId)

    suspend fun generateIdCards(tournamentId: String, sheet: IdCardSheetLayout? = null): AppResult<ByteArray> {
        // The names of the staff are kept for the next time. When keeping them fails, the PDF is still created.
        if (sheet != null && sheet.staffSheets > 0) tournamentRepository.saveIdCardStaffNames(tournamentId, sheet.cleanStaffNames())
        return tournamentRepository.generateTournamentIdCards(tournamentId, sheet)
            .trackAction(telemetry, TelemetryAction.ID_CARDS_EXPORTED)
    }

    suspend fun generateIdList(tournamentId: String): AppResult<ByteArray> = tournamentRepository.generateTournamentIdList(tournamentId)
        .trackAction(telemetry, TelemetryAction.ID_LIST_EXPORTED)

    /** The PDF with the QR codes of the physical tables (docs/table-qr.md). */
    suspend fun generateTableQr(tournamentId: String, perSheet: Int): AppResult<ByteArray> = tournamentRepository.generateTableQrCodes(tournamentId, perSheet)
        .trackAction(telemetry, TelemetryAction.TABLE_QR_EXPORTED)

    /** The PDF with the score sheets to print (docs/score-sheets.md). */
    suspend fun generateScoreSheets(tournamentId: String, perTable: Boolean, emaLogo: Boolean): AppResult<ByteArray> = tournamentRepository.generateScoreSheets(tournamentId, perTable, emaLogo)
        .trackAction(telemetry, TelemetryAction.SCORE_SHEETS_EXPORTED)

    /** Invites the players with no account and resets the password of the others. */
    /** Sets or clears the pending email of slots. */
    suspend fun saveEmails(tournamentId: String, items: List<PlayerEmailItem>): AppResult<List<PlayerEmailResult>> = accountRepository.saveEmails(tournamentId, items).trackAction(telemetry, TelemetryAction.EMAILS_SAVED)

    suspend fun sendToPlayers(tournamentId: String, playerIds: List<Int>): AppResult<List<PlayerAccountActionResult>> = accountRepository.send(tournamentId, playerIds)
        .track(telemetry, TelemetryEvent.ACCOUNTS_SENT, mapOf(TelemetryParam.PLAYERS to playerIds.size))

    suspend fun assignPlayer(
        tournamentId: String,
        tournamentPlayerId: Int,
        emaId: String?,
    ): AppResult<Unit> = tournamentRepository.assignTournamentPlayer(
        tournamentId,
        tournamentPlayerId,
        emaId,
    ).trackAction(telemetry, if (emaId == null) TelemetryAction.PLAYER_UNASSIGNED else TelemetryAction.PLAYER_ASSIGNED)

    suspend fun setSubstitution(
        tournamentId: String,
        tournamentPlayerId: Int,
        substitution: PlayerSubstitution?,
    ): AppResult<Unit> = tournamentRepository
        .setPlayerSubstitution(tournamentId, tournamentPlayerId, substitution)
        .trackAction(telemetry, if (substitution == null) TelemetryAction.SUBSTITUTION_CLEARED else TelemetryAction.PLAYER_SUBSTITUTED)

    /** The name of a team and the EMA player of each of its slots, in order. */
    suspend fun updateTeam(
        tournamentId: String,
        teamId: Int,
        name: String,
        emaIds: List<String?>,
    ): AppResult<Unit> = tournamentRepository.updateTournamentTeam(tournamentId, teamId, name, emaIds)
        .trackAction(telemetry, TelemetryAction.TEAM_UPDATED)

    /** The registrations of the tournament, or null when this app has none to read. */
    suspend fun loadRegistrations(tournamentId: String): AppResult<AdminRegistrations>? = registrationRepository?.loadAdminList(tournamentId)

    /** Marks the registration of one person as paid or not. */
    suspend fun setPaid(tournamentId: String, emaId: String, paid: Boolean): AppResult<AdminRegistration> {
        val repository = registrationRepository ?: return AppResult.Failure(AppError.Unexpected("No registrations"))
        return repository.adminUpdate(tournamentId, emaId, RegistrationUpdate(paid = paid)).trackAction(telemetry, TelemetryAction.REGISTRATION_UPDATED)
    }
}

private fun Boolean.mode() = if (this) RefreshMode.FORCE else RefreshMode.IF_CHANGED
