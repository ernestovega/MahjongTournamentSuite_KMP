package com.etologic.mahjongtournamentsuite.presentation.components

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
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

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
) {
    val measurer = rememberTextMeasurer()
    val fontScale = LocalDensity.current.fontScale
    val words = remember(text) { text.split(' ', '\n').filter { it.isNotEmpty() } }
    var fontSize by remember(text, style, fontScale) { mutableStateOf(style.fontSize) }
    Text(
        text,
        modifier.layout { measurable, constraints ->
            if (constraints.hasBoundedWidth && constraints.maxWidth > 0 && style.fontSize.isSp) {
                var size = style.fontSize.value
                fun longest(at: Float) = words.maxOfOrNull { measurer.measure(it, style.copy(fontSize = at.sp), maxLines = 1, softWrap = false).size.width } ?: 0
                while (size > minFontSize.value && longest(size) > constraints.maxWidth) size -= 0.5f
                // It only goes down while the width and the text stay the same, so the layout settles at once.
                if (size < fontSize.value) fontSize = size.sp
            }
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
        },
        style = style.copy(fontSize = fontSize),
        color = color,
        textAlign = textAlign,
    )
}

/**
 * The lines a player's name may take: one at the usual text size, two with a big system text (from 130 %), so the name
 * wraps instead of being cut to "LUCÍA MAR…" (UX review, 5-dic-2026).
 */
@Composable
fun nameMaxLines(): Int = if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) 2 else 1

/** From this system text scale on, the screens make room for the big letters. */
const val LARGE_TEXT_SCALE = 1.3f
