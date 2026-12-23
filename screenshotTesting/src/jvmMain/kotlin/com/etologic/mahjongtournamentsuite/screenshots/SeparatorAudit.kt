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
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFloating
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
        // A window under a full-size one, such as the screen under a screen-form, is not seen: its picture shows the
        // window on top.
        val window = root.boundsInWindow
        val covered = roots.drop(index + 1).any { above ->
            val top = above.boundsInWindow
            top.left <= window.left + 1f && top.top <= window.top + 1f && top.right >= window.right - 1f && top.bottom >= window.bottom - 1f
        }
        if (covered) return@flatMapIndexed emptyList()
        val separators = buildList { collectSeparators(root, this) }
        if (separators.isEmpty()) return@flatMapIndexed emptyList()
        val image = runCatching { onAllNodes(isRoot())[index].captureToImage().toAwtImage() }.getOrNull() ?: return@flatMapIndexed emptyList()
        val origin = root.boundsInWindow.topLeft
        val density = root.layoutInfo.density.density
        val texts = buildList { collectTexts(root, this) }
        val floating = buildList { collectFloating(root, this) }
        separators.mapNotNull { separator ->
            val bounds = separator.boundsInWindow.translate(-origin.x, -origin.y)
            if (bounds.width < 1f || bounds.height < 1f || separator.boundsInWindow.height < separator.size.height - 1) return@mapNotNull null
            // Not a separator that the eye sees: under a panel or a dialog that covers it, or in the fading edge at
            // the end of a scroll.
            if (bounds.bottom > image.height - SEPARATOR_FADE_DP * density || !image.drawsLine(bounds)) return@mapNotNull null
            // Nor one that a floating button covers on either side: the button floats over the content.
            val band = separator.boundsInWindow.let { Rect(it.left, it.top - SEPARATOR_REACH_DP * density, it.right, it.bottom + SEPARATOR_REACH_DP * density) }
            if (floating.any { it.overlaps(band) }) return@mapNotNull null
            val above = image.emptyRows(bounds, up = true, reach = (SEPARATOR_REACH_DP * density).toInt()) ?: return@mapNotNull null
            val below = image.emptyRows(bounds, up = false, reach = (SEPARATOR_REACH_DP * density).toInt()) ?: return@mapNotNull null
            if (abs(above - below) <= SEPARATOR_TOLERANCE_DP * density) return@mapNotNull null
            // A filled area across the whole line on one side (a highlighted row, a sticky header band) is an edge that
            // the line touches on purpose, not the space around it.
            if (image.besideColor(bounds, up = true) != image.besideColor(bounds, up = false)) return@mapNotNull null
            if (image.filledAcross(bounds, up = true, above, density) || image.filledAcross(bounds, up = false, below, density)) return@mapNotNull null
            // A separator closes a list or a card when no text, icon or button follows it on that side (only the edge
            // of the card or of the window): it parts nothing there.
            val window = separator.boundsInWindow
            val reach = SEPARATOR_REACH_DP * density
            val textAbove = texts.nearest(window, up = true)?.takeIf { window.top - it.second.bottom <= reach } ?: return@mapNotNull null
            val textBelow = texts.nearest(window, up = false)?.takeIf { it.second.top - window.bottom <= reach } ?: return@mapNotNull null
            // The shape of the letters: a line of text without descenders (or with accents) leaves more (or less) room
            // on the picture than its line box. When the boxes of the closest texts are as far from the line on both
            // sides, a small difference on the picture comes from the letters, not from the layout.
            val boxAbove = window.top - textAbove.second.bottom
            val boxBelow = textBelow.second.top - window.bottom
            val letters = !textAbove.first.startsWith(FIELD_MARK) && !textBelow.first.startsWith(FIELD_MARK)
            val sameBoxes = abs(boxAbove - boxBelow) <= SEPARATOR_TOLERANCE_DP * density
            val glyphsOnly = letters && sameBoxes && abs(above - below) <= SEPARATOR_GLYPH_SLACK_DP * density
            if (glyphsOnly) return@mapNotNull null
            UnevenSeparator(textAbove.first, textBelow.first, above / density, below / density)
        }
    }.distinctBy { it.key }
}

private fun collectFloating(node: SemanticsNode, into: MutableList<Rect>) {
    if (node.config.contains(MtsFloating)) into += node.boundsInWindow
    node.children.forEach { collectFloating(it, into) }
}

private fun collectSeparators(node: SemanticsNode, into: MutableList<SemanticsNode>) {
    if (node.config.contains(MtsSeparator)) into += node
    node.children.forEach { collectSeparators(it, into) }
}

