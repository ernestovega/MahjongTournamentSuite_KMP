package com.etologic.mahjongtournamentsuite.player

import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.components.GongPicture
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsEmphasizedWeight
import mahjongtournamentsuite.playerapp.generated.resources.my_table_heading
import mahjongtournamentsuite.playerapp.generated.resources.my_table_starts_at
import mahjongtournamentsuite.playerapp.generated.resources.round_n
import mahjongtournamentsuite.playerapp.generated.resources.table_n
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TableRestaurant
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryReminderAction
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryReminderMoment
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.platform.SessionStateStorage
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDateTime
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.age_minutes
import mahjongtournamentsuite.playerapp.generated.resources.my_table_awaiting_gong
import mahjongtournamentsuite.playerapp.generated.resources.my_table_go
import mahjongtournamentsuite.playerapp.generated.resources.my_table_started
import mahjongtournamentsuite.playerapp.generated.resources.my_table_starts_in
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton

/** Where a round of the player is in time, for the reminder of the own table. */
sealed interface RoundMoment {
    /** The round starts in [ms] milliseconds, by its planned time. */
    data class StartsIn(val ms: Long) : RoundMoment

    /** The planned time passed, but nobody pressed Play yet. */
    data object AwaitingGong : RoundMoment

    /** The Play of the Timer was [ms] milliseconds of play ago. Pauses do not count. */
    data class StartedAgo(val ms: Long) : RoundMoment
}

/**
 * What the reminder of the own table says about round [roundId] at [now], a local time of the venue. Null when it is
 * not the time of the round: from [SEATING_LEAD_MINUTES] before the planned start (the seats open then) until the end
 * of the match. A round with no planned time shows from the Play on. A late gong keeps the reminder for one match
 * duration after the planned time, so an old round without a clock never shows.
 */
fun Tournament.reminderMoment(roundId: Int, now: LocalDateTime): RoundMoment? {
    val nowMs = epochMsAt(now)
    return when (matchPhase(roundId, now)) {
        MatchPhase.PLAYING, MatchPhase.EXTRA_TIME -> clockOf(roundId)?.let { RoundMoment.StartedAgo(it.elapsedMs(nowMs)) }
        MatchPhase.OVER, MatchPhase.CLOSED -> null
        MatchPhase.NOT_STARTED -> {
            val planned = roundStartTime(roundId) ?: return null
            val untilStart = epochMsAt(planned) - nowMs
            when {
                untilStart > SEATING_LEAD_MINUTES * 60_000L -> null
                untilStart > 0 -> RoundMoment.StartsIn(untilStart)
                -untilStart < matchDurationMinutes * 60_000L -> RoundMoment.AwaitingGong
                else -> null
            }
        }
    }
}

/** The round of [tournament] to remind: a round in play first, then one about to start. */
fun Tournament.reminderRound(now: LocalDateTime): Int? {
    val rounds = (1..numRounds)
    return rounds.lastOrNull { reminderMoment(it, now) is RoundMoment.StartedAgo }
        ?: rounds.firstOrNull { reminderMoment(it, now) != null }
}

/** The table of the signed-in player in a round that starts soon or is in play. */
data class MyActiveTable(
    /** The tournament with fresh round clocks, to count the time on screen. */
    val tournament: Tournament,
    val roundId: Int,
    val tableId: Int,
) {
    /** One reminder per round: closing it or opening the table hides it until the next round. */
    val key: String get() = "${tournament.id}/$roundId"

    val route: TableRoute get() = TableRoute(tournament.id, roundId, tableId)
}

