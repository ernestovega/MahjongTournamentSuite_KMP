package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.EmaLogo
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.components.toDigitsInput
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberScreenThemeController
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.set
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
internal val STACKED_CONTROLS_MAX_WIDTH = 600.dp

/** The room the row of buttons takes under the gong. */
internal val STACKED_CONTROLS_HEIGHT = 56.dp

/** Pause and Stop while the round runs: almost invisible, so the room sees only the clock. They still work. */
internal const val RUNNING_CONTROLS_ALPHA = 0.15f

/** The time behind the big gong: faint and smaller, until the strike. */
internal const val GONG_TIME_ALPHA = 0.14f

internal const val GONG_TIME_SCALE = 0.72f

/** A start seen within this time rings the gong on a Timer that did not strike it. An older one only shows the time. */
internal const val FRESH_START_MS = 15_000L

/** How often the Timer reads the clocks of the server, to follow a Play or a Pause on another Timer. */
internal const val CLOCK_POLL_MS = 5_000L

internal enum class TimerDialog { SetTime, StartedAgo, ConfirmStop }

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
                // The cross of the title closes it, with no Cancel button (Ernesto, 2026-12-15).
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
                }
            },
            title = { ClosableDialogTitle(title, onClose = onDismiss, focusRequester = cancelFocusRequester) },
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

internal fun findLargestFittingFontSize(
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
