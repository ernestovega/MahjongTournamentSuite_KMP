package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.domain.model.winnerPoints
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryTimerAlertKind
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.language.ProjectionSettingStorage
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.GangOfThreeFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_hand_score_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_table_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_chicken_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_points
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The alerts of the projected Timer (Ernesto, 2026-11-30): for a few seconds, big and over the clock, the room sees a new
 * best hand of the tournament (only one that beats the highest so far) and every chicken hand. Each kind shows only when
 * the tournament counts it and its switch in Timer control is on. The switches are on by default and stay as the
 * organizer leaves them, on this device.
 */

/** The kinds of alert, each with its switch in Timer control. */
enum class TimerAlertKind(val key: String, val telemetryKind: String) {
    BEST_HAND("bestHand", TelemetryTimerAlertKind.BEST_HAND),
    CHICKEN_HAND("chickenHand", TelemetryTimerAlertKind.CHICKEN_HAND),
    BEST_TABLE_SCORE("bestTableScore", TelemetryTimerAlertKind.BEST_TABLE_SCORE),
    BEST_HAND_SCORE("bestHandScore", TelemetryTimerAlertKind.BEST_HAND_SCORE),
}

/** One alert for the room. */
sealed interface TimerHandAlert {
    /** Tells two alerts apart, also when the same player has two. */
    val id: String
    val kind: TimerAlertKind
    val playerId: Int
    val roundId: Int
    val tableId: Int

    data class BestHand(override val playerId: Int, override val roundId: Int, override val tableId: Int, val handId: Int, val handScore: Int) : TimerHandAlert {
        override val id: String get() = "best-$roundId-$tableId-$handId-$handScore"
        override val kind: TimerAlertKind get() = TimerAlertKind.BEST_HAND
    }

    /** A new highest score of a player at one table, when the table closes (Ernesto, 2026-12-01). */
    data class BestTableScore(override val playerId: Int, override val roundId: Int, override val tableId: Int, val tableScore: Int) : TimerHandAlert {
        override val id: String get() = "table-$roundId-$tableId-$playerId-$tableScore"
        override val kind: TimerAlertKind get() = TimerAlertKind.BEST_TABLE_SCORE
    }

    /**
     * A new highest best hand score: the points that the winner got from the others, a self-draw paid by three (Ernesto,
     * 2026-12-01). The same hand can also be a new best hand value: each has its own alert and switch.
     */
    data class BestHandScore(override val playerId: Int, override val roundId: Int, override val tableId: Int, val handId: Int, val handScore: Int) : TimerHandAlert {
        override val id: String get() = "hand-score-$roundId-$tableId-$handId-$handScore"
        override val kind: TimerAlertKind get() = TimerAlertKind.BEST_HAND_SCORE
    }

    data class ChickenHand(override val playerId: Int, override val roundId: Int, override val tableId: Int, val handId: Int) : TimerHandAlert {
        override val id: String get() = "chicken-$roundId-$tableId-$handId"
        override val kind: TimerAlertKind get() = TimerAlertKind.CHICKEN_HAND
    }
}

/**
 * Finds what is new between two loads of the tables. The first load only learns what is there: the Timer that opens in
 * the middle of a round does not announce the hands played before.
 */
class TimerHandAlertTracker {
    private var bestScore: Int? = null
    private var bestTableScore: Int? = null
    private var bestHandPoints: Int? = null
    private var seenChickens: MutableSet<String>? = null