class MyTableReminderPresenter(private val tournamentRepository: TournamentRepository) {
    /** The table of the signed-in player that the reminder points to, or null. Null without an account. */
    suspend fun find(): MyActiveTable? {
        val slots = (tournamentRepository.listMyTournamentSlots() as? AppResult.Success)?.value.orEmpty()
        if (slots.isEmpty()) return null
        val tournaments = (tournamentRepository.listTournaments() as? AppResult.Success)?.value.orEmpty().associateBy { it.id }
        for (slot in slots) {
            val listed = tournaments[slot.tournamentId]?.takeUnless { it.isCompleted } ?: continue
            // The listed tournament can be a minute old. The clocks come fresh, as on the tournament screen.
            ServerTime.sync(tournamentRepository::serverClockOffset)
            val answer = (tournamentRepository.getRoundClocks(listed.id) as? AppResult.Success)?.value
            val tournament = answer?.let { listed.copy(roundClocks = it.clocks, roundControls = it.controls) } ?: listed
            val roundId = tournament.reminderRound(tournament.currentVenueDateTime()) ?: continue
            val tables = (tournamentRepository.listTournamentTables(tournament.id, roundId) as? AppResult.Success)?.value ?: continue
            val table = tables.firstOrNull { it.roundId == roundId && slot.playerId in it.playerIds && !it.isCompleted } ?: continue
            return MyActiveTable(tournament, roundId, table.tableId)
        }
        return null
    }
}

/** The rounds whose reminder the player closed or followed. The web keeps them through a page refresh. */
internal class HandledReminders(private val storage: SessionStateStorage?) {
    private val keys: MutableSet<String> = if (storage == null) {
        memory
    } else {
        storage.read(STORAGE_NAME)?.lines()?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
    }

    operator fun contains(key: String): Boolean = key in keys

    /** The app came back to the front: every reminder shows again, unless the player is at the own table. */
    fun clear() {
        if (keys.isEmpty()) return
        keys.clear()
        storage?.write(STORAGE_NAME, "")
    }

    fun add(key: String) {
        if (keys.add(key)) storage?.write(STORAGE_NAME, keys.joinToString("\n"))
    }

    private companion object {
        const val STORAGE_NAME = "handledTableReminders"

        /** Without a storage the keys live while the app process lives, so they survive the screens. */
        val memory = mutableSetOf<String>()
    }
}

/** Minimum time between two checks of the server while the app shows a reminder that waits for the gong. */
private const val RECHECK_MS = 60_000L

/** How often the time on the reminder updates. */
private const val TICK_MS = 15_000L

/**
 * A dialog over every screen: when the app opens or returns to the front and the signed-in player has a
 * round in play or about to start, it says how long until the start, or since the gong, and opens the table.
 */
