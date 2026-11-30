package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Country
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSegmentedButton
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.rememberTemplate
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account
import mahjongtournamentsuite.adminapp.generated.resources.account_none
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.no_email_warning
import mahjongtournamentsuite.adminapp.generated.resources.not_assigned
import mahjongtournamentsuite.adminapp.generated.resources.players_account_ready
import mahjongtournamentsuite.adminapp.generated.resources.players_clear_filters
import mahjongtournamentsuite.adminapp.generated.resources.players_filter_other
import mahjongtournamentsuite.adminapp.generated.resources.players_filter_payment
import mahjongtournamentsuite.adminapp.generated.resources.players_group_by
import mahjongtournamentsuite.adminapp.generated.resources.players_group_none
import mahjongtournamentsuite.adminapp.generated.resources.players_not_paid
import mahjongtournamentsuite.adminapp.generated.resources.players_with_substitute
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid
import mahjongtournamentsuite.adminapp.generated.resources.table
import mahjongtournamentsuite.adminapp.generated.resources.team
import mahjongtournamentsuite.adminapp.generated.resources.team_n
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The icon and the color of each account state, the same in the panel, the list and the details. */
internal fun SlotAccountState.icon(): ImageVector = when (this) {
    SlotAccountState.READY -> Icons.Filled.CheckCircle
    SlotAccountState.NO_ACCOUNT -> Icons.Filled.PersonAdd
    SlotAccountState.NO_EMAIL -> Icons.Filled.WarningAmber
    SlotAccountState.NOT_ASSIGNED -> Icons.Filled.PersonOff
}

@Composable
internal fun SlotAccountState.tint(): Color = when (this) {
    SlotAccountState.READY -> MtsTheme.colors.scoreOk
    SlotAccountState.NO_ACCOUNT -> MaterialTheme.colorScheme.onSurfaceVariant
    SlotAccountState.NO_EMAIL -> MaterialTheme.colorScheme.error
    SlotAccountState.NOT_ASSIGNED -> MaterialTheme.colorScheme.onSurfaceVariant
}

internal fun SlotAccountState.label(): StringResource = when (this) {
    SlotAccountState.READY -> Res.string.players_account_ready
    SlotAccountState.NO_ACCOUNT -> Res.string.account_none
    SlotAccountState.NO_EMAIL -> Res.string.no_email_warning
    SlotAccountState.NOT_ASSIGNED -> Res.string.not_assigned
}

/** The color of a payment that is missing, in the panel, the list and the details. */
@Composable
internal fun notPaidColor(): Color = MaterialTheme.colorScheme.error

/**
 * The left panel of the tournament players (or the full screen filters of a phone): how to group the list and what to
 * show. Every value shows how many slots of the tournament have it. [counts] covers the whole tournament, not the
 * filtered list, so a number does not change when the user marks another value.
 */
