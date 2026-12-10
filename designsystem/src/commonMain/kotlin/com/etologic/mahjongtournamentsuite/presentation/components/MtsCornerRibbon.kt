package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ribbon
import kotlin.math.sqrt

/** The letters of a ribbon grow with the system text up to this many times: bigger, the band would cover the card. */
private const val RibbonMaxTextScale = 1.2f

/** The width of the band beyond the height of its text: room for the lines along its edges and their diamonds. */
private val RibbonBandPadding = 13.dp

/** How far the ends of the ribbon stick out past the top and the right edges of the card. */
private val RibbonOverhang = 6.dp

@Composable
private fun ribbonTextStyle(): TextStyle {
    val base = MtsTheme.typography.ribbon
    val scale = LocalDensity.current.fontScale
    return if (scale > RibbonMaxTextScale) base.copy(fontSize = base.fontSize * (RibbonMaxTextScale / scale)) else base
}

/**
 * The side of the corner square that [MtsCornerRibbon] takes for [text]: the whole word fits on the band, also with big
 * letters. The content beside the ribbon keeps clear of about half of it: the first line 0.62 of it, the second 0.3.
 */
@Composable
fun mtsCornerRibbonSize(text: String): Dp {
    val measurer = rememberTextMeasurer()
    val style = ribbonTextStyle()
    val density = LocalDensity.current
    val label = remember(text) { text.uppercase() }
    val layout = remember(label, style, density) { measurer.measure(label, style, maxLines = 1, softWrap = false) }
    return with(density) {
        // The band crosses the corner square at 0.6 of its side, where it is about 0.8 of the side long.
        val needed = (layout.size.width.toDp() + 22.dp) / 0.8f + layout.size.height.toDp()
        maxOf(92.dp, needed)
    }
}

/**
 * How far from the right edge of the card the band of an [MtsCornerRibbon] with [text] reaches at [depth] below the top
 * edge of the card: a line of text that starts at that depth keeps clear of the band when it ends this far from the
 * right edge. Zero below the band.
 */
@Composable
fun mtsCornerRibbonReach(text: String, depth: Dp): Dp {
    val side = mtsCornerRibbonSize(text)
    val measurer = rememberTextMeasurer()
    val style = ribbonTextStyle()
    val density = LocalDensity.current
    val label = remember(text) { text.uppercase() }
    val height = remember(label, style, density) { with(density) { measurer.measure(label, style, maxLines = 1, softWrap = false).size.height.toDp() } }
    val half = (height + RibbonBandPadding) / sqrt(2f)
    return maxOf(0.dp, side * 0.6f + half - depth)
}

/**
 * A ribbon across the top right corner of a card, with [text] in white capitals on [color]: the mark of a tournament of
 * the user (Ernesto, 2026-12-06/07). Put it over the card, aligned `TopEnd` in a box of the size of the card
 * (`Modifier.matchParentSize()`): it never changes the size of the card. Its ends stick out a little past the top and the
 * right edges and fold behind the card (two darker triangles). It casts a soft shadow on the card and has two fine white
 * lines along its edges, drawn like [MtsDivider]: they fade out at the ends and have a diamond between two dots in the
 * middle (Ernesto, 10-dic-2026).
 */
@Composable
fun MtsCornerRibbon(text: String, color: Color, modifier: Modifier = Modifier) {
    val side = mtsCornerRibbonSize(text)
    val style = ribbonTextStyle()
    val fold = lerp(color, Color.Black, 0.5f)
    val measurer = rememberTextMeasurer()
    val label = remember(text) { text.uppercase() }
    val textLayout = remember(label, style) { measurer.measure(label, style.copy(color = Color.White), maxLines = 1, softWrap = false) }
    Box(
        modifier
            .offset(x = RibbonOverhang, y = -RibbonOverhang)
            .requiredSize(side + RibbonOverhang)
            .semantics { contentDescription = text },
    ) {
        Canvas(Modifier.matchParentSize()) {
            val over = RibbonOverhang.toPx()
            val c = 0.6f * side.toPx()
            val half = (textLayout.size.height + RibbonBandPadding.toPx()) / sqrt(2f)
            val right = size.width - over
            val top = over

            // A point at dx to the left of the right edge of the card and dy below its top edge.
            fun pt(dx: Float, dy: Float) = Offset(right - dx, top + dy)
            fun polygon(points: List<Offset>) = Path().apply {
                moveTo(points[0].x, points[0].y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
                close()
            }
            val band = polygon(listOf(pt(c - half + over, -over), pt(c + half + over, -over), pt(-over, c + half + over), pt(-over, c - half + over)))
            // The folds: the ends of the ribbon go round the edges, behind the card.
            drawPath(polygon(listOf(pt(c + half + over, -over), pt(c + half + over, 0f), pt(c + half, 0f))), fold)
            drawPath(polygon(listOf(pt(-over, c + half + over), pt(0f, c + half + over), pt(0f, c + half))), fold)
            // A soft shadow on the card, under the ribbon.
            clipRect(0f, top, right, size.height) {
                for ((dy, alpha) in listOf(4f to 0.07f, 3f to 0.1f, 2f to 0.13f, 1f to 0.16f)) {
                    translate(top = dy * density) { drawPath(band, Color.Black.copy(alpha = alpha)) }
                }
            }
            drawPath(band, color)
            // Two fine lines along the edges, inside the ribbon, like the dividers of the app.
            val inset = 2.6f * density * sqrt(2f)
            val line = Color.White.copy(alpha = 0.8f)
            for (u in listOf(c - half + inset, c + half - inset)) {
                val start = pt(u + over, -over)
                val end = pt(-over, u + over)
                val middle = Offset((start.x + end.x) / 2, (start.y + end.y) / 2)
                val length = (end - start).getDistance()
                val along = (end - start) / length
                val gap = 6 * density
                drawLine(Brush.linearGradient(listOf(Color.Transparent, line), start, middle), start, middle - along * gap, strokeWidth = density)
                drawLine(Brush.linearGradient(listOf(line, Color.Transparent), middle, end), middle + along * gap, end, strokeWidth = density)
                // The line goes at 45 degrees, so a square with straight sides is a diamond on it.
                val d = 1.8f * density
                drawRect(Color.White, Offset(middle.x - d, middle.y - d), Size(2 * d, 2 * d))
                drawCircle(line, 1.1f * density, middle - along * (gap + 2.5f * density))
                drawCircle(line, 1.1f * density, middle + along * (gap + 2.5f * density))
            }
            val centre = pt(c / 2, c / 2)
            rotate(45f, centre) {
                drawText(textLayout, topLeft = Offset(centre.x - textLayout.size.width / 2f, centre.y - textLayout.size.height / 2f))
            }
        }
    }
}
