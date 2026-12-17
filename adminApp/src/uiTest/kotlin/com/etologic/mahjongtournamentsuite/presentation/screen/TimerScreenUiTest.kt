package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.ConflictCode
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClockAction
import com.etologic.mahjongtournamentsuite.domain.model.RoundControl
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRoundSchedule
import com.etologic.mahjongtournamentsuite.presentation.components.BUSY_BUTTON_PROGRESS_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/**
 * The Timer of a tournament follows the clock of the round on the server. Play starts the round for every Timer and
 * for the players, and the screen tells the organizer what happens.
 */
@OptIn(ExperimentalTestApi::class)
class TimerScreenUiTest {
    private val now = 1_000_000_000L
    private val min = 60_000L

    private fun server(vararg clocks: RoundClock) = FakeTournamentRepository().apply {
        tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 3, matchDurationMinutes = 120))
        roundClocks = clocks.toList()
        serverNowMs = now
    }

    private val pressClock = TestTimeSource()

    private fun ComposeUiTest.show(
        server: FakeTournamentRepository,
        round: Int = 1,
        tournamentId: String? = "t1",
    ): RoundTimerController {
        val controller = RoundTimerController(server, tournamentId, round, deviceNowMs = { now })
        setContent {
            // The press threshold of the buttons counts on a clock of the test: on a fast machine (the iOS simulator) a
            // second press of the same button within half a second of real time was ignored.
            CompositionLocalProvider(LocalPressTimeSource provides pressClock) {
                MtsTheme(useDarkTheme = false) {
                    TimerContent(controller = controller, themePreference = ThemePreference.Light, onToggleTheme = {}, deviceNowMs = { now })
                }
            }
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()
        return controller
    }

    @Test
    fun aRoundWithoutClockWaitsForTheGongAndShowsTheWholeMatch() = runComposeUiTest {
        show(server())

        onNodeWithText("Strike the gong when the round starts", substring = true).assertExists()
        onNodeWithText("2:00:00").assertExists()
        // The big gong over the time starts the round.
        onNodeWithContentDescription("Start timer").assertExists()
        onNodeWithContentDescription("Reset timer").assertIsNotEnabled()
        onNodeWithContentDescription("The round started earlier").assertIsEnabled()
    }

    @Test
    fun aPlayWhoseRoundBeforeHasOpenTablesOffersToCloseThemAndStart() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 200 * min))
        server.startRefusal = { _, action ->
            if (action.closePrevious) {
                null
            } else {
                AppError.Conflict("open", code = ConflictCode.PREVIOUS_ROUND_OPEN_TABLES, args = listOf("1", "3, 5", "true"))
            }
        }
        show(server, round = 2)

        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Start round 2?").assertExists()
        onNodeWithText("Round 1 still has open tables: 3, 5.", substring = true).assertExists()
        onNodeWithText("Close them and start").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        assertEquals(
            listOf<Pair<Int, RoundClockAction>>(2 to RoundClockAction.Start(closePrevious = true)),
            server.clockActions.toList(),
        )
        onNodeWithText("Start round 2?").assertDoesNotExist()
        onNodeWithContentDescription("Pause timer").assertExists()
    }

    @Test
    fun closeThemAndStartShowsItsProgressUntilTheRoundStartsAndItsErrorIfItFails() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 200 * min))
        server.startRefusal = { _, action ->
            if (action.closePrevious) null else AppError.Conflict("open", code = ConflictCode.PREVIOUS_ROUND_OPEN_TABLES, args = listOf("1", "3, 5", "true"))
        }
        show(server, round = 2)
        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        // Without network: the dialog stays, with the error, and the button can be pressed again.
        server.clockError = AppError.Network
        onNodeWithText("Close them and start").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Start round 2?").assertExists()
        onNodeWithTag(CLOSE_PREVIOUS_ERROR_TAG).assertExists()
        onNodeWithTag(BUSY_BUTTON_PROGRESS_TAG).assertDoesNotExist()

        // A slow answer: a spinner in the button, the cross off, and the dialog waits.
        server.clockError = null
        val gate = CompletableDeferred<Unit>()
        server.clockGate = gate
        // The same button again: past its press threshold.
        pressClock += 1.seconds
        onNodeWithText("Close them and start").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Start round 2?").assertExists()
        // The iOS simulator can take a frame more to show the spinner.
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(BUSY_BUTTON_PROGRESS_TAG).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithTag(CLOSE_PREVIOUS_ERROR_TAG).assertDoesNotExist()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().assertIsNotEnabled()

        gate.complete(Unit)
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Start round 2?").assertDoesNotExist()
        onNodeWithContentDescription("Pause timer").assertExists()
        assertEquals(1, server.clockActions.size)
    }

    @Test
    fun aRoundWhoseRoundBeforeHasOpenTablesShowsTheRestrictionBeforeTheGong() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 200 * min))
        server.seed(syncTable(roundId = 1, tableId = 3))
        show(server, round = 2)

        // No gong for the room while the round cannot start: the organizer sees why, and closes the tables.
        onNodeWithContentDescription("Start timer").assertDoesNotExist()
        onNodeWithTag(START_BLOCK_TAG).assertExists()
        onNodeWithText("Round 1 still has open tables: 3.", substring = true).assertExists()
        onNodeWithText("Close them").performClick()
        mainClock.advanceTimeBy(2_000)
        waitForIdle()

        onNodeWithTag(START_BLOCK_TAG).assertDoesNotExist()
        onNodeWithContentDescription("Start timer").assertExists()
        assertEquals(emptyList(), server.clockActions.toList())
    }

    @Test
    fun aRoundWhoseRoundBeforeIsInPlayShowsNoGong() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        server.seed(syncTable(roundId = 1, tableId = 1))
        val controller = show(server, round = 2)
        controller.selectRound(2)
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithContentDescription("Start timer").assertDoesNotExist()
        onNodeWithText("Round 1 is in play.", substring = true).assertExists()
        onNodeWithText("Close them").assertDoesNotExist()
    }

    @Test
    fun aPlayWhoseRoundBeforeIsStillInPlaySaysToStopItFirst() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        server.startRefusal = { _, _ -> AppError.Conflict("in play", code = ConflictCode.PREVIOUS_ROUND_IN_PLAY, args = listOf("1", "2", "true")) }
        // The Timer opens on the round in play; the organizer goes to round 2.
        val controller = show(server, round = 2)
        controller.selectRound(2)
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("Round 1 is still in play. Stop it before starting the next round.").assertExists()
        assertEquals(emptyList(), server.clockActions.toList())
        onNodeWithContentDescription("Start timer").assertExists()
    }

    @Test
    fun playStartsTheRoundOnTheServer() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Start()), server.clockActions.toList())
        onNodeWithText("Strike the gong when the round starts", substring = true).assertDoesNotExist()
        onNodeWithContentDescription("Pause timer").assertExists()
    }

    @Test
    fun aRoundStartedOnAnotherTimerShowsItsRemainingTime() = runComposeUiTest {
        show(server(RoundClock(roundId = 1, startedAtMs = now - 30 * min)))

        onNodeWithText("1:30:00").assertExists()
        onNodeWithContentDescription("Pause timer").assertExists()
    }

    @Test
    fun aPausedRoundSaysThatThePlayersCanStillAddHands() = runComposeUiTest {
        show(server(RoundClock(roundId = 1, startedAtMs = now - 40 * min, pausedAtMs = now - 10 * min)))

        onNodeWithText("Paused. The players can still add hands.").assertExists()
        onNodeWithText("Resume").assertExists()
        // 30 minutes of play: the 10 minutes of the pause do not count.
        onNodeWithText("1:30:00").assertExists()
        onNodeWithContentDescription("Set time").assertIsEnabled()
    }

    @Test
    fun anEndedRoundSaysThatTheTimeIsUp() = runComposeUiTest {
        show(server(RoundClock(roundId = 1, startedAtMs = now - 130 * min)))

        onNodeWithText("Time is up.").assertExists()
        onNodeWithText("0:00:00").assertExists()
        // Nothing to pause or start any more. Reset and "Set time" stay, to fix the clock.
        onNodeWithContentDescription("Pause timer").assertDoesNotExist()
        onNodeWithContentDescription("Start timer").assertDoesNotExist()
        onNodeWithContentDescription("Reset timer").assertIsEnabled()
        onNodeWithContentDescription("Set time").assertIsEnabled()
    }

    @Test
    fun aRunningRoundHidesPauseWhenItsTimeRunsOut() = runComposeUiTest {
        var deviceNow = now
        val controller = RoundTimerController(server(RoundClock(roundId = 1, startedAtMs = now - 120 * min + 2_000)), "t1", 1, deviceNowMs = { deviceNow })
        setContent {
            MtsTheme(useDarkTheme = false) {
                TimerContent(controller = controller, themePreference = ThemePreference.Light, onToggleTheme = {}, deviceNowMs = { deviceNow })
            }
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithContentDescription("Pause timer").assertExists()

        deviceNow += 5_000
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("Time is up.").assertExists()
        onNodeWithContentDescription("Pause timer").assertDoesNotExist()
    }

    @Test
    fun resettingARoundWithHandsAsksFirst() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min, pausedAtMs = now - 5 * min)).apply {
            roundsWithHands = setOf(1)
        }
        show(server)

        onNodeWithContentDescription("Reset timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Reset the round clock?").assertExists()
        onNodeWithText("Reset").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        assertEquals(RoundClockAction.Reset(force = true), server.clockActions.last().second)
        assertEquals(emptyList<RoundClock>(), server.roundClocks)
        onNodeWithText("Strike the gong when the round starts", substring = true).assertExists()
    }

    @Test
    fun stopEndsARunningRoundAfterAConfirmation() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithContentDescription("Stop the round").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Stop the round?").assertExists()
        onNodeWithText("Stop").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        assertEquals(RoundClockAction.Stop, server.clockActions.last().second)
        onNodeWithText("Time is up.").assertExists()
        onNodeWithText("0:00:00").assertExists()
        onNodeWithContentDescription("Stop the round").assertDoesNotExist()
        onNodeWithContentDescription("Pause timer").assertDoesNotExist()
    }

    @Test
    fun cancelingTheStopKeepsTheRoundRunning() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithContentDescription("Stop the round").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("Stop the round?").assertDoesNotExist()
        assertTrue(server.clockActions.isEmpty())
        onNodeWithText("1:30:00").assertExists()
    }

    @Test
    fun theDialogsKeepTheGreenOfTheAdminAppOnTheColorOfTheOrganizer() = runComposeUiTest {
        // Ernesto, 2026-11-29: on the Timer of a tournament in blue, the buttons of "Stop the round?" came out blue.
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        val controller = RoundTimerController(server, "t1", 1, deviceNowMs = { now })
        setContent {
            MtsTheme(useDarkTheme = true) {
                MtsBrandTheme(Color(0xFF1565C0)) {
                    TimerContent(controller = controller, themePreference = ThemePreference.Dark, onToggleTheme = {}, deviceNowMs = { now })
                }
            }
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithContentDescription("Stop the round").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        // The main button is filled with the green of the admin app: in the dark theme, the green of the top bar.
        val stop = onNode(hasText("Stop") and hasClickAction()).captureToImage().toPixelMap()
        val fill = stop[stop.width / 5, stop.height / 2]
        assertEquals(Color(0xFF00752E), fill.copy(alpha = 1f), "fill of Stop")
    }

    @Test
    fun aPausedRoundCanBeStoppedButAnUnstartedOneCannot() = runComposeUiTest {
        show(server(RoundClock(roundId = 1, startedAtMs = now - 40 * min, pausedAtMs = now - 10 * min)))
        onNodeWithContentDescription("Stop the round").assertExists()
    }

    @Test
    fun aRoundThatHasNotStartedHasNoStop() = runComposeUiTest {
        show(server())
        onNodeWithContentDescription("Stop the round").assertDoesNotExist()
    }

    @Test
    fun theStartedAgoDialogStartsTheRoundInThePast() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithContentDescription("The round started earlier").performClick()
        mainClock.advanceTimeBy(300)
        waitForIdle()
        onNodeWithText("When did the round start?").assertExists()

        onNode(hasSetTextAction()).performTextReplacement("10")
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("When did the round start?").assertDoesNotExist()
    }

    @Test
    fun withoutNetworkPlayShowsTheRoundAtOnceAndSaysItIsOffline() = runComposeUiTest {
        val server = server()
        show(server)
        server.clockError = AppError.Network

        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithText("No connection", substring = true).assertExists()
        onNodeWithContentDescription("Pause timer").assertExists()

        server.clockError = null
        mainClock.advanceTimeBy(5_500)
        waitForIdle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Start()), server.clockActions.toList())
        onNodeWithText("No connection", substring = true).assertDoesNotExist()
    }

    @Test
    fun theTimerOfATournamentChangesItsRoundOnlyWhileTheRoundIsStopped() = runComposeUiTest {
        // Round 2 runs: no round buttons, so the running round stays on screen.
        val controller = show(server(RoundClock(roundId = 2, startedAtMs = now - 10 * min)), round = 2)
        onNodeWithText("Round 2").assertExists()
        onNodeWithContentDescription("Increase round").assertDoesNotExist()

        // Round 3 has not started: the buttons show, and round 2 shows its own clock again.
        controller.selectRound(3)
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Round 3").assertExists()
        onNodeWithText("2:00:00").assertExists()
        onNodeWithContentDescription("Decrease round").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Round 2").assertExists()
        onNodeWithText("1:50:00").assertExists()
    }

    @Test
    fun resettingAnyStartedRoundAsksFirst() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min, pausedAtMs = now - 5 * min))
        show(server)

        onNodeWithContentDescription("Reset timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()
        onNodeWithText("Reset the round clock?").assertExists()
        assertTrue(server.clockActions.isEmpty())
    }

    @Test
    fun aCompletedTournamentSaysSoAndTurnsTheButtonsOff() = runComposeUiTest {
        val server = server().apply { tournaments = tournaments.map { it.copy(isCompleted = true) } }
        show(server)

        onNodeWithText("The tournament is completed. Its clocks cannot change.").assertExists()
        // No gong to strike: the round can no longer start.
        onNodeWithContentDescription("Start timer").assertDoesNotExist()
    }

    @Test
    fun aRoundWhosePlannedStartIsPastWarnsThatNobodyPressedStart() = runComposeUiTest {
        // The round was planned at 1970-01-12 13:00 UTC; the server time of the test is later.
        val server = server().apply {
            tournaments = tournaments.map {
                it.copy(timeZone = "UTC", roundSchedules = listOf(TournamentRoundSchedule(1, date = "1970-01-12", startTime = "13:00")))
            }
        }
        show(server)

        onNodeWithText("The round should have started at 13:00.", substring = true).assertExists()
    }

    @Test
    fun aTimerWithoutTournamentPicksItsRoundAndPlaysWithoutTheServer() = runComposeUiTest {
        val server = server()
        show(server, tournamentId = null)

        onNodeWithText("Strike the gong when the round starts", substring = true).assertDoesNotExist()
        onNodeWithContentDescription("Increase round").performClick()
        mainClock.advanceTimeBy(600)
        waitForIdle()
        onNodeWithText("Round 2").assertExists()

        onNodeWithContentDescription("Start timer").performClick()
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onNodeWithContentDescription("Pause timer").assertExists()
        // While it runs the round stays fixed.
        onNodeWithContentDescription("Increase round").assertDoesNotExist()
        assertEquals(emptyList<Pair<Int, RoundClockAction>>(), server.clockActions.toList())
    }

    @Test
    fun aRoundInManualModeWarnsOnTheTimer() = runComposeUiTest {
        show(server().apply { roundControls = listOf(RoundControl(roundId = 1, hands = ControlMode.OPEN)) })

        onNodeWithText("Manual round control is on", substring = true).assertExists()
    }

    @Test
    fun anAutomaticRoundHasNoManualWarning() = runComposeUiTest {
        show(server().apply { roundControls = listOf(RoundControl(roundId = 2, seats = ControlMode.CLOSED)) })

        onNodeWithText("Manual round control is on", substring = true).assertDoesNotExist()
    }
}
