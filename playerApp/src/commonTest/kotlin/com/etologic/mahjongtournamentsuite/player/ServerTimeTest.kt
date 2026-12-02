package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ServerClockOffset
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock

/**
 * The app follows the clock of the server, so a phone with a wrong clock still shows the hand buttons on time. The time
 * comes from a route that is never cached, measured at the middle of the round trip.
 */
class ServerTimeTest {
    // Other tests measure the time too: each test starts and ends with nothing measured.
    @BeforeTest
    @AfterTest
    fun forget() = ServerTime.reset()

    @Test
    fun theOffsetIsTheServerClockMinusTheDeviceClock() {
        ServerTime.learn(ServerClockOffset(offsetMs = 3_000, roundTripMs = 80), deviceNowMs = 1_000)
        assertEquals(3_000, ServerTime.offsetMs)
    }

    @Test
    fun aSlowerMeasureDoesNotReplaceAMorePreciseOneUntilItIsOld() {
        ServerTime.learn(ServerClockOffset(offsetMs = 3_000, roundTripMs = 80), deviceNowMs = 1_000)
        ServerTime.learn(ServerClockOffset(offsetMs = 4_500, roundTripMs = 3_000), deviceNowMs = 2_000)
        assertEquals(3_000, ServerTime.offsetMs, "a slow network gives a worse measure")
        ServerTime.learn(ServerClockOffset(offsetMs = 3_010, roundTripMs = 40), deviceNowMs = 3_000)
        assertEquals(3_010, ServerTime.offsetMs, "a faster one is better")
        ServerTime.learn(ServerClockOffset(offsetMs = -500, roundTripMs = 900), deviceNowMs = 3_000 + ServerTime.SYNC_EVERY_MS)
        assertEquals(-500, ServerTime.offsetMs, "an old measure is replaced, the clock of the device may have moved")
    }

    @Test
    fun syncMeasuresOnceEveryFewMinutesAndAFailureChangesNothing() = runTest {
        var calls = 0
        var device = 10_000L
        val measure: suspend () -> AppResult<ServerClockOffset> = {
            calls++
            AppResult.Success(ServerClockOffset(offsetMs = 2_000L * calls, roundTripMs = 100))
        }
        ServerTime.sync(measure) { device }
        assertEquals(1, calls)
        assertEquals(2_000, ServerTime.offsetMs)
        device += 60_000
        ServerTime.sync(measure) { device }
        assertEquals(1, calls, "measured a minute ago")
        device += ServerTime.SYNC_EVERY_MS
        ServerTime.sync({ AppResult.Failure(AppError.Network) }) { device }
        assertEquals(2_000, ServerTime.offsetMs)
        ServerTime.sync(measure) { device }
        assertEquals(2, calls)
        assertEquals(4_000, ServerTime.offsetMs)
    }

    @Test
    fun nowAddsTheOffset() {
        val device = Clock.System.now().toEpochMilliseconds()
        ServerTime.learn(ServerClockOffset(offsetMs = 60_000, roundTripMs = 50), deviceNowMs = device)
        val now = ServerTime.nowMs()
        assertTrue(now - device in 60_000..65_000, "now was ${now - device} ms ahead")
        assertTrue(ServerTime.now().toEpochMilliseconds() - device in 60_000..65_000)
    }
}
