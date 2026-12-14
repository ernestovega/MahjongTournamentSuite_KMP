package com.etologic.mahjongtournamentsuite.presentation.screen

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/*
 * The projected ranking and its control screen (Ernesto, 2026-11-27). The room sees the ranking always as it plays,
 * with no buttons; the organizer runs it from "Ranking control" in another window or tab of the same computer.
 * Nothing goes through the server: on the desktop both windows share this object, and on the web the tabs talk through
 * a BroadcastChannel ([RankingDisplayCrossWindow]).
 */

const val DEFAULT_ROWS_PER_SCROLL = 20
const val MIN_ROWS_PER_SCROLL = 16
const val MAX_ROWS_PER_SCROLL = 50
const val DEFAULT_INTERVAL_SECONDS = 7
const val MIN_INTERVAL_SECONDS = 1

/** What the control screen sets. The projected ranking follows it. */
@Serializable
data class RankingDisplayControl(
    val playing: Boolean = true,
    val rowsPerScroll: Int = DEFAULT_ROWS_PER_SCROLL,
    /**
     * The rows of each list fit its size ([rankingAutoRows]) instead of [rowsPerScroll]: as few screens as can be read,
     * with the rows shared evenly among them (Ernesto, 2026-11-30).
     */
    val autoRows: Boolean = true,
    val intervalSeconds: Int = DEFAULT_INTERVAL_SECONDS,
    /**
     * How each list shows its top three, by page key (Ernesto, 2026-11-30). A list missing here takes its default
     * ([podiumMode]).
     */
    val podiumModes: Map<String, RankingPodiumMode> = emptyMap(),
    /**
     * Whether each list hides its top three for the reveal at the prize giving, by page key. A list missing here takes its
     * default ([hidesTopThree]): hidden in the last round.
     */
    val hiddenTopThree: Map<String, Boolean> = emptyMap(),
    /** The ranking as it was at the end of this round (Ernesto, 2026-11-30). Null: the last round with results. */
    val round: Int? = null,
    /** How many places of the hidden top three each list shows, from the third up, by page key. */
    val revealed: Map<String, Int> = emptyMap(),
    /** While the public cannot see the results, the room sees the ranking only after the organizer allows it. */
    val showHiddenResults: Boolean = false,
    val showOrganizerLogo: Boolean = true,
    val showEmaLogo: Boolean = true,
    /** The co-organizers whose logo the organizer switched off, by organization id (Ernesto, 2026-11-30). */
    val hiddenCoOrganizerLogos: Set<String> = emptySet(),
    /** Null: the theme of the computer. */
    val dark: Boolean? = null,
    /** The list the organizer asked to show: the projection goes to it each time [pageRequest] grows. */
    val pageKey: String? = null,
    val pageRequest: Int = 0,
    /** A step the organizer asked for, one screen back (-1) or on (1): the projection takes it each time [stepRequest] grows. */
    val stepBy: Int = 0,
    val stepRequest: Int = 0,
) {
    /** Shows or hides the logo of the co-organizer [organizationId] on the projection. */
    fun withCoOrganizerLogo(organizationId: String, show: Boolean): RankingDisplayControl = copy(hiddenCoOrganizerLogos = if (show) hiddenCoOrganizerLogos - organizationId else hiddenCoOrganizerLogos + organizationId)

    /** One screen of the projection back or on, from list to list (Ernesto, 2026-11-30). */
    fun step(by: Int): RankingDisplayControl = copy(stepBy = by, stepRequest = stepRequest + 1)

    /**
     * Whether [pageKey] hides its top three, by the choice of the organizer or, by default, in the last round
     * ([podiumSecret]) (Ernesto, 2026-11-30).
     */
    fun hidesTopThree(pageKey: String, podiumSecret: Boolean): Boolean = hiddenTopThree[pageKey] ?: podiumSecret

    /**
     * How [pageKey] shows its top three. Only the players have a podium, as only they have photos (Ernesto, 2026-12-14):
     * every other list shows its top three as rows. The players show it by the choice of the organizer or, by default, on
     * a screen of its own in the last round ([podiumSecret]) and beside their rows before it (Ernesto, 2026-11-30).
     */
    fun podiumMode(pageKey: String, podiumSecret: Boolean): RankingPodiumMode = when {
        pageKey != RANKING_PLAYERS_PAGE -> RankingPodiumMode.NONE
        else -> podiumModes[pageKey] ?: if (podiumSecret) RankingPodiumMode.FULL_SCREEN else RankingPodiumMode.WITH_LIST
    }

    /** The place (3, 2 or 1) that the next reveal of [page] shows, or null when its top three shows. */
    fun nextReveal(page: RankingDisplayPage, podiumSecret: Boolean): Int? {
        if (!hidesTopThree(page.key, podiumSecret)) return null
        val shown = (revealed[page.key] ?: 0).coerceIn(0, 3)
        return minOf(page.podium, 3 - shown).takeIf { it > 0 }
    }

    /**
     * Shows one more place of [pageKey], a list with [podium] places on its podium: the projection goes to that list,
     * stops paging and shows its top. A list with fewer than three places starts at its own last place, so every press
     * shows a place.
     */
    fun reveal(pageKey: String, podium: Int = 3): RankingDisplayControl = copy(
        revealed = revealed + (pageKey to (maxOf(revealed[pageKey] ?: 0, 3 - podium.coerceIn(0, 3)) + 1).coerceAtMost(3)),
        playing = false,
        pageKey = pageKey,
        pageRequest = pageRequest + 1,
    )

    /**
     * Hides again [place] of [pageKey] and the better places revealed after it, for a reveal by mistake: the next reveal
     * shows [place] again (Ernesto, 2026-11-29). The projection goes to that list, as with a reveal.
     */
    fun hide(pageKey: String, place: Int): RankingDisplayControl = copy(
        revealed = revealed + (pageKey to minOf(revealed[pageKey] ?: 0, 3 - place.coerceIn(1, 3))),
        playing = false,
        pageKey = pageKey,
        pageRequest = pageRequest + 1,
    )

    fun showPage(pageKey: String): RankingDisplayControl = copy(pageKey = pageKey, pageRequest = pageRequest + 1)

    /** Hides or shows the top three of [pageKey], with nothing revealed yet. */
    fun withHiddenTopThree(pageKey: String, hide: Boolean): RankingDisplayControl = copy(hiddenTopThree = hiddenTopThree + (pageKey to hide), revealed = revealed - pageKey)

    fun withPodiumMode(pageKey: String, mode: RankingPodiumMode): RankingDisplayControl = copy(podiumModes = podiumModes + (pageKey to mode))
}