@Composable
internal fun PlayersFilterPanel(
    grouping: PlayersGrouping,
    onGroupingChange: (PlayersGrouping) -> Unit,
    filters: PlayersFilters,
    onFiltersChange: (PlayersFilters) -> Unit,
    counts: PlayersCounts,
    teams: List<TournamentTeam>,
    showTeams: Boolean,
    showPayment: Boolean,
    countries: List<Country>,
    modifier: Modifier = Modifier,
    showTables: Boolean = false,
) {
    val teamLabel = rememberTemplate(Res.string.team_n)
    Column(modifier) {
        PanelTitle(Res.string.players_group_by)
        // None first. A tap on the chosen grouping takes it away, back to None.
        val options = buildList {
            add(PlayersGrouping.NONE to Res.string.players_group_none)
            if (showTeams) add(PlayersGrouping.TEAM to Res.string.team)
            add(PlayersGrouping.COUNTRY to Res.string.country)
            if (showTables) add(PlayersGrouping.TABLE to Res.string.table)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = PanelPadding)) {
            options.forEachIndexed { index, (value, label) ->
                MtsSegmentedButton(
                    selected = grouping == value,
                    onClick = { onGroupingChange(if (grouping == value && value != PlayersGrouping.NONE) PlayersGrouping.NONE else value) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    icon = {},
                    contentPadding = PaddingValues(horizontal = 4.dp),
                ) {
                    ButtonText(
                        stringResource(label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // Four options get smaller letters, so "Country" still fits.
                        style = if (options.size > 3) MaterialTheme.typography.labelSmall else MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        PanelTitle(Res.string.account)
        SlotAccountState.entries.forEach { state ->
            val count = counts.accounts[state] ?: 0
            // A state no slot has stays out, except the two that matter most to invite the players.
            if (count == 0 && state != SlotAccountState.NO_ACCOUNT && state != SlotAccountState.NO_EMAIL && state !in filters.accounts) return@forEach
            FilterLine(
                checked = state in filters.accounts,
                onCheckedChange = { onFiltersChange(filters.copy(accounts = filters.accounts.toggle(state, it))) },
                count = count,
                leading = { Icon(state.icon(), contentDescription = null, tint = state.tint(), modifier = Modifier.size(18.dp)) },
                text = stringResource(state.label()),
            )
        }

        if (showPayment) {
            PanelTitle(Res.string.players_filter_payment)
            FilterLine(
                checked = true in filters.paid,
                onCheckedChange = { onFiltersChange(filters.copy(paid = filters.paid.toggle(true, it))) },
                count = counts.paid[true] ?: 0,
                leading = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MtsTheme.colors.scoreOk, modifier = Modifier.size(18.dp)) },
                text = stringResource(Res.string.reg_paid),
            )
            FilterLine(
                checked = false in filters.paid,
                onCheckedChange = { onFiltersChange(filters.copy(paid = filters.paid.toggle(false, it))) },
                count = counts.paid[false] ?: 0,
                leading = { Icon(Icons.Filled.MoneyOff, contentDescription = null, tint = notPaidColor(), modifier = Modifier.size(18.dp)) },
                text = stringResource(Res.string.players_not_paid),
            )
        }

        if (counts.withSubstitute > 0 || filters.withSubstitute) {
            PanelTitle(Res.string.players_filter_other)
            FilterLine(
                checked = filters.withSubstitute,
                onCheckedChange = { onFiltersChange(filters.copy(withSubstitute = it)) },
                count = counts.withSubstitute,
                leading = { Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = MtsTheme.colors.warning, modifier = Modifier.size(18.dp)) },
                text = stringResource(Res.string.players_with_substitute),
            )
        }

        if (showTeams && teams.isNotEmpty()) {
            PanelTitle(Res.string.team)
            teams.sortedBy { it.id }.forEach { team ->
                FilterLine(
                    checked = team.id in filters.teams,
                    onCheckedChange = { onFiltersChange(filters.copy(teams = filters.teams.toggle(team.id, it))) },
                    count = counts.teams[team.id] ?: 0,
                    leading = { TeamNumberBadge(team.id) },
                    text = team.name.ifBlank { teamLabel(team.id) },
                )
            }
        }

        val countryCodes = counts.countries.keys.sortedWith(compareBy<String> { it.isEmpty() }.thenBy { code -> countryNameOf(code, countries).lowercase() })
        if (countryCodes.isNotEmpty()) {
            PanelTitle(Res.string.country)
            countryCodes.forEach { code ->
                FilterLine(
                    checked = code in filters.countries,
                    onCheckedChange = { onFiltersChange(filters.copy(countries = filters.countries.toggle(code, it))) },
                    count = counts.countries[code] ?: 0,
                    leading = { CountryFlag(code = code, width = 20.dp, tooltip = false) },
                    text = countryNameOf(code, countries),
                )
            }
        }

        if (!filters.isEmpty) {
            TextButton(
                onClick = { onFiltersChange(PlayersFilters()) },
                modifier = Modifier.padding(horizontal = PanelPadding - 12.dp, vertical = 8.dp),
            ) { ButtonText(stringResource(Res.string.players_clear_filters)) }
        }
    }
}

/** The name of a country by its code, or the code when the list of countries does not have it. Empty: guests. */
internal fun countryNameOf(code: String, countries: List<Country>): String = when {
    code.isEmpty() -> "—"
    else -> countries.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name ?: code
}

internal fun <T> Set<T>.toggle(value: T, on: Boolean): Set<T> = if (on) this + value else this - value

private val PanelPadding = 16.dp

@Composable
private fun PanelTitle(text: StringResource) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = PanelPadding, end = PanelPadding, top = 12.dp, bottom = 4.dp),
    )
}

/** One value of the panel: the whole line is the checkbox, with an icon or a flag, the text and the count at the end. */
@Composable
private fun FilterLine(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    count: Int,
    leading: @Composable RowScope.() -> Unit,
    text: String,
) {
    MtsCheckboxRow(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(start = PanelPadding - 12.dp, end = PanelPadding),
        gap = 4.dp,
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            leading()
            Text(text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Text(
            count.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/** The number of a team in a small rounded square, before its name. */
@Composable
internal fun TeamNumberBadge(teamId: Int, modifier: Modifier = Modifier) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = modifier.width(26.dp),
    ) {
        Box(Modifier.padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
            Text(teamId.toString(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}