    /** The new alerts since the last call, the oldest first. */
    fun update(snapshot: RankingSnapshot): List<TimerHandAlert> {
        val hands = countedHands(snapshot)
        val best = hands.filter { it.handScore != null }.maxByOrNull { it.handScore!! }
        val bestPaid = hands.filter { it.handPoints != null }.maxByOrNull { it.handPoints!! }
        val chickens = hands.filter { it.isChicken }
        val bestTable = closedTableScores(snapshot).maxByOrNull { it.tableScore }
        val seen = seenChickens
        // Each alert with the time its hand was done, so they show one after the other in the order they happened
        // (Ernesto, 2026-12-01). A table closes after its last hand: its alert goes last.
        val alerts = mutableListOf<Pair<Long, TimerHandAlert>>()
        if (seen != null) {
            // Every chicken hand that was not there before.
            chickens.filter { it.key !in seen }.forEach {
                alerts += (it.doneAtMs ?: Long.MAX_VALUE) to TimerHandAlert.ChickenHand(it.playerId, it.roundId, it.tableId, it.handId)
            }
            // A best hand only when it beats the highest one before. A hand corrected down lowers the highest.
            val previous = bestScore
            if (best != null && (previous == null || best.handScore!! > previous)) {
                alerts += (best.doneAtMs ?: Long.MAX_VALUE) to TimerHandAlert.BestHand(best.playerId, best.roundId, best.tableId, best.handId, best.handScore!!)
            }
            // The same for the points that the winner got from the others.
            val previousPaid = bestHandPoints
            if (bestPaid != null && (previousPaid == null || bestPaid.handPoints!! > previousPaid)) {
                alerts += (bestPaid.doneAtMs ?: Long.MAX_VALUE) to
                    TimerHandAlert.BestHandScore(bestPaid.playerId, bestPaid.roundId, bestPaid.tableId, bestPaid.handId, bestPaid.handPoints!!)
            }
            // The same for the score of a player at a table: only a closed table, so it does not change hand by hand.
            val previousTable = bestTableScore
            if (bestTable != null && (previousTable == null || bestTable.tableScore > previousTable)) alerts += Long.MAX_VALUE to bestTable
        }
        bestScore = best?.handScore
        bestHandPoints = bestPaid?.handPoints
        bestTableScore = bestTable?.tableScore
        seenChickens = (seen ?: mutableSetOf()).apply { chickens.forEach { add(it.key) } }
        return alerts.sortedBy { it.first }.map { it.second }
    }

    /** The positive score of each player at each closed table, as in the ranking of the best table scores. */
    private fun closedTableScores(snapshot: RankingSnapshot): List<TimerHandAlert.BestTableScore> {
        val substitutions = snapshot.tournamentPlayers.mapNotNull { player -> player.substitution?.let { player.id to it } }.toMap()
        val hiddenFrom = snapshot.tournament.resultsHiddenFromRound
        return snapshot.rankingTables
            .map { it.table }
            .filter { it.isCompleted && (hiddenFrom == null || it.roundId < hiddenFrom) }
            .flatMap { table ->
                val seats = listOf(table.playerEastId, table.playerSouthId, table.playerWestId, table.playerNorthId)
                seats.zip(table.seatScores).mapNotNull { (id, score) ->
                    val playerId = id.trim().toIntOrNull() ?: return@mapNotNull null
                    val value = score.trim().toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
                    if (substitutions[playerId]?.substitutePlays(table.roundId) == true) return@mapNotNull null
                    TimerHandAlert.BestTableScore(playerId, table.roundId, table.tableId, value)
                }
            }
    }

    private class CountedHand(
        val key: String,
        val playerId: Int,
        val roundId: Int,
        val tableId: Int,
        val handId: Int,
        val handScore: Int?,
        /** What the winner got from the others: the best hand score. */
        val handPoints: Int?,
        val isChicken: Boolean,
        val doneAtMs: Long?,
    )

    /**
     * The hands that count, as in the rankings: done, with a winner, and not won by a substitute. The hands of the
     * rounds whose results the public cannot see yet do not count: the room would learn them before the prize giving.
     */
    private fun countedHands(snapshot: RankingSnapshot): List<CountedHand> {
        val substitutions = snapshot.tournamentPlayers.mapNotNull { player -> player.substitution?.let { player.id to it } }.toMap()
        val hiddenFrom = snapshot.tournament.resultsHiddenFromRound
        return snapshot.rankingTables
            .filter { hiddenFrom == null || it.table.roundId < hiddenFrom }
            .flatMap { rankingTable ->
                val table = rankingTable.table
                rankingTable.hands.mapNotNull { hand ->
                    if (!hand.isDone) return@mapNotNull null
                    val winner = hand.playerWinnerId.toIntOrNull() ?: return@mapNotNull null
                    if (substitutions[winner]?.substitutePlays(table.roundId) == true) return@mapNotNull null
                    CountedHand(
                        key = "${table.roundId}-${table.tableId}-${hand.handId}",
                        playerId = winner,
                        roundId = table.roundId,
                        tableId = table.tableId,
                        handId = hand.handId,
                        handScore = hand.handScore.toIntOrNull(),
                        handPoints = hand.winnerPoints,
                        isChicken = hand.isChickenHand,
                        doneAtMs = hand.doneAtMs,
                    )
                }
            }
    }
}

