package com.etologic.mahjongtournamentsuite.data.repository

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.data.backend.BackendHttpException
import com.etologic.mahjongtournamentsuite.data.backend.FunctionsBackendApi
import com.etologic.mahjongtournamentsuite.data.backend.dto.AdminAddRegistrationRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.AdminRegistrationDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.AdminUpdateRegistrationRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.DrawAssignmentDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.DrawPlayerDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.DrawTableDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.MakeDrawRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.NoEmaRegistrationRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.OwnRegistrationDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.PublicRegistrationDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegisterRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationExtraAnswerDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationExtraDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationExtraOptionDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationImportRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationOptionsRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationSettingsDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationSettingsRequestDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.RegistrationTeamDto
import com.etologic.mahjongtournamentsuite.data.backend.dto.UpdateOwnRegistrationRequestDto
import com.etologic.mahjongtournamentsuite.data.cache.PersistentCacheStore
import com.etologic.mahjongtournamentsuite.data.cache.RepositoryCache
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_REGISTRATION_CURRENCY
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationAccount
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraOption
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImportRow
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSource
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationTeam
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64

class DefaultRegistrationRepository(
    private val backendApi: FunctionsBackendApi,
    private val authRepository: AuthRepository,
    private val logger: Logger,
    /** Keeps the token of the links of the emails, so a person without an account can manage the registration. */
    private val tokens: PersistentCacheStore,
    /**
     * The cache of the tournaments of this app. A change of the registrations changes the counters of the tournament
     * list, and the draw makes the players, the teams, the rounds and the tables.
     */
    private val cache: RepositoryCache? = null,
    /** The time now, in ms. */
    private val nowMs: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
) : RegistrationRepository {
    /**
     * When this app last changed the own registration of each tournament. For a while after it, the public list skips
     * the cache of the CDN and of the browser, so the person never sees its old row (Ernesto, 13-dic: after a cancel
     * the own row stayed until a reload of the page).
     */
    private val ownChanges = mutableMapOf<String, Long>()

    private fun ownChanged(tournamentId: String) {
        ownChanges[tournamentId] = nowMs()
    }

    /** The time to put in the address of the list, or null when the cached list can be used. */
    private fun freshKey(tournamentId: String): Long? {
        val changed = ownChanges[tournamentId] ?: return null
        val now = nowMs()
        if (now - changed > OWN_CHANGE_FRESH_MS) {
            ownChanges.remove(tournamentId)
            return null
        }
        return now
    }

    override suspend fun loadPublicList(tournamentId: String): AppResult<TournamentRegistrations> = call("Reading the registrations") {
        backendApi.publicRegistrations(tournamentId, freshKey(tournamentId)).let { dto ->
            TournamentRegistrations(
                settings = dto.settings.toDomain(),
                isTeams = dto.isTeams,
                registrations = dto.registrations.map { it.toDomain() },
                teams = dto.teams.map { it.toDomain() },
            )
        }
    }

    override suspend fun resolveLink(slug: String): AppResult<String> = call("Opening a registration link") {
        backendApi.registrationLink(slug.trim().lowercase()).tournamentId
    }

    override suspend fun loadAccount(tournamentId: String, emaId: String): AppResult<RegistrationAccount> = personCall(tournamentId, "Checking the account of an EMA number", writes = false) { idToken, _ ->
        backendApi.registrationAccount(idToken, tournamentId, emaId.trim()).let { RegistrationAccount(it.hasAccount, it.foodRestrictions) }
    }

    override suspend fun register(tournamentId: String, request: RegisterRequest): AppResult<RegisterResult> = personCall(tournamentId, "Registering") { idToken, _ ->
        val dto = backendApi.register(
            idToken = idToken,
            tournamentId = tournamentId,
            request = RegisterRequestDto(
                emaId = request.emaId.trim(),
                email = request.email.trim(),
                foodRestrictions = request.foodRestrictions.trim(),
                consent = request.consent,
                extras = request.extras.takeIf { it.isNotEmpty() }?.toDto(),
                saveToProfile = request.saveFoodToProfile,
            ),
        )
        dto.manageToken?.takeIf(String::isNotBlank)?.let { saveToken(tournamentId, it) }
        countersChanged()
        profileChanged()
        RegisterResult(
            status = dto.status.toStatus(),
            position = dto.position,
            emailHint = dto.emailHint,
            manageToken = dto.manageToken,
        )
    }

    override suspend fun confirm(tournamentId: String, token: String): AppResult<OwnRegistration> = call("Confirming a registration") {
        backendApi.confirmRegistration(tournamentId, token.trim()).toDomain().also {
            saveToken(tournamentId, it.manageToken.ifBlank { token.trim() })
            ownChanged(tournamentId)
            countersChanged()
            profileChanged()
        }
    }

    override suspend fun loadOwn(tournamentId: String): AppResult<OwnRegistration?> = personCall(tournamentId, "Reading the own registration", writes = false) { idToken, token ->
        if (idToken == null && token == null) return@personCall null
        try {
            backendApi.ownRegistration(idToken, token, tournamentId).toDomain()
        } catch (error: BackendHttpException) {
            if (error.status != HttpStatusCode.NotFound) throw error
            // The person left, or an organizer removed it: the token is worth nothing now.
            if (token != null) forgetToken(tournamentId)
            null
        }
    }

    override suspend fun updateOwn(
        tournamentId: String,
        foodRestrictions: String,
        consent: Boolean,
        extras: Map<String, RegistrationExtraAnswer>?,
        saveFoodToProfile: Boolean,
    ): AppResult<OwnRegistration> = personCall(tournamentId, "Saving the own registration") { idToken, token ->
        backendApi.updateOwnRegistration(
            idToken,
            token,
            tournamentId,
            UpdateOwnRegistrationRequestDto(foodRestrictions.trim(), consent, extras?.toDto(), saveFoodToProfile),
        ).toDomain().also { profileChanged() }
    }

    override suspend fun cancelOwn(tournamentId: String): AppResult<Unit> = personCall(tournamentId, "Cancelling the own registration") { idToken, token ->
        backendApi.cancelOwnRegistration(idToken, token, tournamentId)
        forgetToken(tournamentId)
        countersChanged()
    }

    override suspend fun createTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = personCall(tournamentId, "Creating a team") { idToken, token ->
        backendApi.createOwnTeam(idToken, token, tournamentId, name.trim()).toDomain()
    }

    override suspend fun renameTeam(tournamentId: String, name: String): AppResult<OwnRegistration> = personCall(tournamentId, "Renaming a team") { idToken, token ->
        backendApi.renameOwnTeam(idToken, token, tournamentId, name.trim()).toDomain()
    }

    override suspend fun leaveTeam(tournamentId: String): AppResult<OwnRegistration> = personCall(tournamentId, "Leaving a team") { idToken, token ->
        backendApi.leaveOwnTeam(idToken, token, tournamentId).toDomain()
    }

    override suspend fun addTeamMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = personCall(tournamentId, "Adding a team member") { idToken, token ->
        backendApi.addOwnTeamMember(idToken, token, tournamentId, emaId.trim()).toDomain()
    }

    override suspend fun removeTeamMember(tournamentId: String, emaId: String): AppResult<OwnRegistration> = personCall(tournamentId, "Removing a team member") { idToken, token ->
        backendApi.removeOwnTeamMember(idToken, token, tournamentId, emaId).toDomain()
    }

    override suspend fun registerWithoutEma(tournamentId: String, request: NoEmaRegistrationRequest): AppResult<RegisterResult> = personCall(tournamentId, "Registering without an EMA number") { idToken, _ ->
        val dto = backendApi.registerWithoutEma(
            idToken = idToken,
            tournamentId = tournamentId,
            request = NoEmaRegistrationRequestDto(
                name = request.name.trim(),
                country = request.country.trim(),
                email = request.email.trim(),
                foodRestrictions = request.foodRestrictions.trim(),
                consent = request.consent,
                extras = request.extras.takeIf { it.isNotEmpty() }?.toDto(),
                register = true,
                saveToProfile = request.saveFoodToProfile,
            ),
        )
        dto.manageToken?.takeIf(String::isNotBlank)?.let { saveToken(tournamentId, it) }
        countersChanged()
        profileChanged()
        RegisterResult(status = dto.status.toStatus(), position = dto.position, emailHint = dto.emailHint, manageToken = dto.manageToken)
    }

    override suspend fun setOwnEmaNumber(tournamentId: String, emaId: String): AppResult<OwnRegistration> = personCall(tournamentId, "Writing the own EMA number") { idToken, token ->
        backendApi.setOwnEmaNumber(idToken, token, tournamentId, emaId.trim()).toDomain().also { countersChanged() }
    }

    override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> = adminCall("Reading the registrations") { idToken ->
        backendApi.adminRegistrations(idToken, tournamentId).let { dto ->
            AdminRegistrations(
                settings = dto.settings.toDomain(),
                isTeams = dto.isTeams,
                drawPending = dto.drawPending,
                publicLink = dto.publicLink,
                registrations = dto.registrations.map { it.toDomain() },
                teams = dto.teams.map { it.toDomain() },
                foodTermsAccepted = dto.foodTermsAccepted,
            )
        }
    }

    override suspend fun adminAdd(tournamentId: String, registration: NewRegistration): AppResult<AdminRegistration> = adminCall("Adding a registration") { idToken ->
        backendApi.adminAddRegistration(
            idToken,
            tournamentId,
            AdminAddRegistrationRequestDto(
                emaId = registration.emaId.trim(),
                email = registration.email.trim(),
                status = registration.status?.name,
                paid = registration.paid,
                foodRestrictions = registration.foodRestrictions.trim(),
                teamName = registration.teamName.trim(),
                notify = registration.notify,
                extras = registration.extras.takeIf { it.isNotEmpty() }?.toDto(),
            ),
        ).toDomain().also { countersChanged() }
    }

    override suspend fun adminUpdate(tournamentId: String, emaId: String, update: RegistrationUpdate): AppResult<AdminRegistration> = adminCall("Changing a registration") { idToken ->
        backendApi.adminUpdateRegistration(
            idToken,
            tournamentId,
            emaId,
            AdminUpdateRegistrationRequestDto(
                email = update.email?.trim(),
                status = update.status?.name,
                paid = update.paid,
                teamName = update.teamName?.trim(),
                foodRestrictions = update.foodRestrictions?.trim(),
                newEmaId = update.newEmaId,
                extras = update.extras?.toDto(),
            ),
        ).toDomain().also { countersChanged() }
    }

    override suspend fun adminRemove(tournamentId: String, emaId: String, notify: Boolean): AppResult<Unit> = adminCall("Removing a registration") { idToken ->
        backendApi.adminRemoveRegistration(idToken, tournamentId, emaId, notify)
        countersChanged()
    }

    override suspend fun acceptFoodTerms(tournamentId: String): AppResult<Unit> = adminCall("Accepting the use of the food restrictions") { idToken ->
        backendApi.acceptFoodTerms(idToken, tournamentId)
        Unit
    }

    override suspend fun updateSettings(tournamentId: String, settings: RegistrationSettings): AppResult<RegistrationSettings> = adminCall("Changing the registration settings") { idToken ->
        backendApi.updateRegistrationSettings(idToken, tournamentId, settings.toRequestDto()).toDomain().also { countersChanged() }
    }

    override suspend fun updateOptions(tournamentId: String, options: RegistrationOptions): AppResult<RegistrationOptionsResult> = adminCall("Changing the registration options") { idToken ->
        val dto = backendApi.updateRegistrationOptions(
            idToken,
            tournamentId,
            RegistrationOptionsRequestDto(
                feeCents = options.feeCents,
                currency = options.currency,
                extras = options.extras.map { it.toDto() },
                includes = options.includes.map(String::trim).filter(String::isNotEmpty),
                notify = options.notify,
            ),
        )
        countersChanged()
        RegistrationOptionsResult(dto.settings.toDomain(), dto.notified)
    }

    override suspend fun previewImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport> = import(tournamentId, fileName, bytes, apply = false)

    override suspend fun applyImport(tournamentId: String, fileName: String, bytes: ByteArray): AppResult<RegistrationImport> = import(tournamentId, fileName, bytes, apply = true)

    private suspend fun import(tournamentId: String, fileName: String, bytes: ByteArray, apply: Boolean): AppResult<RegistrationImport> = adminCall("Importing registrations") { idToken ->
        val dto = backendApi.importRegistrations(idToken, tournamentId, RegistrationImportRequestDto(fileName, Base64.Default.encode(bytes), apply))
        if (apply) countersChanged()
        RegistrationImport(
            rows = dto.rows.map { row ->
                RegistrationImportRow(
                    line = row.line,
                    emaId = row.emaId,
                    firstName = row.firstName,
                    lastName = row.lastName,
                    email = row.email,
                    country = row.country,
                    team = row.team,
                    foodRestrictions = row.foodRestrictions,
                    registryName = row.registryName,
                    registryCountry = row.registryCountry,
                    sharedEmail = row.sharedEmail,
                    problems = row.problems,
                )
            },
            imported = dto.imported,
            replaced = dto.replaced,
        )
    }

    override suspend fun makeDraw(
        tournamentId: String,
        numTries: Long,
        players: List<TournamentPlayer>,
        tables: List<TournamentTable>,
        assignments: List<DrawAssignment>,
    ): AppResult<Tournament> = adminCall("Making the draw") { idToken ->
        backendApi.makeDraw(
            idToken,
            tournamentId,
            MakeDrawRequestDto(
                numTries = numTries,
                players = players.map { DrawPlayerDto(it.id, it.team) },
                tables = tables.map { DrawTableDto(it.roundId, it.tableId, it.playerIds) },
                assignments = assignments.map { DrawAssignmentDto(it.playerId, it.emaId) },
            ),
        ).toDomain().also {
            // The draw makes the players, the teams, the rounds and the tables of the tournament.
            cache?.markStale(TOURNAMENTS_CACHE_KEY, "tournament:$tournamentId:")
        }
    }

    /** The tournament list shows how many people have a place and how many wait. */
    private suspend fun countersChanged() {
        cache?.markStale(TOURNAMENTS_CACHE_KEY)
    }

    /** The food restrictions that the person writes in a registration go to the profile of its account too. */
    private suspend fun profileChanged() {
        cache?.markStale(GLOBAL_PROFILE_CACHE_KEY)
    }

    private suspend fun savedToken(tournamentId: String): String? = tokens.read(tokenName(tournamentId))?.takeIf(String::isNotBlank)

    private suspend fun saveToken(tournamentId: String, token: String) = tokens.write(tokenName(tournamentId), token)

    private suspend fun forgetToken(tournamentId: String) = tokens.write(tokenName(tournamentId), "")

    private fun tokenName(tournamentId: String) = "registration-token.${tournamentId.filter { it.isLetterOrDigit() || it == '-' }}"

    private suspend fun <T> call(action: String, block: suspend () -> T): AppResult<T> = runCatching { block() }.fold(
        onSuccess = { AppResult.Success(it) },
        onFailure = { throwable ->
            logger.w(throwable) { "$action failed." }
            AppResult.Failure(throwable.toRegistrationAppError())
        },
    )

    /** A call of a person: with the account when there is a session, and with the saved token of the tournament. */
    /** A call of the person about its registration in [tournamentId]. A call that [writes] marks the list to read fresh. */
    private suspend fun <T> personCall(
        tournamentId: String,
        action: String,
        writes: Boolean = true,
        block: suspend (idToken: String?, token: String?) -> T,
    ): AppResult<T> = call(action) {
        val tournamentToken = savedToken(tournamentId)
        if (authRepository.currentSession() == null) {
            block(null, tournamentToken)
        } else {
            authRepository.withFreshIdToken { idToken -> block(idToken, tournamentToken) }
        }.also { if (writes) ownChanged(tournamentId) }
    }

    private suspend fun <T> adminCall(action: String, block: suspend (String) -> T): AppResult<T> = call(action) {
        authRepository.withFreshIdToken(block)
    }
}

