package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.MenuChoiceButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.round_n
import mahjongtournamentsuite.playerapp.generated.resources.status_finished
import mahjongtournamentsuite.playerapp.generated.resources.table_filter_all_rounds
import mahjongtournamentsuite.playerapp.generated.resources.table_filter_all_statuses
import mahjongtournamentsuite.playerapp.generated.resources.table_status_not_started
import mahjongtournamentsuite.playerapp.generated.resources.table_status_playing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The state of a table, as the color of its card shows it. */
internal enum class TableStatus(val label: StringResource) {
    NOT_STARTED(Res.string.table_status_not_started),
    PLAYING(Res.string.table_status_playing),
    FINISHED(Res.string.status_finished),
}

/** The text color of a table status. It matches the header of the table cards. */
@Composable
internal fun TableStatus.color(): Color = when (this) {
    TableStatus.NOT_STARTED -> MaterialTheme.colorScheme.onSurfaceVariant
    TableStatus.PLAYING -> MaterialTheme.colorScheme.tertiary
    TableStatus.FINISHED -> MtsTheme.colors.link
}

internal val PlayerTable.status: TableStatus
    get() = when {
        isComplete -> TableStatus.FINISHED
        doneHands > 0 -> TableStatus.PLAYING
        else -> TableStatus.NOT_STARTED
    }

/**
 * The filters of a table list. They combine: a table shows when it passes all of them.
 * The search takes a table number or parts of the names of its players. A null value lets every table through.
 */
internal data class TableFilter(
    val query: String = "",
    val round: Int? = null,
    val status: TableStatus? = null,
) {
    val isActive: Boolean get() = this != TableFilter()

    /** A short text for the saved state of the screen. */
    fun encode(): String = listOf(query.replace('|', ' '), round?.toString().orEmpty(), status?.name.orEmpty()).joinToString("|")

    companion object {
        fun decode(text: String?): TableFilter {
            val parts = text?.split('|') ?: return TableFilter()
            if (parts.size != 3) return TableFilter()
            return TableFilter(
                query = parts[0],
                round = parts[1].toIntOrNull(),
                status = TableStatus.entries.firstOrNull { it.name == parts[2] },
            )
        }
    }
}

/**
 * True when the table passes every filter. A number in the search is a table number. Every other word must be in the
 * name of one of the players of the table, without case or accents. [names] gives the names of the players of a table.
 */
internal fun TableFilter.accepts(table: PlayerTable, names: List<String>): Boolean {
    if (round != null && table.roundId != round) return false
    if (status != null && table.status != status) return false
    val words = query.split(' ', '\t').map(::normalizeSearchText).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val text = names.joinToString(" ") { normalizeSearchText(it) }
    return words.all { word -> word.toIntOrNull()?.let { it == table.tableId } ?: (word in text) }
}

/** The tables of [tables] that pass the filter. */
internal fun TableFilter.apply(view: PlayerTournamentView, tables: List<PlayerTable>): List<PlayerTable> {
    if (!isActive) return tables
    return tables.filter { table -> accepts(table, table.playerSlots().map(view::nameOf)) }
}

/** The search field and the round and status dropdowns above a long table list. */
@Composable
internal fun TableFilterBar(
    filter: TableFilter,
    onChange: (TableFilter) -> Unit,
    rounds: List<Int>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        MtsSearchBox(
            value = filter.query,
            onValueChange = { onChange(filter.copy(query = it)) },
            searchDescription = stringResource(Res.string.filter_search_label),
            clearDescription = stringResource(Res.string.filter_clear),
            tag = TABLE_SEARCH_TAG,
            onClear = { onChange(TableFilter()) },
        )
        // Two buttons that open their list, as the round of the ranking: no field boxes with titles above them, which
        // looked heavy (Ernesto, 10-dic-2026). Each button says what it chooses: "All rounds", "Round 4", "Playing"…
        // Centered under the search (Ernesto, 10-dic-2026).
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val roundOptions = listOf(SelectOption(0, stringResource(Res.string.table_filter_all_rounds))) +
                rounds.map { SelectOption(it, stringResource(Res.string.round_n, it)) }
            MenuChoiceButton(
                options = roundOptions,
                selected = filter.round ?: 0,
                onSelect = { onChange(filter.copy(round = it.takeIf { round -> round > 0 })) },
                tag = TABLE_ROUND_FILTER_TAG,
            )
            // Each status has the color of the header of its table cards, in the menu.
            val statusOptions = listOf(SelectOption("", stringResource(Res.string.table_filter_all_statuses))) +
                TableStatus.entries.map { SelectOption(it.name, stringResource(it.label), color = it.color()) }
            MenuChoiceButton(
                options = statusOptions,
                selected = filter.status?.name.orEmpty(),
                onSelect = { name -> onChange(filter.copy(status = TableStatus.entries.firstOrNull { it.name == name })) },
                tag = TABLE_STATUS_FILTER_TAG,
            )
        }
    }
}

/** The test tag of the button that chooses the round of the table list. */
internal const val TABLE_ROUND_FILTER_TAG = "table-round-filter"

/** The test tag of the button that chooses the status of the tables of the list. */
internal const val TABLE_STATUS_FILTER_TAG = "table-status-filter"

/** The test tag of the search field of the table list. */
internal const val TABLE_SEARCH_TAG = "table-search"
