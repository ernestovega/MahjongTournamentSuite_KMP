package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableDivider
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableHeaderRow
import com.etologic.mahjongtournamentsuite.presentation.components.DataTableRow
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.extraAnswerText
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.reg_col_food
import mahjongtournamentsuite.adminapp.generated.resources.reg_col_player
import mahjongtournamentsuite.adminapp.generated.resources.reg_col_team
import mahjongtournamentsuite.adminapp.generated.resources.reg_edit
import mahjongtournamentsuite.adminapp.generated.resources.reg_ema_pending
import mahjongtournamentsuite.adminapp.generated.resources.reg_email
import mahjongtournamentsuite.adminapp.generated.resources.reg_filter_all
import mahjongtournamentsuite.adminapp.generated.resources.reg_filter_problems
import mahjongtournamentsuite.adminapp.generated.resources.reg_food
import mahjongtournamentsuite.adminapp.generated.resources.reg_food_of
import mahjongtournamentsuite.adminapp.generated.resources.reg_give_place
import mahjongtournamentsuite.adminapp.generated.resources.reg_more_actions
import mahjongtournamentsuite.adminapp.generated.resources.reg_move_to_waiting
import mahjongtournamentsuite.adminapp.generated.resources.reg_no_account
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid_count
import mahjongtournamentsuite.adminapp.generated.resources.reg_remove
import mahjongtournamentsuite.adminapp.generated.resources.reg_shared_email
import mahjongtournamentsuite.adminapp.generated.resources.regx_col_extras
import mahjongtournamentsuite.adminapp.generated.resources.regx_col_total
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip

/**
 * The search, and one chip per list with the number of people that match the search. On a
 * phone the chips go in one line that scrolls sideways, and the paid count under them.
 */
@Composable
internal fun RegistrationFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    matching: List<AdminRegistration>,
    selected: RegistrationStatus?,
    onSelect: (RegistrationStatus?) -> Unit,
    problemsOnly: Boolean,
    onProblemsOnly: (Boolean) -> Unit,
    paid: Int,
    confirmed: Int,
    /** "840 € expected · 300 € paid", when the tournament has a fee or prices. */
    moneyLine: String? = null,
) {
    val compact = LocalCompactLayout.current
    Column(Modifier.padding(top = MtsTheme.spacing.lg, bottom = MtsTheme.spacing.xs), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
            AdminSearchField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                tag = "registrations-search",
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = if (compact) Modifier.fillMaxWidth().horizontalScrollWithIndicators().padding(bottom = MtsTheme.spacing.sm) else Modifier.weight(1f).horizontalScrollWithIndicators(),
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selected == null && !problemsOnly,
                    onClick = { onSelect(null) },
                    label = { Text(stringResource(Res.string.reg_filter_all, matching.size)) },
                )
                RegistrationSections.forEach { (status, title) ->
                    FilterChip(
                        selected = selected == status,
                        onClick = { onSelect(if (selected == status) null else status) },
                        label = { Text(stringResource(title, matching.count { it.status == status }), maxLines = 1) },
                        leadingIcon = { Box(Modifier.size(8.dp).clip(CircleShape).background(statusColor(status))) },
                    )
                }
                val withProblems = matching.count { it.problems.isNotEmpty() }
                if (withProblems > 0 || problemsOnly) {
                    FilterChip(
                        selected = problemsOnly,
                        onClick = { onProblemsOnly(!problemsOnly) },
                        label = { Text(stringResource(Res.string.reg_filter_problems, withProblems), maxLines = 1) },
                        leadingIcon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp.withTextScale())) },
                        modifier = Modifier.testTag("registrations-filter-problems"),
                    )
                }
            }
            if (!compact) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        stringResource(Res.string.reg_paid_count, paid, confirmed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    moneyLine?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.testTag("registrations-money"))
                    }
                }
            }
        }
        if (compact) {
            MtsDotSeparatedText(
                listOfNotNull(stringResource(Res.string.reg_paid_count, paid, confirmed), moneyLine).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("registrations-money"),
            )
        }
    }
}