/** Whether the tournament counts the kind of the alert. */
internal fun TimerHandAlert.countedBy(snapshot: RankingSnapshot): Boolean = when (kind) {
    TimerAlertKind.BEST_HAND -> snapshot.tournament.countBestHands
    TimerAlertKind.CHICKEN_HAND -> snapshot.tournament.countChickenHands
    TimerAlertKind.BEST_TABLE_SCORE -> snapshot.tournament.countBestTableScores
    TimerAlertKind.BEST_HAND_SCORE -> snapshot.tournament.countBestHandScores
}

/**
 * The switches of the alerts, saved on this device and on by default. A change reaches the open projections at once:
 * on the desktop, Android and iOS they share this object, and on the web the tabs hear it on the channel of the ranking.
 */
object TimerAlertSettings {
    private val json = Json { ignoreUnknownKeys = true }
    private val enabled = MutableStateFlow<Map<TimerAlertKind, Boolean>>(emptyMap())
    private var listening = false

    val all: StateFlow<Map<TimerAlertKind, Boolean>> get() = start().let { enabled.asStateFlow() }

    fun isOn(kind: TimerAlertKind): Boolean = all.value[kind] ?: true

    fun set(kind: TimerAlertKind, on: Boolean) {
        start()
        runCatching { ProjectionSettingStorage.saveFlag(storageKey(kind), on) }
        enabled.update { it + (kind to on) }
        RankingDisplayCrossWindow.post(json.encodeToString(TimerAlertSettingMessage(kind.key, on)))
    }

    /** Forgets the switches, between tests: all on. */
    internal fun reset(saved: Map<TimerAlertKind, Boolean> = emptyMap()) {
        enabled.value = TimerAlertKind.entries.associateWith { saved[it] ?: true }
    }

    internal fun receive(text: String) {
        val message = runCatching { json.decodeFromString<TimerAlertSettingMessage>(text) }.getOrNull() ?: return
        val kind = TimerAlertKind.entries.firstOrNull { it.key == message.timerAlert } ?: return
        enabled.update { it + (kind to message.on) }
    }

    private fun storageKey(kind: TimerAlertKind) = "timerAlert.${kind.key}"

    private fun start() {
        if (listening) return
        listening = true
        if (enabled.value.isEmpty()) {
            enabled.value = TimerAlertKind.entries.associateWith { runCatching { ProjectionSettingStorage.loadFlag(storageKey(it)) }.getOrNull() ?: true }
        }
        RankingDisplayCrossWindow.listen(::receive)
    }
}

/** A change of a switch between the tabs. It shares the channel of the ranking, whose messages it does not decode. */
@Serializable
internal data class TimerAlertSettingMessage(val timerAlert: String, val on: Boolean)

/** How long an alert stays on screen, from the start of its entrance (about 3.6 s) to the start of its exit. */
internal const val TIMER_ALERT_SHOW_MS = 7_000L

/** How long the exit takes: the card leaves slowly. */
private const val TIMER_ALERT_EXIT_MS = 1_300

/**
 * The moments of the clock that an alert never covers, in seconds left: the end of the time and 5, 15, 30 and 60
 * minutes left (Ernesto, 2026-12-01).
 */
internal val TIMER_ALERT_QUIET_MOMENTS_S = listOf(0L, 5 * 60L, 15 * 60L, 30 * 60L, 60 * 60L)

/** An alert waits from this long before one of those moments... */
internal const val TIMER_ALERT_QUIET_BEFORE_MS = 30_000L

/** ...until this long after it. */
internal const val TIMER_ALERT_QUIET_AFTER_MS = 4_000L

