package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import kotlin.math.max
import kotlin.math.min

/**
 * Puts the cells in a grid. All cells have the same width, and the cells of a row have the same height.
 * The grid uses one row when all cells fit with [minCellWidth]. If not, it adds rows with the same columns.
 * The cells never grow wider than [maxCellWidth]. The grid sits in the middle of the available width.
 * Both widths grow with the user's text, so a big text gets fewer and wider cells instead of a word cut in two or a
 * smaller text (Ernesto, 2026-12-06).
 */
@Composable
fun StatGrid(
    modifier: Modifier = Modifier,
    minCellWidth: Dp = 140.dp,
    maxCellWidth: Dp = 240.dp,
    gap: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    val minCell = minCellWidth.withTextScale()
    val maxCell = maxCellWidth.withTextScale()
    Layout(content, modifier) { measurables, constraints ->
        val count = measurables.size
        if (count == 0) return@Layout layout(0, 0) {}
        val gapPx = gap.roundToPx()
        val available = if (constraints.hasBoundedWidth) constraints.maxWidth else count * maxCell.roundToPx() + (count - 1) * gapPx
        val columns = ((available + gapPx) / (minCell.roundToPx() + gapPx)).coerceIn(1, count)
        val cellWidth = min((available - gapPx * (columns - 1)) / columns, maxCell.roundToPx())
        val rows = measurables.chunked(columns)
        val rowHeights = rows.map { row -> row.maxOf { it.maxIntrinsicHeight(cellWidth) } }
        val placeables = rows.mapIndexed { index, row ->
            row.map { it.measure(Constraints.fixed(cellWidth, rowHeights[index])) }
        }
        val gridWidth = columns * cellWidth + (columns - 1) * gapPx
        val width = if (constraints.hasBoundedWidth) max(constraints.minWidth, available) else gridWidth
        val height = rowHeights.sum() + (rows.size - 1) * gapPx
        layout(width, height) {
            val left = (width - gridWidth) / 2
            var y = 0
            placeables.forEachIndexed { index, row ->
                row.forEachIndexed { column, placeable -> placeable.placeRelative(left + column * (cellWidth + gapPx), y) }
                y += rowHeights[index] + gapPx
            }
        }
    }
}
