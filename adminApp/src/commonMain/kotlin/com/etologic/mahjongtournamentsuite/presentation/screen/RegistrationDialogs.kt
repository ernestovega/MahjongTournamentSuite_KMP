package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MAX_FOOD_RESTRICTIONS_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.MAX_REGISTRATION_TEAM_NAME_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationImport
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.change
import mahjongtournamentsuite.adminapp.generated.resources.no_player_found
import mahjongtournamentsuite.adminapp.generated.resources.reg_already_in_list
import mahjongtournamentsuite.adminapp.generated.resources.reg_choose_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_choose_new_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_ema_self_managed
import mahjongtournamentsuite.adminapp.generated.resources.reg_email
import mahjongtournamentsuite.adminapp.generated.resources.reg_email_optional
import mahjongtournamentsuite.adminapp.generated.resources.reg_file_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_food
import mahjongtournamentsuite.adminapp.generated.resources.reg_import_apply
import mahjongtournamentsuite.adminapp.generated.resources.reg_import_ready
import mahjongtournamentsuite.adminapp.generated.resources.reg_import_replaces
import mahjongtournamentsuite.adminapp.generated.resources.reg_import_title
import mahjongtournamentsuite.adminapp.generated.resources.reg_import_with_problems
import mahjongtournamentsuite.adminapp.generated.resources.reg_notify
import mahjongtournamentsuite.adminapp.generated.resources.reg_paid
import mahjongtournamentsuite.adminapp.generated.resources.reg_pick_person
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_duplicate_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_ema_not_found
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_ema_pending
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_invalid_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_invalid_email
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_similar_team
import mahjongtournamentsuite.adminapp.generated.resources.reg_save
import mahjongtournamentsuite.adminapp.generated.resources.reg_shared_email
import mahjongtournamentsuite.adminapp.generated.resources.reg_team_optional
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton

