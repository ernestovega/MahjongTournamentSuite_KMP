package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * The menu of every button and field of the apps: a Material dropdown menu that the arrows walk through.
 * A Material menu takes the focus but leaves the arrows to the page, so Down did nothing in a menu (12-dic-2026).
 * Never use the Material `DropdownMenu` directly: `MenuArrowKeysConventionTest` fails when a source file does.
 */
@Composable
fun MtsDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 0.dp),
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier.menuArrowKeys(),
        offset = offset,
        scrollState = scrollState,
        content = content,
    )
}

/**
 * Down and Up move the focus to the next and the previous item of a menu.
 * The menu scrolls to show the focused item. It goes on the content of a menu.
 */
@Composable
fun Modifier.menuArrowKeys(): Modifier {
    val focusManager = LocalFocusManager.current
    return onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (event.key) {
            Key.DirectionDown -> focusManager.moveFocus(FocusDirection.Down) || focusManager.moveFocus(FocusDirection.Next)
            Key.DirectionUp -> focusManager.moveFocus(FocusDirection.Up) || focusManager.moveFocus(FocusDirection.Previous)
            else -> false
        }
    }
}