private const val TOURNAMENTS_CACHE_KEY = "global:tournaments"

/** Longer than the cache of the public list in the CDN (15 s), with a margin. */
internal const val OWN_CHANGE_FRESH_MS = 60_000L

internal fun RegistrationSettingsDto.toDomain() = RegistrationSettings(
    status = if (status == RegistrationPhase.CLOSED.name) RegistrationPhase.CLOSED else RegistrationPhase.OPEN,
    maxPlayers = maxPlayers?.takeIf { it > 0 },
    closesOn = closesOn?.takeIf(String::isNotBlank),
    slug = slug,
    confirmed = confirmed,
    waiting = waiting,
    feeCents = feeCents?.takeIf { it >= 0 },
    currency = currency.ifBlank { DEFAULT_REGISTRATION_CURRENCY },
    extras = extras.mapNotNull { it.toDomain() },
    includes = includes.map(String::trim).filter(String::isNotEmpty),
)

internal fun RegistrationExtraDto.toDomain(): RegistrationExtra? {
    val kind = RegistrationExtraType.entries.firstOrNull { it.name == type } ?: return null
    return RegistrationExtra(
        id = id,
        title = title,
        description = description,
        type = kind,
        options = options.map { RegistrationExtraOption(it.id, it.label, it.priceCents) },
        defaultOptionIds = defaultOptionIds,
        required = required,
        changeUntil = changeUntil?.takeIf(String::isNotBlank),
        dependsOn = dependsOn?.takeIf(String::isNotBlank),
    )
}

