package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.cacheFirst
import com.etologic.mahjongtournamentsuite.presentation.components.PullToRefresh
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** Where a tournament is in time, as the checks for changes see it. */
internal enum class PollPhase { NOT_STARTED, ONGOING, FINISHED }

/**
 * The phase of the tournament at [now], the local time of the venue.
 * A completed tournament is finished. Without valid dates, the tournament counts as ongoing, so no change is missed.
 */
internal fun Tournament.pollPhase(now: LocalDateTime): PollPhase {
    if (isCompleted) return PollPhase.FINISHED
    val start = eventStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return PollPhase.ONGOING
    val end = eventEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: start
    return when {
        now.date < start -> PollPhase.NOT_STARTED
        now.date > end -> PollPhase.FINISHED
        else -> PollPhase.ONGOING
    }
}

/** How often the player app asks the server for changes. Fewer checks when nothing can change, more during play. */
internal object PollSchedule {
    val NOT_STARTED: Duration = 1.minutes
    val ONGOING: Duration = 15.seconds
    val TABLE_IN_PLAY: Duration = 5.seconds

    /** The own table of a player while its round is played: the hand of the scorer shows on the other phones soon. */
    val OWN_TABLE_IN_PLAY: Duration = 2.seconds

    /** Before the first answer, a failed load is tried again at this interval. */
    val UNKNOWN: Duration = ONGOING

    /** The list of tournaments checks at a slow pace, also when nothing is being played, so a long open screen stays current. */
    val LIST_IDLE: Duration = 5.minutes

    /** The list checks more often while a tournament of it is being played, because its places and status change. */
    val LIST_ONGOING: Duration = 1.minutes

    /**
     * The time until the next check of the list of tournaments. The list never stops checking while it is on screen.
     * Only a tournament with dates counts as ongoing here, so a tournament without dates does not speed up the list.
     */
    fun listDelay(tournaments: List<Tournament>?, now: LocalDateTime): Duration = when {
        tournaments == null -> UNKNOWN
        tournaments.any { it.eventStartDate != null && it.pollPhase(now) == PollPhase.ONGOING } -> LIST_ONGOING
        else -> LIST_IDLE
    }

    /** A finished tournament still checks, slowly, so a late correction of the organizer shows. */
    val FINISHED: Duration = 5.minutes

    /**
     * The time until the next check of a screen of [tournament]. Every screen of an ongoing tournament checks every
     * [ONGOING]. A player of the tournament ([playsHere]) checks every [TABLE_IN_PLAY] on all its screens while a round
     * is being played, including the extra time to finish the hand and the wait for the starting gong.
     * [tableRoundId] is the round of the table on screen, null on the other screens: that table checks every
     * [TABLE_IN_PLAY] during its round for everyone, so the hand buttons appear soon after the Play. The player's own
     * table ([ownTable]) checks every [OWN_TABLE_IN_PLAY] during its round, so a hand reaches the other phones soon.
     * A completed table ([tableCompleted]: all its hands played, or closed by the organizer) has nothing more to play:
     * it checks every [ONGOING] also while its round goes on, so a late correction of the editor still shows.
     * A return from the background always checks at once, whatever this says.
     */
    fun nextDelay(
        tournament: Tournament?,
        tableRoundId: Int?,
        now: LocalDateTime,
        playsHere: Boolean = false,
        ownTable: Boolean = false,
        tableCompleted: Boolean = false,
    ): Duration {
        if (tournament == null) return UNKNOWN
        return when (tournament.pollPhase(now)) {
            PollPhase.FINISHED -> FINISHED
            PollPhase.NOT_STARTED -> NOT_STARTED
            PollPhase.ONGOING -> {
                val inPlay = when {
                    tableRoundId != null -> tournament.roundIsInPlay(tableRoundId, now)
                    playsHere -> (1..tournament.numRounds).any { tournament.roundIsInPlay(it, now) }
                    else -> false
                }
                when {
                    !inPlay -> ONGOING
                    tableCompleted && tableRoundId != null -> ONGOING
                    ownTable && tableRoundId != null -> OWN_TABLE_IN_PLAY
                    else -> TABLE_IN_PLAY
                }
            }
        }
    }