/**
 * How long an alert that would come in now waits, in milliseconds, so it never covers one of the quiet moments of a
 * clock with [remainingMs] left (below zero once the time is over): 0 when it can come in now. A clock that is paused or not started ([remainingMs] null)
 * never reaches a moment, so it never holds an alert.
 */
internal fun timerAlertWaitMs(remainingMs: Long?): Long {
    if (remainingMs == null) return 0
    return TIMER_ALERT_QUIET_MOMENTS_S.maxOf { moment ->
        val momentMs = moment * 1_000
        if (remainingMs > momentMs + TIMER_ALERT_QUIET_BEFORE_MS || remainingMs <= momentMs - TIMER_ALERT_QUIET_AFTER_MS) {
            0L
        } else {
            remainingMs - (momentMs - TIMER_ALERT_QUIET_AFTER_MS)
        }
    }
}

/** How often the Timer looks for new hands. */
internal const val TIMER_ALERT_POLL_MS = 10_000L

/** The alert on screen, with the name and the look of its player. */
data class ShownTimerAlert(
    val alert: TimerHandAlert,
    val name: String?,
    val country: String,
    val photoUrl: String?,
)

internal fun RankingSnapshot.shown(alert: TimerHandAlert): ShownTimerAlert {
    val slot = tournamentPlayers.firstOrNull { it.id == alert.playerId }
    val player = slot?.assignedEmaId?.let { ema -> basePlayers.firstOrNull { it.emaId == ema } }
    return ShownTimerAlert(
        alert = alert,
        name = player?.displayName?.takeIf { it.isNotBlank() },
        country = player?.country.orEmpty(),
        photoUrl = player?.publicPhotoUrl?.takeIf { it.isNotBlank() },
    )
}

/**
 * Looks for new hands of [tournamentId] while the Timer is open and shows them one after the other over the clock.
 * [initialAlerts] shows alerts at once, for the screenshots.
 */