internal fun RegistrationExtra.toDto() = RegistrationExtraDto(
    id = id,
    title = title.trim(),
    description = description.trim(),
    type = type.name,
    options = options.map { RegistrationExtraOptionDto(it.id, it.label.trim(), it.priceCents) },
    defaultOptionIds = defaultOptionIds,
    required = required,
    changeUntil = changeUntil,
    dependsOn = dependsOn,
)

internal fun Map<String, RegistrationExtraAnswerDto>.toDomainAnswers(): Map<String, RegistrationExtraAnswer> = mapValues { (_, answer) -> RegistrationExtraAnswer(answer.optionIds, answer.text) }

internal fun Map<String, RegistrationExtraAnswer>.toDto(): Map<String, RegistrationExtraAnswerDto> = mapValues { (_, answer) -> RegistrationExtraAnswerDto(answer.optionIds, answer.text.trim()) }

internal fun RegistrationSettings.toRequestDto() = RegistrationSettingsRequestDto(
    status = status.name,
    maxPlayers = maxPlayers,
    closesOn = closesOn,
    slug = slug.trim(),
)

private fun String.toStatus(): RegistrationStatus = RegistrationStatus.entries.firstOrNull { it.name == this } ?: RegistrationStatus.CONFIRMED

private fun PublicRegistrationDto.toDomain() = PublicRegistration(emaId, name, country, status.toStatus(), position, teamId, photoUrl, emaPending)

