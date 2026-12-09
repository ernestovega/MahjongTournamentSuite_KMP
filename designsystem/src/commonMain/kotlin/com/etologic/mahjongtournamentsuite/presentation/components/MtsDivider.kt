package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * The divider of the suite: a fine line that fades toward its ends, with a small green diamond and two dots in the middle
 * (Ernesto, 2026-12-06, "me encanta"). Use it instead of the Material `HorizontalDivider`: `DesignSystemConventionTest`
 * fails otherwise.
 *
 * [color] is the color of the line; the diamond is always the brand green.
 */
@Composable
fun MtsDivider(
    modifier: Modifier = Modifier,
    color: Color = MtsDividerDefaults.lineColor(),
) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(MtsDividerDefaults.Height)) {
        val dp = 1.dp.toPx()
        val width = size.width
        val y = size.height / 2
        val middle = width / 2
        val gap = 7 * dp
        val half = 3.2f * dp
        val left = Brush.horizontalGradient(0f to Color.Transparent, 1f to color, startX = 0f, endX = middle - gap)
        val right = Brush.horizontalGradient(0f to color, 1f to Color.Transparent, startX = middle + gap, endX = width)
        drawLine(left, Offset(0f, y), Offset(middle - gap, y), dp)
        drawLine(right, Offset(middle + gap, y), Offset(width, y), dp)
        rotate(45f, Offset(middle, y)) {
            drawRect(accent, Offset(middle - half, y - half), Size(2 * half, 2 * half))
        }
        val dot = accent.copy(alpha = 0.6f)
        drawCircle(dot, 1.2f * dp, Offset(middle - gap - 3 * dp, y))
        drawCircle(dot, 1.2f * dp, Offset(middle + gap + 3 * dp, y))
    }
}

/** The values of [MtsDivider]. */
object MtsDividerDefaults {
    /** The height of the divider: the diamond fits in it. */
    val Height = 9.dp

    /** The line: the outline of the theme, a bit see-through (more opaque in the dark theme, where it is harder to see). */
    @Composable
    fun lineColor(): Color = MaterialTheme.colorScheme.outline.copy(alpha = if (MtsTheme.colors.tileBody.isSpecified()) 0.6f else 0.75f)
}

private fun Color.isSpecified(): Boolean = this != Color.Unspecified
