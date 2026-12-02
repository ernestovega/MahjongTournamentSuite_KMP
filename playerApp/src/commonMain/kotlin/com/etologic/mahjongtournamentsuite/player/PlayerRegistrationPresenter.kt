package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryProfileAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRegistrationAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.track
import com.etologic.mahjongtournamentsuite.presentation.components.FoodScopeQuestion

/** The registrations of the player app. Every change counts the `registration` event. See docs/registrations.md. */
class PlayerRegistrationPresenter(
    private val repository: RegistrationRepository,
    private val authRepository: AuthRepository,
    private val playerRepository: PlayerRepository,
    private val telemetry: Telemetry = NoTelemetry,
) {
    private fun <T> AppResult<T>.counted(action: String) = track(telemetry, TelemetryEvent.REGISTRATION, mapOf(TelemetryParam.ACTION to action))

    suspend fun loadList(tournamentId: String): AppResult<TournamentRegistrations> = repository.loadPublicList(tournamentId)

    suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?> = repository.loadOwn(tournamentId)

    /** The person in front of the registration: a guest, or an account with or without an EMA number. */
    suspend fun accountEma(): AccountEma {
        if (authRepository.currentSession() == null) return AccountEma.GUEST
        val profile = (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value ?: return AccountEma.GUEST
        return if (profile.emaId?.isNotBlank() == true) AccountEma.WITH_EMA else AccountEma.WITHOUT_EMA
    }

    /** The EMA player of the signed-in account, or null without an account or without an EMA number. */
    suspend fun loadMe(registry: List<Player>): Player? {
        if (authRepository.currentSession() == null) return null
        val emaId = (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.emaId?.takeIf { it.isNotBlank() } ?: return null
        return registry.firstOrNull { it.emaId == emaId } ?: Player(emaId, "", "")
    }

    /** The email of the signed-in account, which the registration shows to the person among its data. */
    suspend fun loadMyEmail(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.email?.takeIf { it.isNotBlank() }
    }

    /** Whether an account owns [emaId], and for the own account its saved food restrictions. See [RegistrationAccount]. */
    suspend fun loadAccount(tournamentId: String, emaId: String): AppResult<RegistrationAccount> = repository.loadAccount(tournamentId, emaId)

    suspend fun loadRegistry(): AppResult<List<Player>> = playerRepository.listPlayers(RefreshMode.IF_CHANGED)

    suspend fun resolveLink(link: RegistrationLink): AppResult<String> {
        val tournamentId = link.tournamentId
        val token = link.token
        if (tournamentId != null && token != null) {
            return when (val result = repository.confirm(tournamentId, token).counted(TelemetryRegistrationAction.CONFIRMED)) {
                is AppResult.Success -> AppResult.Success(tournamentId)
                is AppResult.Failure -> result
            }
        }
        // The QR of a table of a tournament without a public link names the tournament.
        if (tournamentId != null && link.slug == null) return AppResult.Success(tournamentId)
        return repository.resolveLink(link.slug.orEmpty())
    }

    suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult> = repository.register(tournamentId, request).counted(TelemetryRegistrationAction.REGISTERED)

    /**
     * Saves the food restrictions and, when they come, the answers to the extra options. A save that changes the
     * answers counts as [TelemetryRegistrationAction.EXTRAS_UPDATED], one with only the food as FOOD_UPDATED.
     */
    suspend fun saveOwn(
        tournamentId: String,
        food: String,
        consent: Boolean,
        extras: Map<String, RegistrationExtraAnswer>? = null,
        saveFoodToProfile: Boolean = true,
    ): AppResult<OwnRegistration> = repository.updateOwn(tournamentId, food, consent, extras, saveFoodToProfile)
        .counted(if (extras != null) TelemetryRegistrationAction.EXTRAS_UPDATED else TelemetryRegistrationAction.FOOD_UPDATED)

    suspend fun cancel(tournamentId: String): AppResult<Unit> = repository.cancelOwn(tournamentId).counted(TelemetryRegistrationAction.CANCELLED)

    suspend fun createTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = repository.createTeam(tournamentId, name).counted(TelemetryRegistrationAction.TEAM_CREATED)

    suspend fun renameTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = repository.renameTeam(tournamentId, name).counted(TelemetryRegistrationAction.TEAM_RENAMED)

    suspend fun leaveTeam(tournamentId: String): AppResult<OwnRegistration> = repository.leaveTeam(tournamentId).counted(TelemetryRegistrationAction.TEAM_LEFT)

    suspend fun addMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.addTeamMember(tournamentId, emaId).counted(TelemetryRegistrationAction.TEAM_MEMBER_ADDED)

    suspend fun removeMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.removeTeamMember(tournamentId, emaId).counted(TelemetryRegistrationAction.TEAM_MEMBER_REMOVED)

    suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult> = repository.registerWithoutEma(tournamentId, request).counted(TelemetryRegistrationAction.NO_EMA_REGISTERED)

    /** The form asked to sign in, because the EMA number has an account, and the person pressed Sign in. */
    fun signInAsked() = telemetry.event(TelemetryEvent.REGISTRATION, mapOf(TelemetryParam.ACTION to TelemetryRegistrationAction.SIGN_IN_ASKED))

    suspend fun setOwnEmaNumber(tournamentId: String, emaId: String): AppResult<OwnRegistration> = repository.setOwnEmaNumber(tournamentId, emaId).counted(TelemetryRegistrationAction.EMA_NUMBER_SENT)

    /**
     * The food restrictions of the profile of the signed-in account, fresh from the server: a registration without an
     * EMA number starts with them. Null without an account.
     */
    suspend fun profileFood(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.FORCE) as? AppResult.Success)?.value?.foodRestrictions
    }

    /**
     * What to ask a signed-in person who changed its food restrictions to [food] in the registration of [tournamentId]:
     * see [FoodScopeQuestion]. Null without an account, with nothing to ask, or when the server does not answer: then
     * the change goes to the profile, as before.
     */
    suspend fun foodQuestion(food: String, tournamentId: String): FoodScopeQuestion? {
        if (authRepository.currentSession() == null) return null
        val places = (authRepository.foodRestrictionsPlaces() as? AppResult.Success)?.value ?: return null
        return FoodScopeQuestion.of(places, food, tournamentId)
    }

    /** Changes the food restrictions also in the other registrations of the person that it picked ([tournaments]). */
    suspend fun copyFood(food: String, consent: Boolean, tournaments: List<String>): AppResult<Unit> {
        if (tournaments.isEmpty()) return AppResult.Success(Unit)
        return when (
            val result = authRepository.setFoodRestrictions(food, consent, profile = false, tournaments = tournaments)
                .track(telemetry, TelemetryEvent.PROFILE_UPDATED, mapOf(TelemetryParam.ACTION to TelemetryProfileAction.FOOD_COPIED))
        ) {
            is AppResult.Success -> AppResult.Success(Unit)
            is AppResult.Failure -> result
        }
    }

    /** True with an account signed in: what the person writes in a registration goes to its profile too. */
    suspend fun signedIn(): Boolean = authRepository.currentSession() != null

    /** The email of the signed-in account, which a registration without an EMA number uses. Null without an account. */
    suspend fun accountEmail(): String? {
        if (authRepository.currentSession() == null) return null
        return (authRepository.getMe(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value?.email?.takeIf { it.isNotBlank() }
    }
}

/**
 * Who registers. An account without an EMA number registers only through "I have no EMA number": its EMA number, if
 * it has one, is set by the organization in the account, never picked in the form (Ernesto, 2-dic).
 */
enum class AccountEma { GUEST, WITH_EMA, WITHOUT_EMA }
