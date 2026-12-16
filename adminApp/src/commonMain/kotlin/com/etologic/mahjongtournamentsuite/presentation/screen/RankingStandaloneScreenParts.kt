package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.BestHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestHandScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestTableScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.ChickenHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.PlayerWithdrawal
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentOrganizer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.DialogBackHandler
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.rememberSubstitutionLabel
import com.etologic.mahjongtournamentsuite.presentation.components.rememberWithdrawalLabel
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingSnapshot
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.contentDescription
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.util.rememberTemplate
import kotlinx.coroutines.flow.map
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.best_hand_scores
import mahjongtournamentsuite.adminapp.generated.resources.best_hands
import mahjongtournamentsuite.adminapp.generated.resources.best_table_scores
import mahjongtournamentsuite.adminapp.generated.resources.chicken_hands
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.hand_value
import mahjongtournamentsuite.adminapp.generated.resources.next_ranking_list
import mahjongtournamentsuite.adminapp.generated.resources.paging_pause
import mahjongtournamentsuite.adminapp.generated.resources.paging_start
import mahjongtournamentsuite.adminapp.generated.resources.payout
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.previous_ranking_list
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
import mahjongtournamentsuite.adminapp.generated.resources.table_score
import mahjongtournamentsuite.adminapp.generated.resources.team
import mahjongtournamentsuite.adminapp.generated.resources.team_n
import mahjongtournamentsuite.adminapp.generated.resources.teams
import mahjongtournamentsuite.adminapp.generated.resources.use_a_longer_page_interval
import mahjongtournamentsuite.adminapp.generated.resources.use_a_shorter_page_interval
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
@OptIn(ExperimentalMaterial3Api::class)
internal fun RankingControls(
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
internal data class RankingLabels(
    val players: String,
    val teams: String,
    val chickenHands: String,
    val bestHands: String,
    val bestTableScores: String,
    val bestHandScores: String,
    val player: String,
    val team: String,
    val handValue: String,
    val handScore: String,
    val tableScore: String,
    val playerN: (Any) -> String,
    val teamN: (Any) -> String,
    val substitution: (PlayerSubstitution) -> String,
    val withdrawal: (PlayerWithdrawal) -> String,
)

@Composable
internal fun rememberRankingLabels(): RankingLabels {
    val players = stringResource(Res.string.players)
    val teams = stringResource(Res.string.teams)
    val chickenHands = stringResource(Res.string.chicken_hands)
    val bestHands = stringResource(Res.string.best_hands)
    val bestTableScores = stringResource(Res.string.best_table_scores)
    val bestHandScores = stringResource(Res.string.best_hand_scores)
    val player = stringResource(Res.string.player)
    val team = stringResource(Res.string.team)
    val handValue = stringResource(Res.string.hand_value)
    val handScore = stringResource(Res.string.payout)
    val tableScore = stringResource(Res.string.table_score)
    val playerN = rememberTemplate(Res.string.player_n)
    val teamN = rememberTemplate(Res.string.team_n)
    val substitution = rememberSubstitutionLabel()
    val withdrawal = rememberWithdrawalLabel()
    return remember(players, teams, chickenHands, bestHands, bestTableScores, bestHandScores, player, team, handValue, handScore, tableScore, playerN, teamN, substitution, withdrawal) {
        RankingLabels(players, teams, chickenHands, bestHands, bestTableScores, bestHandScores, player, team, handValue, handScore, tableScore, playerN, teamN, substitution, withdrawal)
    }
}

internal fun RankingSnapshot.toPages(labels: RankingLabels): List<RankingPage> {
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
            extraHeader = labels.handValue,
            showPoints = false,
            showScore = false,
            rows = rankings.bestHands.map {
                it.toRow(slotsById, playersByEma, labels)
            },
        )
    }
    if (tournament.countBestHandScores && rankings.bestHandScores.isNotEmpty()) {
        pages += RankingPage(
            key = "best-hand-scores",
            title = labels.bestHandScores,
            nameHeader = labels.player,
            extraHeader = labels.handScore,
            showPoints = false,
            showScore = false,
            rows = rankings.bestHandScores.map {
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
    // A person who left during the tournament says so; otherwise the substitution, if any.
    name = displayName(playerId, slots, players, labels) +
        (withdrawal?.let { " (${labels.withdrawal(it)})" } ?: substitution?.let { " (${labels.substitution(it)})" } ?: ""),
    team = teamNames[teamId] ?: labels.teamN(teamId),
    points = points,
    score = score,
    country = displayCountry(playerId, slots, players),
    photoUrl = displayPhoto(playerId, slots, players),
    isExcluded = struckThrough,
)

private fun TeamRanking.toRow(teamNames: Map<Int, String>, labels: RankingLabels) = RankingRow(
    key = "team-$teamId",
    position = position,
    name = teamNames[teamId] ?: labels.teamN(teamId),
    points = points,
    score = score,
    // Every person of the team left during the tournament.
    isExcluded = withdrawn,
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

private fun BestHandScoreRanking.toRow(slots: Map<Int, TournamentPlayer>, players: Map<String, Player>, labels: RankingLabels) = RankingRow(
    key = "hand-score-$position-$playerId",
    position = position,
    name = displayName(playerId, slots, players, labels),
    extra = handScore.toString(),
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
internal val RankingWideMinWidth = 1_100.dp

/** How long the bar of the buttons on the ranking stays after the last input, and how long it fades. */
internal const val CONTROLS_HIDE_MILLIS = 3_000L

internal const val CONTROLS_FADE_MILLIS = 400

/** The logos of the organizers under the name of the tournament, on a wide screen. */
internal val HEADER_LOGO_SIZE = 88.dp

/** The logo of the EMA in the upper right corner of a wide screen. */
internal val EMA_CORNER_LOGO_SIZE = 120.dp

/** The room between two logos on the same side. */
internal val LOGO_GAP = 16.dp

/** The width of [count] logos of [size] side by side. */
internal fun logosWidth(size: Dp, count: Int): Dp = size * count + LOGO_GAP * (count - 1)

/** The co-organizers whose logo can show on a projection, after the main organizer. */
internal fun Tournament.coOrganizersWithLogo(): List<TournamentOrganizer> = organizers.drop(1).filter { !it.logoUrl.isNullOrBlank() }

internal val COMPACT_LOGO_SIZE = 64.dp

/** Where the small logos start on a phone: under the line that says which data the screen shows. */
internal val COMPACT_LOGO_TOP = 24.dp

/** The height of the dots of the parts under the title of a phone, and the room they take with the gap over them. */
internal val COMPACT_DOTS_HEIGHT = 8.dp

internal val COMPACT_DOTS_ROOM = COMPACT_DOTS_HEIGHT + 2.dp

/** The width of the line of the parts and the time under the title of a phone. */
internal val COMPACT_PARTS_LINE_WIDTH = 96.dp

/** The room the title keeps on each side beyond the logos and their switches. */
internal val COMPACT_TITLE_GAP = 40.dp

/** "Round 5 of 7": the last round with results, or null before the first one. */
@Composable
internal fun rankingRoundText(snapshot: RankingSnapshot): String? = snapshot.roundInPlay?.let { stringResource(Res.string.ranking_round_of, it, snapshot.tournament.numRounds) }

/** The tournament and the last round with results, when there is one, joined by [separator]. */
@Composable
internal fun rankingTournamentLine(snapshot: RankingSnapshot, separator: String): String = listOfNotNull(snapshot.tournament.name.trim().ifBlank { null }, rankingRoundText(snapshot)).joinToString(separator)