/** How a list of the projected ranking shows its top three (Ernesto, 2026-11-30). */
@Serializable
enum class RankingPodiumMode {
    /** The first screen shows only the podium, big; the rows from the fourth start on the next screen. */
    FULL_SCREEN,

    /** The podium on the first screen with the first rows beside it (under it on a phone). */
    WITH_LIST,

    /** No podium: every place is a row, from the first. */
    NONE,
}

/** The key of the list of the players, the one with its podium on a screen of its own in the last round by default. */
internal const val RANKING_PLAYERS_PAGE = "players"

/** One list of the projected ranking, as the control screen sees it. */
@Serializable
data class RankingDisplayPage(val key: String, val title: String, val podium: Int)

/** What the projected ranking shows now. The control screen reads it. */
@Serializable
data class RankingDisplayStatus(
    val pages: List<RankingDisplayPage> = emptyList(),
    val pageIndex: Int = 0,
    val remainingSeconds: Int = 0,
    val maxRowsPerScroll: Int = MAX_ROWS_PER_SCROLL,
    /** The rows per screen of the list on show: [RankingDisplayControl.rowsPerScroll], or the automatic ones. */
    val rowsPerScroll: Int = DEFAULT_ROWS_PER_SCROLL,
    /** The tournament hides its results now, so the room needs [RankingDisplayControl.showHiddenResults]. */
    val resultsHidden: Boolean = false,
    val loading: Boolean = false,
    /**
     * The last round of the tournament has results. From then on the top three hides by default, for the reveal, and
     * the podium has a screen of its own (Ernesto, 2026-11-27 and 2026-11-30).
     */
    val podiumSecret: Boolean = false,
    /** Which data the projection shows and when it loaded it, such as "Results r164 · loaded 10:00". */
    val dataStatus: String? = null,
    /** The screen of the list on show, from 1, when the list takes more than one ([parts]) (Ernesto, 2026-11-27). */
    val part: Int = 1,
    val parts: Int = 1,
    /** The name of the tournament, for the subtitle of the control screen (Ernesto, 2026-11-29). */
    val tournamentName: String? = null,
    /**
     * The projection does not show: its tab is in the background or its window minimized. It takes the changes of the
     * control when it shows again, and its countdown waits (Ernesto, 2026-11-30).
     */
    val hidden: Boolean = false,
    /** The rounds of the tournament, the ones with results, and the one whose ranking shows, for the round chips. */
    val numRounds: Int = 0,
    val roundsWithResults: List<Int> = emptyList(),
    val round: Int? = null,
)

/** The places of a list on its podium: the first three. The other rows go in the columns of the parts. */
internal const val RANKING_PODIUM_PLACES = 3

