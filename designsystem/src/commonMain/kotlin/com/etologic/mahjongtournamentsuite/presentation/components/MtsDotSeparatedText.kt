package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified

/** The separator between the blocks of a line: "16 players · 2 selected". */
const val MTS_DOT_SEPARATOR = " · "

/** The blocks of [text], split at its " · ", each but the last with its dot at the end: a line never starts with a dot. */
fun dotSeparatedBlocks(text: String): List<String> {
    val parts = text.split(MTS_DOT_SEPARATOR)
    return parts.mapIndexed { index, part -> if (index < parts.lastIndex) "$part ·" else part }
}

/**
 * A text of blocks separated by " · " that folds between whole blocks, never between the words of one block, and each
 * line but the last ends with its dot (Ernesto, 16-dic-2026). A block too long for a line folds by its words. Screen
 * readers and tests read the whole [text] at once. A text with no " · " is a plain [Text].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MtsDotSeparatedText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
) {
    if (MTS_DOT_SEPARATOR !in text) {
        Text(text, modifier, style = style, color = color, textAlign = textAlign)
        return
    }
    FlowRow(
        modifier.clearAndSetSemantics { this.text = AnnotatedString(text) },
        horizontalArrangement = Arrangement.spacedBy(
            dotBlockGap(style),
            if (textAlign == TextAlign.Center) Alignment.CenterHorizontally else Alignment.Start,
        ),
    ) {
        DotSeparatedBlocks(text, style, color)
    }
}

/**
 * The blocks of [text] as items of a FlowRow that already holds more (a count before a checkbox): each block stays whole
 * and keeps its dot at the end. Put [trailingDot] when an item follows the last block.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FlowRowScope.DotSeparatedBlocks(
    text: String,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    trailingDot: Boolean = false,
) {
    val blocks = dotSeparatedBlocks(text)
    blocks.forEachIndexed { index, block ->
        Text(if (trailingDot && index == blocks.lastIndex) "$block ·" else block, style = style, color = color)
    }
}

/** The width of a space in [style]: the gap between two blocks. */
@Composable
private fun dotBlockGap(style: TextStyle): Dp {
    val fontSize = LocalTextStyle.current.merge(style).fontSize
    if (!fontSize.isSpecified) return 4.dp
    return with(LocalDensity.current) { (fontSize * SPACE_WIDTH_EM).toDp() }
}

/** About the width of a space of the text fonts, in em. */
private const val SPACE_WIDTH_EM = 0.28f
