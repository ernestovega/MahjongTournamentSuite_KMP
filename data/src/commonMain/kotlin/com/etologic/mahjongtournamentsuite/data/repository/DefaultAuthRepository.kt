package com.etologic.mahjongtournamentsuite.data.repository

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.data.backend.FunctionsBackendApi
import com.etologic.mahjongtournamentsuite.data.backend.dto.PasswordResetRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RefreshRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.SignInRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdateOwnAliasRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdateOwnEmaIdRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdateOwnFoodRestrictionsRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdatePhotoVisibilityRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdatePlayerPhotoRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UserProfileDto
import com.etologic.mahjongtournamentsuite.data.cache.RepositoryCache
import com.etologic.mahjongtournamentsuite.data.cache.globalManifest
import com.etologic.mahjongtournamentsuite.data.session.AuthSessionStore
import com.etologic.mahjongtournamentsuite.data.session.CredentialStore
import com.etologic.mahjongtournamentsuite.data.session.SavedCredentials
import com.etologic.mahjongtournamentsuite.data.session.StoredAuthSession
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.AuthSession
import com.etologic.mahjongtournamentsuite.domain.model.FoodRegistration
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.io.encoding.Base64
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class DefaultAuthRepository(
    private val backendApi: FunctionsBackendApi,
    private val sessionStore: AuthSessionStore,
    private val logger: Logger,
    private val credentialStore: CredentialStore,
    private val cache: RepositoryCache,
) : AuthRepository {
    private var loadedFromStore: Boolean = false
    private var session: AuthSession? = null

    // A screen sends several requests at the same time. When the token expired, they all get 401 together.
    // One refresh serves them all: the others wait for it and reuse its session.
    private val refreshMutex = Mutex()
    private var lastRefresh: Pair<TimeMark, AuthSession>? = null

    private suspend fun ensureLoadedFromStore() {
        if (loadedFromStore) return
        loadedFromStore = true
        session = sessionStore.load()?.toDomain()
    }

    override suspend fun currentSession(): AuthSession? {
        ensureLoadedFromStore()
        return session
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): AppResult<AuthSession> = runCatching {
        val response = backendApi.signIn(
            SignInRequestDto(
                email = email,
                password = password,
            ),
        )

        AuthSession(
            uid = response.uid,
            idToken = response.idToken,
            refreshToken = response.refreshToken,
        )
    }.fold(
        onSuccess = { newSession ->
            cache.clear()
            session = newSession
            sessionStore.save(newSession.toStored())
            runCatching { credentialStore.save(SavedCredentials(email = email, password = password)) }
            AppResult.Success(newSession)
        },
        onFailure = { throwable ->
            logger.w(throwable) { "Sign in failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    override suspend fun requestPasswordReset(email: String): AppResult<Unit> = runCatching {
        backendApi.requestPasswordReset(PasswordResetRequestDto(email = email))
        Unit
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { throwable ->
            logger.w(throwable) { "Password reset request failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    override suspend fun refreshSession(): AppResult<AuthSession> = refreshMutex.withLock {
        val recent = lastRefresh
        if (recent != null && recent.second == session && recent.first.elapsedNow() < SHARED_REFRESH_WINDOW) {
            return@withLock AppResult.Success(recent.second)
        }
        refreshSessionNow()
    }

    private suspend fun refreshSessionNow(): AppResult<AuthSession> = runCatching {
        ensureLoadedFromStore()
        val current = session ?: error("No active session")
        val response = backendApi.refresh(
            RefreshRequestDto(refreshToken = current.refreshToken),
        )

        current.copy(
            idToken = response.idToken,
            refreshToken = response.refreshToken,
        )
    }.fold(
        onSuccess = { newSession ->
            session = newSession
            lastRefresh = TimeSource.Monotonic.markNow() to newSession
            sessionStore.save(newSession.toStored())
            AppResult.Success(newSession)
        },
        onFailure = { throwable ->
            logger.w(throwable) { "Session refresh failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    override suspend fun signOut() {
        ensureLoadedFromStore()
        session = null
        sessionStore.save(null)
        cache.clear()
    }

    override suspend fun savedCredentials(): SavedCredentials? = credentialStore.load()

    override suspend fun clearSavedCredentials() = credentialStore.clear()

    override suspend fun getMe(refreshMode: RefreshMode): AppResult<UserProfile> = runCatching {
        val current = currentSession() ?: error("No active session")
        cache.getOrLoad(
            ownerUid = current.uid,
            key = "global:profile",
            refreshMode = refreshMode,
            revision = {
                withFreshToken { token ->
                    cache.globalManifest(backendApi, token).resources["users"]?.revision ?: 0
                }
            },
            load = {
                val me = withFreshToken { idToken -> backendApi.me(idToken = idToken) }
                me.toDomain()
            },
        )
    }.fold(
        onSuccess = { profile -> AppResult.Success(profile) },
        onFailure = { throwable ->
            logger.w(throwable) { "Loading profile failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    override suspend fun updateAlias(alias: String): AppResult<UserProfile> = runCatching {
        ensureLoadedFromStore()
        check(session != null) { "No active session" }
        withFreshToken { idToken ->
            backendApi.updateOwnAlias(idToken, UpdateOwnAliasRequestDto(alias = alias)).toDomain()
        }.also { cache.markStale("global:profile", "global:users", "global:whoAmI") }
    }.fold(
        onSuccess = { profile -> AppResult.Success(profile) },
        onFailure = { throwable ->
            logger.w(throwable) { "Changing the alias failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    override suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile> = profilePhotoRequest("Changing the photo") { idToken ->
        backendApi.updateOwnPhoto(
            idToken,
            UpdatePlayerPhotoRequestDto(contentType = contentType, dataBase64 = Base64.Default.encode(bytes)),
        )
    }

    override suspend fun removePhoto(): AppResult<UserProfile> = profilePhotoRequest("Removing the photo") { idToken -> backendApi.removeOwnPhoto(idToken) }

    override suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile> = profilePhotoRequest("Changing the photo visibility") { idToken ->
        backendApi.updateOwnPhotoVisibility(idToken, UpdatePhotoVisibilityRequestDto(publicPhoto = visible))
    }

    override suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile> = profilePhotoRequest("Changing the own EMA number") { idToken ->
        backendApi.updateOwnEmaId(idToken, UpdateOwnEmaIdRequestDto(emaId = emaId.trim()))
    }.also { if (it is AppResult.Success) cache.markStale("global:emaPlayers") }

    override suspend fun foodRestrictionsPlaces(): AppResult<FoodRestrictionsPlaces> = runCatching {
        ensureLoadedFromStore()
        check(session != null) { "No active session" }
        val dto = withFreshToken { idToken -> backendApi.ownFoodRestrictionsPlaces(idToken) }
        FoodRestrictionsPlaces(dto.foodRestrictions, dto.registrations.map { FoodRegistration(it.tournamentId, it.tournamentName, it.foodRestrictions) })
    }.fold(
        onSuccess = { AppResult.Success(it) },
        onFailure = { AppResult.Failure(it.toAppError()) },
    )

    override suspend fun setFoodRestrictions(foodRestrictions: String, consent: Boolean, profile: Boolean, tournaments: List<String>): AppResult<UserProfile> = profilePhotoRequest("Changing the food restrictions") { idToken ->
        backendApi.updateOwnFoodRestrictions(idToken, UpdateOwnFoodRestrictionsRequestDto(foodRestrictions.trim(), consent, profile, tournaments))
    }

    override suspend fun deleteAccount(): AppResult<Unit> = runCatching {
        ensureLoadedFromStore()
        check(session != null) { "No active session" }
        withFreshToken { idToken -> backendApi.deleteOwnAccount(idToken) }
        credentialStore.clear()
        signOut()
    }.fold(
        onSuccess = { AppResult.Success(Unit) },
        onFailure = { throwable ->
            logger.w(throwable) { "Deleting the own account failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    private suspend fun profilePhotoRequest(
        action: String,
        call: suspend (String) -> UserProfileDto,
    ): AppResult<UserProfile> = runCatching {
        ensureLoadedFromStore()
        check(session != null) { "No active session" }
        withFreshToken { idToken -> call(idToken).toDomain() }
            .also { cache.markStale("global:profile", "global:users", "global:whoAmI") }
    }.fold(
        onSuccess = { profile -> AppResult.Success(profile) },
        onFailure = { throwable ->
            logger.w(throwable) { "$action failed." }
            AppResult.Failure(throwable.toAppError())
        },
    )

    private suspend fun <T> withFreshToken(
        block: suspend (String) -> T,
    ): T = this@DefaultAuthRepository.withFreshIdToken(block)
}

private fun Throwable.toAppError(): AppError = toRepositoryAppError()

/** The profile keeps the EMA ID. The player app finds the slots of the player with it. */
internal fun UserProfileDto.toDomain(): UserProfile = UserProfile(
    uid = uid,
    email = email,
    alias = alias,
    emaId = emaId?.ifBlank { null },
    photoUrl = photoUrl?.ifBlank { null },
    hasOwnPhoto = hasOwnPhoto,
    publicPhoto = publicPhoto,
    roles = roles.map { GlobalUserRole.valueOf(it.name) }.toSet(),
    foodRestrictions = foodRestrictions,
)

private fun StoredAuthSession.toDomain(): AuthSession = AuthSession(
    uid = uid,
    idToken = idToken,
    refreshToken = refreshToken,
)

private fun AuthSession.toStored(): StoredAuthSession = StoredAuthSession(
    uid = uid,
    idToken = idToken,
    refreshToken = refreshToken,
)

private val SHARED_REFRESH_WINDOW = 10.seconds
