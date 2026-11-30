package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.key
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRound
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.AppTooltipBox
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTextTab
import com.etologic.mahjongtournamentsuite.presentation.components.SelectMenu
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.bleedHorizontally
import com.etologic.mahjongtournamentsuite.presentation.components.buttonCaps
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.mtsTabContentColor
import com.etologic.mahjongtournamentsuite.presentation.components.mtsTabRowColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.screenLayout
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.preview_tournament
import mahjongtournamentsuite.adminapp.generated.resources.reset_table
import mahjongtournamentsuite.adminapp.generated.resources.round_control_round_in_play
import mahjongtournamentsuite.adminapp.generated.resources.round_control_title
import mahjongtournamentsuite.adminapp.generated.resources.round_n
import mahjongtournamentsuite.adminapp.generated.resources.round_table_header
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.save_and_next_table
import mahjongtournamentsuite.adminapp.generated.resources.table_header
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

/** The stateless body of the tournament screen: the round and table strip, and the editor of the selected table. */
@Composable
internal fun TournamentContent(
    rounds: List<TournamentRound>,
    allTables: List<TournamentTable>,
    tableEditors: Map<Int, TableManagerEditorState>,
    selectedRoundId: Int?,
    selectedTableId: Int?,
    enabled: Boolean,
    playerNamesById: Map<Int, String>,
    roundFocusRequester: FocusRequester,
    scoreFocusRequester: FocusRequester,
    saveFocusRequester: FocusRequester,
    onSelectRound: (Int) -> Unit,
    onSelectTable: (Int) -> Unit,
    onSave: (Int) -> Unit,
    onSaveAndNext: (Int) -> Unit,
    /** Admins can empty a table. Editors do not see the button. */
    canResetTable: Boolean = false,
    onResetTable: (Int) -> Unit = {},
    /**
     * Round control: what the players and the tables of the selected round can do (Ernesto, 2026-11-30). It folds
     * between the round picker and the tables, folded by default. Null for those who cannot use it.
     */
    roundControl: (@Composable () -> Unit)? = null,
    roundControlExpanded: Boolean = false,
    onToggleRoundControl: () -> Unit = {},
    /** One line under the title of the folded Round control: what the players can do and the tables completed. */
    roundControlSummary: String? = null,
    /** The round whose clock runs now, marked with a play icon in its tab. */
    runningRoundId: Int? = null,
) {
    val selectedEditor = selectedTableId?.let { tableEditors[it] }
    val roundTableCount = allTables.count { it.roundId == selectedRoundId }
    val compact = LocalCompactLayout.current
    // Empties the table open. On a phone the button keeps only its icon.
    val resetButton: @Composable (TableManagerEditorState) -> Unit = { editor ->
        if (canResetTable) {
            if (compact) {
                val resetLabel = stringResource(Res.string.reset_table)
                AppTooltipBox(resetLabel) {
                    FocusedIconButton(
                        onClick = { onResetTable(editor.tableId) },
                        enabled = enabled,
                        modifier = Modifier.testTag("resetTableButton"),
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = resetLabel, tint = MaterialTheme.colorScheme.error)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { onResetTable(editor.tableId) },
                    enabled = enabled,
                    modifier = Modifier.testTag("resetTableButton"),
                    colors = MtsButtons.destructiveOutlinedColors(),
                    border = MtsButtons.destructiveBorder(enabled),
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, Modifier.size(18.dp))
                    ButtonText(stringResource(Res.string.reset_table), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
    val tableChips: @Composable (Modifier) -> Unit = { modifier ->
        TableChipsRow(
            allTables = allTables,
            tableEditors = tableEditors,
            selectedRoundId = selectedRoundId,
            selectedTableId = selectedTableId,
            enabled = enabled,
            onSelectTable = onSelectTable,
            modifier = modifier,
        )
    }
    // The rounds are tabs joined to the top bar: everything below is the round chosen (Ernesto, 2026-11-30). Below,
    // Round control, and one card with the tables of the round and the table open, titled with its number only.
    Column(modifier = Modifier.fillMaxSize()) {
        RoundTabs(
            rounds = rounds,
            allTables = allTables,
            selectedRoundId = selectedRoundId,
            runningRoundId = runningRoundId,
            enabled = enabled,
            focusRequester = roundFocusRequester,
            onSelectRound = onSelectRound,
        )
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val scrollState = rememberPersistentScrollState()
            val stickyHost = remember(scrollState) { StickyHeaderHost(scrollState) }
            // The cards reach the sides and the bottom of the window, so their shadows take the whole width and they go
            // out of sight at the edge; the margins of the screen go inside the scroll.
            val gutter = screenLayout.screenGutter
            Column(
                modifier = Modifier
                    .widthIn(max = 1600.dp)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .onGloballyPositioned { stickyHost.viewportTop = it.positionInRoot().y }
                    .verticalScrollWithIndicators(scrollState, MtsScrollbar.Overlay, pinnedStart = { stickyHost.pinnedHeaderEnd() })
                    .testTag("tournament_scroll")
                    .padding(start = gutter, end = gutter, top = screenLayout.sectionGap, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(screenLayout.sectionGap),
            ) {
                if (roundControl != null) {
                    RoundControlCard(
                        expanded = roundControlExpanded,
                        enabled = enabled,
                        summary = roundControlSummary,
                        onToggle = onToggleRoundControl,
                        content = roundControl,
                    )
                }
                if (selectedEditor == null) {
                    Card(modifier = Modifier.fillMaxWidth().appFocusGroup(), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
                        tableChips(Modifier.fillMaxWidth().padding(horizontal = if (compact) 4.dp else 12.dp, vertical = 8.dp))
                    }
                } else {
                    val tableId = selectedEditor.tableId
                    CompositionLocalProvider(LocalStickyHeaderHost provides stickyHost) {
                        TableEditorPanel(
                            editor = selectedEditor,
                            enabled = enabled,
                            playerNamesById = playerNamesById,
                            scoreFocusRequester = scoreFocusRequester,
                            otherTablesBestHandScores = allTables
                                .filterNot { it.roundId == selectedEditor.roundId && it.tableId == tableId }
                                .flatMap { it.bestHandScores },
                            title = stringResource(Res.string.table_header, tableId),
                            header = {
                                Row(Modifier.fillMaxWidth().appFocusGroup(), verticalAlignment = Alignment.CenterVertically) {
                                    tableChips(Modifier.weight(1f))
                                    resetButton(selectedEditor)
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            },
                        )
                    }
                }
            }
            if (selectedEditor != null) {
                val tableId = selectedEditor.tableId
                val accent = MaterialTheme.colorScheme.tertiary
                if (selectedEditor.hasUnsavedChanges) {
                    Row(
                        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = { onSave(tableId) },
                            modifier = Modifier.focusRequester(saveFocusRequester),
                            containerColor = accent,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ) { ButtonText(stringResource(Res.string.save)) }
                        if (roundTableCount > 1) {
                            ExtendedFloatingActionButton(
                                onClick = { onSaveAndNext(tableId) },
                                containerColor = accent,
                                contentColor = MaterialTheme.colorScheme.onTertiary,
                            ) { ButtonText(stringResource(Res.string.save_and_next_table)) }
                        }
                    }
                }
            }
        }
    }
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun TournamentContentPreview() {
    MtsTheme(useDarkTheme = false, adminApp = true) {
        val editor = remember { previewTableManagerEditorState() }
        val tables = listOf(1, 2, 3).map { id ->
            TournamentTable(
                roundId = editor.roundId,
                tableId = id,
                playerIds = listOf(101, 102, 103, 104),
                isCompleted = false,
                useTotalsOnly = false,
                hasProgress = id == editor.tableId,
            )
        }
        AppScaffold(title = stringResource(Res.string.preview_tournament)) {
            TournamentContent(
                rounds = listOf(TournamentRound(1), TournamentRound(editor.roundId)),
                allTables = tables,
                tableEditors = mapOf(editor.tableId to editor),
                selectedRoundId = editor.roundId,
                selectedTableId = editor.tableId,
                enabled = true,
                playerNamesById = previewTablePlayerNamesById(),
                roundFocusRequester = remember { FocusRequester() },
                scoreFocusRequester = remember { FocusRequester() },
                saveFocusRequester = remember { FocusRequester() },
                onSelectRound = {},
                onSelectTable = {},
                onSave = {},
                onSaveAndNext = {},
            )
        }
    }
}

/**
 * Returns the table to open after [currentId]. It prefers the next table that needs data and wraps around.
 * When every table has data, it returns the table after [currentId], or null for the last table.
 */
internal fun nextTableToOpen(tableIds: List<Int>, currentId: Int, needsData: (Int) -> Boolean): Int? {
    val index = tableIds.indexOf(currentId)
    if (index < 0) return tableIds.firstOrNull()
    val following = tableIds.drop(index + 1) + tableIds.take(index)
    return following.firstOrNull(needsData) ?: tableIds.getOrNull(index + 1)
}

/**
 * The rounds, as tabs in the color of the top bar and joined to it. They stay centered while they fit, and scroll
 * sideways when they do not (Ernesto, 2026-11-30). Each tab shows the status of its round, and the round in play a
 * play icon.
 */
@Composable
private fun RoundTabs(
    rounds: List<TournamentRound>,
    allTables: List<TournamentTable>,
    selectedRoundId: Int?,
    runningRoundId: Int?,
    enabled: Boolean,
    focusRequester: FocusRequester,
    onSelectRound: (Int) -> Unit,
) {
    val content = mtsTabContentColor()
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth().background(mtsTabRowColor()).testTag("round_tabs")) {
        Row(
            modifier = Modifier
                .horizontalScrollWithIndicators(scroll)
                .widthIn(min = maxWidth)
                .padding(horizontal = MtsTheme.spacing.sm)
                .appFocusGroup(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CompositionLocalProvider(LocalContentColor provides content) {
                rounds.forEach { round ->
                    val selected = round.roundId == selectedRoundId
                    MtsTextTab(
                        selected = selected,
                        onClick = { onSelectRound(round.roundId) },
                        enabled = enabled,
                        modifier = Modifier
                            .testTag("round_tab_${round.roundId}")
                            .then(if (selected) Modifier.focusRequester(focusRequester) else Modifier)
                            .drawBehind {
                                if (selected) {
                                    val height = 3.dp.toPx()
                                    val inset = 12.dp.toPx()
                                    drawRoundRect(
                                        color = content,
                                        topLeft = Offset(inset, size.height - height),
                                        size = Size(size.width - inset * 2, height),
                                        cornerRadius = CornerRadius(height, height),
                                    )
                                }
                            },
                        text = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
                                modifier = Modifier.alpha(if (selected) 1f else 0.72f),
                            ) {
                                if (round.roundId == runningRoundId) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = stringResource(Res.string.round_control_round_in_play),
                                        tint = content,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                // In capitals, like every tab (Ernesto, 2026-11-25). Readers and tests get it as written.
                                val title = stringResource(Res.string.round_n, round.roundId)
                                Text(
                                    buttonCaps(title),
                                    modifier = Modifier.clearAndSetSemantics { text = AnnotatedString(title) },
                                    color = content,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                                StatusIconWithTooltip(roundCompletionStatus(allTables.filter { it.roundId == round.roundId }))
                            }
                        },
                    )
                }
            }
        }
    }
}

/** Round control of the round chosen: folded by default, with a line that says how the round is. */
@Composable
private fun RoundControlCard(
    expanded: Boolean,
    enabled: Boolean,
    summary: String?,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val compact = LocalCompactLayout.current
    Card(
        onClick = onToggle,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().appFocusGroup().testTag("round_control_fold"),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        ) {
            Icon(Icons.Default.Tune, contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.round_control_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                if (!expanded && summary != null) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("round_control_summary"),
                    )
                }
            }
            Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, contentDescription = null)
        }
        if (expanded) {
            // The control scrolls inside a fixed height, so the table below keeps room.
            Box(Modifier.fillMaxWidth().height(if (compact) ROUND_CONTROL_COMPACT_HEIGHT else ROUND_CONTROL_HEIGHT)) { content() }
        }
    }
}

