package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEmaPick
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberEmaPickTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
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
 * Tapping a suggestion, or Enter for the first one, picks it. Every field of an EMA number shares it: the
 * registration dialogs, the account editor and the places of a tournament.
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
    val matches = if (query.isBlank()) emptyList() else searchEmaPlayers(players, query)
    val reasons = matches.map { unavailableReason(it) }
    val firstAvailable = matches.indices.firstOrNull { reasons[it] == null }?.let(matches::get)
    val trackPick = rememberEmaPickTracking()
    Column(modifier) {
        // Inside FieldTitlesAbove the label is a title above the field, as in the forms.
        MtsOutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            title = label,
            placeholder = placeholder?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            supportingText = supportingText?.let { { Text(it) } },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
            // The focus, the keys and the tag go on the field itself, also when its title is above it.
            fieldModifier = Modifier
                .let { if (focusRequester != null) it.focusRequester(focusRequester) else it }
                // Enter picks the first player that can be picked, so a keyboard needs no mouse.
                .onPreviewKeyEvent { event ->
                    val enter = event.key == Key.Enter || event.key == Key.NumPadEnter
                    if (enter && event.type == KeyEventType.KeyDown && enabled && firstAvailable != null) {
                        trackPick(TelemetryEmaPick.ENTER)
                        onPick(firstAvailable)
                        true
                    } else {
                        false
                    }
                }
                .testTag(fieldTag),
        )
        if (query.isNotBlank()) {
            Column(Modifier.heightIn(max = 280.dp).testTag("ema-search-suggestions")) {
                matches.forEachIndexed { index, player ->
                    val reason = reasons[index]
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = enabled && reason == null) {
                                trackPick(TelemetryEmaPick.SUGGESTION)
                                onPick(player)
                            }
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
            style = LocalTextStyle.current.emphasized(),
            modifier = Modifier.weight(1f),
        )
        action?.invoke()
    }
}
