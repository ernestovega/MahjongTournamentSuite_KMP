package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.language.ProjectionSettingStorage
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_best_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_chicken_hand_title
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_points
import mahjongtournamentsuite.adminapp.generated.resources.timer_alert_table
import org.jetbrains.compose.resources.stringResource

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
    private var seenChickens: MutableSet<String>? = null

    /** The new alerts since the last call, the oldest first. */
    fun update(snapshot: RankingSnapshot): List<TimerHandAlert> {
        val hands = countedHands(snapshot)
        val best = hands.filter { it.handScore != null }.maxByOrNull { it.handScore!! }
        val chickens = hands.filter { it.isChicken }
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
        }
        bestScore = best?.handScore
        seenChickens = (seen ?: mutableSetOf()).apply { chickens.forEach { add(it.key) } }
        return alerts.takeLast(MAX_ALERTS_AT_ONCE)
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
private const val TIMER_ALERT_EXIT_MS = 450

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
    AnimatedVisibility(
        visibleState = visibility,
        enter = if (reduceMotion) {
            fadeIn(tween(200))
        } else {
            fadeIn(tween(250)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow), initialScale = 0.3f)
        },
        exit = if (reduceMotion) {
            fadeOut(tween(200))
        } else {
            fadeOut(tween(TIMER_ALERT_EXIT_MS)) + scaleOut(tween(TIMER_ALERT_EXIT_MS), targetScale = 1.15f) +
                slideOutVertically(tween(TIMER_ALERT_EXIT_MS)) { -it / 6 }
        },
    ) {
        shown?.let { TimerAlertCard(it) }
    }
}

/** The alert: big, over the clock, in the color of the main organizer. */
@Composable
internal fun TimerAlertCard(shown: ShownTimerAlert) {
    val alert = shown.alert
    // The scrim keeps the clock behind but quiet: the room reads the alert.
    BoxWithConstraints(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)).testTag("timer_alert_${alert.kind.key}"),
        contentAlignment = Alignment.Center,
    ) {
        // A phone stands upright: everything goes in one column, as big as the width lets it.
        val narrow = maxWidth < 600.dp
        val width = if (narrow) maxWidth * 0.92f else min(maxWidth * 0.88f, 1_300.dp)
        // Everything grows with the window: a phone, a laptop and a projector see the same alert.
        val unit = if (narrow) width / 72f else (min(width, maxHeight * 1.6f) / 100f).coerceAtLeast(2.dp)
        val title = stringResource(
            when (alert) {
                is TimerHandAlert.BestHand -> Res.string.timer_alert_best_hand_title
                is TimerHandAlert.ChickenHand -> Res.string.timer_alert_chicken_hand_title
            },
        ).uppercase()
        val name = shown.name ?: stringResource(Res.string.player_n, alert.playerId.toString()).uppercase()
        val where = stringResource(Res.string.round_n, alert.roundId) + " · " + stringResource(Res.string.timer_alert_table, alert.tableId)
        Surface(
            modifier = Modifier.width(width),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shadowElevation = 24.dp,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = unit * 5, vertical = unit * 4),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(unit * 2),
            ) {
                if (narrow) {
                    AlertIcon(alert, unit * 14)
                    Text(title, fontSize = unit.fontSize(8f), lineHeight = unit.fontSize(9f), fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 3)
                    AlertPhoto(shown, name, unit * 18, unit)
                    Text(name, fontSize = unit.fontSize(7.5f), lineHeight = unit.fontSize(8.2f), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    AlertWhere(shown.country, where, unit, flagWidth = unit * 8, fontUnits = 4.6f)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 2)) {
                        AlertIcon(alert, unit * 9)
                        Text(title, fontSize = unit.fontSize(6.5f), fontWeight = FontWeight.Black, textAlign = TextAlign.Center, maxLines = 2)
                        AlertIcon(alert, unit * 9)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 2)) {
                        AlertPhoto(shown, name, unit * 12, unit)
                        Column(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(unit)) {
                            Text(name, fontSize = unit.fontSize(6f), lineHeight = unit.fontSize(6.6f), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            AlertWhere(shown.country, where, unit, flagWidth = unit * 6, fontUnits = 3.4f)
                        }
                    }
                }
                if (alert is TimerHandAlert.BestHand) {
                    Text(
                        text = stringResource(Res.string.timer_alert_points, alert.handScore),
                        fontSize = unit.fontSize(if (narrow) 12f else 11f),
                        fontWeight = FontWeight.Black,
                        lineHeight = unit.fontSize(if (narrow) 13f else 12f),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * A text size of [units] times this unit, the same on every device: the alert grows with the window, not with the font
 * size of the system, so a big font never pushes it off the screen.
 */
@Composable
private fun Dp.fontSize(units: Float): TextUnit = with(LocalDensity.current) { (this@fontSize * units).toSp() }

/** The photo of the player on a white ring, or a person when there is none. */
@Composable
private fun AlertPhoto(shown: ShownTimerAlert, name: String, size: Dp, unit: Dp) {
    Box(Modifier.background(Color.White, CircleShape).padding(unit * 0.5f)) {
        PlayerPhoto(shown.photoUrl, name, size = size)
    }
}

/** The flag of the player (🌐 without a country), the round and the table. */
@Composable
private fun AlertWhere(country: String, where: String, unit: Dp, flagWidth: Dp, fontUnits: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(unit * 1.5f)) {
        CountryFlag(country, width = flagWidth)
        Text(where, fontSize = unit.fontSize(fontUnits), color = LocalContentColor.current.copy(alpha = 0.85f))
    }
}

@Composable
private fun AlertIcon(alert: TimerHandAlert, size: Dp) {
    when (alert) {
        is TimerHandAlert.ChickenHand -> ChickenIcon(size = size)
        // The gold of the first place, on a white disc so it reads on any color of organizer.
        is TimerHandAlert.BestHand -> Box(Modifier.size(size).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
            BestHandIcon(place = 1, size = size * 0.62f, contentDescription = null)
        }
    }
}
