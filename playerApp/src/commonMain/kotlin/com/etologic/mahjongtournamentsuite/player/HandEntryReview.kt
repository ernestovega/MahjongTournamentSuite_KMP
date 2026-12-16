package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.HandPreview
import com.etologic.mahjongtournamentsuite.domain.model.PenaltyEntry
import com.etologic.mahjongtournamentsuite.domain.model.seatPoints
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ChickenIcon
import com.etologic.mahjongtournamentsuite.presentation.components.FitNumber
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.SeatWind
import com.etologic.mahjongtournamentsuite.presentation.components.SelfDrawIcon
import com.etologic.mahjongtournamentsuite.presentation.components.WindIcon
import com.etologic.mahjongtournamentsuite.presentation.components.dataTableHeaderStyle
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.playerNumber
import com.etologic.mahjongtournamentsuite.presentation.components.signedColor
import com.etologic.mahjongtournamentsuite.presentation.components.signedText
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.changed_already
import mahjongtournamentsuite.playerapp.generated.resources.changed_call_staff
import mahjongtournamentsuite.playerapp.generated.resources.changed_close
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_chicken
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_from
import mahjongtournamentsuite.playerapp.generated.resources.changed_entered_self
import mahjongtournamentsuite.playerapp.generated.resources.changed_last_hand_from
import mahjongtournamentsuite.playerapp.generated.resources.changed_last_hand_self
import mahjongtournamentsuite.playerapp.generated.resources.changed_not_saved
import mahjongtournamentsuite.playerapp.generated.resources.changed_saved_hands
import mahjongtournamentsuite.playerapp.generated.resources.changed_table_now
import mahjongtournamentsuite.playerapp.generated.resources.changed_title
import mahjongtournamentsuite.playerapp.generated.resources.changed_your_hand
import mahjongtournamentsuite.playerapp.generated.resources.chicken_hand
import mahjongtournamentsuite.playerapp.generated.resources.details_col_hand
import mahjongtournamentsuite.playerapp.generated.resources.entry_penalized_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_points
import mahjongtournamentsuite.playerapp.generated.resources.entry_points_abbr
import mahjongtournamentsuite.playerapp.generated.resources.entry_review_pays
import mahjongtournamentsuite.playerapp.generated.resources.entry_review_wins
import mahjongtournamentsuite.playerapp.generated.resources.entry_self_draw
import mahjongtournamentsuite.playerapp.generated.resources.entry_share_short
import mahjongtournamentsuite.playerapp.generated.resources.entry_total
import mahjongtournamentsuite.playerapp.generated.resources.hand_draw
import mahjongtournamentsuite.playerapp.generated.resources.hand_penalty
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button

/**
 * Who wins and who pays, side by side: a green box "Wins" on the left and a red box "Pays" on the right (or a
 * self-draw, with its mushroom cloud). With [score], the score goes in a circle between them, as in the review of a
 * hand; the steps of a win show the boxes without it (Ernesto, 2026-11-25). No step shows a box with nothing chosen.
 */