/**
 * How many parts (screens) a list of [rows] takes on the projection (Ernesto, 2026-11-30): the first part shows the
 * podium and [firstRows] rows beside it (under it on a phone), and each other part [perPart] rows.
 */
internal fun rankingPartCount(rows: Int, firstRows: Int, perPart: Int, podiumPlaces: Int = RANKING_PODIUM_PLACES): Int {
    val left = rows - podiumPlaces - firstRows.coerceAtLeast(0)
    if (left <= 0) return 1
    val step = perPart.coerceAtLeast(1)
    return 1 + (left + step - 1) / step
}

/** The most rows that a screen of the automatic rows shows, 15 in each column, still easy to read from afar. */
internal const val AUTO_MAX_ROWS_PER_SCROLL = 30

/**
 * The fewest rows of a screen of the automatic rows, 3 in each column: fewer than the slider allows, so a short list
 * shares its rows evenly and its last screen is not half empty (Ernesto, 2026-11-30). The rows never grow past their
 * biggest size.
 */
internal const val AUTO_MIN_ROWS_PER_SCROLL = 6

/**
 * The rows per screen of a list of [rows] when they fit the list (Ernesto, 2026-11-30): first the fewest screens that the
 * list takes with at most [AUTO_MAX_ROWS_PER_SCROLL] rows each (or [maxRows], the most that the screen holds), then the
 * fewest rows that still fill only those screens, so the rows are as big as they can and the last screen is not
 * nearly empty. [podiumMode] sets what the first screen holds besides the rows.
 */
internal fun rankingAutoRows(rows: Int, podiumMode: RankingPodiumMode, maxRows: Int = MAX_ROWS_PER_SCROLL): Int {
    val most = minOf(AUTO_MAX_ROWS_PER_SCROLL, maxRows).coerceAtLeast(AUTO_MIN_ROWS_PER_SCROLL)
    fun parts(perScreen: Int): Int {
        val layout = rankingPartLayout(perColumn = (perScreen + 1) / 2, podiumMode)
        return rankingPartCount(rows, layout.firstRows, layout.perPart, layout.podiumPlaces)
    }
    val fewest = parts(most)
    return (AUTO_MIN_ROWS_PER_SCROLL..most step 2).firstOrNull { parts(it) <= fewest } ?: most
}

/**
 * The parts of a list on a wide screen with [perColumn] rows in each column: with the podium beside the rows, the first
 * part has one column of rows; alone, none; without podium the first part is like the others (Ernesto, 2026-11-30).
 */
internal fun rankingPartLayout(perColumn: Int, podiumMode: RankingPodiumMode): RankingPartLayout = when (podiumMode) {
    RankingPodiumMode.FULL_SCREEN -> RankingPartLayout(firstRows = 0, perPart = perColumn * 2)
    RankingPodiumMode.WITH_LIST -> RankingPartLayout(firstRows = perColumn, perPart = perColumn * 2)
    RankingPodiumMode.NONE -> RankingPartLayout(firstRows = perColumn * 2, perPart = perColumn * 2, podiumPlaces = 0)
}

/**
 * The indices of the rows of a list of [rows] that [part] (from 0) shows out of the podium. See [rankingPartCount]. A list
 * without podium has [podiumPlaces] 0: every place is a row.
 */
internal fun rankingPartRows(rows: Int, part: Int, firstRows: Int, perPart: Int, podiumPlaces: Int = RANKING_PODIUM_PLACES): IntRange {
    val first = firstRows.coerceAtLeast(0)
    val start = if (part <= 0) podiumPlaces else podiumPlaces + first + (part - 1) * perPart.coerceAtLeast(1)
    val count = if (part <= 0) first else perPart.coerceAtLeast(1)
    return start until minOf(rows, start + count)
}

@Serializable
internal data class RankingDisplayMessage(
    val tournamentId: String,
    val control: RankingDisplayControl? = null,
    val status: RankingDisplayStatus? = null,
    /** A projection that closed: the control screen says so. */
    val closed: Boolean = false,
    /** A window that opened and asks the others for what they hold. */
    val hello: Boolean = false,
    /** The projection that sends [status] or [closed], when several are open (Ernesto, 2026-11-29). */
    val projectionId: String = "",
)

/** Carries the messages to the other windows or tabs of this computer that run the app. */
internal expect object RankingDisplayCrossWindow {
    /** True when the windows are tabs of a browser, each with its own app; false when they share [RankingDisplayLink]. */
    val betweenTabs: Boolean

    fun post(message: String)
    fun listen(onMessage: (String) -> Unit)

    /**
     * Whether the page of this window shows: false for a browser tab in the background or a minimized browser window,
     * as the browser tells it (document.hidden). Elsewhere always true, and the lifecycle of the screen tells it.
     */
    fun pageVisible(): Boolean

    /** Calls [onChange] at once when the page hides or shows, outside of any frame; the result stops listening. */
    fun listenVisibility(onChange: (Boolean) -> Unit): () -> Unit
}

