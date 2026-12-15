package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRound
import com.etologic.mahjongtournamentsuite.domain.model.PlayerStatistics
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.column_score
import mahjongtournamentsuite.ui.generated.resources.outcome_by_discard
import mahjongtournamentsuite.ui.generated.resources.outcome_by_discard_deal_in
import mahjongtournamentsuite.ui.generated.resources.outcome_by_self_draw
import mahjongtournamentsuite.ui.generated.resources.outcome_hands_drawn
import mahjongtournamentsuite.ui.generated.resources.outcome_lost_to_self_draw
import mahjongtournamentsuite.ui.generated.resources.outcome_third_player_win
import mahjongtournamentsuite.ui.generated.resources.round_short
import mahjongtournamentsuite.ui.generated.resources.rounds_avg_hand_value
import mahjongtournamentsuite.ui.generated.resources.rounds_cumulative_note
import mahjongtournamentsuite.ui.generated.resources.rounds_empty_detail
import mahjongtournamentsuite.ui.generated.resources.rounds_hands_of_round
import mahjongtournamentsuite.ui.generated.resources.rounds_member_points
import mahjongtournamentsuite.ui.generated.resources.rounds_member_result
import mahjongtournamentsuite.ui.generated.resources.rounds_place_points_detail
import mahjongtournamentsuite.ui.generated.resources.rounds_points_detail
import mahjongtournamentsuite.ui.generated.resources.rounds_round_n
import mahjongtournamentsuite.ui.generated.resources.rounds_team_score_detail
import mahjongtournamentsuite.ui.generated.resources.rounds_title
import mahjongtournamentsuite.ui.generated.resources.rounds_value_avg
import mahjongtournamentsuite.ui.generated.resources.rounds_view_place
import mahjongtournamentsuite.ui.generated.resources.skill_deal_in_rate
import mahjongtournamentsuite.ui.generated.resources.skill_self_draw
import mahjongtournamentsuite.ui.generated.resources.skill_win_rate
import mahjongtournamentsuite.ui.generated.resources.stat_hands
import mahjongtournamentsuite.ui.generated.resources.stats_hand_stats_missing
import mahjongtournamentsuite.ui.generated.resources.stats_records
import mahjongtournamentsuite.ui.generated.resources.stats_skills
import mahjongtournamentsuite.ui.generated.resources.stats_totals
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.max
import kotlin.math.roundToInt

/** The views of the "By round" cards. Each card shows only the views that it has. */
enum class RoundView(val title: StringResource) {
    PLACE(Res.string.rounds_view_place),
    POINTS(Res.string.column_score),
    HANDS(Res.string.stat_hands),
    SKILLS(Res.string.stats_skills),
    TOTALS(Res.string.stats_totals),
    RECORDS(Res.string.stats_records),
}

/** The test tag of the section of a view of the "By round" cards. */
fun roundViewTag(view: RoundView): String = "round-view-" + view.name.lowercase()

/**
 * The frame of every "By round" card: the title, then every view one under the other, each one with its name. All the
 * views share the selected round, so a tap on a round in one chart selects it in all of them.
 */
@Composable
private fun RoundsCardFrame(
    views: List<RoundView>,
    modifier: Modifier,
    /** The explanation of the card, in the info icon of its title. */
    info: String? = null,
    /**
     * The views that end with a chart. A chart ends right at its last label, while a text keeps the room of its line
     * under it, so the chart gets that room too: the line between two views has the same space above and below it.
     */
    endsWithChart: Set<RoundView> = emptySet(),
    content: @Composable (RoundView) -> Unit,
) {
    val section = @Composable { view: RoundView ->
        Column(Modifier.fillMaxWidth().testTag(roundViewTag(view)), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            // The title in the middle of a line, which also parts the views (Ernesto, 15-dic-2026).
            MtsTitledDivider(Modifier.padding(vertical = MtsTheme.spacing.sm)) {
                // In capitals, so they stand apart from the titles of the charts inside, such as "Win rate" (Ernesto, 15-dic-2026).
                Text(
                    stringResource(view.title).uppercase(),
                    style = MaterialTheme.typography.titleSmall.emphasized(),
                    color = MtsTheme.colors.link,
                    textAlign = TextAlign.Center,
                )
            }
            // A Column, not a Box: a view such as Hands is several children one under the other.
            Column(Modifier.padding(bottom = if (view in endsWithChart) MtsTheme.spacing.xs else 0.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                content(view)
            }
        }
    }
    StatCard(stringResource(Res.string.rounds_title), modifier, info = info) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            if (maxWidth >= TwoColumnsWidth) {
                // On a wide screen the views share the width in columns, so the charts do not stretch.
                StaggeredColumns(minColumnWidth = SectionMinWidth, spacing = ColumnsGap, rowSpacing = MtsTheme.spacing.xl) {
                    views.forEach { section(it) }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg)) {
                    views.forEach { section(it) }
                }
            }
        }
    }
}

