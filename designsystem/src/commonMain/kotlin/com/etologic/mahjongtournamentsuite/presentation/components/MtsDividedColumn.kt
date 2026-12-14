package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * A column whose children are parted by the line of [MtsDivider], in the middle of the [spacing] between them: the
 * questions of a form, each with its title and its field (Ernesto, 2026-12-14: "separa cada sub-sección con un
 * separador sin diamante"). A child with no height (a hidden one) takes no line.
 */
@Composable
fun MtsDividedColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = MtsTheme.spacing.lg,
    color: Color = MtsDividerDefaults.lineColor(),
    content: @Composable ColumnScope.() -> Unit,
) {
    val arrangement = remember(spacing) { DividedArrangement(spacing) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                val line = 1.dp.toPx()
                val fade = MtsDividerDefaults.LineFade
                val brush = Brush.horizontalGradient(0f to Color.Transparent, fade to color, 1f - fade to color, 1f to Color.Transparent)
                arrangement.lines.forEach { y -> drawLine(brush, Offset(0f, y), Offset(size.width, y), line) }
            },
        verticalArrangement = arrangement,
        content = content,
    )
}

/** Like `Arrangement.spacedBy`, but the gaps go only between children with height, and it keeps where their middles are. */
private class DividedArrangement(private val gap: Dp) : Arrangement.Vertical {
    var lines: List<Float> = emptyList()
        private set

    override val spacing: Dp get() = gap

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val gapPx = gap.roundToPx()
        val middles = mutableListOf<Float>()
        var y = 0
        var placedAny = false
        sizes.forEachIndexed { index, size ->
            if (size > 0 && placedAny) {
                middles += y + gapPx / 2f
                y += gapPx
            }
            outPositions[index] = y
            y += size
            if (size > 0) placedAny = true
        }
        lines = middles
    }
}
