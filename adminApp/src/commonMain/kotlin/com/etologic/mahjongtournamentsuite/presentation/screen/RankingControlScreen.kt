package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRankingControlAction
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestHandScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.BestTableScoreIcon
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyOnClick
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNotice
import com.etologic.mahjongtournamentsuite.presentation.components.MtsNoticeTone
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableWordsWidth
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.dataRevisionIn
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.hide_results_again_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.icon_chicken_mono
import mahjongtournamentsuite.adminapp.generated.resources.on_screen_badge
import mahjongtournamentsuite.adminapp.generated.resources.open_another_projection
import mahjongtournamentsuite.adminapp.generated.resources.open_projection
import mahjongtournamentsuite.adminapp.generated.resources.paging_pause
import mahjongtournamentsuite.adminapp.generated.resources.paging_start
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_change_round_confirm
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_change_round_latest
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_change_round_message
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_change_round_title
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_hidden_message
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_hide_last_round
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_hide_last_round_help
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_hide_top_three
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_last_round_note
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_lists
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_next_in
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_next_step
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_not_open_message
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_not_open_title
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_part
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_paused
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_playback
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_players_app
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_players_wait
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_previous_step
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_projection_hidden
import mahjongtournamentsuite.adminapp.generated.resources.ranking_control_show_hidden
import mahjongtournamentsuite.adminapp.generated.resources.results_hidden_notice
import mahjongtournamentsuite.adminapp.generated.resources.results_revealed_notice
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_message
import mahjongtournamentsuite.adminapp.generated.resources.reveal_results_confirm_title
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton as SegmentedButton

/**
 * Runs the projected ranking from another window or tab of the same computer (Ernesto, 2026-11-27): the paging, the
 * lists, the reveal of the podium one place at a time, the rows, the seconds, the logos and the theme. The room sees
 * only the ranking.
 */