/** The round names under the charts, such as "R1". */
@Composable
private fun roundNames(roundIds: List<Int>): List<String> = roundIds.map { stringResource(Res.string.round_short, it) }

/** The last round with results, the one that a card selects first. */
private fun lastPlayed(rounds: List<PlayerRound>): Int = rounds.indexOfLast { !it.isEmpty }.coerceAtLeast(0)

private fun percent(value: Double): String = "${(value * 100).roundToInt()}%"

/** One skill of the small charts: how to read it from the statistics, its scale and how to write it. */
private class SkillLine(
    val title: StringResource,
    val read: (PlayerStatistics) -> Double?,
    val minValue: Double,
    val format: (Double) -> String,
)

private val playerSkills = listOf(
    SkillLine(Res.string.skill_win_rate, { it.winRate }, 0.0, ::percent),
    SkillLine(Res.string.skill_self_draw, { it.selfDrawRate }, 0.0, ::percent),
    SkillLine(Res.string.skill_deal_in_rate, { it.dealInRate }, 0.0, ::percent),
    SkillLine(Res.string.rounds_avg_hand_value, { it.averageWinningScore }, 8.0, { it.roundToInt().toString() }),
)

/**
 * One small chart for each skill. The line is the value with every table up to each round, so it moves less. The
 * dots are the value of each round alone. The info icon of the first chart says so.
 */
@Composable
private fun SkillCharts(
    names: List<String>,
    lines: List<Triple<StringResource, (Int) -> Double?, (Int) -> Double?>>,
    minValues: List<Double>,
    formats: List<(Double) -> String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    /** True explains in an info icon that the lines add up the rounds and the dots are each round alone. */
    note: Boolean = true,
    /** The tooltip of the selected round of each chart, by the index of its line. Null leaves only the values. */
    tooltips: ((Int) -> String?)? = null,
    /** The round that opens as the last one in view: the last one played. */
    endAt: Int = names.lastIndex,
) {
    val color = MaterialTheme.colorScheme.primary
    // A line without a diamond between the charts, so they do not run into each other and each title reads with its own
    // chart (Ernesto, 15-dic-2026: no sub-cards).
    MtsDividedColumn(spacing = MtsTheme.spacing.xxxl) {
        lines.forEachIndexed { index, (title, cumulative, single) ->
            val total = names.indices.map(cumulative)
            val alone = names.indices.map(single)
            val top = (total + alone).filterNotNull().maxOrNull() ?: 1.0
            val shown = total.getOrNull(selected)
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        // With big letters the title takes two lines rather than being cut.
                        Text(stringResource(title), Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // The note goes once, in the info icon of the first chart (Ernesto, 14-dic-2026: no explanatory text on screen).
                        if (note && index == 0) InfoTip(stringResource(Res.string.rounds_cumulative_note), Modifier.padding(start = 4.dp))
                    }
                    // «Avg.» before the value, so the number says what it is (Ernesto, 15-dic-2026).
                    Text(
                        stringResource(Res.string.rounds_value_avg),
                        Modifier.padding(start = MtsTheme.spacing.sm, end = MtsTheme.spacing.xs),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(shown?.let(formats[index]) ?: "—", style = MaterialTheme.typography.labelLarge.inTextFont().emphasized())
                }
                RoundLineChart(
                    names = names,
                    series = listOf(LineSeries(total, color), LineSeries(alone, color.copy(alpha = 0.4f), dotsOnly = true)),
                    minValue = minValues[index],
                    maxValue = max(top * 1.15, minValues[index] + 0.01),
                    selected = selected,
                    onSelect = onSelect,
                    format = formats[index],
                    height = 110.dp,
                    allValues = true,
                    tooltip = tooltips?.invoke(index),
                    endAt = endAt,
                )
            }
        }
    }
}