@Composable
internal fun BoxScope.MyTableReminder(navController: NavHostController, sessionStorage: SessionStateStorage?) {
    val presenter = koinInject<MyTableReminderPresenter>()
    val handled = remember(sessionStorage) { HandledReminders(sessionStorage) }
    // The table of the player in a round that starts soon or is in play, closed or not. The button uses it.
    var current by remember { mutableStateOf<MyActiveTable?>(null) }
    // Bumped when the player closes the dialog or follows it, so the dialog hides.
    var handledCount by remember { mutableIntStateOf(0) }
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        resumes++
        // Back to the front, the reminder shows again on every screen but the own table (Ernesto, 2026-12-15). The first
        // resume is the opening: a refresh of the web page or a turn of the phone keeps what the player closed.
        if (resumes > 1) {
            handled.clear()
            handledCount++
        }
    }

    val entry by navController.currentBackStackEntryAsState()
    val destination = entry?.destination
    val outsideTheApp = destination == null ||
        destination.hasRoute<SplashRoute>() ||
        destination.hasRoute<SignInRoute>() ||
        destination.hasRoute<SupportRoute>()
    val onATable = destination?.hasRoute<TableRoute>() == true
    val tableRoute = if (onATable) entry?.toRoute<TableRoute>() else null
    // Only the own table hides the reminder. On the table of another player it shows as on any other screen.
    val onOwnTable = tableRoute != null && tableRoute == current?.route
    // A sign-in or a sign-out opens the screens again from a new bottom entry, so the check runs again for the account.
    val rootId = navController.currentBackStack.value.firstOrNull { it.destination !is NavGraph }?.id
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // Leaving a table checks again, so a table that the players just completed loses its button.
    LaunchedEffect(resumes, rootId, outsideTheApp, onATable, onOwnTable) {
        if (outsideTheApp || onOwnTable) return@LaunchedEffect
        while (true) {
            current = presenter.find()
            // Before the gong the app checks again, so the reminder turns into "started" without leaving the app.
            val found = current ?: break
            val moment = found.tournament.reminderMoment(found.roundId, found.tournament.currentVenueDateTime())
            if (moment !is RoundMoment.StartsIn && moment != RoundMoment.AwaitingGong) break
            delay(RECHECK_MS)
            lifecycle.currentStateFlow.first { it.isAtLeast(Lifecycle.State.RESUMED) }
        }
    }

    val shown = current ?: return
    // The player is at the table already: the dialog did its job.
    val onTheTable = tableRoute == shown.route
    // handledCount runs it again after a resume, so going back from the own table does not show the dialog.
    LaunchedEffect(onTheTable, shown.key, handledCount) {
        if (onTheTable && shown.key !in handled) {
            handled.add(shown.key)
            handledCount++
        }
    }
    if (onTheTable || outsideTheApp) return

    var now by remember { mutableStateOf(shown.tournament.currentVenueDateTime()) }
    LaunchedEffect(shown) {
        while (true) {
            now = shown.tournament.currentVenueDateTime()
            delay(TICK_MS)
        }
    }
    val moment = shown.tournament.reminderMoment(shown.roundId, now)
    if (moment == null) {
        // The match is over.
        LaunchedEffect(shown.key) { current = null }
        return
    }
    val telemetry = LocalTelemetry.current
    fun track(action: String) = telemetry.event(
        TelemetryEvent.TABLE_REMINDER,
        mapOf(TelemetryParam.ACTION to action, TelemetryParam.KIND to moment.telemetryKind()),
    )
    val open = {
        handled.add(shown.key)
        handledCount++
        navController.navigate(shown.route)
    }

    // handledCount makes the check run again after a close.
    val dialogOpen = remember(shown.key, handledCount) { shown.key !in handled }
    if (dialogOpen) {
        // One "shown" for each round, the first time the reminder appears.
        LaunchedEffect(shown.key) { track(TelemetryReminderAction.SHOWN) }
        MyTableReminderDialog(
            // The full name: the short one ("TMC 2026") did not say enough on its own (Ernesto, 2026-12-16).
            tournamentName = shown.tournament.name,
            shortTournamentName = shown.tournament.shortName,
            roundId = shown.roundId,
            startTime = shown.tournament.roundStartClock(shown.roundId),
            tableId = shown.tableId,
            moment = moment,
            onOpen = {
                track(TelemetryReminderAction.OPENED)
                open()
            },
            onDismiss = {
                track(TelemetryReminderAction.CLOSED)
                handled.add(shown.key)
                handledCount++
            },
        )
    } else if (moment is RoundMoment.StartedAgo) {
        // While the round plays, a button on every screen goes back to the table.
        DisposableEffect(Unit) {
            MyTableButtonState.shown = true
            onDispose { MyTableButtonState.shown = false }
        }
        MyTableButton(
            onClick = {
                track(TelemetryReminderAction.BUTTON)
                open()
            },
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

/** Whether the button "Go to my table" is on the screen, so other floating buttons go above it. */
internal object MyTableButtonState {
    var shown by mutableStateOf(false)
}

/** The floating button that opens the table of the player while the round plays. */
@Composable
internal fun MyTableButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = modifier
            .navigationBarsPadding()
            .padding(MtsTheme.spacing.lg)
            .testTag(MY_TABLE_BUTTON_TAG),
        // The accent of the brand, like the button of the dialog.
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
    ) {
        Icon(Icons.Default.TableRestaurant, contentDescription = null)
        Spacer(Modifier.width(MtsTheme.spacing.sm))
        ButtonText(stringResource(Res.string.my_table_go))
    }
}

