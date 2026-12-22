package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountChangeRequest
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.*
import com.etologic.mahjongtournamentsuite.domain.repository.*

/**
 * A tournament server in memory. Several clients can share one instance, so tests can run races
 * between users. The hooks let a test run code at the exact moment of a request.
 */
internal class FakeTournamentRepository : TournamentRepository {
    val tables = linkedMapOf<TableKey, Pair<TableState, List<TableHand>>>()
    val calls = mutableListOf<String>()

    var manifestFails = false
    var playersRevision = 1L
    var emaPlayersRevision = 1L
    var tournamentsRevision = 1L
    var failPlayers = false

    /** The visibility that the last settings save sent. */
    var savedIsPublic: Boolean? = null
    var savedHideResultsFromRound: Int? = null

    /** The prizes of the last saved settings (null: kept). */
    var savedPrizes: List<TournamentPrize>? = null

    /** When true, the write methods (settings, players, teams, files) work. Otherwise they fail, like an unused method. */
    var writesSucceed = false

    /** Fails the next [getTableWithHands] calls for this many requests. */
    var failTableReads = 0

    /** Makes every save fail with this error. */
    var saveError: AppError? = null

    /** A conflict answer without table data, like an unreadable server body. */
    var conflictWithoutTable = false

    /** Makes the list of rounds fail. */
    var failRounds = false

    /** Makes the table lists fail: null for the list of all tables, a round id for the tables of that round. */
    var failTableLists: Set<Int?> = emptySet()

    /** Makes the request for all the tables of a round with their hands fail, as an older backend. */
    var failRoundBatch = false

    var beforeManifest: suspend () -> Unit = {}
    var beforeTableRead: suspend (TableKey) -> Unit = {}
    var beforeSave: suspend (TableKey) -> Unit = {}

    fun seed(table: TableState, hands: List<TableHand> = syncHands()) {
        tables[TableKey(table.roundId, table.tableId)] = table to hands
    }

    fun summaries(): List<TournamentTable> = tables.values.map { (table, hands) ->
        TournamentTable(
            roundId = table.roundId,
            tableId = table.tableId,
            playerIds = table.playerIds,
            isCompleted = table.isCompleted,
            useTotalsOnly = table.useTotalsOnly,
            // Like the server: seats, scores, hands or a completed table count as progress.
            hasProgress = listOf(table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId).any { it.isNotBlank() } ||
                hands.any { it.handScore.isNotBlank() } ||
                table.isCompleted,
            version = table.version,
        )
    }

    /** Another user's save: the table changes and its version goes up. */
    fun otherUserSaves(roundId: Int, tableId: Int, east: String? = null, handScore: String? = null, isCompleted: Boolean? = null) {
        val key = TableKey(roundId, tableId)
        val (table, hands) = tables.getValue(key)
        tables[key] = table.copy(
            version = table.version + 1,
            playerEastId = east ?: table.playerEastId,
            isCompleted = isCompleted ?: table.isCompleted,
        ) to hands.map { if (it.handId == 1 && handScore != null) it.copy(handScore = handScore) else it }
    }

    override suspend fun listTournamentTables(
        tournamentId: String,
        roundId: Int?,
        refreshMode: RefreshMode,
    ): AppResult<List<TournamentTable>> {
        calls += "list ${roundId ?: "all"} $refreshMode"
        if (roundId in failTableLists) return AppResult.Failure(AppError.Network)
        return AppResult.Success(summaries().filter { roundId == null || it.roundId == roundId })
    }

