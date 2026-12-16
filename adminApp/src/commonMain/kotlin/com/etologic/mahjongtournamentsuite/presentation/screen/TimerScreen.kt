package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.em
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.GongIcon
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.EmaLogo
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.components.toDigitsInput
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.GangOfThreeFontFamily
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.contentDescription
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberScreenThemeController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.decrease_round
import mahjongtournamentsuite.adminapp.generated.resources.enter_remaining_time_in_minutes
import mahjongtournamentsuite.adminapp.generated.resources.increase_round
import mahjongtournamentsuite.adminapp.generated.resources.remaining_time
import mahjongtournamentsuite.adminapp.generated.resources.reset_timer
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.set
import mahjongtournamentsuite.adminapp.generated.resources.set_time
import mahjongtournamentsuite.adminapp.generated.resources.time_is_up
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_resume
import mahjongtournamentsuite.adminapp.generated.resources.timer_gong_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_late_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_load_failed
import mahjongtournamentsuite.adminapp.generated.resources.timer_manual_warning
import mahjongtournamentsuite.adminapp.generated.resources.timer_offline
import mahjongtournamentsuite.adminapp.generated.resources.timer_pause
import mahjongtournamentsuite.adminapp.generated.resources.timer_paused
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_reset_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_start
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_started_ago_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.timer_stop_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_tournament_completed
import mahjongtournamentsuite.adminapp.generated.resources.timer_waiting_gong
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button