internal const val MY_TABLE_BUTTON_TAG = "myTableButton"

/** The word of the moment in the analytics. */
private fun RoundMoment.telemetryKind(): String = when (this) {
    is RoundMoment.StartsIn -> TelemetryReminderMoment.STARTS_SOON
    RoundMoment.AwaitingGong -> TelemetryReminderMoment.AWAITING_GONG
    is RoundMoment.StartedAgo -> TelemetryReminderMoment.PLAYING
}

/** The planned start time of a round as "16:00", or null when the round has no start time. */
internal fun Tournament.roundStartClock(roundId: Int): String? {
    val time = roundSchedules.firstOrNull { it.roundId == roundId }?.startTime?.trim()
    return time?.ifEmpty { null }?.let(::formatLocalizedTime)
}

/** When the round starts, or since when it plays, for example "Started 12 minutes ago". */
@Composable
internal fun myTableReminderTime(moment: RoundMoment): String = when (moment) {
    is RoundMoment.StartsIn -> {
        // Rounded up: "in 1 minute" until the planned time.
        val minutes = ((moment.ms + 59_999) / 60_000).toInt().coerceAtLeast(1)
        stringResource(Res.string.my_table_starts_in, pluralStringResource(Res.plurals.age_minutes, minutes, minutes))
    }
    RoundMoment.AwaitingGong -> stringResource(Res.string.my_table_awaiting_gong)
    is RoundMoment.StartedAgo -> {
        val minutes = (moment.ms / 60_000).toInt().coerceAtLeast(1)
        stringResource(Res.string.my_table_started, pluralStringResource(Res.plurals.age_minutes, minutes, minutes))
    }
}

/**
 * The reminder of the own table: a dialog in the middle of the screen that asks for an answer. Only its button and the
 * cross of its title close it, so a tap outside or Back does not hide it by mistake. The cross marks the round as seen,
 * like "Later" did before (Ernesto, 2026-12-17: an X in the corner, no Later button).
 */
