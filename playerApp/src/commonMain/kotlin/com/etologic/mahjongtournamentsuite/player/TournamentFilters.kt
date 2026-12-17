package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.normalized
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.DatePeriodFields
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBoxIconButtonPadding
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBoxIconSize
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerFlag
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.datePeriodLabel
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberFiltersTracking
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_countries
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_statuses
import mahjongtournamentsuite.playerapp.generated.resources.filter_apply
import mahjongtournamentsuite.playerapp.generated.resources.filter_button
import mahjongtournamentsuite.playerapp.generated.resources.filter_button_count
import mahjongtournamentsuite.playerapp.generated.resources.filter_chip_remove
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_country
import mahjongtournamentsuite.playerapp.generated.resources.filter_dialog_title
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.filter_status
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsInputChip as InputChip

/**
 * The filters of the tournament list. They combine: a tournament shows when it passes all of them.
 * A null value lets every tournament through.
 */
internal const val TOURNAMENT_SEARCH_TAG = "tournament-search"
internal const val TOURNAMENT_FILTERS_TAG = "tournament-filters"

internal data class TournamentFilter(
    val query: String = "",
    val status: TournamentStatus? = null,
    val country: String? = null,
    /** The dates of the tournaments, by their first day: a year, a month or between two dates. */
    val period: DatePeriod? = null,
) {
    val isActive: Boolean get() = this != TournamentFilter()

    /** A short text for the saved state of the screen. */
    fun encode(): String = listOf(
        query.replace('|', ' '),
        status?.name.orEmpty(),
        country.orEmpty(),
        period.normalized()?.encode().orEmpty(),
    ).joinToString("|")

    companion object {
        fun decode(text: String?): TournamentFilter {
            val parts = text?.split('|') ?: return TournamentFilter()
            // Before the My tournaments tab a fifth part held its chip (2026-12-09): it is left out.
            if (parts.size != 4 && parts.size != 5) return TournamentFilter()
            return TournamentFilter(
                query = parts[0],
                status = TournamentStatus.entries.firstOrNull { it.name == parts[1] },
                country = parts[2].ifBlank { null },
                // A bare year, as the filter kept it before the months and the dates (16-dic-2026), reads as that year.
                period = DatePeriod.decode(parts[3]),
            )
        }
    }
}

/** True when the tournament passes every filter. */
internal fun TournamentFilter.accepts(tournament: Tournament, status: TournamentStatus?): Boolean {
    val words = query.trim().lowercase().split(' ').filter { it.isNotBlank() }
    val text = listOf(tournament.name, tournament.shortName, tournament.hostCity, tournament.venue.name)
        .joinToString(" ").lowercase()
    return words.all { it in text } &&
        (this.status == null || status == this.status) &&
        (country == null || tournament.hostCountry.equals(country, ignoreCase = true)) &&
        (period == null || period.keeps(tournament.eventStartDate))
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
 * Above the tournament list: the search ([MtsSearchBox]) and the FILTERS button, and under them the chosen filters,
 * each one a chip that removes it. The own tournaments have their own tab, My tournaments (Ernesto, 2026-12-06). The status, the country and the dates are chosen in a dialog, as in
 * Stats (Ernesto, 2026-12-04): the three dropdowns took a quarter of a phone.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TournamentFilterBar(
    filter: TournamentFilter,
    onChange: (TournamentFilter) -> Unit,
    tournaments: List<Tournament>,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    val countryName = rememberCountryNames()
    val chosen = listOfNotNull(filter.status, filter.country, filter.period).size
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // FILTERS shows only its icon, and the number of chosen filters, while the search is open in a row where both
        // do not fit with their words.
        val filtersButton: @Composable (Boolean) -> Unit = { iconOnly ->
            OutlinedButton(
                onClick = { editing = true },
                modifier = Modifier.testTag(TOURNAMENT_FILTERS_TAG),
                contentPadding = if (iconOnly) MtsSearchBoxIconButtonPadding else ButtonDefaults.ContentPadding,
            ) {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = if (iconOnly) stringResource(Res.string.filter_button) else null,
                    Modifier.size(if (iconOnly) MtsSearchBoxIconSize.withTextScale() else 18.dp.withTextScale()),
                )
                if (!iconOnly) {
                    ButtonText(
                        if (chosen == 0) stringResource(Res.string.filter_button) else stringResource(Res.string.filter_button_count, chosen),
                        Modifier.padding(start = 8.dp),
                        maxLines = 1,
                    )
                } else if (chosen > 0) {
                    ButtonText(chosen.toString(), Modifier.padding(start = 4.dp), maxLines = 1)
                }
            }
        }
        MtsSearchBox(
            value = filter.query,
            onValueChange = { onChange(filter.copy(query = it)) },
            searchDescription = stringResource(Res.string.filter_search_label),
            clearDescription = stringResource(Res.string.filter_clear),
            tag = TOURNAMENT_SEARCH_TAG,
        ) { iconOnly -> filtersButton(iconOnly) }
        if (filter.isActive) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                filter.status?.let { status ->
                    RemovableChip(stringResource(status.label)) { onChange(filter.copy(status = null)) }
                }
                filter.country?.let { code ->
                    RemovableChip(countryName(code, code), leadingIcon = { PlayerFlag(code) }) { onChange(filter.copy(country = null)) }
                }
                filter.period?.let { period ->
                    RemovableChip(datePeriodLabel(period)) { onChange(filter.copy(period = null)) }
                }
                TextButton(onClick = { onChange(TournamentFilter()) }) { ButtonText(stringResource(Res.string.filter_clear)) }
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

/** The status, the country and the dates of the tournaments. Nothing changes until Apply. */
@Composable
internal fun TournamentFiltersDialog(
    filter: TournamentFilter,
    tournaments: List<Tournament>,
    onApply: (TournamentFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(filter) }
    val track = rememberFiltersTracking("TournamentFilters")
    TrackedDialog("TournamentFilters") {
        AlertDialog(
            onDismissRequest = onDismiss,
            // The cross closes it, as in every dialog (Ernesto, 18-dic-2026).
            title = { ClosableDialogTitle(stringResource(Res.string.filter_dialog_title), onClose = onDismiss) },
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
                        // A year, a month or two exact dates (Ernesto, 16-dic-2026), the same filter as in Stats.
                        val dates = remember(tournaments) { tournaments.map { it.eventStartDate } }
                        DatePeriodFields(draft.period, { draft = draft.copy(period = it) }, dates)
                        MtsDialogScrollButtons {
                            Button(onClick = {
                                val chosen = draft.copy(period = draft.period.normalized())
                                track(chosen.period)
                                onApply(chosen)
                            }) { ButtonText(stringResource(Res.string.filter_apply)) }
                            TextButton(onClick = { draft = draft.copy(status = null, country = null, period = null) }) {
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
