package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.ActivityEntry
import com.etologic.mahjongtournamentsuite.domain.model.ActivityFieldChange
import com.etologic.mahjongtournamentsuite.domain.model.ActivityOrigin
import com.etologic.mahjongtournamentsuite.domain.model.ActivitySource
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CopiedValue
import com.etologic.mahjongtournamentsuite.presentation.components.CopyableText
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderRow
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderText
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentLazyListState
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.util.localizedDateTimeOrNull
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_account_send
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_member_add
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_member_remove
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_assign
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_clear_substitution
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_email
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_import
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_player_substitute
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registration_draw
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registration_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_photo
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_registry_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_role_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_round_clock
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_round_control
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_script_run
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_conflict
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_reset
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_table_save
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_team_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_player_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_rename
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_tournament_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_create
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_delete
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_disable
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_enable
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_password_reset
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_permissions
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_photo
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_photo_remove
import mahjongtournamentsuite.adminapp.generated.resources.activity_action_user_update
import mahjongtournamentsuite.adminapp.generated.resources.activity_changes
import mahjongtournamentsuite.adminapp.generated.resources.activity_changes_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_what
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_when
import mahjongtournamentsuite.adminapp.generated.resources.activity_col_who
import mahjongtournamentsuite.adminapp.generated.resources.activity_details
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_editor
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_player
import mahjongtournamentsuite.adminapp.generated.resources.activity_from_system
import mahjongtournamentsuite.adminapp.generated.resources.activity_hand
import mahjongtournamentsuite.adminapp.generated.resources.activity_load_more
import mahjongtournamentsuite.adminapp.generated.resources.activity_loaded_count
import mahjongtournamentsuite.adminapp.generated.resources.activity_no_changes
import mahjongtournamentsuite.adminapp.generated.resources.activity_none
import mahjongtournamentsuite.adminapp.generated.resources.activity_none_match
import mahjongtournamentsuite.adminapp.generated.resources.activity_none_message
import mahjongtournamentsuite.adminapp.generated.resources.activity_only_person
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_all
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_other
import mahjongtournamentsuite.adminapp.generated.resources.activity_source_tables
import mahjongtournamentsuite.adminapp.generated.resources.activity_table
import mahjongtournamentsuite.adminapp.generated.resources.activity_unknown_person
import mahjongtournamentsuite.adminapp.generated.resources.activity_version
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

