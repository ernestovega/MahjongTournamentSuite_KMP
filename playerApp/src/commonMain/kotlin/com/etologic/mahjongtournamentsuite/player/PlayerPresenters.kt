package com.etologic.mahjongtournamentsuite.player

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.FoodRestrictionsPlaces
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.HandPreview
import com.etologic.mahjongtournamentsuite.domain.model.HandProposal
import com.etologic.mahjongtournamentsuite.domain.model.PenaltyEntry
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.RankingTable
import com.etologic.mahjongtournamentsuite.domain.model.StatisticsGroupFilter
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerHandRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.isCacheFirst
import com.etologic.mahjongtournamentsuite.domain.repository.noteCachedRead
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryProfileAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryProperty
import com.etologic.mahjongtournamentsuite.domain.telemetry.telemetryRole
import com.etologic.mahjongtournamentsuite.domain.telemetry.track
import com.etologic.mahjongtournamentsuite.domain.usecase.CalculateTournamentRankingsUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.GroupStatisticsData
import com.etologic.mahjongtournamentsuite.domain.usecase.LoadStatisticsUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.LoadStoredStatisticsUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.PersonStatisticsData
import com.etologic.mahjongtournamentsuite.domain.usecase.Standing
import com.etologic.mahjongtournamentsuite.domain.usecase.TournamentStatisticsData
import com.etologic.mahjongtournamentsuite.presentation.platform.preventBrowserAutoSignIn
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class PlayerSessionPresenter(
    private val authRepository: AuthRepository,
    private val logger: Logger,
    private val telemetry: Telemetry = NoTelemetry,
) {
    suspend fun hasSession(): Boolean = authRepository.currentSession() != null

    /** The EMA number of the signed-in player, or null without an account or without a linked player. */
    suspend fun myEmaId(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): String? {
        if (!hasSession()) return null
        return (authRepository.getMe(refreshMode) as? AppResult.Success)?.value?.emaId?.takeIf { it.isNotBlank() }
    }

    /** True when the account is also a super admin, a club admin or an editor, so it can open the admin app. */
    suspend fun canManage(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): Boolean {
        if (!hasSession()) return false
        val roles = (authRepository.getMe(refreshMode) as? AppResult.Success)?.value?.roles.orEmpty()
        return roles.any { it != GlobalUserRole.PLAYER }
    }

    suspend fun signIn(email: String, password: String): AppResult<Unit> = when (val result = authRepository.signIn(email.trim(), password).track(telemetry, TelemetryEvent.LOGIN)) {
        is AppResult.Success -> AppResult.Success(Unit)
        is AppResult.Failure -> result
    }

    /** The own profile for the top bar button: from the cache when it has not changed. */
    suspend fun cachedProfile(): UserProfile? = (authRepository.getMe() as? AppResult.Success)?.value

    suspend fun loadProfile(): AppResult<UserProfile> = authRepository.getMe(RefreshMode.FORCE).also { result ->
        if (result is AppResult.Success) telemetry.userProperty(TelemetryProperty.ROLE, result.value.roles.telemetryRole())
    }

    suspend fun updateAlias(alias: String): AppResult<UserProfile> = authRepository.updateAlias(alias).profileUpdated(TelemetryProfileAction.ALIAS)

    suspend fun updatePhoto(contentType: String, bytes: ByteArray): AppResult<UserProfile> = authRepository.updatePhoto(contentType, bytes)
        .profileUpdated(TelemetryProfileAction.PHOTO_UPDATED)

    suspend fun removePhoto(): AppResult<UserProfile> = authRepository.removePhoto().profileUpdated(TelemetryProfileAction.PHOTO_REMOVED)

    /** Only a super admin may change the own EMA number (the server checks). */
    suspend fun updateOwnEmaId(emaId: String): AppResult<UserProfile> = authRepository.updateOwnEmaId(emaId).profileUpdated(TelemetryProfileAction.EMA_ID)

    suspend fun setPublicPhoto(visible: Boolean): AppResult<UserProfile> = authRepository.setPublicPhoto(visible)
        .profileUpdated(if (visible) TelemetryProfileAction.PHOTO_SHOWN else TelemetryProfileAction.PHOTO_HIDDEN)

    /**
     * The food restrictions of the person: in its profile when [profile] is true (the next registration starts with
     * them) and in its registrations of the [tournaments] it picked.
     */
    suspend fun setFoodRestrictions(food: String, consent: Boolean, profile: Boolean = true, tournaments: List<String> = emptyList()): AppResult<UserProfile> = authRepository.setFoodRestrictions(food, consent, profile, tournaments)
        .also { if (profile) it.profileUpdated(TelemetryProfileAction.FOOD_UPDATED) }
        .also { if (tournaments.isNotEmpty()) it.profileUpdated(TelemetryProfileAction.FOOD_COPIED) }

    /** The food restrictions of the profile and of the registrations of the person in tournaments that go on. */
    suspend fun foodRestrictionsPlaces(): AppResult<FoodRestrictionsPlaces> = authRepository.foodRestrictionsPlaces()

    private fun <T> AppResult<T>.profileUpdated(action: String) = track(telemetry, TelemetryEvent.PROFILE_UPDATED, mapOf(TelemetryParam.ACTION to action))

    /** Deletes the own account. On success the player is signed out. */
    suspend fun deleteAccount(): AppResult<Unit> = authRepository.deleteAccount().profileUpdated(TelemetryProfileAction.ACCOUNT_DELETED).also { result ->
        if (result is AppResult.Success) {
            logger.i { "Player deleted the own account." }
            telemetry.event(TelemetryEvent.LOGOUT)
            telemetry.userProperty(TelemetryProperty.ROLE, null)
        }
    }

    suspend fun resetPassword(email: String): AppResult<Unit> = authRepository.requestPasswordReset(email.trim()).track(telemetry, TelemetryEvent.PASSWORD_RESET_REQUESTED)

    suspend fun signOut() {
        logger.i { "Player signs out." }
        authRepository.signOut()
        preventBrowserAutoSignIn()
        telemetry.event(TelemetryEvent.LOGOUT)
        telemetry.userProperty(TelemetryProperty.ROLE, null)
    }
}

