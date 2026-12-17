package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClockAction
import com.etologic.mahjongtournamentsuite.domain.model.RoundControl
import com.etologic.mahjongtournamentsuite.domain.model.RoundControlChange
import com.etologic.mahjongtournamentsuite.domain.model.TableKey
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRoundTablesAction
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.RecordingTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/**
 * Round control, the plan B of the Timer: an admin runs the clock of a round without the Timer and decides by hand
 * what the players can do, for the round or for one table.
 */
@OptIn(ExperimentalTestApi::class)
class RoundControlScreenUiTest {
    private val now = 1_000_000_000L
    private val min = 60_000L

    // The buttons ignore a second press within 500 ms of real time: the tests move this clock before a press.
    private val pressClock = TestTimeSource()

    private val telemetry = RecordingTelemetry()

    private fun server(vararg clocks: RoundClock, numRounds: Int = 3) = FakeTournamentRepository().apply {
        tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = numRounds, matchDurationMinutes = 120))
        roundClocks = clocks.toList()
        serverNowMs = now
        seed(syncTable(tableId = 1))
        seed(syncTable(tableId = 2, isCompleted = true))
    }

    /** Round 1 is over and its tables 1, 3 and 4 stayed open; round 2 is in play. */
    private fun serverWithThreeOpenTables() = server(
        RoundClock(roundId = 1, startedAtMs = now - 200 * min),
        RoundClock(roundId = 2, startedAtMs = now - 10 * min),
    ).apply {
        seed(syncTable(tableId = 3))
        seed(syncTable(tableId = 4))
    }

    /**
     * Round 1 is over (its time ran out) with tables 1, 3 and 4 open, and no round is in play, so the screen stays on
     * round 1: a round in play would take the screen to it.
     */
    private fun serverWithRoundOneOver() = server(RoundClock(roundId = 1, startedAtMs = now - 200 * min)).apply {
        seed(syncTable(tableId = 3))
        seed(syncTable(tableId = 4))
    }

    private fun ComposeUiTest.show(
        server: FakeTournamentRepository,
        round: Int = 1,
        onOpenClock: (() -> Unit)? = null,
        setResultsRevealed: suspend (Boolean) -> AppResult<Unit> = { AppResult.Success(Unit) },
    ): RoundTimerController {
        val controller = RoundTimerController(server, "t1", round, deviceNowMs = { now })
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides pressClock, LocalTelemetry provides telemetry) {
                MtsTheme(useDarkTheme = false) {
                    RoundControlContent(
                        controller = controller,
                        loadTables = { mode -> server.listTournamentTables("t1", null, mode) },
                        onBack = {},
                        setResultsRevealed = setResultsRevealed,
                        deviceNowMs = { now },
                        // Without the clock, as in the tournament screen: a card with the time opens Timer control.
                        parts = if (onOpenClock != null) RoundControlParts.TABLES else RoundControlParts.ALL,
                        embedded = onOpenClock != null,
                        round = round.takeIf { onOpenClock != null },
                        onOpenClock = onOpenClock,
                        openClockLabel = "Timer Control",
                    )
                }
            }
        }
        settle()
        return controller
    }

    private fun ComposeUiTest.settle() {
        mainClock.advanceTimeBy(600)
        waitForIdle()
    }

    /** Without the clock, its card says which round in play keeps this one from starting, and opens Timer control. */
    @Test
    fun theCardOfTheClockSaysWhichRoundKeepsThisOneWaitingAndOpensTheTimerControl() = runComposeUiTest {
        var opened = 0
        show(serverWithThreeOpenTables(), round = 3, onOpenClock = { opened++ })
        onNodeWithText("Round 2 is in play", substring = true).assertExists()
        pressClock += 1.seconds
        onNode(hasClickAction() and hasText("Timer Control")).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        assertEquals(1, opened)
    }

    @Test
    fun aRoundThatHasNotStartedOffersStartAndShowsItsTables() = runComposeUiTest {
        show(server())

        onNodeWithText("Not started").assertExists()
        onNodeWithText("2:00:00").assertExists()
        onNodeWithText("Start").assertExists()
        onNodeWithText("Table 1").assertExists()
        onNodeWithText("Table 2").assertExists()
        onNodeWithTag("hands_auto").assertIsSelected()
        onNodeWithTag("seats_auto").assertIsSelected()
        onNodeWithText("This round is in manual mode", substring = true).assertDoesNotExist()
    }

    @Test
    fun openingOnALateRoundScrollsTheRoundStripToIt() = runComposeUiTest {
        show(server(numRounds = 30), round = 28)

        onNodeWithTag("round_tab_28").assertIsDisplayed().assertIsSelected()
        onNodeWithTag("round_tab_1").assertIsNotDisplayed()
    }

    @Test
    fun startRunsTheClockOfTheRoundWithoutTheTimer() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithText("Start").performClick()
        settle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Start()), server.clockActions.toList())
        onNodeWithText("Running").assertExists()
        onNodeWithText("Pause timer").assertExists()
    }

    @Test
    fun stopAsksFirstAndThenEndsTheRound() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithText("Stop the round").performClick()
        settle()
        onNodeWithText("Stop the round?").assertExists()
        onNodeWithText("Stop").performClick()
        settle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Stop), server.clockActions.toList())
        onNodeWithText("Time is over").assertExists()
    }

    @Test
    fun closingTheHandEntryOfTheRoundWarnsThatTheRoundIsManual() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithTag("hands_closed").performClick()
        settle()

        assertEquals(listOf(1 to RoundControlChange(hands = ControlMode.CLOSED)), server.controlChanges.toList())
        onNodeWithTag("hands_closed").assertIsSelected()
        onNodeWithText("This round is in manual mode", substring = true).assertExists()

        onNodeWithTag("hands_auto").performClick()
        settle()
        onNodeWithText("This round is in manual mode", substring = true).assertDoesNotExist()
    }

    @Test
    fun aTableTakesItsOwnMode() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithTag("table_1_open").performScrollTo().performClick()
        settle()

        assertEquals(listOf(1 to RoundControlChange(table = 1 to ControlMode.OPEN)), server.controlChanges.toList())
        onNodeWithTag("table_1_open").assertIsSelected()
        onNodeWithTag("table_2_auto").assertIsSelected()
    }

    @Test
    fun inPlayReopensACompletedTableLikeTheSwitchOfTheEditor() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 130 * min))
        show(server)

        onNodeWithTag("table_2_completed").assertIsSelected()
        onNodeWithTag("table_2_in_play").performScrollTo().performClick()
        settle()

        assertEquals(listOf(1 to RoundControlChange(reopenTables = listOf(2))), server.controlChanges.toList())
        assertFalse(server.tables.getValue(TableKey(1, 2)).first.isCompleted)
        onNodeWithTag("table_2_in_play").assertIsSelected()
    }

    @Test
    fun completedMarksATableAsCompleted() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithTag("table_1_completed").performScrollTo().performClick()
        settle()

        assertEquals(listOf(1 to RoundControlChange(completeTables = listOf(1))), server.controlChanges.toList())
        assertTrue(server.tables.getValue(TableKey(1, 1)).first.isCompleted)
        onNodeWithTag("table_1_completed").assertIsSelected()
    }

    @Test
    fun anEndedRoundAndTheRoundInPlayAreShown() = runComposeUiTest {
        val controller = show(server(RoundClock(roundId = 1, startedAtMs = now - 130 * min), RoundClock(roundId = 2, startedAtMs = now - 10 * min)))
        // The screen opens at the round in play.
        onNodeWithTag("round_tab_2").assertIsSelected()
        onNodeWithContentDescription("This is the round in play.", useUnmergedTree = true).assertExists()
        controller.selectRound(1)
        settle()

        onNodeWithText("Time is over").assertExists()
        onNodeWithTag("round_tab_1").assertIsSelected()
    }

    @Test
    fun theManualModeOfARoundDoesNotReachTheNextRound() = runComposeUiTest {
        val server = server().apply { roundControls = listOf(RoundControl(roundId = 1, seats = ControlMode.OPEN)) }
        show(server)

        onNodeWithText("This round is in manual mode", substring = true).assertExists()
        onNodeWithTag("round_tab_2").performClick()
        settle()

        onNodeWithTag("round_tab_2").assertIsSelected()
        onNodeWithText("This round is in manual mode", substring = true).assertDoesNotExist()
        onNodeWithTag("seats_auto").assertIsSelected()
    }

    @Test
    fun seatsOpenAndClosedChangeTheSeatsOfTheRound() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithTag("seats_open").performClick()
        settle()
        onNodeWithTag("seats_open").assertIsSelected()
        onNodeWithText("This round is in manual mode", substring = true).assertExists()

        onNodeWithTag("seats_closed").performClick()
        settle()
        onNodeWithTag("seats_closed").assertIsSelected()

        assertEquals(
            listOf(1 to RoundControlChange(seats = ControlMode.OPEN), 1 to RoundControlChange(seats = ControlMode.CLOSED)),
            server.controlChanges.toList(),
        )
        assertEquals(ControlMode.CLOSED, server.roundControls.single().seats)
    }

    @Test
    fun theRoundStartedEarlierStartsTheClockInThePast() = runComposeUiTest {
        val server = server()
        show(server)

        onNodeWithText("The round started earlier").performClick()
        settle()
        onNodeWithText("When did the round start?").assertExists()
        onNode(hasSetTextAction()).performTextReplacement("10")
        onNodeWithText("Set").performClick()
        settle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Start(agoSeconds = 600)), server.clockActions.toList())
        onNodeWithText("1:50:00").assertExists()
    }

    @Test
    fun pauseAndResumeTheClockOfTheRound() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithText("Pause timer").performClick()
        settle()
        onNodeWithText("Resume").performClick()
        settle()

        assertEquals(
            listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Pause(), 1 to RoundClockAction.Resume()),
            server.clockActions.toList(),
        )
        onNodeWithText("Pause timer").assertExists()
    }

    @Test
    fun setTimeChangesTheRemainingTime() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithText("Set time").performClick()
        settle()
        onNode(hasSetTextAction()).performTextReplacement("45")
        onNodeWithText("Set").performClick()
        settle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.SetRemaining(2_700L)), server.clockActions.toList())
        onNodeWithText("0:45:00").assertExists()
    }

    @Test
    fun resetAsksFirstAndThenClearsTheClock() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min))
        show(server)

        onNodeWithText("Reset timer").performScrollTo().performClick()
        settle()
        onNodeWithText("Reset the round clock?").assertExists()
        assertTrue(server.clockActions.isEmpty())
        onNodeWithText("Reset").performClick()
        settle()

        assertEquals(listOf<Pair<Int, RoundClockAction>>(1 to RoundClockAction.Reset(force = true)), server.clockActions.toList())
        onNodeWithText("Not started").assertExists()
        onNodeWithText("2:00:00").assertExists()
    }

    @Test
    fun aChangeThatTheServerRejectsShowsAnErrorAndKeepsTheMode() = runComposeUiTest {
        val server = server()
        show(server)
        server.clockError = AppError.Network

        onNodeWithTag("hands_closed").performClick()
        settle()

        onNodeWithText("Network request failed.").assertExists()
        onNodeWithTag("hands_auto").assertIsSelected()
        assertTrue(server.controlChanges.isEmpty())
    }

    @Test
    fun aTableThatTheServerFailsToCompleteStaysInPlay() = runComposeUiTest {
        val server = server()
        show(server)
        server.clockError = AppError.Network

        onNodeWithTag("table_1_completed").performScrollTo().performClick()
        settle()

        onNodeWithText("Network request failed.").assertExists()
        assertFalse(server.tables.getValue(TableKey(1, 1)).first.isCompleted)
        onNodeWithTag("table_1_in_play").assertIsSelected()
    }

    @Test
    fun inPlayExplainsWhyATableWithEveryHandDoneStaysCompleted() = runComposeUiTest {
        val server = server(RoundClock(roundId = 1, startedAtMs = now - 30 * min)).apply { tablesWithAllHands = setOf(2) }
        show(server)

        onNodeWithTag("table_2_in_play").performScrollTo().performClick()
        settle()

        onNodeWithText("This table has every hand done, so it stays completed.", substring = true).assertExists()
        assertTrue(server.tables.getValue(TableKey(1, 2)).first.isCompleted)
        onNodeWithTag("table_2_completed").assertIsSelected()
    }

    @Test
    fun theOpenTablesOfAFinishedRoundShowABadgeAndANotice() = runComposeUiTest {
        // Round 1 is over: its time ran out. Table 1 stayed open, table 2 is completed.
        show(server(RoundClock(roundId = 1, startedAtMs = now - 200 * min)))

        onNodeWithTag("round_tab_1_open_tables", useUnmergedTree = true).assertExists()
        onNodeWithContentDescription("Open tables: 1").assertExists()
        onNodeWithText("There is 1 open table in ended rounds").assertExists()
    }

    @Test
    fun reviewGoesStraightToTheFirstRoundWithOpenTablesWithoutADialog() = runComposeUiTest {
        // Round 1 is over with tables 1, 3 and 4 open. The screen opens on round 2, in play.
        val server = serverWithThreeOpenTables()
        show(server, round = 2)

        onNodeWithTag("round_tab_2").assertIsSelected()
        pressClock += 1.seconds
        onNodeWithText("Review").performClick()
        settle()

        onNodeWithTag("round_tab_1").assertIsSelected()
        onNodeWithTag("table_row_1").assertIsDisplayed()
        onNodeWithText("Open tables in ended rounds").assertDoesNotExist()
        assertTrue(server.completedTableRequests.isEmpty())
        assertEquals(
            listOf(TelemetryRoundTablesAction.REVIEWED),
            telemetry.events.filter { it.first == TelemetryEvent.ROUND_CONTROL_TABLES }.map { it.second[TelemetryParam.ACTION] },
        )
    }

    @Test
    fun selectOpenTablesChecksOnlyTheOpenOnesAndClosesThemAtOnce() = runComposeUiTest {
        val server = serverWithRoundOneOver()
        show(server, round = 1)

        onNodeWithText("Select open tables (3)").assertExists()
        onNodeWithTag("tables_complete_selected").assertIsNotEnabled()
        // Table 2 is completed: its box is off.
        onNodeWithTag("table_2_select").assertIsNotEnabled()
        onNodeWithTag("tables_select_open").performScrollTo().performClick()
        settle()
        onNodeWithTag("table_1_select").assertIsOn()
        onNodeWithTag("table_3_select").assertIsOn()
        onNodeWithTag("table_4_select").assertIsOn()
        onNodeWithTag("table_2_select").assertIsOff()
        onNodeWithText("Close selected (3)").assertExists()
        pressClock += 1.seconds
        onNodeWithTag("tables_complete_selected").performScrollTo().performClick()
        settle()

        assertEquals(listOf(listOf(TableKey(1, 1), TableKey(1, 3), TableKey(1, 4))), server.completedTableRequests.toList())
        // No open table is left in the round: the selection bar goes, and so do the notice and the badge.
        onNodeWithTag("tables_select_open").assertDoesNotExist()
        onNodeWithTag("finished_rounds_open_tables").assertDoesNotExist()
        onNodeWithTag("round_tab_1_open_tables", useUnmergedTree = true).assertDoesNotExist()
        assertEquals(
            listOf(TelemetryRoundTablesAction.ALL_SELECTED),
            telemetry.events.filter { it.first == TelemetryEvent.ROUND_CONTROL_TABLES }.map { it.second[TelemetryParam.ACTION] },
        )
    }

    @Test
    fun closeSelectedClosesOnlyTheCheckedTables() = runComposeUiTest {
        val server = serverWithRoundOneOver()
        show(server, round = 1)

        onNodeWithTag("table_1_select").performScrollTo().performClick()
        onNodeWithTag("table_4_select").performScrollTo().performClick()
        settle()
        onNodeWithTag("tables_select_open").assertIsOff()
        pressClock += 1.seconds
        onNodeWithText("Close selected (2)").performScrollTo().performClick()
        settle()

        assertEquals(listOf(listOf(TableKey(1, 1), TableKey(1, 4))), server.completedTableRequests.toList())
        onNodeWithText("Select open tables (1)").assertExists()
        onNodeWithTag("table_3_select").assertIsOff()
        onNodeWithTag("tables_complete_selected").assertIsNotEnabled()
    }

    @Test
    fun unCheckingSelectOpenTablesClearsTheSelection() = runComposeUiTest {
        show(serverWithRoundOneOver(), round = 1)

        onNodeWithTag("tables_select_open").performScrollTo().performClick()
        settle()
        onNodeWithTag("tables_select_open").assertIsOn().performScrollTo().performClick()
        settle()

        onNodeWithTag("table_1_select").assertIsOff()
        onNodeWithTag("tables_complete_selected").assertIsNotEnabled()
    }

    @Test
    fun anotherRoundStartsWithNothingChecked() = runComposeUiTest {
        show(serverWithRoundOneOver(), round = 1)

        onNodeWithTag("table_1_select").performScrollTo().performClick()
        onNodeWithTag("round_tab_2").performClick()
        settle()
        onNodeWithTag("round_tab_1").performClick()
        settle()

        onNodeWithTag("table_1_select").assertIsOff()
    }

    @Test
    fun theListWaitsWhileTheCheckedTablesClose() = runComposeUiTest {
        val server = serverWithRoundOneOver()
        val gate = CompletableDeferred<Unit>()
        server.beforeCompleteTables = { gate.await() }
        show(server, round = 1)

        onNodeWithTag("table_3_select").performScrollTo().performClick()
        settle()
        pressClock += 1.seconds
        onNodeWithTag("tables_complete_selected").performScrollTo().performClick()
        settle()

        onNodeWithTag("tables_complete_selected").assertIsNotEnabled()
        onNodeWithTag("table_1_select").assertIsNotEnabled()

        gate.complete(Unit)
        settle()

        assertEquals(listOf(listOf(TableKey(1, 3))), server.completedTableRequests.toList())
        onNodeWithTag("table_1_select").assertIsEnabled()
        onNodeWithTag("table_3_select").assertIsNotEnabled()
    }

    @Test
    fun aRoundWithoutOpenTablesHasNoSelectionBar() = runComposeUiTest {
        val server = server().apply { seed(syncTable(tableId = 1, isCompleted = true)) }
        show(server)

        onNodeWithTag("tables_select_open").assertDoesNotExist()
        onNodeWithTag("table_1_select").assertIsNotEnabled()
    }

    @Test
    fun aRoundInPlayKeepsItsOpenTablesWithoutWarning() = runComposeUiTest {
        show(server(RoundClock(roundId = 1, startedAtMs = now - 30 * min)))

        onNodeWithTag("round_tab_1_open_tables", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("finished_rounds_open_tables").assertDoesNotExist()
    }

    @Test
    fun theResultsHiddenFromARoundAreRevealedAndHiddenAgainAfterAsking() = runComposeUiTest {
        val server = server()
        server.tournaments = server.tournaments.map { it.copy(hideResultsFromRound = 3) }
        val reveals = mutableListOf<Boolean>()
        show(server) { revealed ->
            reveals += revealed
            server.tournaments = server.tournaments.map { it.copy(resultsRevealed = revealed) }
            AppResult.Success(Unit)
        }

        onNodeWithText("Players and the public do not see the results from round 3 on. Only admins see them.").assertExists()
        pressClock += 1.seconds
        onNodeWithText("Reveal results").performClick()
        settle()
        onNodeWithText("Reveal the results?").assertExists()
        pressClock += 1.seconds
        onAllNodesWithText("Reveal results").onLast().performClick()
        settle()
        assertEquals(listOf(true), reveals)
        onNodeWithText("The results are revealed: everyone sees the ranking.").assertExists()

        pressClock += 1.seconds

        onNodeWithText("Hide again").performClick()
        settle()
        onNodeWithText("Hide the results again?").assertExists()
        pressClock += 1.seconds
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        settle()
        onNodeWithText("Hide the results again?").assertDoesNotExist()
        pressClock += 1.seconds
        onNodeWithText("Hide again").performClick()
        settle()
        pressClock += 1.seconds
        onAllNodesWithText("Hide again").onLast().performClick()
        settle()
        assertEquals(listOf(true, false), reveals)
        onNodeWithText("Players and the public do not see the results from round 3 on. Only admins see them.").assertExists()
    }

    @Test
    fun aRevealThatFailsShowsTheError() = runComposeUiTest {
        val server = server()
        server.tournaments = server.tournaments.map { it.copy(hideResultsFromRound = 2) }
        show(server) { AppResult.Failure(AppError.Network) }

        pressClock += 1.seconds

        onNodeWithText("Reveal results").performClick()
        settle()
        pressClock += 1.seconds
        onAllNodesWithText("Reveal results").onLast().performClick()
        settle()
        onNodeWithText("Players and the public do not see the results from round 2 on. Only admins see them.").assertExists()
        onNodeWithText("Reveal the results?").assertDoesNotExist()
    }

    @Test
    fun aClockChangeWithoutNetworkWaitsAndSaysSo() = runComposeUiTest {
        val server = server().apply { clockError = AppError.Network }
        show(server)

        onNodeWithText("Start").performClick()
        settle()

        onNodeWithText("No connection. The Timer sends the change when the network is back.").assertExists()
    }
}
