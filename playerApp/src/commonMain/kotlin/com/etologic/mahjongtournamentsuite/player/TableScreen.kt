package com.etologic.mahjongtournamentsuite.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenHandMark
import com.etologic.mahjongtournamentsuite.presentation.components.FitNumber
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSwitchRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTintedChip
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PalmUpHand
import com.etologic.mahjongtournamentsuite.presentation.components.PalmUpHandColor
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePlayerNumberDigits
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.SelfDrawIcon
import com.etologic.mahjongtournamentsuite.presentation.components.TableSeatsView
import com.etologic.mahjongtournamentsuite.presentation.components.playerNumber
import com.etologic.mahjongtournamentsuite.presentation.components.prevalentWind
import com.etologic.mahjongtournamentsuite.presentation.components.rememberReduceMotion
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenItemScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.details_no_hands_message
import mahjongtournamentsuite.playerapp.generated.resources.details_no_hands_title
import mahjongtournamentsuite.playerapp.generated.resources.entry_points_abbr
import mahjongtournamentsuite.playerapp.generated.resources.hand_discard
import mahjongtournamentsuite.playerapp.generated.resources.hand_draw
import mahjongtournamentsuite.playerapp.generated.resources.hand_paid_by
import mahjongtournamentsuite.playerapp.generated.resources.hand_penalty
import mahjongtournamentsuite.playerapp.generated.resources.hand_self_pick
import mahjongtournamentsuite.playerapp.generated.resources.round_clock_over
import mahjongtournamentsuite.playerapp.generated.resources.round_clock_paused
import mahjongtournamentsuite.playerapp.generated.resources.round_clock_remaining
import mahjongtournamentsuite.playerapp.generated.resources.round_will_start_at
import mahjongtournamentsuite.playerapp.generated.resources.round_will_start_on_at
import mahjongtournamentsuite.playerapp.generated.resources.stat_hands
import mahjongtournamentsuite.playerapp.generated.resources.stats_round_table
import mahjongtournamentsuite.playerapp.generated.resources.stats_round_table_short
import mahjongtournamentsuite.playerapp.generated.resources.table_details
import mahjongtournamentsuite.playerapp.generated.resources.table_hand_progress
import mahjongtournamentsuite.playerapp.generated.resources.table_mistake_hint
import mahjongtournamentsuite.playerapp.generated.resources.table_results_hidden_message
import mahjongtournamentsuite.playerapp.generated.resources.table_results_hidden_title
import mahjongtournamentsuite.playerapp.generated.resources.table_sign_in_to_enter_hands
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

/**
 * The rules at hand during the game, and the contact with support as in the other screens. On a phone they go into the
 * menu, after the account buttons.
 */
@Composable
internal fun TableTopBarActions(navController: NavHostController) {
    RulesTopBarButton(navController, dividerAbove = true, dividerBelow = true)
    ContactTopBarButton(navController)
}

