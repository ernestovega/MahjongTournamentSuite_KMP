package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.isCacheFirst
import com.etologic.mahjongtournamentsuite.domain.repository.noteCachedRead
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The loop of checks of the player screens: when they ask the server, and with which mode. */
class PollForChangesTest {
    private val foreground = MutableStateFlow(true)
    private val modes = mutableListOf<RefreshMode>()
    private val results = mutableListOf<AppResult<Int>>()
    private var nextWait: Duration? = PollSchedule.ONGOING
    private var answer: AppResult<Int> = AppResult.Success(1)
    private val refresh = ManualRefresh()

    private fun TestScope.start(forceFirst: Boolean = false) {
        backgroundScope.launch {
            pollForChanges(
                isStarted = foreground,
                forceFirst = forceFirst,
                load = { mode ->
                    modes += mode
                    answer
                },
                nextDelay = { nextWait },
                refresh = refresh,
                onResult = { results += it },
            )
        }
        runCurrent()
    }

    private fun TestScope.pass(time: Duration) {
        advanceTimeBy(time)
        runCurrent()
    }

    @Test
    fun theFirstCheckRunsAtOnceAndAsksOnlyForChanges() = runTest {
        start()

        assertEquals(listOf(RefreshMode.IF_CHANGED), modes)
        assertEquals(listOf<AppResult<Int>>(AppResult.Success(1)), results)
    }

    @Test
    fun theFirstReadShowsWhatTheDeviceHoldsAndChecksRightAfter() = runTest {
        val cacheFirstReads = mutableListOf<Boolean>()
        backgroundScope.launch {
            pollForChanges(
                isStarted = foreground,
                forceFirst = false,
                load = { mode ->
                    modes += mode
                    val quick = isCacheFirst()
                    cacheFirstReads += quick
                    // The device holds an old answer: the first read gives it without asking the server.
                    if (quick) noteCachedRead()
                    AppResult.Success(if (quick) 1 else 2)
                },
                nextDelay = { nextWait },
                refresh = refresh,
                onResult = { results += it },
            )
        }
        runCurrent()

        assertEquals(listOf(true, false), cacheFirstReads)
        assertEquals(listOf<AppResult<Int>>(AppResult.Success(1), AppResult.Success(2)), results)
        // Then the regular checks.
        pass(PollSchedule.ONGOING)
        assertEquals(3, modes.size)
    }

    @Test
    fun aFirstReadFromTheServerIsNotCheckedAgainAtOnce() = runTest {
        val cacheFirstReads = mutableListOf<Boolean>()
        backgroundScope.launch {
            pollForChanges(
                isStarted = foreground,
                forceFirst = false,
                load = { mode ->
                    modes += mode
                    cacheFirstReads += isCacheFirst()
                    answer
                },
                nextDelay = { nextWait },
                refresh = refresh,
                onResult = { results += it },
            )
        }
        runCurrent()

        assertEquals(listOf(true), cacheFirstReads)
        pass(PollSchedule.ONGOING)
        assertEquals(listOf(true, false), cacheFirstReads)
    }

    @Test
    fun aManualReloadForcesOnlyTheFirstCheck() = runTest {
        start(forceFirst = true)
        pass(PollSchedule.ONGOING)
        pass(PollSchedule.ONGOING)

        assertEquals(listOf(RefreshMode.FORCE, RefreshMode.IF_CHANGED, RefreshMode.IF_CHANGED), modes)
    }

    @Test
    fun theNextCheckWaitsForTheDelayOfTheSchedule() = runTest {
        start()

        pass(PollSchedule.ONGOING - 1.seconds)
        assertEquals(1, modes.size)
        pass(1.seconds)
        assertEquals(2, modes.size)
    }

    @Test
    fun theDelayIsReadAgainAfterEveryAnswer() = runTest {
        nextWait = PollSchedule.NOT_STARTED
        start()
        // The tournament starts: the next wait is shorter.
        nextWait = PollSchedule.TABLE_IN_PLAY

        pass(PollSchedule.NOT_STARTED)
        assertEquals(2, modes.size)
        pass(PollSchedule.TABLE_IN_PLAY)
        assertEquals(3, modes.size)
    }

