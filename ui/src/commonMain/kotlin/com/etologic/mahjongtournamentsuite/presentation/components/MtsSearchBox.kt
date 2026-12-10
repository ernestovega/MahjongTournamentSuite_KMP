package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale

/** The padding of a button of the search row that shows only an icon: the magnifier and FILTERS. */
val MtsSearchBoxIconButtonPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)

/**
 * The size of the icon of a button of the search row that shows only an icon. It grows with the letters, but it stays
 * clear of the edges of its button (Ernesto, 10-dic-2026).
 */
val MtsSearchBoxIconSize = 20.dp

/**
 * The one search field of both apps (Ernesto, 2026-12-06/07).
 *
 * - When the field fits beside [trailing] (the FILTERS button, for example), or it is alone, it is always open: a pill
 *   with a magnifier and the word Search ([searchDescription]), and an X only while it has text. Every search field says
 *   only "Search" (Ernesto, 2026-12-10).
 * - When it does not fit, it folds into a button with a magnifier, like the FILTERS button beside it, and both go to the
 *   right. A press opens the field, with the focus and an X; [trailing] then gets `true` and shows only its icon. The X
 *   empties and folds it, and an empty field folds when it loses the focus. It never folds while the person deletes.
 *
 * [modifier] goes on the whole row, [fieldModifier] on the text field itself (a focus requester). [tag] is the test tag of
 * the text field; the button that opens it is "$tag-open".
 */
@Composable
fun MtsSearchBox(
    value: String,
    onValueChange: (String) -> Unit,
    searchDescription: String,
    clearDescription: String,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    tag: String = "search",
    onClear: () -> Unit = {},
    trailing: @Composable RowScope.(iconOnly: Boolean) -> Unit = {},
) {
    var open by rememberSaveable { mutableStateOf(value.isNotEmpty()) }
    val fontScale = LocalDensity.current.fontScale
    SubcomposeLayout(modifier.fillMaxWidth()) { constraints ->
        val gap = 8.dp.roundToPx()
        // Measured only, never placed: without semantics, so tests and screen readers find the buttons once.
        val trailingWidth = subcompose("measure") { Row(Modifier.clearAndSetSemantics { }) { trailing(false) } }
            .maxOfOrNull { it.measure(constraints.copy(minWidth = 0)).width } ?: 0
        // The field fits when it keeps room for the magnifier, a few letters of the hint and the X.
        val fieldMin = (MtsSearchBoxMinFieldWidth * fontScale.coerceAtLeast(1f)).roundToPx()
        val fits = constraints.maxWidth - (if (trailingWidth > 0) trailingWidth + gap else 0) >= fieldMin
        val content = subcompose("content") {
            val unfolded = fits || open || value.isNotEmpty()
            Row(
                Modifier.fillMaxWidth(),
                // Folded, the magnifier and the buttons go to the right.
                horizontalArrangement = Arrangement.spacedBy(8.dp, if (unfolded) Alignment.Start else Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    targetState = unfolded,
                    modifier = if (unfolded) Modifier.weight(1f) else Modifier,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(90)) },
                    label = "search",
                ) { isOpen ->
                    if (!isOpen) {
                        // The same button as FILTERS beside it: the same border and height, also with big letters.
                        DebouncedOutlinedButton(
                            onClick = { open = true },
                            modifier = Modifier.testTag("$tag-open"),
                            contentPadding = MtsSearchBoxIconButtonPadding,
                        ) { Icon(Icons.Default.Search, contentDescription = searchDescription, Modifier.size(MtsSearchBoxIconSize.withTextScale())) }
                    } else {
                        SearchField(
                            value = value,
                            onValueChange = onValueChange,
                            hint = searchDescription,
                            clearDescription = clearDescription,
                            modifier = fieldModifier.testTag(tag),
                            folds = !fits,
                        ) {
                            onValueChange("")
                            onClear()
                            open = false
                        }
                    }
                }
                // With the field open in a row where it does not fit, the buttons beside it show only their icon.
                trailing(unfolded && !fits)
            }
        }.map { it.measure(constraints) }
        val height = content.maxOfOrNull { it.height } ?: 0
        layout(constraints.maxWidth, height) { content.forEach { it.place(0, 0) } }
    }
}

/** Under this width (times the text scale) the field does not fit beside its buttons and folds. */
private val MtsSearchBoxMinFieldWidth = 150.dp

@Composable
private fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    clearDescription: String,
    modifier: Modifier,
    folds: Boolean,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    // A folded field opens with the focus, so the person can type at once.
    LaunchedEffect(Unit) { if (folds) focus.requestFocusIfAttached() }
    val colors = MaterialTheme.colorScheme
    // A pill, like the buttons beside it.
    val shape = ButtonDefaults.outlinedShape
    // The field keeps its own caret and selection. With only the text, a field that is drawn again starts with the caret
    // before the first letter: on the web the next letters went before the first one ("iveL" for "Live").
    var field by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    val shown = if (field.text == value) field else TextFieldValue(value, TextRange(value.length))
    BasicTextField(
        value = shown,
        onValueChange = {
            field = it
            if (it.text != value) onValueChange(it.text)
        },
        modifier = modifier.fillMaxWidth().focusRequester(focus)
            .semantics { contentDescription = hint }
            .onFocusChanged {
                if (it.isFocused) wasFocused = true
                // An empty field folds when the person leaves it.
                if (folds && wasFocused && !it.isFocused && value.isEmpty()) onClose()
                focused = it.isFocused
            },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        decorationBox = { inner ->
            Row(
                Modifier.heightIn(min = 48.dp)
                    .then(if (focused) Modifier.border(2.dp, colors.primary, shape) else Modifier.border(ButtonDefaults.outlinedButtonBorder(true), shape))
                    .padding(start = MtsTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Search, contentDescription = null, Modifier.size(MtsSearchBoxIconSize.withTextScale()), tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f).padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm)) {
                    if (value.isEmpty()) {
                        Text(hint, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    inner()
                }
                if (folds || value.isNotEmpty()) {
                    DebouncedIconButton(onClick = onClose, modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).testTag("search-clear")) {
                        Icon(Icons.Default.Close, contentDescription = clearDescription)
                    }
                } else {
                    Box(Modifier.sizeIn(minWidth = 12.dp))
                }
            }
        },
    )
}
