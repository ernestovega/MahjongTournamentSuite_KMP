package com.etologic.mahjongtournamentsuite.screenshots

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult

/**
 * One piece of content that the user cannot see whole and cannot scroll to: a text, an icon or a button cut by the
 * edge of a dialog, a card, a menu or the window, with no scroll that brings the rest into view.
 */
data class UnreachableContent(val label: String, val visible: Rect, val whole: Rect, val axis: String) {
    /** The finding without its position, which moves with every small change of the layout. */
    val key: String get() = "\"${label.replace('\n', ' ')}\" ($axis)"

    override fun toString(): String = "$key: shows $visible of $whole"
}

/** Less than this many pixels cut does not count: rounding, borders, shadows and the label of a field over its border. */
private const val TOLERANCE_PX = 5f

/**
 * The content of every window (the screen, its dialogs, menus and popups) that is cut and cannot be scrolled into view
 * (Ernesto, 12-dic-2026: lists that do not scroll and items that are cut). A node counts when it shows something to the
 * user (a text, a description, a click) and an ancestor or the window cuts it. It is fine when an ancestor scrolls in
 * that direction and that ancestor is itself in view: the user scrolls it to see the rest.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.findUnreachableContent(
    /**
     * True for a component drawn on its own: in the app it sits in a screen that scrolls, so the bottom of the window
     * cutting it is not a fault. Its dialogs and menus are still checked whole.
     */
    ignoreWindowEdgeOfContent: Boolean = false,
): List<UnreachableContent> = onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false).flatMapIndexed { index, root ->
    val window = if (ignoreWindowEdgeOfContent && index == 0) root.boundsInWindow else null
    buildList { collectUnreachable(root, window, this) }
}.distinctBy { it.label to it.whole }

/** Fails with the list of [findUnreachableContent], if any. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.assertNoUnreachableContent(context: String = "") {
    val found = findUnreachableContent()
    if (found.isNotEmpty()) {
        throw AssertionError(
            "Content cut with no scroll to reach it$context (${found.size}):\n" + found.joinToString("\n") { "  - $it" },
        )
    }
}

private fun collectUnreachable(node: SemanticsNode, window: Rect?, into: MutableList<UnreachableContent>) {
    val label = node.label()
    if (label != null && node.isShown()) {
        val whole = node.drawnBounds().let { if (window == null) it else it.intersect(window) }
        val visible = node.boundsInWindow
        if (whole.width > 0f && whole.height > 0f) {
            // A button keeps a touch area of 48 dp around a smaller drawing (a day of a calendar is 40 dp high): its
            // edge may go up to 8 dp under its neighbour or the list without hiding anything.
            val tolerance = if (node.config.contains(SemanticsActions.OnClick)) maxOf(TOLERANCE_PX, TOUCH_MARGIN_DP * node.layoutInfo.density.density + 1f) else TOLERANCE_PX
            val cutVertically = visible.height < whole.height - tolerance
            val cutHorizontally = visible.width < whole.width - tolerance
            val reachVertically = !cutVertically || node.reachableBy(vertical = true)
            val reachHorizontally = !cutHorizontally || node.reachableBy(vertical = false)
            // A node scrolled out of view along one axis shows nothing, so it looks cut along the other axis too.
            val hidden = visible.width <= 0f || visible.height <= 0f
            val fault = if (hidden) !(cutVertically && reachVertically) && !(cutHorizontally && reachHorizontally) else !reachVertically || !reachHorizontally
            if (fault) into += UnreachableContent(label, visible, whole, if (!reachVertically) "vertical" else "horizontal")
        }
    }
    // A squeezed text can have no height at all, so this does not ask for a size.
    if (!node.isVisibleToUser()) return
    node.cutText()?.let { into += it }
    // A part that screen readers skip is skipped whole, such as a copy laid out only to be recorded as an image.
    node.children.forEach { collectUnreachable(it, window, into) }
}

/**
 * A text that its layout cuts: a column with no room left gives the last texts less height than one line (or none),
 * so they show in part or not at all, with no scroll that brings them back. A text cut at its last allowed line
 * (with an ellipsis) is fine for a name, but never for a number: numbers always show whole (Ernesto, 5-dic-2026).
 */
