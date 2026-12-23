package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.SeatDiffs
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRouteFor
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.diffs_him
import mahjongtournamentsuite.ui.generated.resources.diffs_other
import mahjongtournamentsuite.ui.generated.resources.diffs_self
import mahjongtournamentsuite.ui.generated.resources.penalty_n
import mahjongtournamentsuite.ui.generated.resources.place_1st
import mahjongtournamentsuite.ui.generated.resources.place_2nd
import mahjongtournamentsuite.ui.generated.resources.place_3rd
import mahjongtournamentsuite.ui.generated.resources.points_short
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

const val PODIUM_ROWS_TAG = "seatsPodiumRows"

/** Narrower than this, with a big text, the podium is one row per place. */
internal val PodiumRowsMaxWidth = 600.dp

/** A player on the podium and the step under them. */
@Composable
internal fun PodiumPlace(
    item: PlacedSeat,
    place: Int,
    onPlayerClick: (Int) -> Unit,
    modifier: Modifier,
) {
    val seat = item.seat
    val first = place == 1
    val color = positionColor(place)
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .then(if (seat.slotId != null) Modifier.opensInNewTab(onPlayerClick.screenRouteFor(seat.slotId)).clickable { onPlayerClick(seat.slotId) } else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        OwnFill(
            seat.isMine,
            Modifier
                .fillMaxWidth()
                .padding(horizontal = MtsTheme.spacing.xs, vertical = MtsTheme.spacing.sm),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs),
            ) {
                PositionTrophy(place, size = if (first) 44.dp else 32.dp)
                PlayerFlagAndNumber(seat.country, seat.slotId)
                // A long name takes two rows on the narrow places of a phone, and never breaks inside a word.
                NameText(
                    seat.name,
                    style = (if (first) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium).inTextFont(),
                    textAlign = TextAlign.Center,
                )
                SeatScore(seat.score, item.score, big = first, filled = seat.isMine)
                SeatExtras(seat)
            }
        }
        PodiumStep(place, color, Modifier.padding(top = MtsTheme.spacing.xs)) {
            if (seat.points.isNotBlank()) {
                // The number and its unit on one line when they fit; on a narrow step with a big text the unit goes under
                // the number, which is never cut nor made smaller (Ernesto, 2026-12-06).
                Text(
                    tablePointsText(seat.points),
                    Modifier.padding(horizontal = MtsTheme.spacing.xxs),
                    // The points are as big as the place is high (Ernesto, 2026-11-25).
                    style = when (place) {
                        1 -> MaterialTheme.typography.headlineMedium
                        2 -> MaterialTheme.typography.titleLarge
                        else -> MaterialTheme.typography.titleMedium
                        // With big letters the three grow together, the first as a title (Ernesto, 2026-12-15).
                    }.inTextFont().emphasized().holdingTitle(alongWith = MaterialTheme.typography.headlineMedium),
                    color = MedalInk,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/**
 * The step of a place on a podium: as wide as the place, of the [color] of its medal, higher for a better [place]. Its
 * content is centered and written in white. The podium of a finished table and the top three of the ranking of the
 * players share it.
 */
@Composable
fun PodiumStep(place: Int, color: Color, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            // A minimum height, so big text (the font size of the system) makes the step higher instead of cutting it.
            .heightIn(
                min = when (place) {
                    1 -> 96.dp
                    2 -> 72.dp
                    else -> 56.dp
                },
            )
            .background(color, MaterialTheme.shapes.medium.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides MedalInk) { content() }
    }
}

/**
 * One place as a row: the trophy (or the sad face of the last place), the player, the score and the points. The fourth
 * place under the podium, and every place on a phone with a big text.
 */
@Composable
internal fun PlaceRow(item: PlacedSeat, place: Int, onPlayerClick: (Int) -> Unit) {
    val seat = item.seat
    val last = place == 4
    Column(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            // The viewer's place is filled with the green of the own tile, with white text (Ernesto, 23-dic-2026).
            .then(if (seat.isMine) Modifier.background(MtsCardDefaults.ownContainerColor()) else Modifier)
            .then(if (seat.slotId != null) Modifier.opensInNewTab(onPlayerClick.screenRouteFor(seat.slotId)).clickable { onPlayerClick(seat.slotId) } else Modifier)
            .padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        CompositionLocalProvider(LocalContentColor provides if (seat.isMine) MtsCardDefaults.ownContentColor() else LocalContentColor.current) {
            val pointsStyle = MaterialTheme.typography.labelLarge.inTextFont().emphasized()
            // Only with big letters (the rows of the podium): a small trophy, the score as big as the table points beside
            // it, and the name under them across the whole row (Ernesto, 15-dic-2026: at 200 % the trophy
            // and the score were huge and the name was squeezed).
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                // The icons grow with the letters by themselves: the size is the one at normal letters.
                if (last) LastPlaceIcon(size = PlaceRowIconSize) else PositionTrophy(place, size = PlaceRowIconSize)
                Box(Modifier.weight(1f)) { PlayerFlagAndNumber(seat.country, seat.slotId) }
                // Score and points at the right of the row, one over the other (Ernesto, 15-dic-2026).
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs)) {
                    SeatScore(seat.score, item.score, style = pointsStyle, filled = seat.isMine)
                    if (seat.points.isNotBlank()) {
                        if (last) {
                            Text(tablePointsText(seat.points), style = pointsStyle, color = if (seat.isMine) LocalContentColor.current else MaterialTheme.colorScheme.error)
                        } else {
                            // The points on a pill of the color of the medal, as the step of the podium.
                            Text(
                                tablePointsText(seat.points),
                                Modifier
                                    .background(positionColor(place), MaterialTheme.shapes.small)
                                    .padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.xxs),
                                style = pointsStyle,
                                color = MedalInk,
                            )
                        }
                    }
                }
            }
            NameText(seat.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth())
            SeatExtras(seat)
        }
    }
}