class PlayerTournamentPresenter(
    private val tournamentRepository: TournamentRepository,
    private val playerRepository: PlayerRepository,
    private val authRepository: AuthRepository,
    private val calculateRankings: CalculateTournamentRankingsUseCase,
) {
    /** The own tables of the hidden rounds from the last load, by tournament. See [TournamentRepository.getOwnHiddenTables]. */
    private val ownHiddenTables = mutableMapOf<String, List<Pair<TableState, List<TableHand>>>>()

    suspend fun listTournaments(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): AppResult<List<Tournament>> = tournamentRepository.listTournaments(refreshMode)

    /**
     * A key that changes when the tables (with their hands), the players or the teams of these tournaments change, so
     * the places of a player change only when the key does. It costs one manifest request for each tournament.
     * Null when a check fails, so the caller asks for the places anyway.
     */
    suspend fun standingsRevision(tournamentIds: List<String>): String? = coroutineScope {
        val keys = tournamentIds.sorted().map { id ->
            async {
                (tournamentRepository.getTournamentManifest(id) as? AppResult.Success)?.value
                    ?.let { "$id:${it.tablesRevision}:${it.playersRevision}:${it.teamsRevision}" }
            }
        }.awaitAll()
        if (keys.any { it == null }) null else keys.joinToString(",")
    }

    /**
     * The tournaments of the signed-in account, each with its mark: the ones where it plays or played, and the ones
     * before their draw where it is registered. Empty without an account.
     */
    internal suspend fun myTournamentMarks(): Map<String, MyTournamentMark> {
        val mine = (tournamentRepository.listMyTournaments() as? AppResult.Success)?.value ?: return emptyMap()
        return myTournamentMarksOf(mine)
    }

    /**
     * Loads the tournament. The repositories check the revision first and load only what changed.
     * The requests run at the same time, so the screen waits for the slowest one and not for all of them in a row.
     */
    suspend fun load(
        tournamentId: String,
        refreshMode: RefreshMode = RefreshMode.IF_CHANGED,
    ): AppResult<PlayerTournamentView> = coroutineScope {
        // A CACHED load, or a screen that opens again (cacheFirst), uses what the device holds and asks the server nothing.
        val cacheOnly = refreshMode == RefreshMode.CACHED || (refreshMode != RefreshMode.FORCE && isCacheFirst())
        // The clocks and the own hidden tables are not asked, so the screen checks for changes right after.
        if (cacheOnly) noteCachedRead()
        // The tournament list can be a minute old. The clocks come fresh, so the hand buttons appear soon after the Play.
        // They need no revision, so they go out at the same time as the revisions and not one round trip later.
        // The time of the server comes from a route that is never cached: the answer of the clocks can be seconds old.
        // At most once every few minutes (ServerTime.SYNC_EVERY_MS), at the same time as the rest.
        if (!cacheOnly) launch { ServerTime.sync(tournamentRepository::serverClockOffset) }
        val clocksRequest = async {
            if (cacheOnly) {
                null
            } else {
                tournamentRepository.getRoundClocks(tournamentId) as? AppResult.Success
            }
        }
        // One request answers the revision checks of all the reads below, so it goes first. CACHED reads do not check.
        if (!cacheOnly) tournamentRepository.prefetchRevisions(tournamentId)
        val tournamentsRequest = async { tournamentRepository.listTournaments(refreshMode) }
        val slotsRequest = async { tournamentRepository.listTournamentPlayers(tournamentId, refreshMode) }
        val registryRequest = async { playerRepository.listPlayers(refreshMode) }
        val tablesRequest = async { tournamentRepository.getAllTablesWithHands(tournamentId, refreshMode) }
        // Without an account nobody is marked as the own player.
        val meRequest = async { if (authRepository.currentSession() == null) null else authRepository.getMe(refreshMode) }

        val listed = when (val result = tournamentsRequest.await()) {
            is AppResult.Success -> result.value.firstOrNull { it.id == tournamentId }
                ?: return@coroutineScope AppResult.Failure(AppError.Unexpected("Tournament not found"))
            is AppResult.Failure -> return@coroutineScope result
        }
        val tournament = clocksRequest.await()?.let { listed.copy(roundClocks = it.value.clocks, roundControls = it.value.controls) } ?: listed
        // Only a team tournament has teams, so this request waits for the tournament.
        val teamsRequest = async {
            if (tournament.isTeams) {
                (tournamentRepository.listTournamentTeams(tournamentId, refreshMode) as? AppResult.Success)?.value.orEmpty()
            } else {
                emptyList()
            }
        }
        val slots = when (val result = slotsRequest.await()) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return@coroutineScope result
        }
        val registry = when (val result = registryRequest.await()) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return@coroutineScope result
        }
        val tables = when (val result = tablesRequest.await()) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return@coroutineScope result
        }
        val teams = teamsRequest.await()
        val myEmaId = (meRequest.await() as? AppResult.Success)?.value?.emaId
        // A table whose time is over counts as completed, even when nobody marked its last hand.
        val expiredTables = tournament.closeExpiredTables(tables, tournament.currentVenueDateTime())
        // While the results are hidden, the ranking stays as it was before the first hidden round.
        val rankings = calculateRankings(
            slots,
            expiredTables.filter { (table, _) -> tournament.showsResultsOf(table.roundId) }.map { (table, hands) -> RankingTable(table, hands) },
            tournament.isTeams,
        )
        // The public tables of the hidden rounds have no results. The own ones come with them, for the own table screen.
        val shownTables = if (tournament.resultsHiddenFromRound != null && myEmaId != null) {
            // A CACHED load makes no request: it uses the own tables of the last load.
            val own = if (cacheOnly) {
                ownHiddenTables[tournamentId].orEmpty()
            } else {
                (tournamentRepository.getOwnHiddenTables(tournamentId) as? AppResult.Success)?.value
                    ?.also { ownHiddenTables[tournamentId] = it } ?: ownHiddenTables[tournamentId].orEmpty()
            }.associateBy { (table, _) -> table.roundId to table.tableId }
            expiredTables.map { entry -> own[entry.first.roundId to entry.first.tableId]?.takeIf { it.first.version >= entry.first.version } ?: entry }
        } else {
            expiredTables
        }
        AppResult.Success(buildPlayerTournamentView(tournament, slots, registry, shownTables, rankings, myEmaId, teams))
    }
}

