package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountRules
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AppTooltipBox
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedIconButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoNotice
import com.etologic.mahjongtournamentsuite.presentation.components.LazyColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDropdownMenu
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsTitledDivider
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountData
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountSlot
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasizedIf
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.pc_add_locked
import mahjongtournamentsuite.adminapp.generated.resources.pc_add_table
import mahjongtournamentsuite.adminapp.generated.resources.pc_added_tables
import mahjongtournamentsuite.adminapp.generated.resources.pc_after
import mahjongtournamentsuite.adminapp.generated.resources.pc_come_title
import mahjongtournamentsuite.adminapp.generated.resources.pc_continue
import mahjongtournamentsuite.adminapp.generated.resources.pc_during_notice
import mahjongtournamentsuite.adminapp.generated.resources.pc_empty_slot
import mahjongtournamentsuite.adminapp.generated.resources.pc_info
import mahjongtournamentsuite.adminapp.generated.resources.pc_info_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_people
import mahjongtournamentsuite.adminapp.generated.resources.pc_leave_people_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_less_disabled
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_fits
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_less
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_more_or_less
import mahjongtournamentsuite.adminapp.generated.resources.pc_marked_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_minimum
import mahjongtournamentsuite.adminapp.generated.resources.pc_new_slots
import mahjongtournamentsuite.adminapp.generated.resources.pc_new_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_no_match
import mahjongtournamentsuite.adminapp.generated.resources.pc_now
import mahjongtournamentsuite.adminapp.generated.resources.pc_remove_locked
import mahjongtournamentsuite.adminapp.generated.resources.pc_remove_table
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_choose
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_choose_during
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_done
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_review
import mahjongtournamentsuite.adminapp.generated.resources.pc_step_teams
import mahjongtournamentsuite.adminapp.generated.resources.pc_team_count
import mahjongtournamentsuite.adminapp.generated.resources.pc_waiting_none
import mahjongtournamentsuite.adminapp.generated.resources.pc_waiting_title
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/** The steps, with the current one highlighted: choose, (teams,) review, done. */
@Composable
internal fun StepIndicator(current: Int, withTeams: Boolean, during: Boolean) {
    val labels = listOfNotNull(
        stringResource(if (during) Res.string.pc_step_choose_during else Res.string.pc_step_choose),
        if (withTeams) stringResource(Res.string.pc_step_teams) else null,
        stringResource(Res.string.pc_step_review),
        stringResource(Res.string.pc_step_done),
    )
    // On a phone only the current step has its name; the others keep their number.
    val compact = LocalCompactLayout.current
    // With big letters the circles grow with the numbers, and the name of the current step goes under them, centered,
    // so the line of steps does not squeeze it (Ernesto, 14-dic-2026).
    val nameBelow = compact && bigLetters()
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            modifier = Modifier.fillMaxWidth().testTag("playerCountSteps"),
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            labels.forEachIndexed { index, label ->
                // A short line between the steps, not a divider.
                if (index > 0) Box(Modifier.width(24.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
                val active = index == current
                val colors = MaterialTheme.colorScheme
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag("playerCountStep-$index")) {
                    Box(
                        modifier = Modifier
                            .size(24.dp.withTextScale())
                            .background(if (index <= current) colors.primary else colors.surfaceVariant, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (index <= current) colors.onPrimary else colors.onSurfaceVariant,
                        )
                    }
                    if (!compact || (active && !nameBelow)) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge.emphasizedIf(active),
                            color = if (active) colors.onSurface else colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (nameBelow) {
            labels.getOrNull(current)?.let { label ->
                Text(label, style = MaterialTheme.typography.labelLarge.emphasized(), textAlign = TextAlign.Center, modifier = Modifier.padding(top = MtsTheme.spacing.xs))
            }
        }
    }
}

/** The first step: the tables now and after, the tables added and who leaves. Continue fits only in whole tables. */
@Composable
internal fun ColumnScope.ChooseContent(
    tournament: Tournament,
    data: PlayerCountData,
    form: PlayerCountForm,
    onFormChange: (PlayerCountForm) -> Unit,
    onContinue: () -> Unit,
    onCancel: () -> Unit,
) {
    val current = tournament.numPlayers
    val isTeams = tournament.isTeams
    val target = form.targetOf(tournament)
    val newSlots = PlayerCountRules.newSlots(current, target)
    val maxRemovable = PlayerCountRules.maxRemovable(current)
    val maxChosen = maxRemovable
    val complete = PlayerCountRules.isChoiceComplete(current, target, form.chosen, form.waiting)
    val teamNames = data.teams.associate { it.id to it.name }
    val adding = form.addedTables > 0
    val during = data.duringTournament
    val hugeLetters = LocalDensity.current.fontScale >= HUGE_LETTERS
    // The title of who leaves comes right under the rows of the waiting list.
    val afterWaiting = adding && tournament.registration != null && data.waiting.any { it.matches(form.query) }
    LazyColumnWithScrollbar(
        state = rememberLazyListState(),
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("playerCountList"),
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        scrollbar = MtsScrollbar.Margin,
    ) {
        item(key = "summary") { NowAndAfter(current, target, during) }
        // During the tournament people only leave (Ernesto, 22-nov): the people who stay keep the rounds played.
        if (during) {
            item(key = "during") {
                InfoNotice(
                    stringResource(Res.string.pc_during_notice, roundsText(data.firstRoundToDraw..tournament.numRounds)),
                    Modifier.testTag("playerCountDuring"),
                )
            }
        }
        if (!during) {
            item(key = "come") {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    // The title in the middle of the line, as the views of the "By round" cards (Ernesto, 15-dic-2026).
                    // At huge letters the line "After the change" above ends with the room of its letters: sm more below
                    // keeps the line in the middle (Ernesto, 14-dic-2026: always symmetric).
                    val roomBelow = if (hugeLetters && target % PlayerCountRules.STEP == 0) MtsTheme.spacing.sm else 0.dp
                    MtsTitledDivider(stringResource(Res.string.pc_come_title), Modifier.padding(bottom = roomBelow), style = MaterialTheme.typography.titleMedium.emphasized(), color = Color.Unspecified, allCaps = false)
                    AddTables(
                        added = form.addedTables,
                        canAdd = form.chosen.isEmpty() && PlayerCountRules.canAddTable(current, form.addedTables),
                        // Why − and + do nothing, on the button itself: − only takes back the tables added here.
                        lessDisabledReason = if (maxChosen == 0) {
                            stringResource(Res.string.pc_minimum, current)
                        } else {
                            stringResource(Res.string.pc_less_disabled)
                        },
                        moreDisabledReason = if (form.chosen.isNotEmpty()) stringResource(Res.string.pc_add_locked) else null,
                        onChange = { onFormChange(form.withAddedTables(it)) },
                    )
                    when {
                        form.chosen.isNotEmpty() -> InfoNotice(stringResource(Res.string.pc_add_locked), Modifier.testTag("playerCountAddLocked"))
                        adding -> Hint(
                            if (isTeams) {
                                pluralStringResource(Res.plurals.pc_new_teams, newSlots / PlayerCountRules.STEP, newSlots / PlayerCountRules.STEP)
                            } else {
                                pluralStringResource(Res.plurals.pc_new_slots, newSlots, newSlots)
                            },
                        )
                    }
                }
            }
        }
        if (adding && tournament.registration != null) {
            item(key = "waiting-title") {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    ChoiceHeader(pluralStringResource(Res.plurals.pc_waiting_title, newSlots, newSlots))
                    if (data.waiting.isEmpty()) Hint(stringResource(Res.string.pc_waiting_none)) else ChoiceSearch(form, onFormChange)
                }
            }
            val shown = data.waiting.filter { it.matches(form.query) }
            if (shown.isEmpty() && form.query.isNotBlank()) item(key = "waiting-none") { Hint(stringResource(Res.string.pc_no_match)) }
            items(shown, key = { "waiting-${it.emaId}" }) { person ->
                ListItemMotion {
                    ChoiceRow(
                        title = "${person.position}. ${person.name}",
                        detail = person.emaId,
                        checked = person.emaId in form.waiting,
                        enabled = true,
                        tag = "playerCountWaiting-${person.emaId}",
                        onToggle = { onFormChange(form.toggleWaiting(person.emaId, newSlots)) },
                    )
                }
            }
        }
        item(key = "leave") {
            Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                // Under the rows of the waiting list, whose touch area reaches past their text, xs more below keeps the
                // line in the middle.
                MtsTitledDivider(stringResource(Res.string.pc_leave_people), Modifier.padding(bottom = if (afterWaiting) MtsTheme.spacing.xs else 0.dp), style = MaterialTheme.typography.titleMedium.emphasized(), color = Color.Unspecified, allCaps = false)
                MarkedStatus(current, form.chosen.size)
                if (isTeams) Hint(stringResource(Res.string.pc_leave_people_teams))
                when {
                    adding -> InfoNotice(stringResource(Res.string.pc_remove_locked), Modifier.testTag("playerCountRemoveLocked"))
                    maxChosen == 0 -> InfoNotice(stringResource(Res.string.pc_minimum, current), Modifier.testTag("playerCountMinimum"))
                }
                if (!adding && maxChosen > 0) ChoiceSearch(form, onFormChange)
            }
        }
        if (!adding && maxChosen > 0) {
            val full = form.chosen.size >= maxChosen
            val shown = data.slots.filter { it.matches(form.query, teamNames[it.team]) }
            if (shown.isEmpty() && form.query.isNotBlank()) item(key = "slots-none") { Hint(stringResource(Res.string.pc_no_match)) }
            items(shown, key = { "slot-${it.id}" }) { slot ->
                ListItemMotion {
                    val checked = slot.id in form.chosen
                    // With teams, the team of each person under the name, so the organizer sees which teams break.
                    val team = if (isTeams) teamNames[slot.team] ?: "Team ${slot.team}" else null
                    ChoiceRow(
                        title = if (slot.emaId == null) stringResource(Res.string.pc_empty_slot, slot.id) else slot.label(),
                        detail = listOfNotNull(team, slot.emaId).joinToString(" · ").ifEmpty { null },
                        checked = checked,
                        enabled = checked || !full,
                        tag = "playerCountSlot-${slot.id}",
                        onToggle = { onFormChange(form.toggleChosen(slot.id, maxChosen)) },
                    )
                }
            }
        }
    }
    MtsDialogButtons {
        Button(
            onClick = onContinue,
            enabled = complete,
            buttonModifier = Modifier.testTag("playerCountContinue"),
        ) { ButtonText(stringResource(Res.string.pc_continue)) }
        TextButton(onClick = onCancel) { ButtonText(stringResource(Res.string.cancel)) }
    }
}

