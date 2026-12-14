package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.domain.model.RivalWeights
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingBigText
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.card_fold
import mahjongtournamentsuite.ui.generated.resources.card_unfold
import mahjongtournamentsuite.ui.generated.resources.column_points
import mahjongtournamentsuite.ui.generated.resources.column_score
import mahjongtournamentsuite.ui.generated.resources.more_information
import mahjongtournamentsuite.ui.generated.resources.rival_ahead_of_you
import mahjongtournamentsuite.ui.generated.resources.rival_compare
import mahjongtournamentsuite.ui.generated.resources.rival_deal_ins
import mahjongtournamentsuite.ui.generated.resources.rival_ema
import mahjongtournamentsuite.ui.generated.resources.rival_player
import mahjongtournamentsuite.ui.generated.resources.rival_self_draws
import mahjongtournamentsuite.ui.generated.resources.rival_shared_tables
import mahjongtournamentsuite.ui.generated.resources.rival_third_party_deal_ins
import mahjongtournamentsuite.ui.generated.resources.rival_wins_against_you
import mahjongtournamentsuite.ui.generated.resources.rivals_info
import mahjongtournamentsuite.ui.generated.resources.rivals_none
import mahjongtournamentsuite.ui.generated.resources.rivals_title
import mahjongtournamentsuite.ui.generated.resources.stat_chicken_hands_on_table
import mahjongtournamentsuite.ui.generated.resources.stat_hands
import mahjongtournamentsuite.ui.generated.resources.stat_hands_without_dealin
import mahjongtournamentsuite.ui.generated.resources.stat_hands_won_on_table
import mahjongtournamentsuite.ui.generated.resources.stat_hands_won_row
import mahjongtournamentsuite.ui.generated.resources.stat_highest_hand_score
import mahjongtournamentsuite.ui.generated.resources.stat_highest_penalty
import mahjongtournamentsuite.ui.generated.resources.stat_highest_table_score
import mahjongtournamentsuite.ui.generated.resources.stat_most_chicken_hands
import mahjongtournamentsuite.ui.generated.resources.stat_rank
import mahjongtournamentsuite.ui.generated.resources.stat_tables
import mahjongtournamentsuite.ui.generated.resources.stat_tables_won_row
import mahjongtournamentsuite.ui.generated.resources.stat_tournaments
import mahjongtournamentsuite.ui.generated.resources.stats_records
import mahjongtournamentsuite.ui.generated.resources.stats_standing
import mahjongtournamentsuite.ui.generated.resources.stats_totals
import org.jetbrains.compose.resources.stringResource

/**
 * The place, the points and the score of a player, or of a team, in one tournament. With [places], the place at the
 * end of each round out of [of], a small chart under the numbers shows how the place went round by round.
 */
@Composable
fun PlayerStandingCard(
    position: Int,
    points: Double,
    score: Int,
    modifier: Modifier = Modifier,
    places: Map<Int, Int>? = null,
    of: Int = 0,
) {
    StatCard(stringResource(Res.string.stats_standing), modifier) {
        // Short words and short numbers: narrow cells, so the three go in one line, and two per line with the largest
        // letters (Ernesto, 2026-12-09).
        StatGrid(Modifier.fillMaxWidth(), minCellWidth = 72.dp) {
            BigNumber(stringResource(Res.string.stat_rank), position.toString())
            BigNumber(stringResource(Res.string.column_points), formatPoints(points))
            BigNumber(stringResource(Res.string.column_score), score.toString())
        }
        // Two places or more make a line. The rounds go from the first one to the last one with a place.
        if (places != null && places.size >= 2 && of > 1) {
            val last = places.keys.max()
            // Not wider than the numbers above it, so the line keeps its shape on a computer.
            PlaceChart(
                (1..last).map { places[it] },
                of,
                Modifier.align(Alignment.CenterHorizontally).widthIn(max = 560.dp).fillMaxWidth().padding(top = MtsTheme.spacing.sm),
                roundLabels = true,
            )
        }
    }
}

