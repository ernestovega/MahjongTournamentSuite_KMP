package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.usecase.HeadToHead
import com.etologic.mahjongtournamentsuite.domain.usecase.HeadToHeadSide
import com.etologic.mahjongtournamentsuite.domain.usecase.PlayerProfile
import com.etologic.mahjongtournamentsuite.domain.usecase.SharedTable
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.column_points
import mahjongtournamentsuite.ui.generated.resources.column_score
import mahjongtournamentsuite.ui.generated.resources.compare_info
import mahjongtournamentsuite.ui.generated.resources.compare_points_per_table
import mahjongtournamentsuite.ui.generated.resources.compare_score_per_table
import mahjongtournamentsuite.ui.generated.resources.compare_skill_score
import mahjongtournamentsuite.ui.generated.resources.compare_table_wins
import mahjongtournamentsuite.ui.generated.resources.compare_tables
import mahjongtournamentsuite.ui.generated.resources.compare_title
import mahjongtournamentsuite.ui.generated.resources.compare_tournaments
import mahjongtournamentsuite.ui.generated.resources.h2h_average_place
import mahjongtournamentsuite.ui.generated.resources.h2h_hands_won
import mahjongtournamentsuite.ui.generated.resources.h2h_info
import mahjongtournamentsuite.ui.generated.resources.h2h_open_table
import mahjongtournamentsuite.ui.generated.resources.h2h_place
import mahjongtournamentsuite.ui.generated.resources.h2h_self_draws
import mahjongtournamentsuite.ui.generated.resources.h2h_shared_tables
import mahjongtournamentsuite.ui.generated.resources.h2h_shared_tables_info
import mahjongtournamentsuite.ui.generated.resources.h2h_table_line
import mahjongtournamentsuite.ui.generated.resources.h2h_table_wins
import mahjongtournamentsuite.ui.generated.resources.h2h_tables_above
import mahjongtournamentsuite.ui.generated.resources.h2h_title
import mahjongtournamentsuite.ui.generated.resources.h2h_wins_on_discard
import mahjongtournamentsuite.ui.generated.resources.points_short
import mahjongtournamentsuite.ui.generated.resources.rival_shared_tables
import mahjongtournamentsuite.ui.generated.resources.skill_deal_in_rate
import mahjongtournamentsuite.ui.generated.resources.skill_hand_value
import mahjongtournamentsuite.ui.generated.resources.skill_self_draw
import mahjongtournamentsuite.ui.generated.resources.skill_win_rate
import mahjongtournamentsuite.ui.generated.resources.stat_best_hand
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * The two players side by side at the tables that they shared: each row has the number of [me] on the left, the
 * number of the rival on the right, the better one in bold green and the worse one in red.
 */
@Composable
fun HeadToHeadCard(headToHead: HeadToHead, me: PlayerProfile?, rival: PlayerProfile?, modifier: Modifier = Modifier) {
    StatCard(stringResource(Res.string.h2h_title), modifier, info = stringResource(Res.string.h2h_info)) {
        PlayersHeader(me, rival)
        // The number of shared tables in its own small card, like the numbers of the other cards.
        BigNumber(
            stringResource(Res.string.rival_shared_tables),
            headToHead.tables.size.toString(),
            Modifier.align(Alignment.CenterHorizontally).widthIn(min = 160.dp),
        )
        val a = headToHead.me
        val b = headToHead.rival
        val rows: List<Triple<String, (HeadToHeadSide) -> Double?, (Double) -> String>> = listOf(
            Triple(stringResource(Res.string.h2h_tables_above), { s -> s.tablesAbove?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.h2h_table_wins), { s -> s.tableWins?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.h2h_average_place), { s -> s.averagePlace?.let { -it } }, { v -> oneDecimal(-v) }),
            Triple(stringResource(Res.string.column_points), { s -> s.points }, ::formatPoints),
            Triple(stringResource(Res.string.column_score), { s -> s.score?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.h2h_hands_won), { s -> s.handsWon?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.h2h_wins_on_discard), { s -> s.winsOnTheirDiscard?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.h2h_self_draws), { s -> s.selfDraws?.toDouble() }, ::whole),
            Triple(stringResource(Res.string.stat_best_hand), { s -> s.bestHand?.toDouble() }, ::whole),
        )
        Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            rows.forEachIndexed { index, (label, value, text) ->
                if (index > 0) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                // The values are compared with "higher is better". The average place is negated for that.
                CompareRow(label, value(a), value(b), text)
            }
        }
    }
}

/**
 * The tables that the two players shared, the newest first: the place at the table (a trophy in the color of the
 * place) and the table points of [me] on the left and of the rival on the right. A tap on a table opens it.
 */
