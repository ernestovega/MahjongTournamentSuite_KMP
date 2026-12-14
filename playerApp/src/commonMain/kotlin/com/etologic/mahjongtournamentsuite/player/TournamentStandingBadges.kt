package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.usecase.Standing
import com.etologic.mahjongtournamentsuite.presentation.components.AppTooltipBox
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.util.formatPoints
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.icon_chicken_mono
import mahjongtournamentsuite.playerapp.generated.resources.standing_chicken_hands
import mahjongtournamentsuite.playerapp.generated.resources.standing_hand_value
import mahjongtournamentsuite.playerapp.generated.resources.standing_place
import mahjongtournamentsuite.playerapp.generated.resources.standing_place_of_best_hands
import mahjongtournamentsuite.playerapp.generated.resources.standing_place_of_chicken
import mahjongtournamentsuite.playerapp.generated.resources.standing_place_of_players
import mahjongtournamentsuite.playerapp.generated.resources.standing_place_of_teams
import mahjongtournamentsuite.playerapp.generated.resources.standing_points
import mahjongtournamentsuite.playerapp.generated.resources.standing_score
import mahjongtournamentsuite.playerapp.generated.resources.standing_show_details
import mahjongtournamentsuite.playerapp.generated.resources.standing_title_best_hand
import mahjongtournamentsuite.playerapp.generated.resources.standing_title_chicken
import mahjongtournamentsuite.playerapp.generated.resources.standing_title_ranking
import mahjongtournamentsuite.playerapp.generated.resources.standing_title_team
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The places of the player in a tournament, as the list of tournaments shows them.
 * - [position]: the place in the ranking, of [of] players, with [points] and [score].
 * - [teamRank]: the place of the team, of [teamOf] teams, with [teamPoints]. Only in a tournament with teams.
 * - [bestHandRank]: the place of the best hand ([bestHand] points) among [bestHandOf] best hands.
 * - [chickenRank]: the place by chicken hands ([chickenHands]) among the [chickenOf] players with a chicken hand.
 * A count of 0 means that the server did not send it. The hand places show only when the tournament is over.
 */
internal data class TournamentStanding(
    val position: Int,
    val of: Int = 0,
    val points: Double = 0.0,
    val score: Int = 0,
    val teamRank: Int? = null,
    val teamOf: Int? = null,
    val teamPoints: Double? = null,
    val chickenRank: Int? = null,
    val chickenHands: Int = 0,
    val chickenOf: Int = 0,
    val bestHandRank: Int? = null,
    val bestHand: Int = 0,
    val bestHandOf: Int = 0,
)

/**
 * What the list shows for [place]. The team place shows in a tournament with teams. The places of the hands show only
 * when the tournament is over and the tournament counts them.
 */
internal fun tournamentStandingOf(
    place: Standing,
    isTeams: Boolean,
    finished: Boolean,
    countsChickenHands: Boolean,
    countsBestHands: Boolean,
): TournamentStanding {
    val chicken = finished && countsChickenHands && place.chickenRank != null
    val best = finished && countsBestHands && place.bestHandRank != null
    return TournamentStanding(
        position = place.rank,
        of = place.of,
        points = place.points,
        score = place.score,
        teamRank = place.teamRank.takeIf { isTeams },
        teamOf = place.teamOf.takeIf { isTeams },
        teamPoints = place.teamPoints.takeIf { isTeams },
        chickenRank = place.chickenRank.takeIf { chicken },
        chickenHands = if (chicken) place.chickenHands else 0,
        chickenOf = if (chicken) place.chickenOf else 0,
        bestHandRank = place.bestHandRank.takeIf { best },
        bestHand = if (best) place.bestHand else 0,
        bestHandOf = if (best) place.bestHandOf else 0,
    )
}

/** The color of a place: gold, silver and bronze for the first three, the color of the text for the others. */
@Composable
internal fun standingColor(rank: Int): Color = MtsTheme.colors.position(rank, MaterialTheme.colorScheme.onSurface)

/**
 * The places of the player side by side: the ranking, the team, the best hand and the chicken hands (Ernesto,
 * 13-dic-2026: one under the other made no sense). Each has the place and the icon of the stat in the color of the
 * place, and the tooltip says the details. When they do not fit one line they go on to the next.
 */