    /** True while the matches of the round are played, in their extra time, and while its tables wait for the starting gong. */
    private fun Tournament.roundIsInPlay(roundId: Int, now: LocalDateTime): Boolean {
        val phase = matchPhase(roundId, now)
        if (phase == MatchPhase.PLAYING || phase == MatchPhase.EXTRA_TIME) return true
        return phase == MatchPhase.NOT_STARTED && seatingIsOpen(roundId, now)
    }
}

/**
 * The checks of a screen, until the screen closes. [isStarted] is true while the app is in the foreground.
 * - Nothing is checked in the background. The return to the foreground checks at once.
 * - Only the first check uses [RefreshMode.FORCE], and only when [forceFirst] is true (a manual reload).
 * - Otherwise the first read uses [cacheFirst]: what the device holds shows at once, and the check follows at once
 *   when some of it did not come from the server.
 * - [nextDelay] is read after each answer. Null waits until the app goes to the background and comes back.
 * - A pull of the list ([refresh]) ends the wait and reads everything again with [RefreshMode.FORCE]. Its indicator
 *   stays until that check answers.
 */
internal suspend fun <T> pollForChanges(
    isStarted: Flow<Boolean>,
    forceFirst: Boolean,
    load: suspend (RefreshMode) -> AppResult<T>,
    nextDelay: () -> Duration?,
    refresh: ManualRefresh? = null,
    onResult: suspend (AppResult<T>) -> Unit,
): Nothing {
    var forceNext = forceFirst
    var pulled = false
    // The first read shows at once what the device holds, also when it is old, so a screen that opens again does not
    // wait for the server. When some of it came from the device, the check for changes follows right away.
    var skipCheck = false
    try {
        if (!forceFirst) {
            isStarted.first { it }
            val quick = cacheFirst { load(RefreshMode.IF_CHANGED) }
            onResult(quick.value)
            // All of it came from the server, so it is as new as a check.
            skipCheck = !quick.usedCache
        }
        while (true) {
            if (!skipCheck) {
                isStarted.first { it }
                val mode = if (forceNext) RefreshMode.FORCE else RefreshMode.IF_CHANGED
                forceNext = false
                onResult(load(mode))
                if (pulled) refresh?.done()
            }
            skipCheck = false
            // Going to the background ends the wait, so the return checks at once. The wait counts with delay and not
            // with withTimeout: in the Compose UI tests the test clock moves delay, while withTimeout keeps the real time.
            val wait = nextDelay()
            pulled = merge(
                if (wait == null) {
                    emptyFlow()
                } else {
                    flow {
                        delay(wait)
                        emit(false)
                    }
                },
                isStarted.filter { !it }.map { false },
                refresh?.requests?.receiveAsFlow()?.map { true } ?: emptyFlow(),
            ).first()
            if (pulled) forceNext = true
        }
    } finally {
        // A screen that closes or starts its checks again leaves no indicator behind.
        refresh?.done()
    }
}

/**
 * The pull to refresh of a screen that checks for changes with [pollForChanges]: a pull starts the next check at
 * once, and [isRefreshing] stays true until it answers.
 */
@Stable
internal class ManualRefresh {
    var isRefreshing by mutableStateOf(false)
        private set
    internal val requests = Channel<Unit>(Channel.CONFLATED)

    fun request() {
        if (isRefreshing) return
        isRefreshing = true
        requests.trySend(Unit)
    }

    internal fun done() {
        isRefreshing = false
    }

    val pullToRefresh: PullToRefresh get() = PullToRefresh(isRefreshing, ::request)
}

@Composable
internal fun rememberManualRefresh(key: Any? = Unit): ManualRefresh = remember(key) { ManualRefresh() }