@Composable
fun TimerStandaloneScreen(
    /** Null opens a Timer without a tournament, which keeps its clock on this device. */
    tournamentId: String?,
    initialRound: Int = 1,
    /** The time of this device. The screenshots fix it. */
    deviceNowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    /**
     * True: the room sees the Timer with no buttons, and the Timer control in another window or tab runs it (Ernesto,
     * 2026-11-30). False: the buttons are on the Timer itself, as on Android and iOS.
     */
    separateControls: Boolean = timerControlsInSeparateScreen,
    /** Alerts on screen from the start, held there. The screenshots set them. */
    initialAlerts: List<ShownTimerAlert> = emptyList(),
    /** False plays the [initialAlerts] in and out, one after the other, as the room sees them. */
    holdInitialAlerts: Boolean = true,
) {
    val themeController = rememberScreenThemeController()
    val repository = koinInject<TournamentRepository>()
    val telemetry = LocalTelemetry.current
    val controller = remember(tournamentId) { RoundTimerController(repository, tournamentId, initialRound, telemetry = telemetry, deviceNowMs = deviceNowMs) }

    val state by controller.state.collectAsState()
    // How much the screen darkens behind the big gong: the logos darken with it, as the rest of the Timer does.
    val gongShade = remember { mutableFloatStateOf(0f) }
    var showOrganizerLogo by rememberSaveable { mutableStateOf(true) }
    var showEmaLogo by rememberSaveable { mutableStateOf(true) }

    // The projection tells its control that it is open, and follows the round, the clock and the look that it sets.
    val key = timerKey(tournamentId)
    val projectionId = remember { newProjectionId() }
    DisposableEffect(key) {
        TimerDisplayLink.opened(key, projectionId)
        onDispose { TimerDisplayLink.closed(key, projectionId) }
    }
    val linked by TimerDisplayLink.control.collectAsState()
    val display = linked[key]
    LaunchedEffect(display) { display?.let(controller::follow) }
    val dark = if (separateControls) display?.dark ?: themeController.isDarkTheme else themeController.isDarkTheme

    MtsTheme(useDarkTheme = dark) {
        // The room sees the color of the main organizer of the tournament, not the green of the suite.
        MtsBrandTheme(state.tournament?.let { organizationColor(it.primaryColor) }) {
            Surface(modifier = Modifier.fillMaxSize().appFocusGroup()) {
                // Edge to edge: the background fills the whole window, the content stays clear of the system bars and the cutout.
                // The shade behind the big gong darkens the whole screen, the logos too, so it covers this Box.
                val shadeArea = remember { GongShadeArea() }
                Box(modifier = Modifier.fillMaxSize().safeDrawingPadding().onPlaced { shadeArea.root = it }) {
                    val compact = LocalCompactLayout.current
                    val wideProjection = separateControls && !compact
                    // On a phone the logos go on their own line under the buttons, so they never cover the text or the
                    // buttons of the Timer.
                    val bottomLogos = compact && state.tournament != null
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            TimerContent(
                                controller = controller,
                                themePreference = themeController.preference,
                                onToggleTheme = themeController.onTogglePreference,
                                deviceNowMs = deviceNowMs,
                                logoBand = if (state.tournament != null && !compact) {
                                    // The projection has the header of the projected ranking: the name of the tournament
                                    // over the logos of its organizers. The round lines up with the whole of it.
                                    TimerLogoBand(top = 24.dp, height = if (separateControls) TIMER_HEADER_HEIGHT else TIMER_LOGO_SIZE)
                                } else {
                                    null
                                },
                                separateControls = separateControls,
                                gongShade = gongShade,
                                shadeArea = shadeArea,
                            )
                        }
                        state.tournament?.takeIf { bottomLogos }?.let { tournament ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = MtsTheme.spacing.lg, end = MtsTheme.spacing.lg, bottom = MtsTheme.spacing.lg),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                TimerLogos(
                                    tournament = tournament,
                                    running = state.isRunning || separateControls,
                                    logoSize = TIMER_COMPACT_LOGO_SIZE,
                                    showOrganizerLogo = if (separateControls) display?.showOrganizerLogo ?: true else showOrganizerLogo,
                                    onShowOrganizerLogo = { showOrganizerLogo = it },
                                    showEmaLogo = if (separateControls) display?.showEmaLogo ?: true else showEmaLogo,
                                    onShowEmaLogo = { showEmaLogo = it },
                                    gongShade = gongShade,
                                    organizerModifier = Modifier,
                                    emaModifier = Modifier,
                                )
                            }
                        }
                    }
                    // The logos of the main organizer (when it has one) and of the EMA: the header of the ranking on a
                    // projection, the top corners of a wide screen with the buttons, and their own line on a phone.
                    if (wideProjection) {
                        state.tournament?.let { tournament ->
                            TimerProjectionHeader(tournament, display ?: TimerDisplayControl(), gongShade)
                        }
                    }
                    state.tournament?.takeIf { !wideProjection && !bottomLogos }?.let { tournament ->
                        TimerLogos(
                            tournament = tournament,
                            running = state.isRunning || separateControls,
                            logoSize = TIMER_LOGO_SIZE,
                            showOrganizerLogo = if (separateControls) display?.showOrganizerLogo ?: true else showOrganizerLogo,
                            onShowOrganizerLogo = { showOrganizerLogo = it },
                            showEmaLogo = if (separateControls) display?.showEmaLogo ?: true else showEmaLogo,
                            onShowEmaLogo = { showEmaLogo = it },
                            gongShade = gongShade,
                            organizerModifier = Modifier.align(Alignment.TopStart).padding(24.dp),
                            emaModifier = Modifier.align(Alignment.TopEnd).padding(24.dp),
                        )
                    }
                    // A new best hand of the tournament and every chicken hand, big over the clock for a few seconds
                    // (Ernesto, 2026-11-30). A Timer without a tournament has no hands.
                    if (tournamentId != null) {
                        TimerHandAlerts(
                            tournamentId = tournamentId,
                            presenter = if (initialAlerts.isEmpty()) koinInject<RankingPresenter>() else null,
                            initialAlerts = initialAlerts,
                            holdForever = initialAlerts.isNotEmpty() && holdInitialAlerts,
                            // Below zero after the end, so an alert waits only a few seconds past it: the clock stays at
                            // 0:00 once the time is over, and a remaining time held at zero kept every alert waiting.
                            remainingMs = { state.alertRemainingMs(deviceNowMs()) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * The top corners of the projected Timer, as in the projected ranking (Ernesto, 2026-12-01): the tournament in the
 * upper left corner with the logos of its organizer and co-organizers under it, and the logo of the EMA in the upper
 * right corner. The switches of each logo are in the Timer control.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BoxScope.TimerProjectionHeader(tournament: Tournament, display: TimerDisplayControl, gongShade: MutableFloatState) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 32.dp, top = 24.dp)
                .widthIn(max = maxWidth * 0.3f)
                .shadedBy(gongShade),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            Text(
                text = tournament.name.trim(),
                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 0.08.em),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("timer_tournament_line"),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                tournament.mainOrganizerLogo()?.takeIf { display.showOrganizerLogo }?.let { logoUrl ->
                    OrganizationLogo(name = tournament.mainOrganizerName(), logoUrl = logoUrl, primaryColor = tournament.primaryColor, size = TIMER_HEADER_LOGO_SIZE)
                }
                tournament.coOrganizersWithLogo()
                    .filter { it.id !in display.hiddenCoOrganizerLogos }
                    .forEach { OrganizationLogo(it, size = TIMER_HEADER_LOGO_SIZE) }
            }
        }
        if (display.showEmaLogo) {
            Box(Modifier.align(Alignment.TopEnd).padding(24.dp).shadedBy(gongShade)) { EmaLogo(size = TIMER_LOGO_SIZE) }
        }
    }
}