@Composable
internal fun WinnerPayerBoxes(view: PlayerTournamentView, winner: Int?, loser: Int?, selfDraw: Boolean, score: Int?, chicken: Boolean = false) {
    val winnerSlot = winner ?: return
    val hasSecond = selfDraw || loser != null
    // The boxes keep room for the circle in their inner side.
    val circleRoom = if (score != null) CircleRoom else 0.dp
    // With a big text and no circle between them, the boxes go one under the other, so each name has the whole width.
    if (score == null && LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MtsTheme.colors.gain, word = stringResource(Res.string.entry_review_wins)) {
                SmallFlagAndNumber(view.players[winnerSlot]?.country, winnerSlot)
                ReviewSideName(view.nameOf(winnerSlot))
            }
            if (selfDraw) {
                ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_self_draw), icon = { SelfDrawIcon(28.dp) }) {}
            } else if (loser != null) {
                ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_review_pays)) {
                    SmallFlagAndNumber(view.players[loser]?.country, loser)
                    ReviewSideName(view.nameOf(loser))
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Row(Modifier.fillMaxWidth().fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            ReviewSideBox(
                Modifier.weight(1f).fillMaxHeight(),
                color = MtsTheme.colors.gain,
                word = stringResource(Res.string.entry_review_wins),
                endRoom = if (hasSecond) circleRoom else 0.dp,
            ) {
                SmallFlagAndNumber(view.players[winnerSlot]?.country, winnerSlot)
                ReviewSideName(view.nameOf(winnerSlot), small = score != null)
            }
            if (selfDraw) {
                ReviewSideBox(
                    Modifier.weight(1f).fillMaxHeight(),
                    // Red as the box of who pays: the other three pay (Ernesto, 2026-11-25).
                    color = MaterialTheme.colorScheme.error,
                    word = stringResource(Res.string.entry_self_draw),
                    startRoom = circleRoom,
                    icon = { SelfDrawIcon(28.dp) },
                ) {}
            } else if (loser != null) {
                ReviewSideBox(
                    Modifier.weight(1f).fillMaxHeight(),
                    color = MaterialTheme.colorScheme.error,
                    word = stringResource(Res.string.entry_review_pays),
                    startRoom = circleRoom,
                ) {
                    SmallFlagAndNumber(view.players[loser]?.country, loser)
                    ReviewSideName(view.nameOf(loser), small = score != null)
                }
            }
        }
        if (score != null && hasSecond) {
            ScoreCircle("$score", Modifier.align(Alignment.Center))
            // A chicken hand adds a small circle with the chicken under the score (Ernesto, 2026-11-25).
            if (chicken) ChickenCircle(Modifier.align(Alignment.Center).offset(y = CircleSize / 2 + ChickenCircleSize / 2 - 6.dp))
        }
    }
}

/** A box of [WinnerPayerBoxes]: the word on top in the color of the side, then [content], centered. */
@Composable
internal fun ReviewSideBox(
    modifier: Modifier,
    color: Color,
    word: String,
    startRoom: Dp = 0.dp,
    endRoom: Dp = 0.dp,
    icon: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    MtsCard(modifier, style = MtsCardStyle.Flat, containerColor = color.copy(alpha = 0.12f), border = MtsCardDefaults.accentBorder(color.copy(alpha = 0.5f))) {
        // The same room on both sides, so the text is centered in its box; the circle of the points simply goes on
        // top (Ernesto, 2026-11-25).
        val side = 8.dp + maxOf(startRoom, endRoom) * 0.75f
        // The word at the top of every box, so the words of the two boxes line up; below it, the icon and the
        // content in the middle of the room that is left (Ernesto, 2026-11-25).
        Column(
            Modifier.fillMaxSize().padding(start = side, top = 12.dp, end = side, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        ) {
            Text(word, style = MaterialTheme.typography.labelLarge, color = color, textAlign = TextAlign.Center)
            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs, Alignment.CenterVertically),
            ) {
                icon?.invoke()
                content()
            }
        }
    }
}

/** The name of a player in a box of [WinnerPayerBoxes]: the common [NameText], two lines and no word cut. */
@Composable
internal fun ReviewSideName(name: String, small: Boolean = false) {
    NameText(
        name,
        style = (if (small) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium).inTextFont(),
        textAlign = TextAlign.Center,
    )
}

/**
 * The score of the hand in the check, on its own card under the boxes: the number big and the word "Points", and the
 * chicken (Ernesto, 2026-12-06: "give it the look of a card too").
 */
@Composable
private fun HandScoreLine(score: Int, chicken: Boolean) {
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Outlined) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.md, vertical = MtsTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
        ) {
            FitNumber("$score", style = MaterialTheme.typography.displaySmall.inTextFont().emphasized().holdingTitle())
            Text(stringResource(Res.string.entry_points), style = MaterialTheme.typography.titleMedium.inTextFont(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (chicken) ChickenIcon(28.dp)
        }
    }
}

/** The flag and the number of a player, small and not bold: they help but are not the message (Ernesto, 2026-11-25). */
@Composable
internal fun SmallFlagAndNumber(country: String?, slot: Int, large: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
        // [large]: as big as on the tags of the players to choose, in the boxes as wide as the dialog (Ernesto, 2026-12-15).
        PlayerFlag(country, width = if (large) 22.dp else 16.dp)
        Text(
            playerNumber(slot),
            style = (if (large) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium).inTextFont(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1,
        )
    }
}