@Composable
internal fun TimerHandAlerts(
    tournamentId: String,
    presenter: RankingPresenter?,
    initialAlerts: List<ShownTimerAlert> = emptyList(),
    holdForever: Boolean = false,
    remainingMs: () -> Long? = { null },
) {
    val telemetry = LocalTelemetry.current
    val switches by TimerAlertSettings.all.collectAsState()
    val queue = remember { mutableStateListOf<ShownTimerAlert>().apply { addAll(initialAlerts) } }
    if (presenter != null) {
        LaunchedEffect(tournamentId, presenter) {
            val tracker = TimerHandAlertTracker()
            while (true) {
                val result = presenter.load(tournamentId, checkChanges = true)
                if (result is AppResult.Success) {
                    val snapshot = result.value
                    tracker.update(snapshot)
                        .filter { it.countedBy(snapshot) && TimerAlertSettings.isOn(it.kind) }
                        .forEach { queue += snapshot.shown(it) }
                }
                delay(TIMER_ALERT_POLL_MS)
            }
        }
    }
    // A switch turned off removes the alerts of its kind that wait.
    LaunchedEffect(switches) { queue.removeAll { switches[it.alert.kind] == false } }

    val current = queue.firstOrNull()
    // The screenshots start with the alert already in.
    val visibility = remember { MutableTransitionState(holdForever && initialAlerts.isNotEmpty()) }
    var shown by remember { mutableStateOf(initialAlerts.firstOrNull()) }
    LaunchedEffect(current?.alert?.id) {
        if (current == null) return@LaunchedEffect
        // Near the end of the time or a warning of the clock, the alert waits until a few seconds after it.
        if (!holdForever) {
            while (true) {
                val wait = timerAlertWaitMs(remainingMs())
                if (wait <= 0) break
                delay(wait.coerceAtMost(1_000))
            }
        }
        shown = current
        visibility.targetState = true
        if (holdForever) return@LaunchedEffect
        // Each projection counts the alert it shows; the screenshots, which hold it, count nothing.
        telemetry.event(TelemetryEvent.TIMER_ALERT_SHOWN, mapOf(TelemetryParam.KIND to current.alert.kind.telemetryKind))
        delay(TIMER_ALERT_SHOW_MS)
        visibility.targetState = false
        delay(TIMER_ALERT_EXIT_MS.toLong() + 150)
        queue.remove(current)
    }
    val reduceMotion = rememberReduceMotion()
    // The scrim and the card each move on their own: the room sees the screen dim softly while the card rises into place.
    AnimatedVisibility(visibleState = visibility, enter = EnterTransition.None, exit = ExitTransition.None) {
        Box(
            Modifier
                .fillMaxSize()
                .animateEnterExit(enter = fadeIn(tween(SCRIM_FADE_MS)), exit = fadeOut(tween(TIMER_ALERT_EXIT_MS, easing = FastOutSlowInEasing)))
                // Dark at the edges and light in the middle, a spotlight on the card, in both themes (Ernesto,
                // 2026-12-01).
                .drawBehind {
                    val scrim = Color.Black
                    drawRect(
                        Brush.radialGradient(
                            0f to scrim.copy(alpha = 0.3f),
                            0.55f to scrim.copy(alpha = 0.55f),
                            1f to scrim.copy(alpha = 0.85f),
                            center = center,
                            radius = size.maxDimension * 0.62f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.4f,
                        ),
                    )
                },
        )
        shown?.let { alert ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.animateEnterExit(
                        // The card makes its own entrance (TimerAlertCard), unless the system asks for less motion.
                        enter = if (reduceMotion) fadeIn(tween(300)) else EnterTransition.None,
                        exit = if (reduceMotion) {
                            fadeOut(tween(300))
                        } else {
                            // It fades away slowly, drifting up a little and getting a touch smaller.
                            fadeOut(tween(TIMER_ALERT_EXIT_MS, easing = FastOutSlowInEasing)) +
                                scaleOut(tween(TIMER_ALERT_EXIT_MS, easing = FastOutSlowInEasing), targetScale = 0.92f) +
                                slideOutVertically(tween(TIMER_ALERT_EXIT_MS, easing = FastOutSlowInEasing)) { -it / 12 }
                        },
                    ),
                ) {
                    TimerAlertCard(alert, animate = !reduceMotion && !holdForever)
                }
            }
        }
    }
}

/** A quick start and a long, soft landing. */
private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/** How long the screen behind takes to dim and to light up again. */
private const val SCRIM_FADE_MS = 700

/**
 * How long the entrance takes, from the icon coming out big in the middle of the screen until the light has gone
 * around the frame.
 */
private const val CARD_STAGES_MS = 3_600

/** How many sparks fly out of the icon when it comes out. */
internal const val ALERT_SPARKS = 14

/** A landing that goes a little past its place and comes back. */
internal val EaseOutBack = Easing { t ->
    val back = 1.70158f
    val x = t - 1f
    1f + (back + 1f) * x * x * x + back * x * x
}

/** The part of [progress] between [from] and [to], from 0 to 1, with [easing]. */
internal fun stage(progress: Float, from: Float, to: Float, easing: Easing = EaseOutExpo): Float = easing.transform(((progress - from) / (to - from)).coerceIn(0f, 1f))

/** Fades in and rises [distance] into place over its part, from [from] to [to], of the entrance. */
private fun Modifier.rise(progress: () -> Float, from: Float, to: Float, distance: Dp): Modifier = graphicsLayer {
    val part = stage(progress(), from, to)
    alpha = part
    translationY = (1f - part) * distance.toPx()
}

/**
 * The alert, over the clock: a light card with a frame in the color of the main organizer and a thin frame inside it,
 * one icon on top, the player and, for a best hand, the points (Ernesto, 2026-12-01).
 *
 * With [animate] it comes in in steps (Ernesto, 2026-12-01): the icon comes out big in the middle of the screen with a
 * burst of sparks, then shrinks into its disc on the top edge while the card rises under it; the title, the ornament,
 * the photo, the name and the points (counting up) come in one after the other, and two lights run around the frame
 * from the icon and meet at the bottom, where the frame flashes once. Without [animate] (the screenshots, or a system
 * that asks for less motion) everything is already in place.
 */