@Composable
fun TableScreen(navController: NavHostController, tournamentId: String, roundId: Int, tableId: Int) {
    var reloadKey by remember { mutableStateOf(0) }
    val (view, message) = rememberTournamentView(tournamentId, reloadKey, tableRoundId = roundId, tableId = tableId)
    val table = view?.tables?.firstOrNull { it.roundId == roundId && it.tableId == tableId }
    // A hand that arrives while the screen is open animates in, and the totals count to their new values. The phone that
    // saved it animates too, so the four players see the same.
    val reduceMotion = rememberReduceMotion()
    val changes = remember { TableChangeTracker() }
    val change = remember(table?.hands) { table?.let { changes.update(it.hands, animate = !reduceMotion) } }
    var preselectWinner by remember { mutableStateOf<Int?>(null) }
    // The detailed list of hands is a switch under the seats.
    var details by rememberSaveable { mutableStateOf(false) }
    // The clock moves on, so a table whose time ends while the screen is open closes for hands. The Play of the
    // Timer comes with the next check of the server.
    // The time of the venue from the first frame: a device in another zone would show another phase for a moment.
    val venue = view?.tournament
    val now by produceState(venue?.currentVenueDateTime() ?: currentLocalDateTime(), venue) {
        while (true) {
            value = venue?.currentVenueDateTime() ?: currentLocalDateTime()
            delay(5_000)
        }
    }

    val session = koinInject<PlayerSessionPresenter>()
    // Anyone can follow the table. Writing hands needs the account of a player who sits at it.
    val signedIn by produceState(true) { value = session.hasSession() }

    val account = rememberAccountActions(navController)
    account.Dialogs()
    // The numbers of the players have as many digits as the number of players of the tournament: "#07", or "#007".
    ProvidePlayerNumberDigits(view?.tournament?.numPlayers ?: 0) {
        AppScaffold(
            rootLeadingActions = { account.Buttons() },
            // The round and the table are the title. The tournament is the subtitle.
            title = stringResource(Res.string.stats_round_table, roundId, tableId),
            // With a big text the table comes first and the round goes short, so the number of the table, which is what
            // the player looks for, always shows (Ernesto, 2026-12-06).
            shortTitle = stringResource(Res.string.stats_round_table_short, roundId, tableId),
            subtitle = view?.tournament?.name,
            shortSubtitle = view?.tournament?.shortName,
            isLoading = view == null && message == null,
            contentLoading = view == null && message == null,
            autoFocusFirst = false,
            onBack = { navController.popBackStack() },
            actions = { TableTopBarActions(navController) },
        ) {
            ScreenColumn(
                maxWidth = 720.dp,
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                scrollable = true,
            ) {
                MessageDialog(message)
                if (view == null || table == null) return@ScreenColumn
                // The tournament hides the results of this round until the prize giving. The players of the table see theirs.
                if (table.table.resultsHidden) {
                    EmptyState(Icons.Default.VisibilityOff, stringResource(Res.string.table_results_hidden_title), stringResource(Res.string.table_results_hidden_message))
                    return@ScreenColumn
                }
                val complete = view.isFinished(table, now)
                val handNumber = minOf(table.doneHands + 1, 16)
                // A hand that arrives, a correction or a deletion is said by the screen reader, also without animations.
                // The announcer shares a box with the seats: alone it would be one more item of the column, with its
                // 16 dp gap above the row of the time left (Ernesto, 2026-11-25).
                Box {
                    HandChangeAnnouncement(changes.latest)
                    TableSeatsView(
                        seats = table.seatsFor(view, withLevelChange = true),
                        handNumber = handNumber,
                        // Before the round starts and on a finished table there is no hand in play, so the circle in the middle is hidden.
                        centerLabel = when {
                            complete -> ""
                            view.matchPhaseOf(roundId, now) == MatchPhase.NOT_STARTED -> ""
                            // Only the numbers: the word "Hand" is for the screen reader (Ernesto, 2026-12-15).
                            else -> "$handNumber/${table.hands.size}"
                        },
                        centerDescription = stringResource(Res.string.table_hand_progress, handNumber, table.hands.size),
                        showPoints = complete,
                        // The prevalent wind of the hand in play, under its number in the circle (Ernesto, 2026-12-15).
                        centerWind = prevalentWind(handNumber),
                        windsKnown = table.seatsAssigned,
                        // The switch shows only while the table is in play: not before the gong, and not on a finished table
                        // (Ernesto, 2026-11-25).
                        diffsAvailable = view.tournament.showTableDiffs &&
                            !complete &&
                            view.matchPhaseOf(roundId, now) != MatchPhase.NOT_STARTED,
                        // The time left of the round is at the top left, above the seats.
                        leading = if (complete) null else ({ RoundClockLine(view.tournament, roundId) }),
                        animateScoreChanges = change != null,
                        asList = !complete && view.matchPhaseOf(roundId, now) == MatchPhase.NOT_STARTED,
                        // On a table that takes hands, a tap on a player starts a hand won by that player.
                        // Otherwise it opens the player, also in a new tab of the browser with the wheel or Ctrl+click.
                        onPlayerClick = OpenItemScreen(
                            routeOf = { slot: Int -> if (view.canAddHands(table, now)) null else TournamentPlayerRoute(tournamentId, slot) },
                        ) { slot ->
                            if (view.canAddHands(table, now)) {
                                preselectWinner = slot
                            } else {
                                navController.navigate(TournamentPlayerRoute(tournamentId, slot))
                            }
                        },
                    )
                }
                HandEntryPanel(
                    tournamentId = tournamentId,
                    roundId = roundId,
                    tableId = tableId,
                    view = view,
                    table = table,
                    now = now,
                    preselectWinner = preselectWinner,
                    onPreselectHandled = { preselectWinner = null },
                    onSaved = { reloadKey++ },
                )
                if (!signedIn && view.isOngoing(table, now) && !table.table.useTotalsOnly) {
                    OutlinedButton(onClick = { navController.navigate(SignInRoute()) }, Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                        ButtonText(stringResource(Res.string.table_sign_in_to_enter_hands), Modifier.padding(start = 8.dp))
                    }
                }
                HandHistory(view, table, details, change) { details = it }
            }
        }
    }
}

