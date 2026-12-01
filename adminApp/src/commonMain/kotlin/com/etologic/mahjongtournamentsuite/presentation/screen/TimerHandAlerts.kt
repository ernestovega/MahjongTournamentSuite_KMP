package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.model.seatScores
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestTableScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.language.ProjectionSettingStorage
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_table_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_chicken_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_points
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The alerts of the projected Timer (Ernesto, 2026-11-30): for a few seconds, big and over the clock, the room sees a new
 * best hand of the tournament (only one that beats the highest so far) and every chicken hand. Each kind shows only when
 * the tournament counts it and its switch in Timer control is on. The switches are on by default and stay as the
 * organizer leaves them, on this device.
 */

/** The kinds of alert, each with its switch in Timer control. */
enum class TimerAlertKind(val key: String) {
    BEST_HAND("bestHand"),
    CHICKEN_HAND("chickenHand"),
    BEST_TABLE_SCORE("bestTableScore"),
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
    private var seenChickens: MutableSet<String>? = null

    /** The new alerts since the last call, the oldest first. */
    fun update(snapshot: RankingSnapshot): List<TimerHandAlert> {
        val hands = countedHands(snapshot)
        val best = hands.filter { it.handScore != null }.maxByOrNull { it.handScore!! }
        val chickens = hands.filter { it.isChicken }
        val bestTable = closedTableScores(snapshot).maxByOrNull { it.tableScore }
        val seen = seenChickens
        val alerts = mutableListOf<TimerHandAlert>()
        if (seen != null) {
            // Every chicken hand that was not there before.
            chickens.filter { it.key !in seen }.sortedBy { it.doneAtMs ?: Long.MAX_VALUE }.forEach {
                alerts += TimerHandAlert.ChickenHand(it.playerId, it.roundId, it.tableId, it.handId)
            }
            // A best hand only when it beats the highest one before. A hand corrected down lowers the highest.
            val previous = bestScore
            if (best != null && (previous == null || best.handScore!! > previous)) {
                alerts += TimerHandAlert.BestHand(best.playerId, best.roundId, best.tableId, best.handId, best.handScore!!)
            }
            // The same for the score of a player at a table: only a closed table, so it does not change hand by hand.
            val previousTable = bestTableScore
            if (bestTable != null && (previousTable == null || bestTable.tableScore > previousTable)) alerts += bestTable
        }
        bestScore = best?.handScore
        bestTableScore = bestTable?.tableScore
        seenChickens = (seen ?: mutableSetOf()).apply { chickens.forEach { add(it.key) } }
        return alerts.takeLast(MAX_ALERTS_AT_ONCE)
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
                        isChicken = hand.isChickenHand,
                        doneAtMs = hand.doneAtMs,
                    )
                }
            }
    }

    private companion object {
        /** After a long time offline the room sees only the last few, not a queue of minutes. */
        const val MAX_ALERTS_AT_ONCE = 3
    }
}