@Composable
fun SharedTablesCard(
    headToHead: HeadToHead,
    me: PlayerProfile?,
    rival: PlayerProfile?,
    modifier: Modifier = Modifier,
    onOpenTable: ((SharedTable) -> Unit)? = null,
) {
    StatCard(stringResource(Res.string.h2h_shared_tables), modifier, info = stringResource(Res.string.h2h_shared_tables_info)) {
        val openLabel = stringResource(Res.string.h2h_open_table)
        Column {
            // Whose column is whose. The names keep the same room above the first line as the rows have, instead of the
            // wider gap between the parts of the card (Ernesto, 14-dic-2026: separators always symmetric).
            Row(Modifier.fillMaxWidth().padding(bottom = MtsTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                ColumnName(me, Modifier.weight(1f))
                Spacer(Modifier.weight(2f))
                ColumnName(rival, Modifier.weight(1f))
            }
            headToHead.tables.forEach { table ->
                MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val mine = table.mine
                val theirs = table.theirs
                Row(
                    Modifier.fillMaxWidth()
                        .then(if (onOpenTable != null) Modifier.clickable(onClickLabel = openLabel) { onOpenTable(table) } else Modifier)
                        .padding(vertical = MtsTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TablePlace(mine.position, mine.points, Modifier.weight(1f))
                    Row(
                        Modifier.weight(2f),
                        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CountryFlag(table.tournament.hostCountry, width = 24.dp)
                        Text(
                            stringResource(Res.string.h2h_table_line, table.tournament.shortName.ifBlank { table.tournament.name }, mine.roundId, mine.tableId),
                            Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (onOpenTable != null) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (onOpenTable != null) TextDecoration.Underline else null,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (theirs != null) {
                        TablePlace(theirs.position, theirs.points, Modifier.weight(1f))
                    } else {
                        Text(EMPTY, Modifier.weight(1f), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/**
 * The two players side by side, with "vs" between them. The flags are on the same line, even when one name takes two
 * lines, and "vs" has room on both sides, so it does not read as part of a long name.
 */
@Composable
private fun PlayersHeader(me: PlayerProfile?, rival: PlayerProfile?) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        PlayerName(me, Modifier.weight(1f))
        Text(
            "vs",
            Modifier.align(Alignment.CenterVertically).padding(horizontal = MtsTheme.spacing.sm),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PlayerName(rival, Modifier.weight(1f))
    }
}

@Composable
private fun PlayerName(profile: PlayerProfile?, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
        CountryFlag(profile?.country.orEmpty(), width = 32.dp)
        Text(
            profile?.name ?: EMPTY,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CompareRow(label: String, left: Double?, right: Double?, text: (Double) -> String, colored: Boolean = true) {
    // 1 when the left value is the better one, -1 when the right one is, 0 when they are equal or one is not known.
    val compare = if (colored && left != null && right != null) left.compareTo(right).coerceIn(-1, 1) else 0
    val labelStyle = MaterialTheme.typography.bodyMedium
    // The label is never narrower than its widest word: at big letters "Tournaments" broke in two (UX review, 14-dic-2026).
    val labelWordWidth = dataTableWordsWidth(label, style = labelStyle)
    Layout(
        content = {
            CompareValue(left?.let(text) ?: EMPTY, compare, Modifier)
            Text(label, style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            CompareValue(right?.let(text) ?: EMPTY, -compare, Modifier)
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val total = constraints.maxWidth
        val labelWidth = maxOf(labelWordWidth.roundToPx(), (total * LABEL_SHARE).roundToInt()).coerceAtMost(total)
        val valueWidth = (total - labelWidth) / 2
        val leftValue = measurables[0].measure(Constraints.fixedWidth(valueWidth))
        val labelText = measurables[1].measure(Constraints.fixedWidth(labelWidth))
        val rightValue = measurables[2].measure(Constraints.fixedWidth(valueWidth))
        val height = maxOf(leftValue.height, labelText.height, rightValue.height)
        layout(total, height) {
            leftValue.place(0, (height - leftValue.height) / 2)
            labelText.place(valueWidth, (height - labelText.height) / 2)
            rightValue.place(valueWidth + labelWidth, (height - rightValue.height) / 2)
        }
    }
}

/** The share of a row of the comparison that its label takes, when its words fit: 1.6 of 3.6 parts. */
private const val LABEL_SHARE = 1.6f / 3.6f

@Composable
/** A value of a row: in bold green when [compare] is 1, the better one, and in red when it is -1, the worse one. */
private fun CompareValue(value: String, compare: Int, modifier: Modifier) {
    // A number always shows whole, on one line, even with big letters in a narrow column (Ernesto, 5-dic-2026).
    Text(
        value,
        modifier.wholeWidth(),
        softWrap = false,
        style = MaterialTheme.typography.titleLarge.inTextFont().emphasizedIf(compare > 0).holdingTitle(),
        color = when {
            compare > 0 -> MtsTheme.colors.gain
            compare < 0 -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.Center,
    )
}

/** The first name of a player over a column of numbers. */
@Composable
private fun ColumnName(profile: PlayerProfile?, modifier: Modifier) {
    Text(
        profile?.name?.substringBefore(' ') ?: EMPTY,
        modifier,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The place at a table, with a trophy in the color of the place, and the table points under it. */
@Composable
private fun TablePlace(position: Int, points: Double, modifier: Modifier) {
    val description = stringResource(Res.string.h2h_place, position)
    Column(modifier.semantics(mergeDescendants = true) { contentDescription = description }, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                Modifier.size(24.dp.withTextScale()),
                tint = MtsTheme.colors.position(position, MaterialTheme.colorScheme.error),
            )
            Text(position.toString(), style = MaterialTheme.typography.titleLarge.inTextFont().emphasized().holdingTitle())
        }
        Text(
            pluralStringResource(Res.plurals.points_short, if (points == 1.0) 1 else 2, formatPoints(points)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun whole(value: Double): String = value.roundToInt().toString()

private fun oneDecimal(value: Double): String {
    val tenths = (value * 10).roundToInt()
    val sign = if (tenths < 0) "-" else ""
    val abs = kotlin.math.abs(tenths)
    return "$sign${abs / 10}.${abs % 10}"
}

/**
 * Two players side by side over all their tables, as rates and averages, because one may have played much more than
 * the other. The better number of each row is in bold green and the worse one in red. The number of tournaments and
 * tables only tells how much each one played, so it has no color.
 */
@Composable
fun ComparisonCard(mine: PlayerStatistics, theirs: PlayerStatistics, me: PlayerProfile?, rival: PlayerProfile?, modifier: Modifier = Modifier) {
    StatCard(stringResource(Res.string.compare_title), modifier, info = stringResource(Res.string.compare_info)) {
        PlayersHeader(me, rival)
        fun perTable(s: PlayerStatistics, value: Double) = s.tablesPlayed.takeIf { it > 0 }?.let { value / it }
        val percent: (Double) -> String = { v -> "${(v * 100).roundToInt()}%" }
        val decimal: (Double) -> String = { v -> oneDecimal(v) }
        // Each row: the name, the value of a player, the text of a value, and whether higher is better (null: no color).
        val rows: List<CompareLine> = listOf(
            CompareLine(stringResource(Res.string.compare_tournaments), { s -> s.tournamentsPlayed.toDouble() }, ::whole, null),
            CompareLine(stringResource(Res.string.compare_tables), { s -> s.tablesPlayed.toDouble() }, ::whole, null),
            CompareLine(stringResource(Res.string.h2h_average_place), { s -> s.averagePosition }, decimal, false),
            CompareLine(stringResource(Res.string.compare_table_wins), { s -> s.tablesPlayed.takeIf { it > 0 }?.let { s.placeCounts[0].toDouble() / it } }, percent, true),
            CompareLine(stringResource(Res.string.compare_points_per_table), { s -> perTable(s, s.totalPoints) }, decimal, true),
            CompareLine(stringResource(Res.string.compare_score_per_table), { s -> perTable(s, s.totalScore.toDouble()) }, decimal, true),
            CompareLine(stringResource(Res.string.skill_win_rate), { s -> s.winRate }, percent, true),
            CompareLine(stringResource(Res.string.skill_self_draw), { s -> s.selfDrawRate }, percent, true),
            CompareLine(stringResource(Res.string.skill_deal_in_rate), { s -> s.dealInRate }, percent, false),
            CompareLine(stringResource(Res.string.skill_hand_value), { s -> s.averageWinningScore }, decimal, true),
            CompareLine(stringResource(Res.string.compare_skill_score), { s -> s.skillScore }, ::whole, true),
            CompareLine(stringResource(Res.string.stat_best_hand), { s -> s.bestHand?.toDouble() }, ::whole, true),
        )
        Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            rows.forEachIndexed { index, line ->
                if (index > 0) MtsDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val a = line.value(mine)
                val b = line.value(theirs)
                when (line.higherIsBetter) {
                    null -> CompareRow(line.label, a, b, line.text, colored = false)
                    true -> CompareRow(line.label, a, b, line.text)
                    // CompareRow takes "higher is better", so a value where lower is better is compared negated.
                    false -> CompareRow(line.label, a?.let { -it }, b?.let { -it }, { v -> line.text(-v) })
                }
            }
        }
    }
}

private class CompareLine(
    val label: String,
    val value: (PlayerStatistics) -> Double?,
    val text: (Double) -> String,
    val higherIsBetter: Boolean?,
)