/** The height of the unfolded Round control, which scrolls inside. */
private val ROUND_CONTROL_HEIGHT = 460.dp
private val ROUND_CONTROL_COMPACT_HEIGHT = 420.dp

/** The tables of the round chosen, centered while they fit. */
@Composable
private fun TableChipsRow(
    allTables: List<TournamentTable>,
    tableEditors: Map<Int, TableManagerEditorState>,
    selectedRoundId: Int?,
    selectedTableId: Int?,
    enabled: Boolean,
    onSelectTable: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tables = allTables.filter { it.roundId == selectedRoundId }.sortedBy { it.tableId }
    val chipsState = rememberLazyListState()
    val selectedChipIndex = tables.indexOfFirst { it.tableId == selectedTableId }
    // Bring the selected table into view, e.g. when entering a tournament with a table saved from before.
    LaunchedEffect(selectedRoundId, selectedChipIndex) {
        if (selectedChipIndex < 0) return@LaunchedEffect
        val layout = chipsState.layoutInfo
        val visible = layout.visibleItemsInfo.firstOrNull { it.index == selectedChipIndex }
        val fullyVisible = visible != null &&
            visible.offset >= layout.viewportStartOffset &&
            visible.offset + visible.size <= layout.viewportEndOffset
        when {
            fullyVisible -> Unit
            // First layout (just entered the tournament): jump straight there.
            layout.visibleItemsInfo.isEmpty() -> chipsState.scrollToItem(selectedChipIndex)
            else -> chipsState.animateScrollToItem(selectedChipIndex)
        }
    }
    run {
        LazyRow(
            state = chipsState,
            modifier = modifier.scrollIndicators(chipsState, Orientation.Horizontal),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(tables, key = { _, table -> table.tableId }) { index, table ->
                val editor = tableEditors[table.tableId]
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (index > 0) {
                        Box(Modifier.height(24.dp).width(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                    }
                    TableChip(
                        label = "${table.tableId}",
                        status = editor?.completionStatus ?: tableCompletionStatus(table),
                        hasUnsavedChanges = editor?.hasUnsavedChanges == true,
                        selected = table.tableId == selectedTableId,
                        // A table that is not loaded yet stays disabled until its data arrives.
                        enabled = enabled && editor != null,
                        onClick = { onSelectTable(table.tableId) },
                        loaded = editor != null,
                        modifier = Modifier.testTag("table-chip-${table.tableId}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun TableChip(
    label: String,
    status: CompletionStatus,
    hasUnsavedChanges: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    loaded: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    FocusHighlightContainer(modifier = Modifier, interactionSource = interactionSource, lightsUpContent = true) {
        Surface(
            modifier = modifier
                .alpha(if (loaded) 1f else 0.38f)
                .clickable(interactionSource = interactionSource, indication = null, enabled = enabled, onClick = onClick)
                .activateOnEnter(enabled = enabled, onClick = onClick),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
            shape = MaterialTheme.shapes.small,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else LocalContentColor.current,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                StatusIconWithTooltip(status = status)
                if (hasUnsavedChanges) {
                    // Marks a table with changes that are not saved yet.
                    Box(
                        Modifier.size(8.dp).background(MaterialTheme.colorScheme.tertiary, CircleShape),
                    )
                }
            }
        }
    }
}
