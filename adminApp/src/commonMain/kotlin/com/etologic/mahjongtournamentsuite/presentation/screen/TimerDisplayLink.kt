package com.etologic.mahjongtournamentsuite.presentation.screen

import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The projected Timer and its control screen (Ernesto, 2026-11-30), like the ranking and its control: the Timer button
 * opens "Timer control", and the control opens one projection or more. The room sees only the clock; the organizer
 * runs it from the control. Nothing new goes through the server: the clock of a tournament stays on the server as
 * before, and this link only tells the projections of this computer, at once, the round, the clock and how they look.
 * On the desktop, Android and iOS the windows share this object; on the web the tabs talk through the BroadcastChannel
 * of [RankingDisplayCrossWindow].
 */

/** The Timer without a tournament: its control and its projections share this key. */
internal const val INDEPENDENT_TIMER_KEY = "independent"

/** The key of the Timer of [tournamentId], or of the Timer without a tournament. */
internal fun timerKey(tournamentId: String?): String = tournamentId ?: INDEPENDENT_TIMER_KEY

/** What the control screen sets. The projections follow it. */
@Serializable
data class TimerDisplayControl(
    /** The round the control shows. Null until the control opens: a projection follows the round in play. */
    val roundId: Int? = null,
    /** The clocks as the control knows them. A Timer without a tournament keeps them only here. */
    val clocks: List<SharedRoundClock>? = null,
    /** The clock of the server minus the clock of this computer, as the control measured it. */
    val serverOffsetMs: Long = 0,
    /** Null: the theme of the computer. */
    val dark: Boolean? = null,
    val showOrganizerLogo: Boolean = true,
    val showEmaLogo: Boolean = true,
    /** The co-organizers whose logo the room does not see, as in the ranking (Ernesto, 2026-12-01). */
    val hiddenCoOrganizerLogos: Set<String> = emptySet(),
) {
    fun withCoOrganizerLogo(organizationId: String, show: Boolean): TimerDisplayControl = copy(hiddenCoOrganizerLogos = if (show) hiddenCoOrganizerLogos - organizationId else hiddenCoOrganizerLogos + organizationId)
}

/** A [RoundClock] that travels between the windows. */
@Serializable
data class SharedRoundClock(
    val roundId: Int,
    val startedAtMs: Long,
    val pausedAtMs: Long? = null,
    val pausedMs: Long = 0,
    val adjustMs: Long = 0,
) {
    fun toRoundClock() = RoundClock(roundId, startedAtMs, pausedAtMs, pausedMs, adjustMs)
}

internal fun RoundClock.shared() = SharedRoundClock(roundId, startedAtMs, pausedAtMs, pausedMs, adjustMs)

@Serializable
internal data class TimerDisplayMessage(
    val timerKey: String,
    val control: TimerDisplayControl? = null,
    /** A projection that is open, with its [projectionId]. */
    val open: Boolean = false,
    /** A projection that closed. */
    val closed: Boolean = false,
    /** A window that opened and asks the others for what they hold. */
    val hello: Boolean = false,
    val projectionId: String = "",
)

object TimerDisplayLink {
    private val json = Json { ignoreUnknownKeys = true }
    private val controls = MutableStateFlow<Map<String, TimerDisplayControl>>(emptyMap())

    /** The projections open, by timer key: in this process and in the other tabs of the browser. */
    private val projections = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    private var listening = false

    val control: StateFlow<Map<String, TimerDisplayControl>> get() = start().let { controls.asStateFlow() }
    val openProjections: StateFlow<Map<String, Set<String>>> get() = start().let { projections.asStateFlow() }

    fun control(key: String): TimerDisplayControl? = control.value[key]

    fun setControl(key: String, control: TimerDisplayControl) {
        start()
        if (controls.value[key] == control) return
        controls.update { it + (key to control) }
        send(TimerDisplayMessage(key, control = control))
    }

    fun updateControl(key: String, change: (TimerDisplayControl) -> TimerDisplayControl) = setControl(key, change(control(key) ?: TimerDisplayControl()))

    /** Whether a projection of [key] is open, as far as this window knows. */
    fun projectionOpen(key: String): Boolean = !projections.value[key].isNullOrEmpty()

    /** A projection of [key] opened. It asks the control for the round, the clock and the look. */
    fun opened(key: String, projectionId: String) {
        start()
        localProjections.getOrPut(key) { mutableSetOf() } += projectionId
        projections.update { it + (key to (it[key].orEmpty() + projectionId)) }
        send(TimerDisplayMessage(key, open = true, hello = true, projectionId = projectionId))
    }

    fun closed(key: String, projectionId: String) {
        localProjections[key]?.remove(projectionId)
        removeProjection(key, projectionId)
        send(TimerDisplayMessage(key, closed = true, projectionId = projectionId))
    }

    /**
     * A control that opens asks the others for the look and the projections of [key]. Between tabs the projections heard
     * before are forgotten, since a tab can close without saying so: the open ones answer within a moment.
     */
    fun hello(key: String, betweenTabs: Boolean = RankingDisplayCrossWindow.betweenTabs) {
        start()
        if (betweenTabs) removeAll(key)
        send(TimerDisplayMessage(key, hello = true))
    }

    /** Forgets everything, between tests. */
    internal fun reset() {
        localProjections.clear()
        controls.value = emptyMap()
        projections.value = emptyMap()
    }

    /** The projections that this window shows itself: they answer the hellos of the controls of other tabs. */
    private val localProjections = mutableMapOf<String, MutableSet<String>>()

    internal fun receive(text: String) {
        val message = runCatching { json.decodeFromString<TimerDisplayMessage>(text) }.getOrNull() ?: return
        val key = message.timerKey
        message.control?.let { control -> controls.update { it + (key to control) } }
        if (message.open && message.projectionId.isNotEmpty()) {
            projections.update { it + (key to (it[key].orEmpty() + message.projectionId)) }
        }
        if (message.closed) removeProjection(key, message.projectionId)
        if (message.hello) {
            controls.value[key]?.let { send(TimerDisplayMessage(key, control = it)) }
            localProjections[key]?.forEach { send(TimerDisplayMessage(key, open = true, projectionId = it)) }
        }
    }

    private fun removeProjection(key: String, projectionId: String) {
        projections.update { map ->
            val left = map[key].orEmpty() - projectionId
            if (left.isEmpty()) map - key else map + (key to left)
        }
    }

    private fun removeAll(key: String) {
        val mine = localProjections[key].orEmpty()
        projections.update { map -> if (mine.isEmpty()) map - key else map + (key to mine.toSet()) }
    }

    private fun send(message: TimerDisplayMessage) = RankingDisplayCrossWindow.post(json.encodeToString(message))

    private fun start() {
        if (listening) return
        listening = true
        RankingDisplayCrossWindow.listen(::receive)
    }
}

/**
 * Whether the projected Timer leaves its buttons to the Timer control. On Android and iOS the Timer opens over the app,
 * so it keeps its own buttons there, as the ranking does.
 */
val timerControlsInSeparateScreen: Boolean get() = rankingControlsInSeparateScreen