@Composable
private fun PlayerSkillCharts(names: List<String>, rounds: List<PlayerRound>, selected: Int, onSelect: (Int) -> Unit) = SkillCharts(
    names = names,
    lines = playerSkills.map { skill ->
        Triple(skill.title, { i: Int -> rounds[i].takeUnless { it.isEmpty }?.cumulative?.let(skill.read) }, { i: Int -> skill.read(rounds[i].round) })
    },
    minValues = playerSkills.map { it.minValue },
    formats = playerSkills.map { it.format },
    selected = selected,
    onSelect = onSelect,
    endAt = lastPlayed(rounds),
)

/**
 * The skills of a team: the lines and the dots add up the tables of all its players, and the tooltip of the selected
 * round gives the value of each player up to that round.
 */
@Composable
private fun TeamSkillCharts(
    names: List<String>,
    rounds: List<PlayerRound>,
    members: List<Pair<String, List<PlayerRound>>>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val title = stringResource(Res.string.rounds_round_n, rounds[selected].roundId)
    SkillCharts(
        names = names,
        lines = playerSkills.map { skill ->
            Triple(skill.title, { i: Int -> rounds[i].takeUnless { it.isEmpty }?.cumulative?.let(skill.read) }, { i: Int -> skill.read(rounds[i].round) })
        },
        minValues = playerSkills.map { it.minValue },
        formats = playerSkills.map { it.format },
        selected = selected,
        onSelect = onSelect,
        endAt = lastPlayed(rounds),
        tooltips = { line ->
            val skill = playerSkills[line]
            if (rounds[selected].isEmpty) {
                null
            } else {
                (listOf(title) + members.map { (name, memberRounds) -> "$name: " + (memberRounds.getOrNull(selected)?.cumulative?.let(skill.read)?.let(skill.format) ?: "—") })
                    .joinToString("\n")
            }
        },
    )
}

/** The place in the ranking at the end of each round. The first place is at the top. */
@Composable
private fun PlaceView(
    names: List<String>,
    roundIds: List<Int>,
    places: Map<Int, Int>,
    of: Int,
    /** The table points of each round, or null for a round without tables. */
    points: List<Double?>,
    selected: Int,
    /** More lines for the tooltip of the selected round, such as the points of each player of a team. */
    extra: List<String> = emptyList(),
    height: Dp = 180.dp,
    onSelect: (Int) -> Unit,
) {
    val values = roundIds.mapIndexed { index, id -> if (points[index] != null) places[id]?.toDouble() else null }
    val place = values.getOrNull(selected)
    val tip = if (place == null) {
        stringResource(Res.string.rounds_empty_detail, roundIds[selected])
    } else {
        stringResource(Res.string.rounds_place_points_detail, roundIds[selected], place.roundToInt(), of, formatPoints(points[selected] ?: 0.0))
            .let { if (extra.isEmpty()) it else (it.split(" · ") + extra).joinToString("\n") }
    }
    RoundLineChart(
        names = names,
        series = listOf(LineSeries(values, MaterialTheme.colorScheme.primary)),
        minValue = 1.0,
        maxValue = of.coerceAtLeast(2).toDouble(),
        selected = selected,
        onSelect = onSelect,
        inverted = true,
        format = { "#${it.roundToInt()}" },
        tooltip = tip,
        height = height,
        endAt = points.indexOfLast { it != null }.coerceAtLeast(0),
    )
}

/**
 * The "By round" card of a player in one tournament. [places] gives the place in the ranking at the end of each round,
 * out of [playerCount]. Without it the card has no ranking view.
 */
@Composable
fun PlayerRoundsCard(
    rounds: List<PlayerRound>,
    places: Map<Int, Int>?,
    playerCount: Int,
    modifier: Modifier = Modifier,
) {
    if (rounds.isEmpty()) return
    val views = listOfNotNull(RoundView.PLACE.takeIf { !places.isNullOrEmpty() }, RoundView.POINTS, RoundView.SKILLS, RoundView.HANDS)
    var selected by remember(rounds.size) { mutableStateOf(lastPlayed(rounds)) }
    val names = roundNames(rounds.map { it.roundId })
    RoundsCardFrame(views, modifier, endsWithChart = setOf(RoundView.PLACE, RoundView.POINTS, RoundView.SKILLS)) { view ->
        when (view) {
            RoundView.PLACE -> PlaceView(names, rounds.map { it.roundId }, places.orEmpty(), playerCount, rounds.map { round -> round.round.totalPoints.takeIf { !round.isEmpty } }, selected) { selected = it }
            RoundView.POINTS -> {
                val round = rounds[selected]
                val result = round.round.results.firstOrNull()
                val tip = if (result == null) {
                    stringResource(Res.string.rounds_empty_detail, round.roundId)
                } else {
                    stringResource(Res.string.rounds_points_detail, round.roundId, result.tableId, result.position, formatPoints(result.points), result.score)
                }
                RoundBarChart(
                    names = names,
                    bars = rounds.map { round -> round.round.results.map { BarPart(it.score.toDouble(), positionColor(it.position)) } },
                    labels = rounds.map { round -> round.round.results.takeIf { it.isNotEmpty() }?.sumOf { it.score }?.toString() },
                    selected = selected,
                    onSelect = { selected = it },
                    tooltip = tip,
                    endAt = lastPlayed(rounds),
                )
            }
            RoundView.SKILLS -> PlayerSkillCharts(names, rounds, selected) { selected = it }
            else -> PlayerHandsView(names, rounds, selected) { selected = it }
        }
    }
}