/** The trophy of a row of the podium at normal letters; it grows with them. */
private val PlaceRowIconSize = 24.dp

/** The table points of a player, short: "1 pt", "2 pts", "0.5 pts" (Ernesto, 2026-11-25: one point is singular). */
@Composable
private fun tablePointsText(points: String): String {
    val value = points.replace(',', '.').trim().toDoubleOrNull()
    // A whole number picks its plural form. A decimal one takes the general form, like 0 or 2.
    val quantity = if (value != null && value == kotlin.math.floor(value)) kotlin.math.abs(value).toInt() else 0
    return pluralStringResource(Res.plurals.points_short, quantity, formatPoints(points))
}

/** The penalty and the change of level of a player, when they have one. */
@Composable
private fun SeatExtras(seat: SeatDisplay) {
    if (seat.penalty != 0) {
        // White on the own green place, where the red would not read.
        Text(stringResource(Res.string.penalty_n, seat.penalty), style = MaterialTheme.typography.labelSmall.inTextFont(), color = if (seat.isMine) LocalContentColor.current else MaterialTheme.colorScheme.error)
    }
    seat.levelChange?.takeIf { LocalFeatureFlags.current.levelsEnabled }?.let { LevelChangeTag(it) }
}

/**
 * The score of a seat. While it counts to a new score it has the color of the change, and the difference rises over
 * its end and fades. The difference takes no space, so the score does not move.
 */
@Composable
internal fun SeatScore(text: String, score: AnimatedScore, big: Boolean = false, style: TextStyle? = null, filled: Boolean = false) {
    val ink = LocalContentColor.current
    // On the own green tile ([filled]) green and red would not read: the change stays in the white of its text.
    val accent = when {
        filled -> ink
        score.delta >= 0 -> MtsTheme.colors.gain
        else -> MaterialTheme.colorScheme.error
    }
    val weight = score.accentWeight
    Box {
        // A score always shows whole: it gets smaller on a narrow place instead of being cut (Ernesto, 5-dic-2026).
        FitNumber(
            if (score.value.isRunning) "${score.value.value.roundToInt()}" else text.ifBlank { "0" },
            style = style ?: ((if (big) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium).inTextFont()).emphasized().holdingTitle(alongWith = MaterialTheme.typography.headlineLarge),
            color = lerp(ink, accent, weight),
        )
        if (score.rise.value < 1f) RisingDelta(score, accent, Modifier.align(Alignment.CenterEnd))
    }
}

@Composable
private fun RisingDelta(score: AnimatedScore, color: Color, modifier: Modifier) {
    val delta = score.delta
    Text(
        if (delta > 0) "+$delta" else "$delta",
        modifier
            // Placed after the end of the score, rising from its middle, with no size of its own.
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints())
                val rise = (score.rise.value * 20.dp.toPx()).roundToInt()
                layout(0, 0) { placeable.place(4.dp.roundToPx(), -placeable.height / 2 - rise) }
            }
            // It appears fast, stays and fades out at the end, together with the color of the score.
            .graphicsLayer { alpha = minOf(score.rise.value * 6f, 1f) * score.accentWeight },
        style = MaterialTheme.typography.headlineSmall.inTextFont().emphasized().holdingTitle(),
        color = color,
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
internal fun DiffsTable(diffs: SeatDiffs) {
    val rows = listOf(
        stringResource(Res.string.place_1st) to diffs.pointsToBeFirst,
        stringResource(Res.string.place_2nd) to diffs.pointsToBeSecond,
        stringResource(Res.string.place_3rd) to diffs.pointsToBeThird,
    ).mapNotNull { (label, value) -> value?.let { label to it } }
    // The first player has nothing to catch up, so the card shows nothing.
    if (rows.isEmpty()) return
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        DiffsRow("", stringResource(Res.string.diffs_self), stringResource(Res.string.diffs_him), stringResource(Res.string.diffs_other), header = true)
        rows.forEach { (label, value) -> DiffsRow(label, "${value.bySelfPick}", "${value.byDirectHu}", "${value.byIndirectHu}") }
    }
}

@Composable
private fun DiffsRow(label: String, self: String, him: String, other: String, header: Boolean = false) {
    val style = MaterialTheme.typography.labelSmall
    // The color of the card around it (white on the own green tile), the headers a little softer.
    val ink = LocalContentColor.current
    val soft = ink.copy(alpha = 0.75f)
    val color = if (header) soft else ink
    // The four columns share the width of the card with no gap between them, and every text keeps to one line,
    // so the table stays short on the narrow cards of a phone.
    Row(Modifier.widthIn(max = 180.dp).fillMaxWidth()) {
        Text(label, Modifier.weight(0.8f), style = style, color = soft, maxLines = 1, softWrap = false)
        listOf(self, him, other).forEach { cell ->
            Text(cell, Modifier.weight(1f), style = if (header) style else style.inTextFont(), color = color, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * The indices of the seats from the first place to the last. The table points come from the scores, so the score
 * decides. A substitute with forced 0 points has a low score sometimes, so the points come first.
 */
internal fun rankedSeatIndices(placed: List<PlacedSeat>): List<Int> = placed.indices.sortedWith(
    compareByDescending<Int> { placed[it].seat.points.replace(',', '.').trim().toDoubleOrNull() ?: 0.0 }
        .thenByDescending { placed[it].seat.score.trim().toIntOrNull() ?: 0 },
)
