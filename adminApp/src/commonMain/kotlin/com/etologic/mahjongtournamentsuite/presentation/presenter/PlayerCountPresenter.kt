package com.etologic.mahjongtournamentsuite.presentation.presenter

import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.data.platform.platformCpuCount
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountChangeRequest
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.NoTelemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.trackAction
import com.etologic.mahjongtournamentsuite.domain.usecase.DrawTournamentScheduleUseCase
import com.etologic.mahjongtournamentsuite.domain.usecase.TournamentScheduleCalcProgress

/** One slot of the tournament as the dialog lists it: its number, the name to show and its team. */
data class PlayerCountSlot(val id: Int, val name: String, val emaId: String?, val team: Int)

/** One person of the waiting list of the registrations, in the order of the list. */
data class PlayerCountWaiting(val emaId: String, val name: String, val position: Int)

/**
 * What the screen needs: the slots of the people who still play, the teams and, with registrations, the waiting list.
 * During the tournament, [firstRoundToDraw] is the first round drawn again and [played] the tables of the rounds
 * before it.
 */
data class PlayerCountData(
    val slots: List<PlayerCountSlot>,
    val teams: List<TournamentTeam>,
    val waiting: List<PlayerCountWaiting>,
    val firstRoundToDraw: Int = 1,
    val played: List<TournamentTable> = emptyList(),
) {
    /** True when some round already has data: people only leave, and the rounds from [firstRoundToDraw] are drawn again. */
    val duringTournament: Boolean get() = PlayerCountRules.isDuringTournament(firstRoundToDraw)
}

/**
 * Changes the number of players of a tournament (docs/player-count-change.md). Before the first hand the app computes
 * the tables of every round for the new number, as Create tournament does. During the tournament it computes the rounds
 * left, without repeating the rivals of the rounds played. The server keeps the people who stay, with their numbers.
 */
