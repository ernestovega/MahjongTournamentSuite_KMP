package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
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
) = WordFitText(name, modifier, style, color, textAlign, emphasized, maxLines)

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