/** Whether the tournament counts the kind of the alert. */
internal fun TimerHandAlert.countedBy(snapshot: RankingSnapshot): Boolean = when (kind) {
    TimerAlertKind.BEST_HAND -> snapshot.tournament.countBestHands
    TimerAlertKind.CHICKEN_HAND -> snapshot.tournament.countChickenHands
    TimerAlertKind.BEST_TABLE_SCORE -> snapshot.tournament.countBestTableScores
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

/** How long an alert stays on screen, between its entrance and its exit. */
internal const val TIMER_ALERT_SHOW_MS = 4_500L

/** How long the entrance and the exit take. */
private const val TIMER_ALERT_EXIT_MS = 700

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
) {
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
        shown = current
        visibility.targetState = true
        if (holdForever) return@LaunchedEffect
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
                .animateEnterExit(enter = fadeIn(tween(SCRIM_FADE_MS)), exit = fadeOut(tween(SCRIM_FADE_MS)))
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.5f))
                // A soft spotlight behind the card.
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.45f,
                        ),
                    )
                },
        )
        shown?.let { alert ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.animateEnterExit(
                        enter = if (reduceMotion) {
                            fadeIn(tween(300))
                        } else {
                            // Solid soon, so the clock does not show through it while it rises.
                            fadeIn(tween(CARD_FADE_IN_MS, easing = LinearOutSlowInEasing)) +
                                scaleIn(tween(CARD_IN_MS, easing = EaseOutExpo), initialScale = 0.86f) +
                                slideInVertically(tween(CARD_IN_MS, easing = EaseOutExpo)) { it / 10 }
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(300))
                        } else {
                            fadeOut(tween(TIMER_ALERT_EXIT_MS, easing = FastOutLinearInEasing)) +
                                scaleOut(tween(TIMER_ALERT_EXIT_MS, easing = FastOutLinearInEasing), targetScale = 0.94f) +
                                slideOutVertically(tween(TIMER_ALERT_EXIT_MS, easing = FastOutLinearInEasing)) { -it / 14 }
                        },
                    ),
                ) {
                    TimerAlertCard(alert, animate = !reduceMotion && !holdForever, badgeModifier = if (reduceMotion) Modifier else Modifier.animateEnterExit(enter = fadeIn(tween(500, delayMillis = 250)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow), initialScale = 0.4f), exit = ExitTransition.None))
                }
            }
        }
    }
}

/** A quick start and a long, soft landing. */
private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/** How long the card takes to come in. */
private const val CARD_IN_MS = 900

/** How long the card takes to become solid. */
private const val CARD_FADE_IN_MS = 300

/** How long the screen behind takes to dim and to light up again. */
private const val SCRIM_FADE_MS = 700

/** How long the pieces of the card take to come in, one after the other, from the moment the card starts to rise. */
private const val CARD_STAGES_MS = 2_600

/** How many sparks fly out of the icon when the card comes in. */
private const val SPARKS = 14

/** A landing that goes a little past its place and comes back, for the photo. */
private val EaseOutBack = Easing { t ->
    val back = 1.70158f
    val x = t - 1f
    1f + (back + 1f) * x * x * x + back * x * x
}

/** The part of [progress] between [from] and [to], from 0 to 1, with [easing]. */
private fun stage(progress: Float, from: Float, to: Float, easing: Easing = EaseOutExpo): Float = easing.transform(((progress - from) / (to - from)).coerceIn(0f, 1f))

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
 * With [animate], its pieces come in one after the other once the card starts to rise: sparks out of the icon, the
 * title, the ornament opening from its diamond, the photo, the name, the points counting up, and a glint across the
 * card. Without it (the screenshots, or a system that asks for less motion) everything is already in place.
 */
