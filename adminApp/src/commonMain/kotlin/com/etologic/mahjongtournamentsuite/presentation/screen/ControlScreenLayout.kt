package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRoundTabs
import com.etologic.mahjongtournamentsuite.presentation.components.StaggeredColumns
import com.etologic.mahjongtournamentsuite.presentation.components.screenLayout

/** The narrowest column of [ControlCardsGrid]: on a narrower screen the cards go one under the other. */
internal val CONTROL_CARD_MIN_WIDTH = 420.dp

/**
 * The rounds of a control screen (Ranking, Timer and QR control) as tabs in the color of the top bar and joined to it,
 * as in the tournament (Ernesto, 2026-11-30). They stay centered while they fit and scroll sideways when they do not.
 * [enabled] tells which rounds can be chosen; [leading] and [trailing] add icons before and after the name of a round,
 * such as the play of the round in play and its status. [focusRequester] goes to the selected tab.
 */
@Composable
internal fun ControlRoundTabs(
    numRounds: Int,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: (Int) -> Boolean = { true },
    focusRequester: FocusRequester? = null,
    leading: @Composable (Int) -> Unit = {},
    trailing: @Composable (Int) -> Unit = {},
) {
    MtsRoundTabs(
        rounds = (1..numRounds).toList(),
        selected = selected,
        onSelect = { round -> round?.let(onSelect) },
        modifier = modifier,
        enabled = enabled,
        focusRequester = focusRequester,
        leading = leading,
        trailing = trailing,
    )
}

/**
 * The cards of a control screen over the whole width, in columns of at least [CONTROL_CARD_MIN_WIDTH] that fill like
 * the statistics: each card goes into the shortest column, and on a narrow screen they go one under the other
 * (Ernesto, 2026-11-30). [content] gets the number of columns, to order the cards by it.
 */
@Composable
internal fun ControlCardsGrid(modifier: Modifier = Modifier, content: @Composable (columns: Int) -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = screenLayout.screenGutter, vertical = screenLayout.sectionGap)) {
        val gap = screenLayout.sectionGap
        val columns = ((maxWidth + gap) / (CONTROL_CARD_MIN_WIDTH + gap)).toInt().coerceAtLeast(1)
        StaggeredColumns(
            modifier = Modifier.fillMaxWidth(),
            minColumnWidth = CONTROL_CARD_MIN_WIDTH,
            spacing = gap,
            content = { content(columns) },
        )
    }
}