private fun SemanticsNode.cutText(): UnreachableContent? {
    // A text field scrolls its own text, so it never cuts it.
    if (config.contains(SemanticsProperties.EditableText)) return null
    val layout = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action ?: return null
    val results = mutableListOf<TextLayoutResult>()
    if (layout(results) != true) return null
    val result = results.firstOrNull() ?: return null
    val text = result.layoutInput.text.text
    if (text.isBlank()) return null
    val whole = Rect(positionInWindow, Size(result.size.width.toFloat(), result.multiParagraph.height))
    val visible = boundsInWindow
    // Squeezed: the box got less height than the lines it lays out, below the line limit of the text.
    val squeezed = result.didOverflowHeight && result.lineCount < result.layoutInput.maxLines
    val partOfFirstLine = result.lineCount > 0 && result.size.height < result.getLineBottom(0) - TOLERANCE_PX
    // Cut at its line limit, or wider than its box on one line. A glyph that pokes a pixel out does not count.
    val widerThanBox = !result.layoutInput.softWrap && result.multiParagraph.intrinsics.maxIntrinsicWidth > result.size.width + TOLERANCE_PX
    // Also a date or a score inside a longer text that ends with "…" before its last digit: "May 17, 20…".
    val wholeNumberCut = text.matches(NUMBER_TEXT) && (result.multiParagraph.didExceedMaxLines || widerThanBox)
    val endingNumberCut = result.multiParagraph.didExceedMaxLines && result.lineCount > 0 && text.endsWithHiddenNumber(result)
    val numberCut = wholeNumberCut || endingNumberCut
    val numberBroken = text.matches(NUMBER_TEXT) && result.lineCount > 1 && !text.contains('\n')
    // A line that ends in the middle of a word: the box is narrower than the word, or a row with no room left gives it
    // no width. A long name or a compound word may have to break with big letters on a phone; a shorter word never.
    val wordBroken = result.layoutInput.softWrap && text.brokenWordLength(result).let { it in 1..SHORT_WORD }
    return when {
        squeezed || partOfFirstLine -> UnreachableContent(text, visible, whole, "text squeezed")
        numberBroken -> UnreachableContent(text, visible, whole, "number on two lines")
        wordBroken -> UnreachableContent(text, visible, whole, "word broken")
        numberCut -> UnreachableContent(text, visible, whole, "number cut")
        else -> null
    }
}

/**
 * The length of the shortest word that a line break of [result] cuts in two, or 0 when every line ends between words.
 * A word cut by the ellipsis of the last line does not count: the text is shortened on purpose.
 */
private fun String.brokenWordLength(result: TextLayoutResult): Int {
    var shortest = 0
    for (line in 0 until result.lineCount - 1) {
        val end = result.getLineEnd(line)
        if (end <= 0 || end >= length || !this[end - 1].isLetterOrDigit() || !this[end].isLetterOrDigit()) continue
        var start = end - 1
        while (start > 0 && this[start - 1].isLetterOrDigit()) start--
        var stop = end
        while (stop < length && this[stop].isLetterOrDigit()) stop++
        // An email or a web address has no other place to break.
        var tokenStart = start
        while (tokenStart > 0 && !this[tokenStart - 1].isWhitespace()) tokenStart--
        var tokenStop = stop
        while (tokenStop < length && !this[tokenStop].isWhitespace()) tokenStop++
        if (substring(tokenStart, tokenStop).let { it.contains('@') || WEB_ADDRESS.containsMatchIn(it) }) continue
        val word = stop - start
        if (shortest == 0 || word < shortest) shortest = word
    }
    return shortest
}

/**
 * True when the text ends with "…" and the hidden part holds a digit: a date, a year or a score that the reader cannot
 * see whole. The hidden part starts where the last shown line leaves its box, or after the last line it may take.
 */