@Composable
private fun HandHistory(
    view: PlayerTournamentView,
    table: PlayerTable,
    details: Boolean,
    change: HandListChange?,
    onDetailsChange: (Boolean) -> Unit,
) {
    // A divider and extra space separate the list from the players and the buttons above. The title under it has no
    // fill around its letters while the button or the card above ends with its own, so it gets room below as well: the
    // space looks the same on both sides (Ernesto, 14-dic-2026).
    MtsSectionDivider(Modifier.padding(top = MtsTheme.spacing.lg, bottom = MtsTheme.spacing.sm + MtsTheme.spacing.xxs))
    val title: @Composable () -> Unit = {
        Text(
            stringResource(Res.string.stat_hands),
            style = MaterialTheme.typography.headlineSmall.emphasized().holdingTitle(),
            textAlign = TextAlign.Center,
        )
    }
    val detailsSwitch: @Composable (Modifier) -> Unit = { modifier ->
        MtsSwitchRow(checked = details, onCheckedChange = onDetailsChange, modifier = modifier) {
            Text(stringResource(Res.string.table_details), style = MaterialTheme.typography.labelLarge)
        }
    }
    if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        // With a big system text the title and the switch do not fit in one line and overlapped: the switch goes under
        // the title (UX review, 5-dic-2026).
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            title()
            detailsSwitch(Modifier.align(Alignment.End))
        }
    } else {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            title()
            detailsSwitch(Modifier.align(Alignment.CenterEnd))
        }
    }
    if (details) {
        HandDetailsTable(table, change) { seat -> SeatWind.entries.getOrNull(seat) }
    } else if (table.hands.none { it.isDone || it.penaltyRows().isNotEmpty() }) {
        EmptyState(Icons.Default.Edit, stringResource(Res.string.details_no_hands_title), stringResource(Res.string.details_no_hands_message))
    } else {
        // A saved hand is only changed by the staff. A player of the table reads who to tell, in plain words: the staff, not a referee (Ernesto, 2026-12-06).
        if (view.mySlotId != null && view.mySlotId in table.table.playerIds) {
            Text(
                stringResource(Res.string.table_mistake_hint),
                Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        HandList(view, table, change)
    }
}

/**
 * The newest item is at the top. Each hand is one card. The penalties of a hand were given before its result,
 * so they come under the result, with a divider. A hand that is not done shows only its penalties.
 *
 * A [change] from another device moves: a new hand slides in from the top with a green glow that fades, a changed
 * hand glows twice softly, and a hand that is gone folds away.
 */
@Composable
private fun HandList(view: PlayerTournamentView, table: PlayerTable, change: HandListChange?) {
    val shown = table.hands.filter { it.isListed() }.map { it to false }
    // A gone hand stays in the list as it was until it has folded away.
    val gone = change?.removed.orEmpty().filter { old -> shown.none { it.first.handId == old.handId } }.map { it to true }
    (shown + gone).sortedByDescending { it.first.handId }.forEach { (hand, isGone) ->
        key(hand.handId, isGone) {
            val isNew = change != null && hand.handId in change.added
            val visible = remember { MutableTransitionState(!isNew) }
            visible.targetState = !isGone
            AnimatedVisibility(
                visibleState = visible,
                enter = expandVertically(tween(HAND_ENTER_MILLIS), expandFrom = Alignment.Top) +
                    slideInVertically(tween(HAND_ENTER_MILLIS)) { -it / 2 } +
                    fadeIn(tween(HAND_ENTER_MILLIS)),
                exit = shrinkVertically(tween(HAND_EXIT_MILLIS), shrinkTowards = Alignment.Top) + fadeOut(tween(HAND_EXIT_MILLIS)),
            ) {
                HandCard(view, table, hand, change)
            }
        }
    }
}

@Composable
private fun HandCard(view: PlayerTournamentView, table: PlayerTable, hand: TableHand, change: HandListChange?) {
    val penalties = hand.penaltyRows().asReversed()
    val glow = rememberHandGlow(hand.handId, change)
    val base = MaterialTheme.colorScheme.surfaceContainerHigh
    val accent = handGlowColor(hand.handId, change)
    MtsCard(
        Modifier.fillMaxWidth(),
        containerColor = lerp(base, accent.copy(alpha = 0.35f).compositeOver(base), glow),
        border = if (glow > 0f) BorderStroke(2.dp, accent.copy(alpha = glow)) else null,
    ) {
        // The hand number is in a narrow column at the start, centered on the whole card. The dividers stay in
        // the content column, so they do not cross the column of the number.
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            // A bit more air after the number with the normal text; with a big text the card needs the width
            // (Ernesto, 2026-12-09).
            val numberEnd = if (LocalDensity.current.fontScale < LARGE_TEXT_SCALE) 8.dp else 0.dp
            Box(Modifier.padding(start = 8.dp, end = numberEnd).widthIn(min = 32.dp), contentAlignment = Alignment.Center) {
                HandNumber(hand.handId)
            }
            Column(Modifier.weight(1f)) {
                if (hand.isDone) HandRow(view, hand)
                penalties.forEachIndexed { index, values ->
                    if (hand.isDone || index > 0) MtsDivider(Modifier.padding(start = 8.dp, end = 12.dp))
                    PenaltyRow(view, table.seatIds(), values)
                }
            }
        }
    }
}

