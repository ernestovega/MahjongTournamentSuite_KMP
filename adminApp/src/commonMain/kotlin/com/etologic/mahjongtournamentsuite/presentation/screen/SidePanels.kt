package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.close
import org.jetbrains.compose.resources.stringResource

/** From this width a list shows its filters in a panel at its left, as Players does. */
internal val SidePanelFiltersMinWidth = 900.dp

/** From this width a list shows the details of the open row in a panel at its right; below, over the whole screen. */
internal val SidePanelDetailMinWidth = 1240.dp

private val SidePanelFiltersWidth = 272.dp
internal val SidePanelDetailWidth = 400.dp

/** The test tag of the panel of the filters at the left of a list. */
internal const val SIDE_FILTERS_PANEL_TAG = "sideFiltersPanel"

/** The test tag of the panel of the details at the right of a list. */
internal const val SIDE_DETAIL_PANEL_TAG = "sideDetailPanel"

/**
 * A list with the panels of Players (Ernesto, 2026-12-02): a wide window shows the [filters] at the left of the list, and
 * a wider one the [detail] of the open row at its right. A narrower window keeps the FILTERS button of the list, and the
 * details open over the whole screen. [detail] is null while no row is open; it gets whether it shows beside the list.
 * [list] gets whether the filters show beside it, so it hides its FILTERS button then.
 */
@Composable
internal fun ListWithSidePanels(
    filters: @Composable ColumnScope.() -> Unit,
    detail: (@Composable (beside: Boolean) -> Unit)?,
    detailWidth: Dp = SidePanelDetailWidth,
    list: @Composable (filtersBeside: Boolean) -> Unit,
) {
    val compact = LocalCompactLayout.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val filtersBeside = !compact && maxWidth >= SidePanelFiltersMinWidth
        val detailBeside = !compact && maxWidth >= SidePanelDetailMinWidth
        Row(Modifier.fillMaxSize()) {
            if (filtersBeside) {
                ScrollableColumnWithScrollbar(
                    state = rememberScrollState(),
                    modifier = Modifier.width(SidePanelFiltersWidth).fillMaxHeight().testTag(SIDE_FILTERS_PANEL_TAG).appFocusGroup(),
                    contentPadding = PaddingValues(start = 16.dp, top = 24.dp, end = 16.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) { filters() }
                VerticalDivider()
            }
            Box(Modifier.weight(1f).fillMaxHeight()) { list(filtersBeside) }
            if (detail != null && detailBeside) {
                VerticalDivider()
                Box(Modifier.width(detailWidth).fillMaxHeight().testTag(SIDE_DETAIL_PANEL_TAG)) { detail(true) }
            }
        }
        if (detail != null && !detailBeside) detail(false)
    }
}

/**
 * The details of one row: in the panel at the right of the list, with its title and an X, or over the whole screen with
 * the title in the bar and the back arrow. [content] scrolls; [actions] stay at the end of it.
 */
@Composable
internal fun SideDetail(
    name: String,
    title: String,
    beside: Boolean,
    onClose: () -> Unit,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!beside) {
        PlayersFullPage(name = name, title = title, subtitle = subtitle, onBack = onClose) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = content,
            )
        }
        return
    }
    Column(Modifier.fillMaxSize().appFocusGroup()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            FocusedIconButton(onClick = onClose) { Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.close)) }
        }
        ScrollableColumnWithScrollbar(
            state = rememberScrollState(),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}