    @Test
    fun aFinishedTournamentIsNotCheckedAgain() = runTest {
        nextWait = null
        start()

        pass(10.hours)

        assertEquals(1, modes.size)
    }

    @Test
    fun nothingIsCheckedInTheBackgroundAndTheReturnChecksAtOnce() = runTest {
        start()
        foreground.value = false
        runCurrent()

        pass(5.minutes)
        assertEquals(1, modes.size)

        foreground.value = true
        runCurrent()
        assertEquals(2, modes.size)
        // The regular checks go on after the return.
        pass(PollSchedule.ONGOING)
        assertEquals(3, modes.size)
    }

    @Test
    fun aFinishedTournamentIsCheckedAgainWhenTheAppComesBack() = runTest {
        nextWait = null
        start()

        foreground.value = false
        runCurrent()
        foreground.value = true
        runCurrent()

        assertEquals(2, modes.size)
    }

    @Test
    fun aScreenOpenedInTheBackgroundWaitsForTheForeground() = runTest {
        foreground.value = false
        start()

        pass(1.minutes)
        assertEquals(0, modes.size)

        foreground.value = true
        runCurrent()
        assertEquals(1, modes.size)
    }

    @Test
    fun aFailedCheckIsReportedAndTriedAgainAtTheNextDelay() = runTest {
        answer = AppResult.Failure(AppError.Network)
        start()
        answer = AppResult.Success(2)

        pass(PollSchedule.ONGOING)

        assertEquals(listOf(AppResult.Failure(AppError.Network), AppResult.Success(2)), results)
    }

    @Test
    fun aPullChecksAtOnceAndReadsEverythingAgain() = runTest {
        nextWait = PollSchedule.LIST_IDLE
        start()

        refresh.request()
        assertTrue(refresh.isRefreshing, "The indicator shows at once.")
        runCurrent()

        assertEquals(listOf(RefreshMode.IF_CHANGED, RefreshMode.FORCE), modes)
        assertFalse(refresh.isRefreshing, "The answer ends the indicator.")
    }

    @Test
    fun aPullDoesNotChangeTheLaterChecks() = runTest {
        nextWait = PollSchedule.ONGOING
        start()
        refresh.request()
        runCurrent()

        pass(PollSchedule.ONGOING)
        assertEquals(listOf(RefreshMode.IF_CHANGED, RefreshMode.FORCE, RefreshMode.IF_CHANGED), modes)
    }

    @Test
    fun aPullWaitsUntilTheCheckOnTheWayAnswers() = runTest {
        val gate = CompletableDeferred<Unit>()
        backgroundScope.launch {
            pollForChanges(
                isStarted = foreground,
                forceFirst = false,
                load = { mode ->
                    modes += mode
                    if (modes.size == 1) gate.await()
                    answer
                },
                nextDelay = { PollSchedule.LIST_IDLE },
                refresh = refresh,
                onResult = { results += it },
            )
        }
        runCurrent()
        refresh.request()
        runCurrent()
        assertTrue(refresh.isRefreshing, "The first check has not answered: the pull still waits.")

        gate.complete(Unit)
        runCurrent()
        assertEquals(listOf(RefreshMode.IF_CHANGED, RefreshMode.FORCE), modes)
        assertFalse(refresh.isRefreshing)
    }

    @Test
    fun aSecondPullWhileLoadingDoesNothing() = runTest {
        nextWait = PollSchedule.LIST_IDLE
        start()
        refresh.request()
        refresh.request()
        runCurrent()

        assertEquals(2, modes.size)
    }

    @Test
    fun closingTheScreenEndsTheIndicator() = runTest {
        val job = backgroundScope.launch {
            pollForChanges<Int>(
                isStarted = foreground,
                forceFirst = false,
                load = { awaitCancellation() },
                nextDelay = { nextWait },
                refresh = refresh,
                onResult = {},
            )
        }
        runCurrent()
        refresh.request()
        job.cancel()
        runCurrent()

        assertFalse(refresh.isRefreshing)
    }
}