/** The logos of the organizers under the name of the tournament, as in the projected ranking. */
private val TIMER_HEADER_LOGO_SIZE = 88.dp

/** The name of the tournament and the logos under it: the band where the round lines up. */
private val TIMER_HEADER_HEIGHT = 128.dp

/** A name for one open projection, so the control counts them apart. */
internal fun newProjectionId(): String = kotlin.random.Random.nextLong().toULong().toString(36)

/** The logo of the main organizer (when it has one) and the EMA logo, each with its switch while the clock stops. */
@Composable
private fun TimerLogos(
    tournament: Tournament,
    running: Boolean,
    logoSize: Dp,
    showOrganizerLogo: Boolean,
    onShowOrganizerLogo: (Boolean) -> Unit,
    showEmaLogo: Boolean,
    onShowEmaLogo: (Boolean) -> Unit,
    gongShade: MutableFloatState,
    organizerModifier: Modifier,
    emaModifier: Modifier,
) {
    // The EMA logo stays on the right even when the organizer has no logo.
    val organizerLogo = tournament.mainOrganizerLogo()
    if (organizerLogo != null) {
        ProjectionLogo(
            running = running,
            showWhileRunning = showOrganizerLogo,
            onShowWhileRunningChange = onShowOrganizerLogo,
            modifier = organizerModifier.shadedBy(gongShade),
        ) {
            OrganizationLogo(
                name = tournament.mainOrganizerName(),
                logoUrl = organizerLogo,
                primaryColor = tournament.primaryColor,
                size = logoSize,
            )
        }
    } else {
        Spacer(organizerModifier)
    }
    ProjectionLogo(
        running = running,
        showWhileRunning = showEmaLogo,
        onShowWhileRunningChange = onShowEmaLogo,
        modifier = emaModifier.shadedBy(gongShade),
    ) {
        EmaLogo(size = logoSize)
    }
}

/** Where the logos at the top of a wide screen start and how tall they are, so the round lines up with them. */
internal class TimerLogoBand(val top: Dp, val height: Dp)

/** The logos of the main organizer and of the EMA: big on a wide screen, small on a phone. */
private val TIMER_LOGO_SIZE = 120.dp
private val TIMER_COMPACT_LOGO_SIZE = 72.dp

/** Below this width the buttons of the Timer go in a row under the gong, so they never cover it. */
private val STACKED_CONTROLS_MAX_WIDTH = 600.dp

/** The room the row of buttons takes under the gong. */
private val STACKED_CONTROLS_HEIGHT = 56.dp

/** Pause and Stop while the round runs: almost invisible, so the room sees only the clock. They still work. */
private const val RUNNING_CONTROLS_ALPHA = 0.15f

/** The time behind the big gong: faint and smaller, until the strike. */
private const val GONG_TIME_ALPHA = 0.14f
private const val GONG_TIME_SCALE = 0.72f

/** A start seen within this time rings the gong on a Timer that did not strike it. An older one only shows the time. */
private const val FRESH_START_MS = 15_000L

/** How often the Timer reads the clocks of the server, to follow a Play or a Pause on another Timer. */
private const val CLOCK_POLL_MS = 5_000L

