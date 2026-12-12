package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Buttons side by side, centered, while they fit whole; one under the other, centered, when they do not (big text or a
 * long language: «TERMINER LE TOUR» at 200 % went letter by letter in a plain Row). Unlike a FlowRow, it reports its
 * real height as intrinsic height, so it can go inside layouts that measure with intrinsics.
 */
@Composable
fun RowOrStack(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable () -> Unit,
) {
    val gap = with(LocalDensity.current) { spacing.roundToPx() }
    Layout(content = content, modifier = modifier, measurePolicy = RowOrStackPolicy(gap))
}

private class RowOrStackPolicy(private val gap: Int) : MeasurePolicy {
    private fun fits(measurables: List<IntrinsicMeasurable>, width: Int): Boolean = width == Constraints.Infinity || rowWidth(measurables) <= width

    private fun rowWidth(measurables: List<IntrinsicMeasurable>): Int = measurables.sumOf { it.maxIntrinsicWidth(Constraints.Infinity) } + gap * (measurables.size - 1).coerceAtLeast(0)

    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val inRow = fits(measurables, constraints.maxWidth)
        val placeables = if (inRow) {
            measurables.map { it.measure(Constraints(maxWidth = it.maxIntrinsicWidth(Constraints.Infinity))) }
        } else {
            measurables.map { it.measure(Constraints(maxWidth = constraints.maxWidth)) }
        }
        val contentWidth = if (inRow) placeables.sumOf { it.width } + gap * (placeables.size - 1).coerceAtLeast(0) else placeables.maxOfOrNull { it.width } ?: 0
        val contentHeight = if (inRow) placeables.maxOfOrNull { it.height } ?: 0 else placeables.sumOf { it.height } + gap * (placeables.size - 1).coerceAtLeast(0)
        val width = (if (constraints.hasBoundedWidth) constraints.maxWidth else contentWidth).coerceAtLeast(constraints.minWidth)
        val height = contentHeight.coerceIn(constraints.minHeight, constraints.maxHeight)
        return layout(width, height) {
            if (inRow) {
                var x = (width - contentWidth) / 2
                placeables.forEach {
                    it.place(x, (height - it.height) / 2)
                    x += it.width + gap
                }
            } else {
                var y = 0
                placeables.forEach {
                    it.place((width - it.width) / 2, y)
                    y += it.height + gap
                }
            }
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = if (fits(measurables, width)) {
        measurables.maxOfOrNull { it.maxIntrinsicHeight(it.maxIntrinsicWidth(Constraints.Infinity)) } ?: 0
    } else {
        measurables.sumOf { it.maxIntrinsicHeight(width) } + gap * (measurables.size - 1).coerceAtLeast(0)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = rowWidth(measurables)

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = measurables.maxOfOrNull { it.minIntrinsicWidth(height) } ?: 0
}
