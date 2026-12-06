package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_countries
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_statuses
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_years
import mahjongtournamentsuite.playerapp.generated.resources.filter_apply
import mahjongtournamentsuite.playerapp.generated.resources.filter_button
import mahjongtournamentsuite.playerapp.generated.resources.filter_button_count
import mahjongtournamentsuite.playerapp.generated.resources.filter_chip_remove
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_country
import mahjongtournamentsuite.playerapp.generated.resources.filter_dialog_title
import mahjongtournamentsuite.playerapp.generated.resources.filter_search
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.filter_status
import mahjongtournamentsuite.playerapp.generated.resources.filter_year
import mahjongtournamentsuite.playerapp.generated.resources.scope_my_tournaments
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsInputChip as InputChip

/**
 * The filters of the tournament list. They combine: a tournament shows when it passes all of them.
 * A null value lets every tournament through.
 */
internal data class TournamentFilter(
    val query: String = "",
    val status: TournamentStatus? = null,
    val country: String? = null,
    val year: Int? = null,
    val mineOnly: Boolean = false,
) {
    val isActive: Boolean get() = this != TournamentFilter()

    /** A short text for the saved state of the screen. */
    fun encode(): String = listOf(
        query.replace('|', ' '),
        status?.name.orEmpty(),
        country.orEmpty(),
        year?.toString().orEmpty(),
        mineOnly.toString(),
    ).joinToString("|")

    companion object {
        fun decode(text: String?): TournamentFilter {
            val parts = text?.split('|') ?: return TournamentFilter()
            if (parts.size != 5) return TournamentFilter()
            return TournamentFilter(
                query = parts[0],
                status = TournamentStatus.entries.firstOrNull { it.name == parts[1] },
                country = parts[2].ifBlank { null },
                year = parts[3].toIntOrNull(),
                mineOnly = parts[4] == "true",
            )
        }
    }
}

internal fun Tournament.year(): Int? = eventStartDate?.take(4)?.toIntOrNull()

/** True when the tournament passes every filter. [mine] holds the ids of the tournaments where the account plays. */
internal fun TournamentFilter.accepts(tournament: Tournament, status: TournamentStatus?, mine: Set<String>): Boolean {
    val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
    val text = listOf(tournament.name, tournament.shortName, tournament.hostCity, tournament.venue.name)
        .joinToString(" ").lowercase()
    return words.all { it in text } &&
        (this.status == null || status == this.status) &&
        (country == null || tournament.hostCountry.equals(country, ignoreCase = true)) &&
        (year == null || tournament.year() == year) &&
        (!mineOnly || tournament.id in mine)
}

/**
 * The order of the list: the tournaments in play where the account plays ([mine]) first, and then all the others by
 * date, from the latest start to the oldest one (upcoming, in play and finished alike). Tournaments without dates come
 * last.
 */
internal fun List<Tournament>.sortedForList(mine: Set<String>, statusOf: (Tournament) -> TournamentStatus?): List<Tournament> {
    fun group(tournament: Tournament) = when {
        tournament.id in mine && statusOf(tournament) == TournamentStatus.IN_PROGRESS -> 0
        tournament.eventStartDate.isNullOrBlank() -> 2
        else -> 1
    }
    return sortedWith(
        compareBy<Tournament> { group(it) }
            .thenByDescending { it.eventStartDate.orEmpty() }
            .thenByDescending { it.eventEndDate.orEmpty() }
            .thenBy { it.name.lowercase() },
    )
}

