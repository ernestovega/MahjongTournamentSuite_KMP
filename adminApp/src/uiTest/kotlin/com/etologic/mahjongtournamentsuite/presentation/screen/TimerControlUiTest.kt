package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClockAction
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Timer control runs the clock and opens the projections, which show only the clock (Ernesto, 2026-11-30). */
@OptIn(ExperimentalTestApi::class)
class TimerControlUiTest {
    private val now = 1_000_000_000L
    private val min = 60_000L

    @BeforeTest
    @AfterTest
    fun forget() = TimerDisplayLink.reset()

    private fun server(vararg clocks: RoundClock) = FakeTournamentRepository().apply {
        tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 3, matchDurationMinutes = 120))
        roundClocks = clocks.toList()
        serverNowMs = now
    }

    private fun ComposeUiTest.showControl(server: FakeTournamentRepository, tournamentId: String? = "t1", onOpen: (Int) -> Unit = {}): RoundTimerController {
        val controller = RoundTimerController(server, tournamentId, 2, deviceNowMs = { now })
        setContent {
            MtsTheme(useDarkTheme = false) {
                TimerControlContent(
                    controller = controller,
                    tournamentId = tournamentId,
                    loadTables = { AppResult.Success(emptyList()) },
                    onOpenProjection = onOpen,
                    onBack = {},
                    deviceNowMs = { now },
                )
            }
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()
        return controller
    }

    @Test
    fun withoutAProjectionItOffersToOpenOneAndThenAnother() = runComposeUiTest {
        val opened = mutableListOf<Int>()
        showControl(server(), onOpen = { opened += it })

        onNodeWithTag("timer_control_not_open").assertExists()
        onAllNodesWithText("Open projection").onFirst().performClick()
        assertEquals(listOf(2), opened, "the projection opens at the round of the control")

        TimerDisplayLink.opened("t1", "p1")
        waitForIdle()
        onNodeWithTag("timer_control_not_open").assertDoesNotExist()
        onNodeWithText("Open another projection").assertExists()
    }

    @Test
    fun theProjectionsFollowTheRoundAndTheClockOfTheControl() = runComposeUiTest {
        val server = server()
        val controller = showControl(server)

        assertEquals(2, TimerDisplayLink.control("t1")?.roundId)
        onNode(hasText("Start") and hasClickAction()).performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        assertEquals(listOf(2 to (RoundClockAction.Start() as RoundClockAction)), server.clockActions)
        assertTrue(controller.state.value.isRunning)
        assertEquals(listOf(2), TimerDisplayLink.control("t1")?.clocks?.map { it.roundId })
    }

    @Test
    fun theTimerWithoutATournamentHasNoStopAndNoLogos() = runComposeUiTest {
        val controller = showControl(FakeTournamentRepository(), tournamentId = null)
        onNode(hasText("Start") and hasClickAction()).performClick()
        waitForIdle()

        assertTrue(controller.state.value.isRunning)
        onNodeWithText("Stop the round").assertDoesNotExist()
        onNodeWithText("EMA logo").assertDoesNotExist()
        assertEquals(1, TimerDisplayLink.control(INDEPENDENT_TIMER_KEY)?.clocks?.size)
    }

    @Test
    fun aProjectionRunByTheControlHasNoButtonsAndFollowsItsRound() = runComposeUiTest {
        val server = server(RoundClock(3, now - 30 * min))
        TimerDisplayLink.updateControl("t1") { it.copy(roundId = 3) }
        val controller = RoundTimerController(server, "t1", 1, deviceNowMs = { now })
        setContent {
            MtsTheme(useDarkTheme = false) {
                TimerContent(controller = controller, themePreference = ThemePreference.Light, onToggleTheme = {}, deviceNowMs = { now }, separateControls = true)
            }
        }
        controller.follow(TimerDisplayLink.control("t1")!!)
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("Round 3").assertExists()
        onNodeWithText("1:30:00").assertExists()
        onNodeWithText("Start").assertDoesNotExist()
        onNodeWithText("Press Start when the starting gong sounds", substring = true).assertDoesNotExist()
    }
}