/**
 * One penalty. A red "Penalty" chip is at the top and each player with points is on a line under it. The values are
 * at the end, in the same column and size as the score of a hand.
 */
@Composable
private fun PenaltyRow(view: PlayerTournamentView, seatSlots: List<Int?>, values: List<Int>) {
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, top = MtsTheme.spacing.md, end = 12.dp, bottom = MtsTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            // The penalized players come first with a red chip. The players who receive points come under them,
            // smaller, slightly indented and with a green chip.
            val lines = values.withIndex().filter { it.value != 0 }.sortedBy { it.value > 0 }
            lines.forEach { (seat, value) ->
                val receives = value > 0
                val accent = if (receives) MtsTheme.colors.gain else MaterialTheme.colorScheme.error
                Row(
                    Modifier.padding(start = if (receives) 16.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                ) {
                    MtsTintedChip(Icons.Default.Warning, stringResource(Res.string.hand_penalty), accent, small = receives)
                    NameText(
                        view.nameOf(seatSlots.getOrNull(seat)),
                        Modifier.weight(1f),
                        style = if (receives) MaterialTheme.typography.titleSmall.inTextFont() else MaterialTheme.typography.titleMedium.inTextFont(),
                    )
                    // In the column of the scores of the hands, so both line up.
                    Box(Modifier.widthIn(min = ScoreColumnWidth), contentAlignment = Alignment.Center) {
                        ScoreValue(if (receives) "+$value" else "$value", color = accent, small = receives)
                    }
                }
            }
        }
    }
}

