package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FitNumber
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.HintTooltip
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableWordsWidth
import com.etologic.mahjongtournamentsuite.presentation.components.signedText
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.edit_seats
import mahjongtournamentsuite.adminapp.generated.resources.manual_scores
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.players_results
import mahjongtournamentsuite.adminapp.generated.resources.score_has_penalty
import mahjongtournamentsuite.adminapp.generated.resources.score_matches_penalties
import mahjongtournamentsuite.adminapp.generated.resources.score_matches_penalty
import mahjongtournamentsuite.adminapp.generated.resources.score_sum_manual
import mahjongtournamentsuite.adminapp.generated.resources.score_sum_zero
import mahjongtournamentsuite.adminapp.generated.resources.seat_positions_first
import mahjongtournamentsuite.adminapp.generated.resources.substitute
import mahjongtournamentsuite.adminapp.generated.resources.table_done
import mahjongtournamentsuite.adminapp.generated.resources.table_points
import mahjongtournamentsuite.adminapp.generated.resources.total_scores
import mahjongtournamentsuite.adminapp.generated.resources.when_on_enter_each_player_s
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TableResultsCard(
    editor: TableManagerEditorState,
    enabled: Boolean,
    dependentEnabled: Boolean,
    playerNamesById: Map<Int, String>,
    scoreFocusRequester: FocusRequester?,
    otherTablesBestHandScores: List<Int>,
    /** The title of the card. By default "Players & results". */
    title: String? = null,
    /** Content above the title, inside the card. */
    header: @Composable (ColumnScope.() -> Unit)? = null,
    /** On a phone, at the far end of the line of the title: the button to empty the table. */
    titleEnd: @Composable (() -> Unit)? = null,
) {
    var editingSeats by remember(editor.roundId, editor.tableId) { mutableStateOf(false) }
    val showSeatSelectors = !editor.hasCompleteSeatPositions || editingSeats
    val seatIds = listOf(editor.playerEastId, editor.playerSouthId, editor.playerWestId, editor.playerNorthId)
    val seatChanged = listOf(
        editor.hasEastSeatChanged,
        editor.hasSouthSeatChanged,
        editor.hasWestSeatChanged,
        editor.hasNorthSeatChanged,
    )
    val scores = listOf(editor.displayEastScore, editor.displaySouthScore, editor.displayWestScore, editor.displayNorthScore)
    val scoreChanged = listOf(
        editor.hasEastScoreChanged,
        editor.hasSouthScoreChanged,
        editor.hasWestScoreChanged,
        editor.hasNorthScoreChanged,
    )
    val points = listOf(editor.displayEastPoints, editor.displaySouthPoints, editor.displayWestPoints, editor.displayNorthPoints)
    val marks = seatMarksByPlayerId(editor.playerEastId, editor.playerSouthId, editor.playerWestId, editor.playerNorthId)
    val checks = scoreChecks(editor, seatIds, playerNamesById)
    // Names, total scores and table points share this style. The Gang of Three font is only for titles and selectors.
    val bigNumberStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center).emphasized()

    // On a phone the summary (chicken hands, best hands) goes under the table, not above it.
    val compactCard = LocalCompactLayout.current
    SectionCard(
        modifier = Modifier.testTag("table-results"),
        title = title ?: stringResource(Res.string.players_results),
        header = header,
        titleEnd = titleEnd,
        titleStyle = MaterialTheme.typography.headlineSmall.emphasized().holdingTitle(),
        subtitle = if (!editor.hasCompleteSeatPositions) stringResource(Res.string.seat_positions_first) else null,
        verticalSpacing = MtsTheme.spacing.md,
        centerTitle = true,
        titleActionAtStart = true,
        // Without the summary there is no title action. On a phone the switch row still fills the width.
        titleAction = if (!compactCard && (editor.hasCompleteSeatPositions || hasHandSummary(editor, otherTablesBestHandScores))) {
            { HandSummaryTitleAction(editor, otherTablesBestHandScores) }
        } else {
            null
        },
        actions = {
            // On a phone the row has the full width: Edit seats on the left and the switch on the right. The switch keeps
            // the width of its name, and a long button text goes to two lines in the room left (Ernesto, 29-nov): the
            // Russian "Ручной счёт" was cut every two letters.
            val compactActions = LocalCompactLayout.current
            val manualScores: @Composable () -> Unit = {
                LabeledSwitch(
                    label = stringResource(Res.string.manual_scores),
                    description = stringResource(Res.string.when_on_enter_each_player_s),
                    checked = editor.useTotalsOnly,
                    enabled = dependentEnabled,
                    onCheckedChange = { manual ->
                        if (manual) editor.enableManualTotals() else editor.disableManualTotals()
                    },
                )
            }
            val editSeats: @Composable (Modifier) -> Unit = { modifier ->
                FocusedOutlinedButton(onClick = { editingSeats = !editingSeats }, modifier = modifier, enabled = enabled) {
                    ButtonText(
                        stringResource(if (editingSeats) Res.string.table_done else Res.string.edit_seats),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            if (compactActions && editor.hasCompleteSeatPositions) {
                // On a phone the switch and its description take the whole width: the button goes on its own line
                // above it, at full width. In one row it was squeezed to an empty sliver (UX review, 5-dic-2026).
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md),
                ) {
                    editSeats(Modifier.fillMaxWidth())
                    manualScores()
                }
            } else {
                Row(
                    modifier = if (compactActions) Modifier.fillMaxWidth() else Modifier,
                    horizontalArrangement = if (compactActions) {
                        Arrangement.spacedBy(MtsTheme.spacing.lg, Alignment.End)
                    } else {
                        Arrangement.spacedBy(MtsTheme.spacing.lg)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (editor.hasCompleteSeatPositions) editSeats(Modifier)
                    manualScores()
                }
            }
        },
    ) {
        val compact = LocalCompactLayout.current
        val seatScoreFocus = remember(scoreFocusRequester) {
            List(4) { seat -> if (seat == 0 && scoreFocusRequester != null) scoreFocusRequester else FocusRequester() }
        }
        fun moveScoreFocus(seat: Int): Boolean {
            val target = seatScoreFocus.getOrNull(seat) ?: return false
            return runCatching {
                target.requestFocus()
                true
            }.getOrDefault(false)
        }
        val playerCell: @Composable (Int) -> Unit = { seat ->
            val id = seatIds[seat]
            if (showSeatSelectors) {
                PlayerDropdown(
                    modifier = Modifier.fillMaxWidth(),
                    label = null,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center),
                    playerIds = editor.playerIds,
                    value = id,
                    enabled = enabled,
                    isChanged = seatChanged[seat],
                    onChange = { editor.setSeatAssignment(seat, it) },
                    playerNamesById = playerNamesById,
                    showPlayerId = true,
                    optionSuffixById = marks,
                )
            } else {
                // The number goes on the left of the name, as in the player app, so the name does not need a line
                // more for it (Ernesto, 2026-12-14). On a phone the name can take two lines.
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (compact) MtsTheme.spacing.xs else MtsTheme.spacing.sm, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#${id.trim()}",
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (compact) {
                        NameText(
                            name = playerNameOrNull(id, playerNamesById)?.asString() ?: "-",
                            style = bigNumberStyle,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    } else {
                        Text(
                            text = playerNameOrNull(id, playerNamesById)?.asString() ?: "-",
                            style = bigNumberStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
        val scoreCell: @Composable (Int) -> Unit = { seat ->
            val value = scores[seat]
            // A phone has a narrow cell: the check slot is smaller and only on the right.
            val checkSlot = if (compact) CompactScoreCheckSlotWidth else ScoreCheckSlotWidth
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The first slot balances the check slot, so the score stays centered in the cell.
                if (!compact) Spacer(Modifier.width(checkSlot))
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (editor.useTotalsOnly) {
                        CompactOutlinedTextField(
                            value = value,
                            onValueChange = { editor.updateManualScore(seat, it) },
                            enabled = dependentEnabled,
                            isChanged = scoreChanged[seat],
                            textStyle = bigNumberStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(seatScoreFocus[seat])
                                // The game days type the totals of a table that played on paper (docs/scenarios.md).
                                .testTag("table-total-$seat"),
                            onNavigateLeft = { moveScoreFocus(seat - 1) },
                            onNavigateRight = { moveScoreFocus(seat + 1) },
                        )
                    } else {
                        FitNumber(text = value.ifBlank { "-" }, style = bigNumberStyle)
                    }
                }
                Box(Modifier.width(checkSlot), contentAlignment = Alignment.Center) {
                    ScoreCheckMark(checks[seat])
                }
            }
        }
        val substituteLabel = stringResource(Res.string.substitute)
        val pointsCell: @Composable (Int) -> Unit = { seat ->
            // A substitute who left during the session gets 0 table points by the EMA rules.
            val isSubstituteSeat = editor.forcedZeroPlayerId.isNotBlank() &&
                seatIds[seat].trim() == editor.forcedZeroPlayerId.trim()
            Text(
                text = points[seat].ifBlank { "-" } + if (isSubstituteSeat) " ($substituteLabel)" else "",
                style = bigNumberStyle,
                maxLines = if (compact) 2 else 1,
            )
        }
        if (compact) {
            // On a phone the seats are the rows, so the four players fit in the width. The score and points columns are
            // as wide as the longest word of their title, so "Tischpunkte" or "Puntuación" never break in the middle
            // (UX review 13-dic-2026); the names take the rest, in two lines.
            val totalScoresTitle = stringResource(Res.string.total_scores)
            val tablePointsTitle = stringResource(Res.string.table_points)
            val headerStyle = MaterialTheme.typography.titleMedium.emphasized()
            val scoreWidth = maxOf(CompactScoreColumnWidth, dataTableWordsWidth(totalScoresTitle, style = headerStyle) + GridCellPadding)
            val pointsWidth = maxOf(CompactPointsColumnWidth, dataTableWordsWidth(tablePointsTitle, style = headerStyle) + GridCellPadding)
            val stackedTable: @Composable () -> Unit = {
                // With big letters four columns cut the names and the numbers ("-2" for -266, UX review 12-dic-2026).
                // The titles of the two numbers go once on top, as in a table (Ernesto, 14-dic-2026: never a label
                // repeated on every player), and each seat is a block: the wind and the player across the whole width,
                // its two numbers under the two titles.
                GridTable {
                    GridRow(height = GridHeaderHeight, topDivider = false) {
                        GridHeaderCell(text = totalScoresTitle, modifier = Modifier.weight(1f))
                        GridHeaderCell(text = tablePointsTitle, modifier = Modifier.weight(1f), last = true)
                    }
                    (0..3).forEach { seat ->
                        GridRow(height = GridHeaderHeight) {
                            GridCell(modifier = Modifier.weight(1f), last = true) {
                                Row(
                                    modifier = Modifier.padding(top = MtsTheme.spacing.sm),
                                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // The wind without its word (UI rules), as big as the letters.
                                    SeatWindIcon(seat, Modifier.size(22.dp.withTextScale()))
                                    Box(Modifier.weight(1f, fill = false)) { playerCell(seat) }
                                }
                            }
                        }
                        GridRow(height = GridHeaderHeight, topDivider = false) {
                            GridCell(modifier = Modifier.weight(1f)) { scoreCell(seat) }
                            GridCell(modifier = Modifier.weight(1f), last = true) { pointsCell(seat) }
                        }
                    }
                }
            }
            val columnsTable: @Composable () -> Unit = {
                GridTable {
                    GridRow(height = GridHeaderHeight, topDivider = false) {
                        GridHeaderCell(text = "", modifier = Modifier.width(CompactSeatColumnWidth))
                        GridHeaderCell(text = stringResource(Res.string.player), modifier = Modifier.weight(1f))
                        GridHeaderCell(text = totalScoresTitle, modifier = Modifier.width(scoreWidth))
                        GridHeaderCell(text = tablePointsTitle, modifier = Modifier.width(pointsWidth), last = true)
                    }
                    seatLabels().forEachIndexed { seat, label ->
                        GridRow(height = CompactSeatRowHeight) {
                            GridCell(modifier = Modifier.width(CompactSeatColumnWidth), background = MaterialTheme.colorScheme.surfaceContainerHighest) {
                                SeatWindLabel(seat, label)
                            }
                            GridCell(modifier = Modifier.weight(1f)) { playerCell(seat) }
                            GridCell(modifier = Modifier.width(scoreWidth)) { scoreCell(seat) }
                            GridCell(modifier = Modifier.width(pointsWidth), last = true) { pointsCell(seat) }
                        }
                    }
                }
            }
            // With big letters, or when the titles of the numbers leave the names too little room ("JONAS" broke in
            // German, 13-dic-2026), each seat is a row with the player on top and its numbers under it.
            val bigLetters = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
            val minNameWidth = CompactMinNameWidth.roomForText()
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (bigLetters || maxWidth - CompactSeatColumnWidth - scoreWidth - pointsWidth < minNameWidth) stackedTable() else columnsTable()
            }
        } else {
            GridTable {
                GridRow(height = GridHeaderHeight, topDivider = false) {
                    GridHeaderCell(text = "", modifier = Modifier.width(GridLabelColumnWidth))
                    seatLabels().forEachIndexed { seat, label ->
                        GridHeaderCell(text = label, modifier = Modifier.weight(1f), icon = SeatWindIcons[seat], last = seat == 3)
                    }
                }
                GridRow(height = GridPlayerRowHeight) {
                    GridLabelCell(stringResource(Res.string.player))
                    (0..3).forEach { seat ->
                        GridCell(modifier = Modifier.weight(1f), last = seat == 3) { playerCell(seat) }
                    }
                }
                GridRow(height = GridPlayerRowHeight) {
                    GridLabelCell(stringResource(Res.string.total_scores))
                    (0..3).forEach { seat ->
                        GridCell(modifier = Modifier.weight(1f), last = seat == 3) { scoreCell(seat) }
                    }
                }
                GridRow(height = GridPlayerRowHeight) {
                    GridLabelCell(stringResource(Res.string.table_points))
                    (0..3).forEach { seat ->
                        GridCell(modifier = Modifier.weight(1f), last = seat == 3) { pointsCell(seat) }
                    }
                }
            }
        }
        if (compact && hasHandSummary(editor, otherTablesBestHandScores)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                HandSummaryTitleAction(editor, otherTablesBestHandScores)
            }
        }
    }
}

/** The wind of a seat, its icon over its name. The compact tables use it as the label of a seat row. */
@Composable
internal fun SeatWindLabel(seat: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painter = painterResource(SeatWindIcons[seat]),
            contentDescription = null,
            modifier = Modifier.size(22.dp.withTextScale()),
            colorFilter = ColorFilter.tint(LocalContentColor.current),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val CompactSeatColumnWidth = 56.dp

// The share of a 412 dp phone that the score and the points had (weights 1.1 and 0.9 next to the name's 1.7).
private val CompactScoreColumnWidth = 96.dp
private val CompactPointsColumnWidth = 80.dp

// The narrowest name column of the compact table: a short name in capitals on one line.
private val CompactMinNameWidth = 128.dp

// The horizontal padding of a grid cell, both sides, and its border.
private val GridCellPadding = 18.dp
private val CompactSeatRowHeight = 72.dp
private val CompactScoreCheckSlotWidth = 26.dp

private val ScoreCheckSlotWidth = 44.dp

/** What the check next to one total score shows. */
private sealed interface ScoreCheck {
    /** The scores add up as expected. */
    data class Valid(val hint: UiText) : ScoreCheck

    /** The seat has a penalty and the sum of the scores matches the penalties. */
    data class Penalty(val amount: Long, val hint: UiText) : ScoreCheck

    /** Manual scores that do not add up to zero. They are accepted: manual totals already include the penalties. */
    data class Mismatch(val hint: UiText) : ScoreCheck

    data object None : ScoreCheck
}

/** The check of each seat. Nothing shows before the four scores are known. */
private fun scoreChecks(
    editor: TableManagerEditorState,
    seatIds: List<String>,
    playerNamesById: Map<Int, String>,
): List<ScoreCheck> {
    val none = List(4) { ScoreCheck.None }
    val sum = editor.scoreSum ?: return none
    if (editor.useTotalsOnly) {
        // Manual totals already include the penalties, so any sum is accepted.
        return if (sum == 0L) {
            List(4) { ScoreCheck.Valid(UiText.of(Res.string.score_sum_zero)) }
        } else {
            List(4) {
                ScoreCheck.Mismatch(UiText.of(Res.string.score_sum_manual, signedText(sum)))
            }
        }
    }
    // A calculated sum always matches the penalties: every hand adds up to zero before its penalties.
    val penalties = editor.seatPenaltyTotals
    val expected = penalties.sum()
    if (expected == 0L) return List(4) { ScoreCheck.Valid(UiText.of(Res.string.score_sum_zero)) }
    fun nameOf(seat: Int): UiText = playerNameOrNull(seatIds[seat], playerNamesById) ?: SeatLabelTexts[seat]
    val penalized = (0..3).filter { penalties[it] != 0L }
    val who = UiText.Joined(penalized.map { UiText.of(Res.string.score_has_penalty, nameOf(it), signedText(penalties[it])) }, separator = ", ")
    return List(4) { seat ->
        if (penalties[seat] != 0L) {
            ScoreCheck.Penalty(
                penalties[seat],
                UiText.of(Res.string.score_matches_penalty, signedText(sum), nameOf(seat), signedText(penalties[seat])),
            )
        } else {
            ScoreCheck.Valid(UiText.of(Res.string.score_matches_penalties, signedText(sum), who))
        }
    }
}

/** A green tick, an orange penalty amount or a warning, each with a tooltip. */
@Composable
private fun ScoreCheckMark(check: ScoreCheck) {
    when (check) {
        ScoreCheck.None -> Unit
        is ScoreCheck.Valid -> HintTooltip(check.hint.asString()) {
            Icon(
                Icons.Default.Check,
                contentDescription = check.hint.asString(),
                tint = MtsTheme.colors.scoreOk,
                modifier = Modifier.size(22.dp.withTextScale()),
            )
        }
        is ScoreCheck.Penalty -> HintTooltip(check.hint.asString()) {
            Text(
                signedText(check.amount),
                style = MaterialTheme.typography.bodyMedium.emphasized(),
                color = MtsTheme.colors.scoreWarning,
                maxLines = 1,
            )
        }
        is ScoreCheck.Mismatch -> HintTooltip(check.hint.asString()) {
            Icon(
                Icons.Default.Warning,
                contentDescription = check.hint.asString(),
                tint = MtsTheme.colors.scoreWarning,
                modifier = Modifier.size(22.dp.withTextScale()),
            )
        }
    }
}