/**
 * Above the tournament list: the search field and the FILTERS button, and under them the "My tournaments" chip and the
 * chosen filters, each one a chip that removes it. The status, the country and the year are chosen in a dialog, as in
 * Stats (Ernesto, 2026-12-04): the three dropdowns took a quarter of a phone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TournamentFilterBar(
    filter: TournamentFilter,
    onChange: (TournamentFilter) -> Unit,
    tournaments: List<Tournament>,
    signedIn: Boolean,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    val countryName = rememberCountryNames()
    val chosen = listOfNotNull(filter.status, filter.country, filter.year).size
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val searchField: @Composable (Modifier) -> Unit = { modifier ->
            OutlinedTextField(
                value = filter.query,
                onValueChange = { onChange(filter.copy(query = it)) },
                modifier = modifier,
                singleLine = true,
                // The title says what the field is. The hint, which is longer, shows while the person types.
                label = { Text(stringResource(Res.string.filter_search_label)) },
                placeholder = { Text(stringResource(Res.string.filter_search), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            )
        }
        val filtersButton: @Composable () -> Unit = {
            OutlinedButton(onClick = { editing = true }) {
                Icon(Icons.Default.FilterList, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                ButtonText(
                    if (chosen == 0) stringResource(Res.string.filter_button) else stringResource(Res.string.filter_button_count, chosen),
                    Modifier.padding(start = 8.dp),
                    maxLines = 1,
                )
            }
        }
        if (LocalDensity.current.fontScale >= LARGE_TEXT_SCALE) {
            // With a big system text the field beside the button was too narrow: "Search" broke in two lines. The
            // button goes under the field (UX review, 5-dic-2026).
            searchField(Modifier.fillMaxWidth())
            filtersButton()
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                searchField(Modifier.weight(1f))
                filtersButton()
            }
        }
        if (signedIn || filter.isActive) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (signedIn) {
                    Chip(stringResource(Res.string.scope_my_tournaments), filter.mineOnly) { onChange(filter.copy(mineOnly = !filter.mineOnly)) }
                }
                filter.status?.let { status ->
                    RemovableChip(stringResource(status.label)) { onChange(filter.copy(status = null)) }
                }
                filter.country?.let { code ->
                    RemovableChip(countryName(code, code), leadingIcon = { PlayerFlag(code) }) { onChange(filter.copy(country = null)) }
                }
                filter.year?.let { year ->
                    RemovableChip(year.toString()) { onChange(filter.copy(year = null)) }
                }
                if (filter.isActive) {
                    TextButton(onClick = { onChange(TournamentFilter()) }) { ButtonText(stringResource(Res.string.filter_clear)) }
                }
            }
        }
    }
    if (editing) {
        TournamentFiltersDialog(
            filter = filter,
            tournaments = tournaments,
            onApply = {
                editing = false
                onChange(it)
            },
            onDismiss = { editing = false },
        )
    }
}

/** A chosen filter. A press removes it. */
@Composable
private fun RemovableChip(label: String, leadingIcon: (@Composable () -> Unit)? = null, onRemove: () -> Unit) {
    val description = stringResource(Res.string.filter_chip_remove, label)
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.semantics { contentDescription = description },
        leadingIcon = leadingIcon,
        trailingIcon = { Icon(Icons.Default.Close, contentDescription = null, Modifier.size(InputChipDefaults.IconSize)) },
    )
}

/** The status, the country and the year of the tournaments. Nothing changes until Apply. */
@Composable
internal fun TournamentFiltersDialog(
    filter: TournamentFilter,
    tournaments: List<Tournament>,
    onApply: (TournamentFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(filter) }
    TrackedDialog("TournamentFilters") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { MtsDialogTitle(stringResource(Res.string.filter_dialog_title)) },
            text = {
                FieldTitlesAbove {
                    Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                        val allStatuses = stringResource(Res.string.filter_all_statuses)
                        // Each status has the color of its chip on the tournament cards, in the menu and in the field.
                        val statusOptions = listOf(TournamentStatus.IN_PROGRESS, TournamentStatus.UPCOMING, TournamentStatus.FINISHED)
                            .map { SelectOption(it.name, stringResource(it.label), color = statusColor(it)) }
                        val selectedStatusColor = draft.status?.let { statusColor(it) } ?: Color.Unspecified
                        SelectField(
                            label = stringResource(Res.string.filter_status),
                            options = listOf(SelectOption("", allStatuses)) + statusOptions,
                            selected = draft.status?.name.orEmpty(),
                            onSelect = { name -> draft = draft.copy(status = TournamentStatus.entries.firstOrNull { it.name == name }) },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = selectedStatusColor),
                        )
                        val allCountries = stringResource(Res.string.filter_all_countries)
                        val countries = tournaments.map { it.hostCountry.uppercase() }.filter { it.isNotBlank() }.distinct().sorted()
                        val countryName = rememberCountryNames()
                        // Each country shows its flag. The search of the menu also finds a country by its name.
                        val countryOptions = listOf(SelectOption("", allCountries)) + countries.map { code ->
                            // The name of the country, not its code: «España», not «ES» (UX review, 5-dic-2026).
                            SelectOption(code, countryName(code, code), searchText = "$code ${countryName(code, code)}", leadingIcon = { PlayerFlag(code) })
                        }
                        SelectField(
                            label = stringResource(Res.string.filter_country),
                            options = countryOptions,
                            selected = draft.country.orEmpty(),
                            onSelect = { draft = draft.copy(country = it.ifBlank { null }) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val allYears = stringResource(Res.string.filter_all_years)
                        val years = tournaments.mapNotNull { it.year() }.distinct().sortedDescending()
                        SelectField(
                            label = stringResource(Res.string.filter_year),
                            options = listOf(0 to allYears) + years.map { it to it.toString() },
                            selected = draft.year ?: 0,
                            onSelect = { draft = draft.copy(year = it.takeIf { year -> year > 0 }) },
                            modifier = Modifier.fillMaxWidth(),
                            compact = false,
                        )
                        MtsDialogScrollButtons {
                            Button(onClick = { onApply(draft) }) { ButtonText(stringResource(Res.string.filter_apply)) }
                            TextButton(onClick = { draft = draft.copy(status = null, country = null, year = null) }) {
                                ButtonText(stringResource(Res.string.filter_clear))
                            }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

@Composable
internal fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = if (selected) {
            { Icon(Icons.Default.Check, contentDescription = null, Modifier.size(FilterChipDefaults.IconSize)) }
        } else {
            null
        },
    )
}
