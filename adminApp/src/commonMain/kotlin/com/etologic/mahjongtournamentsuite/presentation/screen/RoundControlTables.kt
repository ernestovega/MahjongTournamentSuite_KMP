package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.RoundControl
import com.etologic.mahjongtournamentsuite.domain.model.RoundControlChange
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import kotlinx.coroutines.delay
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.round_control_complete_selected
import mahjongtournamentsuite.adminapp.generated.resources.round_control_no_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_select_open_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_select_table
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_hands
import mahjongtournamentsuite.adminapp.generated.resources.round_control_table_status
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_completed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_dialog_title
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_help
import mahjongtournamentsuite.adminapp.generated.resources.round_control_tables_open
import mahjongtournamentsuite.adminapp.generated.resources.table
import org.jetbrains.compose.resources.stringResource

/**
 * The tables of the round inside another screen: how many are completed and a button that opens them in a dialog
 * ([TablesDialog]), so the control never scrolls inside the screen (Ernesto, 2026-12-14).
 */
@Composable
internal fun TablesLinkCard(tables: List<TournamentTable>?, onOpen: () -> Unit) {
    RoundControlSection(
        title = stringResource(Res.string.round_control_tables),
        info = stringResource(Res.string.round_control_tables_help),
        modifier = Modifier.fillMaxWidth(),
    ) {
        when {
            tables == null -> AppLoadingCompact()
            tables.isEmpty() -> Text(stringResource(Res.string.round_control_no_tables), Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            else -> Text(
                stringResource(Res.string.round_control_tables_completed, tables.count { it.isCompleted }, tables.size),
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            FocusedButton(onClick = onOpen, enabled = !tables.isNullOrEmpty(), buttonModifier = Modifier.testTag("round_control_open_tables")) {
                ButtonText(stringResource(Res.string.round_control_tables_open))
            }
        }
    }
}

/** The tables of the round, from [TablesLinkCard]. The list scrolls in the dialog, with its help in the title. */
@Composable
internal fun TablesDialog(roundId: Int, onDismiss: () -> Unit, content: @Composable () -> Unit) = TrackedDialog("RoundControlTables") {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            ClosableDialogTitle(
                stringResource(Res.string.round_control_tables_dialog_title, roundId),
                onClose = onDismiss,
                info = stringResource(Res.string.round_control_tables_help),
            )
        },
        text = content,
        // A table of controls: on a phone the dialog takes the width of the screen less a small margin, so the
        // segments of each table keep their words whole (the platform width broke "Geschlossen"). Material caps it at 560 dp.
        modifier = Modifier.padding(horizontal = MtsTheme.spacing.md).testTag("round_control_tables_dialog"),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        // The cross of the title closes it: the list scrolls to the bottom edge (Ernesto, 2026-12-15).
        confirmButton = NoDialogButtons,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TablesList(
    tables: List<TournamentTable>?,
    control: RoundControl,
    enabled: Boolean,
    onChange: (RoundControlChange) -> Unit,
    /** The open tables checked to complete at once. Only open tables can be checked. */
    selected: Set<Int> = emptySet(),
    onSelectedChange: (Set<Int>) -> Unit = {},
    /** "Select open tables" checked every open table of the round. */
    onSelectAll: () -> Unit = {},
    onCompleteSelected: (List<Int>) -> Unit = {},
    /** A table to bring into view once, after Review. */
    scrollTo: Int? = null,
    onScrolled: () -> Unit = {},
) {
    Column(Modifier.fillMaxWidth()) {
        when {
            tables == null -> AppLoadingCompact()
            tables.isEmpty() -> Text(stringResource(Res.string.round_control_no_tables))
            else -> BoxWithConstraints(Modifier.fillMaxWidth()) {
                val wide = maxWidth >= TABLE_ROW_WIDE_MIN_WIDTH
                val openIds = tables.filterNot { it.isCompleted }.map { it.tableId }.toSet()
                // A table that closed (here, by another admin or by the players) leaves the selection.
                val checked = selected intersect openIds
                Column(Modifier.fillMaxWidth()) {
                    if (openIds.isNotEmpty()) {
                        SelectionBar(
                            openCount = openIds.size,
                            selectedCount = checked.size,
                            enabled = enabled,
                            onSelectAll = { all ->
                                onSelectedChange(if (all) openIds else emptySet())
                                if (all) onSelectAll()
                            },
                            onComplete = { onCompleteSelected(checked.sorted()) },
                        )
                    }
                    if (wide) TableRowsHeader()
                    tables.forEachIndexed { index, table ->
                        if (index > 0 || wide || openIds.isNotEmpty()) {
                            // Under the bar of the open tables on a narrow card, the first row starts with the empty band
                            // of its box: sm more over the line keeps it in the middle (Ernesto, 14-dic-2026: always symmetric).
                            val underTheBar = index == 0 && !wide && openIds.isNotEmpty()
                            // Between narrow rows the buttons above end at their border and the box below keeps an empty
                            // band around it: xs more over the line. With big letters the buttons keep a band too.
                            val afterButtons = index > 0 && !wide && !bigLetters()
                            MtsDivider(
                                Modifier.padding(
                                    top = when {
                                        underTheBar -> MtsTheme.spacing.sm
                                        afterButtons -> MtsTheme.spacing.xs
                                        else -> 0.dp
                                    },
                                    // With big letters the buttons above keep a wider band than the box below: sm under the line.
                                    bottom = if (index > 0 && !wide && bigLetters()) MtsTheme.spacing.sm else 0.dp,
                                ),
                            )
                        }
                        val requester = remember { BringIntoViewRequester() }
                        if (scrollTo == table.tableId) {
                            LaunchedEffect(scrollTo) {
                                // Let the round's tables lay out first.
                                delay(100)
                                requester.bringIntoView()
                                onScrolled()
                            }
                        }
                        TableRow(
                            table = table,
                            handsMode = control.tables[table.tableId] ?: ControlMode.AUTO,
                            enabled = enabled,
                            wide = wide,
                            checked = table.tableId in checked,
                            onCheckedChange = { on -> onSelectedChange(if (on) checked + table.tableId else checked - table.tableId) },
                            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(requester).testTag("table_row_${table.tableId}"),
                            onChange = onChange,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Above the tables of a round with open tables: a box that checks every open table, and the button that completes the
 * checked ones at once (Ernesto, 2026-11-29). On a narrow card the button goes under the box.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectionBar(openCount: Int, selectedCount: Int, enabled: Boolean, onSelectAll: (Boolean) -> Unit, onComplete: () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        MtsCheckboxRow(
            text = stringResource(Res.string.round_control_select_open_tables, openCount),
            checked = selectedCount == openCount,
            onCheckedChange = onSelectAll,
            enabled = enabled,
            modifier = Modifier.testTag("tables_select_open"),
        )
        FocusedButton(enabled = enabled && selectedCount > 0, onClick = onComplete, buttonModifier = Modifier.testTag("tables_complete_selected")) {
            ButtonText(stringResource(Res.string.round_control_complete_selected, selectedCount))
        }
    }
}

/** The column titles of the rows, on a wide card. */
@Composable
private fun TableRowsHeader() {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = TABLE_COLUMNS_ARRANGEMENT) {
        val style = MaterialTheme.typography.labelLarge
        Spacer(Modifier.width(TABLE_CHECK_WIDTH))
        Text(stringResource(Res.string.table), style = style.emphasized(), modifier = Modifier.width(TABLE_NAME_WIDTH), textAlign = TextAlign.Center)
        Text(stringResource(Res.string.round_control_table_status), style = style.emphasized(), modifier = Modifier.width(TABLE_STATUS_WIDTH), textAlign = TextAlign.Center)
        Text(stringResource(Res.string.round_control_table_hands), style = style.emphasized(), modifier = Modifier.width(TABLE_HANDS_WIDTH), textAlign = TextAlign.Center)
    }
}

/**
 * One line per table, like a table with columns under [TableRowsHeader]. A narrow card puts the name, centered, on a first line and
 * the status and the hand entry under it, each with its label. The box before the name checks an open table, to
 * complete it with others; a tap on the name checks it too. A completed table has its box off.
 */
@Composable
private fun TableRow(
    table: TournamentTable,
    handsMode: ControlMode,
    enabled: Boolean,
    wide: Boolean,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier,
    onChange: (RoundControlChange) -> Unit,
) {
    val name = "${stringResource(Res.string.table)} ${table.tableId}"
    val selectable = enabled && !table.isCompleted
    val selectDescription = stringResource(Res.string.round_control_select_table, table.tableId)
    if (wide) {
        Row(modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = TABLE_COLUMNS_ARRANGEMENT) {
            // The box has a column of its own, before the names, so each name sits right under the Table title (Ernesto, 2026-11-30).
            Box(
                Modifier
                    .size(TABLE_CHECK_WIDTH)
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = checked, enabled = selectable, role = Role.Checkbox, onValueChange = onCheckedChange)
                    .testTag("table_${table.tableId}_select")
                    .semantics { contentDescription = selectDescription },
                contentAlignment = Alignment.Center,
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = selectable)
            }
            Text(name, style = MaterialTheme.typography.titleSmall.emphasized(), modifier = Modifier.width(TABLE_NAME_WIDTH), textAlign = TextAlign.Center, maxLines = 1)
            StatusSegments(table, enabled, Modifier.width(TABLE_STATUS_WIDTH), onChange)
            HandsSegments(table.tableId, handsMode, enabled, Modifier.width(TABLE_HANDS_WIDTH), onChange)
        }
    } else {
        // The 48dp line of the name already has 14dp of air above its box, so 8dp on top leave a bit more space above
        // the box than the 16dp below the last buttons (Ernesto, 2026-12-12: same padding above and below; 2026-12-14:
        // a bit more space above the separators). Spacing scale only.
        Column(
            modifier.padding(top = MtsTheme.spacing.sm, bottom = MtsTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            // The name stays centered (Ernesto, 2026-11-29) and the box sits at the start; the whole line checks it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .toggleable(value = checked, enabled = selectable, role = Role.Checkbox, onValueChange = onCheckedChange)
                    .testTag("table_${table.tableId}_select")
                    .semantics { contentDescription = selectDescription },
            ) {
                Checkbox(checked = checked, onCheckedChange = null, enabled = selectable, modifier = Modifier.align(Alignment.CenterStart).padding(12.dp))
                Text(
                    name,
                    style = MaterialTheme.typography.titleSmall.emphasized(),
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
                    textAlign = TextAlign.Center,
                )
            }
            LabeledSegments(stringResource(Res.string.round_control_table_status)) { StatusSegments(table, enabled, Modifier.fillMaxWidth(), onChange) }
            LabeledSegments(stringResource(Res.string.round_control_table_hands)) { HandsSegments(table.tableId, handsMode, enabled, Modifier.fillMaxWidth(), onChange) }
        }
    }
}

/** From this width of the card, each table is one line with columns. */
private val TABLE_ROW_WIDE_MIN_WIDTH = 920.dp

/** The column of the boxes that check the tables, before the names. */
private val TABLE_CHECK_WIDTH = 48.dp

/** The column of the table names. */
private val TABLE_NAME_WIDTH = 96.dp

/** The columns of the status and the hand entry: narrow buttons, with wide gaps between the columns. */
private val TABLE_STATUS_WIDTH = 240.dp

private val TABLE_HANDS_WIDTH = 420.dp

/** The columns of the tables, centered with a wide gap between them. */
private val TABLE_COLUMNS_ARRANGEMENT = Arrangement.spacedBy(32.dp, Alignment.CenterHorizontally)