private fun String.endsWithHiddenNumber(result: TextLayoutResult): Boolean {
    val lastLine = (result.layoutInput.maxLines - 1).coerceAtMost(result.lineCount - 1)
    val lineEnd = result.getLineEnd(lastLine).coerceIn(0, length)
    val lineWidth = result.getLineRight(lastLine) - result.getLineLeft(lastLine)
    val hiddenFrom = if (lineWidth > result.size.width + TOLERANCE_PX) {
        val middle = (result.getLineTop(lastLine) + result.getLineBottom(lastLine)) / 2
        result.getOffsetForPosition(Offset(result.size.width.toFloat(), middle)).coerceIn(0, length)
    } else {
        lineEnd
    }
    return substring(hiddenFrom).any { it.isDigit() }
}

/** A web address: letters, a dot and letters again ("mts.mahjongmadrid.com"). */
private val WEB_ADDRESS = Regex("""\p{L}\.\p{L}""")

/** How far the touch area of a button may stand out of its drawing: (48 dp - 32 dp) / 2. */
private const val TOUCH_MARGIN_DP = 8f

/** A word this short always fits its box whole: "2nd", "2025", "Total", "Orientation", "Registrations". Longer
 * compounds (German) and long names may break with big letters on a phone. */
private const val SHORT_WORD = 13

/** A text that is a number, a score or a count: digits with signs, separators and short units. */
private val NUMBER_TEXT = Regex("""^[\s\d.,:%+\-−±#·/×()Σ]*\d[\s\d.,:%+\-−±#·/×()Σ]*(pts?|p)?$""")

private fun SemanticsNode.wholeBounds(): Rect = Rect(positionInWindow, Size(size.width.toFloat(), size.height.toFloat()))

/**
 * The [wholeBounds] of a node drawn smaller than its layout (scaled down to fit its box, as the clock of the timer):
 * where it is drawn, with nothing cutting it.
 */
private fun SemanticsNode.drawnBounds(): Rect {
    val laidOut = wholeBounds()
    val drawn = runCatching { layoutInfo.coordinates.takeIf { it.isAttached }?.boundsInWindow(clipBounds = false) }.getOrNull() ?: return laidOut
    val scaledDown = drawn.width < laidOut.width - TOLERANCE_PX || drawn.height < laidOut.height - TOLERANCE_PX
    return if (scaledDown) drawn else laidOut
}

/** False for the parts that screen readers skip and for nodes with no size. */
private fun SemanticsNode.isShown(): Boolean = isVisibleToUser() && size.width > 0 && size.height > 0

private fun SemanticsNode.isVisibleToUser(): Boolean = !config.contains(SemanticsProperties.InvisibleToUser) && !config.contains(SemanticsProperties.HideFromAccessibility)

/** What the node shows the user: its text, its description or, for a control, its role. Null for a plain layout node. */
private fun SemanticsNode.label(): String? {
    val text = config.getOrNull(SemanticsProperties.Text)?.joinToString(" ", transform = AnnotatedString::text)?.takeIf { it.isNotBlank() }
    val description = config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ")?.takeIf { it.isNotBlank() }
    val editable = config.getOrNull(SemanticsProperties.EditableText)?.text
    return text ?: description ?: editable?.let { "field \"$it\"" }
}

/**
 * True when an ancestor that scrolls along that axis can bring the node into view: it has room to scroll and its own
 * window on the content is in view, or can be scrolled into view by a further ancestor.
 */
private fun SemanticsNode.reachableBy(vertical: Boolean): Boolean {
    var ancestor = parent
    while (ancestor != null) {
        if (ancestor.scrolls(vertical)) {
            val whole = ancestor.wholeBounds()
            val visible = ancestor.boundsInWindow
            val cut = if (vertical) visible.height < whole.height - TOLERANCE_PX else visible.width < whole.width - TOLERANCE_PX
            return !cut || ancestor.reachableBy(vertical)
        }
        ancestor = ancestor.parent
    }
    return false
}

private fun SemanticsNode.scrolls(vertical: Boolean): Boolean {
    val range = config.getOrNull(if (vertical) SemanticsProperties.VerticalScrollAxisRange else SemanticsProperties.HorizontalScrollAxisRange)
        ?: return false
    // A lazy list only knows its items near the screen: before its first scroll it can report no room to scroll,
    // although it lays out the next items under its edge (the months of a calendar). It still scrolls to them.
    return range.maxValue() > 0f || config.contains(SemanticsActions.ScrollToIndex)
}
