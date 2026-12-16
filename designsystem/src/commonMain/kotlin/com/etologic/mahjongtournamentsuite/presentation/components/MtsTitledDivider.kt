package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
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
    title: @Composable RowScope.() -> Unit,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TitleLine(color, fadeAtStart = true)
        Box(Modifier.padding(horizontal = MtsTheme.spacing.md)) { Row(content = title) }
        TitleLine(color, fadeAtStart = false)
    }
}

/**
 * The standard titled divider: [title] in CAPITALS, bold and in the link colour, centred on the line, with the same
 * space above and below. It heads a part of a card, a screen or a dialog in place of a diamond divider followed by a
 * title (Ernesto, 2026-12-15). [titleModifier] goes on the text, for a test tag.
 */
@Composable
fun MtsTitledDivider(title: String, modifier: Modifier = Modifier, titleModifier: Modifier = Modifier) {
    MtsTitledDivider(modifier.padding(vertical = MtsTheme.spacing.sm)) {
        Text(
            title.uppercase(),
            titleModifier,
            style = MaterialTheme.typography.titleSmall.emphasized(),
            color = MtsTheme.colors.link,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RowScope.TitleLine(color: Color, fadeAtStart: Boolean) {
    Canvas(Modifier.weight(1f).height(MtsDividerDefaults.LineHeight)) {
        val brush = if (fadeAtStart) {
            Brush.horizontalGradient(0f to Color.Transparent, 0.5f to color, 1f to color)
        } else {
            Brush.horizontalGradient(0f to color, 0.5f to color, 1f to Color.Transparent)
        }
        drawLine(brush, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), MtsDividerDefaults.LineHeight.toPx())
    }
}
