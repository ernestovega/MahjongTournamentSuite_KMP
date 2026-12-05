package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf

/**
 * A label that wraps between words but never inside one. With a big system text, a long word such as "Ongoing" was
 * broken in the middle ("Ongoin / g"). Here the text gets smaller, down to [minFontSize], until its longest word fits in
 * the width it has (UX review, 5-dic-2026).
 */
@Composable
fun WordFitText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 10.sp,
    emphasized: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) {
    val measurer = rememberTextMeasurer()
    val fontScale = LocalDensity.current.fontScale
    val words = remember(text) { text.split(' ', '\n').filter { it.isNotEmpty() } }
    val measured = style.emphasizedIf(emphasized)
    var fontSize by remember(text, style, fontScale) { mutableStateOf(style.fontSize) }
    Text(
        text,
        modifier.layout { measurable, constraints ->
            if (constraints.hasBoundedWidth && constraints.maxWidth > 0 && style.fontSize.isSp) {
                var size = style.fontSize.value
                fun longest(at: Float) = words.maxOfOrNull { measurer.measure(it, measured.copy(fontSize = at.sp), maxLines = 1, softWrap = false).size.width } ?: 0

                // With a limit of lines, the whole text must also fit in them, so a name ends in "…" only at the least size.
                fun tooManyLines(at: Float) = maxLines != Int.MAX_VALUE &&
                    measurer.measure(text, measured.copy(fontSize = at.sp), constraints = Constraints(maxWidth = constraints.maxWidth), maxLines = maxLines).hasVisualOverflow
                while (size > minFontSize.value && (longest(size) > constraints.maxWidth || tooManyLines(size))) size -= 0.5f
                // It only goes down while the width and the text stay the same, so the layout settles at once.
                if (size < fontSize.value) fontSize = size.sp
            }
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
        style = measured.copy(fontSize = fontSize),
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        // With too many words for its lines, the last one ends in "…"; a word alone is never cut.
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The lines a player's name may take: two, so a long name wraps instead of being cut to "LUCÍA MAR…" and the players of a
 * table can always tell their names apart (Ernesto, 5-dic-2026: "names enough to tell them apart, two lines in small or
 * narrow items"). Use [NameText], which also keeps every word whole.
 */
@Composable
fun nameMaxLines(): Int = NAME_MAX_LINES

/** See [nameMaxLines]. */
const val NAME_MAX_LINES = 2

/**
 * The name of a player in a small or narrow item: up to two lines, and a word never breaks in the middle ("MATE / US"):
 * the name gets smaller first, down to [minFontSize]. Only a name of more words than fit in two lines ends in "…".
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
    minFontSize: TextUnit = 10.sp,
) = WordFitText(name, modifier, style, color, textAlign, minFontSize, emphasized, maxLines)

/**
 * A number (a score, points, a total) that always shows whole: one line, never cut and never "…". When it does not fit in
 * the width it has, it gets smaller, down to [minFontSize] (Ernesto, 5-dic-2026: "the numbers must always show whole").
 * Give it a bounded width (a weight, a width or the room of its row): with all the width it wants it keeps its size.
 */
@Composable
fun FitNumber(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    emphasized: Boolean = false,
    textAlign: TextAlign? = null,
    minFontSize: TextUnit = 8.sp,
) {
    val resolved = LocalTextStyle.current.merge(style).emphasizedIf(emphasized)
    val max = resolved.fontSize.takeIf { it.isSp } ?: 14.sp
    Text(
        text,
        modifier,
        color = color,
        textAlign = textAlign,
        style = resolved,
        maxLines = 1,
        softWrap = false,
        autoSize = fittedAutoSize(max, min = minFontSize, step = 0.5.sp),
    )
}

/**
 * The auto size of a text that must stay on its lines whole (a number, a value of a statistic): it gets smaller step by
 * step from [max] down to [min], never bigger than it was.
 */
fun fittedAutoSize(max: TextUnit, min: TextUnit = 12.sp, step: TextUnit = 1.sp): TextAutoSize = TextAutoSize.StepBased(
    minFontSize = if (min.value < max.value) min else max,
    maxFontSize = max,
    stepSize = step,
)

/** From this system text scale on, the screens make room for the big letters. */
const val LARGE_TEXT_SCALE = 1.3f