/**
 * The hands of the player, or of all the players of a team, in every round, one small ring for each round, all in a row that scrolls sideways when it
 * does not fit: won by discard or by self-draw, deal-ins, lost to a self-draw, won by a third player, and drawn.
 * A tap on a ring selects its round, and the legend under the row gives the counts and the shares of that round.
 */
@Composable
private fun PlayerHandsView(
    names: List<String>,
    rounds: List<PlayerRound>,
    selected: Int,
    /** The players of a team. With them, each line of the legend says how many hands of it each player had. */
    members: List<Pair<String, List<PlayerRound>>> = emptyList(),
    onSelect: (Int) -> Unit,
) {
    val c = MtsTheme.colors.outcomes
    fun parts(s: PlayerStatistics) = listOf(
        Triple(Res.string.outcome_by_discard, s.winsByDiscard, c.wonByDiscard),
        Triple(Res.string.outcome_by_self_draw, s.selfDraws, c.wonBySelfDraw),
        Triple(Res.string.outcome_by_discard_deal_in, s.dealIns, c.lostByDealIn),
        Triple(Res.string.outcome_lost_to_self_draw, s.lostToSelfDraws, c.lostToSelfDraw),
        Triple(Res.string.outcome_third_player_win, s.otherWins, c.neutralOtherWin),
        Triple(Res.string.outcome_hands_drawn, s.drawnHands, c.neutralDrawn),
    )
    val scroll = rememberScrollState()
    // Like the charts, the last round played is the last one in view: the rounds with data show, the empty ones wait
    // on the right (Ernesto, 15-dic-2026).
    val current = lastPlayed(rounds)
    var currentEnd by remember { mutableStateOf<Int?>(null) }
    ScrollEndAt(scroll, current to rounds.size) { currentEnd }
    Row(Modifier.fillMaxWidth().horizontalScrollWithIndicators(scroll), horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
        rounds.forEachIndexed { index, round ->
            val highlight = if (index == selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent
            Column(
                Modifier
                    .then(if (index == current) Modifier.onPlaced { currentEnd = (it.positionInParent().x + it.size.width).roundToInt() } else Modifier)
                    .clip(MaterialTheme.shapes.medium).background(highlight).clickable { onSelect(index) }.padding(MtsTheme.spacing.xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
            ) {
                val s = round.round
                SectorChart(
                    inner = parts(s).map { Slice(it.second, it.third) },
                    outer = null,
                    size = 56.dp,
                    thickness = 0.3f,
                )
                Text(
                    names[index],
                    style = MaterialTheme.typography.labelMedium.emphasizedIf(index == selected),
                    color = if (index == selected) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val round = rounds[selected]
    val s = round.round
    if (round.isEmpty || s.handsPlayed == 0) {
        Text(
            if (round.isEmpty) stringResource(Res.string.rounds_empty_detail, round.roundId) else stringResource(Res.string.stats_hand_stats_missing),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        return
    }
    // A bit more room over and under the title of the round, between the rings and the legend (Ernesto, 15-dic-2026).
    Text(
        stringResource(Res.string.rounds_hands_of_round, round.roundId, s.handsPlayed),
        Modifier.padding(vertical = MtsTheme.spacing.sm),
        style = MaterialTheme.typography.labelLarge.emphasized(),
    )
    val memberParts = members.map { (name, memberRounds) -> name to memberRounds.getOrNull(selected)?.round?.let { parts(it) } }
    // The legend has the totals. For a team, a touch on a line, or the mouse over it, shows how many each player had.
    parts(s).forEachIndexed { index, (label, value, color) ->
        val row = @Composable { LegendRow(color, stringResource(label), "$value · ${(100.0 * value / s.handsPlayed).roundToInt()}%") }
        if (memberParts.isEmpty()) {
            row()
        } else {
            AppTooltipBox(memberParts.joinToString("\n") { (name, p) -> "$name: ${p?.get(index)?.second ?: "—"}" }) { row() }
        }
    }
}

/** The narrowest column of a view of a card. */
private val SectionMinWidth = 340.dp

/** The room between the columns of a wide screen, so the lines of their titles do not run into each other (Ernesto, 15-dic-2026). */
private val ColumnsGap = 48.dp

/** From this width a card puts its views in two columns or more. */
private val TwoColumnsWidth = SectionMinWidth * 2 + ColumnsGap

/** The charts of a team are taller, so their tooltips with a line for each player leave the bars in sight. */
private val TeamChartHeight = 240.dp

/**
 * The "By round" card of a team. [rounds] has the tables of all its players. [members] gives each player with its own
 * rounds. [places] gives the place of the team at the end of each round, out of [teamCount].
 */
@Composable
fun TeamRoundsCard(
    rounds: List<PlayerRound>,
    members: List<Pair<String, List<PlayerRound>>>,
    places: Map<Int, Int>?,
    teamCount: Int,
    modifier: Modifier = Modifier,
    /** The explanation of the card, in the info icon of its title. */
    info: String? = null,
) {
    if (rounds.isEmpty()) return
    val views = listOfNotNull(RoundView.PLACE.takeIf { !places.isNullOrEmpty() }, RoundView.POINTS, RoundView.SKILLS, RoundView.HANDS)
    var selected by remember(rounds.size) { mutableStateOf(lastPlayed(rounds)) }
    val names = roundNames(rounds.map { it.roundId })
    val colors = MtsTheme.colors.teamMembers
    RoundsCardFrame(views, modifier, info, endsWithChart = setOf(RoundView.SKILLS)) { view ->
        when (view) {
            RoundView.PLACE -> {
                val pointsLines = members.map { (name, memberRounds) ->
                    val r = memberRounds.getOrNull(selected)?.round?.takeIf { it.results.isNotEmpty() }
                    stringResource(Res.string.rounds_member_points, name, r?.let { formatPoints(it.totalPoints) } ?: "—")
                }
                PlaceView(
                    names,
                    rounds.map { it.roundId },
                    places.orEmpty(),
                    teamCount,
                    rounds.map { round -> round.round.totalPoints.takeIf { !round.isEmpty } },
                    selected,
                    extra = pointsLines,
                    height = TeamChartHeight / 2,
                ) { selected = it }
            }
            RoundView.POINTS -> {
                val round = rounds[selected]
                val memberLines = members.map { (name, memberRounds) ->
                    val result = memberRounds.getOrNull(selected)?.round?.results?.firstOrNull()
                    if (result == null) {
                        "$name: —"
                    } else {
                        stringResource(Res.string.rounds_member_result, name, result.position, formatPoints(result.points), result.score)
                    }
                }
                val tip = if (round.isEmpty) {
                    stringResource(Res.string.rounds_empty_detail, round.roundId)
                } else {
                    (
                        listOf(stringResource(Res.string.rounds_team_score_detail, round.roundId, formatPoints(round.round.totalPoints), round.round.totalScore)).flatMap { it.split(" · ") } +
                            memberLines
                        ).joinToString("\n")
                }
                RoundBarChart(
                    names = names,
                    bars = rounds.indices.map { index ->
                        members.mapIndexed { m, (_, memberRounds) -> BarPart((memberRounds.getOrNull(index)?.round?.totalScore ?: 0).toDouble(), colors[m % colors.size]) }
                    },
                    labels = rounds.map { round -> round.round.results.takeIf { it.isNotEmpty() }?.let { round.round.totalScore.toString() } },
                    selected = selected,
                    onSelect = { selected = it },
                    tooltip = tip,
                    height = TeamChartHeight,
                    endAt = lastPlayed(rounds),
                )
                members.forEachIndexed { m, (name, memberRounds) ->
                    LegendRow(colors[m % colors.size], name, memberRounds.getOrNull(selected)?.round?.takeIf { it.results.isNotEmpty() }?.totalScore?.toString() ?: "—")
                }
            }
            RoundView.SKILLS -> TeamSkillCharts(names, rounds, members, selected) { selected = it }
            else -> PlayerHandsView(names, rounds, selected, members) { selected = it }
        }
    }
}
