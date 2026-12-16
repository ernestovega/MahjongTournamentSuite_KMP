package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.key
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.clear_slot
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.id
import mahjongtournamentsuite.adminapp.generated.resources.no_players_match_the_search
import mahjongtournamentsuite.adminapp.generated.resources.player_n
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.rival_ema
import mahjongtournamentsuite.adminapp.generated.resources.select_player_n
import mahjongtournamentsuite.adminapp.generated.resources.team_n
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PlayerPickerDialog(
    slot: TournamentPlayer,
    selectedEmaId: String?,
    players: List<Player>,
    slotsByEma: Map<String, TournamentPlayer>,
    teamNamesById: Map<Int, String>,
    saving: Boolean,
    onSelect: (Player) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember(slot.id) { mutableStateOf("") }
    val searchFocusRequester = remember(slot.id) { FocusRequester() }
    val listState = rememberLazyListState()
    val normalizedQuery = normalizeSearchText(query.trim())
    val filteredPlayers = remember(players, normalizedQuery) {
        if (normalizedQuery.isEmpty()) {
            players
        } else {
            players.filter { player ->
                normalizeSearchText(player.displayName).contains(normalizedQuery) ||
                    normalizeSearchText(player.emaId).contains(normalizedQuery) ||
                    normalizeSearchText(player.country).contains(normalizedQuery)
            }
        }
    }

    LaunchedEffect(slot.id) { searchFocusRequester.requestFocus() }
    LaunchedEffect(normalizedQuery) {
        if (filteredPlayers.isNotEmpty()) listState.scrollToItem(0)
    }

    TrackedDialog("SelectPlayer") {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.appFocusGroup(),
            title = { ClosableDialogTitle(stringResource(Res.string.select_player_n, slot.id), onClose = onDismiss, enabled = !saving) },
            text = {
                // The buttons go at the end of the list, inside its scroll (Ernesto, 29-nov-2026).
                val buttons: @Composable () -> Unit = {
                    MtsDialogScrollButtons {
                        FocusedButton(
                            onClick = onClear,
                            enabled = !saving && selectedEmaId != null,
                        ) { ButtonText(stringResource(Res.string.clear_slot)) }
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AdminSearchField(
                        value = query,
                        onValueChange = { query = it },
                        onClear = { searchFocusRequester.requestFocus() },
                        modifier = Modifier.fillMaxWidth(),
                        fieldModifier = Modifier.focusRequester(searchFocusRequester),
                    )
                    if (filteredPlayers.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.no_players_match_the_search),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        buttons()
                    } else {
                        Box(Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                            LazyColumnWithScrollbar(state = listState, inDialog = true) {
                                itemsIndexed(filteredPlayers, key = { _, player -> player.emaId }) { _, player ->
                                    val assignedSlot = slotsByEma[player.emaId]
                                    val assignedTeam = assignedSlot?.let {
                                        teamNamesById[it.team] ?: stringResource(Res.string.team_n, it.team)
                                    }
                                    DataTableRow(
                                        onClick = { onSelect(player) },
                                        highlighted = player.emaId == selectedEmaId,
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(player.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                buildString {
                                                    append(stringResource(Res.string.rival_ema, player.emaId))
                                                    if (assignedTeam != null) {
                                                        append(" • $assignedTeam • ")
                                                        append(stringResource(Res.string.player_n, assignedSlot.id))
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    DataTableDivider()
                                }
                                item { buttons() }
                            }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

internal data class TeamPlayerSummary(
    val id: Int,
    val name: String?,
    val country: String,
)

@Composable
internal fun TeamHeader(text: String, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge.emphasized(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}