@Composable
private fun statusColor(status: RegistrationStatus): Color = when (status) {
    RegistrationStatus.CONFIRMED -> MaterialTheme.colorScheme.primary
    RegistrationStatus.WAITING -> MtsTheme.colors.warning
    RegistrationStatus.PENDING -> MaterialTheme.colorScheme.outline
}

@Composable
internal fun RegistrationsHeaderRow(isTeams: Boolean, settings: RegistrationSettings = RegistrationSettings()) {
    Column {
        DataTableHeaderRow {
            HeaderText("#", Modifier.width(PositionColumnWidth))
            Spacer(Modifier.width(PhotoSize.photoWithTextScale()))
            HeaderText(stringResource(Res.string.reg_col_player), Modifier.weight(0.34f))
            HeaderText(stringResource(Res.string.reg_email), Modifier.weight(0.3f))
            if (isTeams) HeaderText(stringResource(Res.string.reg_col_team), Modifier.weight(0.2f))
            HeaderText(stringResource(Res.string.reg_col_food), Modifier.width(FoodColumnWidth), maxLines = 1)
            if (settings.extras.isNotEmpty()) HeaderText(stringResource(Res.string.regx_col_extras), Modifier.weight(0.26f))
            if (RegistrationExtras.hasAny(settings)) HeaderText(stringResource(Res.string.regx_col_total), Modifier.width(TotalColumnWidth), maxLines = 1)
            HeaderText(stringResource(Res.string.reg_paid), Modifier.width(PaidColumnWidth))
            Spacer(Modifier.width(ActionsColumnWidth))
        }
        // The title of the first group under the line keeps room over its letters: sm + xxs more above keeps the line
        // in the middle (Ernesto, 14-dic-2026: always symmetric).
        DataTableDivider(Modifier.padding(top = MtsTheme.spacing.sm + MtsTheme.spacing.xxs))
    }
}