class PlayerTablePresenter(
    private val handRepository: PlayerHandRepository,
    private val telemetry: Telemetry = NoTelemetry,
) {
    suspend fun addPenalties(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
        penalties: List<PenaltyEntry>,
        expectedVersion: Long,
    ): AppResult<Unit> = handRepository.addPenalties(tournamentId, roundId, tableId, penalties, expectedVersion)
        .track(telemetry, TelemetryEvent.PENALTY_ADDED, mapOf(TelemetryParam.HANDS to penalties.size))

    /** Sets the four seats of the table: slot ids in the order east, south, west, north. */
    suspend fun assignSeats(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
        seats: List<Int>,
        expectedVersion: Long,
    ): AppResult<Unit> = handRepository.assignSeats(tournamentId, roundId, tableId, seats, expectedVersion)
        .track(telemetry, TelemetryEvent.SEATS_ASSIGNED)

    suspend fun preview(tournamentId: String, roundId: Int, tableId: Int, proposal: HandProposal): AppResult<HandPreview> = handRepository.previewHand(tournamentId, roundId, tableId, proposal).track(telemetry, TelemetryEvent.HAND_PREVIEWED)

    suspend fun record(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
        proposal: HandProposal,
        expectedVersion: Long,
    ): AppResult<HandPreview> = handRepository.recordHand(tournamentId, roundId, tableId, proposal, expectedVersion)
        .track(telemetry, TelemetryEvent.HAND_RECORDED)
}