@Composable
internal fun TimerAlertCard(shown: ShownTimerAlert, animate: Boolean = false) {
    val alert = shown.alert
    val entrance = remember(alert.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(alert.id, animate) {
        if (animate) entrance.animateTo(1f, tween(CARD_STAGES_MS, easing = LinearEasing))
    }
    val progress: () -> Float = { entrance.value }
    // Where the icon goes from the middle of the screen to its disc: measured once the card is laid out.
    var screen by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var fromCenter by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onPlaced { screen = it }
            .testTag("timer_alert_${alert.kind.key}"),
        contentAlignment = Alignment.Center,
    ) {
        // A phone stands upright: everything goes in one column, as big as the width lets it.
        val narrow = maxWidth < 600.dp
        val width = if (narrow) maxWidth * 0.9f else min(maxWidth * 0.78f, 1_150.dp)
        // Everything grows with the window: a phone, a laptop and a projector see the same alert.
        val unit = if (narrow) width / 72f else (min(width, maxHeight * 1.5f) / 100f).coerceAtLeast(2.dp)
        val accent = MaterialTheme.colorScheme.primary
        val title = stringResource(
            when (alert) {
                is TimerHandAlert.BestHand -> Res.string.timer_alert_best_hand_title
                is TimerHandAlert.ChickenHand -> Res.string.timer_alert_chicken_hand_title
                is TimerHandAlert.BestTableScore -> Res.string.timer_alert_best_table_title
                is TimerHandAlert.BestHandScore -> Res.string.timer_alert_best_hand_score_title
            },
        ).uppercase()
        val name = shown.name ?: stringResource(Res.string.player_n, alert.playerId.toString()).uppercase()
        val badge = unit * if (narrow) 18 else 13
        // How big the icon first comes out: about a third of the screen.
        val bigScale = min(maxWidth, maxHeight) * 0.36f / badge
        val shape = MaterialTheme.shapes.extraLarge
        val frame = (unit * 0.7f).coerceAtLeast(3.dp)
        Box(Modifier.width(width).padding(top = badge / 2), contentAlignment = Alignment.TopCenter) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // The card rises under the icon while the icon lands, and is solid soon so the clock does not
                        // show through it.
                        val p = progress()
                        alpha = stage(p, 0.25f, 0.3f, LinearEasing)
                        val part = stage(p, 0.25f, 0.5f)
                        scaleX = 0.86f + 0.14f * part
                        scaleY = 0.86f + 0.14f * part
                        translationY = (1f - part) * size.height * 0.1f
                    }.lightsAroundFrame(progress, shape, frame),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(frame, accent),
                shadowElevation = 24.dp,
            ) {
                // The frame inside the frame.
                Box(Modifier.padding(unit * 1.6f).border((unit * 0.22f).coerceAtLeast(1.dp), accent.copy(alpha = 0.45f), MaterialTheme.shapes.large)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = unit * 4, end = unit * 4, top = badge / 2 + unit * 2, bottom = unit * 4),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(unit * 2.4f),
                    ) {
                        // As big as it fits in three lines without cutting a word: a long title (German, Russian)
                        // gets a little smaller. It shows once it fits.
                        var titleScale by remember(title, narrow, unit) { mutableStateOf(1f) }
                        var titleFits by remember(title, narrow, unit) { mutableStateOf(false) }
                        Text(
                            title,
                            modifier = Modifier.rise(progress, 0.39f, 0.58f, unit * 3).drawWithContent { if (titleFits) drawContent() },
                            onTextLayout = { result ->
                                if (result.cutsAWord(title) && titleScale > 0.4f) titleScale *= 0.9f else titleFits = true
                            },
                            fontSize = unit.fontSize((if (narrow) 8.5f else 7f) * titleScale),
                            lineHeight = unit.fontSize((if (narrow) 9.5f else 7.8f) * titleScale),
                            letterSpacing = unit.fontSize((if (narrow) 0.5f else 0.4f) * titleScale),
                            // The font of the clock: so big it reads well (Ernesto, 2026-12-01).
                            fontFamily = GangOfThreeFontFamily(),
                            style = LocalTextStyle.current.copy(shadow = unit.textShadow()),
                            color = accent,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                        )
                        Ornament(accent, unit, progress)
                        if (narrow) {
                            AlertPhoto(shown, name, unit * 18, unit, accent, progress)
                            AlertName(name, unit, fontUnits = 7.5f, centered = true, modifier = Modifier.rise(progress, 0.53f, 0.72f, unit * 3))
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 3, Alignment.CenterHorizontally)) {
                                AlertPhoto(shown, name, unit * 13, unit, accent, progress)
                                AlertName(
                                    name,
                                    unit,
                                    fontUnits = 6f,
                                    centered = false,
                                    modifier = Modifier.weight(1f, fill = false).graphicsLayer {
                                        // The name slides in from beside the photo.
                                        val part = stage(progress(), 0.53f, 0.72f)
                                        alpha = part
                                        translationX = (1f - part) * (unit * 6).toPx()
                                    },
                                )
                            }
                        }
                        val points = when (alert) {
                            is TimerHandAlert.BestHand -> alert.handScore
                            is TimerHandAlert.BestTableScore -> alert.tableScore
                            is TimerHandAlert.BestHandScore -> alert.handScore
                            is TimerHandAlert.ChickenHand -> null
                        }
                        if (points != null) {
                            // The points count up to their value, and give a small beat when they get there.
                            val counted by remember(alert.id, points) {
                                derivedStateOf { (points * stage(entrance.value, 0.55f, 0.83f)).roundToInt() }
                            }
                            Text(
                                // The word goes at half the size of the number: in capitals it would be as tall (Ernesto,
                                // 2026-12-01).
                                text = stringResource(Res.string.timer_alert_points, counted).withSmallWords(counted.toString(), unit.fontSize(if (narrow) 6f else 5f)),
                                modifier = Modifier.graphicsLayer {
                                    val p = progress()
                                    alpha = stage(p, 0.55f, 0.67f)
                                    val beat = sin(PI.toFloat() * stage(p, 0.8f, 0.92f, LinearEasing)) * 0.12f
                                    scaleX = 1f + beat
                                    scaleY = 1f + beat
                                },
                                fontSize = unit.fontSize(if (narrow) 12f else 10f),
                                lineHeight = unit.fontSize(if (narrow) 13f else 11f),
                                // The font of the clock: so big it reads well (Ernesto, 2026-12-01).
                                fontFamily = GangOfThreeFontFamily(),
                                style = LocalTextStyle.current.copy(shadow = unit.textShadow()),
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            // One icon, on a disc that sits on the top edge of the frame. It first comes out big in the middle of the
            // screen, alone, and then lands in its disc.
            Box(
                Modifier
                    .offset(y = -badge / 2)
                    .size(badge)
                    .onPlaced { placed ->
                        val parent = screen ?: return@onPlaced
                        val at = parent.localPositionOf(placed, Offset.Zero)
                        val half = placed.size.width / 2f
                        fromCenter = Offset(parent.size.width / 2f - at.x - half, parent.size.height / 2f - at.y - half)
                    }.graphicsLayer {
                        val p = progress()
                        val pop = stage(p, 0f, 0.17f, EaseOutBack)
                        val landing = stage(p, 0.25f, 0.47f, FastOutSlowInEasing)
                        val scale = pop * (bigScale + (1f - bigScale) * landing)
                        scaleX = scale
                        scaleY = scale
                        translationX = fromCenter.x * (1f - landing)
                        translationY = fromCenter.y * (1f - landing)
                    }.drawBehind { burst(stage(progress(), 0.04f, 0.3f), accent, unit.toPx() / bigScale.coerceAtLeast(1f) * 2f) },
                contentAlignment = Alignment.Center,
            ) {
                // The disc comes out with the icon, so the icon reads well over the clock.
                Box(
                    Modifier
                        .matchParentSize()
                        .shadow(8.dp, CircleShape)
                        .background(MaterialTheme.colorScheme.surface, CircleShape)
                        .border(frame, accent, CircleShape),
                )
                RaisedAlertIcon(alert, badge * 0.6f)
            }
        }
    }
}