@Composable
private fun HeaderText(text: String, modifier: Modifier, maxLines: Int = 2) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.labelLarge.emphasized(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** The title of one list: a colored mark, its name and how many people it has. */
@Composable
internal fun SectionTitle(status: RegistrationStatus, title: StringResource, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg, bottom = MtsTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
    ) {
        Box(Modifier.width(4.dp).height(20.dp).clip(MtsTheme.shapes.pill).background(statusColor(status)))
        Text(stringResource(title, count), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

/**
 * One person. A wide screen shows a row of the table; a phone shows the name over the EMA number, the team and the
 * email, with Paid and the menu at the end.
 */
@Composable
internal fun RegistrationRow(
    registration: AdminRegistration,
    displayName: String,
    photoUrl: String?,
    teamName: String?,
    isTeams: Boolean,
    enabled: Boolean,
    onPaidChange: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onMove: (RegistrationStatus) -> Unit,
    onRemove: () -> Unit,
    settings: RegistrationSettings = RegistrationSettings(),
    /** After the draw the person keeps its place: no moves and no removal. */
    afterDraw: Boolean = false,
    /** Once the tournament has started, only an admin changes the payment and the answers: the row only shows them. */
    valuesLocked: Boolean = false,
) {
    val compact = LocalCompactLayout.current
    val total = RegistrationExtras.totalCents(settings.feeCents, settings.extras, registration.extras)
    // Without a team: a dash in the column of a wide screen, nothing on a phone.
    val team = if (isTeams) teamName ?: "—" else null
    DataTableRow(
        modifier = Modifier.testTag("registration-${registration.emaId}"),
        onClick = if (enabled && !valuesLocked) onEdit else null,
        // On a phone the small last line ends close to its letters and the name of the next row keeps room over its
        // own: a little more room below than above keeps the line between the rows in the middle (Ernesto, 14-dic-2026).
        // At normal letters the row ends with the word under the paid box, as close to its letters as the name of the
        // next row: the same room on both sides.
        contentPadding = if (compact && !bigLetters()) {
            PaddingValues(vertical = MtsTheme.spacing.sm + MtsTheme.spacing.xxs)
        } else if (compact) {
            PaddingValues(top = MtsTheme.spacing.xs + MtsTheme.spacing.xxs, bottom = MtsTheme.spacing.sm + MtsTheme.spacing.xxs)
        } else {
            PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        },
        horizontalArrangement = Arrangement.spacedBy(if (compact) MtsTheme.spacing.sm else MtsTheme.spacing.md),
    ) {
        if (compact && !bigLetters()) {
            // A phone at normal letters: the number and the photo at the top left, the menu at the top right; from the
            // answers on the lines take the whole row, under the photo, and the paid box goes to the bottom right
            // corner (Ernesto, 15-dic-2026: the photo took too much room).
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xxs)) {
                Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    RegistrationPosition(registration, Modifier.width(24.dp).padding(top = MtsTheme.spacing.sm))
                    PlayerPhoto(photoUrl = photoUrl, name = displayName, size = PhotoSize.photoWithTextScale())
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        CompactIdentity(registration, displayName, teamName, isTeams)
                    }
                    RegistrationMenu(registration, displayName, enabled, onEdit.takeUnless { valuesLocked }, onMove, onRemove, afterDraw)
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f).padding(start = MtsTheme.spacing.xs), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        RowNotes(registration, showFood = true)
                        if (settings.extras.isNotEmpty() || total != null) {
                            ExtrasChips(settings, registration, total = total?.let { money(it, settings.currency) })
                        }
                        ProblemLines(registration.problems)
                    }
                    PaidBox(registration, enabled && !valuesLocked, onPaidChange, compact = true, inCorner = true)
                }
            }
            return@DataTableRow
        }
        RegistrationPosition(registration, Modifier.width(if (compact) 24.dp else PositionColumnWidth))
        PlayerPhoto(photoUrl = photoUrl, name = displayName, size = PhotoSize.photoWithTextScale())
        if (compact) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                CompactIdentity(registration, displayName, teamName, isTeams)
                RowNotes(registration, showFood = true)
                if (settings.extras.isNotEmpty() || total != null) {
                    ExtrasChips(settings, registration, total = total?.let { money(it, settings.currency) })
                }
                ProblemLines(registration.problems)
            }
            PaidBox(registration, enabled && !valuesLocked, onPaidChange, compact = true)
        } else {
            Column(Modifier.weight(0.34f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                NameLine(displayName, registration.country)
                Text(emaLabel(registration), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                ProblemLines(registration.problems.filter { it in AdminRegistration.EMA_PROBLEMS })
            }
            Column(Modifier.weight(0.3f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(registration.email.ifBlank { "—" }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                RowNotes(registration, showFood = false)
                ProblemLines(registration.problems.filter { it !in AdminRegistration.EMA_PROBLEMS })
            }
            if (team != null) {
                Text(
                    team,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (teamName == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(0.2f),
                )
            }
            Box(Modifier.width(FoodColumnWidth), contentAlignment = Alignment.Center) {
                if (registration.foodRestrictions.isNotBlank()) {
                    FoodIcon(registration.foodRestrictions)
                } else {
                    Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (settings.extras.isNotEmpty()) {
                Box(Modifier.weight(0.26f)) { ExtrasChips(settings, registration, total = null) }
            }
            if (RegistrationExtras.hasAny(settings)) {
                Text(
                    total?.let { money(it, settings.currency) } ?: "—",
                    style = MaterialTheme.typography.bodyMedium.emphasized(),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(TotalColumnWidth).testTag("registration-total-${registration.emaId}"),
                )
            }
            PaidBox(registration, enabled && !valuesLocked, onPaidChange, compact = false)
        }
        RegistrationMenu(registration, displayName, enabled, onEdit.takeUnless { valuesLocked }, onMove, onRemove, afterDraw)
    }
}

/** The name, the EMA number (and team) and the email of a row on a phone. */
@Composable
private fun CompactIdentity(registration: AdminRegistration, displayName: String, teamName: String?, isTeams: Boolean) {
    NameLine(displayName, registration.country)
    Text(
        listOfNotNull(emaLabel(registration), teamName.takeIf { isTeams }).joinToString(" · "),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
    if (registration.email.isNotBlank()) {
        Text(registration.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The place of the person in the list, or a dash while the email is not confirmed. */
@Composable
private fun RegistrationPosition(registration: AdminRegistration, modifier: Modifier) {
    Text(
        if (registration.status == RegistrationStatus.PENDING) "—" else registration.position.toString(),
        style = MaterialTheme.typography.titleMedium.inTextFont(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun NameLine(name: String, country: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        CountryFlag(code = country, width = 20.dp)
        Text(name, style = MaterialTheme.typography.bodyLarge.emphasized(), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** What the import found wrong in the row, for the organizer to fix it. */
/** "EMA 10990001", or "EMA pending" for a person who registered without one. */
@Composable
internal fun emaLabel(registration: AdminRegistration): String = if (registration.emaPending) stringResource(Res.string.reg_ema_pending) else "EMA ${registration.shownEmaId}"

@Composable
internal fun ProblemLines(problems: List<String>) {
    problems.forEach { problem ->
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp.withTextScale()))
            Text(problemText(problem), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
        }
    }
}

/** No account, an email that another person shares and, on a phone, the food restrictions. */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun RowNotes(registration: AdminRegistration, showFood: Boolean) {
    val food = showFood && registration.foodRestrictions.isNotBlank()
    if (registration.hasAccount && !registration.sharedEmail && !food) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), itemVerticalAlignment = Alignment.CenterVertically) {
        if (!registration.hasAccount) {
            Text(stringResource(Res.string.reg_no_account), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (food) FoodIcon(registration.foodRestrictions, size = 18.dp)
        if (registration.sharedEmail) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp.withTextScale()))
                Text(stringResource(Res.string.reg_shared_email), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

/**
 * The answers of the person in short chips: the yes or no questions by their title (crossed out for a no), the lists
 * by the chosen options. The texts stay in the dialog and the CSV. On a phone the total goes after them.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun ExtrasChips(settings: RegistrationSettings, registration: AdminRegistration, total: String?) {
    val answers = registration.extras
    val visible = RegistrationExtras.visible(settings.extras, answers).filter { it.type != RegistrationExtraType.TEXT && answers[it.id]?.isEmpty == false }
    if (visible.isEmpty() && total == null) {
        if (!LocalCompactLayout.current) Text("—", color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("registration-extras-${registration.emaId}"),
    ) {
        visible.forEach { field ->
            val answer = answers[field.id]!!
            val no = field.type == RegistrationExtraType.YES_NO && RegistrationExtra.NO in answer.optionIds
            val text = if (field.type == RegistrationExtraType.YES_NO) field.title else extraAnswerText(field, answer)
            Surface(
                shape = MtsTheme.shapes.pill,
                color = if (no) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.secondaryContainer,
                contentColor = if (no) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text,
                    style = MaterialTheme.typography.labelMedium,
                    textDecoration = if (no) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = MtsTheme.spacing.sm, vertical = 2.dp).widthIn(max = 160.dp),
                )
            }
        }
        if (total != null) {
            Text(total, style = MaterialTheme.typography.labelLarge.emphasized(), modifier = Modifier.testTag("registration-total-${registration.emaId}"))
        }
    }
}

/** The food restrictions are private: an icon with a tooltip, so the list stays short. */
@Composable
private fun FoodIcon(text: String, size: Dp = 22.dp) {
    com.etologic.mahjongtournamentsuite.presentation.components.AppTooltipBox(stringResource(Res.string.reg_food_of, text)) {
        FocusedIconButton(onClick = { toggleTooltip() }, buttonModifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Restaurant, contentDescription = stringResource(Res.string.reg_food), tint = MtsTheme.colors.warning, modifier = Modifier.size(size))
        }
    }
}

@Composable
private fun PaidBox(registration: AdminRegistration, enabled: Boolean, onPaidChange: (Boolean) -> Unit, compact: Boolean, inCorner: Boolean = false) {
    // The box and its "Paid" under it are one control: a tap on the word checks it too.
    val paidToggle = if (registration.status != RegistrationStatus.PENDING) {
        Modifier
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = registration.paid, enabled = enabled, role = Role.Checkbox, onValueChange = onPaidChange)
            .testTag("registration-paid-${registration.emaId}")
    } else {
        Modifier
    }
    Column(
        // On a phone the column is as wide as its word, at least 48 dp: a narrow one cut "Оплачено" in two (29-nov).
        (if (compact) Modifier.widthIn(min = 48.dp) else Modifier.width(PaidColumnWidth).heightOfTheDrawing()).then(paidToggle),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (registration.status != RegistrationStatus.PENDING) {
            Checkbox(
                checked = registration.paid,
                onCheckedChange = null,
                enabled = enabled,
                // In the corner of the row it keeps less room above, so it does not push the answers down.
                modifier = when {
                    inCorner -> Modifier.padding(start = MtsTheme.spacing.md, end = MtsTheme.spacing.md, top = MtsTheme.spacing.xxs, bottom = MtsTheme.spacing.xs)
                    // In the table of a wide screen the box keeps only its own touch area, which stays in the margin of
                    // the row (see [heightOfTheDrawing]).
                    !compact -> Modifier.padding(horizontal = MtsTheme.spacing.md)
                    else -> Modifier.padding(MtsTheme.spacing.md)
                },
            )
            if (compact) {
                Text(
                    stringResource(Res.string.reg_paid),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun RegistrationMenu(
    registration: AdminRegistration,
    displayName: String,
    enabled: Boolean,
    onEdit: (() -> Unit)?,
    onMove: (RegistrationStatus) -> Unit,
    onRemove: () -> Unit,
    afterDraw: Boolean = false,
) {
    var menu by remember { mutableStateOf(false) }
    val compact = LocalCompactLayout.current
    Box(Modifier.width(ActionsColumnWidth).then(if (compact) Modifier else Modifier.heightOfTheDrawing()), contentAlignment = Alignment.Center) {
        FocusedIconButton(onClick = { menu = true }, enabled = enabled) {
            Icon(Icons.Default.MoreVert, contentDescription = stringResource(Res.string.reg_more_actions, displayName))
        }
        MtsDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.reg_edit)) },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                enabled = onEdit != null,
                onClick = {
                    menu = false
                    onEdit?.invoke()
                },
            )
            if (afterDraw) return@MtsDropdownMenu
            if (registration.status != RegistrationStatus.CONFIRMED) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.reg_give_place)) },
                    onClick = {
                        menu = false
                        onMove(RegistrationStatus.CONFIRMED)
                    },
                )
            }
            if (registration.status == RegistrationStatus.CONFIRMED) {
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.reg_move_to_waiting)) },
                    onClick = {
                        menu = false
                        onMove(RegistrationStatus.WAITING)
                    },
                )
            }
            MtsDivider()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.reg_remove), color = MaterialTheme.colorScheme.error) },
                onClick = {
                    menu = false
                    onRemove()
                },
            )
        }
    }
}

/**
 * The paid box and the menu of a row of the wide table count only [DrawingHeight] in the height of the row, with their
 * 48 dp touch area centred on it, reaching into the margin of the row. Their empty touch area made the rows with short
 * contents taller than their drawing, so the line between two rows had more room on one side (Ernesto, 14-dic-2026:
 * separators always symmetric).
 */
private fun Modifier.heightOfTheDrawing(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minHeight = 0))
    val height = minOf(placeable.height, DrawingHeight.roundToPx())
    layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
}

/** As tall as the photo of the row, which every row has. */
private val DrawingHeight = 40.dp
