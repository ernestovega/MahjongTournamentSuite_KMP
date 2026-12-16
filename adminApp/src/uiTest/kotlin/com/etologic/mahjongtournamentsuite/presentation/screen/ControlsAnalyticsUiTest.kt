package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryDialogChoice
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryQrControlAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerAlertKind
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerControlAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerKind
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.UnsavedChangesDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.RecordingTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The analytics of the work of 26-nov to 2-dic (Ernesto, 2026-12-02): Timer control, the alerts over the projected
 * Timer, QR control and the dialogs that ask before going on.
 */
@OptIn(ExperimentalTestApi::class)
class ControlsAnalyticsUiTest {
    private val telemetry = RecordingTelemetry()

    @BeforeTest
    @AfterTest
    fun forget() {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
    }

    private fun ComposeUiTest.show(content: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(LocalTelemetry provides telemetry) {
            MtsTheme(useDarkTheme = false) {
                TrackedScreen("Tournament") { content() }
            }
        }
    }

    private fun events(name: String) = telemetry.events.filter { it.first == name }.map { it.second }

    @Test
    fun timerControlCountsTheProjectionAndTheSwitchesOfTheAlerts() = runComposeUiTest {
        val now = 1_000_000_000L
        val server = FakeTournamentRepository().apply {
            tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 3, countBestHands = true))
            serverNowMs = now
        }
        val controller = RoundTimerController(server, "t1", 1, deviceNowMs = { now })
        show {
            TimerControlContent(
                controller = controller,
                tournamentId = "t1",
                loadTables = { AppResult.Success(emptyList()) },
                onOpenProjection = {},
                onBack = {},
                deviceNowMs = { now },
            )
        }
        mainClock.advanceTimeBy(500)
        waitForIdle()

        onAllNodesWithText("Open projection").onFirst().performClick()
        onNodeWithTag("timer_alert_switch_bestHand").performScrollTo().performClick()
        onNodeWithTag("timer_alert_switch_bestHand").performScrollTo().performClick()

        assertEquals(
            listOf(
                mapOf<String, Any>(TelemetryParam.ACTION to TelemetryTimerControlAction.PROJECTION_OPENED, TelemetryParam.KIND to TelemetryTimerKind.TOURNAMENT),
                mapOf(TelemetryParam.ACTION to TelemetryTimerControlAction.ALERT_OFF, TelemetryParam.KIND to TelemetryTimerAlertKind.BEST_HAND),
                mapOf(TelemetryParam.ACTION to TelemetryTimerControlAction.ALERT_ON, TelemetryParam.KIND to TelemetryTimerAlertKind.BEST_HAND),
            ),
            events(TelemetryEvent.TIMER_CONTROL),
        )
    }

    @Test
    fun theTimerWithoutATournamentCountsItsProjectionAsIndependent() = runComposeUiTest {
        val controller = RoundTimerController(FakeTournamentRepository(), null, 1)
        show {
            TimerControlContent(controller = controller, tournamentId = null, loadTables = { AppResult.Success(emptyList()) }, onOpenProjection = {}, onBack = {})
        }
        waitForIdle()
        onAllNodesWithText("Open projection").onFirst().performClick()

        assertEquals(listOf<Any?>(TelemetryTimerKind.INDEPENDENT), events(TelemetryEvent.TIMER_CONTROL).map { it[TelemetryParam.KIND] })
    }

    @Test
    fun aProjectedTimerCountsEachAlertItShows() = runComposeUiTest {
        val alerts = listOf(
            ShownTimerAlert(TimerHandAlert.BestHand(playerId = 1, roundId = 1, tableId = 1, handId = 1, handScore = 88), name = "Ana", country = "ES", photoUrl = null),
            ShownTimerAlert(TimerHandAlert.ChickenHand(playerId = 2, roundId = 1, tableId = 1, handId = 2), name = "Kenji", country = "JP", photoUrl = null),
        )
        show { TimerHandAlerts(tournamentId = "t1", presenter = null, initialAlerts = alerts) }
        mainClock.advanceTimeBy(30_000)
        waitForIdle()

        assertEquals(
            listOf<Any?>(TelemetryTimerAlertKind.BEST_HAND, TelemetryTimerAlertKind.CHICKEN_HAND),
            events(TelemetryEvent.TIMER_ALERT_SHOWN).map { it[TelemetryParam.KIND] },
        )
    }

    @Test
    fun theScreenshotsOfAnAlertCountNothing() = runComposeUiTest {
        val alert = ShownTimerAlert(TimerHandAlert.BestHand(playerId = 1, roundId = 1, tableId = 1, handId = 1, handScore = 88), name = "Ana", country = "ES", photoUrl = null)
        show { TimerHandAlerts(tournamentId = "t1", presenter = null, initialAlerts = listOf(alert), holdForever = true) }
        mainClock.advanceTimeBy(2_000)
        waitForIdle()

        assertEquals(emptyList(), events(TelemetryEvent.TIMER_ALERT_SHOWN))
    }

    @Test
    fun qrControlCountsTheButtonsThatOpenTheProjection() = runComposeUiTest {
        show { TableQrControlScreen(tournamentName = "Open", link = "https://example.org/t/1", onOpenProjection = {}, onBack = {}) }
        waitForIdle()
        onNodeWithTag("table_qr_control_not_open").assertExists()
        onAllNodesWithText("Open projection").onFirst().performClick()

        assertEquals(listOf(mapOf<String, Any>(TelemetryParam.ACTION to TelemetryQrControlAction.PROJECTION_OPENED)), events(TelemetryEvent.QR_CONTROL))
    }

    @Test
    fun qrControlCountsNothingWhileTheTournamentLoads() = runComposeUiTest {
        show { TableQrControlScreen(tournamentName = null, link = null, onOpenProjection = {}, onBack = {}) }
        waitForIdle()

        assertEquals(emptyList(), events(TelemetryEvent.QR_CONTROL))
    }

    @Test
    fun theWarningOfUnsavedChangesCountsTheChoice() = runComposeUiTest {
        show { UnsavedChangesDialog(isSaving = false, onSave = {}, onDiscard = {}, onCancel = {}) }
        onNodeWithText("Save").performClick()
        onNodeWithText("Discard").performClick()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()

        assertEquals(
            listOf(TelemetryDialogChoice.SAVE, TelemetryDialogChoice.DISCARD, TelemetryDialogChoice.CANCEL).map {
                mapOf<String, Any>(TelemetryParam.DIALOG to "UnsavedChanges", TelemetryParam.ACTION to it, TelemetryParam.SCREEN to "Tournament")
            },
            events(TelemetryEvent.DIALOG_CHOICE),
        )
    }

    @Test
    fun theWarningOfHandsWithoutDoneCountsTheChoice() = runComposeUiTest {
        show { HandsNotDoneDialog(hands = listOf(HandNotDone(1, 1, 1)), onMarkDoneAndSave = {}, onSave = {}, onDismiss = {}) }
        onNodeWithTag("handsNotDoneMarkAndSave").performScrollTo().performClick()
        onNodeWithTag("handsNotDoneSave").performScrollTo().performClick()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()

        assertEquals(
            listOf(TelemetryDialogChoice.MARK_DONE_AND_SAVE, TelemetryDialogChoice.SAVE, TelemetryDialogChoice.CANCEL),
            events(TelemetryEvent.DIALOG_CHOICE).map { it[TelemetryParam.ACTION] },
        )
        assertEquals(setOf<Any?>("HandsNotDone"), events(TelemetryEvent.DIALOG_CHOICE).map { it[TelemetryParam.DIALOG] }.toSet())
    }
}