/** "Now" and "After the change", with what a change does in the info icon of "Now". */
@Composable
private fun NowAndAfter(current: Int, target: Int, during: Boolean = false) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // What a change does is in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
            TextWithInfo(
                stringResource(Res.string.pc_now, current, current / PlayerCountRules.STEP),
                stringResource(if (during) Res.string.pc_info_during else Res.string.pc_info),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Start,
                modifier = Modifier.testTag("playerCountNow"),
            )
            // A number that does not fit in tables of 4 is not a tournament: the line waits until it fits.
            if (target % PlayerCountRules.STEP == 0) {
                Text(
                    stringResource(Res.string.pc_after, target, target / PlayerCountRules.STEP),
                    style = MaterialTheme.typography.bodyLarge.emphasized(),
                    color = if (target != current) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("playerCountTarget"),
                )
            }
        }
    }
}

@Composable
internal fun CountSectionTitle(text: String) {
    // Titles centered (Ernesto, 14-dic-2026).
    Text(text, Modifier.fillMaxWidth(), style = MaterialTheme.typography.titleMedium.emphasized(), textAlign = TextAlign.Center)
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** "Marked 7: mark 1 more or unmark 3". Colored when it fits in whole tables. */
@Composable
private fun MarkedStatus(current: Int, marked: Int) {
    val fit = PlayerCountRules.markedFit(current, marked)
    val text = when {
        marked == 0 -> stringResource(Res.string.pc_marked_none)
        fit.fits -> stringResource(Res.string.pc_marked_fits, marked, marked / PlayerCountRules.STEP)
        fit.missing > 0 -> stringResource(Res.string.pc_marked_more_or_less, marked, fit.missing, fit.extra)
        else -> stringResource(Res.string.pc_marked_less, marked, fit.extra)
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium.emphasized(),
        color = when {
            marked == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
            fit.fits -> MtsTheme.colors.link
            else -> MaterialTheme.colorScheme.error
        },
        modifier = Modifier.testTag("playerCountChosen"),
    )
}

/** − tables added +, with whole tables of 4. */
@Composable
private fun AddTables(
    added: Int,
    canAdd: Boolean,
    lessDisabledReason: String,
    moreDisabledReason: String?,
    onChange: (Int) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppTooltipBox(lessDisabledReason, enabled = added == 0) {
            FocusedIconButton(
                onClick = { onChange(added - 1) },
                enabled = added > 0,
                buttonModifier = Modifier.stepBorder(added > 0).testTag("playerCountLess"),
            ) { Icon(Icons.Default.Remove, contentDescription = stringResource(Res.string.pc_remove_table)) }
        }
        Text(
            stringResource(Res.string.pc_added_tables, added),
            modifier = Modifier.padding(horizontal = 16.dp).testTag("playerCountAdded"),
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
        )
        AppTooltipBox(moreDisabledReason.orEmpty(), enabled = !canAdd && moreDisabledReason != null) {
            FocusedIconButton(
                onClick = { onChange(added + 1) },
                enabled = canAdd,
                buttonModifier = Modifier.stepBorder(canAdd).testTag("playerCountMore"),
            ) { Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.pc_add_table)) }
        }
    }
}

