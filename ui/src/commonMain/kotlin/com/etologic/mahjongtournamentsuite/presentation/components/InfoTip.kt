package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.more_information
import org.jetbrains.compose.resources.stringResource
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/*
 * Explanatory texts of both apps live in a tooltip behind an info icon, never as text on the screen (Ernesto,
 * 14-dic-2026: "todos esos textos explicativos añaden mucho ruido"). Put the icon right after the title or the label
 * it explains: [TextWithInfo] for a text, [InfoTip] beside any other control.
 * The tooltip opens on hover, while a finger touches the icon, and when the icon gets the focus of the keyboard; Enter
 * and a click open it too and never close it.
 * Write the text in short lines (one idea per line, "• " bullets), and use [boldHelpTitles] for titles in bold.
 */

/** Shows [text] in a tooltip on hover, or while a finger touches [content]. */
@Composable
internal fun HoverTip(text: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AppTooltipBox(text, modifier) { content() }
}

/**
 * The info icon of both apps: it shows [text] in a tooltip. It takes the focus of the keyboard, with the pink focus
 * ring around the icon, and a screen reader reads "More information" as a button.
 * The icon grows with the size of the letters.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoTip(text: AnnotatedString, modifier: Modifier = Modifier, iconSize: Dp = 18.dp) {
    AppTooltipBox(tooltip = { AppPlainTooltip { Text(text) } }, modifier) {
        val interactionSource = remember { MutableInteractionSource() }
        val focused by interactionSource.collectIsFocusedAsState()
        Box(
            Modifier
                .clip(CircleShape)
                .focusRing(focused, CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = { showTooltip() },
                )
                .padding(InfoTipPadding),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Info,
                contentDescription = stringResource(Res.string.more_information),
                modifier = Modifier.size(iconSize.withTextScale()),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** [InfoTip] with a plain [text]. */
@Composable
fun InfoTip(text: String, modifier: Modifier = Modifier, iconSize: Dp = 18.dp) {
    InfoTip(AnnotatedString(text), modifier, iconSize)
}

/** The room around the icon of [InfoTip], for the focus ring. */
private val InfoTipPadding = 2.dp

/**
 * [text] with the [info] icon right after its longest line, also when the text wraps (Ernesto, 2026-12-11): in a Row
 * a text of two lines takes the whole width and leaves the icon far from the words. The icon is centered on the text.
 * Without [info] it is the text alone.
 */
@Composable
fun TextWithInfo(
    text: String,
    info: AnnotatedString?,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    gap: Dp = 4.dp,
) {
    if (info == null) {
        Text(text, modifier, style = style, color = color, textAlign = textAlign)
        return
    }
    val layout = remember { arrayOfNulls<TextLayoutResult>(1) }
    val gapPx = with(LocalDensity.current) { gap.roundToPx() }
    val policy = remember(gapPx, textAlign) { TextWithInfoPolicy(layout, gapPx, textAlign) }
    Layout(
        content = {
            Text(text, style = style, color = color, textAlign = textAlign, onTextLayout = { layout[0] = it })
            InfoTip(info)
        },
        modifier = modifier,
        measurePolicy = policy,
    )
}

/** [TextWithInfo] with a plain [info]. */
@Composable
fun TextWithInfo(
    text: String,
    info: String?,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    gap: Dp = 4.dp,
) {
    TextWithInfo(text, info?.let(::AnnotatedString), modifier, style, color, textAlign, gap)
}

/**
 * The centered title of a dialog with an [info] icon right after it, for the explanation of the dialog, like
 * MtsDialogTitle with its optional [subtitle].
 */
@Composable
fun MtsDialogTitleWithInfo(text: String, info: String, modifier: Modifier = Modifier, subtitle: String? = null) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        TextWithInfo(text, info, style = LocalTextStyle.current.holdingTitle(), gap = 8.dp)
        subtitle?.let {
            Text(it, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** Places the text of [TextWithInfo] and its icon right after the longest line of the text. */
private class TextWithInfoPolicy(
    private val layout: Array<TextLayoutResult?>,
    private val gapPx: Int,
    private val textAlign: TextAlign,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val icon = measurables[1].measure(Constraints())
        val side = icon.width + gapPx
        // With big letters on a narrow screen, the longest word and the icon may not fit side by side: the icon goes
        // under the text, so no word breaks (Ernesto, 6-dic-2026: never break or shrink a word).
        if (constraints.hasBoundedWidth && measurables[0].minIntrinsicWidth(Constraints.Infinity) > constraints.maxWidth - side) {
            return stacked(measurables[0], icon, constraints)
        }
        // Without a bound (an intrinsic measure of the title), the text takes its own width.
        val textMax = if (constraints.hasBoundedWidth) (constraints.maxWidth - side).coerceAtLeast(0) else Constraints.Infinity
        val textPlaceable = measurables[0].measure(Constraints(maxWidth = textMax))
        val result = layout[0]
        val lineLeft = result?.let { r -> floor((0 until r.lineCount).minOf { r.getLineLeft(it) }).toInt() } ?: 0
        val lineRight = result?.let { r -> ceil((0 until r.lineCount).maxOf { r.getLineRight(it) }).toInt() } ?: textPlaceable.width
        val block = lineRight - lineLeft + side
        val width = block.coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = max(textPlaceable.height, icon.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        val start = when (textAlign) {
            TextAlign.Center -> (width - block) / 2
            TextAlign.End, TextAlign.Right -> width - block
            else -> 0
        }
        return layout(width, height) {
            textPlaceable.place(start - lineLeft, (height - textPlaceable.height) / 2)
            icon.place(start + lineRight - lineLeft + gapPx, (height - icon.height) / 2)
        }
    }

    /** The text as wide as it may be, and the icon under it, where the text aligns. */
    private fun MeasureScope.stacked(text: Measurable, icon: Placeable, constraints: Constraints): MeasureResult {
        val textPlaceable = text.measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = max(textPlaceable.width, icon.width).coerceIn(constraints.minWidth, constraints.maxWidth)
        val height = (textPlaceable.height + icon.height).coerceIn(constraints.minHeight, constraints.maxHeight)
        fun x(child: Int) = when (textAlign) {
            TextAlign.Center -> (width - child) / 2
            TextAlign.End, TextAlign.Right -> width - child
            else -> 0
        }
        return layout(width, height) {
            textPlaceable.place(x(textPlaceable.width), 0)
            icon.place(x(icon.width), textPlaceable.height)
        }
    }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int {
        val side = measurables[1].maxIntrinsicWidth(Constraints.Infinity) + gapPx
        val textWidth = if (width == Constraints.Infinity) Constraints.Infinity else (width - side).coerceAtLeast(0)
        return max(measurables[0].maxIntrinsicHeight(textWidth), measurables[1].maxIntrinsicHeight(Constraints.Infinity))
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int = maxIntrinsicHeight(measurables, width)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = measurables[0].maxIntrinsicWidth(height) + measurables[1].maxIntrinsicWidth(height) + gapPx

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int = measurables[0].minIntrinsicWidth(height) + measurables[1].minIntrinsicWidth(height) + gapPx
}