@Composable
internal fun TimerAlertCard(shown: ShownTimerAlert, badgeModifier: Modifier = Modifier, animate: Boolean = false) {
    val alert = shown.alert
    val entrance = remember(alert.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(alert.id, animate) {
        if (animate) entrance.animateTo(1f, tween(CARD_STAGES_MS, easing = LinearEasing))
    }
    val progress: () -> Float = { entrance.value }
    BoxWithConstraints(Modifier.fillMaxSize().testTag("timer_alert_${alert.kind.key}"), contentAlignment = Alignment.Center) {
        // A phone stands upright: everything goes in one column, as big as the width lets it.
        val narrow = maxWidth < 600.dp
        val width = if (narrow) maxWidth * 0.9f else min(maxWidth * 0.78f, 1_150.dp)
        // Everything grows with the window: a phone, a laptop and a projector see the same alert.
        val unit = if (narrow) width / 72f else (min(width, maxHeight * 1.5f) / 100f).coerceAtLeast(2.dp)
        val accent = MaterialTheme.colorScheme.primary
        val gold = MtsTheme.colors.medalGold
        val title = stringResource(
            when (alert) {
                is TimerHandAlert.BestHand -> Res.string.timer_alert_best_hand_title
                is TimerHandAlert.ChickenHand -> Res.string.timer_alert_chicken_hand_title
                is TimerHandAlert.BestTableScore -> Res.string.timer_alert_best_table_title
            },
        ).uppercase()
        val name = shown.name ?: stringResource(Res.string.player_n, alert.playerId.toString()).uppercase()
        val badge = unit * if (narrow) 18 else 13
        val shape = MaterialTheme.shapes.extraLarge
        Box(Modifier.width(width).padding(top = badge / 2), contentAlignment = Alignment.TopCenter) {
            Surface(
                modifier = Modifier.fillMaxWidth().glint(progress, shape),
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke((unit * 0.7f).coerceAtLeast(3.dp), accent),
                shadowElevation = 24.dp,
            ) {
                // The frame inside the frame, with a small diamond on each side.
                Box(Modifier.padding(unit * 1.6f)) {
                    Box(Modifier.matchParentSize().border((unit * 0.22f).coerceAtLeast(1.dp), accent.copy(alpha = 0.45f), MaterialTheme.shapes.large))
                    Diamond(gold, unit * 1.3f, Modifier.align(Alignment.CenterStart).offset(x = -unit * 0.65f))
                    Diamond(gold, unit * 1.3f, Modifier.align(Alignment.CenterEnd).offset(x = unit * 0.65f))
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(start = unit * 4, end = unit * 4, top = badge / 2 + unit * 2, bottom = unit * 3),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(unit * 2.4f),
                    ) {
                        Text(
                            title,
                            modifier = Modifier.rise(progress, 0.08f, 0.38f, unit * 3),
                            fontSize = unit.fontSize(if (narrow) 6.5f else 4.6f),
                            lineHeight = unit.fontSize(if (narrow) 7.5f else 5.4f),
                            letterSpacing = unit.fontSize(if (narrow) 0.5f else 0.4f),
                            fontWeight = FontWeight.Black,
                            color = accent,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                        )
                        Ornament(accent, gold, unit, progress)
                        if (narrow) {
                            AlertPhoto(shown, name, unit * 18, unit, accent, progress)
                            AlertName(name, unit, fontUnits = 7.5f, centered = true, modifier = Modifier.rise(progress, 0.34f, 0.62f, unit * 3))
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 3)) {
                                AlertPhoto(shown, name, unit * 13, unit, accent, progress)
                                AlertName(
                                    name,
                                    unit,
                                    fontUnits = 6f,
                                    centered = false,
                                    modifier = Modifier.weight(1f, fill = false).graphicsLayer {
                                        // The name slides in from beside the photo.
                                        val part = stage(progress(), 0.34f, 0.62f)
                                        alpha = part
                                        translationX = (1f - part) * (unit * 6).toPx()
                                    },
                                )
                            }
                        }
                        val points = when (alert) {
                            is TimerHandAlert.BestHand -> alert.handScore
                            is TimerHandAlert.BestTableScore -> alert.tableScore
                            is TimerHandAlert.ChickenHand -> null
                        }
                        if (points != null) {
                            // The points count up to their value, and give a small beat when they get there.
                            val counted by remember(alert.id, points) {
                                derivedStateOf { (points * stage(entrance.value, 0.42f, 0.82f)).roundToInt() }
                            }
                            Text(
                                text = stringResource(Res.string.timer_alert_points, counted),
                                modifier = Modifier.graphicsLayer {
                                    val p = progress()
                                    alpha = stage(p, 0.42f, 0.55f)
                                    val beat = sin(PI.toFloat() * stage(p, 0.8f, 0.94f, LinearEasing)) * 0.12f
                                    scaleX = 1f + beat
                                    scaleY = 1f + beat
                                },
                                fontSize = unit.fontSize(if (narrow) 12f else 10f),
                                lineHeight = unit.fontSize(if (narrow) 13f else 11f),
                                fontWeight = FontWeight.Black,
                                color = accent,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Flourish(gold, unit, Modifier.rise(progress, 0.5f, 0.75f, unit * 2))
                    }
                }
            }
            // The sparks and the ring that open out of the icon, behind it.
            Box(
                Modifier
                    .offset(y = -badge / 2)
                    .size(badge)
                    .drawBehind { burst(stage(progress(), 0.1f, 0.62f), accent, gold, unit.toPx()) },
            )
            // One icon, on a disc that sits on the top edge of the frame.
            Box(
                badgeModifier
                    .offset(y = -badge / 2)
                    .size(badge)
                    .shadow(8.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.surface, CircleShape)
                    .border((unit * 0.7f).coerceAtLeast(3.dp), accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AlertIcon(alert, badge * 0.6f)
            }
        }
    }
}

/** A band of light that crosses the card once, when its pieces are in. */
private fun Modifier.glint(progress: () -> Float, shape: Shape): Modifier = drawWithContent {
    drawContent()
    val part = stage(progress(), 0.6f, 0.92f, FastOutSlowInEasing)
    if (part <= 0f || part >= 1f) return@drawWithContent
    val band = size.width * 0.14f
    val x = -band * 2 + (size.width + band * 4) * part
    val clip = Path().apply { addOutline(shape.createOutline(size, layoutDirection, this@drawWithContent)) }
    clipPath(clip) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                start = Offset(x - band, 0f),
                end = Offset(x + band, size.height * 0.35f),
            ),
        )
    }
}

