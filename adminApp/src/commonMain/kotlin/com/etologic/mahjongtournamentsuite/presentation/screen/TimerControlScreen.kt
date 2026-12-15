package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.Telemetry
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerControlAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerKind
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeSelector
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.open_another_projection
import mahjongtournamentsuite.adminapp.generated.resources.open_projection
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_display
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_best_hand
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_best_hand_score
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_best_table
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_chicken_hand
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_alerts_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_control
import mahjongtournamentsuite.adminapp.generated.resources.timer_control_not_open_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_control_not_open_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock

/**
 * Timer control (Ernesto, 2026-11-30): the Timer button opens it, as the ranking button opens Ranking control. The clock
 * of the round is run from here, with the buttons of Round control, and the Timer opens from here in one projection or
 * more, which show only the round and the clock. [tournamentId] null runs the Timer without a tournament, whose clock
 * lives only on this computer.
 */
@Composable
fun TimerControlScreen(
    tournamentId: String?,
    initialRound: Int,
    /** Opens one more projection of the Timer, at [round]. */
    onOpenProjection: (round: Int) -> Unit,
    onBack: () -> Unit,
) {
    val repository = koinInject<TournamentRepository>()
    val telemetry = LocalTelemetry.current
    val controller = remember(tournamentId) { RoundTimerController(repository, tournamentId, initialRound, telemetry = telemetry) }
    TimerControlContent(
        controller = controller,
        tournamentId = tournamentId,
        loadTables = { mode ->
            if (tournamentId == null) AppResult.Success(emptyList()) else repository.listTournamentTables(tournamentId, null, mode)
        },
        onOpenProjection = onOpenProjection,
        onBack = onBack,
    )
}

@Composable
internal fun TimerControlContent(
    controller: RoundTimerController,
    tournamentId: String?,
    loadTables: suspend (mode: RefreshMode) -> AppResult<List<TournamentTable>>,
    onOpenProjection: (round: Int) -> Unit,
    onBack: () -> Unit,
    deviceNowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    val key = timerKey(tournamentId)
    val state by controller.state.collectAsState()
    val projections by TimerDisplayLink.openProjections.collectAsState()
    val open = !projections[key].isNullOrEmpty()
    val controls by TimerDisplayLink.control.collectAsState()
    val display = controls[key] ?: TimerDisplayControl()

    // A projection that is already open says so; the look set before stays.
    DisposableEffect(key) {
        TimerDisplayLink.hello(key)
        onDispose { }
    }
    // The projections follow the round and the clock of this screen at once, without waiting for the server.
    LaunchedEffect(key, state.roundId, state.clocks, state.serverOffsetMs) {
        TimerDisplayLink.updateControl(key) {
            it.copy(roundId = state.roundId, clocks = state.clocks.map { clock -> clock.shared() }, serverOffsetMs = state.serverOffsetMs)
        }
    }
    // The projection is counted as the screen view of the Timer, and the buttons of the clock as round_clock. The
    // button that opens it counts timer_control.
    val telemetry = LocalTelemetry.current
    val openProjection = {
        telemetry.timerControl(
            TelemetryTimerControlAction.PROJECTION_OPENED,
            if (tournamentId == null) TelemetryTimerKind.INDEPENDENT else TelemetryTimerKind.TOURNAMENT,
        )
        onOpenProjection(state.roundId)
    }
    fun change(update: (TimerDisplayControl) -> TimerDisplayControl) = TimerDisplayLink.updateControl(key, update)

    RoundControlContent(
        controller = controller,
        loadTables = loadTables,
        onBack = onBack,
        deviceNowMs = deviceNowMs,
        parts = RoundControlParts.CLOCK,
        title = stringResource(Res.string.timer_control),
        actions = {
            // With a projection open, it opens one more: the room can have several screens.
            AppTopBarButton(
                text = stringResource(if (open) Res.string.open_another_projection else Res.string.open_projection),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = openProjection,
            )
        },
        topContent = {
            if (!open) {
                // Centered like the other cards of the screen, Clock and Display (Ernesto, 2026-12-02).
                SectionCard(
                    modifier = Modifier.fillMaxWidth().testTag("timer_control_not_open"),
                    title = stringResource(Res.string.timer_control_not_open_title),
                    titleStyle = MaterialTheme.typography.titleLarge.holdingTitle(),
                    centerTitle = true,
                ) {
                    Text(stringResource(Res.string.timer_control_not_open_message), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    FocusedButton(onClick = openProjection, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                        ButtonText(stringResource(Res.string.open_projection))
                    }
                }
            }
        },
        sideCard = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                TimerDisplayCard(display, tournament = state.tournament, independent = state.independent, modifier = Modifier.fillMaxWidth(), change = ::change)
                // The alerts of the hands: only the kinds that the tournament counts (Ernesto, 2026-11-30).
                state.tournament?.let { tournament ->
                    val kinds = buildList {
                        if (tournament.countBestHands) add(TimerAlertKind.BEST_HAND)
                        if (tournament.countChickenHands) add(TimerAlertKind.CHICKEN_HAND)
                        if (tournament.countBestHandScores) add(TimerAlertKind.BEST_HAND_SCORE)
                        if (tournament.countBestTableScores) add(TimerAlertKind.BEST_TABLE_SCORE)
                    }
                    if (!state.independent && kinds.isNotEmpty()) TimerAlertsCard(kinds, Modifier.fillMaxWidth())
                }
            }
        },
    )
}

