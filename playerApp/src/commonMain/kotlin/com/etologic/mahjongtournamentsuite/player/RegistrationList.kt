package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTag
import com.etologic.mahjongtournamentsuite.presentation.components.EdgeTagged
import com.etologic.mahjongtournamentsuite.presentation.components.LARGE_TEXT_SCALE
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBox
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBoxIconButtonPadding
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSearchBoxIconSize
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.filter_all_countries
import mahjongtournamentsuite.playerapp.generated.resources.filter_apply
import mahjongtournamentsuite.playerapp.generated.resources.filter_button
import mahjongtournamentsuite.playerapp.generated.resources.filter_button_count
import mahjongtournamentsuite.playerapp.generated.resources.filter_clear
import mahjongtournamentsuite.playerapp.generated.resources.filter_country
import mahjongtournamentsuite.playerapp.generated.resources.filter_search_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_chip_all
import mahjongtournamentsuite.playerapp.generated.resources.preg_chip_confirmed
import mahjongtournamentsuite.playerapp.generated.resources.preg_chip_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_filter_all_teams
import mahjongtournamentsuite.playerapp.generated.resources.preg_filter_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_filters_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage
import mahjongtournamentsuite.playerapp.generated.resources.preg_me
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort_country
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort_name
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort_registration
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort_registration_short
import mahjongtournamentsuite.playerapp.generated.resources.preg_sort_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_confirmed
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_without_team
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The test tag of the search of the registrations. */
const val REGISTRATION_SEARCH_TAG = "registration-search"

/** The test tag of the Filters button of the registrations. */
const val REGISTRATION_FILTERS_TAG = "registration-filters"

/** The test tag of the Sort button of the registrations. */
const val REGISTRATION_SORT_TAG = "registration-sort"

/** The test tag of a status chip of the registrations: `registration-chip-<ALL|CONFIRMED|WAITING>`. */
fun registrationChipTag(status: RegistrationStatus?) = "registration-chip-${status?.name ?: "ALL"}"

/** The test tag of an option of the Sort menu: `registration-sort-<name>`. */
fun registrationSortTag(sort: RegistrationSort) = "registration-sort-${sort.name}"

/** How the registrations are sorted. The order of registration first, always the default (Ernesto, 22-dic-2026). */
enum class RegistrationSort(val label: StringResource) {
    REGISTRATION(Res.string.preg_sort_registration),
    NAME(Res.string.preg_sort_name),
    COUNTRY(Res.string.preg_sort_country),
    TEAM(Res.string.preg_sort_team),
}

/** The search, the status, the country, the team and the order of the list of the registrations. */
data class RegistrationListFilter(
    val query: String = "",
    /** Null: everybody. */
    val status: RegistrationStatus? = null,
    val country: String? = null,
    val teamId: String? = null,
    val sort: RegistrationSort = RegistrationSort.REGISTRATION,
) {
    /** How many filters of the dialog are chosen. */
    val chosen: Int get() = listOfNotNull(country, teamId).size

    /** The rows that pass, sorted; the places before the waiting list, each in its own order. */
    fun apply(list: TournamentRegistrations): List<PublicRegistration> {
        val normalized = normalizeSearchText(query.trim())
        val rows = list.registrations.filter { row ->
            (status == null || row.status == status) &&
                (country == null || row.country.equals(country, ignoreCase = true)) &&
                (teamId == null || row.teamId == teamId) &&
                (normalized.isEmpty() || normalizeSearchText("${row.name} ${row.emaId.takeUnless { row.emaPending }.orEmpty()} ${row.country} ${list.teamOf(row)?.name.orEmpty()}").contains(normalized))
        }
        val byPosition = compareBy<PublicRegistration> { it.status != RegistrationStatus.CONFIRMED }.thenBy { it.position }
        val order = when (sort) {
            RegistrationSort.REGISTRATION -> byPosition
            RegistrationSort.NAME -> compareBy<PublicRegistration> { it.status != RegistrationStatus.CONFIRMED }.thenBy { normalizeSearchText(it.name) }
            RegistrationSort.COUNTRY -> compareBy<PublicRegistration> { it.status != RegistrationStatus.CONFIRMED }.thenBy { it.country }.thenBy { it.position }
            RegistrationSort.TEAM -> compareBy<PublicRegistration> { it.status != RegistrationStatus.CONFIRMED }
                .thenBy { list.teamOf(it) == null }.thenBy { normalizeSearchText(list.teamOf(it)?.name.orEmpty()) }.thenBy { it.position }
        }
        return rows.sortedWith(order)
    }
}

