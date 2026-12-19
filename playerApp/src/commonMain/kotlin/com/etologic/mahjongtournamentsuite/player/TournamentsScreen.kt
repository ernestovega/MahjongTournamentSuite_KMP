package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CompactTab
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DraggableScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.EntranceScope
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCornerRibbon
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTabRow
import com.etologic.mahjongtournamentsuite.presentation.components.PlatformBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.hideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.mtsCornerRibbonReach
import com.etologic.mahjongtournamentsuite.presentation.components.mtsCornerRibbonSize
import com.etologic.mahjongtournamentsuite.presentation.components.rememberHideOnScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentInt
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentText
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.opening
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.cardHeadline
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.age_hours
import mahjongtournamentsuite.playerapp.generated.resources.age_minutes
import mahjongtournamentsuite.playerapp.generated.resources.age_seconds
import mahjongtournamentsuite.playerapp.generated.resources.data_stale
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed
import mahjongtournamentsuite.playerapp.generated.resources.preg_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.stats_title
import mahjongtournamentsuite.playerapp.generated.resources.status_finished
import mahjongtournamentsuite.playerapp.generated.resources.status_in_progress
import mahjongtournamentsuite.playerapp.generated.resources.status_upcoming
import mahjongtournamentsuite.playerapp.generated.resources.tournament_logo_of
import mahjongtournamentsuite.playerapp.generated.resources.tournament_mark_played
import mahjongtournamentsuite.playerapp.generated.resources.tournament_mark_plays
import mahjongtournamentsuite.playerapp.generated.resources.tournament_mark_registered
import mahjongtournamentsuite.playerapp.generated.resources.tournament_mark_waiting
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_empty_message
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_mine_empty_message
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_mine_empty_title
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_no_match
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_tab_all
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_tab_live
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_tab_mine
import mahjongtournamentsuite.playerapp.generated.resources.tournaments_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.TimeSource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button