/** Counts `timer_control` with [action] and its [kind]: the Timer kind of a projection, the alert kind of a switch. */
internal fun Telemetry.timerControl(action: String, kind: String) {
    event(TelemetryEvent.TIMER_CONTROL, mapOf(TelemetryParam.ACTION to action, TelemetryParam.KIND to kind))
}

/** The switches of the alerts that the projections show over the clock, on by default and saved on this device. */
@Composable
private fun TimerAlertsCard(kinds: List<TimerAlertKind>, modifier: Modifier) {
    val telemetry = LocalTelemetry.current
    val switches by TimerAlertSettings.all.collectAsState()
    SectionCard(
        modifier = modifier.testTag("timer_alerts_card"),
        title = stringResource(Res.string.timer_alerts_title),
        titleStyle = MaterialTheme.typography.titleLarge.holdingTitle(),
        centerTitle = true,
        verticalSpacing = 12.dp,
        // What the alerts do, in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
        titleAction = { InfoTip(stringResource(Res.string.timer_alerts_message)) },
    ) {
        kinds.forEach { kind ->
            MtsSwitchRow(
                checked = switches[kind] ?: true,
                onCheckedChange = { on ->
                    TimerAlertSettings.set(kind, on)
                    telemetry.timerControl(if (on) TelemetryTimerControlAction.ALERT_ON else TelemetryTimerControlAction.ALERT_OFF, kind.telemetryKind)
                },
                modifier = Modifier.testTag("timer_alert_switch_${kind.key}"),
            ) {
                Text(
                    stringResource(
                        when (kind) {
                            TimerAlertKind.BEST_HAND -> Res.string.timer_alerts_best_hand
                            TimerAlertKind.CHICKEN_HAND -> Res.string.timer_alerts_chicken_hand
                            TimerAlertKind.BEST_TABLE_SCORE -> Res.string.timer_alerts_best_table
                            TimerAlertKind.BEST_HAND_SCORE -> Res.string.timer_alerts_best_hand_score
                        },
                    ),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** How the projections look: the logos, the theme and the language. */
@Composable
private fun TimerDisplayCard(
    control: TimerDisplayControl,
    tournament: Tournament?,
    independent: Boolean,
    modifier: Modifier,
    change: ((TimerDisplayControl) -> TimerDisplayControl) -> Unit,
) {
    SectionCard(
        modifier = modifier,
        title = stringResource(Res.string.ranking_control_display),
        titleStyle = MaterialTheme.typography.titleLarge.holdingTitle(),
        centerTitle = true,
        verticalSpacing = 12.dp,
    ) {
        // A Timer without a tournament shows no logos.
        // The same switches as in the Ranking control: each logo with a small copy, the co-organizers too (Ernesto,
        // 2026-12-01).
        if (!independent) {
            ProjectionLogoSwitches(
                tournament = tournament,
                showOrganizerLogo = control.showOrganizerLogo,
                onShowOrganizerLogo = { show -> change { it.copy(showOrganizerLogo = show) } },
                hiddenCoOrganizerLogos = control.hiddenCoOrganizerLogos,
                onShowCoOrganizerLogo = { id, show -> change { it.withCoOrganizerLogo(id, show) } },
                showEmaLogo = control.showEmaLogo,
                onShowEmaLogo = { show -> change { it.copy(showEmaLogo = show) } },
                testTagPrefix = "timer_control",
            )
        }
        // The theme of the projected Timer, not of this screen.
        val preference = when (control.dark) {
            null -> ThemePreference.System
            false -> ThemePreference.Light
            true -> ThemePreference.Dark
        }
        val select: (ThemePreference) -> Unit = { option ->
            change {
                it.copy(
                    dark = when (option) {
                        ThemePreference.System -> null
                        ThemePreference.Light -> false
                        ThemePreference.Dark -> true
                    },
                )
            }
        }
        CompositionLocalProvider(
            LocalThemeController provides ThemeController(
                preference = preference,
                isDarkTheme = control.dark == true,
                onTogglePreference = { select(preference.next()) },
                onSelectPreference = select,
            ),
        ) {
            ThemeSelector()
        }
        // The language that the room reads, English by default (Ernesto, 2026-11-29).
        ProjectionLanguageSelector(Projection.TIMER, Modifier.fillMaxWidth())
    }
}
