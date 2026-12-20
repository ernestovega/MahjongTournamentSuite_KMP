package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * The main action of a screen at the right end of its top bar (proposal of 2026-12-20): the same icon over a label as
 * the other buttons of the bar. [containerColor] gives it a fill when it must stand out, such as Save.
 */
@Composable
internal fun TopBarPrimaryButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = MtsTheme.colors.onHeader,
) {
    AppTopBarButton(
        text = label,
        icon = icon,
        onClick = onClick,
        enabled = enabled,
        focusRequester = focusRequester,
        containerColor = if (enabled) containerColor else Color.Unspecified,
        textColor = if (enabled) contentColor else MtsTheme.colors.onHeader,
        modifier = modifier,
    )
}
