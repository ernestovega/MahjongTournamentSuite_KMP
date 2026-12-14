package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsLargeTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf

/**
 * A label that wraps between words. It keeps the size of the text the person chose: making the text smaller to fit is a
 * mistake, because whoever made the text bigger needs it big (Ernesto, 6-dic-2026). Give it room instead. With a limit
 * of lines, the last one ends in "…".
 */
@Composable
fun WordFitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    emphasized: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text,
        modifier,
        style = style.emphasizedIf(emphasized),
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The lines a player's name may take: two, so a long name wraps instead of being cut to "LUCÍA MAR…" and the players of a
 * table can always tell their names apart (Ernesto, 5-dic-2026). Use [NameText].
 */
@Composable
fun nameMaxLines(): Int = NAME_MAX_LINES

/** See [nameMaxLines]. */
const val NAME_MAX_LINES = 2

/**
 * The name of a player: up to two lines at the size of the text the person chose, never smaller. A name longer than
 * two lines ends in "…" at the end of the second line, where enough of it shows already (Ernesto, 6-dic-2026).
 *
 * A word is never broken in two: when one word of the name is wider than the room, such as "KONSTANTINOS" at big
 * letters on a phone, the name gets a little smaller, just enough for that word to fit on its line (Ernesto,
 * 14-dic-2026: the name must show; an exception to never shrinking a text). A compound name may break after its hyphen.
 */
@Composable
fun NameText(
    name: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    emphasized: Boolean = true,
    textAlign: TextAlign? = null,
    maxLines: Int = NAME_MAX_LINES,
) {
    var room by remember { mutableIntStateOf(Constraints.Infinity) }
    val measurer = rememberTextMeasurer()
    val textStyle = LocalTextStyle.current.merge(style).emphasizedIf(emphasized)
    val parts = remember(name) {
        name.split(' ').filter { it.isNotEmpty() }.flatMap { word ->
            // "ANNE-CHARLOTTE" may break after its hyphen: each part of it has to fit, not the whole word.
            word.split('-').let { pieces -> pieces.mapIndexed { i, piece -> if (i < pieces.lastIndex) "$piece-" else piece } }
        }
    }
    val scale = remember(parts, room, textStyle, measurer) {
        if (room == Constraints.Infinity || parts.isEmpty()) {
            1f
        } else {
            val widest = parts.maxOf { part -> measurer.measure(part, textStyle, maxLines = 1, softWrap = false).size.width }
            // A little under the exact ratio: rounding between measuring and drawing must not send a letter to the next line.
            if (widest <= room) 1f else (room.toFloat() / widest * NAME_SCALE_SLACK).coerceAtLeast(MIN_NAME_SCALE)
        }
    }
    val shownStyle = if (scale >= 1f) {
        style
    } else {
        style.merge(
            TextStyle(
                fontSize = textStyle.fontSize * scale,
                lineHeight = if (textStyle.lineHeight.isSp) textStyle.lineHeight * scale else textStyle.lineHeight,
            ),
        )
    }
    WordFitText(
        name,
        modifier.layout { measurable, constraints ->
            if (constraints.hasBoundedWidth && constraints.maxWidth != room) room = constraints.maxWidth
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
        shownStyle,
        color,
        textAlign,
        emphasized,
        maxLines,
    )
}

/** The smallest a name gets so that its longest word fits on a line: a little smaller, never tiny. */
private const val MIN_NAME_SCALE = 0.75f

/** See [NameText]: the smaller size leaves this much room to spare. */
private const val NAME_SCALE_SLACK = 0.97f

/**
 * A number (a score, points, a total) that always shows whole, on one line, at the size of the text: never smaller,
 * never cut, never "…" (Ernesto, 6-dic-2026). It always takes the width its digits need: when the room it was given is
 * narrower, it still draws whole, centered on that room. The screens give it that room, with smaller margins or a wider
 * component if needed.
 */
@Composable
fun FitNumber(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    emphasized: Boolean = false,
    textAlign: TextAlign? = null,
) {
    Text(
        text,
        modifier.wholeWidth(),
        color = color,
        textAlign = textAlign,
        style = LocalTextStyle.current.merge(style).emphasizedIf(emphasized),
        maxLines = 1,
        softWrap = false,
    )
}

/**
 * Measures the content at the width it wants, even when its slot is narrower, so it never gets cut; it reports the width
 * of the slot and draws centered over it.
 */
fun Modifier.wholeWidth(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
    val width = if (constraints.hasBoundedWidth) placeable.width.coerceIn(constraints.minWidth, constraints.maxWidth) else placeable.width
    layout(width, placeable.height) { placeable.place((width - placeable.width) / 2, 0) }
}

/** From this system text scale on, the screens make room for the big letters ([MtsLargeTextScale]). */
const val LARGE_TEXT_SCALE = MtsLargeTextScale

/**
 * The lines of a text that holds a name with a number in it ("Madrid Open 2026"): [normal] at the usual text size, two
 * more with big letters, so the number at its end is not hidden behind "…" (UX review 12-dic-2026).
 */
@Composable
fun linesForBigText(normal: Int): Int = if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) normal + 2 else normal