@Composable
internal fun ColumnScope.ActivityTable(
    filters: @Composable () -> Unit,
    loadedCount: Int,
    entries: List<ActivityEntry>,
    showEmpty: Boolean,
    filtered: Boolean,
    rowFocusRequesters: Map<String, FocusRequester>,
    hasMore: Boolean,
    loading: Boolean,
    openEntryId: String?,
    onLoadMore: () -> Unit,
    onOpen: (ActivityEntry) -> Unit,
) {
    val compact = LocalCompactLayout.current
    val listState = rememberPersistentLazyListState("activity")
    ShowTabsAtTop(listState)
    // The filters hide when the list scrolls down and show when it scrolls up or is back at its top.
    HideOnScrollTabs(spaceBelow = 16.dp) { filters() }
    LazyColumnWithScrollbar(
        state = listState,
        // The list reaches the edges of the window, so its shadows take the whole width; the margins go inside.
        scrollbar = MtsScrollbar.Overlay,
        modifier = Modifier.fillMaxWidth().weight(1f).screenFullBleed().appFocusGroup(),
        contentPadding = screenListPadding(bottom = 24.dp),
    ) {
        item(key = "title") {
            // No title over the list, only how many entries it has (Ernesto, 2026-12-02): the bar already says Activity.
            Text(
                pluralStringResource(Res.plurals.activity_loaded_count, loadedCount, loadedCount),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = MtsTheme.spacing.lg, bottom = 8.dp),
            )
        }
        if (entries.isEmpty()) {
            if (showEmpty) {
                // The same empty state as the player app: an icon, a title and a sentence (UX review, 5-dic-2026).
                item(key = "empty") {
                    if (filtered) {
                        AppEmptyState(Icons.Default.Search, stringResource(Res.string.no_matches), stringResource(Res.string.activity_none_match), compact = true)
                    } else {
                        AppEmptyState(Icons.Default.History, stringResource(Res.string.activity_none), stringResource(Res.string.activity_none_message), compact = true)
                    }
                }
            } else {
                // A search or a filter reads the list again: the logo shows here and the filters stay on screen.
                item(key = "loading") { AppLoadingCompact(Modifier.fillMaxWidth()) }
            }
            return@LazyColumnWithScrollbar
        }
        if (!compact) {
            item(key = "header") {
                DataTableHeaderRow {
                    DataTableHeaderText(stringResource(Res.string.activity_col_when), modifier = Modifier.width(WhenColumnWidth))
                    DataTableHeaderText(stringResource(Res.string.activity_col_who), modifier = Modifier.weight(0.6f))
                    DataTableHeaderText(stringResource(Res.string.activity_col_what), modifier = Modifier.weight(1f))
                }
                DataTableDivider()
            }
        }
        items(entries, key = { it.id }) { entry ->
            ListItemMotion {
                DataTableRow(
                    modifier = rowFocusRequesters[entry.id]?.let { Modifier.focusRequester(it) } ?: Modifier,
                    onClick = { onOpen(entry) },
                    highlighted = entry.id == openEntryId,
                ) {
                    if (compact) {
                        // A phone shows what happened first, then where, then when and who on one small line.
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                actionLabel(entry.action),
                                style = LocalTextStyle.current.emphasized(),
                                color = if (entry.action == "table.conflict") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val where = whereLabel(entry)
                            if (where.isNotBlank()) {
                                Text(where, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            PlayersLine(entry)
                            MtsDotSeparatedText(
                                listOf(dateTime(entry.at), personLabel(entry), originLabel(originOf(entry))).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (entry.isTableSave && entry.changes.isNotEmpty()) {
                                Text(pluralStringResource(Res.plurals.activity_changes_count, entry.changes.size, entry.changes.size), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        return@DataTableRow
                    }
                    Text(dateTime(entry.at), modifier = Modifier.width(WhenColumnWidth), style = MaterialTheme.typography.bodySmall)
                    Column(Modifier.weight(0.6f)) {
                        Text(personLabel(entry), style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(originLabel(originOf(entry)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            actionLabel(entry.action),
                            style = LocalTextStyle.current.emphasized(),
                            color = if (entry.action == "table.conflict") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val where = whereLabel(entry)
                        if (where.isNotBlank()) {
                            Text(where, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        PlayersLine(entry)
                        if (entry.isTableSave && entry.changes.isNotEmpty()) {
                            Text(pluralStringResource(Res.plurals.activity_changes_count, entry.changes.size, entry.changes.size), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                DataTableDivider()
            }
        }
        if (hasMore) {
            item {
                FocusedOutlinedButton(onClick = onLoadMore, enabled = !loading, modifier = Modifier.padding(12.dp)) {
                    ButtonText(stringResource(Res.string.activity_load_more))
                }
            }
        }
    }
}

/**
 * What an entry of the log says: when, who and from where, the tournament and the table, the details and the changes.
 * It shows in the panel at the right of the list, or over the whole screen on a narrow window.
 */
@Composable
internal fun ColumnScope.ActivityEntryContent(
    entry: ActivityEntry,
    canFilterByPerson: Boolean,
    onFilterByPerson: () -> Unit,
) {
    SelectionContainer {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(dateTime(entry.at), style = MaterialTheme.typography.bodyMedium)
            MtsDotSeparatedText(
                listOf(personLabel(entry), originLabel(originOf(entry))).joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium.emphasized(),
            )
            entry.uid?.let { CopyableText(it, kind = CopiedValue.USER_ID, fontFamily = FontFamily.Monospace) }
            val where = whereLabel(entry)
            if (where.isNotBlank()) Text(where, style = MaterialTheme.typography.bodyMedium)
            PlayersLine(entry)
            entry.version?.let { CopyableText(stringResource(Res.string.activity_version, it), kind = CopiedValue.TABLE_VERSION, value = it.toString()) }
            if (entry.details.isNotEmpty()) {
                Text(stringResource(Res.string.activity_details), style = MaterialTheme.typography.titleSmall)
                entry.details.forEach { (key, value) -> KeyValueRow(key, value) }
            }
            if (entry.isTableSave) {
                Text(stringResource(Res.string.activity_changes), style = MaterialTheme.typography.titleSmall)
                if (entry.changes.isEmpty()) {
                    Text(stringResource(Res.string.activity_no_changes), style = MaterialTheme.typography.bodySmall)
                } else {
                    entry.changes.forEach { ChangeRow(it) }
                }
            }
        }
    }
    if (canFilterByPerson) {
        FocusedOutlinedButton(onClick = onFilterByPerson, modifier = Modifier.align(Alignment.CenterHorizontally)) {
            ButtonText(stringResource(Res.string.activity_only_person))
        }
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    Text("$key: $value", style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun ChangeRow(change: ActivityFieldChange) {
    MtsCard(style = MtsCardStyle.Tile) {
        Column(Modifier.fillMaxWidth().padding(horizontal = MtsTheme.spacing.sm, vertical = MtsTheme.spacing.sm)) {
            val field = change.handId?.let { "${stringResource(Res.string.activity_hand, it)} · ${change.field}" } ?: change.field
            Text(field, style = MaterialTheme.typography.bodySmall.emphasized())
            Text("${change.from ?: "–"} → ${change.to ?: "–"}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
        }
    }
}

/** A change of the activity log comes from the admin app, or from a maintenance script. */
private fun originOf(entry: ActivityEntry): String = entry.source ?: if (entry.uid == SCRIPT_UID) ActivityOrigin.AUTOMATIC.wire else ActivityOrigin.ADMIN_APP.wire

@Composable
private fun personLabel(entry: ActivityEntry): String = entry.name ?: entry.uid ?: stringResource(Res.string.activity_unknown_person)

/** The tournament, and the table or the target of the change. */
@Composable
private fun whereLabel(entry: ActivityEntry): String {
    val roundId = entry.roundId
    val tableId = entry.tableId
    val table = if (roundId != null && tableId != null) stringResource(Res.string.activity_table, roundId, tableId) else null
    return listOfNotNull(entry.tournamentName ?: entry.tournamentId, table, entry.target).joinToString(" · ")
}

/** The players of the table, or the player that the change names. */
@Composable
private fun PlayersLine(entry: ActivityEntry) {
    if (entry.players.isEmpty()) return
    Text(
        entry.players.joinToString(" · "),
        style = MaterialTheme.typography.bodySmall.emphasized(),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
internal fun sourceLabel(source: ActivitySource): String = stringResource(
    when (source) {
        ActivitySource.ALL -> Res.string.activity_source_all
        ActivitySource.TABLES -> Res.string.activity_source_tables
        ActivitySource.OTHER -> Res.string.activity_source_other
    },
)

@Composable
internal fun originLabel(source: String): String = when (source) {
    "editor", "admin" -> stringResource(Res.string.activity_from_editor)
    "player" -> stringResource(Res.string.activity_from_player)
    "system" -> stringResource(Res.string.activity_from_system)
    else -> source
}

private val ACTION_LABELS: Map<String, StringResource> = mapOf(
    "tournament.create" to Res.string.activity_action_tournament_create,
    "tournament.update" to Res.string.activity_action_tournament_update,
    "tournament.rename" to Res.string.activity_action_tournament_rename,
    "round.clock" to Res.string.activity_action_round_clock,
    "round.control" to Res.string.activity_action_round_control,
    "tournament.delete" to Res.string.activity_action_tournament_delete,
    "player.assign" to Res.string.activity_action_player_assign,
    "player.import" to Res.string.activity_action_player_import,
    "player.substitute" to Res.string.activity_action_player_substitute,
    "player.clearSubstitution" to Res.string.activity_action_player_clear_substitution,
    "team.update" to Res.string.activity_action_team_update,
    "member.add" to Res.string.activity_action_member_add,
    "member.remove" to Res.string.activity_action_member_remove,
    "account.send" to Res.string.activity_action_account_send,
    "player.email" to Res.string.activity_action_player_email,
    "user.create" to Res.string.activity_action_user_create,
    "user.passwordReset" to Res.string.activity_action_user_password_reset,
    "user.update" to Res.string.activity_action_user_update,
    "user.disable" to Res.string.activity_action_user_disable,
    "user.delete" to Res.string.activity_action_user_delete,
    "user.enable" to Res.string.activity_action_user_enable,
    "user.photo" to Res.string.activity_action_user_photo,
    "user.photo.remove" to Res.string.activity_action_user_photo_remove,
    "user.permissions" to Res.string.activity_action_user_permissions,
    "role.create" to Res.string.activity_action_role_create,
    "role.update" to Res.string.activity_action_role_update,
    "role.delete" to Res.string.activity_action_role_delete,
    "registry.create" to Res.string.activity_action_registry_create,
    "registry.update" to Res.string.activity_action_registry_update,
    "registry.photo" to Res.string.activity_action_registry_photo,
    "registry.delete" to Res.string.activity_action_registry_delete,
    "table.save" to Res.string.activity_action_table_save,
    "table.reset" to Res.string.activity_action_table_reset,
    "table.conflict" to Res.string.activity_action_table_conflict,
    "script.run" to Res.string.activity_action_script_run,
    "registration.update" to Res.string.activity_action_registration_update,
    "registration.draw" to Res.string.activity_action_registration_draw,
    "tournament.playerCount" to Res.string.activity_action_tournament_player_count,
)

/** A new action of the server shows its code until the app has a text for it. */
@Composable
internal fun actionLabel(action: String): String = ACTION_LABELS[action]?.let { stringResource(it) } ?: action

private fun dateTime(millis: Long): String = localizedDateTimeOrNull(Instant.fromEpochMilliseconds(millis).toString()).orEmpty()