/** A ring and a crown of small stars that fly out of the icon and fade, over [part] from 0 to 1. */
private fun DrawScope.burst(part: Float, accent: Color, gold: Color, unit: Float) {
    if (part <= 0f || part >= 1f) return
    val radius = size.minDimension / 2
    val fade = 1f - part
    drawCircle(gold.copy(alpha = fade * 0.8f), radius = radius * (1f + part * 1.3f), style = Stroke(width = unit * 0.7f * fade))
    repeat(SPARKS) { i ->
        val angle = i * 2 * PI / SPARKS + if (i % 2 == 0) 0.0 else 0.18
        val reach = radius * (1.15f + (1.2f + (i % 3) * 0.55f) * part)
        val at = Offset(center.x + cos(angle).toFloat() * reach, center.y + sin(angle).toFloat() * reach)
        val size = unit * (1.5f - (i % 3) * 0.35f) * (0.4f + fade * 0.6f)
        drawPath(star(at, size), (if (i % 3 == 1) accent else gold).copy(alpha = fade))
    }
}

/** A small four-pointed star centred on [at]. */
private fun star(at: Offset, size: Float): Path = Path().apply {
    val inner = size * 0.28f
    moveTo(at.x, at.y - size)
    lineTo(at.x + inner, at.y - inner)
    lineTo(at.x + size, at.y)
    lineTo(at.x + inner, at.y + inner)
    lineTo(at.x, at.y + size)
    lineTo(at.x - inner, at.y + inner)
    lineTo(at.x - size, at.y)
    lineTo(at.x - inner, at.y - inner)
    close()
}

/**
 * A text size of [units] times this unit, the same on every device: the alert grows with the window, not with the font
 * size of the system, so a big font never pushes it off the screen.
 */
@Composable
private fun Dp.fontSize(units: Float): TextUnit = with(LocalDensity.current) { (this@fontSize * units).toSp() }

/** A diamond of [size]. */
@Composable
private fun Diamond(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Box(modifier.size(size).rotate(45f).background(color))
}