/** Adds a person ([registration] null) or changes one. */
@Composable
internal fun RegistrationEditDialog(
    title: String,
    registration: AdminRegistration?,
    registry: List<Player>,
    isTeams: Boolean,
    teamName: String,
    onSave: (emaId: String, email: String, teamName: String, food: String, paid: Boolean, notify: Boolean, extras: Map<String, RegistrationExtraAnswer>) -> Unit,
    onDismiss: () -> Unit,
    settings: RegistrationSettings = RegistrationSettings(),
    /** After the draw only the payment, the food restrictions and the extra options change. */
    afterDraw: Boolean = false,
    /** The EMA numbers already in the list: the search shows them greyed out with the reason, and they cannot be picked. */
    registeredEmaIds: Set<String> = emptySet(),
    /** False while the organization has not accepted the use of the food restrictions: the field is hidden. */
    showFood: Boolean = true,
) {
    var person by remember { mutableStateOf(registration?.let { Player(it.emaId, it.name, "", it.country) }) }
    var picking by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(registration?.email.orEmpty()) }
    var team by remember { mutableStateOf(teamName) }
    var food by remember { mutableStateOf(registration?.foodRestrictions.orEmpty()) }
    var paid by remember { mutableStateOf(registration?.paid == true) }
    var notify by remember { mutableStateOf(true) }
    // A new person starts with the options that the organizer marks at first.
    var extras by remember { mutableStateOf(registration?.extras ?: RegistrationExtras.defaults(settings.extras)) }
    var query by remember { mutableStateOf("") }
    TrackedDialog(if (registration == null) "AddRegistration" else "EditRegistration") {
        // Each field has its title above it, as in the forms (Ernesto, 2026-12-02).
        FieldTitlesAbove {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { ClosableDialogTitle(title, onClose = onDismiss) },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (registration == null) {
                            // The same EMA search as the registration dialog of the Player app.
                            val chosen = person
                            if (chosen == null) {
                                EmaSearch(registry, registeredEmaIds, query, { query = it }, stringResource(Res.string.reg_pick_person)) {
                                    person = it
                                    query = ""
                                }
                            } else {
                                PickedEmaPlayerRow(chosen.emaId, chosen) {
                                    FocusedTextButton(onClick = { person = null }, buttonModifier = Modifier.testTag("registration-change-ema")) {
                                        ButtonText(stringResource(Res.string.change))
                                    }
                                }
                            }
                        } else {
                            val shown = person?.takeIf { it.emaId != registration.emaId }
                            Text(
                                shown?.let { "${it.displayName.ifBlank { it.emaId }} · ${it.emaId}" } ?: "${registration.name} · ${if (registration.emaPending) emaLabel(registration) else registration.shownEmaId}",
                                style = LocalTextStyle.current.emphasized(),
                            )
                            if (registration.emaPending && shown == null) EmaPendingCard(registration)
                            if (registration.hasEmaProblem && !afterDraw) {
                                if (shown == null) {
                                    ProblemLines(registration.problems.filter { it in AdminRegistration.EMA_PROBLEMS })
                                    registration.fileEmaId?.let {
                                        Text(stringResource(Res.string.reg_file_ema, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (picking) {
                                    EmaSearch(registry, registeredEmaIds - registration.emaId, query, { query = it }, stringResource(if (registration.emaPending) Res.string.reg_choose_new_ema else Res.string.reg_choose_ema)) {
                                        person = it
                                        query = ""
                                        picking = false
                                    }
                                } else {
                                    OutlinedButton(onClick = { picking = true }, modifier = Modifier.fillMaxWidth().testTag("registration-choose-ema")) {
                                        ButtonText(stringResource(if (registration.emaPending) Res.string.reg_choose_new_ema else Res.string.reg_choose_ema))
                                    }
                                }
                            }
                        }
                        MtsOutlinedTextField(
                            value = email,
                            onValueChange = { email = it.trim() },
                            title = stringResource(if (registration == null) Res.string.reg_email_optional else Res.string.reg_email),
                            singleLine = true,
                            enabled = !afterDraw,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (isTeams && !afterDraw) {
                            MtsOutlinedTextField(
                                value = team,
                                onValueChange = { team = it.take(MAX_REGISTRATION_TEAM_NAME_LENGTH) },
                                title = stringResource(Res.string.reg_team_optional),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (showFood) {
                            MtsOutlinedTextField(
                                value = food,
                                onValueChange = { food = it.take(MAX_FOOD_RESTRICTIONS_LENGTH) },
                                title = stringResource(Res.string.reg_food),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                            )
                        }
                        if (settings.extras.isNotEmpty()) {
                            // The field above ends at its border, the title below keeps room over its letters: sm over
                            // the line and xs under it keep it in the middle (Ernesto, 14-dic-2026: always symmetric). Huge
                            // letters keep more room over them by themselves.
                            val under = if (LocalDensity.current.fontScale >= HUGE_LETTERS) 0.dp else MtsTheme.spacing.xs
                            MtsSectionDivider(Modifier.padding(top = MtsTheme.spacing.sm, bottom = under))
                            RegistrationExtrasForm(
                                fields = settings.extras,
                                answers = extras,
                                onAnswers = { extras = it },
                                currency = settings.currency,
                                showChangeUntil = false,
                                modifier = Modifier.testTag("registration-edit-extras"),
                            )
                        }
                        RegistrationExtrasTotal(settings.feeCents, settings.currency, settings.extras, extras, lineTop = MtsTheme.spacing.xs)
                        MtsCheckboxRow(text = stringResource(Res.string.reg_paid), checked = paid, onCheckedChange = { paid = it })
                        if (registration == null) {
                            MtsCheckboxRow(text = stringResource(Res.string.reg_notify), checked = notify, onCheckedChange = { notify = it })
                        }
                        MtsDialogScrollButtons {
                            FocusedButton(
                                enabled = person != null,
                                onClick = { person?.let { onSave(it.emaId, email, team, food, paid, notify, RegistrationExtras.clean(settings.extras, extras)) } },
                            ) { ButtonText(stringResource(Res.string.reg_save)) }
                        }
                    }
                },
                confirmButton = ButtonsInContent,
            )
        }
    }
}

/**
 * A person who registered without an EMA number. From the country of the tournament: the details that the federation
 * needs, which the organizer can select and copy. From another country: the person gets the number itself.
 */
/** The shared EMA search, with the texts of this dialog. */
@Composable
private fun EmaSearch(
    registry: List<Player>,
    registered: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    label: String,
    onPick: (Player) -> Unit,
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    EmaPlayerSearchField(
        query = query,
        onQueryChange = onQueryChange,
        players = registry,
        onPick = onPick,
        noMatchesText = stringResource(Res.string.no_player_found),
        label = label,
        focusRequester = focus,
        fieldTag = "registration-ema-search",
        modifier = Modifier.fillMaxWidth(),
        unavailableReason = { player -> if (player.emaId in registered) stringResource(Res.string.reg_already_in_list) else null },
    )
}

@Composable
private fun EmaPendingCard(registration: AdminRegistration) {
    MtsCard(Modifier.fillMaxWidth().testTag("registration-ema-request"), style = MtsCardStyle.Flat) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Text(stringResource(Res.string.reg_ema_self_managed), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Shows what the chosen CSV or Excel file of the Google Form will do, and imports it. */
@Composable
internal fun RegistrationImportDialog(
    file: Pair<String, ByteArray>,
    preview: suspend (String, ByteArray) -> AppResult<RegistrationImport>,
    apply: suspend (String, ByteArray) -> AppResult<RegistrationImport>,
    onDone: (imported: Int?) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var result by remember { mutableStateOf<RegistrationImport?>(null) }
    var busy by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<UiText?>(null) }
    LaunchedEffect(file) {
        busy = true
        when (val read = preview(file.first, file.second)) {
            is AppResult.Success -> result = read.value
            is AppResult.Failure -> error = read.error.toUiText()
        }
        busy = false
    }
    error?.let {
        // Nothing to review without a readable file: the error closes the import too.
        AppErrorDialog(
            message = it,
            onDismiss = {
                error = null
                if (result == null) onDone(null)
            },
        )
        if (result == null) return
    }
    TrackedDialog("ImportRegistrations") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDone(null) },
            title = { ClosableDialogTitle(stringResource(Res.string.reg_import_title), onClose = { onDone(null) }, enabled = !busy) },
            text = {
                // The rows and the buttons scroll together (Ernesto, 29-nov-2026).
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // The bar is for reading the file. Importing shows its spinner in the button, at the end of the list,
                    // where the bar is out of sight (Ernesto, 19-dic-2026: the press seemed to do nothing).
                    if (busy && result == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                    result?.let { read ->
                        if (read.replaced > 0) {
                            Text(
                                pluralStringResource(Res.plurals.reg_import_replaces, read.replaced, read.replaced),
                                style = LocalTextStyle.current.emphasized(),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("registrations-import-replaces"),
                            )
                        }
                        Text(pluralStringResource(Res.plurals.reg_import_ready, read.rows.size, read.rows.size), style = LocalTextStyle.current.emphasized())
                        if (read.rows.any { it.problems.isNotEmpty() }) MtsDialogText(stringResource(Res.string.reg_import_with_problems))
                        Column {
                            read.rows.forEach { row ->
                                Column(Modifier.padding(vertical = 4.dp)) {
                                    Text(
                                        "${row.line}. ${row.registryName ?: "${row.firstName} ${row.lastName}".trim()} · ${row.emaId}" +
                                            (row.team?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    row.problems.forEach { problem ->
                                        Text(problemText(problem), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    }
                                    if (row.sharedEmail) {
                                        Text(stringResource(Res.string.reg_shared_email), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                MtsDivider()
                            }
                        }
                    }
                    MtsDialogScrollButtons {
                        val chosen = file
                        val ready = result?.rows?.size ?: 0
                        if (ready > 0) {
                            FocusedButton(
                                onClick = onClick@{
                                    if (busy) return@onClick
                                    busy = true
                                    scope.launch {
                                        when (val done = apply(chosen.first, chosen.second)) {
                                            is AppResult.Success -> onDone(done.value.imported)
                                            is AppResult.Failure -> error = done.error.toUiText()
                                        }
                                        busy = false
                                    }
                                },
                                modifier = Modifier.testTag("registrations-import-apply"),
                            ) { BusyButtonText(stringResource(Res.string.reg_import_apply, ready), busy = busy && result != null) }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

@Composable
internal fun problemText(code: String): String = when (code) {
    "INVALID_EMA" -> stringResource(Res.string.reg_problem_invalid_ema)
    "DUPLICATE_EMA" -> stringResource(Res.string.reg_problem_duplicate_ema)
    "INVALID_EMAIL" -> stringResource(Res.string.reg_problem_invalid_email)
    "EMA_NOT_FOUND" -> stringResource(Res.string.reg_problem_ema_not_found)
    AdminRegistration.EMA_PENDING -> stringResource(Res.string.reg_problem_ema_pending)
    SIMILAR_TEAM_PROBLEM -> stringResource(Res.string.reg_problem_similar_team)
    else -> code
}
