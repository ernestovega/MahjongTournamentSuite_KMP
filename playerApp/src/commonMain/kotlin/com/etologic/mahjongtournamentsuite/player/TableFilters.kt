package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.MenuChoiceButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRoundTabs
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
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

/**
 * The rounds as tabs, joined to the tabs of the tournament, and under them the search field and the status choice,
 * above a long table list. The tabs are as wide as the list; the search and the status keep the margins of the list.
 */
@Composable
internal fun TableFilterBar(
    filter: TableFilter,
    onChange: (TableFilter) -> Unit,
    rounds: List<Int>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        // The rounds as tabs, as in the tournament of the admin app and in Timer control (Ernesto, 2026-12-14), in place
        // of the "All rounds" button: one tap to change the round.
        MtsRoundTabs(
            rounds = rounds,
            selected = filter.round,
            onSelect = { onChange(filter.copy(round = it)) },
            allLabel = stringResource(Res.string.table_filter_all_rounds),
        )
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MtsSearchBox(
                value = filter.query,
                onValueChange = { onChange(filter.copy(query = it)) },
                searchDescription = stringResource(Res.string.filter_search_label),
                clearDescription = stringResource(Res.string.filter_clear),
                tag = TABLE_SEARCH_TAG,
                onClear = { onChange(filter.copy(query = "", status = null)) },
            )
            if (MtsTheme.windowWidth.isCompact) {
                // On a phone, a button that opens its list, as the round of the ranking: no field box with a title above
                // it, which looked heavy (Ernesto, 10-dic-2026). It says what it chooses: "All statuses", "Playing"…
                // Centered under the search. Each status has the color of the header of its table cards, in the menu.
                val statusOptions = listOf(SelectOption("", stringResource(Res.string.table_filter_all_statuses))) +
                    TableStatus.entries.map { SelectOption(it.name, stringResource(it.label), color = it.color()) }
                MenuChoiceButton(
                    options = statusOptions,
                    selected = filter.status?.name.orEmpty(),
                    onSelect = { name -> onChange(filter.copy(status = TableStatus.entries.firstOrNull { it.name == name })) },
                    tag = TABLE_STATUS_FILTER_TAG,
                )
            } else {
                // On a bigger screen every status is a filter button in sight, one tap away (Ernesto, 18-dic-2026), and
                // only one is chosen at a time; a tap on the chosen one goes back to all of them. Centered under the
                // search; they wrap to a new line when they do not fit, so every label shows whole.
                FlowRow(
                    Modifier.testTag(TABLE_STATUS_FILTER_TAG),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    (listOf<TableStatus?>(null) + TableStatus.entries).forEach { status ->
                        MtsFilterChip(
                            selected = filter.status == status,
                            onClick = { onChange(filter.copy(status = if (filter.status == status) null else status)) },
                            label = { ButtonText(stringResource(status?.label ?: Res.string.table_filter_all_statuses), maxLines = 1) },
                            modifier = Modifier.testTag(tableStatusChipTag(status)),
                        )
                    }
                }
            }
        }
    }
}

/** The test tag of the button that chooses the status of the tables of the list. */
internal const val TABLE_STATUS_FILTER_TAG = "table-status-filter"

/** The test tag of the filter button of [status] on a big screen, or of every status when [status] is null. */
internal fun tableStatusChipTag(status: TableStatus?): String = "table-status-${status?.name?.lowercase() ?: "all"}"

/** The test tag of the search field of the table list. */
internal const val TABLE_SEARCH_TAG = "table-search"
