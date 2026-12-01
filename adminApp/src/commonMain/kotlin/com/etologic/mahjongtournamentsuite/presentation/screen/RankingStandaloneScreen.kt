package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.BestHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestTableScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.ChickenHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentOrganizer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoading
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.DialogBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.EmaLogo
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberSubstitutionLabel
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import com.etologic.mahjongtournamentsuite.presentation.sync.TournamentListPoll
import com.etologic.mahjongtournamentsuite.presentation.sync.waitOrUntilHidden
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.contentDescription
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberScreenThemeController
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.dataStatus
import com.etologic.mahjongtournamentsuite.presentation.util.rememberTemplate
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.best_hands
import mahjongtournamentsuite.adminapp.generated.resources.best_table_scores
import mahjongtournamentsuite.adminapp.generated.resources.chicken_hands
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.hand_score
import mahjongtournamentsuite.adminapp.generated.resources.table_score
import mahjongtournamentsuite.adminapp.generated.resources.next_ranking_list
import mahjongtournamentsuite.adminapp.generated.resources.no_ranking_yet
import mahjongtournamentsuite.adminapp.generated.resources.paging_pause
import mahjongtournamentsuite.adminapp.generated.resources.paging_start
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.previous_ranking_list
import mahjongtournamentsuite.adminapp.generated.resources.ranking_hidden_from_public_message
import mahjongtournamentsuite.adminapp.generated.resources.ranking_hidden_from_public_title
import mahjongtournamentsuite.adminapp.generated.resources.ranking_round_of
import mahjongtournamentsuite.adminapp.generated.resources.reveal_first_place
import mahjongtournamentsuite.adminapp.generated.resources.reveal_second_place
import mahjongtournamentsuite.adminapp.generated.resources.reveal_third_place
import mahjongtournamentsuite.adminapp.generated.resources.rows_count
import mahjongtournamentsuite.adminapp.generated.resources.score
import mahjongtournamentsuite.adminapp.generated.resources.seconds_short
import mahjongtournamentsuite.adminapp.generated.resources.settings
import mahjongtournamentsuite.adminapp.generated.resources.show_fewer_rows
import mahjongtournamentsuite.adminapp.generated.resources.show_first_3
import mahjongtournamentsuite.adminapp.generated.resources.show_more_rows
import mahjongtournamentsuite.adminapp.generated.resources.show_ranking_here_anyway
import mahjongtournamentsuite.adminapp.generated.resources.team
import mahjongtournamentsuite.adminapp.generated.resources.team_n
import mahjongtournamentsuite.adminapp.generated.resources.teams
import mahjongtournamentsuite.adminapp.generated.resources.the_ranking_shows_when_the_first
import mahjongtournamentsuite.adminapp.generated.resources.use_a_longer_page_interval
import mahjongtournamentsuite.adminapp.generated.resources.use_a_shorter_page_interval
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.Instant

@Composable
fun RankingStandaloneScreen(
    tournamentId: String,
    /** The clock of the "loaded at" label. The screenshot tests fix it. */
    clock: Clock = Clock.System,
    /**
     * True: the room sees the ranking with no buttons, and "Ranking control" in another window or tab runs it
     * ([RankingDisplayLink]). False: the buttons are on the ranking itself, as on Android and iOS.
     */
    separateControls: Boolean = rankingControlsInSeparateScreen,
    /** How the buttons on the ranking start, when they are there. The screenshot tests set it. */
    initialControl: RankingDisplayControl = RankingDisplayControl(playing = false),
) {
    val themeController = rememberScreenThemeController()
    val linked by RankingDisplayLink.control.collectAsState()
    val linkedDark = if (separateControls) linked[tournamentId]?.dark else null

    MtsTheme(useDarkTheme = linkedDark ?: themeController.isDarkTheme) {
        RankingStandaloneContent(
            tournamentId = tournamentId,
            clock = clock,
            separateControls = separateControls,
            initialControl = initialControl,
            themePreference = themeController.preference,
            onToggleTheme = themeController.onTogglePreference,
        )
    }
}

