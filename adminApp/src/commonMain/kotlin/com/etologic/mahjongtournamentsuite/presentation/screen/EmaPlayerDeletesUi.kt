package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteFailure
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteOutcome
import com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogPadding
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.SelectShownCheckbox
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.delete_players_count
import mahjongtournamentsuite.adminapp.generated.resources.dialog_done_title
import mahjongtournamentsuite.adminapp.generated.resources.ema_player_delete_failure_not_found
import mahjongtournamentsuite.adminapp.generated.resources.ema_player_delete_failure_unknown
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_cannot_undo
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_confirm_title
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_partial_title
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_will_deactivate
import mahjongtournamentsuite.adminapp.generated.resources.ema_players_delete_will_delete
import mahjongtournamentsuite.adminapp.generated.resources.result_section_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.result_section_deleted
import mahjongtournamentsuite.adminapp.generated.resources.result_section_not_deleted
import mahjongtournamentsuite.adminapp.generated.resources.selected_count
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The bar above the player base list. Admins select EMA players here and delete them. Their accounts stay. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun PlayerSelectionBar(
    shownCount: Int,
    selectedCount: Int,
    busy: Boolean,
    onSelectAllShown: () -> Unit,
    onClear: () -> Unit,
    onDelete: () -> Unit,
    compact: Boolean = false,
    /** How many players the list shows, before the selected ones and a "·" (Ernesto, 2026-12-02). */
    summary: String? = null,
    /** True puts the delete button at the end of the line, as in Users. */
    actionsAtEnd: Boolean = false,
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        // The buttons already have room around their text, so the rows of a phone go one after the other.
        verticalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        summary?.let {
            Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        // The box in the header of the list selects every player that it shows. A phone has no header: the box goes here.
        if (compact) {
            SelectShownCheckbox(
                shownCount = shownCount,
                selectedCount = selectedCount,
                enabled = !busy,
                onSelectAllShown = onSelectAllShown,
                onClear = onClear,
                label = stringResource(Res.string.selected_count, selectedCount),
            )
        } else {
            Text(stringResource(Res.string.selected_count, selectedCount), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (actionsAtEnd) Spacer(Modifier.weight(1f))
        TextButton(
            enabled = selectedCount > 0 && !busy,
            onClick = onDelete,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
        ) {
            Icon(Icons.Filled.Delete, contentDescription = null, Modifier.size(18.dp.withTextScale()))
            ButtonText(stringResource(Res.string.delete_players_count, selectedCount), Modifier.padding(start = 8.dp))
        }
    }
}

/** A chosen player with data in tournaments: its name, as the list shows it, and the names of those tournaments. */
internal data class PlayerWithData(val name: String, val tournaments: List<String>)

/**
 * Asks before the app deletes many EMA players. The text tells apart the players that are deleted for good and the ones
 * with results in tournaments, which are deactivated instead and listed with their tournaments. Cancel has the focus.
 */
@Composable
internal fun EmaPlayerDeletesConfirmDialog(
    count: Int,
    busy: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    withData: List<PlayerWithData> = emptyList(),
) {
    val deleteFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }
    val deletable = (count - withData.size).coerceAtLeast(0)
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    TrackedDialog("DeletePlayersConfirm") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { if (!busy) onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.ema_players_delete_confirm_title)) },
            text = {
                // The whole text scrolls, with the list of players (its own scroll, of a limited height) and the buttons
                // inside: with big letters the warning under the list had no room left (UX review 12-dic-2026).
                Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (deletable > 0) {
                        Text(pluralStringResource(Res.plurals.ema_players_delete_will_delete, deletable, deletable))
                    }
                    if (withData.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(pluralStringResource(Res.plurals.ema_players_delete_will_deactivate, withData.size, withData.size))
                            PlayerLinesCard(withData.map { player -> PlayerLine(player.name, player.tournaments.map { "• $it" }) })
                        }
                    }
                    if (deletable > 0) {
                        Text(
                            stringResource(Res.string.ema_players_delete_cannot_undo),
                            style = MaterialTheme.typography.bodyMedium.emphasized(),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    MtsDialogScrollButtons {
                        FocusedButton(
                            onClick = onConfirm,
                            enabled = !busy,
                            focusRequester = deleteFocus,
                            buttonModifier = Modifier.focusLoop(cancelFocus, cancelFocus),
                            colors = MtsButtons.destructiveColors(),
                        ) { ButtonText(stringResource(Res.string.delete_players_count, count)) }

                        FocusedTextButton(
                            onClick = onDismiss,
                            enabled = !busy,
                            focusRequester = cancelFocus,
                            buttonModifier = Modifier.focusLoop(deleteFocus, deleteFocus),
                        ) { ButtonText(stringResource(Res.string.cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

internal fun EmaPlayerDeleteFailure?.textRes(): StringResource = when (this) {
    EmaPlayerDeleteFailure.NOT_FOUND -> Res.string.ema_player_delete_failure_not_found
    EmaPlayerDeleteFailure.UNKNOWN, null -> Res.string.ema_player_delete_failure_unknown
}

/** The result of a bulk delete: how many players are gone or deactivated, and one line for each player that failed. */
@Composable
internal fun EmaPlayerDeletesResultDialog(results: List<EmaPlayerDeleteResult>, players: List<Player>, onDismiss: () -> Unit) {
    val deleted = results.filter { it.outcome == EmaPlayerDeleteOutcome.DELETED }
    val disabled = results.filter { it.outcome == EmaPlayerDeleteOutcome.DISABLED }
    val nameOf = { emaId: String -> players.firstOrNull { it.emaId == emaId }?.let { "${it.displayName} (${it.emaId})" } ?: emaId }
    val failed = results.filter { it.outcome == EmaPlayerDeleteOutcome.FAILED }
    TrackedDialog("DeletePlayersDone") {
        AlertDialog(
            textScrolls = true,
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = onDismiss,
            // The cross of the title closes it, with no OK button (Ernesto, 2026-12-15).
            title = { ClosableDialogTitle(stringResource(if (failed.isEmpty()) Res.string.dialog_done_title else Res.string.ema_players_delete_partial_title), onClose = onDismiss) },
            text = {
                // One section for each outcome that happened: its title, its count and its players. One that failed shows why.
                Column(Modifier.fillMaxWidth().padding(bottom = MtsDialogPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (deleted.isNotEmpty()) {
                        PlayerLinesSection(
                            Icons.Filled.Delete,
                            stringResource(Res.string.result_section_deleted),
                            deleted.map { PlayerLine(nameOf(it.emaId), emptyList()) },
                            maxHeight = 120.dp,
                        )
                    }
                    if (disabled.isNotEmpty()) {
                        PlayerLinesSection(
                            Icons.Filled.Block,
                            stringResource(Res.string.result_section_deactivated),
                            disabled.map { PlayerLine(nameOf(it.emaId), emptyList()) },
                            // Grey, like a deactivated player in the list.
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxHeight = 120.dp,
                        )
                    }
                    if (failed.isNotEmpty()) {
                        PlayerLinesSection(
                            Icons.Filled.ErrorOutline,
                            stringResource(Res.string.result_section_not_deleted),
                            failed.map { result -> PlayerLine(nameOf(result.emaId), listOf(stringResource(result.reason.textRes()))) },
                            color = MaterialTheme.colorScheme.error,
                            detailColor = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = NoDialogButtons,
        )
    }
}
