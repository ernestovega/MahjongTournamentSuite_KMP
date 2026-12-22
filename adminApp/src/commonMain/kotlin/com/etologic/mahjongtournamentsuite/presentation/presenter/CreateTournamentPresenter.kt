package com.etologic.mahjongtournamentsuite.presentation.presenter

import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.track
import com.etologic.mahjongtournamentsuite.domain.telemetry.trackAction
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.data.platform.platformCpuCount
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ResolvedVenueLink
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.CreateTournamentRequest
import com.etologic.mahjongtournamentsuite.domain.model.MatchEndMode
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAgendaItem
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPrize
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRoundSchedule
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.usecase.DrawTournamentScheduleUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.TournamentScheduleCalcProgress
import kotlinx.coroutines.ensureActive
import kotlin.math.roundToInt
import kotlin.coroutines.coroutineContext

class CreateTournamentPresenter(
    private val tournamentRepository: TournamentRepository,
    private val logger: Logger,
    private val generateSchedule: DrawTournamentScheduleUseCase,
    private val telemetry: Telemetry = NoTelemetry,
    private val adminRepository: AdminRepository? = null,
) {
    /** The clubs and federations that can organize the new tournament. */
    suspend fun loadOrganizations(): AppResult<List<Organization>> = adminRepository?.listOrganizations() ?: AppResult.Success(emptyList())

    suspend fun loadCountries(): AppResult<List<Country>> = tournamentRepository.listCountries()

    suspend fun resolveVenueLink(url: String): AppResult<ResolvedVenueLink> = tournamentRepository.resolveVenueLink(url)

    enum class ComputeMode {
        LIGHT,
        HEAVY,
    }

    data class Progress(
        val phase: Phase,
        val runningTries: Int,
        val tried: Long,
        val maxConcurrency: Int,
        /** True while the second way to draw runs, after the first one took too long. */
        val backup: Boolean = false,
    )

    enum class Phase {
        CALCULATING,
        CREATING,
    }

    suspend fun createTournament(
        name: String,
        shortName: String,
        organizerIds: List<String>,
        eventStartDate: String,
        eventEndDate: String,
        hostCountry: String,
        hostCity: String,
        venue: TournamentVenue,
        isTeams: Boolean,
        countBestHands: Boolean,
        countChickenHands: Boolean,
        countBestTableScores: Boolean = false,
        countBestHandScores: Boolean = false,
        prizes: List<TournamentPrize>? = null,
        numPlayers: Int,
        numRounds: Int,
        roundSchedules: List<TournamentRoundSchedule>,
        agendaItems: List<TournamentAgendaItem>,
        matchDurationMinutes: Int,
        matchEndMode: MatchEndMode,
        matchExtraMinutes: Int,
        timeZone: String,
        computeMode: ComputeMode,
        onProgress: (Progress) -> Unit,
        registration: RegistrationSettings? = null,
    ): AppResult<Tournament> {
        if (registration != null) {
            // A tournament with registrations has no players and no draw yet: the draw comes when they close.
            onProgress(Progress(phase = Phase.CREATING, runningTries = 0, tried = 0, maxConcurrency = 1))
            return tournamentRepository.createTournament(
                CreateTournamentRequest(
                    name = name,
                    eventStartDate = eventStartDate,
                    eventEndDate = eventEndDate,
                    isTeams = isTeams,
                    countBestHands = countBestHands,
                    countChickenHands = countChickenHands,
                    countBestTableScores = countBestTableScores,
                    countBestHandScores = countBestHandScores,
                    prizes = prizes,
                    numPlayers = 0,
                    numRounds = numRounds,
                    numTries = 0,
                    players = emptyList(),
                    tables = emptyList(),
                    shortName = shortName,
                    organizerIds = organizerIds,
                    hostCountry = hostCountry,
                    hostCity = hostCity,
                    venue = venue,
                    roundSchedules = roundSchedules,
                    agendaItems = agendaItems,
                    matchDurationMinutes = matchDurationMinutes,
                    matchEndMode = matchEndMode,
                    matchExtraMinutes = matchExtraMinutes,
                    timeZone = timeZone,
                    registration = registration,
                ),
            ).track(
                telemetry,
                TelemetryEvent.TOURNAMENT_CREATED,
                mapOf(TelemetryParam.PLAYERS to 0, TelemetryParam.ROUNDS to numRounds, TelemetryParam.IS_TEAMS to isTeams),
            ).trackPrizes(prizes)
        }
        logger.i { "Calculating tournament schedule." }

        val cpuCount = platformCpuCount().coerceAtLeast(1)
        val maxConcurrency = calculateMaxConcurrency(
            cpuCount = cpuCount,
            computeMode = computeMode,
            numPlayers = numPlayers,
            numRounds = numRounds,
        )

        fun emit(progress: TournamentScheduleCalcProgress) {
            onProgress(
                Progress(
                    phase = Phase.CALCULATING,
                    runningTries = progress.runningTries,
                    tried = progress.tried,
                    maxConcurrency = progress.maxConcurrency,
                    backup = progress.backup,
                ),
            )
        }

        val schedule = generateSchedule(
            numPlayers = numPlayers,
            numRounds = numRounds,
            isTeams = isTeams,
            maxConcurrency = maxConcurrency,
            onProgress = ::emit,
        ) ?: return AppResult.Failure(
            AppError.Unexpected(
                "Unable to generate rounds/tables locally with the current constraints. Try fewer rounds/players and retry.",
            ),
        )

        coroutineContext.ensureActive()

        onProgress(
            Progress(
                phase = Phase.CREATING,
                runningTries = 0,
                tried = schedule.triesUsed,
                maxConcurrency = 1,
            ),
        )

        val shouldAttemptRecovery = (numPlayers.toLong() * numRounds.toLong()) >= 1_000L
        val tournamentsBeforeIds: Set<String>? = if (shouldAttemptRecovery) {
            when (val before = tournamentRepository.listTournaments()) {
                is AppResult.Success -> before.value.mapTo(mutableSetOf()) { it.id }
                is AppResult.Failure -> null
            }
        } else {
            null
        }

        val createdParams = mapOf(
            TelemetryParam.PLAYERS to numPlayers,
            TelemetryParam.ROUNDS to numRounds,
            TelemetryParam.IS_TEAMS to isTeams,
        )
        logger.i { "Creating tournament on backend." }
        val result = tournamentRepository.createTournament(
            CreateTournamentRequest(
                name = name,
                eventStartDate = eventStartDate,
                eventEndDate = eventEndDate,
                isTeams = isTeams,
                countBestHands = countBestHands,
                countChickenHands = countChickenHands,
                countBestTableScores = countBestTableScores,
                countBestHandScores = countBestHandScores,
                prizes = prizes,
                numPlayers = numPlayers,
                numRounds = numRounds,
                numTries = schedule.triesUsed,
                players = schedule.players,
                tables = schedule.tables,
                shortName = shortName,
                organizerIds = organizerIds,
                hostCountry = hostCountry,
                hostCity = hostCity,
                venue = venue,
                roundSchedules = roundSchedules,
                agendaItems = agendaItems,
                matchDurationMinutes = matchDurationMinutes,
                matchEndMode = matchEndMode,
                matchExtraMinutes = matchExtraMinutes,
                timeZone = timeZone,
            ),
        )

        if (result is AppResult.Failure && tournamentsBeforeIds != null && result.error.isConnectionDropHint()) {
            when (val after = tournamentRepository.listTournaments()) {
                is AppResult.Success -> {
                    val candidates = after.value.filter { t ->
                        t.id !in tournamentsBeforeIds &&
                            t.name == name &&
                            t.isTeams == isTeams &&
                            t.numPlayers == numPlayers &&
                            t.numRounds == numRounds
                    }
                    if (candidates.size == 1) {
                        logger.w { "Create tournament failed with connection drop, but tournament is visible after retry. Treating as success." }
                        return AppResult.Success(candidates.single()).track(telemetry, TelemetryEvent.TOURNAMENT_CREATED, createdParams).trackPrizes(prizes)
                    }
                }

                is AppResult.Failure -> Unit
            }
        }

        return result.track(telemetry, TelemetryEvent.TOURNAMENT_CREATED, createdParams).trackPrizes(prizes)
    }

    /** A tournament created with its prizes counts as a change of the prizes too (Ernesto, 22-dic-2026). */
    private fun <T> AppResult<T>.trackPrizes(prizes: List<TournamentPrize>?): AppResult<T> = if (this is AppResult.Success && !prizes.isNullOrEmpty()) trackAction(telemetry, TelemetryAction.PRIZES_UPDATED) else this

    private fun calculateMaxConcurrency(
        cpuCount: Int,
        computeMode: ComputeMode,
        numPlayers: Int,
        numRounds: Int,
    ): Int {
        if (cpuCount <= 1) return 1

        // Per-try cost grows strongly with the number of players (more tables, more constraints, more allocations).
        // Scale concurrency down for larger player counts to reduce memory/GC pressure.
        val workUnits = numPlayers.toLong().coerceAtLeast(1).toDouble()
        val baseline = 60.0 // default UI value

        val heavyBase = (cpuCount * 20).toDouble()
        val scale = (baseline / workUnits).coerceIn(0.15, 1.0)
        val heavyScaled = (heavyBase * scale).roundToInt()

        return when (computeMode) {
            ComputeMode.LIGHT -> (cpuCount / 2).coerceAtLeast(1).coerceAtMost(32)
            ComputeMode.HEAVY -> heavyScaled.coerceAtLeast(cpuCount).coerceAtMost(2000)
        }
    }
}

private fun AppError.isConnectionDropHint(): Boolean {
    val msg = (this as? AppError.Unexpected)?.message?.trim().orEmpty()
    return msg.contains("connection dropped", ignoreCase = true) ||
        msg.contains("prematurely closed", ignoreCase = true) ||
        msg.contains("failed to parse http response", ignoreCase = true)
}
