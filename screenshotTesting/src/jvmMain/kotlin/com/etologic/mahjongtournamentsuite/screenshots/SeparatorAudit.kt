package com.etologic.mahjongtournamentsuite.screenshots

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.AnnotatedString
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSeparator
import java.awt.image.BufferedImage
import kotlin.math.abs

/**
 * A separator with more space on one side than on the other: the empty band between the line and what is drawn above it
 * is not as high as the band between the line and what is drawn below it (Ernesto, 14-dic-2026: the space around every
 * separator is always symmetric).
 */
data class UnevenSeparator(val above: String, val below: String, val spaceAboveDp: Float, val spaceBelowDp: Float) {
    /** The finding without the sizes, which move with every small change of the layout. */
    val key: String get() = "\"${above.replace('\n', ' ')}\" | \"${below.replace('\n', ' ')}\" (separator not centred)"

    override fun toString(): String = "$key: ${"%.1f".format(spaceAboveDp)} dp above, ${"%.1f".format(spaceBelowDp)} dp below"
}

/**
 * The separators ([MtsSeparator]: the list and the section dividers) of every window whose empty space above differs
 * from the empty space below by more than [SEPARATOR_TOLERANCE_DP].
 * The space is measured on the picture: from the line up to the first row of pixels that is not the background beside
 * the line, and the same down, over the whole width of the line. A separator with nothing drawn, or no text, icon or
 * button, within [SEPARATOR_REACH_DP] on one side (the end of a list, the edge of a card or a window) is not compared.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.findUnevenSeparators(): List<UnevenSeparator> {
    val roots = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false)
    return roots.flatMapIndexed { index, root ->
        val separators = buildList { collectSeparators(root, this) }
        if (separators.isEmpty()) return@flatMapIndexed emptyList()
        val image = runCatching { onAllNodes(isRoot())[index].captureToImage().toAwtImage() }.getOrNull() ?: return@flatMapIndexed emptyList()
        val origin = root.boundsInWindow.topLeft
        val density = root.layoutInfo.density.density
        val texts = buildList { collectTexts(root, this) }
        separators.mapNotNull { separator ->
            val bounds = separator.boundsInWindow.translate(-origin.x, -origin.y)
            if (bounds.width < 1f || bounds.height < 1f || separator.boundsInWindow.height < separator.size.height - 1) return@mapNotNull null
            val above = image.emptyRows(bounds, up = true, reach = (SEPARATOR_REACH_DP * density).toInt()) ?: return@mapNotNull null
            val below = image.emptyRows(bounds, up = false, reach = (SEPARATOR_REACH_DP * density).toInt()) ?: return@mapNotNull null
            if (abs(above - below) <= SEPARATOR_TOLERANCE_DP * density) return@mapNotNull null
            // A separator closes a list or a card when no text, icon or button follows it on that side (only the edge
            // of the card or of the window): it parts nothing there.
            val window = separator.boundsInWindow
            val reach = SEPARATOR_REACH_DP * density
            val textAbove = texts.nearest(window, up = true)?.takeIf { window.top - it.second.bottom <= reach } ?: return@mapNotNull null
            val textBelow = texts.nearest(window, up = false)?.takeIf { it.second.top - window.bottom <= reach } ?: return@mapNotNull null
            UnevenSeparator(textAbove.first, textBelow.first, above / density, below / density)
        }
    }.distinctBy { it.key }
}

private fun collectSeparators(node: SemanticsNode, into: MutableList<SemanticsNode>) {
    if (node.config.contains(MtsSeparator)) into += node
    node.children.forEach { collectSeparators(it, into) }
}

private fun collectTexts(node: SemanticsNode, into: MutableList<Pair<String, Rect>>) {
    val text = node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ", transform = AnnotatedString::text)?.takeIf { it.isNotBlank() }
        ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    if (text != null && node.boundsInWindow.height > 0f) into += text to node.boundsInWindow
    node.children.forEach { collectTexts(it, into) }
}

/** The closest text above (or below) the separator that overlaps it across: the name of the finding. */
private fun List<Pair<String, Rect>>.nearest(separator: Rect, up: Boolean): Pair<String, Rect>? = filter { (_, rect) ->
    rect.right > separator.left && rect.left < separator.right && if (up) rect.bottom <= separator.top + 1 else rect.top >= separator.bottom - 1
}.minByOrNull { (_, rect) -> if (up) separator.top - rect.bottom else rect.top - separator.bottom }

/**
 * How many rows of pixels next to [line], going up or down, show only the background found right beside the line;
 * null when nothing is drawn within [reach] (or the picture ends first).
 */
private fun BufferedImage.emptyRows(line: Rect, up: Boolean, reach: Int): Int? {
    // The whole width of the line: a label at the start and a value at the end sit under its faded ends.
    val from = line.left.toInt().coerceIn(0, width - 1)
    val to = (kotlin.math.ceil(line.right).toInt() - 1).coerceIn(from, width - 1)
    val start = if (up) line.top.toInt() - 1 else kotlin.math.ceil(line.bottom).toInt()
    if (start !in 0 until height) return null
    // The background is the colour most of the row right beside the line has.
    val background = (from..to).groupingBy { getRGB(it, start) }.eachCount().maxBy { it.value }.key
    for (step in 0 until reach) {
        val y = if (up) start - step else start + step
        if (y !in 0 until height) return null
        for (x in from..to) if (differs(getRGB(x, y), background)) return step
    }
    return null
}

private fun differs(a: Int, b: Int): Boolean {
    val red = abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF))
    val green = abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF))
    val blue = abs((a and 0xFF) - (b and 0xFF))
    return red + green + blue > COLOR_STEP
}

/**
 * A difference of colour that the eye sees as something drawn: text, an icon, a border, a filled row, also the faint
 * box of a number in a statistics card when it is not too faint.
 */
private const val COLOR_STEP = 18

/**
 * Space within this of the other side counts as the same: rounding and the shape of the letters. Ernesto saw 6 dp of
 * difference over the line of the apps dialog (14-dic-2026), so the eye is that fine.
 */
private const val SEPARATOR_TOLERANCE_DP = 3f

/** Farther than this, the separator is at the edge of its card or window: nothing to compare on that side. */
private const val SEPARATOR_REACH_DP = 64f
