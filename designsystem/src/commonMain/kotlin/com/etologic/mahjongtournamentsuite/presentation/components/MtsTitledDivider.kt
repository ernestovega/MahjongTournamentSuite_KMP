package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized

/**
 * A title in the middle of a divider: the [title] centred, with the fine line of [MtsDivider] coming out of each side
 * and fading toward the ends (Ernesto, 2026-12-15: "los títulos en medio del separador"). It heads each part of a card,
 * such as the views of the "By round" cards. A long title takes the width it needs and the lines get shorter.
 */
@Composable
fun MtsTitledDivider(
    modifier: Modifier = Modifier,
    color: Color = MtsDividerDefaults.lineColor(),
    /** The thickness of the lines: thicker where it is read from afar, as on a projected ranking. */
    lineHeight: Dp = MtsDividerDefaults.LineHeight,
    title: @Composable RowScope.() -> Unit,
) {
    // A separator for the checks of the screenshots too: the same space above and below its title (SeparatorAudit).
    // A long title wraps before the lines are gone: each side keeps at least [TitledDividerMinLine] of line, so it
    // still reads as a separator (Ernesto, 23-dic-2026: "how will it look when the title is long").
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val titleMax = (maxWidth - (TitledDividerMinLine + MtsTheme.spacing.md) * 2).coerceAtLeast(0.dp)
        Row(Modifier.fillMaxWidth().semantics { this[MtsSeparator] = Unit }, verticalAlignment = Alignment.CenterVertically) {
            TitleLine(color, fadeAtStart = true, lineHeight)
            Box(Modifier.padding(horizontal = MtsTheme.spacing.md).widthIn(max = titleMax)) { Row(content = title) }
            TitleLine(color, fadeAtStart = false, lineHeight)
        }
    }
}

/**
 * The standard titled divider: [title] in CAPITALS, bold and in the link colour, centred on the line, with the same
 * space above and below. It heads a part of a card, a screen or a dialog in place of a diamond divider followed by a
 * title (Ernesto, 2026-12-15). [titleModifier] goes on the text, for a test tag. The title is always in Gang of Three;
 * a title that was there before keeps its own size ([style]), [color] and letters ([allCaps] false), as Ernesto asked
 * on 2026-12-16. [Color.Unspecified] is the colour of the text around it.
 */
@Composable
fun MtsTitledDivider(
    title: String,
    modifier: Modifier = Modifier,
    titleModifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium.emphasized(),
    color: Color = MtsTheme.colors.link,
    allCaps: Boolean = true,
) {
    MtsTitledDivider(modifier.padding(vertical = MtsTheme.spacing.sm)) {
        Text(
            if (allCaps) title.uppercase() else title,
            titleModifier,
            // Always in Gang of Three, the font of the titles (Ernesto, 2026-12-16). Under titleMedium it reads badly.
            style = style.copy(fontFamily = MaterialTheme.typography.titleMedium.fontFamily),
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

/** The least line on each side of a titled divider, however long its title. */
private val TitledDividerMinLine = 32.dp

@Composable
private fun RowScope.TitleLine(color: Color, fadeAtStart: Boolean, lineHeight: Dp = MtsDividerDefaults.LineHeight) {
    Canvas(Modifier.weight(1f).height(lineHeight)) {
        val brush = if (fadeAtStart) {
            Brush.horizontalGradient(0f to Color.Transparent, 0.5f to color, 1f to color)
        } else {
            Brush.horizontalGradient(0f to color, 0.5f to color, 1f to Color.Transparent)
        }
        drawLine(brush, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), lineHeight.toPx())
    }
}
