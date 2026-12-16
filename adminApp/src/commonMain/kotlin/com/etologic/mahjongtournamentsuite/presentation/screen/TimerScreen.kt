package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.GongIcon
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.GangOfThreeFontFamily
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.contentDescription
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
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
import kotlin.time.Clock
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button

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
                    title = { ClosableDialogTitle(stringResource(Res.string.timer_stop_confirm_title), onClose = { dialog = null }, enabled = !confirming) },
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
                    title = { ClosableDialogTitle(stringResource(Res.string.timer_reset_confirm_title), onClose = { controller.dismissResetConfirmation() }, enabled = !confirming) },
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
