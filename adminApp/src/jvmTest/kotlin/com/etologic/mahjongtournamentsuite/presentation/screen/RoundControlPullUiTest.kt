package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPullToRefreshEnabled
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** Pulling Round control down reads the clocks and the tables of the tournament again. */
@OptIn(ExperimentalTestApi::class)
class RoundControlPullUiTest {
    private val now = 1_000_000_000L

    @Test
    fun pullingDownReadsTheTablesAgain() = runDesktopComposeUiTest(412, 915) {
        val server = FakeTournamentRepository().apply {
            tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = 2, matchDurationMinutes = 120))
            roundClocks = listOf(RoundClock(roundId = 1, startedAtMs = now - 10 * 60_000L))
            serverNowMs = now
            seed(syncTable(tableId = 1))
            seed(syncTable(tableId = 2))
        }
        val controller = RoundTimerController(server, "t1", 1, deviceNowMs = { now })
        setContent {
            CompositionLocalProvider(LocalPullToRefreshEnabled provides true) {
                MtsTheme(useDarkTheme = false) {
                    RoundControlContent(
                        controller = controller,
                        loadTables = { mode -> server.listTournamentTables("t1", null, mode) },
                        onBack = {},
                        setResultsRevealed = { AppResult.Success(Unit) },
                        deviceNowMs = { now },
                    )
                }
            }
        }
        mainClock.advanceTimeBy(600)
        waitForIdle()
        fun forcedReads() = server.calls.count { it == "list all FORCE" }
        val before = forcedReads()
        onRoot().performTouchInput {
            down(center.copy(y = 300f))
            repeat(20) { moveBy(Offset(0f, 12f), delayMillis = 16) }
            up()
        }
        waitUntil(timeoutMillis = 10_000) { forcedReads() > before }
    }
}