@Composable
fun StatCard(
    title: String?,
    modifier: Modifier = Modifier,
    /** When [onToggle] is set, the title is a button that folds the card. */
    expanded: Boolean = true,
    onToggle: (() -> Unit)? = null,
    /** A help text. It shows under the title, always visible: a tooltip was hard to find for older players (5-dic-2026). */
    info: String? = null,
    /** An optional line around the card, for cards in a list that must not merge. */
    border: BorderStroke? = null,
    /** A line under the title of a card that folds. It stays visible, and a tap on it folds the card too. */
    summary: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The color is opaque, so the edge of the tile does not show through the card.
    val color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f).compositeOver(MaterialTheme.colorScheme.surface)
    Surface(
        border = border,
        // Like every raised card of the suite, a statistics card stands on the edge of a mahjong tile, without a shadow
        // (Ernesto, 2026-12-13: the statistics still had the old shadow).
        // The card enters as a whole, so the rows inside it do not enter again on their own.
        modifier = modifier.entrance().tileEdge(color),
        shape = MtsCardDefaults.shape,
        color = color,
    ) {
        if (title != null && onToggle != null) {
            // The title of a card that folds is a button as wide as the card. Its hover and its ripple reach the sides
            // and the top of the card, with the margins inside it, so no smaller box lights up inside the card.
            Column {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(MtsTheme.spacing.lg),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        CardTitle(title, bottomGap = if (summary != null) MtsTheme.spacing.xs else 12.dp)
                        summary?.invoke()
                    }
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = stringResource(if (expanded) Res.string.card_fold else Res.string.card_unfold),
                    )
                }
                AnimatedVisibility(expanded) {
                    Column(
                        // The same room above the first row as between the rows, so it does not stick to the title (Ernesto, 2026-12-14).
                        Modifier.padding(start = MtsTheme.spacing.lg, end = MtsTheme.spacing.lg, top = 12.dp, bottom = MtsTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (info != null) CardHelp(info)
                        NoEntrance { InsideMtsCard(color) { content() } }
                    }
                }
            }
        } else {
            Column(Modifier.padding(MtsTheme.spacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // A card that does not fold shows its title at the top of the card.
                if (title != null) CardTitle(title, Modifier.padding(top = 4.dp))
                if (info != null) CardHelp(info)
                NoEntrance { InsideMtsCard(color) { content() } }
            }
        }
    }
}