/**
 * The result of a hand. The winner is on the first line. The way of winning, the player who discarded and the
 * chicken are on the second line. The score is at the end of the row.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HandRow(view: PlayerTournamentView, hand: TableHand) {
    val winnerSlot = hand.playerWinnerId.toIntOrNull()
    val loserSlot = hand.playerLooserId.toIntOrNull()
    val kind = hand.kind()
    Row(
        Modifier.fillMaxWidth().padding(start = 8.dp, top = MtsTheme.spacing.md, end = 12.dp, bottom = MtsTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            if (kind != HandKind.DRAW) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                    NameText(
                        view.nameOf(winnerSlot),
                        Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium.inTextFont(),
                        color = MtsTheme.colors.gain,
                    )
                    // The number of the player goes after the name, small (Ernesto, 8-dic-2026; it was before it).
                    SmallPlayerNumber(winnerSlot, MtsTheme.colors.gain)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // A discard shows only its icon before the player who discarded, with no pill (Ernesto, 2026-11-25).
                if (kind != HandKind.DISCARD) WinTypePill(selfDraw = kind == HandKind.SELF_PICK)
                if (kind == HandKind.DISCARD) {
                    // The name and its number go to the next line when they do not fit after "Paid" (big letters), so it is never
                    // cut in the middle of a word.
                    FlowRow(
                        Modifier.weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // The word "Paid" says what the red name is, where an arrow said nothing to a new player (UX
                            // review for older players, 5-dic-2026). The hand that pays before it marks the discard at a
                            // glance, as the explosion marks a self-draw (Ernesto, 8-dic-2026).
                            // In its own colors, as the self-draw, not red (Ernesto, 9-dic-2026).
                            Icon(
                                PalmUpHandColor,
                                contentDescription = stringResource(Res.string.hand_discard),
                                modifier = Modifier.size(18.dp.withTextScale()),
                                tint = Color.Unspecified,
                            )
                            Text(
                                stringResource(Res.string.hand_paid_by),
                                style = MaterialTheme.typography.bodyMedium.inTextFont(),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // A little smaller than the winner above (Ernesto, 2026-11-25).
                            NameText(
                                view.nameOf(loserSlot),
                                Modifier.weight(1f, fill = false),
                                style = MaterialTheme.typography.bodyMedium.inTextFont(),
                                color = MaterialTheme.colorScheme.error,
                            )
                            // After the name, as the number of the winner (Ernesto, 8-dic-2026).
                            SmallPlayerNumber(loserSlot, MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
        // The chicken marks the winning hand, so it goes on the left of its score. The best hands of the tournament
        // belong to the ranking, not to the hands of a table (Ernesto, 2026-11-25).
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // It says what it is on a touch, a long touch or a hover (Ernesto, 2026-11-25).
            if (hand.isChickenHand) ChickenHandMark()
            // The scores of all the hands form a column, each one centered in it (Ernesto, 2026-11-25).
            Box(Modifier.widthIn(min = ScoreColumnWidth), contentAlignment = Alignment.Center) {
                // A draw has no points: a dash in their place (Ernesto, 2026-11-25).
                if (kind != HandKind.DRAW) {
                    ScoreValue(hand.handScore, MaterialTheme.colorScheme.onSurface, withPoints = true)
                } else {
                    ScoreValue("-", MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The width of the column of the scores in the list of hands: a score of three digits in its pill. */
private val ScoreColumnWidth = 80.dp

