package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsSpacing
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.top_bar_more
import org.jetbrains.compose.resources.stringResource

/**
 * A "More" button with three dots at the end of the top bar. Its menu shows [content]: top bar buttons, which draw as
 * menu items there. It keeps the top bar light when a screen has many buttons.
 * On a phone the top bar is already a three-dots menu, so [content] goes into it below a divider, with no second menu.
 * A button that opens a dialog keeps the dialog state outside the button: the menu leaves the composition when it closes.
 */
@Composable
fun AppTopBarMoreMenu(content: @Composable () -> Unit) {
    if (LocalTopBarMenu.current != null) {
        MtsDivider()
        content()
        return
    }
    var open by remember { mutableStateOf(false) }
    Box {
        AppTopBarButton(
            text = stringResource(Res.string.top_bar_more),
            icon = Icons.Default.MoreVert,
            onClick = { open = true },
        )
        MtsDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            CompositionLocalProvider(LocalTopBarMenu provides TopBarMenuScope { open = false }) { content() }
        }
    }
}

/**
 * A line of small grey text at the end of a More menu: information for support, such as the revision of the data.
 * It closes nothing. With a [copyValue], a tap copies it ("r123"), with a short notice (Ernesto, 2026-12-01).
 */
@Composable
fun AppTopBarMenuNote(text: String, copyValue: String? = null, copyKind: CopiedValue = CopiedValue.DATA_REVISION) {
    // The item above keeps less empty room under its letters as they grow, and this small text more over its own:
    // with big letters the room over the note shrinks, so the line stays in the middle (Ernesto, 14-dic-2026).
    val top = (MtsSpacing.sm - 3.dp) * (2f - LocalDensity.current.fontScale).coerceIn(0f, 1f)
    MtsDivider()
    CopyableText(
        text = text,
        value = copyValue.orEmpty(),
        kind = copyKind,
        modifier = Modifier.padding(start = MtsSpacing.lg - 3.dp, end = MtsSpacing.lg - 3.dp, top = top, bottom = MtsSpacing.sm - 3.dp),
        textModifier = Modifier.padding(3.dp),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