@Composable
private fun RankingStandaloneContent(
    tournamentId: String,
    clock: Clock,
    separateControls: Boolean,
    initialControl: RankingDisplayControl,
    themePreference: ThemePreference,
    onToggleTheme: () -> Unit,
) {
    val presenter = koinInject<RankingPresenter>()
    val scope = rememberCoroutineScope()
    var loaded by remember { mutableStateOf<RankingSnapshot?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var loadedAt by remember { mutableStateOf<Instant?>(null) }
    var loading by remember { mutableStateOf(false) }
    // What runs the ranking: the control screen in another window ([RankingDisplayLink]), or the buttons of this
    // screen, which start paused.
    val linked by RankingDisplayLink.control.collectAsState()
    var localControl by remember { mutableStateOf(initialControl) }
    val control = if (separateControls) linked[tournamentId] ?: RankingDisplayControl() else localControl
    fun change(update: (RankingDisplayControl) -> RankingDisplayControl) {
        if (separateControls) RankingDisplayLink.updateControl(tournamentId, update) else localControl = update(localControl)
    }
    // The ranking up to the round the organizer chose, or the last one with results (Ernesto, 2026-11-30).
    val snapshot = remember(loaded, control.round) { loaded?.let { presenter.upToRound(it, control.round) } }
    var maxRowsPerScreen by remember { mutableIntStateOf(MAX_ROWS_PER_SCROLL) }
    val intervalSeconds = control.intervalSeconds.coerceAtLeast(MIN_INTERVAL_SECONDS)
    val podiumSecret = snapshot?.podiumSecret == true
    // The ranking on show has results that the players do not see yet: only then does the room wait for the organizer.
    // The last round hidden by default does not stop the projection in the rounds before it (Ernesto, 2026-11-30).
    val resultsHiddenNow = snapshot?.let { shown ->
        val from = shown.tournament.resultsHiddenFromRound ?: return@let false
        (control.round ?: shown.roundsWithResults.lastOrNull() ?: 0) >= from
    } == true
    // The prize giving: how many of the hidden top three each page shows, from the third up (Ernesto, 2026-11-27).
    val revealedByPage = control.revealed
    // While the public cannot see the results, the room sees them only after the organizer allows it.
    val showHiddenResults = control.showHiddenResults
    val playing = control.playing
    val showOrganizerLogo = control.showOrganizerLogo
    val showEmaLogo = control.showEmaLogo
    var pageIndex by remember { mutableIntStateOf(0) }
    // The part of the list on screen: the podium and the first rows, then the other rows in two columns
    // (Ernesto, 2026-11-29).
    var partIndex by remember { mutableIntStateOf(0) }
    var partLayout by remember { mutableStateOf(RankingPartLayout(firstRows = 10, perPart = 20)) }
    var remainingSeconds by remember { mutableIntStateOf(intervalSeconds) }

    fun refresh(force: Boolean = false) = scope.launch {
        loading = true
        error = null
        when (val result = presenter.load(tournamentId, force)) {
            is AppResult.Success -> {
                loaded = result.value
                loadedAt = clock.now()
                pageIndex = 0
                partIndex = 0
                remainingSeconds = intervalSeconds
            }
            is AppResult.Failure -> error = result.error.toUiText()
        }
        loading = false
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    // Whether the room can see this projection (Ernesto, 2026-11-30): its browser tab in front and its app open. The
    // browser tells the tab at once ([RankingDisplayCrossWindow.listenVisibility]); the lifecycle tells the app.
    var pageVisible by remember { mutableStateOf(RankingDisplayCrossWindow.pageVisible()) }
    val lifecycleState by lifecycle.currentStateFlow.collectAsState()
    val visible = pageVisible && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    LaunchedEffect(tournamentId) {
        refresh().join()
        // The ranking stays on a screen of the venue for hours, so it checks for new hands while it is open, quietly:
        // the page that shows stays. [TournamentListPoll.rankingDelay] sets how often. A hidden tab does not check.
        val isStarted = lifecycle.currentStateFlow.map { it.isAtLeast(Lifecycle.State.STARTED) }
        while (true) {
            waitOrUntilHidden(TournamentListPoll.rankingDelay(loaded?.tournament), isStarted)
            isStarted.first { it }
            val result = presenter.load(tournamentId, checkChanges = true)
            if (result is AppResult.Success) {
                if (result.value != loaded) loaded = result.value
                // The label tells how current the data is, so it moves on with every good check.
                loadedAt = clock.now()
            }
        }
    }
    val labels = rememberRankingLabels()
    val pages = remember(snapshot, control.hiddenTopThree, control.podiumModes, revealedByPage, labels) {
        snapshot?.toPages(labels)?.map { page -> page.shownBy(control, podiumSecret) }.orEmpty()
    }
    LaunchedEffect(pages.size) {
        if (pages.isNotEmpty()) pageIndex = pageIndex.coerceIn(0, pages.lastIndex)
    }

    val currentPage = pages.getOrNull(pageIndex)
    val rowCount = currentPage?.rows?.size ?: 0
    // The rows per screen fit each list by default, as few screens as can be read (Ernesto, 2026-11-30); or the
    // organizer chooses them.
    val rowsPerScroll = if (control.autoRows) {
        rankingAutoRows(rowCount, currentPage?.podiumMode ?: RankingPodiumMode.WITH_LIST, maxRowsPerScreen)
    } else {
        control.rowsPerScroll.coerceIn(MIN_ROWS_PER_SCROLL, maxOf(MIN_ROWS_PER_SCROLL, maxRowsPerScreen))
    }
    val parts = rankingPartCount(rowCount, partLayout.firstRows, partLayout.perPart, partLayout.podiumPlaces)
    val part = partIndex.coerceIn(0, parts - 1)
    // Over the title of each list on a wide screen: the tournament on the left and the round it is in on the right
    // (Ernesto, 2026-11-30).
    val tournamentName = snapshot?.tournament?.name?.trim()?.ifBlank { null }
    val roundText = snapshot?.let { rankingRoundText(it) }
    // Between the logos of a phone: the tournament over its round, each on its own line.
    val tournamentLines = snapshot?.let { rankingTournamentLine(it, separator = "\n") }

    fun goToPage(index: Int) {
        pageIndex = index
        partIndex = 0
        remainingSeconds = intervalSeconds
    }

    // The control screen asked for a list, or revealed a place of one: the room goes to that list, at its first part.
    LaunchedEffect(control.pageRequest) {
        if (control.pageRequest == 0) return@LaunchedEffect
        val index = pages.indexOfFirst { it.key == control.pageKey }
        if (index < 0) return@LaunchedEffect
        goToPage(index)
        remainingSeconds = intervalSeconds
    }

    // The control screen asked for the screen before or after this one: the part, or the list next to it.
    LaunchedEffect(control.stepRequest) {
        if (control.stepRequest == 0 || pages.isEmpty()) return@LaunchedEffect
        if (control.stepBy > 0) {
            if (part + 1 < parts) partIndex = part + 1 else goToPage((pageIndex + 1) % pages.size)
        } else if (part > 0) {
            partIndex = part - 1
        } else {
            val previous = (pageIndex - 1 + pages.size) % pages.size
            pageIndex = previous
            // Its last part: each list can have its own rows per screen, so the part settles when the list lays out.
            partIndex = Int.MAX_VALUE
        }
        remainingSeconds = intervalSeconds
    }

    // Which data this screen shows. The screen stays still, so it also says when it loaded.
    val dataStatusText = snapshot?.let { dataStatus(it.dataRevision, loadedAt, loaded = true).asString() }

    // Each projection has an id: with several open, the control screen follows one (Ernesto, 2026-11-29).
    val projectionId = remember { Random.nextLong().toString(36) }
    var lastStatus by remember { mutableStateOf<RankingDisplayStatus?>(null) }
    DisposableEffect(tournamentId) {
        val stop = RankingDisplayCrossWindow.listenVisibility { shown ->
            pageVisible = shown
            // Said right from the event: a hidden tab draws no frames, so the status of its next frame would wait until
            // it shows again.
            if (separateControls) lastStatus?.let { RankingDisplayLink.setStatus(tournamentId, it.copy(hidden = !shown), projectionId) }
        }
        onDispose { stop() }
    }

    // The control screen shows what the room sees.
    if (separateControls) {
        val status = RankingDisplayStatus(
            pages = pages.map { page -> RankingDisplayPage(page.key, page.title, podium = minOf(RANKING_PODIUM_PLACES, page.rows.size)) },
            pageIndex = pageIndex,
            remainingSeconds = remainingSeconds,
            maxRowsPerScroll = maxRowsPerScreen,
            rowsPerScroll = rowsPerScroll,
            resultsHidden = resultsHiddenNow,
            loading = loading && snapshot == null,
            dataStatus = dataStatusText,
            podiumSecret = podiumSecret,
            part = part + 1,
            parts = parts,
            tournamentName = snapshot?.tournament?.name,
            hidden = !visible,
            numRounds = loaded?.tournament?.numRounds ?: 0,
            roundsWithResults = loaded?.roundsWithResults.orEmpty(),
            round = snapshot?.roundInPlay,
        )
        SideEffect { lastStatus = status }
        LaunchedEffect(status) { RankingDisplayLink.setStatus(tournamentId, status, projectionId) }
        DisposableEffect(tournamentId) {
            RankingDisplayLink.hello(tournamentId)
            onDispose { RankingDisplayLink.closeStatus(tournamentId, projectionId) }
        }
    }

    // The countdown waits while the room cannot see the projection, and goes on from where it was (Ernesto, 2026-11-30).
    LaunchedEffect(playing, visible, pageIndex, part, parts, intervalSeconds, pages.size) {
        if (!playing || !visible || pages.isEmpty()) return@LaunchedEffect
        remainingSeconds = remainingSeconds.coerceIn(1, intervalSeconds)
        while (true) {
            while (remainingSeconds > 0) {
                delay(1_000)
                remainingSeconds -= 1
            }
            // The next part of the list, or the next list after its last part.
            if (part + 1 < parts) partIndex = part + 1 else goToPage((pageIndex + 1) % pages.size)
            remainingSeconds = intervalSeconds
        }
    }

    // The room sees the color of the main organizer of the tournament, not the green of the suite.
    // A narrow window, such as a tablet held upright, gets the phone layout (Ernesto, 2026-11-29).
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = LocalCompactLayout.current || maxWidth < RankingWideMinWidth
        val windowWidth = maxWidth
        CompositionLocalProvider(LocalCompactLayout provides narrow) {
            MtsBrandTheme(snapshot?.tournament?.let { organizationColor(it.primaryColor) }) {
                Surface(modifier = Modifier.fillMaxSize().appFocusGroup(), color = MaterialTheme.colorScheme.background) {
                    // Edge to edge: the background fills the whole window, the content stays clear of the system bars and the cutout.
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        Box(modifier = Modifier.fillMaxSize().appFocusGroup()) {
                            val compact = LocalCompactLayout.current
                            // On a phone the title goes between the logos (Ernesto, 2026-11-27), in the band they take: the
                            // logos and, while paused, their switches. The list starts under that band.
                            val hasLogos = snapshot?.tournament != null
                            // The logos on the wider side, with the co-organizers: the title and the footer stay clear of them.
                            val logosPerSide = if (compact) 1 else 1 + ((snapshot?.tournament?.coOrganizersWithLogo()?.size ?: 0) + 1) / 2
                            // On a tablet held upright the logos and the title between them grow with the width, as the
                            // rows do (Ernesto, 2026-11-29).
                            val bandScale = if (compact) (windowWidth / COMPACT_REFERENCE_WIDTH).coerceIn(1f, COMPACT_MAX_TEXT_SCALE) else 1f
                            val compactLogoSize = COMPACT_LOGO_SIZE * bandScale
                            // The switches of the logos are in the settings, never under the logos (Ernesto, 2026-12-01).
                            val compactBand = compactLogoSize
                            val compactTop = if (hasLogos) COMPACT_LOGO_TOP + compactBand + MtsTheme.spacing.sm else MtsTheme.spacing.xl
                            // The bar of the buttons at the bottom, when they are on the ranking, covers nothing.
                            val controlsRoom = if (separateControls) 0.dp else CONTROLS_BAR_ROOM
                            val showsPage = currentPage != null && !(resultsHiddenNow && !showHiddenResults)
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        if (compact) {
                                            PaddingValues(start = MtsTheme.spacing.sm, top = compactTop, end = MtsTheme.spacing.sm, bottom = MtsTheme.spacing.sm + controlsRoom)
                                        } else {
                                            PaddingValues(start = MtsTheme.spacing.xxxl, top = MtsTheme.spacing.xl, end = MtsTheme.spacing.xxxl, bottom = MtsTheme.spacing.xl + controlsRoom)
                                        },
                                    )
                                    .appFocusGroup(),
                            ) {
                                error?.let {
                                    AdminDialogTheme {
                                        AppErrorDialog(
                                            message = it,
                                            onDismiss = { error = null },
                                        )
                                    }
                                }
                                if (compact && showsPage) {
                                    // The seconds to the next list, as a thin bar under the title of a phone.
                                    Box(Modifier.fillMaxWidth().height(MtsTheme.spacing.sm), contentAlignment = Alignment.TopCenter) {
                                        if (playing) RankingCountdownBar(remainingSeconds, intervalSeconds, Modifier.testTag("ranking_countdown"))
                                    }
                                }
                                if (!compact && showsPage) {
                                    RankingFixedFontScale {
                                        RankingProjectionHeader(
                                            titles = pages.map { it.title },
                                            current = pageIndex,
                                            tournamentName = tournamentName,
                                            roundText = roundText,
                                            modifier = Modifier.fillMaxWidth().height(RANKING_HEADER_HEIGHT),
                                        )
                                    }
                                    Spacer(Modifier.height(MtsTheme.spacing.lg))
                                }
                                when {
                                    loading && snapshot == null -> AppLoading(Modifier.weight(1f), containerColor = Color.Transparent)
                                    currentPage == null -> AppEmptyState(
                                        icon = Icons.Default.Leaderboard,
                                        title = stringResource(Res.string.no_ranking_yet),
                                        message = stringResource(Res.string.the_ranking_shows_when_the_first),
                                        modifier = Modifier.weight(1f),
                                    )
                                    resultsHiddenNow && !showHiddenResults -> Column(
                                        modifier = Modifier.weight(1f).fillMaxWidth().testTag("ranking_hidden_results"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        AppEmptyState(
                                            icon = Icons.Default.VisibilityOff,
                                            title = stringResource(Res.string.ranking_hidden_from_public_title),
                                            message = stringResource(Res.string.ranking_hidden_from_public_message),
                                        )
                                        if (!separateControls) {
                                            FocusedButton(onClick = { change { it.copy(showHiddenResults = true) } }) {
                                                ButtonText(stringResource(Res.string.show_ranking_here_anyway))
                                            }
                                        }
                                    }
                                    else -> RankingFixedFontScale {
                                        RankingProjectionBody(
                                            page = currentPage,
                                            part = part,
                                            rowsPerScreen = rowsPerScroll,
                                            compact = compact,
                                            podiumMode = currentPage.podiumMode,
                                            onLayout = { partLayout = it },
                                            onMaxRowsChanged = { maxRowsPerScreen = it },
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                        )
                                        // Under the list: its part, and the lists of the ranking with this one in bold
                                        // (Ernesto, 2026-11-29). On a wide screen it goes between the logos.
                                        RankingProjectionFooter(
                                            part = part + 1,
                                            parts = parts,
                                            compact = compact,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                // On a wide screen in the middle of the row of the logos, halfway between the list and the
                                                // bottom edge (Ernesto, 2026-11-30).
                                                .padding(top = if (compact) MtsTheme.spacing.sm else MtsTheme.spacing.xl)
                                                .then(if (compact) Modifier else Modifier.height(LOGO_SIZE).padding(horizontal = logosWidth(LOGO_SIZE, logosPerSide) + MtsTheme.spacing.xl)),
                                        )
                                    }
                                }
                            }
                            if (compact && hasLogos && showsPage) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = COMPACT_LOGO_TOP, start = logosWidth(compactLogoSize, logosPerSide) + COMPACT_TITLE_GAP, end = logosWidth(compactLogoSize, logosPerSide) + COMPACT_TITLE_GAP)
                                        .height(compactBand)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    // With the tournament and its round over the title, in line with the logos (Ernesto, 2026-11-29).
                                    RankingFixedFontScale {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (!tournamentLines.isNullOrBlank()) {
                                                val lineStyle = MaterialTheme.typography.labelMedium
                                                // One line each, cut if too long, so the round always shows.
                                                tournamentLines.lines().forEach { line ->
                                                    Text(
                                                        text = line,
                                                        style = lineStyle.copy(fontSize = lineStyle.fontSize * bandScale, lineHeight = lineStyle.lineHeight * bandScale),
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.testTag("ranking_tournament_line"),
                                                    )
                                                }
                                            }
                                            RankingTitleCarousel(pages.map { it.title }, pageIndex, compact = true, scale = bandScale, modifier = Modifier.fillMaxWidth())
                                        }
                                    }
                                }
                            }
                            // With the control screen the room does not see it: the control screen does (Ernesto, 2026-11-27).
                            // Without it, only while paused: the room never sees it run (Ernesto, 2026-11-29).
                            dataStatusText?.takeIf { !separateControls && !playing }?.let { text ->
                                Text(
                                    text = text,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                    modifier = Modifier.align(Alignment.TopStart).padding(MtsTheme.spacing.sm),
                                )
                            }
                            snapshot?.tournament?.let { tournament ->
                                // The logos of the main organizer (when it has one), over the controls, and of the EMA.
                                val logoSize = if (compact) compactLogoSize else LOGO_SIZE
                                // On a wide screen in the bottom corners, beside the line of the parts and the lists.
                                val wideLogoPadding = MtsTheme.spacing.xl
                                // Each logo shows as its switch says, also while paused: the switches are in the Ranking
                                // control, or on Android and iOS in the settings of the bar (Ernesto, 2026-12-01).
                                val running = true
                                // The co-organizers by turns beside the organizer and beside the EMA, so both sides keep
                                // the same weight (Ernesto, 2026-11-30).
                                // On a phone or an upright tablet the title between the logos has no room for more.
                                val (leftCoOrganizers, rightCoOrganizers) = (if (compact) emptyList() else tournament.coOrganizersWithLogo()).splitBySides()
                                val coOrganizerLogo: @Composable (TournamentOrganizer) -> Unit = { organizer ->
                                    ProjectionLogo(
                                        running = running,
                                        showWhileRunning = organizer.id !in control.hiddenCoOrganizerLogos,
                                        onShowWhileRunningChange = { show -> change { it.withCoOrganizerLogo(organizer.id, show) } },
                                    ) {
                                        OrganizationLogo(organizer, size = logoSize)
                                    }
                                }
                                Row(
                                    modifier = if (compact) {
                                        Modifier.align(Alignment.TopStart).padding(start = MtsTheme.spacing.sm, top = COMPACT_LOGO_TOP)
                                    } else {
                                        Modifier.align(Alignment.BottomStart).padding(start = wideLogoPadding, bottom = wideLogoPadding + controlsRoom)
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(LOGO_GAP),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    tournament.mainOrganizerLogo()?.let { logoUrl ->
                                        ProjectionLogo(
                                            // With the control screen the room never sees the switch: it is there.
                                            running = running,
                                            showWhileRunning = showOrganizerLogo,
                                            onShowWhileRunningChange = { show -> change { it.copy(showOrganizerLogo = show) } },
                                        ) {
                                            OrganizationLogo(
                                                name = tournament.mainOrganizerName(),
                                                logoUrl = logoUrl,
                                                primaryColor = tournament.primaryColor,
                                                size = logoSize,
                                            )
                                        }
                                    }
                                    leftCoOrganizers.forEach { coOrganizerLogo(it) }
                                }
                                Row(
                                    modifier = if (compact) {
                                        Modifier.align(Alignment.TopEnd).padding(end = MtsTheme.spacing.sm, top = COMPACT_LOGO_TOP)
                                    } else {
                                        Modifier.align(Alignment.BottomEnd).padding(end = wideLogoPadding, bottom = wideLogoPadding + controlsRoom)
                                    },
                                    horizontalArrangement = Arrangement.spacedBy(LOGO_GAP),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    rightCoOrganizers.asReversed().forEach { coOrganizerLogo(it) }
                                    ProjectionLogo(
                                        running = running,
                                        showWhileRunning = showEmaLogo,
                                        onShowWhileRunningChange = { show -> change { it.copy(showEmaLogo = show) } },
                                    ) {
                                        EmaLogo(size = logoSize)
                                    }
                                }
                            }
                            if (playing && !compact && showsPage) {
                                // The seconds to the next part, at the left of a wide screen, in line with the title of the
                                // list and under the name of the tournament (Ernesto, 2026-11-30).
                                RankingCountdownRing(
                                    remaining = remainingSeconds,
                                    total = intervalSeconds,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = MtsTheme.spacing.xxxl, top = MtsTheme.spacing.xl + RANKING_HEADER_HEIGHT - RANKING_COUNTDOWN_RING_SIZE)
                                        .testTag("ranking_countdown"),
                                )
                            }
                            // The buttons on the ranking (Android and iOS) are a bar at the bottom on every screen, as on a phone
                            // (Ernesto, 2026-11-29), with the other settings in its sheet.
                            if (!separateControls) {
                                CompositionLocalProvider(LocalCompactLayout provides true) {
                                    RankingControls(
                                        playing = playing,
                                        themePreference = themePreference,
                                        rowsPerScroll = rowsPerScroll,
                                        maxVisibleRows = maxRowsPerScreen,
                                        intervalSeconds = intervalSeconds,
                                        pageIndex = pageIndex,
                                        pageCount = pages.size,
                                        onTogglePlaying = { change { it.copy(playing = !it.playing) } },
                                        onRowsChanged = { rows -> change { it.copy(rowsPerScroll = rows.coerceIn(MIN_ROWS_PER_SCROLL, maxRowsPerScreen), autoRows = false) } },
                                        onIntervalChanged = { seconds ->
                                            change { it.copy(intervalSeconds = seconds) }
                                            remainingSeconds = seconds
                                        },
                                        onPrevious = {
                                            if (pages.isNotEmpty()) goToPage((pageIndex - 1 + pages.size) % pages.size)
                                        },
                                        onNext = {
                                            if (pages.isNotEmpty()) goToPage((pageIndex + 1) % pages.size)
                                        },
                                        onToggleTheme = onToggleTheme,
                                        logoSwitches = { RankingLogoSwitches(control, { update -> change(update) }, snapshot?.tournament) },
                                        // On a phone, for the list on screen (Ernesto, 2026-11-30).
                                        showTopThree = currentPage?.let { !control.hidesTopThree(it.key, podiumSecret) } ?: true,
                                        onShowTopThreeChanged = { show -> currentPage?.let { page -> change { it.withHiddenTopThree(page.key, !show) } } },
                                        // The place that the next press shows: the lowest hidden one of the page, 3, then 2, then 1.
                                        nextReveal = currentPage?.rows?.take(RANKING_PODIUM_PLACES)?.indexOfLast { it.isMasked }?.takeIf { it >= 0 }?.plus(1),
                                        onReveal = {
                                            // The room watches the podium: the paging stops and the list goes back to its first part.
                                            partIndex = 0
                                            currentPage?.let { page -> change { it.reveal(page.key, podium = page.rows.size.coerceAtMost(RANKING_PODIUM_PLACES)) } }
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(if (compact) MtsTheme.spacing.sm else MtsTheme.spacing.lg),
                                    )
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
@OptIn(ExperimentalMaterial3Api::class)
private fun RankingControls(
    playing: Boolean,
    themePreference: ThemePreference,
    rowsPerScroll: Int,
    maxVisibleRows: Int,
    intervalSeconds: Int,
    pageIndex: Int,
    pageCount: Int,
    onTogglePlaying: () -> Unit,
    onRowsChanged: (Int) -> Unit,
    onIntervalChanged: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleTheme: () -> Unit,
    showTopThree: Boolean,
    onShowTopThreeChanged: (Boolean) -> Unit,
    /** The place (3, 2 or 1) that [onReveal] shows on this page, or null when its top three shows. */
    nextReveal: Int?,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier,
    /** The switches of the logos, in the settings: the projection shows none (Ernesto, 2026-12-01). */
    logoSwitches: @Composable () -> Unit = {},
) {
    val playFocusRequester = remember { FocusRequester() }
    val previousFocusRequester = remember { FocusRequester() }
    val nextFocusRequester = remember { FocusRequester() }
    val fewerRowsFocusRequester = remember { FocusRequester() }
    val moreRowsFocusRequester = remember { FocusRequester() }
    val shorterIntervalFocusRequester = remember { FocusRequester() }
    val longerIntervalFocusRequester = remember { FocusRequester() }
    val themeFocusRequester = remember { FocusRequester() }
    val revealFocusRequester = remember { FocusRequester() }

    val compact = LocalCompactLayout.current
    val settingsFocusRequester = remember { FocusRequester() }
    var settingsOpen by remember { mutableStateOf(false) }
    val activeFocusRequesters = buildList {
        add(playFocusRequester)
        if (nextReveal != null) add(revealFocusRequester)
        if (pageCount > 1) {
            add(previousFocusRequester)
            add(nextFocusRequester)
        }
        // On a phone the other settings are in a bottom sheet, so the bar has only its own buttons.
        if (compact) {
            add(settingsFocusRequester)
            return@buildList
        }
        if (rowsPerScroll > MIN_ROWS_PER_SCROLL) add(fewerRowsFocusRequester)
        if (rowsPerScroll < minOf(MAX_ROWS_PER_SCROLL, maxVisibleRows)) add(moreRowsFocusRequester)
        if (intervalSeconds > MIN_INTERVAL_SECONDS) add(shorterIntervalFocusRequester)
        add(longerIntervalFocusRequester)
        add(themeFocusRequester)
    }

    fun focusLoopFor(requester: FocusRequester): Modifier {
        val index = activeFocusRequesters.indexOf(requester).coerceAtLeast(0)
        return Modifier.focusLoop(
            previous = activeFocusRequesters[(index - 1 + activeFocusRequesters.size) % activeFocusRequesters.size],
            next = activeFocusRequesters[(index + 1) % activeFocusRequesters.size],
        )
    }

    LaunchedEffect(Unit) { playFocusRequester.requestFocus() }

    val playButton: @Composable () -> Unit = {
        FocusedIconButton(
            onClick = onTogglePlaying,
            focusRequester = playFocusRequester,
            buttonModifier = Modifier
                .size(if (LocalCompactLayout.current) 44.dp else 56.dp)
                .then(focusLoopFor(playFocusRequester)),
            showFocusHighlight = false,
        ) {
            Icon(
                imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(if (playing) Res.string.paging_pause else Res.string.paging_start),
                modifier = Modifier.size(34.dp),
            )
        }
    }
    val topThree: @Composable () -> Unit = {
        MtsCheckboxRow(
            text = stringResource(Res.string.show_first_3),
            checked = showTopThree,
            onCheckedChange = onShowTopThreeChanged,
            style = MaterialTheme.typography.labelSmall,
        )
    }
    val reveal: @Composable () -> Unit = {
        if (nextReveal != null) {
            FocusedButton(
                onClick = onReveal,
                focusRequester = revealFocusRequester,
                // Beside the ranking the button keeps to the width of the other controls, in two lines if needed.
                buttonModifier = focusLoopFor(revealFocusRequester)
                    .then(if (compact) Modifier else Modifier.widthIn(max = 136.dp))
                    .testTag("ranking_reveal_next"),
                contentPadding = if (compact) ButtonDefaults.ContentPadding else PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            ) {
                ButtonText(
                    textAlign = TextAlign.Center,
                    text = stringResource(
                        when (nextReveal) {
                            3 -> Res.string.reveal_third_place
                            2 -> Res.string.reveal_second_place
                            else -> Res.string.reveal_first_place
                        },
                    ),
                )
            }
        }
    }
    val pager: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            FocusedIconButton(
                onClick = onPrevious,
                enabled = pageCount > 1,
                focusRequester = previousFocusRequester,
                buttonModifier = focusLoopFor(previousFocusRequester),
            ) {
                Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = stringResource(Res.string.previous_ranking_list))
            }
            Text("${if (pageCount == 0) 0 else pageIndex + 1} / $pageCount")
            FocusedIconButton(
                onClick = onNext,
                enabled = pageCount > 1,
                focusRequester = nextFocusRequester,
                buttonModifier = focusLoopFor(nextFocusRequester),
            ) {
                Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = stringResource(Res.string.next_ranking_list))
            }
        }
    }
    val settings: @Composable () -> Unit = {
        if (compact) topThree()
        Row(verticalAlignment = Alignment.CenterVertically) {
            FocusedIconButton(
                onClick = { onRowsChanged((rowsPerScroll - 1).coerceAtLeast(MIN_ROWS_PER_SCROLL)) },
                enabled = rowsPerScroll > MIN_ROWS_PER_SCROLL,
                focusRequester = fewerRowsFocusRequester,
                buttonModifier = focusLoopFor(fewerRowsFocusRequester),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.show_fewer_rows))
            }
            Text(pluralStringResource(Res.plurals.rows_count, rowsPerScroll, rowsPerScroll))
            FocusedIconButton(
                onClick = {
                    onRowsChanged((rowsPerScroll + 1).coerceAtMost(minOf(MAX_ROWS_PER_SCROLL, maxVisibleRows)))
                },
                enabled = rowsPerScroll < minOf(MAX_ROWS_PER_SCROLL, maxVisibleRows),
                focusRequester = moreRowsFocusRequester,
                buttonModifier = focusLoopFor(moreRowsFocusRequester),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.show_more_rows))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            FocusedIconButton(
                onClick = { onIntervalChanged((intervalSeconds - 1).coerceAtLeast(MIN_INTERVAL_SECONDS)) },
                enabled = intervalSeconds > MIN_INTERVAL_SECONDS,
                focusRequester = shorterIntervalFocusRequester,
                buttonModifier = focusLoopFor(shorterIntervalFocusRequester),
            ) {
                Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.use_a_shorter_page_interval))
            }
            Text(stringResource(Res.string.seconds_short, intervalSeconds))
            FocusedIconButton(
                onClick = { onIntervalChanged(intervalSeconds + 1) },
                focusRequester = longerIntervalFocusRequester,
                buttonModifier = focusLoopFor(longerIntervalFocusRequester),
            ) {
                Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.use_a_longer_page_interval))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            FocusedIconButton(
                onClick = onToggleTheme,
                focusRequester = themeFocusRequester,
                buttonModifier = focusLoopFor(themeFocusRequester),
            ) {
                Icon(
                    imageVector = themePreference.icon,
                    contentDescription = themePreference.contentDescription,
                )
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) { logoSwitches() }
    }
    if (compact) {
        // A phone has no room at the side of the ranking. A small bar at the bottom keeps play and the pages
        // always at hand, and its settings button opens the other settings in a bottom sheet.
        Surface(
            modifier = modifier.alpha(if (playing) 0.4f else 1f).appFocusGroup(),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 3.dp,
            shadowElevation = 3.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                playButton()
                reveal()
                pager()
                FocusedIconButton(
                    onClick = { settingsOpen = true },
                    focusRequester = settingsFocusRequester,
                    buttonModifier = focusLoopFor(settingsFocusRequester),
                ) {
                    Icon(Icons.Default.Tune, contentDescription = stringResource(Res.string.settings))
                }
            }
        }
        if (settingsOpen) {
            TrackedDialog("RankingsSettings") {
                // A tool of the organizer: the colors of the admin app, not the color of the organizer.
                DialogBackHandler(onDismiss = { settingsOpen = false })
                AdminDialogTheme {
                    ModalBottomSheet(onDismissRequest = { settingsOpen = false }) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp).appFocusGroup(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(stringResource(Res.string.settings), style = MaterialTheme.typography.titleMedium)
                            settings()
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .alpha(if (playing) 0.12f else 1f)
                .verticalScrollWithIndicators(rememberScrollState())
                .appFocusGroup(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
        ) {
            playButton()
            topThree()
            reveal()
            pager()
            settings()
        }
    }
}

internal data class RankingPage(
    val key: String,
    val title: String,
    val nameHeader: String,
    val extraHeader: String? = null,
    val teamHeader: String? = null,
    val showCountry: Boolean = true,
    /** A team has no photo. */
    val showPhoto: Boolean = showCountry,
    val showPoints: Boolean = true,
    val showScore: Boolean = true,
    val rows: List<RankingRow>,
    /** How the list shows its top three (Ernesto, 2026-11-30). */
    val podiumMode: RankingPodiumMode = RankingPodiumMode.WITH_LIST,
    /** The one place of the podium that celebrates, or null: see [shownBy]. */
    val celebrate: Int? = null,
)

/**
 * The page as the control sets it (Ernesto, 2026-11-30): its podium mode, its top three hidden but for the places
 * revealed, and the one place that celebrates. Only one place celebrates, so the animations do not mix: the best place
 * revealed by hand, or in the last round ([podiumSecret]) the first when the top three shows. Otherwise none.
 */
internal fun RankingPage.shownBy(control: RankingDisplayControl, podiumSecret: Boolean): RankingPage {
    val hidden = control.hidesTopThree(key, podiumSecret)
    val revealed = (control.revealed[key] ?: 0).coerceIn(0, RANKING_PODIUM_PLACES)
    val mode = control.podiumMode(key, podiumSecret)
    val podium = minOf(RANKING_PODIUM_PLACES, rows.size)
    val celebrate = when {
        mode == RankingPodiumMode.NONE || podium == 0 -> null
        hidden -> (RANKING_PODIUM_PLACES + 1 - revealed).takeIf { revealed > 0 && it <= podium }
        podiumSecret -> 1
        else -> null
    }
    return copy(rows = rows.maskTopThree(hidden, revealed), podiumMode = mode, celebrate = celebrate)
}

internal data class RankingRow(
    val key: String,
    val position: Int,
    val name: String,
    val extra: String? = null,
    val team: String? = null,
    val points: Double,
    val score: Int,
    val country: String = "",
    val photoUrl: String? = null,
    val isMasked: Boolean = false,
    /** The player is excluded from the EMA ranking. The name shows with strikethrough. */
    val isExcluded: Boolean = false,
)

/** The texts of the ranking pages, resolved while the screen draws so the page builder needs no composable. */
private data class RankingLabels(
    val players: String,
    val teams: String,
    val chickenHands: String,
    val bestHands: String,
    val bestTableScores: String,
    val player: String,
    val team: String,
    val handScore: String,
    val tableScore: String,
    val playerN: (Any) -> String,
    val teamN: (Any) -> String,
    val substitution: (PlayerSubstitution) -> String,
)

@Composable
private fun rememberRankingLabels(): RankingLabels {
    val players = stringResource(Res.string.players)
    val teams = stringResource(Res.string.teams)
    val chickenHands = stringResource(Res.string.chicken_hands)
    val bestHands = stringResource(Res.string.best_hands)
    val bestTableScores = stringResource(Res.string.best_table_scores)
    val player = stringResource(Res.string.player)
    val team = stringResource(Res.string.team)
    val handScore = stringResource(Res.string.hand_score)
    val tableScore = stringResource(Res.string.table_score)
    val playerN = rememberTemplate(Res.string.player_n)
    val teamN = rememberTemplate(Res.string.team_n)
    val substitution = rememberSubstitutionLabel()
    return remember(players, teams, chickenHands, bestHands, bestTableScores, player, team, handScore, tableScore, playerN, teamN, substitution) {
        RankingLabels(players, teams, chickenHands, bestHands, bestTableScores, player, team, handScore, tableScore, playerN, teamN, substitution)
    }
}

private fun RankingSnapshot.toPages(labels: RankingLabels): List<RankingPage> {
    val slotsById = tournamentPlayers.associateBy { it.id }
    val playersByEma = basePlayers.associateBy { it.emaId }
    val teamNamesById = tournamentTeams.associate { it.id to it.name }
    val pages = mutableListOf<RankingPage>()
    // Before the first hand every player has 0 points: no page, the screen says that the ranking comes later.
    if (!rankings.hasResults) return pages

    if (rankings.players.isNotEmpty()) {
        pages += RankingPage(
            key = "players",
            title = labels.players,
            nameHeader = labels.player,
            // A tournament without teams shows no team: its players are all in "team 0" (Ernesto, 2026-11-30).
            teamHeader = labels.team.takeIf { isTeams },
            rows = rankings.players.map {
                it.toRow(slotsById, playersByEma, teamNamesById, labels).let { row -> if (isTeams) row else row.copy(team = null) }
            },
        )
    }
    if (isTeams && rankings.teams.isNotEmpty()) {
        pages += RankingPage(
            key = "teams",
            title = labels.teams,
            nameHeader = labels.team,
            showCountry = false,
            rows = rankings.teams.map { it.toRow(teamNamesById, labels) },
        )
    }
    if (tournament.countChickenHands && rankings.chickenHands.isNotEmpty()) {
        pages += RankingPage(
            key = "chicken-hands",
            title = labels.chickenHands,
            nameHeader = labels.player,
            extraHeader = labels.chickenHands,
            rows = rankings.chickenHands.map {
                it.toRow(slotsById, playersByEma, labels)
            },
        )
    }
    if (tournament.countBestHands && rankings.bestHands.isNotEmpty()) {
        pages += RankingPage(
            key = "best-hands",
            title = labels.bestHands,
            nameHeader = labels.player,
            extraHeader = labels.handScore,
            showPoints = false,
            showScore = false,
            rows = rankings.bestHands.map {
                it.toRow(slotsById, playersByEma, labels)
            },
        )
    }
    if (tournament.countBestTableScores && rankings.bestTableScores.isNotEmpty()) {
        pages += RankingPage(
            key = "best-table-scores",
            title = labels.bestTableScores,
            nameHeader = labels.player,
            extraHeader = labels.tableScore,
            showPoints = false,
            showScore = false,
            rows = rankings.bestTableScores.map {
                it.toRow(slotsById, playersByEma, labels)
            },
        )
    }
    return pages
}

/** Hides the top three of a page, except the [revealed] of its places from the third up. */
private fun List<RankingRow>.maskTopThree(mask: Boolean, revealed: Int): List<RankingRow> = mapIndexed { index, row ->
    row.copy(isMasked = mask && index < 3 - revealed)
}

private fun PlayerRanking.toRow(
    slots: Map<Int, TournamentPlayer>,
    players: Map<String, Player>,
    teamNames: Map<Int, String>,
    labels: RankingLabels,
) = RankingRow(
    key = "player-$playerId",
    position = position,
    name = displayName(playerId, slots, players, labels) + (substitution?.let { " (${labels.substitution(it)})" } ?: ""),
    team = teamNames[teamId] ?: labels.teamN(teamId),
    points = points,
    score = score,
    country = displayCountry(playerId, slots, players),
    photoUrl = displayPhoto(playerId, slots, players),
    isExcluded = substitution?.struckThrough == true,
)

private fun TeamRanking.toRow(teamNames: Map<Int, String>, labels: RankingLabels) = RankingRow(
    key = "team-$teamId",
    position = position,
    name = teamNames[teamId] ?: labels.teamN(teamId),
    points = points,
    score = score,
)

private fun ChickenHandRanking.toRow(slots: Map<Int, TournamentPlayer>, players: Map<String, Player>, labels: RankingLabels) = RankingRow(
    key = "chicken-$playerId",
    position = position,
    name = displayName(playerId, slots, players, labels),
    extra = chickenHands.toString(),
    points = points,
    score = score,
    country = displayCountry(playerId, slots, players),
    photoUrl = displayPhoto(playerId, slots, players),
)

private fun BestHandRanking.toRow(slots: Map<Int, TournamentPlayer>, players: Map<String, Player>, labels: RankingLabels) = RankingRow(
    key = "best-$position-$playerId",
    position = position,
    name = displayName(playerId, slots, players, labels),
    extra = handScore.toString(),
    points = points,
    score = score,
    country = displayCountry(playerId, slots, players),
    photoUrl = displayPhoto(playerId, slots, players),
)

private fun BestTableScoreRanking.toRow(slots: Map<Int, TournamentPlayer>, players: Map<String, Player>, labels: RankingLabels) = RankingRow(
    key = "table-score-$position-$playerId",
    position = position,
    name = displayName(playerId, slots, players, labels),
    extra = tableScore.toString(),
    points = points,
    score = score,
    country = displayCountry(playerId, slots, players),
    photoUrl = displayPhoto(playerId, slots, players),
)

private fun displayName(playerId: Int, slots: Map<Int, TournamentPlayer>, players: Map<String, Player>, labels: RankingLabels): String = slots[playerId]?.assignedEmaId?.let(players::get)?.displayName
    ?.takeIf { it.isNotBlank() }
    ?: labels.playerN(playerId).uppercase()

private fun displayCountry(playerId: Int, slots: Map<Int, TournamentPlayer>, players: Map<String, Player>): String = slots[playerId]?.assignedEmaId?.let(players::get)?.country.orEmpty()

private fun displayPhoto(playerId: Int, slots: Map<Int, TournamentPlayer>, players: Map<String, Player>): String? = slots[playerId]?.assignedEmaId?.let(players::get)?.publicPhotoUrl?.takeIf { it.isNotBlank() }

internal fun formatPoints(value: Double): String = if (value % 1.0 == 0.0) value.toInt().toString() else value.toString().trimEnd('0').trimEnd('.')

/** The width of a phone, where the phone layout of the ranking has its normal text size. */
internal val COMPACT_REFERENCE_WIDTH = 412.dp

/** How much the text of the phone layout can grow on a wider screen. */
internal const val COMPACT_MAX_TEXT_SCALE = 2f

/** The narrowest window with the wide layout: the podium beside the rows. A narrower one gets the phone layout. */
private val RankingWideMinWidth = 1_100.dp

/** The tournament line and the title over a list, on a wide screen. */
private val RANKING_HEADER_HEIGHT = 112.dp

/** The room the bar of the buttons takes at the bottom, when they are on the ranking. */
private val CONTROLS_BAR_ROOM = 80.dp

/** The logos of the main organizer and of the EMA in the corners of the ranking: big on a wide screen, small on a phone. */
private val LOGO_SIZE = 120.dp

/** The room between two logos on the same side. */
private val LOGO_GAP = 16.dp

/** The width of [count] logos of [size] side by side. */
private fun logosWidth(size: Dp, count: Int): Dp = size * count + LOGO_GAP * (count - 1)

/** The co-organizers whose logo can show on a projection, after the main organizer. */
internal fun Tournament.coOrganizersWithLogo(): List<TournamentOrganizer> = organizers.drop(1).filter { !it.logoUrl.isNullOrBlank() }

/** The co-organizers by turns: the first beside the organizer (left), the second beside the EMA (right), and so on. */
internal fun <T> List<T>.splitBySides(): Pair<List<T>, List<T>> = filterIndexed { index, _ -> index % 2 == 0 } to filterIndexed { index, _ -> index % 2 == 1 }
private val COMPACT_LOGO_SIZE = 64.dp

/** Where the small logos start on a phone: under the line that says which data the screen shows. */
private val COMPACT_LOGO_TOP = 24.dp

/** The room the title keeps on each side beyond the logos and their switches. */
private val COMPACT_TITLE_GAP = 40.dp

/** "Round 5 of 7": the last round with results, or null before the first one. */
@Composable
private fun rankingRoundText(snapshot: RankingSnapshot): String? = snapshot.roundInPlay?.let { stringResource(Res.string.ranking_round_of, it, snapshot.tournament.numRounds) }

/** The tournament and the last round with results, when there is one, joined by [separator]. */
@Composable
private fun rankingTournamentLine(snapshot: RankingSnapshot, separator: String): String = listOfNotNull(snapshot.tournament.name.trim().ifBlank { null }, rankingRoundText(snapshot)).joinToString(separator)
