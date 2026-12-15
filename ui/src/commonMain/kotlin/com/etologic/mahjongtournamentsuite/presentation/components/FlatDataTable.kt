package com.etologic.mahjongtournamentsuite.presentation.components
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.actions
import org.jetbrains.compose.resources.stringResource

@Composable
fun DataTableHeaderRow(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Table column titles are always bold and centered in their column, in every table. */
@Composable
fun dataTableHeaderStyle(base: TextStyle = MaterialTheme.typography.labelLarge): TextStyle = base.copy(textAlign = TextAlign.Center).emphasized()

/**
 * The width of a column that has to show its [title] and every one of its [values] whole, on one line: an EMA number,
 * a short status. Measured with the user's font size, so the column grows with the text instead of cutting it.
 */
@Composable
fun dataTableColumnWidth(title: String, vararg values: String): Dp {
    val measurer = rememberTextMeasurer()
    val headerStyle = dataTableHeaderStyle()
    val valueStyle = LocalTextStyle.current
    val density = LocalDensity.current
    val all = values.toList()
    return remember(title, all, headerStyle, valueStyle, density) {
        val widest = maxOf(
            measurer.measure(title, headerStyle, maxLines = 1).size.width,
            all.maxOfOrNull { measurer.measure(it, valueStyle, maxLines = 1).size.width } ?: 0,
        )
        with(density) { widest.toDp() } + DataTableColumnSlack
    }
}

/**
 * The width of a column whose [texts] may take more lines but never break a word: its widest word, in [style]. A column
 * title on two lines ("Highest hand"), a status label.
 */
@Composable
fun dataTableWordsWidth(vararg texts: String, style: TextStyle = dataTableHeaderStyle()): Dp {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val words = texts.flatMap { it.split(' ', '\n') }.filter { it.isNotBlank() }
    return remember(words, style, density) {
        val widest = words.maxOfOrNull { measurer.measure(it, style, maxLines = 1).size.width } ?: 0
        with(density) { widest.toDp() } + DataTableColumnSlack
    }
}

// Rounding between measuring and drawing must never send the last letter to a second line.
private val DataTableColumnSlack = 4.dp

/** One column title of a table: bold and centered in its column. */
@Composable
fun DataTableHeaderText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    maxLines: Int = 2,
) {
    Text(
        text = text,
        modifier = modifier,
        style = dataTableHeaderStyle(style),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun DataTableRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    clickFocusable: Boolean = true,
    highlighted: Boolean = false,
    backgroundColor: Color = Color.Transparent,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(12.dp),
    /** A second line under the row, inside its hover, highlight and click, like the tables of a player. */
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    // Grey, never a pale green (Ernesto, 2026-11-27 and 2026-12-02): the light containers of the theme.
    val hoverColor = MaterialTheme.colorScheme.secondaryContainer
    // The focus lights the row only while the keyboard is in use: with the mouse only the hover shows.
    val keyboard = keyboardInUse()
    val resolvedBackgroundColor = if (isHovered || (isFocused && keyboard) || highlighted) hoverColor else backgroundColor

    val interactiveModifier = if (onClick == null) {
        Modifier.hoverable(interactionSource = interactionSource)
    } else {
        Modifier
            .hoverable(interactionSource = interactionSource)
            .then(if (clickFocusable) Modifier.focusOnMousePress() else Modifier)
            .focusProperties { canFocus = clickFocusable }
            .onPreviewKeyEvent { event ->
                if (!clickFocusable || event.type != KeyEventType.KeyDown) {
                    return@onPreviewKeyEvent false
                }
                when (event.key) {
                    Key.Enter, Key.NumPadEnter -> {
                        onClick()
                        true
                    }
                    else -> false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
    }

    if (footer == null) {
        Row(
            modifier = modifier
                .entrance()
                .fillMaxWidth()
                .background(resolvedBackgroundColor)
                .then(interactiveModifier)
                .padding(contentPadding),
            horizontalArrangement = horizontalArrangement,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    } else {
        Column(
            modifier = modifier
                .entrance()
                .fillMaxWidth()
                .background(resolvedBackgroundColor)
                .then(interactiveModifier),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(contentPadding),
                horizontalArrangement = horizontalArrangement,
                verticalAlignment = Alignment.CenterVertically,
                content = content,
            )
            footer()
        }
    }
}

@Composable
fun DataTableDivider(modifier: Modifier = Modifier) {
    MtsDivider(modifier)
}

data class RowActionMenuItem(
    val label: String,
    val enabled: Boolean = true,
    val onClick: () -> Unit,
)

@Composable
fun RowActionsMenu(
    enabled: Boolean,
    items: List<RowActionMenuItem>,
    modifier: Modifier = Modifier,
    buttonIcon: ImageVector = Icons.Default.MoreVert,
    buttonIconSize: Dp = 24.dp,
    buttonContentColor: Color? = null,
    focusRequester: FocusRequester? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    val defaultButtonColors = MtsButtons.textColors()

    FocusedTextButton(
        enabled = enabled,
        onClick = { expanded = true },
        modifier = modifier,
        focusRequester = focusRequester,
        colors = buttonContentColor?.let { ButtonDefaults.textButtonColors(contentColor = it) } ?: defaultButtonColors,
    ) {
        Icon(
            imageVector = buttonIcon,
            contentDescription = stringResource(Res.string.actions),
            modifier = Modifier.size(buttonIconSize),
        )
    }

    MtsDropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
    ) {
        items.forEach { item ->
            DropdownMenuItem(
                text = { Text(item.label) },
                enabled = enabled && item.enabled,
                onClick = {
                    expanded = false
                    item.onClick()
                },
            )
        }
    }
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun FlatDataTablePreview() {
    MtsTheme(useDarkTheme = false) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            DataTableHeaderRow {
                DataTableHeaderText(text = "Column A", modifier = Modifier.weight(1f))
                DataTableHeaderText(text = "Column B", modifier = Modifier.weight(1f))
                Spacer(Modifier.width(44.dp))
            }
            DataTableDivider()
            DataTableRow {
                Text(
                    text = "Row A",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Row B",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                RowActionsMenu(
                    enabled = true,
                    items = listOf(
                        RowActionMenuItem("Open", onClick = {}),
                        RowActionMenuItem("Delete", onClick = {}),
                    ),
                    modifier = Modifier.width(44.dp),
                )
            }
            DataTableDivider()
        }
    }
}
