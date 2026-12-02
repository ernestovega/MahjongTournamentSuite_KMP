package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ServerClockOffset
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The time of the server, as well as this device knows it. The server decides when the players can add hands and set
 * seats by its own clock, so the app follows it too: a phone with a wrong clock still shows the buttons at the right time.
 *
 * The time comes only from a route that is never cached (Ernesto, 2026-12-02: the round clock must be exact). The
 * cached answers of the clocks can be seconds old, so their time would put the clock seconds behind.
 */
internal object ServerTime {
    /** The clock of the server minus the clock of this device, from the last answer with the time of the server. */
    var offsetMs: Long = 0
        private set

    /** When the device last measured the offset, by its own clock, or null. */
    private var syncedAtMs: Long? = null

    /** The round trip of that measure: the error is at most half of it. */
    private var syncedRoundTripMs: Long = Long.MAX_VALUE

    /** The offset is measured again after this time, in case the clock of the device moved. */
    internal const val SYNC_EVERY_MS = 5 * 60_000L

    /**
     * Takes a measured offset. Within [SYNC_EVERY_MS] of the last one, a measure with a longer round trip (a slow
     * network) does not replace a more precise one.
     */
    fun learn(offset: ServerClockOffset, deviceNowMs: Long = Clock.System.now().toEpochMilliseconds()) {
        val last = syncedAtMs
        val fresh = last == null || deviceNowMs - last >= SYNC_EVERY_MS
        if (!fresh && offset.roundTripMs > syncedRoundTripMs) return
        offsetMs = offset.offsetMs
        syncedAtMs = deviceNowMs
        syncedRoundTripMs = offset.roundTripMs
    }

    /**
     * Measures the offset with the server ([measure], TournamentRepository.serverClockOffset), unless it was measured
     * less than [SYNC_EVERY_MS] ago. A failure changes nothing.
     */
    suspend fun sync(
        measure: suspend () -> AppResult<ServerClockOffset>,
        deviceNowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    ) {
        val last = syncedAtMs
        if (last != null && deviceNowMs() - last < SYNC_EVERY_MS) return
        (measure() as? AppResult.Success)?.let { learn(it.value, deviceNowMs()) }
    }

    /** Forgets the measure, for the tests. */
    internal fun reset() {
        offsetMs = 0
        syncedAtMs = null
        syncedRoundTripMs = Long.MAX_VALUE
    }

    fun nowMs(): Long = Clock.System.now().toEpochMilliseconds() + offsetMs

    fun now(): Instant = Instant.fromEpochMilliseconds(nowMs())
}
