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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * The divider of the suite between the items of a list, the rows of a table, the entries of a menu or the lines of a
 * card: one continuous fine line that fades only at its two ends (Ernesto, 2026-12-12: the diamond is not for lists).
 * Use it instead of the Material `HorizontalDivider`: `DesignSystemConventionTest` fails otherwise.
 *
 * To part two sections of a screen, a card or a dialog, use [MtsSectionDivider], the one with the diamond.
 */
@Composable
fun MtsDivider(
    modifier: Modifier = Modifier,
    color: Color = MtsDividerDefaults.lineColor(),
) {
    Canvas(modifier.fillMaxWidth().height(MtsDividerDefaults.LineHeight).semantics { this[MtsSeparator] = Unit }) {
        val dp = 1.dp.toPx()
        val y = size.height / 2
        val fade = MtsDividerDefaults.LineFade
        drawLine(
            Brush.horizontalGradient(0f to Color.Transparent, fade to color, 1f - fade to color, 1f to Color.Transparent),
            Offset(0f, y),
            Offset(size.width, y),
            dp,
        )
    }
}

/**
 * The divider between two sections, where it is decoration: a fine line that fades toward its ends, with a small green
 * diamond and two dots in the middle (Ernesto, 2026-12-06, "me encanta"; 2026-12-12: only between sections, never
 * between the items of a list, which use [MtsDivider]).
 *
 * [color] is the color of the line; the diamond is always the brand green.
 */
@Composable
fun MtsSectionDivider(
    modifier: Modifier = Modifier,
    color: Color = MtsDividerDefaults.lineColor(),
) {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(modifier.fillMaxWidth().height(MtsDividerDefaults.Height).semantics { this[MtsSeparator] = Unit }) {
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

/**
 * Marks [MtsDivider] and [MtsSectionDivider], so the UX audit of the screenshots finds them and checks that the space
 * above each one is the same as the space below (Ernesto, 14-dic-2026: always symmetric).
 */
val MtsSeparator = SemanticsPropertyKey<Unit>("MtsSeparator")

/**
 * Marks a floating button, which floats over the content: the UX audit does not judge the space around a separator
 * that it covers (17-dic-2026).
 */
val MtsFloating = SemanticsPropertyKey<Unit>("MtsFloating")

/** The values of [MtsDivider] and [MtsSectionDivider]. */
object MtsDividerDefaults {
    /** The height of the section divider: the diamond fits in it. */
    val Height = 9.dp

    /** The height of the list divider: only the line, as the Material divider it replaces. */
    val LineHeight = 1.dp

    /** The share of the width at each end of the list divider where the line fades in and out. */
    const val LineFade = 0.12f

    /** The line: the outline of the theme, a bit see-through (more opaque in the dark theme, where it is harder to see). */
    @Composable
    fun lineColor(): Color = MaterialTheme.colorScheme.outline.copy(alpha = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) 0.75f else 0.6f)
}