@Composable
internal fun StandingBadges(standing: TournamentStanding, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        StandingLine(
            icon = rememberVectorPainter(Icons.Default.Leaderboard),
            rank = standing.position,
            title = Res.string.standing_title_ranking,
            details = listOf(
                placeLine(standing.position, standing.of, Res.string.standing_place_of_players),
                stringResource(Res.string.standing_points, formatPoints(standing.points)),
                stringResource(Res.string.standing_score, standing.score),
            ),
        )
        standing.teamRank?.let { rank ->
            StandingLine(
                icon = rememberVectorPainter(Icons.Default.Groups),
                rank = rank,
                title = Res.string.standing_title_team,
                separated = true,
                details = listOfNotNull(
                    placeLine(rank, standing.teamOf ?: 0, Res.string.standing_place_of_teams),
                    standing.teamPoints?.let { stringResource(Res.string.standing_points, formatPoints(it)) },
                ),
            )
        }
        standing.bestHandRank?.let { rank ->
            StandingLine(
                // The same raised hand as BestHandIcon, the best hand everywhere in the apps.
                icon = rememberVectorPainter(Icons.Default.PanTool),
                rank = rank,
                title = Res.string.standing_title_best_hand,
                separated = true,
                details = listOfNotNull(
                    placeLine(rank, standing.bestHandOf, Res.string.standing_place_of_best_hands),
                    standing.bestHand.takeIf { it > 0 }?.let { stringResource(Res.string.standing_hand_value, it) },
                ),
            )
        }
        standing.chickenRank?.let { rank ->
            StandingLine(
                icon = painterResource(Res.drawable.icon_chicken_mono),
                rank = rank,
                title = Res.string.standing_title_chicken,
                separated = true,
                details = listOfNotNull(
                    placeLine(rank, standing.chickenOf, Res.string.standing_place_of_chicken),
                    standing.chickenHands.takeIf { it > 0 }?.let { stringResource(Res.string.standing_chicken_hands, it) },
                ),
            )
        }
    }
}

/** "Place: 3 of 40 players", or "Place: 3" when the total is not known. */
@Composable
private fun placeLine(rank: Int, of: Int, withTotal: StringResource): String = if (of > 0) stringResource(withTotal, rank, of) else stringResource(Res.string.standing_place, rank)

@Composable
private fun StandingLine(icon: Painter, rank: Int, title: StringResource, details: List<String>, separated: Boolean = false) {
    // A " · " before every category but the first. It goes with its category, so a wrapped line never ends with it.
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        if (separated) Text("·", style = MaterialTheme.typography.titleSmall.inTextFont(), color = MaterialTheme.colorScheme.onSurfaceVariant)
        StandingAnchor(icon, rank, title, details)
    }
}

@Composable
private fun StandingAnchor(icon: Painter, rank: Int, title: StringResource, details: List<String>) {
    val name = stringResource(title)
    // The title is the first line of the tooltip. The details are bullets, one on each line.
    val tooltip = (listOf(name) + details).joinToString("\n")
    // The whole line (number and icon) is the anchor of the tooltip. A tap shows it and does not reach the card, so it
    // does not open the tournament.
    AppTooltipBox(tooltip, alignEnd = true) {
        Row(
            Modifier.clip(MaterialTheme.shapes.small).clickable(onClickLabel = stringResource(Res.string.standing_show_details)) { toggleTooltip() }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // The number is at the left, so the icons stay aligned whatever the number of digits.
            val style = MaterialTheme.typography.titleSmall.inTextFont().emphasized()
            Text("$rank", style = style, color = MaterialTheme.colorScheme.onSurface)
            Icon(icon, contentDescription = name, Modifier.size(standingIconSize(style)), tint = standingColor(rank))
        }
    }
}

/**
 * The icon of a category is as tall as the letters of its number: 20 dp at 100 %, and at big letters just above the
 * size of the font, so the four categories and their separators fit in one line at 200 % (Ernesto, 14-dic-2026).
 */
@Composable
private fun standingIconSize(style: TextStyle): Dp = with(LocalDensity.current) { maxOf(20.dp, style.fontSize.toDp() * STANDING_ICON_TO_FONT) }

/** How much taller than the size of its font the icon of a category is. */
private const val STANDING_ICON_TO_FONT = 1.15f