/** The number of a hand, with the normal font and no "#" (Ernesto, 2026-12-09). */
@Composable
private fun HandNumber(handId: Int) {
    Text(
        "$handId",
        style = MaterialTheme.typography.bodyLarge.emphasized(),
    )
}

/** The number of a player as "(NN)", without "#", small and in the color of the name before it (Ernesto, 8-dic-2026). */
@Composable
private fun SmallPlayerNumber(slot: Int?, color: Color) {
    if (slot == null) return
    Text("(${playerNumber(slot).removePrefix("#")})", style = MaterialTheme.typography.labelMedium.inTextFont(), color = color.copy(alpha = 0.8f))
}

/** A score without outline. The score of a hand and the value of a penalty use it, so they line up. */
@Composable
private fun ScoreValue(text: String, color: Color, small: Boolean = false, withPoints: Boolean = false) {
    // No outline, and the score of a hand says "pts" below, as in the review of a hand (Ernesto, 2026-11-25).
    Column(
        Modifier.padding(vertical = if (small) 2.dp else MtsTheme.spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FitNumber(
            text,
            style = ((if (small) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).inTextFont().tight()).emphasized().holdingTitle(),
            color = color,
        )
        if (withPoints) {
            Text(
                stringResource(Res.string.entry_points_abbr),
                // 12 sp at least, readable without glasses (UX review for older players, 5-dic-2026).
                style = MaterialTheme.typography.labelMedium.inTextFont().tight(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A style whose line is as tall as its letters, without the room above and below. */
private fun TextStyle.tight(): TextStyle = copy(
    lineHeight = fontSize,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

/**
 * The way the hand ended when nobody discarded: a self-draw or a draw. Its icon and its name in its color, with no
 * background (Ernesto, 2026-11-25): green for a self-draw and grey for a draw. Only this has color, so the type reads at
 * once without coloring the whole item. A discard shows the player who discarded instead.
 */
@Composable
private fun WinTypePill(selfDraw: Boolean) {
    val accent = if (selfDraw) MtsTheme.colors.selfPick else MtsTheme.colors.draw
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // A self-draw shows the explosion, the same as in the dialogs of a hand (Ernesto, 2026-11-25).
        if (selfDraw) SelfDrawIcon(18.dp) else Icon(HandKind.DRAW.icon(), contentDescription = null, Modifier.size(18.dp.withTextScale()), tint = accent)
        Text(
            // Only "Self-draw": everyone knows the others pay (Ernesto, 2026-12-12).
            stringResource(if (selfDraw) Res.string.hand_self_pick else Res.string.hand_draw),
            // The text font, as the player who discarded: the decorative font looked too heavy here (Ernesto, 2026-11-25).
            // Not bold, as "Paid" (Ernesto, 9-dic-2026).
            style = MaterialTheme.typography.bodyMedium.inTextFont(),
            color = accent,
        )
    }
}

/**
 * The icon of a discard (the hand that pays, palm up, the same as the Biggest payout: Ernesto, 9-dic-2026) or a draw.
 * A self-draw uses [SelfDrawIcon].
 */
private fun HandKind.icon(): ImageVector = when (this) {
    HandKind.SELF_PICK, HandKind.DISCARD -> PalmUpHand
    HandKind.DRAW -> Icons.Default.HorizontalRule
}

/** Shows a polling message once. The dialog returns only after the message went away and came back. */
@Composable
internal fun MessageDialog(message: UiText?) {
    var seen by remember(message != null) { mutableStateOf(false) }
    if (message != null && !seen) AppErrorDialog(message, onDismiss = { seen = true })
}

/** The time left of the round, every second, from the clock that the Timer started. Nothing before the Play. */
@Composable
private fun RoundClockLine(tournament: Tournament, roundId: Int) {
    // Before the gong the place of the time left shows when the round starts.
    val clock = tournament.clockOf(roundId) ?: return RoundStartLine(tournament, roundId)
    val nowMs by produceState(ServerTime.nowMs(), clock) {
        while (true) {
            value = ServerTime.nowMs()
            delay(1_000)
        }
    }
    val remaining = clock.remainingMs(tournament.matchDurationMinutes, nowMs)
    val text = when {
        remaining <= 0 -> stringResource(Res.string.round_clock_over)
        clock.isPaused -> stringResource(Res.string.round_clock_paused, formatClock(remaining))
        // Only the time: its place at the top of the table says what it is.
        else -> formatClock(remaining)
    }
    // A screen reader still says what the time is.
    val description = if (remaining > 0 && !clock.isPaused) stringResource(Res.string.round_clock_remaining, formatClock(remaining)) else text
    // And it announces the time left by itself only every 15 minutes, at 5 minutes and at the end: every second would
    // tire the players.
    val milestone = roundClockMilestone(remaining, clock.isPaused)
    val announcement = when {
        milestone == null -> ""
        milestone <= 0 -> stringResource(Res.string.round_clock_over)
        else -> stringResource(Res.string.round_clock_remaining, formatClock(milestone * 60_000L))
    }
    val red = remaining <= 15 * 60_000L
    val color = if (red) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    // An hourglass before the time, in the same color. The announcer is a dot over it that takes no room.
    Box {
        Box(
            Modifier.size(1.dp).semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = announcement
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Icon(Icons.Default.HourglassTop, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = color)
            Text(
                text,
                Modifier.testTag("round-clock").semantics { contentDescription = description },
                style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle(),
                color = color,
            )
        }
    }
}

/**
 * The minutes that the screen reader announces for [remainingMs]: the quarter hour that has just started (45, 30, 15),
 * 5 in the last five minutes, 0 when the time is over, and null while the clock is paused.
 */
internal fun roundClockMilestone(remainingMs: Long, paused: Boolean): Int? {
    if (paused) return null
    if (remainingMs <= 0) return 0
    val minutes = ((remainingMs + 59_999) / 60_000).toInt()
    return if (minutes <= 5) 5 else (minutes + 14) / 15 * 15
}

/**
 * The planned start of a round that has not started: a clock icon and the time, with the date before it when the round
 * is not today. Nothing when the round has no planned time.
 */
@Composable
private fun RoundStartLine(tournament: Tournament, roundId: Int) {
    val schedule = tournament.roundSchedules.firstOrNull { it.roundId == roundId } ?: return
    val time = schedule.startTime?.ifBlank { null } ?: return
    val date = schedule.date?.ifBlank { null }
    val today = tournament.currentVenueDateTime().date.toString()
    // A sentence, not a bare clock: alone above the seats a time did not say what it was (Ernesto, 2026-11-26).
    val text = when (val day = date?.takeIf { it != today }) {
        null -> stringResource(Res.string.round_will_start_at, formatLocalizedTime(time))
        else -> stringResource(Res.string.round_will_start_on_at, formatLocalizedDate(day, withYear = false), formatLocalizedTime(time))
    }
    // An informative card in blue, like the yellow notice of the hand buttons but calmer (Ernesto, 2026-11-26).
    val accent = MtsTheme.colors.info
    MtsCard(
        Modifier.fillMaxWidth().testTag("round-start"),
        style = MtsCardStyle.Flat,
        containerColor = accent.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surface),
        border = MtsCardDefaults.accentBorder(accent),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.lg, vertical = MtsTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = accent)
            Text(text, style = MaterialTheme.typography.titleMedium.inTextFont().emphasized(), textAlign = TextAlign.Center)
        }
    }
}

/** Milliseconds as "h:mm:ss", rounded up, so the line shows 0:00:00 only at the end. */
internal fun formatClock(ms: Long): String {
    val seconds = (ms.coerceAtLeast(0) + 999) / 1000
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return "$hours:${minutes.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