private fun collectTexts(node: SemanticsNode, into: MutableList<Pair<String, Rect>>) {
    // A text field counts by its text (or by its name when empty): it ends at its drawn border, like a button.
    val editable = node.config.getOrNull(SemanticsProperties.EditableText)?.text
    val text = editable?.let { if (it.isNotBlank()) "$FIELD_MARK $it" else FIELD_MARK }
        ?: node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ", transform = AnnotatedString::text)?.takeIf { it.isNotBlank() }
        ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    if (text != null && node.boundsInWindow.height > 0f) into += text to node.boundsInWindow
    if (editable == null) node.children.forEach { collectTexts(it, into) }
}

/** Marks a text field in the name of a finding: a field has no letters whose shape moves the space on the picture. */
private const val FIELD_MARK = "[field]"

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

/** The colour that most of the row of pixels right beside [line] has, above it or below it. */
private fun BufferedImage.besideColor(line: Rect, up: Boolean): Int? {
    val from = line.left.toInt().coerceIn(0, width - 1)
    val to = (kotlin.math.ceil(line.right).toInt() - 1).coerceIn(from, width - 1)
    val y = if (up) line.top.toInt() - 1 else kotlin.math.ceil(line.bottom).toInt()
    if (y !in 0 until height) return null
    return (from..to).groupingBy { getRGB(it, y) }.eachCount().maxBy { it.value }.key
}

/** Whether the row of pixels [step] rows away from [line] differs from the background nearly across its whole width. */
private fun BufferedImage.filledAcross(line: Rect, up: Boolean, step: Int, density: Float = 1f): Boolean {
    val background = besideColor(line, up) ?: return false
    val from = line.left.toInt().coerceIn(0, width - 1)
    val to = (kotlin.math.ceil(line.right).toInt() - 1).coerceIn(from, width - 1)
    // A band, not the thin border of a text field as wide as the line: a few rows further are filled too.
    return listOf(step, step + (BAND_DP * density).toInt().coerceAtLeast(1)).all { rows ->
        val y = (if (up) line.top.toInt() - 1 - rows else kotlin.math.ceil(line.bottom).toInt() + rows).coerceIn(0, height - 1)
        (from..to).count { differs(getRGB(it, y), background) } >= (to - from + 1) * FILLED_SHARE
    }
}

/** How deep a filled area beside a line is at least, to tell a band from a border. */
private const val BAND_DP = 3f

/** Whether the middle of [line] shows on the picture: a pixel of its middle third differs from the colour above it. */
private fun BufferedImage.drawsLine(line: Rect): Boolean {
    val background = besideColor(line, up = true) ?: return true
    val y = ((line.top + line.bottom) / 2).toInt().coerceIn(0, height - 1)
    val third = line.width / 3
    val from = (line.left + third).toInt().coerceIn(0, width - 1)
    val to = (line.right - third).toInt().coerceIn(from, width - 1)
    return (from..to).any { differs(getRGB(it, y), background) }
}

private fun differs(a: Int, b: Int): Boolean {
    val red = abs((a shr 16 and 0xFF) - (b shr 16 and 0xFF))
    val green = abs((a shr 8 and 0xFF) - (b shr 8 and 0xFF))
    val blue = abs((a and 0xFF) - (b and 0xFF))
    return red + green + blue > COLOR_STEP
}

/**
 * A difference of colour that the eye sees as something drawn: text, an icon, a border, a filled row, also the faint
 * box of a number in a statistics card.
 */
private const val COLOR_STEP = 12

/**
 * Space within this of the other side counts as the same: rounding and the shape of the letters. Ernesto saw 6 dp of
 * difference over the line of the apps dialog (14-dic-2026), so the eye is that fine.
 */
private const val SEPARATOR_TOLERANCE_DP = 3f

/**
 * The most that the shape of the letters moves the space seen on the picture (descenders, accents, the cap height of a
 * big number), when the line boxes of the texts are as far on both sides.
 */
private const val SEPARATOR_GLYPH_SLACK_DP = 8f

/** A row of pixels drawn over this share of the line is a filled area (the boxes of statistics leave gaps). */
private const val FILLED_SHARE = 0.95

/** A separator this close to the bottom of the window is in the fading edge of a scroll, half hidden. */
private const val SEPARATOR_FADE_DP = 32f

/** Farther than this, the separator is at the edge of its card or window: nothing to compare on that side. */
private const val SEPARATOR_REACH_DP = 64f