/**
 * Whether the projected ranking leaves its controls to the control screen. On Android and iOS the ranking opens over
 * the app, so it keeps its own controls there.
 */
expect val rankingControlsInSeparateScreen: Boolean

object RankingDisplayLink {
    private val json = Json { ignoreUnknownKeys = true }
    private val controls = MutableStateFlow<Map<String, RankingDisplayControl>>(emptyMap())
    private val statuses = MutableStateFlow<Map<String, RankingDisplayStatus>>(emptyMap())

    /**
     * The projection whose status the control screen shows, by tournament. With several projections open (Ernesto,
     * 2026-11-29), each one pages on its own: the control follows the first one, and the next one when it closes.
     */
    private val owners = mutableMapOf<String, String>()
    private var listening = false

    val control: StateFlow<Map<String, RankingDisplayControl>> get() = start().let { controls.asStateFlow() }
    val status: StateFlow<Map<String, RankingDisplayStatus>> get() = start().let { statuses.asStateFlow() }

    fun control(tournamentId: String): RankingDisplayControl = control.value[tournamentId] ?: RankingDisplayControl()

    fun setControl(tournamentId: String, control: RankingDisplayControl) {
        start()
        controls.update { it + (tournamentId to control) }
        send(RankingDisplayMessage(tournamentId, control = control))
    }

    fun updateControl(tournamentId: String, change: (RankingDisplayControl) -> RankingDisplayControl) = setControl(tournamentId, change(control(tournamentId)))

    fun setStatus(tournamentId: String, status: RankingDisplayStatus, projectionId: String = "") {
        start()
        if (!takeStatus(tournamentId, projectionId)) return
        if (statuses.value[tournamentId] == status) return
        statuses.update { it + (tournamentId to status) }
        send(RankingDisplayMessage(tournamentId, status = status, projectionId = projectionId))
    }

    fun closeStatus(tournamentId: String, projectionId: String = "") {
        if (owners[tournamentId].let { it != null && it != projectionId }) return
        owners.remove(tournamentId)
        statuses.update { it - tournamentId }
        send(RankingDisplayMessage(tournamentId, closed = true, projectionId = projectionId))
    }

    /** Whether the status of [projectionId] is the one the control shows: the first projection open takes it. */
    private fun takeStatus(tournamentId: String, projectionId: String): Boolean {
        val owner = owners.getOrPut(tournamentId) { projectionId }
        return owner == projectionId
    }

    /** A window that opens asks the others for the control and the status of [tournamentId]. */
    fun hello(tournamentId: String) {
        start()
        send(RankingDisplayMessage(tournamentId, hello = true))
    }

    /**
     * Asks again whether a projection of [tournamentId] is open, so [projectionOpen] answers right away when the
     * ranking button is pressed (Ernesto, 2026-11-29). Between tabs the status heard before is forgotten, since a tab
     * closed without saying so; an open projection answers within a moment. In one app the status is always current.
     */
    fun refreshProjection(tournamentId: String, betweenTabs: Boolean = RankingDisplayCrossWindow.betweenTabs) {
        start()
        if (!betweenTabs) return
        statuses.update { it - tournamentId }
        owners.remove(tournamentId)
        send(RankingDisplayMessage(tournamentId, hello = true))
    }

    /** Whether a projection of [tournamentId] is open, as far as this window knows. */
    fun projectionOpen(tournamentId: String): Boolean = status.value[tournamentId] != null

    /** Forgets everything, between tests. */
    internal fun reset() {
        controls.value = emptyMap()
        statuses.value = emptyMap()
        owners.clear()
    }

    internal fun receive(text: String) {
        val message = runCatching { json.decodeFromString<RankingDisplayMessage>(text) }.getOrNull() ?: return
        val id = message.tournamentId
        message.control?.let { control -> controls.update { it + (id to control) } }
        message.status?.let { status -> if (takeStatus(id, message.projectionId)) statuses.update { it + (id to status) } }
        if (message.closed && owners[id].let { it == null || it == message.projectionId }) {
            owners.remove(id)
            statuses.update { it - id }
        }
        if (message.hello) {
            controls.value[id]?.let { send(RankingDisplayMessage(id, control = it)) }
            statuses.value[id]?.let { send(RankingDisplayMessage(id, status = it, projectionId = owners[id].orEmpty())) }
        }
    }

    private fun send(message: RankingDisplayMessage) = RankingDisplayCrossWindow.post(json.encodeToString(message))

    private fun start() {
        if (listening) return
        listening = true
        RankingDisplayCrossWindow.listen(::receive)
    }
}
