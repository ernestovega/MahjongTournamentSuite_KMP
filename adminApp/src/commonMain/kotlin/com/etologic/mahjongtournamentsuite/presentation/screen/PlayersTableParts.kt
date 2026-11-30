package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.no_player_photo
import mahjongtournamentsuite.adminapp.generated.resources.photo_of
import mahjongtournamentsuite.adminapp.generated.resources.round
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.table_notice_where
import mahjongtournamentsuite.adminapp.generated.resources.tables
import org.jetbrains.compose.resources.stringResource

internal val TournamentPlayerPhotoSize = 40.dp
internal val TournamentPlayerPhotoColumnWidth = 48.dp
internal val TournamentPlayerCountryColumnWidth = 64.dp
internal val TournamentPlayerIdColumnWidth = 48.dp
internal val TournamentPlayerEmaColumnWidth = 96.dp

// The widths of the name and the team when there is room. The space left over stays before the menu.
private val TournamentPlayerNameMaxWidth = 300.dp
private val TournamentPlayerTeamColumnWidth = 180.dp

/**
 * Inside the row of the name and the team: the same width in the header and in every row, so the columns line up.
 * Not filled: the fixed width, or less when the row is narrower. Never the width of the text.
 * On a narrow screen the name keeps two thirds of the room and the team one third.
 */
@Composable
internal fun RowScope.TournamentPlayerNameModifier(): Modifier = Modifier.weight(2f, fill = false).width(TournamentPlayerNameMaxWidth)

@Composable
internal fun RowScope.TournamentPlayerTeamModifier(): Modifier = Modifier.weight(1f, fill = false).width(TournamentPlayerTeamColumnWidth)

// The photo column of a phone. The tables title below it takes the same width.
internal val TournamentPlayerCompactLeadingWidth = 44.dp

/** How far a table of a round has gone. */
internal enum class RoundTableState { DONE, IN_PLAY, PENDING }

/**
 * One round and the table where a player sits in it: the seat (0 East, 1 South, 2 West, 3 North, the order of the
 * players of the table), the other three players of the table and how far the table has gone.
 */
internal data class PlayerRoundTable(
    val roundId: Int,
    val tableId: Int,
    val seat: Int = 0,
    val rivalIds: List<Int> = emptyList(),
    val state: RoundTableState = RoundTableState.PENDING,
)

internal val TournamentTable.state: RoundTableState
    get() = when {
        isCompleted -> RoundTableState.DONE
        hasProgress -> RoundTableState.IN_PLAY
        else -> RoundTableState.PENDING
    }

/** Every player's table per round, in round order. A player has at most one table per round. */
internal fun roundTablesByPlayer(tables: List<TournamentTable>): Map<Int, List<PlayerRoundTable>> = tables
    .sortedWith(compareBy(TournamentTable::roundId, TournamentTable::tableId))
    .flatMap { table ->
        table.playerIds.mapIndexed { seat, playerId ->
            playerId to PlayerRoundTable(table.roundId, table.tableId, seat, table.playerIds.filter { it != playerId }, table.state)
        }
    }
    .groupBy(keySelector = { it.first }, valueTransform = { it.second })

/** The width of the strip of tables of [rounds] rounds, to know whether it fits beside the name. */
internal fun playerRoundsStripWidth(rounds: Int): Dp = RoundCellWidth * rounds + RoundCellGap * (rounds - 1).coerceAtLeast(0)

/**
 * The tables of a player, one cell per round of the tournament: the round on top and the table below. The round in
 * play is filled, the rounds still to play only have a border. A round without a table for the player shows a dash.
 * When the rounds do not fit, the strip scrolls sideways.
 */
@Composable
internal fun PlayerRoundsStrip(
    rounds: List<Int>,
    roundTables: List<PlayerRoundTable>,
    currentRound: Int?,
    modifier: Modifier = Modifier,
) {
    val byRound = roundTables.associateBy { it.roundId }
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier.testTag(PlayerRoundTablesTag).horizontalScrollWithIndicators(scrollState),
        horizontalArrangement = Arrangement.spacedBy(RoundCellGap),
    ) {
        rounds.forEach { round -> PlayerRoundCell(round, byRound[round], now = round == currentRound) }
    }
}

@Composable
private fun PlayerRoundCell(round: Int, roundTable: PlayerRoundTable?, now: Boolean) {
    val colors = MaterialTheme.colorScheme
    val pending = roundTable == null || (!now && roundTable.state == RoundTableState.PENDING)
    val container = when {
        now -> colors.primary
        pending -> Color.Transparent
        else -> colors.surfaceContainerHighest
    }
    val content = when {
        now -> colors.onPrimary
        pending -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    val description = roundTable?.let { stringResource(Res.string.table_notice_where, round, it.tableId) } ?: stringResource(Res.string.round_n, round)
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
        border = if (pending) BorderStroke(1.dp, colors.outlineVariant) else null,
        modifier = Modifier.size(RoundCellWidth, RoundCellHeight).clearAndSetSemantics { contentDescription = description },
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(
                "R$round",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                color = if (now) content else colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text(
                roundTable?.tableId?.toString() ?: "—",
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 18.sp,
                fontWeight = if (pending) FontWeight.Normal else FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/** Test tag of each player's strip of tables. */
internal const val PlayerRoundTablesTag = "playerRoundTables"
private val RoundCellWidth = 38.dp
private val RoundCellHeight = 42.dp
private val RoundCellGap = 4.dp

internal val TournamentPlayerActionColumnWidth = 112.dp
internal val AssignmentPhotoColumnWidth = 48.dp
internal val AssignmentCountryColumnWidth = 64.dp
internal val AssignmentEmaColumnWidth = 96.dp

@Composable
internal fun TournamentPlayerHeader(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = textAlign,
    )
}

@Composable
internal fun TournamentPlayerPhoto(
    photoUrl: String?,
    playerName: String,
    columnWidth: Dp,
    size: Dp = TournamentPlayerPhotoSize,
) {
    Box(
        modifier = Modifier.width(columnWidth).height(size),
        contentAlignment = Alignment.Center,
    ) {
        if (photoUrl.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = stringResource(Res.string.no_player_photo),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(size * 0.62f),
                )
            }
        } else {
            AsyncImage(
                model = photoUrl,
                contentDescription = stringResource(Res.string.photo_of, playerName),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size).clip(CircleShape),
            )
        }
    }
}
internal const val PlayersFoldTablesTag = "players-fold-tables"