/**
 * Shows the result clearly so that the player can show it to the table before saving.
 * The table points show only when the table ends with this hand.
 */
@Composable
internal fun ReviewHand(
    preview: HandPreview,
    view: PlayerTournamentView,
    isDraw: Boolean,
    selfDraw: Boolean,
    winner: Int?,
    loser: Int?,
    score: Int,
    chicken: Boolean,
    lastHand: Boolean,
) {
    val showPoints = preview.handId >= 16 || lastHand
    if (isDraw) {
        MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Flat, containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Text(
                stringResource(Res.string.hand_draw),
                Modifier.fillMaxWidth().padding(16.dp),
                style = MaterialTheme.typography.headlineSmall.emphasized().holdingTitle(),
                textAlign = TextAlign.Center,
            )
        }
    } else {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            // The score on its own line under the boxes, big: a circle between them covered the names and was cut with a
            // big system text ("24" read "2") (UX review for older players, 5-dic-2026).
            WinnerPayerBoxes(view, winner, loser, selfDraw, score = null)
            HandScoreLine(score, chicken)
        }
    }
    ReviewScoreTable(
        view = view,
        seats = preview.seatSlotIds,
        handNumber = preview.handId,
        changeHeader = stringResource(Res.string.details_col_hand),
        changes = preview.handScores,
        totals = preview.tableScores,
        points = preview.tablePoints.takeIf { showPoints },
    )
}

/**
 * Every player of the table with what changes now ([changes], under [changeHeader]) and the total after it, and the
 * table points when the table ends. The players go from the best total to the worst. Used by the check
 * of a hand and of a penalty (Ernesto, 2026-11-25).
 */
@Composable
private fun ReviewScoreTable(
    view: PlayerTournamentView,
    seats: List<Int?>,
    handNumber: Int,
    changeHeader: String,
    changes: List<Int>,
    totals: List<String>,
    points: List<String>?,
) {
    // The number columns are as wide as their widest text, so the name keeps the rest of the row (Ernesto, 2026-11-25).
    // From the best total to the worst, like a ranking; players with the same total keep the order of their winds
    // (Ernesto, 2026-11-25).
    val order = seats.indices.filter { seats[it] != null }
        .sortedBy { index -> seats[index]?.let { currentWindOf(seats, it, handNumber)?.ordinal } ?: index }
        .sortedByDescending { index -> totals.getOrNull(index)?.toDoubleOrNull() ?: Double.NEGATIVE_INFINITY }
    val headerStyle = dataTableHeaderStyle(MaterialTheme.typography.labelMedium)
    val valueStyle = LocalTextStyle.current.emphasized()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    fun columnWidth(header: String, values: List<String>): Dp = with(density) {
        maxOf(measurer.measure(header, headerStyle).size.width, values.maxOfOrNull { measurer.measure(it, valueStyle).size.width } ?: 0).toDp()
    }
    val totalHeader = stringResource(Res.string.entry_total)
    val pointsHeader = stringResource(Res.string.entry_points)
    val changeWidth = columnWidth(changeHeader, changes.map(::signedText))
    val totalWidth = columnWidth(totalHeader, totals)
    val pointsWidth = columnWidth(pointsHeader, points.orEmpty())
    val columnGap = MtsTheme.spacing.md
    val numbersOnTop = bigLetters()
    Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
            Spacer(Modifier.weight(1f))
            HeaderText(changeHeader, Modifier.width(changeWidth))
            HeaderText(totalHeader, Modifier.width(totalWidth))
            if (points != null) HeaderText(pointsHeader, Modifier.width(pointsWidth))
        }
        order.forEach { index ->
            val slot = seats[index] ?: return@forEach
            val change = changes.getOrNull(index) ?: 0
            val numbers: @Composable () -> Unit = {
                FitNumber(
                    signedText(change),
                    Modifier.width(changeWidth),
                    textAlign = TextAlign.End,
                    emphasized = true,
                    color = signedColor(change),
                )
                FitNumber(totals.getOrNull(index).orEmpty(), Modifier.width(totalWidth), textAlign = TextAlign.End)
                if (points != null) {
                    FitNumber(
                        points.getOrNull(index).orEmpty(),
                        Modifier.width(pointsWidth),
                        textAlign = TextAlign.End,
                        emphasized = true,
                    )
                }
            }
            // Small and above the name, the wind, the flag and the number: they help to find the player but are not
            // the message (Ernesto, 2026-11-25).
            val windAndNumber: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    currentWindOf(seats, slot, handNumber)?.let { WindIcon(it, size = 16.dp) }
                    SmallFlagAndNumber(view.players[slot]?.country, slot)
                }
            }
            // A line between players, so each row reads as one (Ernesto, 2026-12-06).
            if (index != order.first()) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // The wind, the flag and the number above; under them the name, in two lines at most with "…" at the end,
            // and the numbers on its line, centered on it: never on a third line (Ernesto, 2026-12-06).
            Column(Modifier.fillMaxWidth()) {
                if (numbersOnTop) {
                    // With big letters the numbers go up, on the line of the wind and the number, and the name has the
                    // whole width: beside the numbers "MAXIMILIANO" broke in the middle (UX review 13-dic-2026).
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                        windAndNumber()
                        Spacer(Modifier.weight(1f))
                        numbers()
                    }
                    NameText(view.nameOf(slot), Modifier.fillMaxWidth())
                } else {
                    windAndNumber()
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(columnGap)) {
                        NameText(view.nameOf(slot), Modifier.weight(1f))
                        numbers()
                    }
                }
            }
        }
    }
}