    override suspend fun getTableWithHands(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
        refreshMode: RefreshMode,
    ): AppResult<Pair<TableState, List<TableHand>>> {
        val key = TableKey(roundId, tableId)
        calls += "get $roundId/$tableId $refreshMode"
        beforeTableRead(key)
        if (failTableReads > 0) {
            failTableReads--
            return AppResult.Failure(AppError.Network)
        }
        return tables[key]?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.Unexpected("Table not found"))
    }

    override suspend fun getAllTablesWithHands(
        tournamentId: String,
        refreshMode: RefreshMode,
    ): AppResult<List<Pair<TableState, List<TableHand>>>> {
        calls += "all $refreshMode"
        return AppResult.Success(tables.entries.sortedWith(compareBy({ it.key.roundId }, { it.key.tableId })).map { it.value })
    }

    override suspend fun saveTableState(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
        expectedVersion: Long,
        tablePatch: Map<String, Any?>,
        handPatches: Map<Int, Map<String, Any?>>,
    ): AppResult<Pair<TableState, List<TableHand>>> {
        val key = TableKey(roundId, tableId)
        calls += "save $roundId/$tableId v$expectedVersion"
        beforeSave(key)
        saveError?.let { return AppResult.Failure(it) }
        val (table, hands) = tables[key] ?: return AppResult.Failure(AppError.Unexpected("Table not found"))
        if (table.version != expectedVersion) {
            return AppResult.Failure(
                AppError.Conflict(
                    message = "This table changed on the server.",
                    expectedVersion = expectedVersion,
                    currentVersion = table.version,
                    currentTable = table.takeUnless { conflictWithoutTable },
                    currentHands = hands.takeUnless { conflictWithoutTable }.orEmpty(),
                ),
            )
        }
        val savedTable = table.copy(
            version = table.version + 1,
            playerEastId = tablePatch["playerEastId"] as? String ?: table.playerEastId,
            isCompleted = tablePatch["isCompleted"] as? Boolean ?: table.isCompleted,
        )
        val savedHands = hands.map { hand ->
            val patch = handPatches[hand.handId] ?: return@map hand
            hand.copy(
                handScore = patch["handScore"] as? String ?: hand.handScore,
                playerWinnerId = patch["playerWinnerId"] as? String ?: hand.playerWinnerId,
                isDone = patch["isDone"] as? Boolean ?: hand.isDone,
            )
        }
        tables[key] = savedTable to savedHands
        return AppResult.Success(savedTable to savedHands)
    }

    /** Makes every reset fail with this error. */
    var resetError: AppError? = null

    override suspend fun resetTable(
        tournamentId: String,
        roundId: Int,
        tableId: Int,
    ): AppResult<Pair<TableState, List<TableHand>>> {
        val key = TableKey(roundId, tableId)
        calls += "reset $roundId/$tableId"
        resetError?.let { return AppResult.Failure(it) }
        val (table, hands) = tables[key] ?: return AppResult.Failure(AppError.Unexpected("Table not found"))
        // Like the server: the players of the table stay, everything else is empty.
        val emptyTable = table.copy(
            version = table.version + 1,
            playerEastId = "",
            playerSouthId = "",
            playerWestId = "",
            playerNorthId = "",
            playerEastScore = "",
            playerSouthScore = "",
            playerWestScore = "",
            playerNorthScore = "",
            isCompleted = false,
            useTotalsOnly = false,
        )
        val emptyHands = syncHands(count = hands.size)
        tables[key] = emptyTable to emptyHands
        return AppResult.Success(emptyTable to emptyHands)
    }

    override suspend fun getTournamentManifest(tournamentId: String): AppResult<TournamentManifest> {
        calls += "manifest"
        beforeManifest()
        if (manifestFails) return AppResult.Failure(AppError.Network)
        return AppResult.Success(
            TournamentManifest(
                tablesRevision = tables.values.sumOf { it.first.version },
                tableVersions = tables.mapValues { it.value.first.version },
                playersRevision = playersRevision,
                emaPlayersRevision = emaPlayersRevision,
                tournamentsRevision = tournamentsRevision,
            ),
        )
    }

    var tournaments: List<Tournament> = emptyList()
    var players: List<TournamentPlayer> = emptyList()
    var rounds: List<TournamentRound> = listOf(TournamentRound(1))
    var countries: List<Country> = emptyList()

    /** The clocks of the rounds on the fake server, and its time. */
    var roundClocks: List<RoundClock> = emptyList()
    var serverNowMs: Long = 0
    val clockActions = mutableListOf<Pair<Int, RoundClockAction>>()

    /** Fails the clock requests with this error, for example [AppError.Network]. */
    var clockError: AppError? = null

    /** A failure of the list of tournaments. */
    var tournamentsError: AppError? = null

    /** A reset without force of a round with hands answers with a conflict, as the server does. */
    var roundsWithHands: Set<Int> = emptySet()

    override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> {
        calls += "round clocks"
        clockError?.let { return AppResult.Failure(it) }
        return AppResult.Success(RoundClocks(roundClocks, serverNowMs, roundControls))
    }

    /** The refusal of the server to a Play, such as a round before that is not closed. Null starts the round. */
    var startRefusal: ((roundId: Int, action: RoundClockAction.Start) -> AppError?)? = null

    /** While set, a clock action waits for it before the server answers, like a slow request. */
    var clockGate: kotlinx.coroutines.CompletableDeferred<Unit>? = null

    override suspend fun updateRoundClock(tournamentId: String, roundId: Int, action: RoundClockAction): AppResult<RoundClocks> {
        clockGate?.await()
        clockError?.let { return AppResult.Failure(it) }
        if (action is RoundClockAction.Start) startRefusal?.invoke(roundId, action)?.let { return AppResult.Failure(it) }
        clockActions += roundId to action
        val current = roundClocks.firstOrNull { it.roundId == roundId }
        val duration = tournaments.firstOrNull { it.id == tournamentId }?.matchDurationMinutes ?: 120
        val updated: RoundClock? = when (action) {
            is RoundClockAction.Start -> current ?: RoundClock(roundId, serverNowMs - action.agoSeconds * 1000)
            is RoundClockAction.Pause -> current?.let { if (it.isPaused) it else it.copy(pausedAtMs = serverNowMs - action.agoSeconds * 1000) }
            is RoundClockAction.Resume -> current?.let { clock ->
                clock.pausedAtMs?.let { clock.copy(pausedAtMs = null, pausedMs = clock.pausedMs + serverNowMs - action.agoSeconds * 1000 - it) } ?: clock
            }
            is RoundClockAction.Reset -> {
                if (!action.force && roundId in roundsWithHands) return AppResult.Failure(AppError.Conflict(ROUND_HAS_HANDS))
                null
            }
            is RoundClockAction.SetRemaining -> current?.let {
                it.copy(adjustMs = it.elapsedMs(serverNowMs) + action.remainingSeconds * 1000 - duration * 60_000L)
            }
            RoundClockAction.Stop -> current?.stoppedAt(serverNowMs, duration, extraMs = 0)
        }
        roundClocks = (roundClocks.filter { it.roundId != roundId } + listOfNotNull(updated)).sortedBy { it.roundId }
        return AppResult.Success(RoundClocks(roundClocks, serverNowMs, roundControls))
    }

    val completedTableRequests = mutableListOf<List<TableKey>>()

    /** Runs inside each close of tables, before the tables change: a test can hold the close there. */
    var beforeCompleteTables: suspend () -> Unit = {}

    override suspend fun completeTables(tournamentId: String, tables: List<TableKey>): AppResult<Int> {
        clockError?.let { return AppResult.Failure(it) }
        completedTableRequests += tables
        beforeCompleteTables()
        var completed = 0
        tables.forEach { key ->
            this.tables[key]?.takeIf { (table, _) -> !table.isCompleted }?.let { (table, hands) ->
                // Like the server, a change of the mark is a new version of the table.
                this.tables[key] = table.copy(isCompleted = true, version = table.version + 1) to hands
                completed += 1
            }
        }
        return AppResult.Success(completed)
    }

    var roundControls: List<RoundControl> = emptyList()

    /** Tables with every hand done: the server refuses to open them, as the real one does. */
    var tablesWithAllHands: Set<Int> = emptySet()
    val controlChanges = mutableListOf<Pair<Int, RoundControlChange>>()

    override suspend fun updateRoundControl(tournamentId: String, roundId: Int, change: RoundControlChange): AppResult<RoundClocks> {
        clockError?.let { return AppResult.Failure(it) }
        if (change.reopenTables.any { it in tablesWithAllHands }) return AppResult.Failure(AppError.Conflict(TABLE_HAS_ALL_HANDS))
        controlChanges += roundId to change
        val current = roundControls.of(roundId)
        val tables = change.table?.let { (tableId, mode) ->
            if (mode == ControlMode.AUTO) current.tables - tableId else current.tables + (tableId to mode)
        } ?: current.tables
        val updated = current.copy(hands = change.hands ?: current.hands, seats = change.seats ?: current.seats, tables = tables)
        roundControls = (roundControls.filter { it.roundId != roundId } + updated).filter { it.isManual }.sortedBy { it.roundId }
        change.reopenTables.forEach { tableId ->
            val key = TableKey(roundId, tableId)
            this.tables[key]?.let { (table, hands) -> this.tables[key] = table.copy(isCompleted = false, version = table.version + 1) to hands }
        }
        change.completeTables.forEach { tableId ->
            val key = TableKey(roundId, tableId)
            this.tables[key]?.let { (table, hands) -> this.tables[key] = table.copy(isCompleted = true, version = table.version + 1) to hands }
        }
        return AppResult.Success(RoundClocks(roundClocks, serverNowMs, roundControls))
    }

    override suspend fun listTournaments(refreshMode: RefreshMode): AppResult<List<Tournament>> {
        calls += "tournaments $refreshMode"
        tournamentsError?.let { return AppResult.Failure(it) }
        return AppResult.Success(tournaments)
    }

    override suspend fun createTournament(request: CreateTournamentRequest) = unusedFakeResult<Tournament>()

    override suspend fun renameTournament(tournamentId: String, name: String) = writeResult(Unit)
    override suspend fun setTournamentPoster(tournamentId: String, contentType: String, bytes: ByteArray) = writeResult("https://example.test/poster.png")
    override suspend fun removeTournamentPoster(tournamentId: String) = writeResult(Unit)

    override suspend fun setResultsRevealed(tournamentId: String, revealed: Boolean) = writeResult(Unit)
    override suspend fun setHideResultsFromRound(tournamentId: String, round: Int) = writeResult(Unit)

    override suspend fun updateTournamentSettings(
        tournamentId: String,
        name: String,
        shortName: String,
        organizerIds: List<String>?,
        eventStartDate: String,
        eventEndDate: String,
        hostCountry: String,
        hostCity: String,
        venue: TournamentVenue,
        roundSchedules: List<TournamentRoundSchedule>,
        agendaItems: List<TournamentAgendaItem>,
        countBestHands: Boolean?,
        countChickenHands: Boolean?,
        matchDurationMinutes: Int?,
        matchEndMode: MatchEndMode?,
        matchExtraMinutes: Int?,
        timeZone: String?,
        isPublic: Boolean?,
        showTableDiffs: Boolean?,
        hideResultsFromRound: Int?,
        countBestTableScores: Boolean?,
        countBestHandScores: Boolean?,
        prizes: List<TournamentPrize>?,
    ): AppResult<Tournament> {
        savedIsPublic = isPublic
        savedHideResultsFromRound = hideResultsFromRound
        savedPrizes = prizes
        return writeResult(Tournament(id = tournamentId, name = name, isTeams = false, numPlayers = 0, numRounds = 0, isPublic = isPublic ?: true))
    }

    override suspend fun generateTournamentIdCards(tournamentId: String, sheet: IdCardSheetLayout?) = writeResult(ByteArray(0))
    override suspend fun generateIdCardProof(request: IdCardProofRequest) = writeResult(ByteArray(0))
    override suspend fun listIdCardStaffCandidates(tournamentId: String): AppResult<List<IdCardStaffCandidate>> = AppResult.Success(emptyList())
    override suspend fun loadIdCardStaffNames(tournamentId: String): AppResult<List<String>> = AppResult.Success(emptyList<String>())
    override suspend fun saveIdCardStaffNames(tournamentId: String, names: List<String>): AppResult<List<String>> = writeResult(names)
    override suspend fun generateTournamentIdList(tournamentId: String) = writeResult(ByteArray(0))
    override suspend fun generateTableQrCodes(tournamentId: String, perSheet: Int) = writeResult(ByteArray(0))
    override suspend fun generateScoreSheets(tournamentId: String, perTable: Boolean, emaLogo: Boolean) = writeResult(ByteArray(0))
    override suspend fun generateEmaReport(tournamentId: String, rankings: List<PlayerRanking>) = writeResult(ByteArray(0))
    override suspend fun deleteTournament(tournamentId: String) = unusedFakeResult<Unit>()

    override suspend fun listTournamentMembers(tournamentId: String, refreshMode: RefreshMode) = unusedFakeResult<List<TournamentMember>>()
    override suspend fun upsertTournamentMember(tournamentId: String, uid: String) = unusedFakeResult<Unit>()
    override suspend fun removeTournamentMember(tournamentId: String, uid: String) = unusedFakeResult<Unit>()

    override suspend fun listTournamentPlayers(tournamentId: String, refreshMode: RefreshMode): AppResult<List<TournamentPlayer>> {
        calls += "players $refreshMode"
        if (failPlayers) return AppResult.Failure(AppError.Network)
        return AppResult.Success(players)
    }
    override suspend fun listTournamentTeams(tournamentId: String, refreshMode: RefreshMode): AppResult<List<TournamentTeam>> = if (failTeams) AppResult.Failure(AppError.Network) else AppResult.Success(teams)

    /** Makes the list of teams fail. */
    var failTeams = false

    /** The teams that [listTournamentTeams] gives. */
    var teams: List<TournamentTeam> = emptyList()

    /** The last change of the number of players that reached the server. */
    var playerCountRequest: PlayerCountChangeRequest? = null

    /** Makes the change of the number of players fail with this error. */
    var playerCountError: AppError? = null

    /** The emails of the change: how many were sent, and who got none. */
    var playerCountEmails: PlayerCountOutcome = PlayerCountOutcome(Tournament(id = "", name = "", isTeams = false, numPlayers = 0, numRounds = 0))

    override suspend fun changePlayerCount(request: PlayerCountChangeRequest): AppResult<PlayerCountOutcome> {
        calls += "playerCount ${request.players.size}"
        playerCountError?.let { return AppResult.Failure(it) }
        playerCountRequest = request
        val tournament = Tournament(id = request.tournamentId, name = "Open", isTeams = false, numPlayers = request.players.size, numRounds = 1, numTries = request.numTries)
        return writeResult(playerCountEmails.copy(tournament = tournament))
    }

    /** The writes of players and teams, as "assign 3 10000001", "substitution 3 LATE 2" or "team 1 Aces [a, b]". */
    val writes = mutableListOf<String>()

    override suspend fun updateTournamentTeam(tournamentId: String, teamId: Int, name: String, emaIds: List<String?>) = writeResult(Unit).also { writes += "team $teamId $name $emaIds" }
    override suspend fun listCountries(refreshMode: RefreshMode): AppResult<List<Country>> = AppResult.Success(countries)
    override suspend fun resolveVenueLink(url: String): AppResult<ResolvedVenueLink> = AppResult.Success(ResolvedVenueLink(url, null))

    override suspend fun assignTournamentPlayer(
        tournamentId: String,
        tournamentPlayerId: Int,
        emaId: String?,
    ) = writeResult(Unit).also { writes += "assign $tournamentPlayerId $emaId" }

    override suspend fun setPlayerSubstitution(tournamentId: String, tournamentPlayerId: Int, substitution: PlayerSubstitution?) = writeResult(Unit).also {
        writes += "substitution $tournamentPlayerId " +
            (substitution?.let { "${it.reason} ${it.fromRound}${if (it.duringSession) " during" else ""}" } ?: "none")
    }

    private fun <T> writeResult(value: T): AppResult<T> = if (writesSucceed) AppResult.Success(value) else unusedFakeResult()

    override suspend fun listTournamentRounds(tournamentId: String, refreshMode: RefreshMode): AppResult<List<TournamentRound>> = if (failRounds) AppResult.Failure(AppError.Network) else AppResult.Success(rounds)

    override suspend fun getRoundTablesWithHands(
        tournamentId: String,
        roundId: Int,
        refreshMode: RefreshMode,
    ): AppResult<List<Pair<TableState, List<TableHand>>>> {
        calls += "round $roundId $refreshMode"
        if (failRoundBatch) return AppResult.Failure(AppError.Network)
        return AppResult.Success(
            tables.entries.filter { it.key.roundId == roundId }.sortedBy { it.key.tableId }.map { it.value },
        )
    }
}

internal class NoPlayersRepository : PlayerRepository {
    override suspend fun listPlayers(refreshMode: RefreshMode) = AppResult.Success(emptyList<Player>())
    override suspend fun createPlayer(player: Player): AppResult<Player> = error("unused")
    override suspend fun updatePlayer(previousEmaId: String, player: Player): AppResult<Unit> = error("unused")
    override suspend fun updatePlayerPhoto(emaId: String, contentType: String, bytes: ByteArray): AppResult<Player> = error("unused")
    override suspend fun deleteEmaPlayers(emaIds: List<String>): AppResult<List<com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult>> = error("unused")
    override suspend fun tournamentsOfEmaPlayers(emaIds: List<String>): AppResult<List<com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerTournaments>> = error("unused")
}

private fun <T> unusedFakeResult(): AppResult<T> = AppResult.Failure(AppError.Unexpected("Unused test repository method"))