class PlayerStatisticsPresenter(
    private val loadStatistics: LoadStatisticsUseCase,
    private val loadStored: LoadStoredStatisticsUseCase,
    private val authRepository: AuthRepository,
    private val playerRepository: PlayerRepository,
    private val tournamentRepository: TournamentRepository,
    private val telemetry: Telemetry = NoTelemetry,
) {
    /** The public tournaments, for the filters of the statistics. */
    suspend fun tournaments(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): AppResult<List<Tournament>> = tournamentRepository.listTournaments(refreshMode)

    /** The statistics of a group of tournaments and players. */
    suspend fun group(filter: StatisticsGroupFilter, track: Boolean = true): AppResult<GroupStatisticsData> = loadStored.group(filter).viewed("group", track)

    /** [track] is false for the later checks of a screen, so a screen that stays open counts as one view. */
    suspend fun tournament(
        tournamentId: String,
        refreshMode: RefreshMode = RefreshMode.IF_CHANGED,
        track: Boolean = true,
    ): AppResult<TournamentStatisticsData> = loadStatistics.tournament(tournamentId, refreshMode).viewed("tournament", track)

    /** The statistics of the signed-in player over all tournaments where the player is registered. */
    suspend fun me(refreshMode: RefreshMode = RefreshMode.IF_CHANGED, track: Boolean = true): AppResult<PersonStatisticsData> {
        val emaId = when (val result = authRepository.getMe(refreshMode)) {
            is AppResult.Success -> result.value.emaId
            is AppResult.Failure -> return result
        } ?: return AppResult.Failure(AppError.Unexpected("Your account is not linked to a player yet."))
        // The statistics are public, so the own ones are read by the EMA number like those of anyone else.
        return loadStored.person(emaId, own = false, refreshMode = refreshMode).viewed("me", track)
    }

    /** The players of the EMA registry. */
    suspend fun players(refreshMode: RefreshMode = RefreshMode.IF_CHANGED): AppResult<List<Player>> = playerRepository.listPlayers(refreshMode)

    /** The statistics of another player, in the public tournaments. */
    suspend fun person(emaId: String, refreshMode: RefreshMode = RefreshMode.IF_CHANGED, track: Boolean = true): AppResult<PersonStatisticsData> = loadStored.person(emaId, own = false, refreshMode = refreshMode).viewed("person", track)

    /** The final places of a player in some tournaments. The list shows them for the tournaments on screen. */
    suspend fun standings(emaId: String, tournamentIds: List<String>): Map<String, Standing> = if (emaId.isBlank()) emptyMap() else (loadStored.standings(emaId, own = false, tournamentIds) as? AppResult.Success)?.value.orEmpty()

    private fun <T> AppResult<T>.viewed(scope: String, counts: Boolean) = if (counts) track(telemetry, TelemetryEvent.STATISTICS_VIEWED, mapOf(TelemetryParam.SCOPE to scope)) else this
}