/** What the penalties change for each seat (east, south, west, north of hand 1): minus the amount, and a third to the others when shared. */
internal fun penaltyChanges(penalties: List<PenaltyEntry>): List<Int> {
    val changes = MutableList(4) { 0 }
    penalties.forEach { penalty ->
        if (penalty.seatIndex !in 0..3) return@forEach
        changes[penalty.seatIndex] -= penalty.amount
        if (penalty.shared) (0..3).filter { it != penalty.seatIndex }.forEach { changes[it] += penalty.amount / 3 }
    }
    return changes
}

/**
 * The check of a penalty, like the check of a hand: a red box with the penalized player and the points, a green box
 * when the other three share them, and the table of every player with the penalty and the total after it.
 */
@Composable
internal fun ReviewPenalty(penalties: List<PenaltyEntry>, view: PlayerTournamentView, table: PlayerTable, seats: List<Int?>, handNumber: Int) {
    val penalty = penalties.firstOrNull() ?: return
    val slot = seats.getOrNull(penalty.seatIndex) ?: return
    val changes = penaltyChanges(penalties)
    val t = table.table
    val scores = listOf(t.playerEastScore, t.playerSouthScore, t.playerWestScore, t.playerNorthScore).map { it.trim().toIntOrNull() ?: 0 }
    // One box as wide as the dialog: the whole name, and the points under it, whole. A shared penalty says so under the
    // points; the table below shows what each of the others gets (UX review for older players, 5-dic-2026).
    ReviewSideBox(Modifier.fillMaxWidth().height(IntrinsicSize.Min), color = MaterialTheme.colorScheme.error, word = stringResource(Res.string.entry_penalized_short)) {
        SmallFlagAndNumber(view.players[slot]?.country, slot, large = true)
        ReviewSideName(view.nameOf(slot))
        FitNumber(
            "-${penalty.amount} ${stringResource(Res.string.entry_points_abbr)}",
            style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle(),
            color = MaterialTheme.colorScheme.error,
        )
        if (penalty.shared) {
            Text(stringResource(Res.string.entry_share_short), style = MaterialTheme.typography.labelLarge, color = MtsTheme.colors.gain, textAlign = TextAlign.Center)
        }
    }
    ReviewScoreTable(
        view = view,
        seats = seats,
        handNumber = handNumber,
        changeHeader = stringResource(Res.string.hand_penalty),
        changes = changes,
        totals = scores.zip(changes) { score, change -> signedText(score + change) },
        points = null,
    )
}

