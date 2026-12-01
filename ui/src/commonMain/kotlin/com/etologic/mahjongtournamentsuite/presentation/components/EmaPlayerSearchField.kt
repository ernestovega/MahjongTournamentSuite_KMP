package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText

/** How many EMA players the search suggests at most, so the list stays short while the person types. */
const val EMA_SEARCH_MAX_SUGGESTIONS = 8

/**
 * The EMA players whose name or EMA number holds every word of [query], ignoring case and accents.
 * An empty query suggests nobody.
 */
fun searchEmaPlayers(players: List<Player>, query: String, limit: Int = EMA_SEARCH_MAX_SUGGESTIONS): List<Player> {
    // Split first: the search form drops the spaces, so "lopez ana" finds Ana López too.
    val terms = query.trim().split(' ').map(::normalizeSearchText).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return emptyList()
    return players.asSequence()
        .filter { player ->
            val text = normalizeSearchText("${player.displayName} ${player.emaId}")
            terms.all { it in text }
        }
        .take(limit)
        .toList()
}

/**
 * A search field that suggests EMA players while the person types their name or number, below the field.
 * Tapping a suggestion picks it. The registration dialog of the Player app and the account editor of the
 * Admin app share it.
 *
 * [unavailableReason] greys out a player that can't be picked, with the reason below its name (for example,
 * another account already has it).
 */
@Composable
fun EmaPlayerSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    players: List<Player>,
    onPick: (Player) -> Unit,
    noMatchesText: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
    focusRequester: FocusRequester? = null,
    fieldTag: String = "ema-search",
    unavailableReason: @Composable (Player) -> String? = { null },
) {
    Column(modifier) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = label?.let { { Text(it) } },
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            supportingText = supportingText?.let { { Text(it) } },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth()
                .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                .testTag(fieldTag),
        )
        if (query.isNotBlank()) {
            val matches = searchEmaPlayers(players, query)
            Column(Modifier.heightIn(max = 280.dp).testTag("ema-search-suggestions")) {
                matches.forEach { player ->
                    val reason = unavailableReason(player)
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = enabled && reason == null) { onPick(player) }
                            .padding(vertical = 8.dp)
                            .testTag("ema-suggestion-${player.emaId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CountryFlag(code = player.country, width = 20.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                player.displayName.ifBlank { player.emaId },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (reason == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (reason != null) {
                                Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Text(player.emaId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider()
                }
                if (matches.isEmpty()) Text(noMatchesText, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

/** The picked EMA player: flag, name and number, with an optional action to change it. */
@Composable
fun PickedEmaPlayerRow(
    emaId: String,
    player: Player?,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(modifier.testTag("ema-picked"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CountryFlag(code = player?.country.orEmpty(), width = 20.dp)
        Text(
            player?.let { "${it.displayName.ifBlank { it.emaId }} · ${it.emaId}" } ?: emaId,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}