@Composable
fun RankingControlScreen(
    tournamentId: String,
    onOpenProjection: () -> Unit,
    onBack: () -> Unit,
    /** The name of the tournament for the subtitle, before the projection opens and tells it. */
    loadTournamentName: suspend () -> String? = { null },
    /** The tournament, for what the player app shows of its last round (Ernesto, 2026-11-30). */
    loadTournament: suspend () -> Tournament? = { null },
    /** Hides the results from this round on in the player app; 0 shows them all. */
    setHideResultsFromRound: suspend (Int) -> AppResult<Unit> = { AppResult.Failure(AppError.Unexpected(null)) },
    /** The prize giving: reveals the hidden results to the players, or hides them again. */
    setResultsRevealed: suspend (Boolean) -> AppResult<Unit> = { AppResult.Success(Unit) },
) {
    val controls by RankingDisplayLink.control.collectAsState()
    val statuses by RankingDisplayLink.status.collectAsState()
    val control = controls[tournamentId] ?: RankingDisplayControl()
    val status = statuses[tournamentId]
    var loadedName by remember(tournamentId) { mutableStateOf<String?>(null) }
    LaunchedEffect(tournamentId) { loadedName = runCatching { loadTournamentName() }.getOrNull() }
    var tournament by remember(tournamentId) { mutableStateOf<Tournament?>(null) }
    LaunchedEffect(tournamentId) { tournament = runCatching { loadTournament() }.getOrNull() }
    val tournamentName = status?.tournamentName?.ifBlank { null } ?: tournament?.name?.ifBlank { null } ?: loadedName?.ifBlank { null }
    val telemetry = LocalTelemetry.current
    fun track(action: String) = telemetry.event(TelemetryEvent.RANKING_CONTROL, mapOf(TelemetryParam.ACTION to action))
    fun change(update: (RankingDisplayControl) -> RankingDisplayControl) {
        val before = RankingDisplayLink.control(tournamentId)
        val after = update(before)
        RankingDisplayLink.setControl(tournamentId, after)
        rankingControlActions(before, after, podiumSecret = status?.podiumSecret == true).forEach(::track)
    }
    val openProjection = {
        track(TelemetryRankingControlAction.PROJECTION_OPENED)
        onOpenProjection()
    }

    // A projection that is already open tells this screen what it shows.
    DisposableEffect(tournamentId) {
        RankingDisplayLink.hello(tournamentId)
        onDispose { }
    }

    AppScaffold(
        title = stringResource(Res.string.ranking_control),
        // Which tournament this control runs (Ernesto, 2026-11-29).
        subtitle = tournamentName,
        onBack = onBack,
        actions = {
            // With a projection open, it opens one more: the room can have several screens (Ernesto, 2026-11-29).
            AppTopBarButton(
                text = stringResource(if (status == null) Res.string.open_projection else Res.string.open_another_projection),
                icon = Icons.AutoMirrored.Filled.OpenInNew,
                onClick = openProjection,
            )
        },
    ) {
        Column {
            // The round whose ranking shows, as tabs joined to the top bar like in the tournament (Ernesto, 2026-11-30): the
            // rounds with results can be chosen, and the last one follows the new results.
            if (status != null && status.numRounds > 0 && status.roundsWithResults.isNotEmpty()) {
                val last = status.roundsWithResults.last()
                val shownRound = status.round ?: last
                var pendingRound by remember(tournamentId) { mutableStateOf<Int?>(null) }
                ControlRoundTabs(
                    numRounds = status.numRounds,
                    selected = shownRound,
                    enabled = { it <= last },
                    onSelect = { round -> if (round != shownRound) pendingRound = round },
                )
                // A change of round changes the ranking that the room sees, so it asks first (Ernesto, 2026-11-30).
                pendingRound?.let { round ->
                    ConfirmDialog(
                        name = "RankingControlConfirmRound",
                        title = stringResource(Res.string.ranking_control_change_round_title, round),
                        message = if (round >= last) {
                            stringResource(Res.string.ranking_control_change_round_latest, round)
                        } else {
                            stringResource(Res.string.ranking_control_change_round_message, round)
                        },
                        confirm = stringResource(Res.string.ranking_control_change_round_confirm),
                        onConfirm = {
                            pendingRound = null
                            change { it.copy(round = round.takeIf { r -> r < last }, revealed = emptyMap()) }
                        },
                        onDismiss = { pendingRound = null },
                    )
                }
            }
            // The cards over the whole width, in columns that stack on a narrow screen, like the statistics
            // (Ernesto, 2026-11-30).
            ScreenColumn(
                modifier = Modifier.weight(1f),
                maxWidth = Dp.Infinity,
                scrollable = true,
                contentPadding = PaddingValues(0.dp),
            ) {
                val playersAppCard: (@Composable () -> Unit)? = tournament?.let { current ->
                    {
                        PlayersAppCard(
                            tournament = current,
                            control = control,
                            roomWaits = status?.resultsHidden == true,
                            change = ::change,
                            setHideResultsFromRound = setHideResultsFromRound,
                            setResultsRevealed = setResultsRevealed,
                            reload = { tournament = runCatching { loadTournament() }.getOrNull() ?: current },
                        )
                    }
                }
                ControlCardsGrid { columns ->
                    if (status == null) {
                        SectionCard(
                            modifier = Modifier.testTag("ranking_control_not_open"),
                            title = stringResource(Res.string.ranking_control_not_open_title),
                        ) {
                            Text(stringResource(Res.string.ranking_control_not_open_message))
                            FocusedButton(onClick = openProjection) {
                                ButtonText(stringResource(Res.string.open_projection))
                            }
                        }
                        playersAppCard?.invoke()
                        DisplayCard(control, null, ::change, tournament)
                    } else {
                        val lists: @Composable () -> Unit = { ListsCard(control, status, ::change) }
                        val display: @Composable () -> Unit = { DisplayCard(control, status, ::change, tournament) }
                        // Paging first with one column or an even number of them, and in the middle column with an odd
                        // number, with Player app under it so the heights even out (Ernesto, 2026-11-30). The first
                        // cards fill the columns from the left, and each later card goes into the shortest column.
                        val used = minOf(columns, if (playersAppCard == null) 3 else 4)
                        val pagingAt = if (used > 1 && used % 2 == 1) used / 2 else 0
                        if (pagingAt == 0) {
                            PlaybackCard(control, status, ::change)
                            lists()
                            playersAppCard?.invoke()
                            display()
                        } else {
                            listOf(lists, display).forEachIndexed { index, card ->
                                if (index == pagingAt) PlaybackCard(control, status, ::change)
                                card()
                            }
                            playersAppCard?.invoke()
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackCard(
    control: RankingDisplayControl,
    status: RankingDisplayStatus,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
) {
    val pages = status.pages
    val current = pages.getOrNull(status.pageIndex)
    // While the room cannot see the projection it waits, so this screen shows it paused and its button waits too; it
    // goes on by itself when it shows again (Ernesto, 2026-11-30).
    val running = control.playing && !status.hidden
    // Each thing on its own line, with room around it: what the room sees, the buttons that move it, and when it moves
    // by itself (Ernesto, 2026-11-30).
    SectionCard(title = stringResource(Res.string.ranking_control_playback), verticalSpacing = MtsTheme.spacing.lg) {
        current?.let { OnScreenHeader(it.title, status) }
        PlaybackButtons(control, status, running, change)
        Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            RankingCountdownBar(remaining = status.remainingSeconds, total = control.intervalSeconds)
            // The state on the left and the data on the right; when both do not fit in one line, the data goes under
            // it (Ernesto, 2026-12-14: at 200 % "Paused" went down letter by letter).
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (running) {
                        stringResource(Res.string.ranking_control_next_in, status.remainingSeconds)
                    } else {
                        stringResource(Res.string.ranking_control_paused)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                status.dataStatus?.let { data ->
                    // Each part of the data is an item of its own, on the right: what does not fit next to the state
                    // goes to the next line with its separator in front, "· loaded 10:00:00" (Ernesto, 2026-12-14).
                    // A tap on any part copies "r123" (Ernesto, 2026-12-01).
                    data.split(DATA_STATUS_SEPARATOR).forEachIndexed { index, part ->
                        CopyOnClick(value = dataRevisionIn(data), kind = CopiedValue.DATA_REVISION) {
                            Text(
                                if (index == 0) part else "· $part",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                            )
                        }
                    }
                }
            }
        }
        // The projection does not show: what is pressed here waits for it, so the screen says why nothing moves
        // (Ernesto, 2026-11-30).
        if (status.hidden) ProjectionHiddenWarning()
        // One button for each list, like steps: the one on screen is selected (Ernesto, 2026-11-27).
        if (pages.size > 1) {
            // All the steps as tall as the tallest, when a name takes two lines (Ernesto, 2026-11-27). Each step has
            // the icon of its list; when the names do not fit (five lists on a phone), only the icons show, and the
            // name of the list on screen is above them.
            // A name also needs its longest word whole: "Hühnerhände" broke in the middle in German (13-dic-2026).
            val widestWord = dataTableWordsWidth(*pages.map { it.title }.toTypedArray(), style = MaterialTheme.typography.labelLarge) + PAGE_STEP_PADDING
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val withNames = maxWidth / pages.size >= maxOf(MIN_PAGE_STEP_WIDTH_WITH_NAME, widestWord)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    pages.forEachIndexed { index, page ->
                        SegmentedButton(
                            selected = index == status.pageIndex,
                            onClick = { change { it.showPage(page.key) } },
                            shape = SegmentedButtonDefaults.itemShape(index, pages.size),
                            modifier = Modifier.fillMaxHeight().testTag("ranking_control_page_${page.key}")
                                .then(if (withNames) Modifier else Modifier.semantics { contentDescription = page.title }),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            icon = {},
                            label = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    ListKindIcon(page.key)
                                    if (withNames) {
                                        Text(page.title, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** The narrowest step of a list that still shows its name under its icon. */
private val MIN_PAGE_STEP_WIDTH_WITH_NAME = 84.dp

/** The padding of a step around its name, both sides, and its border. */
private val PAGE_STEP_PADDING = 10.dp

/** The list that the room sees, big, with its part right under it (Ernesto, 2026-11-30). */
@Composable
private fun OnScreenHeader(title: String, status: RankingDisplayStatus) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The same badge as the list on screen in the Lists card (Ernesto, 2026-11-30).
        OnScreenBadge(Modifier.padding(bottom = MtsTheme.spacing.xs))
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall.holdingTitle(),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("ranking_control_on_screen"),
        )
        // The screen of a long list that the room sees, as "Part 1 of 3" (Ernesto, 2026-11-27).
        if (status.parts > 1) {
            Text(
                stringResource(Res.string.ranking_control_part, status.part, status.parts),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** Back, play and on, like a player: the big round play in the middle and only the icons at its sides (Ernesto, 2026-11-30). */
@Composable
private fun PlaybackButtons(
    control: RankingDisplayControl,
    status: RankingDisplayStatus,
    running: Boolean,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
) {
    // The play stays in the middle of the card, whatever the length of the texts at its sides (Ernesto, 2026-11-30).
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        val previous = stringResource(Res.string.ranking_control_previous_step)
        val next = stringResource(Res.string.ranking_control_next_step)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            FocusedOutlinedButton(
                onClick = { change { it.step(-1) } },
                buttonModifier = Modifier.testTag("ranking_control_previous"),
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = previous)
            }
        }
        FocusedButton(
            onClick = { change { it.copy(playing = !it.playing) } },
            enabled = !status.hidden,
            shape = CircleShape,
            contentPadding = PaddingValues(0.dp),
            buttonModifier = Modifier.size(64.dp).testTag("ranking_control_play"),
        ) {
            Icon(
                imageVector = if (running) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = stringResource(if (running) Res.string.paging_pause else Res.string.paging_start),
                modifier = Modifier.size(36.dp),
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            FocusedOutlinedButton(
                onClick = { change { it.step(1) } },
                buttonModifier = Modifier.testTag("ranking_control_next"),
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = next)
            }
        }
    }
}

/** Why nothing moves: the projection is out of sight, in a box of its own (Ernesto, 2026-11-30). */
@Composable
private fun ProjectionHiddenWarning() {
    // One short line (Ernesto, 2026-11-30).
    MtsNotice(
        text = stringResource(Res.string.ranking_control_projection_hidden),
        tone = MtsNoticeTone.Error,
        modifier = Modifier.testTag("ranking_control_projection_hidden"),
        icon = Icons.Default.VisibilityOff,
    )
}

/**
 * What the player app shows of the last round (Ernesto, 2026-11-30): hidden by default until the prize giving, the reveal
 * to the players, and whether the room sees the ranking meanwhile.
 */
@Composable
private fun PlayersAppCard(
    tournament: Tournament,
    control: RankingDisplayControl,
    roomWaits: Boolean,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
    setHideResultsFromRound: suspend (Int) -> AppResult<Unit>,
    setResultsRevealed: suspend (Boolean) -> AppResult<Unit>,
    reload: suspend () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var confirm by remember { mutableStateOf<Boolean?>(null) }
    val fromRound = tournament.hideResultsFromRound
    val lastRound = tournament.numRounds.coerceAtLeast(1)

    /** [after] runs once the server answers, as closing the confirmation that stayed open with its spinner. */
    fun run(after: () -> Unit = {}, action: suspend () -> AppResult<*>) {
        busy = true
        scope.launch {
            when (val result = action()) {
                is AppResult.Success -> reload()
                is AppResult.Failure -> error = result.error.toUiText()
            }
            after()
            busy = false
        }
    }
    SectionCard(title = stringResource(Res.string.ranking_control_players_app), modifier = Modifier.testTag("ranking_control_players_app")) {
        ExplainedSwitch(
            text = stringResource(Res.string.ranking_control_hide_last_round),
            // Another round chosen in the settings of the tournament says which (Ernesto, 2026-11-27).
            explanation = if (fromRound != null && fromRound != lastRound) {
                stringResource(Res.string.results_hidden_notice, fromRound)
            } else {
                stringResource(Res.string.ranking_control_hide_last_round_help)
            },
            checked = fromRound != null,
            enabled = !busy,
            onCheckedChange = { hide -> run { setHideResultsFromRound(if (hide) lastRound else 0) } },
            modifier = Modifier.testTag("ranking_control_hide_last_round"),
        )
        if (fromRound != null) {
            val revealed = tournament.resultsRevealed
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
            ) {
                Text(
                    if (revealed) stringResource(Res.string.results_revealed_notice) else stringResource(Res.string.ranking_control_players_wait),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (revealed) {
                    FocusedOutlinedButton(onClick = { confirm = false }, enabled = !busy, buttonModifier = Modifier.testTag("ranking_control_hide_again")) {
                        ButtonText(stringResource(Res.string.hide_results_again))
                    }
                } else {
                    FocusedButton(onClick = { confirm = true }, enabled = !busy, buttonModifier = Modifier.testTag("ranking_control_reveal_results")) {
                        ButtonText(stringResource(Res.string.reveal_results))
                    }
                }
            }
            // While the players wait, the room sees the ranking only when the organizer says so (Ernesto, 2026-11-27).
            if (!revealed && roomWaits) {
                ExplainedSwitch(
                    text = stringResource(Res.string.ranking_control_show_hidden),
                    explanation = stringResource(Res.string.ranking_control_hidden_message),
                    checked = control.showHiddenResults,
                    onCheckedChange = { show -> change { it.copy(showHiddenResults = show) } },
                    modifier = Modifier.testTag("ranking_control_show_hidden"),
                )
            }
        }
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    when (confirm) {
        true -> ConfirmDialog(
            name = "RankingControlConfirmReveal",
            title = stringResource(Res.string.reveal_results_confirm_title),
            message = stringResource(Res.string.reveal_results_confirm_message),
            confirm = stringResource(Res.string.reveal_results),
            // It stays open, with a spinner in the button, until the server answers (busy-confirm-buttons, 19-dic-2026).
            onConfirm = { if (!busy) run(after = { confirm = null }) { setResultsRevealed(true) } },
            onDismiss = { if (!busy) confirm = null },
            busy = busy,
        )
        false -> ConfirmDialog(
            name = "RankingControlConfirmHideAgain",
            title = stringResource(Res.string.hide_results_again_confirm_title),
            message = stringResource(Res.string.hide_results_again_confirm_message),
            confirm = stringResource(Res.string.hide_results_again),
            // It stays open, with a spinner in the button, until the server answers (busy-confirm-buttons, 19-dic-2026).
            onConfirm = { if (!busy) run(after = { confirm = null }) { setResultsRevealed(false) } },
            onDismiss = { if (!busy) confirm = null },
            busy = busy,
        )
        null -> Unit
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListsCard(
    control: RankingDisplayControl,
    status: RankingDisplayStatus,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
) {
    // What the last round does by itself, so nothing surprises the organizer (Ernesto, 2026-11-30), in the info icon of
    // the title (Ernesto, 14-dic-2026: no explanatory text on screen).
    SectionCard(
        title = stringResource(Res.string.ranking_control_lists),
        titleAction = { InfoTip(stringResource(Res.string.ranking_control_last_round_note), Modifier.testTag("ranking_control_last_round_note")) },
    ) {
        // Each list in a card of its own (Ernesto, 2026-11-30): how it shows its podium, whether it hides its top three,
        // and the reveal of its places.
        status.pages.forEachIndexed { index, page ->
            val onScreen = index == status.pageIndex
            ListSubCard(onScreen = onScreen, modifier = Modifier.testTag("ranking_control_list_${page.key}")) {
                // When the name and the badge do not fit, the badge goes under: the name is never cut (14-dic-2026).
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    ListKindIcon(page.key)
                    Text(
                        page.title,
                        style = MaterialTheme.typography.titleSmall.emphasized(),
                    )
                    // The list that the room sees now (Ernesto, 2026-11-30).
                    if (onScreen) OnScreenBadge(Modifier.testTag("ranking_control_on_screen_${page.key}"))
                }
                ListSettings(control, status, page, change)
            }
        }
    }
}

/** A list of the Lists card, in a card of its own; the one on screen has the edge in the color of the app. */
@Composable
private fun ListSubCard(onScreen: Boolean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    MtsCard(
        modifier = modifier.fillMaxWidth(),
        style = MtsCardStyle.Inset,
        border = if (onScreen) MtsCardDefaults.ownBorder() else MtsCardDefaults.outlinedBorder(),
    ) {
        Column(Modifier.padding(MtsTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), content = content)
    }
}

/** The icon of a list, as in the rankings of the player app. */
@Composable
private fun ListKindIcon(pageKey: String) {
    // The drawings of the awards fill their box, the Material icons and the chicken leave a margin inside it: these get
    // a bigger box so all of them look the same size (Ernesto, 2026-12-14). All grow with the letters.
    val size = 22.dp.withTextScale()
    val padded = 28.dp.withTextScale()
    when (pageKey) {
        "players" -> Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(padded))
        "teams" -> Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(padded))
        "chicken-hands" -> Icon(painterResource(Res.drawable.icon_chicken_mono), contentDescription = null, modifier = Modifier.size(padded))
        "best-hands" -> BestHandIcon(size = size, contentDescription = null)
        "best-table-scores" -> BestTableScoreIcon(size = size, contentDescription = null)
        "best-hand-scores" -> BestHandScoreIcon(size = size, contentDescription = null)
        else -> Icon(Icons.Default.FormatListNumbered, contentDescription = null, modifier = Modifier.size(padded))
    }
}

/** "▶ ON SCREEN" beside the name of the list that the room sees now (Ernesto, 2026-11-30). */
@Composable
private fun OnScreenBadge(modifier: Modifier = Modifier) {
    Surface(shape = MtsTheme.shapes.pill, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, modifier = modifier) {
        Row(
            Modifier.padding(start = MtsTheme.spacing.xs, end = MtsTheme.spacing.sm, top = MtsTheme.spacing.xxs, bottom = MtsTheme.spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp.withTextScale()))
            Text(stringResource(Res.string.on_screen_badge).uppercase(), style = MaterialTheme.typography.labelMedium.emphasized(), maxLines = 1)
        }
    }
}

@Composable
private fun ListSettings(
    control: RankingDisplayControl,
    status: RankingDisplayStatus,
    page: RankingDisplayPage,
    change: ((RankingDisplayControl) -> RankingDisplayControl) -> Unit,
) {
    // Only the players have a podium, as only they have photos (Ernesto, 2026-12-14).
    if (page.key == RANKING_PLAYERS_PAGE) {
        PodiumModeButtons(
            pageKey = page.key,
            selected = control.podiumMode(page.key, status.podiumSecret),
            onSelect = { mode -> change { it.withPodiumMode(page.key, mode) } },
        )
    }
    val hidden = control.hidesTopThree(page.key, status.podiumSecret)
    MtsSwitchRow(
        checked = hidden,
        onCheckedChange = { hide -> change { it.withHiddenTopThree(page.key, hide) } },
        modifier = Modifier.testTag("ranking_control_hide_top_${page.key}"),
    ) {
        Text(stringResource(Res.string.ranking_control_hide_top_three), modifier = Modifier.weight(1f))
    }
    if (!hidden) return
    // One button per place, in the order of the reveal: 3rd, 2nd, 1st. A revealed place shows a check, the
    // next one is the button to press, and the ones after it wait (Ernesto, 2026-11-29).
    val nextReveal = control.nextReveal(page, status.podiumSecret)
    val shown = (control.revealed[page.key] ?: 0).coerceIn(0, 3)
    val buttons: @Composable () -> Unit = {
        Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            for (place in 3 downTo 1) {
                if (place > page.podium) continue
                PodiumPlaceButton(
                    place = place,
                    revealed = place > 3 - shown,
                    next = place == nextReveal,
                    onReveal = { change { it.reveal(page.key, page.podium) } },
                    onHide = { change { it.hide(page.key, place) } },
                    modifier = Modifier.testTag(if (place == nextReveal) "ranking_control_reveal_${page.key}" else "ranking_control_place_${page.key}_$place"),
                )
            }
        }
    }
    // The reveal, 3rd, 2nd and 1st, under the switch that hides them.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) { buttons() }
}