/** The help of a [StatCard], in plain view under its title. */
@Composable
private fun CardHelp(text: String) {
    Text(
        text,
        Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/** The title of a card: big, centered, with room below. The optional [info] icon sits on the right of the title. */
@Composable
internal fun CardTitle(
    text: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    bottomGap: Dp = 12.dp,
) {
    Row(
        modifier.fillMaxWidth().padding(bottom = bottomGap),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (info == null) {
            Text(text, Modifier.weight(1f, fill = false), style = style, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
        } else {
            TextWithInfo(text, info, Modifier.weight(1f, fill = false), style = style, color = MaterialTheme.colorScheme.onSurface, gap = 8.dp)
        }
    }
}

/**
 * A small card with the label on top and the value under it. Put it in a [StatGrid].
 * With [info], a small info icon follows the label and shows the text in a tooltip.
 * The [suffix] follows the value in a smaller size, for example " of 40".
 */
@Composable
fun BigNumber(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    info: String? = null,
    suffix: String? = null,
    /** A small cell, for a few numbers under a name, such as the members of a team (Ernesto, 10-dic-2026). */
    small: Boolean = false,
) {
    MtsCard(modifier, style = MtsCardStyle.Plain, containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = if (small) MtsTheme.spacing.sm else 12.dp, vertical = if (small) MtsTheme.spacing.sm else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (small) MtsTheme.spacing.xxs else 4.dp),
        ) {
            val labelStyle = if (small) MaterialTheme.typography.labelMedium else MaterialTheme.typography.titleSmall
            if (info == null) {
                WordFitText(label, style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            } else {
                TextWithInfo(label, info, style = labelStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.weight(1f))
            val baseStyle = (if (small) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium).inTextFont()
            // A value already twice the size of the text does not grow with the letters (Ernesto, 2026-12-11).
            val valueStyle = baseStyle.holdingBigText()
            val suffixSize = valueStyle.fontSize * (MaterialTheme.typography.titleMedium.fontSize.value / baseStyle.fontSize.value)
            Text(
                buildAnnotatedString {
                    append(value)
                    if (suffix != null) withStyle(SpanStyle(fontSize = suffixSize)) { append(suffix) }
                },
                style = valueStyle.emphasized(),
                textAlign = TextAlign.Center,
                // A value like 12/16 stays on one line and whole, at the size of the text (Ernesto, 6-dic-2026).
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.wholeWidth(),
            )
        }
    }
}

/** Shows [text] in a tooltip on hover, or while a finger touches [content]. */
@Composable
internal fun HoverTip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AppTooltipBox(text, modifier) { content() }
}

/**
 * [text] with the [info] icon right after its longest line, also when the text wraps (Ernesto, 2026-12-11): in a Row
 * a text of two lines takes the whole width and leaves the icon far from the words. The icon is centered on the text.
 */
@Composable
internal fun TextWithInfo(
    text: String,
    info: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    gap: Dp = 4.dp,
) {
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val gapPx = with(LocalDensity.current) { gap.roundToPx() }
    val policy = remember(gapPx, textAlign) { TextWithInfoPolicy(layout, gapPx, textAlign) }
    Layout(
        content = {
            Text(text, style = style, color = color, textAlign = textAlign, onTextLayout = { layout[0] = it })
            InfoTip(info)
        },
        modifier = modifier,
        measurePolicy = policy,
    )
}

/** Places the text of [TextWithInfo] and its icon right after the longest line of the text. */
private class TextWithInfoPolicy(
    private val layout: Array<TextLayoutResult?>,
    private val gapPx: Int,
    private val textAlign: TextAlign,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val icon = measurables[1].measure(Constraints())
        val side = icon.width + gapPx
        val textPlaceable = measurables[0].measure(Constraints(maxWidth = (constraints.maxWidth - side).coerceAtLeast(0)))
        val result = layout[0]
        val lineLeft = result?.let { r -> floor((0 until r.lineCount).minOf { r.getLineLeft(it) }).toInt() } ?: 0
        val lineRight = result?.let { r -> ceil((0 until r.lineCount).maxOf { r.getLineRight(it) }).toInt() } ?: textPlaceable.width
        val block = lineRight - lineLeft + side
        val width = block.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = max(textPlaceable.height, icon.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        val start = if (textAlign == TextAlign.Center) (width - block) / 2 else 0
        return layout(width, height) {
            textPlaceable.place(start - lineLeft, (height - textPlaceable.height) / 2)
            icon.place(start + lineRight - lineLeft + gapPx, (height - icon.height) / 2)
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val side = measurables[1].maxIntrinsicWidth(Constraints.Infinity) + gapPx
        return max(measurables[0].maxIntrinsicHeight((width - side).coerceAtLeast(0)), measurables[1].maxIntrinsicHeight(Constraints.Infinity))
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = measurables[0].maxIntrinsicWidth(height) + measurables[1].maxIntrinsicWidth(height) + gapPx

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = measurables[0].minIntrinsicWidth(height) + measurables[1].minIntrinsicWidth(height) + gapPx
}

/** A small info icon. The tooltip shows [text] on hover, or while a finger touches the icon. */
@Composable
internal fun InfoTip(text: String, modifier: Modifier = Modifier) {
    HoverTip(text, modifier) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = stringResource(Res.string.more_information),
            modifier = Modifier.size(18.dp.withTextScale()),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A count with its share of the played hands. */
internal fun count(value: Int, of: Int): String = if (of > 0) "$value (${(value * 100.0 / of).roundToInt()}%)" else value.toString()

/**
 * The best values of the player: the highest scores, the most hands and chicken hands at one table, the longest runs
 * and, last, the biggest penalty.
 */
@Composable
internal fun RecordsCard(statistics: PlayerStatistics, modifier: Modifier) {
    val streaks = statistics.streaks
    StatCard(stringResource(Res.string.stats_records), modifier) {
        StatGrid(Modifier.fillMaxWidth()) {
            BigNumber(stringResource(Res.string.stat_highest_table_score), statistics.bestTableScore.text())
            BigNumber(stringResource(Res.string.stat_highest_hand_score), statistics.bestHand.text())
            BigNumber(stringResource(Res.string.stat_hands_won_on_table), statistics.mostHandsWonAtATable.text())
            BigNumber(stringResource(Res.string.stat_tables_won_row), streaks.tableWins.toString())
            BigNumber(stringResource(Res.string.stat_hands_won_row), streaks.handsWon.text())
            BigNumber(stringResource(Res.string.stat_hands_without_dealin), streaks.handsWithoutDealIn.text())
            BigNumber(stringResource(Res.string.stat_most_chicken_hands), if (statistics.tablesWithHands > 0) statistics.chickenHands.toString() else EMPTY)
            BigNumber(stringResource(Res.string.stat_chicken_hands_on_table), statistics.mostChickenHandsAtATable.text())
            BigNumber(stringResource(Res.string.stat_highest_penalty), statistics.highestPenalty.text())
        }
    }
}

/**
 * The opponents who did the most harm to the player. The rule and the weights are in `RivalWeights`.
 * Each rival takes a short block: the heat and the name, a button that compares the player with the rival, and the
 * six numbers as a list in two columns, with the label on the left and the number on the right of each line.
 * [onCompareRival] gets the EMA number of the rival. Without it, or for a rival without an EMA number, there is no
 * button.
 */
@Composable
internal fun RivalsCard(
    statistics: PlayerStatistics,
    names: Map<String, String>,
    modifier: Modifier,
    onCompareRival: ((String) -> Unit)?,
) {
    val rivals = remember(statistics) { statistics.toughestRivals() }
    StatCard(
        stringResource(Res.string.rivals_title),
        modifier,
        info = stringResource(
            Res.string.rivals_info,
            RivalWeights.TABLE_BEHIND.toInt(),
            RivalWeights.DISCARD_LOSS.toInt(),
            RivalWeights.SELF_DRAW_LOSS.toInt(),
            RivalWeights.OTHERS_DISCARD_WIN.toInt(),
        ),
    ) {
        if (rivals.isEmpty()) {
            Text(
                stringResource(Res.string.rivals_none, RivalWeights.MIN_SHARED_TABLES),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@StatCard
        }
        val labels = listOf(
            stringResource(Res.string.rival_shared_tables),
            stringResource(Res.string.rival_ahead_of_you),
            stringResource(Res.string.rival_wins_against_you),
            stringResource(Res.string.rival_deal_ins),
            stringResource(Res.string.rival_self_draws),
            stringResource(Res.string.rival_third_party_deal_ins),
        )
        rivals.forEachIndexed { index, rival ->
            if (index > 0) MtsDivider()
            // A rival with an EMA number has statistics to compare with. A key with a hash has none.
            val compare = onCompareRival?.takeIf { '#' !in rival.opponent }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                RivalHeading(rivalName(rival.opponent, names), heat = FLAMES - index, compare = compare?.let { { it(rival.opponent) } })
                val values = listOf(
                    rival.sharedTables,
                    rival.tablesBehind,
                    rival.discardLosses + rival.selfDrawLosses + rival.othersDiscardWins,
                    rival.discardLosses,
                    rival.selfDrawLosses,
                    rival.othersDiscardWins,
                ).map { it.toString() }
                RivalNumbers(labels, values)
            }
        }
    }
}

/**
 * The six numbers of a rival as a list in two columns of three lines: the label on the left and the number on the
 * right of each line. A long label goes on to a second line.
 */
@Composable
private fun RivalNumbers(labels: List<String>, values: List<String>) {
    val lines = labels.zip(values)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        lines.chunked((lines.size + 1) / 2).forEach { column ->
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                column.forEach { (label, value) ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            label,
                            Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(value, style = MaterialTheme.typography.bodyMedium.inTextFont().emphasized())
                    }
                }
            }
        }
    }
}

/**
 * The name of a rival with a row of flames after it like the heat of a dish, and the button that compares the
 * player with the rival after it. [heat] flames burn out of [FLAMES] for the toughest rival. The others have fewer.
 */
@Composable
private fun RivalHeading(name: String, heat: Int, compare: (() -> Unit)?) {
    val flame = MaterialTheme.colorScheme.error
    val nameText: @Composable (Modifier) -> Unit = { modifier ->
        Text(name, modifier, style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
    }
    val flames: @Composable () -> Unit = {
        Row {
            repeat(FLAMES) { index ->
                Icon(
                    Icons.Default.LocalFireDepartment,
                    contentDescription = null,
                    Modifier.size(16.dp.withTextScale()),
                    tint = if (index < heat) flame else MaterialTheme.colorScheme.outlineVariant,
                )
            }
        }
    }
    val compareButton: @Composable () -> Unit = {
        if (compare != null) {
            DebouncedOutlinedButton(onClick = compare, contentPadding = PaddingValues(horizontal = 8.dp)) {
                ButtonText(stringResource(Res.string.rival_compare))
            }
        }
    }
    if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        // With big letters the name has its own line: beside the flames and Compare it broke in the middle of its words
        // (UX review 12-dic-2026).
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            nameText(Modifier)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                flames()
                compareButton()
            }
        }
        return
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
            nameText(Modifier.weight(1f, fill = false))
            flames()
        }
        compareButton()
    }
}

