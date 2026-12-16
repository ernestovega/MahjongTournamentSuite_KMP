package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEmaPick
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberEmaPickTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.ema_search_more_matches
import org.jetbrains.compose.resources.stringResource

/** How many EMA players the search suggests at most, so the list stays short while the person types. */
const val EMA_SEARCH_MAX_SUGGESTIONS = 8

/** How many matches the search looks at to choose the rows it shows, the free players first. */
internal const val EMA_SEARCH_LOOKAHEAD = 200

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
 * Every field of an EMA number shares it: the registration dialogs, the account editor and the places of a tournament.
 *
 * Picking works with the mouse, a finger and the keyboard (Ernesto, 2026-12-12):
 * - a click or a tap on a suggestion picks it;
 * - Enter in the field picks the first player that can be picked;
 * - Down (or Tab) goes from the field to the suggestions, Up and Down move between them, Up from the first one goes
 *   back to the field, and Enter or Space on a suggestion picks it.
 *
 * [unavailableReason] greys out a player that can't be picked, with a block icon and the reason below its name (for
 * example, another account already has it). The keyboard skips those players.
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
    // It looks further than the rows it shows and puts the players that can be picked first: when most matches are
    // taken (staging, where test accounts hold almost every EMA number), the free ones were left out of the 8 rows and
    // the person could not reach them (Ernesto, 12-dic-2026).
    val candidates = if (query.isBlank()) emptyList() else searchEmaPlayers(players, query, EMA_SEARCH_LOOKAHEAD)
    val candidateReasons = candidates.map { unavailableReason(it) }
    val ordered = candidates.indices.sortedBy { if (candidateReasons[it] == null) 0 else 1 }.take(EMA_SEARCH_MAX_SUGGESTIONS)
    val matches = ordered.map(candidates::get)
    val reasons = ordered.map(candidateReasons::get)
    val moreMatch = candidates.size > matches.size
    val available = matches.indices.filter { reasons[it] == null }
    val firstAvailable = available.firstOrNull()?.let(matches::get)
    val trackPick = rememberEmaPickTracking()
    val fieldFocus = focusRequester ?: remember { FocusRequester() }
    val rowFocus = remember { mutableMapOf<String, FocusRequester>() }
    fun rowRequester(player: Player) = rowFocus.getOrPut(player.emaId) { FocusRequester() }
    fun focusRow(index: Int?): Boolean {
        if (index == null) return false
        return runCatching { rowRequester(matches[index]).requestFocus() }.isSuccess
    }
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
                .focusRequester(fieldFocus)
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || !enabled) return@onPreviewKeyEvent false
                    when (event.key) {
                        // Enter picks the first player that can be picked, so a keyboard needs no mouse.
                        Key.Enter, Key.NumPadEnter -> if (firstAvailable != null) {
                            trackPick(TelemetryEmaPick.ENTER)
                            onPick(firstAvailable)
                            true
                        } else {
                            false
                        }
                        // Down and Tab go on to the first suggestion that can be picked.
                        Key.DirectionDown -> focusRow(available.firstOrNull())
                        Key.Tab -> !event.isShiftPressed && focusRow(available.firstOrNull())
                        else -> false
                    }
                }
                .testTag(fieldTag),
        )
        if (query.isNotBlank()) {
            // No height limit: the list has at most EMA_SEARCH_MAX_SUGGESTIONS rows and scrolls with the form or dialog
            // around it. A limit without its own scroll cut the last rows off (Ernesto, 2026-12-12).
            Column(Modifier.testTag("ema-search-suggestions")) {
                matches.forEachIndexed { index, player ->
                    val reason = reasons[index]
                    val pickable = enabled && reason == null
                    val position = available.indexOf(index)
                    val interaction = remember(player.emaId) { MutableInteractionSource() }
                    val focused by interaction.collectIsFocusedAsState()
                    val pick = {
                        trackPick(TelemetryEmaPick.SUGGESTION)
                        onPick(player)
                    }
                    Row(
                        Modifier.fillMaxWidth()
                            .then(if (reason == null) Modifier.focusRequester(rowRequester(player)) else Modifier)
                            .focusRing(focused, MaterialTheme.shapes.small)
                            .onPreviewKeyEvent { event ->
                                if (event.type != KeyEventType.KeyDown || !pickable) return@onPreviewKeyEvent false
                                when (event.key) {
                                    Key.Enter, Key.NumPadEnter, Key.Spacebar -> {
                                        pick()
                                        true
                                    }
                                    Key.DirectionDown -> focusRow(available.getOrNull(position + 1)) || true
                                    Key.DirectionUp -> if (position > 0) {
                                        focusRow(available[position - 1])
                                    } else {
                                        runCatching { fieldFocus.requestFocus() }.isSuccess
                                    }
                                    else -> false
                                }
                            }
                            .clickable(enabled = pickable, interactionSource = interaction, indication = LocalIndication.current) { pick() }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("ema-suggestion-${player.emaId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CountryFlag(code = player.country, width = 20.dp)
                        // With big letters the number goes under the name: beside it, the name broke inside its words.
                        val stacked = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
                        Column(Modifier.weight(1f)) {
                            Text(
                                player.displayName.ifBlank { player.emaId },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = if (reason == null) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            )
                            if (reason != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(
                                        Icons.Default.Block,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        // As tall as its small letters, up to the common top of the icons (Ernesto, 16-dic-2026).
                                        modifier = Modifier.size(12.dp.withTextScale()),
                                    )
                                    Text(reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (stacked) Text(player.emaId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (!stacked) Text(player.emaId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    MtsDivider()
                }
                // Only the first rows show: the person learns that typing more finds the rest.
                if (moreMatch) {
                    Text(
                        stringResource(Res.string.ema_search_more_matches),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp).testTag("ema-search-more"),
                    )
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
    val who: @Composable RowScope.() -> Unit = {
        CountryFlag(code = player?.country.orEmpty(), width = 20.dp)
        Text(
            player?.let { "${it.displayName.ifBlank { it.emaId }} · ${it.emaId}" } ?: emaId,
            style = LocalTextStyle.current.emphasized(),
            modifier = Modifier.weight(1f),
        )
    }
    if (action != null && LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
        // With big letters the button goes under the player: beside it the name and the number broke (UX review 12-dic-2026).
        Column(modifier.testTag("ema-picked"), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), content = who)
            action()
        }
    } else {
        Row(modifier.testTag("ema-picked"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            who()
            action?.invoke()
        }
    }
}
