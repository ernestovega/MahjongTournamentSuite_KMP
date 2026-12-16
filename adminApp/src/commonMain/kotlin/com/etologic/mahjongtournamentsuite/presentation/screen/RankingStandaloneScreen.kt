package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoading
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.EmaLogo
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import com.etologic.mahjongtournamentsuite.presentation.sync.TournamentListPoll
import com.etologic.mahjongtournamentsuite.presentation.sync.waitOrUntilHidden
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.theme.rememberScreenThemeController
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.dataStatus
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.no_ranking_yet
import mahjongtournamentsuite.adminapp.generated.resources.ranking_hidden_from_public_message
import mahjongtournamentsuite.adminapp.generated.resources.ranking_hidden_from_public_title
import mahjongtournamentsuite.adminapp.generated.resources.show_ranking_here_anyway
import mahjongtournamentsuite.adminapp.generated.resources.the_ranking_shows_when_the_first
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
    // On Android and iOS the bar of the buttons hides a few seconds after the last touch, key or mouse move, and comes
    // back with the next one, so the room sees only the ranking (Ernesto, 2026-12-01).
    var lastInput by remember { mutableIntStateOf(0) }
    var controlsShown by remember { mutableStateOf(true) }
    LaunchedEffect(lastInput) {
        controlsShown = true
        delay(CONTROLS_HIDE_MILLIS)
        controlsShown = false
    }
    val controlsAlpha by animateFloatAsState(if (controlsShown) 1f else 0f, tween(CONTROLS_FADE_MILLIS), label = "rankingControls")
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .then(
                if (separateControls) {
                    Modifier
                } else {
                    Modifier
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    lastInput++
                                }
                            }
                        }.onPreviewKeyEvent {
                            lastInput++
                            false
                        }
                },
            ),
    ) {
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
                            // On a phone one logo on each side of the title.
                            val logosPerSide = 1
                            // On a tablet held upright the logos and the title between them grow with the width, as the
                            // rows do (Ernesto, 2026-11-29).
                            val bandScale = if (compact) (windowWidth / COMPACT_REFERENCE_WIDTH).coerceIn(1f, COMPACT_MAX_TEXT_SCALE) else 1f
                            val compactLogoSize = COMPACT_LOGO_SIZE * bandScale
                            // The switches of the logos are in the settings, never under the logos (Ernesto, 2026-12-01).
                            // The band of the title is as tall as the logos, and the dots of the parts under the title.
                            val compactBand = compactLogoSize + COMPACT_DOTS_ROOM
                            val compactTop = if (hasLogos) COMPACT_LOGO_TOP + compactBand + MtsTheme.spacing.sm else MtsTheme.spacing.xl
                            // The bar of the buttons on the ranking goes over the list: it hides by itself, so the list keeps
                            // the bottom of the screen (Ernesto, 2026-12-01).
                            val showsPage = currentPage != null && !(resultsHiddenNow && !showHiddenResults)
                            // Each logo shows as its switch says, also while paused: the switches are in the Ranking control,
                            // or on Android and iOS in the settings of the bar (Ernesto, 2026-12-01).
                            val organizerLogos: @Composable (Tournament, Dp, Boolean) -> Unit = { tournament, size, withCoOrganizers ->
                                Row(horizontalArrangement = Arrangement.spacedBy(LOGO_GAP), verticalAlignment = Alignment.Top) {
                                    tournament.mainOrganizerLogo()?.takeIf { showOrganizerLogo }?.let { logoUrl ->
                                        OrganizationLogo(
                                            name = tournament.mainOrganizerName(),
                                            logoUrl = logoUrl,
                                            primaryColor = tournament.primaryColor,
                                            size = size,
                                        )
                                    }
                                    if (withCoOrganizers) {
                                        tournament.coOrganizersWithLogo()
                                            .filter { it.id !in control.hiddenCoOrganizerLogos }
                                            .forEach { OrganizationLogo(it, size = size) }
                                    }
                                }
                            }
                            val emaLogo: @Composable (Dp) -> Unit = { size -> if (showEmaLogo) EmaLogo(size = size) }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        if (compact) {
                                            PaddingValues(start = MtsTheme.spacing.sm, top = compactTop, end = MtsTheme.spacing.sm, bottom = MtsTheme.spacing.sm)
                                        } else {
                                            PaddingValues(start = MtsTheme.spacing.xxxl, top = MtsTheme.spacing.xl, end = MtsTheme.spacing.xxxl, bottom = MtsTheme.spacing.xl)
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
                                if (!compact && (showsPage || snapshot?.tournament != null)) {
                                    RankingFixedFontScale {
                                        RankingProjectionHeader(
                                            titles = pages.map { it.title },
                                            current = pageIndex,
                                            tournamentName = tournamentName,
                                            roundText = roundText,
                                            showTitles = showsPage,
                                            part = part + 1,
                                            parts = parts,
                                            modifier = Modifier.fillMaxWidth(),
                                            organizerLogos = { snapshot?.tournament?.let { organizerLogos(it, HEADER_LOGO_SIZE, true) } },
                                            emaLogo = { if (snapshot?.tournament != null) emaLogo(EMA_CORNER_LOGO_SIZE) },
                                            titleBandHeight = HEADER_LOGO_SIZE,
                                            // The time to the next screen fills the stretch of the part on screen (Ernesto, 2026-12-01).
                                            remainingSeconds = remainingSeconds.takeIf { playing },
                                            intervalSeconds = intervalSeconds,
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
                                            // The dots keep their room with one part too: the rows that fit depend on the
                                            // height left, and the parts on the rows.
                                            // The parts and the time to the next screen, as on a wide screen (Ernesto, 2026-12-01).
                                            Box(Modifier.padding(top = MtsTheme.spacing.xxs).height(COMPACT_DOTS_HEIGHT), contentAlignment = Alignment.Center) {
                                                RankingPartsLine(part + 1, parts, remainingSeconds.takeIf { playing }, intervalSeconds, Modifier.width(COMPACT_PARTS_LINE_WIDTH))
                                            }
                                        }
                                    }
                                }
                            }
                            if (compact) {
                                snapshot?.tournament?.let { tournament ->
                                    // On a phone the logo of the main organizer in the upper left corner and the one of the
                                    // EMA in the upper right one, with the title between them.
                                    Box(Modifier.align(Alignment.TopStart).padding(start = MtsTheme.spacing.sm, top = COMPACT_LOGO_TOP)) {
                                        organizerLogos(tournament, compactLogoSize, false)
                                    }
                                    Box(Modifier.align(Alignment.TopEnd).padding(end = MtsTheme.spacing.sm, top = COMPACT_LOGO_TOP)) {
                                        emaLogo(compactLogoSize)
                                    }
                                }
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
                                            .padding(if (compact) MtsTheme.spacing.sm else MtsTheme.spacing.lg)
                                            .alpha(controlsAlpha),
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