class PlayerCountPresenter(
    private val tournamentRepository: TournamentRepository,
    private val playerRepository: PlayerRepository,
    private val registrationRepository: RegistrationRepository,
    private val generateSchedule: DrawTournamentScheduleUseCase,
    private val logger: Logger,
    private val telemetry: Telemetry = NoTelemetry,
) {
    suspend fun load(tournament: Tournament): AppResult<PlayerCountData> {
        val allSlots = when (val result = tournamentRepository.listTournamentPlayers(tournament.id, RefreshMode.FORCE)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        // The people who left before are not part of a new change.
        val slots = allSlots.filter { it.withdrawal == null }
        val tables = when (val result = tournamentRepository.listTournamentTables(tournament.id, refreshMode = RefreshMode.FORCE)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        val firstRound = PlayerCountRules.firstRoundToDraw(tables)
        val teams = if (tournament.isTeams) {
            when (val result = tournamentRepository.listTournamentTeams(tournament.id, RefreshMode.FORCE)) {
                is AppResult.Success -> result.value
                is AppResult.Failure -> return result
            }
        } else {
            emptyList()
        }
        // The names of the EMA players come from the registry. Without it, the slot name is enough.
        val registry = (playerRepository.listPlayers(RefreshMode.IF_CHANGED) as? AppResult.Success)?.value.orEmpty().associateBy { it.emaId }
        val waiting = if (tournament.registration != null) {
            when (val result = registrationRepository.loadAdminList(tournament.id)) {
                is AppResult.Success -> result.value.registrations
                    .filter { it.status == RegistrationStatus.WAITING }
                    .sortedBy { it.position }
                    .map { PlayerCountWaiting(it.emaId, it.name.ifBlank { it.emaId }, it.position) }
                is AppResult.Failure -> return result
            }
        } else {
            emptyList()
        }
        return AppResult.Success(
            PlayerCountData(
                slots = slots.sortedBy { it.id }.map { slot ->
                    val name = slot.displayName ?: slot.assignedEmaId?.let { registry[it]?.displayName } ?: slot.name
                    PlayerCountSlot(slot.id, name, slot.assignedEmaId, slot.team)
                },
                teams = teams.sortedBy { it.id },
                waiting = waiting,
                firstRoundToDraw = firstRound,
                played = tables.filter { it.roundId < firstRound },
            ),
        )
    }

    /**
     * Computes the new draw for [target] players and sends it with the choice of the organizer. The people who stay keep
     * their numbers ([slots] are the current ones), and the new places take the numbers after the highest one.
     */
    suspend fun change(
        tournament: Tournament,
        slots: List<PlayerCountSlot>,
        target: Int,
        removedSlotIds: List<Int>,
        waitingEmaIds: List<String>,
        /** With teams, the people who stay and change team to complete one (the step Teams): slot to new team. */
        teamMoves: Map<Int, Int> = emptyMap(),
        /** During the tournament: the first round drawn again and the tables before it. Null before the first hand. */
        during: PlayerCountDuring? = null,
        onProgress: (TournamentScheduleCalcProgress) -> Unit,
    ): AppResult<PlayerCountOutcome> {
        if (!PlayerCountRules.isValidTarget(tournament.numPlayers, target)) {
            return AppResult.Failure(AppError.Registration(RegistrationErrorCode.BAD_PLAYER_COUNT, listOf(target.toString())))
        }
        logger.i { "Calculating a new draw for $target players instead of ${tournament.numPlayers}." }
        val targets = PlayerCountRules.targetSlots(
            current = slots.map { TournamentPlayer(id = it.id, name = "", team = it.team) },
            removedSlotIds = removedSlotIds,
            target = target,
            isTeams = tournament.isTeams,
            teamMoves = teamMoves,
        )
        val maxConcurrency = (platformCpuCount() / 2).coerceIn(1, 32)
        // With teams, the teams that lost someone are completed in the step Teams (Ernesto, 24-nov).
        val schedule = if (during == null) {
            generateSchedule.onSlots(
                slots = targets,
                numRounds = tournament.numRounds,
                isTeams = tournament.isTeams,
                maxConcurrency = maxConcurrency,
                onProgress = onProgress,
            )
        } else {
            // During the tournament only the rounds left are drawn, without repeating the rivals of the rounds played.
            generateSchedule.roundsLeft(
                slots = targets,
                played = during.played,
                fromRound = during.fromRound,
                numRounds = tournament.numRounds,
                isTeams = tournament.isTeams,
                maxConcurrency = maxConcurrency,
                onProgress = onProgress,
            )
        } ?: return AppResult.Failure(AppError.Unexpected("Unable to generate rounds/tables locally with the current constraints."))
        val changed = tournamentRepository.changePlayerCount(
            PlayerCountChangeRequest(
                tournamentId = tournament.id,
                numTries = schedule.triesUsed,
                players = schedule.players,
                tables = schedule.tables,
                removedSlotIds = removedSlotIds,
                waitingEmaIds = waitingEmaIds,
                fromRound = during?.fromRound,
                keepResults = during?.keepResults ?: true,
                teamPointsByRound = during?.teamPointsByRound ?: true,
                sendEmails = during?.sendEmails ?: false,
            ),
        ).trackAction(telemetry, if (during == null) TelemetryAction.PLAYER_COUNT_CHANGED else TelemetryAction.PLAYERS_LEFT)
        return when (changed) {
            is AppResult.Success -> AppResult.Success(changed.value.copy(extraMeetings = schedule.extraMeetings))
            is AppResult.Failure -> changed
        }
    }
}

/**
 * The choice of a change during the tournament: the first round drawn again ([PlayerCountData.firstRoundToDraw]), the
 * tables played before it, and what the head referee chose for the points.
 */
data class PlayerCountDuring(
    val fromRound: Int,
    val played: List<TournamentTable>,
    /** The rounds played by the people who leave still count; false: 0 in every round. */
    val keepResults: Boolean = true,
    /** With teams, the points of a person who changes team go to the team of each round; false: all to the new team. */
    val teamPointsByRound: Boolean = true,
    /** Emails to the people who stay and the people who leave (Ernesto, 1-dic: offered, never forced). */
    val sendEmails: Boolean = false,
) {
    companion object {
        /** The choice for [data], or null before the first hand. */
        fun of(data: PlayerCountData, keepResults: Boolean, teamPointsByRound: Boolean, sendEmails: Boolean = false): PlayerCountDuring? = if (!data.duringTournament) null else PlayerCountDuring(data.firstRoundToDraw, data.played, keepResults, teamPointsByRound, sendEmails)
    }
}
