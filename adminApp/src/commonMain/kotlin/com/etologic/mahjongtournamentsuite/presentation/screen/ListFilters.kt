package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.filters_show
import mahjongtournamentsuite.adminapp.generated.resources.filters_show_n
import mahjongtournamentsuite.adminapp.generated.resources.players_filters
import mahjongtournamentsuite.adminapp.generated.resources.players_filters_count
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton

/**
 * The FILTERS button beside the search of a list, as in Players, with how many filters are on. It opens a [FiltersPage]
 * (Ernesto, 2026-12-02: every list filters the same way).
 */
@Composable
internal fun FiltersButton(activeCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier, buttonModifier = Modifier.testTag(FILTERS_BUTTON_TAG)) {
        Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(18.dp.withTextScale()))
        ButtonText(
            if (activeCount == 0) stringResource(Res.string.players_filters) else stringResource(Res.string.players_filters_count, activeCount),
            Modifier.padding(start = 8.dp),
        )
    }
}

/**
 * The filters of a list over the whole screen, as the filters of Players on a phone. The list follows every change
 * at once; the bottom button closes the page, with the number of rows shown when the list knows it ([shownCount]).
 */
@Composable
internal fun FiltersPage(
    name: String,
    shownCount: Int?,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    PlayersFullPage(
        name = name,
        title = stringResource(Res.string.players_filters),
        onBack = onBack,
        bottomBar = {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth(), buttonModifier = Modifier.fillMaxWidth().testTag(FILTERS_SHOW_TAG)) {
                ButtonText(if (shownCount != null) stringResource(Res.string.filters_show_n, shownCount) else stringResource(Res.string.filters_show))
            }
        },
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.widthIn(max = FILTERS_PAGE_MAX_WIDTH).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

/** The test tag of the FILTERS button of a list. */
internal const val FILTERS_BUTTON_TAG = "filtersButton"

/** The test tag of the button that closes the filters page. */
internal const val FILTERS_SHOW_TAG = "filtersShow"

private val FILTERS_PAGE_MAX_WIDTH = 720.dp