@Composable
internal fun MyTableReminderDialog(
    tournamentName: String,
    shortTournamentName: String,
    roundId: Int,
    tableId: Int,
    moment: RoundMoment,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    startTime: String? = null,
) {
    val openRequester = remember { FocusRequester() }
    val closeRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { openRequester.requestFocus() }
    TrackedDialog("MyTableReminder") {
        AlertDialog(
            modifier = Modifier.appFocusGroup().testTag(MY_TABLE_REMINDER_TAG),
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            title = {
                // The gong over the title, at a medium size (Ernesto, 2026-12-17), and the cross that closes in the corner.
                ClosableDialogTitle(onClose = onDismiss, focusRequester = closeRequester) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        // With very big letters a smaller gong, so the table and the state still fit on a phone.
                        val gongSize = if (LocalDensity.current.fontScale >= SHORT_NAME_FONT_SCALE) MY_TABLE_GONG_SIZE_LARGE_TEXT else MY_TABLE_GONG_SIZE
                        GongPicture(Modifier.size(gongSize).testTag(MY_TABLE_REMINDER_GONG_TAG))
                        Spacer(Modifier.height(MtsTheme.spacing.sm))
                        MtsDialogTitle(stringResource(Res.string.my_table_heading))
                    }
                }
            },
            text = {
                Column(
                    Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                ) {
                    // The tournament first, then the round and the table (Ernesto, 2026-12-16). With very big letters the
                    // short name, so the long one does not fill the dialog.
                    val largeText = LocalDensity.current.fontScale >= SHORT_NAME_FONT_SCALE
                    Text(
                        if (largeText) shortTournamentName.ifBlank { tournamentName } else tournamentName.ifBlank { shortTournamentName },
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        // A long name takes two lines and ends with an ellipsis, never smaller letters.
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(MtsTheme.spacing.sm))
                    // The round, the table and the start time close together, in one size (Ernesto, 2026-12-16).
                    val lineStyle = MaterialTheme.typography.titleMedium.inTextFont()
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(Res.string.round_n, roundId), style = lineStyle, textAlign = TextAlign.Center)
                        Text(stringResource(Res.string.table_n, tableId), style = lineStyle, textAlign = TextAlign.Center)
                        if (startTime != null) {
                            // "Starts at (clock) 16:00", the time in bold, never smaller than the countdown.
                            val marker = "\uE000"
                            val sentence = stringResource(Res.string.my_table_starts_at, marker)
                            val text = buildAnnotatedString {
                                append(sentence.substringBefore(marker))
                                appendInlineContent(CLOCK_ICON_ID, " ")
                                append("\u00A0")
                                withStyle(SpanStyle(fontWeight = MtsEmphasizedWeight)) { append(startTime) }
                                append(sentence.substringAfter(marker, ""))
                            }
                            val clock = InlineTextContent(Placeholder(1.1.em, 1.1.em, PlaceholderVerticalAlign.TextCenter)) {
                                Icon(Icons.Default.Schedule, contentDescription = null, Modifier.fillMaxSize())
                            }
                            Text(
                                text,
                                Modifier.testTag(MY_TABLE_REMINDER_START_TAG),
                                style = lineStyle,
                                textAlign = TextAlign.Center,
                                inlineContent = mapOf(CLOCK_ICON_ID to clock),
                            )
                        }
                    }
                    // As much room above the countdown as below it, before the buttons (Ernesto, 2026-12-16).
                    Spacer(Modifier.height(MtsTheme.spacing.lg))
                    // The state in bold, a bit bigger than the lines above and in white, so it reads at a glance (Ernesto,
                    // 2026-12-17). White is the strongest text of the dark theme; in light it is the main text colour.
                    Text(
                        myTableReminderTime(moment),
                        Modifier.testTag(MY_TABLE_REMINDER_STATE_TAG),
                        style = MaterialTheme.typography.titleMedium.inTextFont().let { style ->
                            style.copy(fontSize = style.fontSize * STATE_TEXT_SCALE).emphasized()
                        },
                        color = myTableReminderStateColor(),
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FocusedButton(
                        onClick = onOpen,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ),
                        focusRequester = openRequester,
                        buttonModifier = Modifier.focusLoop(previous = closeRequester, next = closeRequester),
                    ) {
                        ButtonText(stringResource(Res.string.my_table_go))
                    }
                }
            },
        )
    }
}

internal const val MY_TABLE_REMINDER_TAG = "myTableReminder"
internal const val MY_TABLE_REMINDER_START_TAG = "myTableReminderStart"
internal const val MY_TABLE_REMINDER_STATE_TAG = "myTableReminderState"
internal const val MY_TABLE_REMINDER_GONG_TAG = "myTableReminderGong"

/** A medium gong over the title: big enough to see, small enough to leave the table and the time in view. */
private val MY_TABLE_GONG_SIZE = 88.dp
private val MY_TABLE_GONG_SIZE_LARGE_TEXT = 48.dp

/** The state line is 2 sp bigger than the 16 sp lines above it at 100 % (Ernesto, 2026-12-17). */
private const val STATE_TEXT_SCALE = 18f / 16f

/** White on the dark dialog; the main text colour on the light one, where white would not show. */
@Composable
internal fun myTableReminderStateColor(): Color = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color.White else MaterialTheme.colorScheme.onSurface

/** From this size of the letters (about 200 %) the dialog shows the short name of the tournament. */
internal const val SHORT_NAME_FONT_SCALE = 1.75f

private const val CLOCK_ICON_ID = "clock"