/** The search field of the lists, with the short hint of every search of the app. */
@Composable
private fun ChoiceSearch(form: PlayerCountForm, onFormChange: (PlayerCountForm) -> Unit) {
    AdminSearchField(
        value = form.query,
        onValueChange = { onFormChange(form.copy(query = it)) },
        modifier = Modifier.fillMaxWidth(),
        tag = "playerCountSearch",
    )
}

@Composable
private fun ChoiceHeader(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall.emphasized())
}

/** The outline of the − and + buttons, as an outlined icon button. */
@Composable
private fun Modifier.stepBorder(enabled: Boolean): Modifier {
    val outline = MaterialTheme.colorScheme.outline
    return border(1.dp, if (enabled) outline else outline.copy(alpha = 0.38f), CircleShape)
}

/** A whole line that toggles, with its checkbox. */
@Composable
private fun ChoiceRow(title: String, detail: String?, checked: Boolean, enabled: Boolean, tag: String, onToggle: () -> Unit) {
    MtsCheckboxRow(
        checked = checked,
        onCheckedChange = { onToggle() },
        modifier = Modifier.fillMaxWidth().testTag(tag),
        enabled = enabled,
        gap = 12.dp,
        contentPadding = PaddingValues(vertical = 4.dp),
        controlPadding = 0.dp,
    ) {
        Column(Modifier.weight(1f)) {
            val color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            Text(title, style = MaterialTheme.typography.bodyLarge, color = color)
            if (!detail.isNullOrBlank()) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/**
 * A person in the step Teams: the id on the left, apart from the name, like in the tables (Ernesto, 14-dic-2026); the
 * name in up to two lines without breaking words. Tests and screen readers read it as "#1 · Name".
 */
@Composable
internal fun TeamSlotName(slot: PlayerCountSlot, modifier: Modifier = Modifier) {
    val whole = if (slot.emaId == null) stringResource(Res.string.pc_empty_slot, slot.id) else slot.label()
    Row(
        modifier.clearAndSetSemantics { text = AnnotatedString(whole) },
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("#${slot.id}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        if (slot.emaId == null) {
            Text(whole.substringAfter(" · "), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            NameText(slot.name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyLarge, emphasized = false)
        }
    }
}

/** The team of a person in the step Teams: a button with its name, and a menu of the teams in play with how many they have. */
@Composable
internal fun TeamPicker(slotId: Int, current: Int, options: List<Pair<Int, Int>>, nameOf: (Int) -> String, onPick: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { open = true },
            buttonModifier = Modifier.testTag("playerCountMove-$slotId"),
        ) { ButtonText(nameOf(current)) }
        MtsDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (team, count) ->
                DropdownMenuItem(
                    text = { Text(stringResource(Res.string.pc_team_count, nameOf(team), count)) },
                    enabled = team == current || count < PlayerCountRules.STEP,
                    modifier = Modifier.testTag("playerCountMoveTo-$slotId-$team"),
                    onClick = {
                        open = false
                        if (team != current) onPick(team)
                    },
                )
            }
        }
    }
}