/**
 * Above the list: the search with the Filters and Sort buttons, and the chips of the status. On a phone the two buttons
 * are only icons; wide, Filters and the name of the order show (Ernesto, 22-dic-2026).
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun RegistrationListControls(list: TournamentRegistrations, filter: RegistrationListFilter, onChange: (RegistrationListFilter) -> Unit) {
    var filtering by remember { mutableStateOf(false) }
    var sorting by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val wide = maxWidth >= 600.dp
        Column(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            MtsSearchBox(
                value = filter.query,
                onValueChange = { onChange(filter.copy(query = it)) },
                searchDescription = stringResource(Res.string.filter_search_label),
                clearDescription = stringResource(Res.string.filter_clear),
                tag = REGISTRATION_SEARCH_TAG,
            ) { iconOnly ->
                val icons = iconOnly || !wide
                ControlButton(
                    icon = Icons.Default.FilterList,
                    label = if (filter.chosen == 0) stringResource(Res.string.filter_button) else stringResource(Res.string.filter_button_count, filter.chosen),
                    iconOnly = icons,
                    count = filter.chosen,
                    tag = REGISTRATION_FILTERS_TAG,
                    onClick = { filtering = true },
                )
                Box {
                    ControlButton(
                        icon = Icons.AutoMirrored.Filled.Sort,
                        label = stringResource(if (filter.sort == RegistrationSort.REGISTRATION) Res.string.preg_sort_registration_short else filter.sort.label),
                        description = stringResource(Res.string.preg_sort),
                        iconOnly = icons,
                        tag = REGISTRATION_SORT_TAG,
                        onClick = { sorting = true },
                    )
                    MtsDropdownMenu(expanded = sorting, onDismissRequest = { sorting = false }) {
                        RegistrationSort.entries.forEach { sort ->
                            DropdownMenuItem(
                                text = { Text(stringResource(sort.label)) },
                                onClick = {
                                    sorting = false
                                    onChange(filter.copy(sort = sort))
                                },
                                leadingIcon = {
                                    if (sort == filter.sort) Icon(Icons.Default.Check, contentDescription = null) else Box(Modifier.size(24.dp))
                                },
                                modifier = Modifier.testTag(registrationSortTag(sort)),
                            )
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                listOf<Pair<RegistrationStatus?, String>>(
                    null to stringResource(Res.string.preg_chip_all),
                    RegistrationStatus.CONFIRMED to stringResource(Res.string.preg_chip_confirmed, list.confirmed.size),
                    RegistrationStatus.WAITING to stringResource(Res.string.preg_chip_waiting, list.waiting.size),
                ).forEach { (status, label) ->
                    if (status == RegistrationStatus.WAITING && list.waiting.isEmpty()) return@forEach
                    MtsFilterChip(
                        selected = filter.status == status,
                        onClick = { onChange(filter.copy(status = status)) },
                        label = { Text(label) },
                        modifier = Modifier.testTag(registrationChipTag(status)),
                    )
                }
            }
        }
    }
    if (filtering) {
        RegistrationFiltersDialog(
            list = list,
            filter = filter,
            onApply = {
                filtering = false
                onChange(it)
            },
            onDismiss = { filtering = false },
        )
    }
}

@Composable
private fun ControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconOnly: Boolean,
    tag: String,
    onClick: () -> Unit,
    description: String = label,
    count: Int = 0,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.testTag(tag),
        contentPadding = if (iconOnly) MtsSearchBoxIconButtonPadding else ButtonDefaults.ContentPadding,
    ) {
        Icon(icon, contentDescription = if (iconOnly) description else null, Modifier.size(if (iconOnly) MtsSearchBoxIconSize.withTextScale() else 18.dp.withTextScale()))
        if (!iconOnly) {
            ButtonText(label, Modifier.padding(start = 8.dp), maxLines = 1)
        } else if (count > 0) {
            ButtonText(count.toString(), Modifier.padding(start = 4.dp), maxLines = 1)
        }
    }
}

/** The country and the team of the people. Nothing changes until Apply. */
@Composable
private fun RegistrationFiltersDialog(
    list: TournamentRegistrations,
    filter: RegistrationListFilter,
    onApply: (RegistrationListFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf(filter) }
    TrackedDialog("RegistrationFilters") {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { ClosableDialogTitle(stringResource(Res.string.preg_filters_title), onClose = onDismiss) },
            text = {
                Column(Modifier.fillMaxWidth().dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                    val countryName = rememberCountryNames()
                    val countries = list.registrations.map { it.country.uppercase() }.filter(String::isNotBlank).distinct().sortedBy { countryName(it, it) }
                    SelectField(
                        label = stringResource(Res.string.filter_country),
                        options = listOf(SelectOption("", stringResource(Res.string.filter_all_countries))) + countries.map { code ->
                            SelectOption(code, countryName(code, code), searchText = "$code ${countryName(code, code)}", leadingIcon = { CountryFlag(code = code, width = 20.dp) })
                        },
                        selected = draft.country.orEmpty(),
                        onSelect = { draft = draft.copy(country = it.ifBlank { null }) },
                        modifier = Modifier.fillMaxWidth().testTag("registration-filter-country"),
                    )
                    if (list.isTeams && list.teams.isNotEmpty()) {
                        SelectField(
                            label = stringResource(Res.string.preg_filter_team),
                            options = listOf(SelectOption("", stringResource(Res.string.preg_filter_all_teams))) +
                                list.teams.sortedBy { normalizeSearchText(it.name) }.map { SelectOption(it.id, it.name) },
                            selected = draft.teamId.orEmpty(),
                            onSelect = { draft = draft.copy(teamId = it.ifBlank { null }) },
                            modifier = Modifier.fillMaxWidth().testTag("registration-filter-team"),
                        )
                    }
                    MtsDialogScrollButtons {
                        Button(onClick = { onApply(draft) }, modifier = Modifier.testTag("registration-filters-apply")) { ButtonText(stringResource(Res.string.filter_apply)) }
                        TextButton(onClick = { draft = draft.copy(country = null, teamId = null) }) { ButtonText(stringResource(Res.string.filter_clear)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

@Composable
internal fun NoRegistrationMatches() {
    Text(stringResource(Res.string.preg_no_matches), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp))
}

/** The title of a list, with the bar of its color, as in the screen of the organizers. */
@Composable
internal fun RegistrationSectionTitle(status: RegistrationStatus, count: Int) {
    val color = if (status == RegistrationStatus.CONFIRMED) MtsTheme.colors.link else MtsTheme.colors.warning
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(4.dp).height(20.dp).clip(MtsTheme.shapes.tag).background(color))
        Text(
            stringResource(if (status == RegistrationStatus.CONFIRMED) Res.string.preg_title_confirmed else Res.string.preg_title_waiting, count),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

/** Registration photo size: the same as the rows of the ranking and of the screen of the organizers. */
private val RegistrationPhotoSize = 36.dp

/**
 * One person of the list. Its number in the list goes on a tag on the top edge of the card, as the number of a player
 * in the other lists (Ernesto, 22-dic-2026), so the name keeps the width. With big letters the name takes the whole
 * first line, and under it the photo with the flag and the EMA number at its right, and the team under them (Ernesto).
 */
@Composable
internal fun RegistrationLine(row: PublicRegistration, teamName: String?, isTeams: Boolean, isMe: Boolean, onEdit: (() -> Unit)? = null) {
    val content = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
    val soft = if (isMe) content else MaterialTheme.colorScheme.onSurfaceVariant
    val big = LocalDensity.current.fontScale >= LARGE_TEXT_SCALE
    val name = if (isMe) stringResource(Res.string.preg_me, row.name) else row.name
    val ema = if (row.emaPending) stringResource(Res.string.preg_ema_pending) else stringResource(Res.string.preg_ema, row.emaId)
    val team = if (isTeams) teamName ?: stringResource(Res.string.preg_without_team) else null
    EdgeTagged(
        modifier = Modifier.entrance().fillMaxWidth().testTag("registration-line"),
        startTags = {
            EdgeTag(highlighted = isMe, modifier = Modifier.testTag("registration-line-position")) {
                Text("#${row.position}", maxLines = 1, softWrap = false)
            }
        },
    ) { topInset ->
        MtsCard(
            Modifier.fillMaxWidth(),
            style = MtsCardStyle.Flat,
            containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            contentColor = content,
        ) {
            val padding = Modifier.padding(start = 12.dp, end = 12.dp, top = MtsTheme.spacing.md + topInset, bottom = MtsTheme.spacing.md)
            val edit: @Composable () -> Unit = {
                // The own line has the pencil of My registration.
                if (onEdit != null) {
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("registration-line-edit")) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.preg_manage), tint = content)
                    }
                }
            }
            if (big) {
                Column(padding, verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NameText(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.emphasized())
                        edit()
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlayerPhoto(photoUrl = row.photoUrl, name = row.name, size = RegistrationPhotoSize.photoWithTextScale())
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CountryFlag(code = row.country, width = 20.dp)
                                Text(ema, style = MaterialTheme.typography.bodySmall, color = soft)
                            }
                            team?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = soft) }
                        }
                    }
                }
            } else {
                Row(padding, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PlayerPhoto(photoUrl = row.photoUrl, name = row.name, size = RegistrationPhotoSize.photoWithTextScale())
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CountryFlag(code = row.country, width = 20.dp)
                            NameText(name, style = MaterialTheme.typography.bodyLarge.emphasized())
                        }
                        Text(
                            listOfNotNull(ema, team).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = soft,
                            textAlign = TextAlign.Start,
                        )
                    }
                    edit()
                }
            }
        }
    }
}