private fun RegistrationTeamDto.toDomain() = RegistrationTeam(id, name, captainEmaId, members)

private fun AdminRegistrationDto.toDomain() = AdminRegistration(
    emaId = emaId,
    name = name,
    country = country,
    status = status.toStatus(),
    position = position,
    photoUrl = photoUrl,
    teamId = teamId,
    email = email,
    paid = paid,
    foodRestrictions = foodRestrictions,
    source = RegistrationSource.entries.firstOrNull { it.name == source } ?: RegistrationSource.SELF,
    registeredAt = registeredAt,
    hasAccount = hasAccount,
    sharedEmail = sharedEmail,
    problems = problems,
    fileEmaId = fileEmaId,
    extras = extras.toDomainAnswers(),
)

private fun OwnRegistrationDto.toDomain() = OwnRegistration(
    emaId = emaId,
    name = name,
    country = country,
    status = status.toStatus(),
    position = position,
    teamId = teamId,
    email = email,
    foodRestrictions = foodRestrictions,
    manageToken = manageToken,
    sharedEmail = sharedEmail,
    extras = extras.toDomainAnswers(),
    emaPending = emaPending,
)

/**
 * The server refuses an action of the registrations with a `code` in the `details` of the answer. The app writes the
 * reason in the language of the user. Null when the answer has no known code.
 */
