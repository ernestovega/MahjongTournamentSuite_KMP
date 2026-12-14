package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * Editor of one table. It has three separate blocks: a results table
 * (players, scores, points) and a hands table. Every hand shows in the hands table. The block folds.
 */
@Composable
internal fun TableEditorPanel(
    editor: TableManagerEditorState,
    enabled: Boolean,
    playerNamesById: Map<Int, String>,
    modifier: Modifier = Modifier,
    scoreFocusRequester: FocusRequester? = null,
    /** Best hand scores of every other table of the tournament. They decide which hands are tournament best hands. */
    otherTablesBestHandScores: List<Int> = emptyList(),
    /** The title of the results card. By default "Players & results". */
    title: String? = null,
    /** Content above the title of the results card, inside it. */
    header: @Composable (ColumnScope.() -> Unit)? = null,
    /** On a phone, at the far end of the line of the title of the results card. */
    titleEnd: @Composable (() -> Unit)? = null,
) {
    val dependentSectionsEnabled = enabled && editor.hasCompleteSeatPositions
    Column(
        modifier = modifier.fillMaxWidth().appFocusGroup(),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xl),
    ) {
        TableResultsCard(
            editor = editor,
            enabled = enabled,
            dependentEnabled = dependentSectionsEnabled,
            playerNamesById = playerNamesById,
            scoreFocusRequester = scoreFocusRequester,
            otherTablesBestHandScores = otherTablesBestHandScores,
            title = title,
            titleEnd = titleEnd,
            header = header,
        )
        TableHandsCard(
            editor = editor,
            enabled = dependentSectionsEnabled,
            playerNamesById = playerNamesById,
        )
    }
}