/** The flames in the heat row of a rival. */
private const val FLAMES = 3

@Composable
private fun rivalName(key: String, names: Map<String, String>): String = names[key] ?: when {
    '#' in key -> stringResource(Res.string.rival_player, key.substringAfter('#'))
    else -> stringResource(Res.string.rival_ema, key)
}

@Composable
internal fun OverviewCard(statistics: PlayerStatistics, modifier: Modifier) {
    val hasHands = statistics.tablesWithHands > 0
    StatCard(stringResource(Res.string.stats_totals), modifier) {
        StatGrid(Modifier.fillMaxWidth()) {
            BigNumber(stringResource(Res.string.stat_tournaments), statistics.tournamentsPlayed.toString())
            BigNumber(stringResource(Res.string.stat_tables), statistics.tablesPlayed.toString())
            BigNumber(stringResource(Res.string.stat_hands), if (hasHands) statistics.handsPlayed.toString() else EMPTY)
        }
        if (hasHands) {
            MtsSectionDivider(Modifier.padding(vertical = 8.dp))
            HandOutcomes(statistics, 300.dp)
        }
    }
}

/** The number of penalties with the penalty points in brackets, for example "2 (20)". */
internal fun penaltiesText(s: PlayerStatistics): String = if (s.tablesWithHands > 0) "${s.penaltyCount} (${s.penaltyPoints})" else EMPTY