internal fun Throwable.registrationAppErrorOrNull(): AppError.Registration? {
    if (this !is BackendHttpException || status.value !in 400..499) return null
    val details = runCatching { Json.parseToJsonElement(responseBody).jsonObject["details"]?.jsonObject }.getOrNull() ?: return null
    val code = runCatching { details["code"]?.let { it.jsonPrimitive.contentOrNull } }.getOrNull()
        ?.let { name -> RegistrationErrorCode.entries.firstOrNull { it.name == name } } ?: return null
    return AppError.Registration(code, details.args(code))
}

private fun JsonObject.args(code: RegistrationErrorCode): List<String> = runCatching {
    when (code) {
        RegistrationErrorCode.INCOMPLETE_TEAMS -> get("emaIds")?.let { list -> list.jsonArray.map { it.jsonPrimitive.content } }.orEmpty()
        RegistrationErrorCode.BAD_PLAYER_COUNT -> listOfNotNull(get("confirmed")?.let { it.jsonPrimitive.contentOrNull })
        RegistrationErrorCode.ROUND_STARTED -> get("args")?.let { list -> list.jsonArray.map { it.jsonPrimitive.content } }.orEmpty()
        else -> emptyList()
    }
}.getOrDefault(emptyList())

private fun Throwable.toRegistrationAppError(): AppError = registrationAppErrorOrNull() ?: toRepositoryAppError()