@Composable
fun TournamentsScreen(navController: NavHostController) {
    val tournaments = koinInject<PlayerTournamentPresenter>()
    val statistics = koinInject<PlayerStatisticsPresenter>()
    val session = koinInject<PlayerSessionPresenter>()
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<Tournament>?>(null) }
    var message by remember { mutableStateOf<UiText?>(null) }
    // The place of the player in each tournament that started. It fills in while the list is on screen.
    var standings by remember { mutableStateOf<Map<String, TournamentStanding>>(emptyMap()) }
    // The chosen tab. The In play tab shows only while a tournament is in play. A new key, so an old saved index of
    // the two tabs before it does not open the wrong one.
    var tabId by rememberPersistentInt("tournaments-tab-v2", StartTab.ALL.ordinal)
    // The statistics tab tells this screen when it loads, so the progress bar under the top bar stays until the content shows.
    var statisticsLoading by remember { mutableStateOf(false) }
    // Every public tournament shows. With an account, its own tournaments are marked and have their own tab.
    var signedIn by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf<Set<String>>(emptySet()) }
    // How the account takes part in each own tournament: it plays or played, or it is registered before the draw.
    var marks by remember { mutableStateOf<Map<String, MyTournamentMark>>(emptyMap()) }
    var myEmaId by remember { mutableStateOf<String?>(null) }
    var filterText by rememberPersistentText("tournaments-filter", null)
    val filter = TournamentFilter.decode(filterText)

    LaunchedEffect(Unit) {
        signedIn = session.hasSession()
        if (signedIn) {
            marks = tournaments.myTournamentMarks()
            mine = marks.keys
            myEmaId = session.myEmaId()
        }
    }
    // The places change during play, also when the list does not. A check of an unchanged list asks for them again
    // only when the revision of the hands, players or teams of an own tournament being played changed.
    var standingsCheck by remember { mutableIntStateOf(0) }
    var standingsRevision by remember { mutableStateOf<String?>(null) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Pulling the list down checks at once and reads it all again. The Statistics tab pulls its own data.
    val refresh = rememberManualRefresh()
    LaunchedEffect(Unit) {
        // Every check asks for changes only: the revision of the manifest says if the list saved on the device is still
        // the last one, so a page load that finds it the same shows it after one request and not after two in a row.
        // The server raises that revision for every change of the list (also its registrations and round clocks).
        // [PollSchedule.listDelay] sets how often. A hidden tab or an app in the background does not check. The return
        // checks at once.
        pollForChanges(
            isStarted = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) },
            forceFirst = false,
            load = { mode -> tournaments.listTournaments(mode) },
            nextDelay = { PollSchedule.listDelay(items, currentLocalDateTime()) },
            refresh = refresh,
        ) { result ->
            when (result) {
                is AppResult.Success -> {
                    // A pull of the list also asks for the places again.
                    if (refresh.isRefreshing) standingsCheck++
                    val unchanged = result.value == items
                    items = result.value
                    message = null
                    val playing = result.value.filter { it.id in mine && statusOf(it) == TournamentStatus.IN_PROGRESS }.map { it.id }
                    if (myEmaId != null && playing.isNotEmpty()) {
                        val revision = tournaments.standingsRevision(playing)
                        // A changed list asks for the places anyway. A failed check (null) asks too, so no change is missed.
                        if (unchanged && (revision == null || revision != standingsRevision)) standingsCheck++
                        standingsRevision = revision
                    }
                }
                // A failed check does not show a message when the list is already on screen. The next check tries again.
                is AppResult.Failure -> if (items == null) message = result.error.toUiText()
            }
        }
    }
    LaunchedEffect(items, mine, myEmaId, standingsCheck) {
        // The server keeps the places of the player. One call gets them for all own tournaments that started.
        val emaId = myEmaId ?: return@LaunchedEffect
        val started = items.orEmpty().filter { it.id in mine && statusOf(it).let { status -> status != null && status != TournamentStatus.UPCOMING } }
        if (started.isEmpty()) return@LaunchedEffect
        val places = statistics.standings(emaId, started.map { it.id })
        standings = started.mapNotNull { tournament ->
            val place = places[tournament.id] ?: return@mapNotNull null
            tournament.id to tournamentStandingOf(
                place,
                isTeams = tournament.isTeams,
                finished = statusOf(tournament) == TournamentStatus.FINISHED,
                countsChickenHands = tournament.countChickenHands,
                countsBestHands = tournament.countBestHands,
            )
        }.toMap()
    }

    val ownLive = items.orEmpty().any { it.id in mine && statusOf(it) == TournamentStatus.IN_PROGRESS }
    // My tournaments is a tab of its own, not a filter chip (Ernesto, 2026-12-06). Without an account there is none.
    // In play is no longer a tab (navigation review, 9-dic-2026): the own tournament in play goes first in My
    // tournaments, and "In progress" is a filter of All.
    val tabs = listOfNotNull(StartTab.MINE.takeIf { signedIn }, StartTab.ALL, StartTab.STATS)
    val tab = StartTab.entries.getOrNull(tabId)?.takeIf { it in tabs } ?: StartTab.ALL
    // The back leaves the app from the first tab only, My tournaments or All. From any other one it opens that tab.
    val homeTab = tabs.first()
    PlatformBackHandler(enabled = tab != homeTab) { tabId = homeTab.ordinal }
    // The app opens on My tournaments when the account plays a tournament now, once each time the app starts, so
    // coming back from a tournament keeps the tab that the person chose. The tournament in play is the first card.
    LaunchedEffect(ownLive) {
        if (ownLive && !StartTab.liveOpened) {
            StartTab.liveOpened = true
            tabId = StartTab.MINE.ordinal
        }
    }

    // The tab rows hide when the content scrolls down and show when it scrolls up.
    val hideOnScroll = rememberHideOnScrollState()
    val account = rememberAccountActions(navController)
    account.Dialogs()
    val infoDialogs = rememberInfoDialogsState()
    infoDialogs.Show()
    // On the web, the apps of MTS, until the person hides the notice.
    AppsNotice()
    AppScaffold(
        rootLeadingActions = { account.Buttons() },
        title = stringResource(Res.string.tournaments_title),
        actions = { InfoTopBarButtons(navController, infoDialogs) },
        isLoading = (items == null && message == null) || (tab == StartTab.STATS && statisticsLoading),
        contentLoading = items == null && message == null,
        pullToRefresh = refresh.pullToRefresh,
        autoFocusFirst = false,
    ) {
        // The tab row touches the top bar, so the screen has no padding. The content under the tabs has its own.
        // The screen uses the full width. The tab row and the tournament list keep a narrow column. The statistics use all the width.
        CompositionLocalProvider(LocalHideOnScroll provides hideOnScroll) {
            ScreenColumn(maxWidth = Dp.Infinity, contentPadding = PaddingValues(0.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                // The tabs use the color of the top bar.
                HideOnScrollTabs(tab) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        MtsTabRow(
                            selectedTabIndex = tabs.indexOf(tab),
                            modifier = Modifier.widthIn(max = 720.dp),
                        ) {
                            tabs.forEach { option ->
                                CompactTab(
                                    selected = tab == option,
                                    onClick = {
                                        // A tab that the person chose wins over the jump to Mine when the data arrives.
                                        StartTab.liveOpened = true
                                        tabId = option.ordinal
                                    },
                                    title = stringResource(option.title),
                                    trackingName = option.trackingName,
                                    icon = {
                                        Icon(
                                            when (option) {
                                                StartTab.LIVE -> Icons.Default.PlayCircle
                                                StartTab.ALL -> Icons.Default.EmojiEvents
                                                StartTab.STATS -> StatisticsIcon
                                                StartTab.MINE -> Icons.Default.Person
                                            },
                                            contentDescription = null,
                                            Modifier.size(20.dp.withTextScale()),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
                // The cards of a tab enter when the tab opens.
                EntranceScope(key = tab) {
                    Column(
                        Modifier.weight(1f).align(Alignment.CenterHorizontally).hideOnScroll(hideOnScroll)
                            .then(if (tab == StartTab.STATS) Modifier.fillMaxWidth() else Modifier.widthIn(max = 720.dp).fillMaxWidth()),
                    ) {
                        if (tab == StartTab.STATS) {
                            MyStatisticsTab { statisticsLoading = it }
                            return@Column
                        }
                        message?.let { AppErrorDialog(it, onDismiss = { message = null }) }
                        val list = items
                        when {
                            list == null -> Unit
                            list.isEmpty() -> Box(Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp)) {
                                EmptyState(Icons.Default.EmojiEvents, stringResource(Res.string.tournaments_empty_title), stringResource(Res.string.tournaments_empty_message))
                            }
                            // The padding is inside the list, so the list ends at the tabs and at the bottom of the screen.
                            else -> {
                                val shown = when (tab) {
                                    StartTab.MINE -> list.filter { it.id in mine && filter.accepts(it, statusOf(it)) }
                                    else -> list.filter { filter.accepts(it, statusOf(it)) }
                                }.sortedForList(mine, ::statusOf)
                                // Each tab keeps its own scroll.
                                val listState = rememberPersistentLazyListState(
                                    when (tab) {
                                        StartTab.MINE -> "tournaments-mine"
                                        else -> "tournaments"
                                    },
                                )
                                ShowTabsAtTop(listState)
                                Box(Modifier.weight(1f)) {
                                    LazyColumn(
                                        state = listState,
                                        // The draggable scrollbar below is the scrollbar of this list.
                                        modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.None),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
                                    ) {
                                        item(key = "filters") {
                                            TournamentFilterBar(
                                                filter = filter,
                                                onChange = { filterText = it.encode() },
                                                tournaments = list,
                                            )
                                        }
                                        if (shown.isEmpty()) {
                                            item(key = "no-match") {
                                                if (tab == StartTab.MINE && !filter.isActive) {
                                                    EmptyState(Icons.Default.Person, stringResource(Res.string.tournaments_mine_empty_title), stringResource(Res.string.tournaments_mine_empty_message))
                                                } else {
                                                    EmptyState(Icons.Default.EmojiEvents, stringResource(Res.string.tournaments_no_match), "")
                                                }
                                            }
                                        }
                                        items(shown, key = { it.id }) { tournament ->
                                            ListItemMotion {
                                                TournamentCard(
                                                    tournament,
                                                    standings[tournament.id],
                                                    mark = marks[tournament.id],
                                                    onRegister = navController.opening(TournamentRoute(tournament.id, registrations = true)),
                                                    onClick = navController.opening(TournamentRoute(tournament.id)),
                                                )
                                            }
                                        }
                                    }
                                    DraggableScrollbar(listState, Modifier.align(Alignment.CenterEnd))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun EmptyState(icon: ImageVector, title: String, message: String) {
    AppEmptyState(icon, title, message, compact = true)
}

/**
 * What the player part remembers while the process lives, such as the In play tab opened once at the start. The
 * end-to-end tests of iOS run in one process and start the app afresh for each test, so they forget it. The app never
 * calls it.
 */
object PlayerProcessStateForTests {
    fun reset() {
        StartTab.liveOpened = false
    }
}

/** The tabs of the start screen. [LIVE] is no longer shown (9-dic-2026); it stays so saved tabs keep their number. */
internal enum class StartTab(val title: StringResource, val trackingName: String) {
    LIVE(Res.string.tournaments_tab_live, "In play"),
    ALL(Res.string.tournaments_tab_all, "Tournaments"),
    STATS(Res.string.stats_title, "Statistics"),

    /** The tournaments of the account: registered, waiting or played. Last in the code, so saved tabs keep their number. */
    MINE(Res.string.tournaments_tab_mine, "Mine"),
    ;

    companion object {
        /** True once the app opened My tournaments by itself, so it does it once each time the app starts. */
        var liveOpened = false
    }
}

internal enum class TournamentStatus(val label: StringResource) {
    UPCOMING(Res.string.status_upcoming),
    IN_PROGRESS(Res.string.status_in_progress),
    FINISHED(Res.string.status_finished),
}

/** The status comes from the dates. It is null when the tournament has no dates. */
internal fun statusOf(tournament: Tournament): TournamentStatus? {
    if (tournament.isCompleted) return TournamentStatus.FINISHED
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val start = tournament.eventStartDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val end = tournament.eventEndDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: start
    return when {
        start == null -> null
        today < start -> TournamentStatus.UPCOMING
        end != null && today > end -> TournamentStatus.FINISHED
        else -> TournamentStatus.IN_PROGRESS
    }
}

/** The blue of the upcoming tournaments. The design system makes it lighter in the dark theme. */
@Composable
private fun upcomingBlue(): Color = MtsTheme.colors.info

/** The color of a tournament status, in the chips of the cards and in the status filter. */
@Composable
internal fun statusColor(status: TournamentStatus): Color = when (status) {
    TournamentStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
    TournamentStatus.UPCOMING -> upcomingBlue()
    TournamentStatus.FINISHED -> MaterialTheme.colorScheme.secondary
}

/** The padding inside a tournament card. */
private val CardPadding = 16.dp

/** The space between the three lines of the header of a tournament card. */
private val CardHeaderSpacing = 4.dp

/** The widest the Register button of a card gets: a longer text goes to two lines. */
private val RegisterButtonMaxWidth = 132.dp

/** The line height of the status and the name of a tournament card. */
private val CardHeadlineLine = 24.dp

/**
 * The size of the logo of a tournament card: the height of its three lines (status, name and dates), so the logo is
 * as tall as the text beside it.
 */
private val CardLogoSize = CardHeadlineLine * 2 + 20.dp + CardHeaderSpacing * 2

/** The status of a tournament: a text in the color of the status, with no border, as big as the name. */
@Composable
private fun StatusChip(status: TournamentStatus) {
    Text(
        stringResource(status.label),
        style = MtsTheme.typography.cardHeadline.emphasized(),
        color = statusColor(status),
        // With a very big text a status that does not fit goes on to a second line rather than being cut.
        maxLines = 2,
    )
}

/**
 * The status of a tournament card with big letters, in its own line above the logo: it always fits in one line and
 * shrinks a bit when it must (Ernesto, 10-dic-2026, the one place where the letters of a text may get smaller).
 */
@Composable
private fun StatusLine(status: TournamentStatus, modifier: Modifier = Modifier) {
    val style = MtsTheme.typography.cardHeadline.emphasized().copy(color = statusColor(status))
    BasicText(
        stringResource(status.label),
        modifier,
        style = style,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(minFontSize = style.fontSize * 0.6f, maxFontSize = style.fontSize, stepSize = style.fontSize * 0.05f),
    )
}

/**
 * The text of the mark of an own tournament: it plays or played, or it has a place or waits before the draw. "Playing"
 * only while the tournament is in progress: a drawn tournament that has not started says "Registered" (Ernesto, 16-dic-2026).
 */
private fun MyTournamentMark.label(status: TournamentStatus?): StringResource = when (this) {
    MyTournamentMark.PLAYS -> when (status) {
        TournamentStatus.FINISHED -> Res.string.tournament_mark_played
        TournamentStatus.IN_PROGRESS -> Res.string.tournament_mark_plays
        TournamentStatus.UPCOMING, null -> Res.string.tournament_mark_registered
    }
    MyTournamentMark.REGISTERED -> Res.string.tournament_mark_registered
    MyTournamentMark.WAITING -> Res.string.tournament_mark_waiting
}

/** The logo of a tournament card with big letters: it grows with them, half as much as they do (Ernesto, 10-dic-2026). */
@Composable
private fun largeLogoSize(): Dp = CardLogoSize * (1f + (LocalDensity.current.fontScale.coerceAtLeast(1f) - 1f) / 2f)

/** The logo of the tournament. A neutral box with a trophy shows while the tournament has no logo. */
@Composable
private fun TournamentLogo(tournament: Tournament, size: Dp = CardLogoSize) {
    // Logos are always round, like the photos of the players (Ernesto, 19-dic-2026).
    val modifier = Modifier.size(size).clip(CircleShape)
    if (tournament.associationLogoUrl.isNullOrBlank()) {
        Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                Modifier.size(size * 0.55f),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        AsyncImage(
            model = tournament.associationLogoUrl,
            contentDescription = stringResource(Res.string.tournament_logo_of, tournament.name),
            contentScale = ContentScale.Fit,
            modifier = modifier.background(Color.White),
        )
    }
}

/**
 * A tournament of the list: the status, the name, the dates with the flag of the country and, before the draw, the
 * registrations. The whole card opens the tournament; the address, the schedule and the contact are in its Info tab
 * (Ernesto, 2026-12-06). An own tournament has a ribbon across the top right corner ([MtsCornerRibbon]).
 */
@Composable
internal fun TournamentCard(
    tournament: Tournament,
    standing: TournamentStanding?,
    mark: MyTournamentMark? = null,
    onRegister: () -> Unit = {},
    onClick: () -> Unit,
) {
    val status = statusOf(tournament)
    val dates = datesOf(tournament)
    val markText = mark?.let { stringResource(it.label(status)) }
    Box(Modifier.entrance().fillMaxWidth()) {
        MtsCard(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(CardPadding), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                val ribbonSide = if (markText != null) mtsCornerRibbonSize(markText) else 0.dp
                // Beside the ribbon the status keeps clear of its band, the name a bit less and the dates not at all.
                val large = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                val beside = ribbonSide
                val datesLine: @Composable () -> Unit = {
                    if (dates != null || tournament.hostCountry.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (dates != null) {
                                Text(dates, Modifier.weight(1f, fill = false), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (tournament.hostCountry.isNotBlank()) {
                                CountryFlag(code = tournament.hostCountry, contentDescription = tournament.hostCountry)
                            }
                        }
                    }
                }
                if (large) {
                    // With big letters (Ernesto, 10-dic-2026): the status goes first, in one line from the left edge to the
                    // ribbon, a bit smaller if it does not fit; then the logo, a bit bigger, with the name beside it; the
                    // dates under them, at the whole width.
                    val logoSize = largeLogoSize()
                    val reachAt: @Composable (Dp) -> Dp = { depth ->
                        if (markText != null) maxOf(0.dp, mtsCornerRibbonReach(markText, depth) - CardPadding) else 0.dp
                    }
                    val headline = MtsTheme.typography.cardHeadline
                    val statusHeight = with(LocalDensity.current) { (headline.fontSize * 1.3f).toDp() }
                    if (status != null) StatusLine(status, Modifier.fillMaxWidth().padding(end = reachAt(CardPadding)))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TournamentLogo(tournament, logoSize)
                        // The name keeps clear of the band of the ribbon where its first line is.
                        val nameDepth = CardPadding + (if (status != null) statusHeight + MtsTheme.spacing.md else 0.dp)
                        Text(
                            tournament.name,
                            Modifier.weight(1f).padding(end = reachAt(nameDepth)),
                            style = headline.emphasized(),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (standing != null && markText == null) StandingBadges(standing)
                    }
                    datesLine()
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TournamentLogo(tournament)
                        // Three lines: the status, the name and the dates (Ernesto, 17-nov). The status and the name have the same size.
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(CardHeaderSpacing)) {
                            if (status != null) {
                                Box(Modifier.padding(end = beside * 0.62f)) { StatusChip(status) }
                            }
                            Text(
                                tournament.name,
                                Modifier.padding(end = beside * 0.3f),
                                style = MtsTheme.typography.cardHeadline.emphasized(),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            datesLine()
                        }
                        // The places of the player are at the top right, one line for each. With a ribbon they go under it.
                        if (standing != null && markText == null) StandingBadges(standing)
                    }
                }
                if (standing != null && markText != null) StandingBadges(standing, Modifier.align(Alignment.End))
                // A tournament before its draw shows its registrations. The button opens its registrations (the Players tab).
                tournament.registration?.takeIf { tournament.inRegistration }?.let { registration ->
                    // With big letters the button goes under the registrations: beside them it split "REGISTER" and
                    // "Registrations" in the middle (UX review 12-dic-2026).
                    val bigLetters = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                    val showRegister = registration.isOpen && mark != MyTournamentMark.REGISTERED && mark != MyTournamentMark.WAITING
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HowToReg, contentDescription = null, Modifier.size(18.dp.withTextScale()), tint = MtsTheme.colors.link)
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(if (registration.isOpen) Res.string.preg_open else Res.string.preg_closed),
                                style = LocalTextStyle.current.emphasized(),
                            )
                            Text(
                                // One short line, a bit bigger: "54/80 · Waiting list: 0" (Ernesto, 29-nov).
                                registrationPlacesText(registration.confirmed, registration.maxPlayers, registration.waiting),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        // Already registered: no button. The ribbon of the card says it (Ernesto, 21-nov).
                        if (showRegister && !bigLetters) {
                            // Narrow, so a long text goes to two lines instead of eating the line of the places (Ernesto, 29-nov).
                            Button(onClick = onRegister, modifier = Modifier.widthIn(max = RegisterButtonMaxWidth).testTag("tournament-register").opensInNewTab(onRegister.screenRoute)) {
                                ButtonText(stringResource(Res.string.preg_register), textAlign = TextAlign.Center)
                            }
                        }
                    }
                    if (showRegister && bigLetters) {
                        Button(onClick = onRegister, modifier = Modifier.align(Alignment.End).testTag("tournament-register").opensInNewTab(onRegister.screenRoute)) {
                            ButtonText(stringResource(Res.string.preg_register), textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
        if (mark != null && markText != null) {
            // Over the card, in a box of its size, so the ribbon never makes the card taller.
            Box(Modifier.matchParentSize()) {
                MtsCornerRibbon(markText, markColor(status), Modifier.align(Alignment.TopEnd).testTag("tournament-mark"))
            }
        }
    }
}

/**
 * The color of the ribbon of an own tournament: the color of the status of the tournament, whatever the word says
 * (Ernesto, 16-dic-2026: a registered or drawn tournament that has not started was pink like "In progress" and
 * confused). Pink only while it is in progress, blue before it starts and green once finished. The dark theme has a
 * darker blue and green, so the white word reads on them.
 */
@Composable
private fun markColor(status: TournamentStatus?): Color = when (status) {
    TournamentStatus.IN_PROGRESS -> MaterialTheme.colorScheme.tertiary
    TournamentStatus.FINISHED -> MtsTheme.colors.ribbonPlayed.takeOrElse { MaterialTheme.colorScheme.secondary }
    TournamentStatus.UPCOMING, null -> MtsTheme.colors.ribbonRegistered
}

/**
 * Loads the tournament and checks for changes while the screen is open. [PollSchedule] sets how often: every
 * 5 minutes for a finished tournament, every minute before it starts, every 15 seconds while it runs, and every
 * 5 seconds while a round is being played on the table of that round ([tableRoundId]) and, for a player of the
 * tournament, on all its screens. A hidden tab or an app in the background does not check.
 * Coming back always checks at once.
 * A failed check does not show a message when the tournament is already on screen.
 * After [STALE_AFTER_FAILURES] failed checks in a row, the message tells how long the data is old.
 */
@Composable
internal fun rememberTournamentView(
    tournamentId: String,
    reloadKey: Int = 0,
    tableRoundId: Int? = null,
    tableId: Int? = null,
): Pair<PlayerTournamentView?, UiText?> {
    val presenter = koinInject<PlayerTournamentPresenter>()
    var view by remember(tournamentId) { mutableStateOf<PlayerTournamentView?>(null) }
    var message by remember(tournamentId) { mutableStateOf<UiText?>(null) }
    var failures by remember(tournamentId) { mutableIntStateOf(0) }
    var lastUpdate by remember(tournamentId) { mutableStateOf(TimeSource.Monotonic.markNow()) }
    // A pull of the screen checks at once and reads the whole tournament again. A tab with its own data pulls that one.
    val refresh = rememberManualRefresh(tournamentId)
    ProvidePullToRefresh(refresh.pullToRefresh)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(tournamentId, reloadKey, tableRoundId, tableId) {
        // Only the first load after a manual reload reads everything again. The later checks ask for changes only.
        // A hidden tab or an app in the background does not check the server. The checks go on when it returns.
        pollForChanges(
            isStarted = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) },
            forceFirst = reloadKey > 0,
            load = { mode -> presenter.load(tournamentId, mode) },
            nextDelay = {
                val tournament = view?.tournament
                PollSchedule.nextDelay(
                    tournament,
                    tableRoundId,
                    tournament?.currentVenueDateTime() ?: currentLocalDateTime(),
                    playsHere = view?.mySlotId != null,
                    ownTable = view?.let { current ->
                        val mine = current.mySlotId ?: return@let false
                        current.tables.any { it.roundId == tableRoundId && it.tableId == tableId && mine in it.playerSlots() }
                    } ?: false,
                    tableCompleted = view?.tables?.any { it.roundId == tableRoundId && it.tableId == tableId && it.table.isCompleted } ?: false,
                )
            },
            refresh = refresh,
        ) { result ->
            when (result) {
                is AppResult.Success -> {
                    view = result.value
                    message = null
                    failures = 0
                    lastUpdate = TimeSource.Monotonic.markNow()
                }
                is AppResult.Failure -> {
                    failures++
                    if (view == null) {
                        message = result.error.toUiText()
                    } else if (failures >= STALE_AFTER_FAILURES) {
                        message = UiText.of(Res.string.data_stale, lastUpdate.elapsedNow().toAgeText())
                    }
                }
            }
        }
    }
    return view to message
}

/** The number of failed checks in a row after which the screen tells that the data is old. */
private const val STALE_AFTER_FAILURES = 3

/** The age as plain text, for example "45 seconds", "1 minute" or "2 hours". */
internal fun Duration.toAgeText(): UiText {
    val seconds = inWholeSeconds
    return when {
        seconds < 60 -> UiText.Plural(Res.plurals.age_seconds, seconds.toInt(), listOf(seconds))
        seconds < 3600 -> (seconds / 60).let { UiText.Plural(Res.plurals.age_minutes, it.toInt(), listOf(it)) }
        else -> (seconds / 3600).let { UiText.Plural(Res.plurals.age_hours, it.toInt(), listOf(it)) }
    }
}
