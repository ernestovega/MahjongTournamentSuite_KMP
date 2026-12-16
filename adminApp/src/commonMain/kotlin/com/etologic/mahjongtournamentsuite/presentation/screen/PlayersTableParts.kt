package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollEndAt
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.chipCaption
import com.etologic.mahjongtournamentsuite.presentation.theme.chipNumber
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.no_player_photo
import mahjongtournamentsuite.adminapp.generated.resources.photo_of
import mahjongtournamentsuite.adminapp.generated.resources.round
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.table_notice_where
import mahjongtournamentsuite.adminapp.generated.resources.tables
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

internal val TournamentPlayerPhotoSize = 40.dp

// The widths of the name and the team when there is room. The space left over stays before the menu.

// The photo column of a phone. The tables title below it takes the same width.
internal val TournamentPlayerCompactLeadingWidth = 44.dp

/** [TournamentPlayerCompactLeadingWidth] with room for the photo grown with the letters. */
@Composable
internal fun tournamentPlayerLeadingWidth(): Dp = TournamentPlayerCompactLeadingWidth + TournamentPlayerPhotoSize.photoWithTextScale() - TournamentPlayerPhotoSize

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

/**
 * The width of the strip of tables of [rounds] rounds, to know whether it fits beside the name. The cells grow with the
 * user's [fontScale], so the round and the table are never cut with a big text (Ernesto, 2026-12-12).
 */
internal fun playerRoundsStripWidth(rounds: Int, fontScale: Float = 1f): Dp = RoundCellWidth * fontScale.coerceAtLeast(1f) * rounds + RoundCellGap * (rounds - 1).coerceAtLeast(0)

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
    // The round in play is the last cell in view: the rounds played show on its left, the ones to play wait on the
    // right (Ernesto, 15-dic-2026).
    var currentEnd by remember { mutableStateOf<Int?>(null) }
    if (currentRound in rounds) ScrollEndAt(scrollState, currentRound to rounds.size) { currentEnd }
    Row(
        modifier = modifier.testTag(PlayerRoundTablesTag).horizontalScrollWithIndicators(scrollState),
        horizontalArrangement = Arrangement.spacedBy(RoundCellGap),
    ) {
        rounds.forEach { round ->
            PlayerRoundCell(
                round,
                byRound[round],
                now = round == currentRound,
                modifier = if (round == currentRound) Modifier.onPlaced { currentEnd = (it.positionInParent().x + it.size.width).roundToInt() } else Modifier,
            )
        }
    }
}

@Composable
private fun PlayerRoundCell(round: Int, roundTable: PlayerRoundTable?, now: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val pending = roundTable == null || (!now && roundTable.state == RoundTableState.PENDING)
    val description = roundTable?.let { stringResource(Res.string.table_notice_where, round, it.tableId) } ?: stringResource(Res.string.round_n, round)
    RoundTableChip(
        caption = "R$round",
        table = roundTable?.tableId?.toString() ?: "—",
        now = now,
        pending = pending,
        // As big as the text needs: the cells grow with the font, never the font shrinks (Ernesto, 2026-12-12).
        modifier = modifier
            .widthIn(min = RoundCellWidth.withTextScale())
            .heightIn(min = RoundCellHeight.withTextScale())
            .clearAndSetSemantics { contentDescription = description },
    )
}

/**
 * The chip of the table of a round: a small caption over the number of the table. The one chip of the strips of the
 * Players list and of the history of the player panel. The round in play is green; on a row that is already green
 * ([onSelection]) it is white instead. A round still to be drawn has only a thin border.
 */
@Composable
internal fun RoundTableChip(caption: String, table: String, now: Boolean, pending: Boolean, modifier: Modifier = Modifier, onSelection: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val container = when {
        now && onSelection -> Color.White
        now -> MtsTheme.colors.selection
        pending -> Color.Transparent
        else -> colors.surfaceContainerHighest
    }
    val content = when {
        now && onSelection -> Color.Black
        now -> colors.onPrimary
        pending -> colors.onSurfaceVariant
        else -> colors.onSurface
    }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
        contentColor = content,
        border = if (pending) BorderStroke(1.dp, colors.outlineVariant) else null,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                caption,
                style = MtsTheme.typography.chipCaption,
                color = if (now) content else colors.onSurfaceVariant,
                maxLines = 1,
            )
            Text(table, style = MtsTheme.typography.chipNumber.emphasizedIf(!pending), maxLines = 1)
        }
    }
}

/** Test tag of each player's strip of tables. */
internal const val PlayerRoundTablesTag = "playerRoundTables"
private val RoundCellWidth = 38.dp
private val RoundCellHeight = 42.dp
private val RoundCellGap = 4.dp

internal val TournamentPlayerActionColumnWidth = 112.dp

@Composable
internal fun TournamentPlayerHeader(
    text: String,
    modifier: Modifier,
    textAlign: TextAlign = TextAlign.Center,
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge.emphasized(),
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
