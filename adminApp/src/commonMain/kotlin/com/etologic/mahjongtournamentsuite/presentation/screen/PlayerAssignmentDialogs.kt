package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.assign_ema_player_to_player
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.clear_assignment
import mahjongtournamentsuite.adminapp.generated.resources.clear_assignment_2
import mahjongtournamentsuite.adminapp.generated.resources.clear_assignment_message
import mahjongtournamentsuite.adminapp.generated.resources.ema_player_has_place
import mahjongtournamentsuite.adminapp.generated.resources.ema_player_is_disabled
import mahjongtournamentsuite.adminapp.generated.resources.no_ema_players_match
import mahjongtournamentsuite.adminapp.generated.resources.search_ema_players
import mahjongtournamentsuite.adminapp.generated.resources.this_assignment
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/**
 * The dialog that assigns an EMA player to the place [slotId] of the tournament: the same EMA search as the
 * registration dialog. Typing a name or a number suggests [players]; one that already has a place ([slotIdByEma]) or
 * that is disabled shows greyed out with the reason, and cannot be picked.
 */
@Composable
internal fun AssignEmaPlayerDialog(
    slotId: Int,
    players: List<Player>,
    slotIdByEma: Map<String, Int> = emptyMap(),
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAssign: (Player) -> Unit,
    onDismiss: () -> Unit,
) {
    val searchFocusRequester = remember(slotId) { FocusRequester() }
    LaunchedEffect(slotId) { searchFocusRequester.requestFocus() }

    TrackedDialog("AssignEmaPlayerToPlayer") {
        AlertDialog(
            onDismissRequest = { onDismiss() },
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.assign_ema_player_to_player, slotId)) },
            text = {
                Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmaPlayerSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        players = players,
                        onPick = onAssign,
                        noMatchesText = stringResource(Res.string.no_ema_players_match),
                        label = stringResource(Res.string.search_ema_players),
                        focusRequester = searchFocusRequester,
                        fieldTag = "assign-ema-search",
                        unavailableReason = { player ->
                            when {
                                player.emaId in slotIdByEma -> stringResource(Res.string.ema_player_has_place, slotIdByEma.getValue(player.emaId))
                                player.disabled -> stringResource(Res.string.ema_player_is_disabled)
                                else -> null
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MtsDialogScrollButtons {
                        TextButton(onClick = { onDismiss() }) { ButtonText(stringResource(Res.string.cancel)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** Asks before the place [slotId] loses its EMA player, named [assignedName]. */
@Composable
internal fun ClearAssignmentDialog(
    slotId: Int,
    assignedName: String?,
    saving: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val clearConfirmFocusRequester = remember(slotId) { FocusRequester() }
    val clearCancelFocusRequester = remember(slotId) { FocusRequester() }
    val clearConfirmInteractionSource = remember(slotId) { MutableInteractionSource() }
    val clearCancelInteractionSource = remember(slotId) { MutableInteractionSource() }

    LaunchedEffect(slotId) {
        clearConfirmFocusRequester.requestFocus()
    }

    TrackedDialog("ClearAssignment") {
        AlertDialog(
            modifier = Modifier.appFocusGroup(),
            onDismissRequest = { onDismiss() },
            title = { MtsDialogTitle(stringResource(Res.string.clear_assignment)) },
            text = {
                MtsDialogText(
                    stringResource(
                        Res.string.clear_assignment_message,
                        assignedName ?: stringResource(Res.string.this_assignment),
                        slotId,
                    ),
                )
            },
            confirmButton = {
                MtsDialogButtons {
                    Box {
                        Button(
                            enabled = !saving,
                            onClick = onConfirm,
                            interactionSource = clearConfirmInteractionSource,
                            modifier = Modifier
                                .focusRequester(clearConfirmFocusRequester)
                                .focusProperties {
                                    previous = clearCancelFocusRequester
                                    next = clearCancelFocusRequester
                                }
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) {
                                        return@onPreviewKeyEvent false
                                    }
                                    when (event.key) {
                                        Key.Tab,
                                        Key.DirectionLeft,
                                        Key.DirectionRight,
                                        Key.DirectionUp,
                                        Key.DirectionDown,
                                        -> {
                                            clearCancelFocusRequester.requestFocus()
                                            true
                                        }
                                        else -> false
                                    }
                                },
                        ) { ButtonText(stringResource(Res.string.clear_assignment_2)) }
                    }

                    Box {
                        TextButton(
                            onClick = { onDismiss() },
                            interactionSource = clearCancelInteractionSource,
                            modifier = Modifier
                                .focusRequester(clearCancelFocusRequester)
                                .focusProperties {
                                    previous = clearConfirmFocusRequester
                                    next = clearConfirmFocusRequester
                                }
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) {
                                        return@onPreviewKeyEvent false
                                    }
                                    when (event.key) {
                                        Key.Tab,
                                        Key.DirectionLeft,
                                        Key.DirectionRight,
                                        Key.DirectionUp,
                                        Key.DirectionDown,
                                        -> {
                                            clearConfirmFocusRequester.requestFocus()
                                            true
                                        }
                                        else -> false
                                    }
                                },
                        ) { ButtonText(stringResource(Res.string.cancel)) }
                    }
                }
            },
        )
    }
}