@Composable
internal fun TimerContent(
    controller: RoundTimerController,
    themePreference: ThemePreference,
    onToggleTheme: () -> Unit,
    deviceNowMs: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    /** The line of the logos at the top of a wide screen, or null when there are none there. */
    logoBand: TimerLogoBand? = null,
    /**
     * True: the room sees only the round, the clock and the bar, with no buttons, and the Timer control of another window
     * or tab runs it ([TimerDisplayLink]). False: the buttons are on the Timer itself, as on Android and iOS.
     */
    separateControls: Boolean = false,
    /** Set to how much the screen darkens behind the big gong, from 0 to 1, for what the Timer draws around it. */
    gongShade: MutableFloatState? = null,
    /** The area the shade behind the big gong covers. Null: the Timer itself. */
    shadeArea: GongShadeArea? = null,
) {
    val scope = rememberCoroutineScope()
    val state by controller.state.collectAsState()
    val roundDownFocusRequester = remember { FocusRequester() }
    val roundUpFocusRequester = remember { FocusRequester() }
    val startFocusRequester = remember { FocusRequester() }
    val resetFocusRequester = remember { FocusRequester() }
    val stopFocusRequester = remember { FocusRequester() }
    val setTimeFocusRequester = remember { FocusRequester() }
    val themeFocusRequester = remember { FocusRequester() }
    val languageFocusRequester = remember { FocusRequester() }

    LaunchedEffect(controller) {
        while (true) {
            controller.refresh()
            delay(CLOCK_POLL_MS)
        }
    }
    val now by produceState(deviceNowMs()) {
        while (true) {
            delay(200)
            value = deviceNowMs()
        }
    }

    val isRunning = state.isRunning
    val isStarted = state.isStarted
    val roundNum = state.roundId
    val maxTimeSeconds = state.totalSeconds()
    val timeLeftSeconds = state.remainingSeconds(now)
    val hasFinished = isStarted && timeLeftSeconds <= 0L
    // Stop ends a started round before its time is over. A Timer without a tournament has no round to end.
    val canStop = isStarted && !hasFinished && !state.independent && state.canControl
    // Only a Timer without a tournament picks its round. The Timer of a tournament follows the tournament.
    // The round changes only while it is stopped, so a running round stays on screen.
    val showRoundButtons = !separateControls && (!isRunning || hasFinished)
    // Once the time is over, Pause and the gong have nothing to do. Reset and "Set time" stay, to fix the clock.
    val showControls = !separateControls && (!isRunning || hasFinished)
    // The first control takes the focus of the gong when the gong is hidden.
    val resetRequester = if (hasFinished) startFocusRequester else resetFocusRequester

    var dialog by remember { mutableStateOf<TimerDialog?>(null) }

    // A round that waits for its start shows the big gong over its time: striking it starts the round (Ernesto,
    // 2026-12-01). It waits for the clocks of the server, so it never shows for a round that already runs.
    val reduceMotion = rememberReduceMotion()
    // The gong is for the room: a round that cannot start yet (open tables or a round in play before it) shows the
    // restriction to the organizer first, and no gong at all until it is solved (Ernesto, 15-dic-2026).
    val startBlock = state.startBlock(now)
    LaunchedEffect(controller, roundNum) { controller.refreshPreviousTables() }
    val waitingForGong = state.clocksLoaded && !isStarted && state.canControl && state.startChecked && startBlock == null
    val gong = rememberGongStageState(key = roundNum, waiting = waitingForGong)
    GongStageSync(
        gong = gong,
        waiting = waitingForGong,
        reduceMotion = reduceMotion,
        // The room hears the gong of a start made just now in the Timer control, not of one made long ago.
        ringWhenStarted = {
            val current = controller.state.value
            val startedAt = current.clock?.startedAtMs
            startedAt != null && current.serverNow(deviceNowMs()) - startedAt in 0L..FRESH_START_MS
        },
    )
    val gongShown = gong.visible
    // The screen darkens around the gong like behind the alerts, and lights up again as the gong goes.
    val ownShadeArea = remember { GongShadeArea() }
    val shade = shadeArea ?: ownShadeArea
    if (gongShade != null) {
        LaunchedEffect(gong) { snapshotFlow { 1f - gong.reveal.value }.collect { gongShade.floatValue = it } }
    }

    LaunchedEffect(gongShown) {
        if (!separateControls) runCatching { startFocusRequester.requestFocus() }
    }

    val progress = if (maxTimeSeconds <= 0L) {
        0f
    } else {
        ((maxTimeSeconds - timeLeftSeconds).toFloat() / maxTimeSeconds.toFloat()).coerceIn(0f, 1f)
    }

    val isRed = maxTimeSeconds >= 3600L && isStarted && timeLeftSeconds <= 900L
    val timeColor = if (isRed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface

    val gangFontFamily = GangOfThreeFontFamily()
    val timeText = formatHms(timeLeftSeconds)
    val sampleText = remember(maxTimeSeconds) {
        val hours = (maxTimeSeconds / 3600L).coerceAtLeast(0L).toString()
        val digits = hours.length.coerceAtLeast(1)
        "${"8".repeat(digits)}:88:88"
    }

    // A confirmation whose action waits for the server: it stays open with a spinner in its button (Ernesto, 15-dic-2026).
    var confirming by remember { mutableStateOf(false) }

    // The dialogs are tools of the organizer: the colors of the admin app, not the color of the organizer.
    AdminDialogTheme {
        when (val open = dialog) {
            TimerDialog.SetTime -> MinutesDialog(
                name = "SetRemainingTime",
                title = stringResource(Res.string.remaining_time),
                message = stringResource(Res.string.enter_remaining_time_in_minutes),
                initialMinutes = ((timeLeftSeconds + 59) / 60).coerceAtLeast(1),
                allowZero = false,
                onApply = { minutes ->
                    dialog = null
                    scope.launch { controller.setRemainingMinutes(minutes) }
                },
                onDismiss = { dialog = null },
            )
            TimerDialog.StartedAgo -> MinutesDialog(
                name = "RoundStartedAgo",
                title = stringResource(Res.string.timer_started_ago_title),
                message = stringResource(Res.string.timer_started_ago_message),
                initialMinutes = 0,
                allowZero = true,
                onApply = { minutes ->
                    dialog = null
                    scope.launch { controller.startedMinutesAgo(minutes.toInt()) }
                },
                onDismiss = { dialog = null },
            )
            TimerDialog.ConfirmStop -> TrackedDialog("ConfirmRoundStop") {
                AlertDialog(
                    modifier = Modifier.appFocusGroup(),
                    onDismissRequest = { if (!confirming) dialog = null },
                    title = { MtsDialogTitle(stringResource(Res.string.timer_stop_confirm_title)) },
                    text = { MtsDialogText(stringResource(Res.string.timer_stop_confirm_message)) },
                    confirmButton = {
                        // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                        MtsDialogButtons {
                            Button(
                                onClick = {
                                    if (!confirming) {
                                        confirming = true
                                        scope.launch {
                                            controller.stop()
                                            confirming = false
                                            dialog = null
                                        }
                                    }
                                },
                            ) {
                                BusyButtonText(stringResource(Res.string.timer_stop_confirm), busy = confirming)
                            }

                            FocusedTextButton(onClick = { dialog = null }, enabled = !confirming) {
                                ButtonText(stringResource(Res.string.cancel))
                            }
                        }
                    },
                )
            }
            null -> Unit
        }

        PreviousRoundDialogs(state, controller)

        if (state.confirmReset) {
            TrackedDialog("ConfirmRoundReset") {
                AlertDialog(
                    modifier = Modifier.appFocusGroup(),
                    onDismissRequest = { if (!confirming) controller.dismissResetConfirmation() },
                    title = { MtsDialogTitle(stringResource(Res.string.timer_reset_confirm_title)) },
                    text = { MtsDialogText(stringResource(Res.string.timer_reset_confirm_message)) },
                    confirmButton = {
                        // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                        MtsDialogButtons {
                            Button(
                                onClick = {
                                    if (!confirming) {
                                        confirming = true
                                        scope.launch {
                                            controller.reset(force = true)
                                            confirming = false
                                        }
                                    }
                                },
                            ) {
                                BusyButtonText(stringResource(Res.string.timer_reset_confirm), busy = confirming)
                            }

                            FocusedTextButton(onClick = { controller.dismissResetConfirmation() }, enabled = !confirming) {
                                ButtonText(stringResource(Res.string.cancel))
                            }
                        }
                    },
                )
            }
        }
    }

    // The time is centered on the screen (Ernesto, 2026-11-27): the round goes at the top, the bar and the buttons at
    // the bottom, and the time gets the room between equal margins above and below.
    Layout(
        contents = listOf(
            {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            // Beside the logos of a wide screen the round is centered on their line (Ernesto, 2026-11-27).
                            if (logoBand != null) {
                                Modifier.padding(top = logoBand.top, start = 24.dp, end = 24.dp).height(logoBand.height)
                            } else {
                                Modifier.padding(top = MtsTheme.spacing.lg, start = 24.dp, end = 24.dp)
                            },
                        ),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showRoundButtons) {
                        FocusedIconButton(
                            enabled = roundNum > 1,
                            onClick = { controller.selectRound(roundNum - 1) },
                            focusRequester = roundDownFocusRequester,
                            buttonModifier = Modifier
                                .size(32.dp)
                                .focusLoop(
                                    previous = languageFocusRequester,
                                    next = roundUpFocusRequester,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = stringResource(Res.string.decrease_round),
                                modifier = Modifier.size(18.dp.withTextScale()),
                            )
                        }
                    }
                    Text(
                        text = stringResource(Res.string.round_n, roundNum),
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 64.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        // A long word of another language ("Omgång 3") gets smaller, so the + button stays on a phone.
                        modifier = Modifier.weight(1f, fill = false).padding(horizontal = 8.dp),
                        maxLines = 1,
                        softWrap = false,
                        autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 64.sp, stepSize = 2.sp),
                    )
                    if (showRoundButtons) {
                        FocusedIconButton(
                            enabled = roundNum < state.numRounds,
                            onClick = { controller.selectRound(roundNum + 1) },
                            focusRequester = roundUpFocusRequester,
                            buttonModifier = Modifier
                                .size(32.dp)
                                .focusLoop(
                                    previous = roundDownFocusRequester,
                                    next = startFocusRequester,
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(Res.string.increase_round),
                                modifier = Modifier.size(18.dp.withTextScale()),
                            )
                        }
                    }
                }
            },
            {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val textMeasurer = rememberTextMeasurer()
                    val density = LocalDensity.current
                    val maxWidthPx = with(density) { maxWidth.roundToPx() }.coerceAtLeast(0)
                    val maxHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(0)
                    val baseStyle = MaterialTheme.typography.displayLarge.copy(fontFamily = gangFontFamily)

                    val fittedFontSize = remember(sampleText, maxWidthPx, maxHeightPx, gangFontFamily) {
                        findLargestFittingFontSize(
                            textMeasurer = textMeasurer,
                            text = sampleText,
                            style = baseStyle,
                            maxWidthPx = maxWidthPx,
                            maxHeightPx = maxHeightPx,
                        )
                    }

                    Text(
                        text = timeText,
                        style = baseStyle.copy(fontSize = fittedFontSize),
                        color = timeColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                // Behind the gong the time waits dim and small; it grows into its place after the strike.
                                val reveal = gong.reveal.value
                                alpha = GONG_TIME_ALPHA + (1f - GONG_TIME_ALPHA) * reveal
                                val scale = if (reduceMotion) 1f else GONG_TIME_SCALE + (1f - GONG_TIME_SCALE) * reveal
                                scaleX = scale
                                scaleY = scale
                            },
                    )
                    GongStage(
                        gong = gong,
                        enabled = state.canControl,
                        reduceMotion = reduceMotion,
                        contentDescription = stringResource(Res.string.timer_start),
                        focusRequester = startFocusRequester,
                        shadeArea = shade,
                        onStrike = { controller.play() },
                        stillWaiting = { !controller.state.value.isStarted },
                        modifier = if (separateControls) {
                            Modifier
                        } else {
                            Modifier.focusLoop(
                                previous = if (showRoundButtons) roundUpFocusRequester else languageFocusRequester,
                                next = resetFocusRequester,
                            )
                        },
                    )
                }
            },
            {
                Column(modifier = Modifier.fillMaxWidth()) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp),
                            color = if (isRed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // The texts for the organizer go to the Timer control when it runs the Timer.
                        val lateStart = if (separateControls) null else state.latePlannedStart(now)
                        val status = when {
                            state.loadFailed && state.tournament == null -> stringResource(Res.string.timer_load_failed)
                            state.tournamentCompleted -> stringResource(Res.string.timer_tournament_completed)
                            state.isOffline -> stringResource(Res.string.timer_offline)
                            hasFinished -> stringResource(Res.string.time_is_up)
                            isStarted && !isRunning -> stringResource(Res.string.timer_paused)
                            lateStart != null -> stringResource(Res.string.timer_late_start, lateStart)
                            !isStarted && !state.independent && !separateControls -> stringResource(Res.string.timer_waiting_gong)
                            else -> null
                        }
                        if (startBlock != null && !separateControls) {
                            StartBlockNotice(
                                block = startBlock,
                                closing = state.closingPreviousTables,
                                failure = state.closePreviousTablesFailure,
                                onClose = { scope.launch { controller.closePreviousTables() } },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (status != null) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (hasFinished || state.isOffline || state.loadFailed || lateStart != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                        }
                        // The plan B of the Timer: an admin decides by hand what the players can do in this round.
                        if (!state.independent && state.control.isManual && !separateControls) {
                            Text(
                                text = stringResource(Res.string.timer_manual_warning),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            // On a phone the buttons at the right would cover the gong: they go in a row under it.
                            val stacked = showControls && maxWidth < STACKED_CONTROLS_MAX_WIDTH
                            val startAlignment = if (stacked) Alignment.TopCenter else Alignment.Center
                            val startModifier = Modifier.align(startAlignment).padding(bottom = if (stacked) STACKED_CONTROLS_HEIGHT else 0.dp)
                            val startPreviousWhenRunning = if (canStop) stopFocusRequester else startFocusRequester
                            val startPrevious = when {
                                isRunning -> startPreviousWhenRunning
                                showRoundButtons -> roundUpFocusRequester
                                else -> languageFocusRequester
                            }
                            val startNext = when {
                                canStop -> stopFocusRequester
                                isRunning -> startFocusRequester
                                else -> resetFocusRequester
                            }
                            if (hasFinished || separateControls || !isStarted) {
                                // The time is over, or the Timer control runs the Timer: no Pause and no gong. A round
                                // that has not started has its big gong over the time.
                            } else if (isRunning) {
                                FocusedIconButton(
                                    focusRequester = startFocusRequester,
                                    showFocusHighlight = false,
                                    enabled = state.canControl,
                                    onClick = { scope.launch { controller.pause() } },
                                    modifier = startModifier.alpha(RUNNING_CONTROLS_ALPHA),
                                    buttonModifier = Modifier
                                        .size(56.dp)
                                        .focusLoop(previous = startPrevious, next = startNext),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Pause,
                                        contentDescription = stringResource(Res.string.timer_pause),
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            } else {
                                // The gong starts the round, or resumes it after a pause.
                                FocusedTextButton(
                                    focusRequester = startFocusRequester,
                                    enabled = state.canControl,
                                    onClick = { scope.launch { controller.play() } },
                                    shape = MaterialTheme.shapes.large,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    modifier = startModifier,
                                    buttonModifier = Modifier.focusLoop(previous = startPrevious, next = startNext),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            imageVector = GongIcon,
                                            contentDescription = stringResource(Res.string.timer_start),
                                            modifier = Modifier.size(72.dp),
                                        )
                                        ButtonText(
                                            text = stringResource(if (isStarted) Res.string.timer_gong_resume else Res.string.timer_gong_start),
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                    }
                                }
                            }

                            if (isRunning && canStop && !separateControls) {
                                FocusedIconButton(
                                    focusRequester = stopFocusRequester,
                                    onClick = { dialog = TimerDialog.ConfirmStop },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .alpha(RUNNING_CONTROLS_ALPHA),
                                    buttonModifier = Modifier.focusLoop(previous = startFocusRequester, next = startFocusRequester),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = stringResource(Res.string.timer_stop),
                                    )
                                }
                            }

                            if (showControls) {
                                Row(
                                    modifier = Modifier.align(if (stacked) Alignment.BottomCenter else Alignment.CenterEnd),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (canStop) {
                                        FocusedIconButton(
                                            focusRequester = stopFocusRequester,
                                            buttonModifier = Modifier.focusLoop(
                                                previous = startFocusRequester,
                                                next = resetFocusRequester,
                                            ),
                                            onClick = { dialog = TimerDialog.ConfirmStop },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Stop,
                                                contentDescription = stringResource(Res.string.timer_stop),
                                            )
                                        }
                                    }
                                    FocusedIconButton(
                                        focusRequester = resetRequester,
                                        enabled = isStarted,
                                        buttonModifier = Modifier.focusLoop(
                                            previous = when {
                                                canStop -> stopFocusRequester
                                                hasFinished -> if (showRoundButtons) roundUpFocusRequester else languageFocusRequester
                                                else -> startFocusRequester
                                            },
                                            next = setTimeFocusRequester,
                                        ),
                                        onClick = { scope.launch { controller.askReset() } },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = stringResource(Res.string.reset_timer),
                                        )
                                    }
                                    // A started round can change its remaining time. A round that is not started can start earlier.
                                    FocusedIconButton(
                                        focusRequester = setTimeFocusRequester,
                                        enabled = state.canControl,
                                        buttonModifier = Modifier.focusLoop(
                                            previous = resetRequester,
                                            next = themeFocusRequester,
                                        ),
                                        onClick = { dialog = if (isStarted) TimerDialog.SetTime else TimerDialog.StartedAgo },
                                    ) {
                                        Icon(
                                            imageVector = if (isStarted) Icons.Default.AccessTime else Icons.Default.History,
                                            contentDescription = stringResource(if (isStarted) Res.string.set_time else Res.string.timer_started_ago),
                                        )
                                    }
                                    FocusedIconButton(
                                        onClick = onToggleTheme,
                                        focusRequester = themeFocusRequester,
                                        buttonModifier = Modifier.focusLoop(
                                            previous = setTimeFocusRequester,
                                            next = languageFocusRequester,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = themePreference.icon,
                                            contentDescription = themePreference.contentDescription,
                                        )
                                    }
                                    // The language that the room reads, English by default (Ernesto, 2026-11-29).
                                    ProjectionLanguageButton(
                                        projection = Projection.TIMER,
                                        focusRequester = languageFocusRequester,
                                        buttonModifier = Modifier.focusLoop(
                                            previous = themeFocusRequester,
                                            next = if (showRoundButtons) roundDownFocusRequester else startFocusRequester,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            },
        ),
        modifier = Modifier.fillMaxSize().onPlaced { if (shadeArea == null) ownShadeArea.root = it },
    ) { (topMeasurables, timeMeasurables, bottomMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val topPlaceable = topMeasurables.first().measure(loose)
        val bottomPlaceable = bottomMeasurables.first().measure(loose)
        val margin = maxOf(topPlaceable.height, bottomPlaceable.height)
        // The time centered on the screen, unless that leaves it less than half of the room between the round and the
        // buttons (a huge font on a phone): then it takes all of that room.
        val between = (constraints.maxHeight - topPlaceable.height - bottomPlaceable.height).coerceAtLeast(0)
        val centered = constraints.maxHeight - 2 * margin
        val timeTop = if (centered >= between / 2) margin else topPlaceable.height
        val timeHeight = if (centered >= between / 2) centered else between
        val timePlaceable = timeMeasurables.first().measure(Constraints.fixed(constraints.maxWidth, timeHeight))
        layout(constraints.maxWidth, constraints.maxHeight) {
            topPlaceable.place((constraints.maxWidth - topPlaceable.width) / 2, 0)
            bottomPlaceable.place((constraints.maxWidth - bottomPlaceable.width) / 2, constraints.maxHeight - bottomPlaceable.height)
            // The time goes last, on top: the shade of its gong covers the round and the bar too.
            timePlaceable.place(0, timeTop)
        }
    }
}

private enum class TimerDialog { SetTime, StartedAgo, ConfirmStop }

/** Asks for a whole number of minutes. Enter, Numpad Enter and the Done action apply it. */
@Composable
internal fun MinutesDialog(
    name: String,
    title: String,
    message: String,
    initialMinutes: Long,
    allowZero: Boolean,
    onApply: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val timeFieldFocusRequester = remember { FocusRequester() }
    val setFocusRequester = remember { FocusRequester() }
    val cancelFocusRequester = remember { FocusRequester() }
    var minutesValue by remember {
        val text = initialMinutes.toString()
        mutableStateOf(TextFieldValue(text, selection = TextRange(0, text.length)))
    }

    fun apply() {
        val minutes = minutesValue.text.trim().toLongOrNull() ?: return
        if (minutes > 0 || (allowZero && minutes == 0L)) onApply(minutes)
    }

    LaunchedEffect(Unit) {
        timeFieldFocusRequester.requestFocus()
    }

    TrackedDialog(name) {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = onDismiss,
            confirmButton = {
                // Cancel goes under the action, on every window (Ernesto, 2026-11-29).
                MtsDialogButtons {
                    Button(
                        focusRequester = setFocusRequester,
                        buttonModifier = Modifier.focusLoop(
                            previous = timeFieldFocusRequester,
                            next = cancelFocusRequester,
                        ),
                        onClick = { apply() },
                    ) {
                        ButtonText(stringResource(Res.string.set))
                    }

                    FocusedTextButton(
                        onClick = onDismiss,
                        focusRequester = cancelFocusRequester,
                        buttonModifier = Modifier.focusLoop(
                            previous = setFocusRequester,
                            next = timeFieldFocusRequester,
                        ),
                    ) {
                        ButtonText(stringResource(Res.string.cancel))
                    }
                }
            },
            title = { MtsDialogTitle(title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(message)
                    OutlinedTextField(
                        value = minutesValue,
                        onValueChange = { typed ->
                            val text = typed.text.toDigitsInput()
                            minutesValue = typed.copy(
                                text = text,
                                selection = TextRange(
                                    typed.selection.start.coerceAtMost(text.length),
                                    typed.selection.end.coerceAtMost(text.length),
                                ),
                            )
                        },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = { apply() },
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .focusRequester(timeFieldFocusRequester)
                            .focusProperties {
                                previous = cancelFocusRequester
                                next = setFocusRequester
                            }
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown) {
                                    return@onPreviewKeyEvent false
                                }
                                when (event.key) {
                                    Key.Tab -> {
                                        if (event.isShiftPressed) {
                                            cancelFocusRequester.requestFocus()
                                        } else {
                                            setFocusRequester.requestFocus()
                                        }
                                        true
                                    }
                                    Key.DirectionUp -> {
                                        cancelFocusRequester.requestFocus()
                                        true
                                    }
                                    Key.DirectionDown -> {
                                        setFocusRequester.requestFocus()
                                        true
                                    }
                                    Key.Enter, Key.NumPadEnter -> {
                                        apply()
                                        true
                                    }
                                    else -> false
                                }
                            },
                    )
                }
            },
        )
    }
}

private fun findLargestFittingFontSize(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidthPx: Int,
    maxHeightPx: Int,
    minSp: Float = 24f,
    maxSp: Float = 900f,
): TextUnit {
    if (maxWidthPx <= 0 || maxHeightPx <= 0) return minSp.sp

    val annotated = AnnotatedString(text)
    var low = minSp
    var high = maxSp

    repeat(18) {
        val mid = (low + high) / 2f
        val result = textMeasurer.measure(
            text = annotated,
            style = style.copy(fontSize = mid.sp),
            maxLines = 1,
            overflow = TextOverflow.Clip,
        )

        val fits = result.size.width <= maxWidthPx && result.size.height <= maxHeightPx
        if (fits) low = mid else high = mid
    }

    return low.sp
}

internal fun formatHms(totalSeconds: Long): String {
    val seconds = totalSeconds.coerceAtLeast(0L)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return "$hours:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