/** The size of [ScoreCircle], and the room each box leaves for it on its inner side. */
internal val ScoreFieldWidth = 180.dp

private val CircleSize = 60.dp

private val CircleRoom = 22.dp

/** The chicken of a chicken hand in a small circle, under the circle of the points. */
@Composable
private fun ChickenCircle(modifier: Modifier) {
    val label = stringResource(Res.string.chicken_hand)
    Surface(
        modifier.size(ChickenCircleSize).semantics { contentDescription = label },
        shape = CircleShape,
        // A light warm background, so the chicken does not get lost on the grey of the screen (Ernesto, 2026-11-25).
        color = MtsTheme.colors.warning.copy(alpha = 0.16f).compositeOver(MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MtsTheme.colors.warning),
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) { ChickenIcon(20.dp) }
    }
}

private val ChickenCircleSize = 30.dp

/** The points in a circle between the two boxes, with the short word for points below them (Ernesto, 2026-11-25). */
@Composable
private fun ScoreCircle(score: String, modifier: Modifier) {
    Surface(
        modifier.size(CircleSize),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp,
    ) {
        // A little overlap of the two lines: "pts" sits close under the number (Ernesto, 2026-11-25).
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-3).dp, Alignment.CenterVertically)) {
            // The lines are trimmed to their letters, so "pts" sits right under the number (Ernesto, 2026-11-25).
            // The number shrinks to fit the circle whole, also with a big text (UX review for older players, 5-dic-2026).
            FitNumber(
                score,
                Modifier.padding(horizontal = MtsTheme.spacing.xs),
                style = MaterialTheme.typography.headlineSmall.inTextFont().tight().emphasized().holdingTitle(),
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(Res.string.entry_points_abbr),
                style = MaterialTheme.typography.labelMedium.inTextFont().tight(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HeaderText(text: String, modifier: Modifier) {
    Text(
        text,
        modifier,
        style = dataTableHeaderStyle(MaterialTheme.typography.labelMedium),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal data class EnteredHand(val winner: Int?, val loser: Int?, val score: Int, val chicken: Boolean)

/**
 * Tells the player that the table changed on the server. It shows the data of the server and the hand that
 * the player entered, so nothing is lost: the table as it is now in one card, and the hand not saved in another, as
 * the warning of the hands without Done in Admin (Ernesto, 2026-12-02: it was a block of text). The player can close
 * it and go on, or call a staff member.
 */
@Composable
internal fun TableChangedDialog(
    serverMessage: String,
    view: PlayerTournamentView,
    table: PlayerTable,
    enteredHand: EnteredHand?,
    onClose: () -> Unit,
) {
    val t = table.table
    val points = t.seatPoints
    val rows = listOf(
        Triple(SeatWind.EAST, t.playerEastId, t.playerEastScore to points[0]),
        Triple(SeatWind.SOUTH, t.playerSouthId, t.playerSouthScore to points[1]),
        Triple(SeatWind.WEST, t.playerWestId, t.playerWestScore to points[2]),
        Triple(SeatWind.NORTH, t.playerNorthId, t.playerNorthScore to points[3]),
    )
    val lastHand = table.hands.filter { it.isDone }.maxByOrNull { it.handId }
    TrackedDialog("EntryTableChanged") {
        AlertDialog(
            onDismissRequest = onClose,
            title = { MtsDialogTitle(stringResource(Res.string.changed_title)) },
            text = {
                // With a large font the content scrolls, and the button goes at its end, inside the scroll.
                Column(
                    Modifier.fillMaxWidth().dialogVerticalScroll(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
                ) {
                    Text(
                        serverMessage + "\n" + stringResource(Res.string.changed_not_saved),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    val largeText = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                    ChangedCard(stringResource(Res.string.changed_table_now)) {
                        rows.forEachIndexed { index, (wind, id, result) ->
                            // A line between players (Ernesto, 2026-12-06). The wind is its icon, at the size of the text;
                            // the name takes two lines at most and the numbers stay on its line, centered on it.
                            if (index > 0) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            val numbers: @Composable () -> Unit = {
                                Text(result.first.ifBlank { "—" }, style = LocalTextStyle.current.emphasized(), softWrap = false)
                                Text(
                                    result.second.ifBlank { "—" } + " " + stringResource(Res.string.entry_points_abbr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.End,
                                    softWrap = false,
                                )
                            }
                            if (largeText) {
                                // With a big text the card is narrow: the wind and the numbers on one line, the name under
                                // them with the whole width.
                                Column(Modifier.fillMaxWidth()) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                        WindIcon(wind, size = 20.dp)
                                        Spacer(Modifier.weight(1f))
                                        numbers()
                                    }
                                    NameText(view.nameOf(id.toIntOrNull()), emphasized = false)
                                }
                            } else {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                    WindIcon(wind, size = 20.dp)
                                    NameText(view.nameOf(id.toIntOrNull()), Modifier.weight(1f), emphasized = false)
                                    numbers()
                                }
                            }
                        }
                        MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            stringResource(Res.string.changed_saved_hands, table.doneHands, table.hands.size),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        lastHand?.let { hand ->
                            val loser = hand.playerLooserId.toIntOrNull()
                            Text(
                                if (loser != null) {
                                    stringResource(Res.string.changed_last_hand_from, hand.handId, view.nameOf(hand.playerWinnerId.toIntOrNull()), hand.handScore, view.nameOf(loser))
                                } else {
                                    stringResource(Res.string.changed_last_hand_self, hand.handId, view.nameOf(hand.playerWinnerId.toIntOrNull()), hand.handScore)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    if (enteredHand != null) {
                        ChangedCard(stringResource(Res.string.changed_your_hand)) {
                            Text(
                                if (enteredHand.winner == null) {
                                    stringResource(Res.string.hand_draw)
                                } else {
                                    val won = if (enteredHand.loser != null) {
                                        stringResource(Res.string.changed_entered_from, view.nameOf(enteredHand.winner), enteredHand.score, view.nameOf(enteredHand.loser))
                                    } else {
                                        stringResource(Res.string.changed_entered_self, view.nameOf(enteredHand.winner), enteredHand.score)
                                    }
                                    if (enteredHand.chicken) stringResource(Res.string.changed_entered_chicken, won) else won
                                },
                                style = MaterialTheme.typography.bodyLarge.emphasized(),
                            )
                            Text(
                                stringResource(Res.string.changed_already),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        stringResource(Res.string.changed_call_staff),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    MtsDialogScrollButtons {
                        Button(onClick = onClose) { ButtonText(stringResource(Res.string.changed_close)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** A card of the dialog "The table changed": a bold title in the link color, centered, above its lines. */
@Composable
private fun ChangedCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    MtsCard(Modifier.fillMaxWidth(), style = MtsCardStyle.Outlined) {
        Column(
            Modifier.padding(horizontal = MtsTheme.spacing.lg, vertical = MtsTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall.emphasized(),
                color = MtsTheme.colors.link,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            content()
        }
    }
}

/** Before the gong, a centered warning chip says when the hand buttons appear (Ernesto, 2026-11-25). */
@Composable
internal fun RoundNotStartedNote(text: String) {
    val warning = MtsTheme.colors.warning
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        MtsCard(
            style = MtsCardStyle.Flat,
            containerColor = warning.copy(alpha = 0.16f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = MtsCardDefaults.accentBorder(warning.copy(alpha = 0.6f)),
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()), tint = warning)
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }
    }
}

/** A style whose line is as tall as its letters, without the room above and below. */
private fun TextStyle.tight(): TextStyle = copy(
    lineHeight = fontSize,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
)

/** Shows a minus before a number that is typed, so a penalty reads as "-30" in the middle of its field. */
internal val MinusPrefix = VisualTransformation { text ->
    if (text.isEmpty()) {
        TransformedText(text, OffsetMapping.Identity)
    } else {
        TransformedText(
            AnnotatedString("-") + text,
            object : OffsetMapping {
                override fun originalToTransformed(offset: Int) = offset + 1
                override fun transformedToOriginal(offset: Int) = (offset - 1).coerceIn(0, text.length)
            },
        )
    }
}