/** Thin lines with a gold diamond in the middle and a dot at each end, between the title and the player. */
@Composable
private fun Ornament(accent: Color, gold: Color, unit: Dp, progress: () -> Float) {
    val line = (unit * 0.25f).coerceAtLeast(1.dp)
    // The lines open out of the diamond, which turns into place.
    val opening: GraphicsLayerScope.(TransformOrigin) -> Unit = { origin ->
        val part = stage(progress(), 0.22f, 0.55f)
        transformOrigin = origin
        scaleX = part
        alpha = part
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 1.5f)) {
        Row(Modifier.graphicsLayer { opening(TransformOrigin(1f, 0.5f)) }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(unit * 0.7f).background(accent, CircleShape))
            Box(Modifier.width(unit * 14).height(line).background(accent.copy(alpha = 0.5f)))
        }
        Box(
            Modifier
                .graphicsLayer {
                    val part = stage(progress(), 0.16f, 0.5f, EaseOutBack)
                    scaleX = part
                    scaleY = part
                    rotationZ = (1f - part) * 180f
                }.size(unit * 1.6f)
                .rotate(45f)
                .background(gold),
        )
        Row(Modifier.graphicsLayer { opening(TransformOrigin(0f, 0.5f)) }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(unit * 14).height(line).background(accent.copy(alpha = 0.5f)))
            Box(Modifier.size(unit * 0.7f).background(accent, CircleShape))
        }
    }
}

/** Three small diamonds that close the card. */
@Composable
private fun Flourish(gold: Color, unit: Dp, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 1.2f)) {
        Diamond(gold.copy(alpha = 0.6f), unit * 0.8f)
        Diamond(gold, unit * 1.1f)
        Diamond(gold.copy(alpha = 0.6f), unit * 0.8f)
    }
}

/**
 * The photo of the player in a ring of the accent color, or a person when there is none, with the flag (🌐 without a
 * country) on its bottom corner, as on the podium of the ranking (Ernesto, 2026-12-01). It pops into place, and the flag
 * comes in just after it.
 */
@Composable
private fun AlertPhoto(shown: ShownTimerAlert, name: String, size: Dp, unit: Dp, accent: Color, progress: () -> Float) {
    Box(
        Modifier.graphicsLayer {
            val part = stage(progress(), 0.26f, 0.58f, EaseOutBack)
            scaleX = 0.4f + 0.6f * part
            scaleY = 0.4f + 0.6f * part
            alpha = stage(progress(), 0.26f, 0.4f, LinearEasing)
        },
    ) {
        Box(Modifier.border((unit * 0.5f).coerceAtLeast(2.dp), accent, CircleShape).padding((unit * 0.8f).coerceAtLeast(3.dp))) {
            PlayerPhoto(shown.photoUrl, name, size = size)
        }
        // The box takes the corner: the flag itself sits in its tooltip.
        Box(
            Modifier.align(Alignment.BottomEnd).graphicsLayer {
                val part = stage(progress(), 0.42f, 0.66f, EaseOutBack)
                scaleX = part
                scaleY = part
                rotationZ = (1f - part) * -25f
            },
        ) {
            CountryFlag(shown.country, width = size * 0.42f, modifier = Modifier.clip(MaterialTheme.shapes.extraSmall))
        }
    }
}

/** The name of the player. */
@Composable
private fun AlertName(name: String, unit: Dp, fontUnits: Float, centered: Boolean, modifier: Modifier = Modifier) {
    Text(
        name,
        modifier = modifier,
        fontSize = unit.fontSize(fontUnits),
        lineHeight = unit.fontSize(fontUnits * 1.1f),
        fontWeight = FontWeight.Bold,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        maxLines = if (centered) 3 else 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun AlertIcon(alert: TimerHandAlert, size: Dp) {
    when (alert) {
        is TimerHandAlert.ChickenHand -> ChickenIcon(size = size)
        // The gold of the first place.
        is TimerHandAlert.BestHand -> BestHandIcon(place = 1, size = size, contentDescription = null)
        is TimerHandAlert.BestTableScore -> BestTableScoreIcon(place = 1, size = size, contentDescription = null)
    }
}
