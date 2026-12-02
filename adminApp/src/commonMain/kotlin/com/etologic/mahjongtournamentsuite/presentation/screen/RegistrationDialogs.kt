package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitlesAbove
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.change
import mahjongtournamentsuite.adminapp.generated.resources.no_player_found
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_ema_pending
import mahjongtournamentsuite.adminapp.generated.resources.reg_choose_new_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_ema_self_managed
import mahjongtournamentsuite.adminapp.generated.resources.reg_ema_request_title
import mahjongtournamentsuite.adminapp.generated.resources.reg_ema_request_hint
import mahjongtournamentsuite.adminapp.generated.resources.reg_national_id
import mahjongtournamentsuite.adminapp.generated.resources.reg_address
import mahjongtournamentsuite.adminapp.generated.resources.reg_postal_code
import mahjongtournamentsuite.adminapp.generated.resources.reg_phone
import mahjongtournamentsuite.adminapp.generated.resources.reg_photo
import mahjongtournamentsuite.adminapp.generated.resources.reg_no_photo
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.reg_choose_ema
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
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_invalid_ema
import mahjongtournamentsuite.adminapp.generated.resources.reg_problem_invalid_email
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
                title = { MtsDialogTitle(title) },
                text = {
                    Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (registration == null) {
                            // The same EMA search as the registration dialog of the Player app.
                            val chosen = person
                            if (chosen == null) {
                                EmaSearch(registry, query, { query = it }, stringResource(Res.string.reg_pick_person)) {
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
                                fontWeight = FontWeight.SemiBold,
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
                                    EmaSearch(registry, query, { query = it }, stringResource(if (registration.emaPending) Res.string.reg_choose_new_ema else Res.string.reg_choose_ema)) {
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
                        MtsOutlinedTextField(
                            value = food,
                            onValueChange = { food = it.take(MAX_FOOD_RESTRICTIONS_LENGTH) },
                            title = stringResource(Res.string.reg_food),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                        )
                        if (settings.extras.isNotEmpty()) {
                            HorizontalDivider(Modifier.padding(vertical = MtsTheme.spacing.xs))
                            RegistrationExtrasForm(
                                fields = settings.extras,
                                answers = extras,
                                onAnswers = { extras = it },
                                currency = settings.currency,
                                showChangeUntil = false,
                                modifier = Modifier.testTag("registration-edit-extras"),
                            )
                        }
                        RegistrationExtrasTotal(settings.feeCents, settings.currency, settings.extras, extras)
                        MtsCheckboxRow(text = stringResource(Res.string.reg_paid), checked = paid, onCheckedChange = { paid = it })
                        if (registration == null) {
                            MtsCheckboxRow(text = stringResource(Res.string.reg_notify), checked = notify, onCheckedChange = { notify = it })
                        }
                        MtsDialogScrollButtons {
                            FocusedButton(
                                enabled = person != null,
                                onClick = { person?.let { onSave(it.emaId, email, team, food, paid, notify, RegistrationExtras.clean(settings.extras, extras)) } },
                            ) { ButtonText(stringResource(Res.string.reg_save)) }
                            FocusedTextButton(onClick = onDismiss) { ButtonText(stringResource(Res.string.cancel)) }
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
private fun EmaSearch(registry: List<Player>, query: String, onQueryChange: (String) -> Unit, label: String, onPick: (Player) -> Unit) {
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
    )
}

@Composable
private fun EmaPendingCard(registration: AdminRegistration) {
    Card(
        Modifier.fillMaxWidth().testTag("registration-ema-request"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            val request = registration.emaRequest
            if (registration.emaSelfManaged || request == null) {
                Text(stringResource(Res.string.reg_ema_self_managed), style = MaterialTheme.typography.bodyMedium)
                return@Column
            }
            Text(stringResource(Res.string.reg_ema_request_title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf(
                        Res.string.reg_national_id to request.nationalId,
                        Res.string.reg_address to request.address,
                        Res.string.reg_postal_code to request.postalCode,
                        Res.string.reg_phone to request.phone,
                        Res.string.reg_email to registration.email,
                    ).forEach { (label, value) ->
                        Text("${stringResource(label)}: $value", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Text("${stringResource(Res.string.reg_photo)}:", style = MaterialTheme.typography.bodyMedium)
                if (request.photoUrl != null) {
                    PlayerPhoto(photoUrl = request.photoUrl, name = registration.name, size = 72.dp)
                } else {
                    Text(stringResource(Res.string.reg_no_photo), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(stringResource(Res.string.reg_ema_request_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            title = { MtsDialogTitle(stringResource(Res.string.reg_import_title)) },
            text = {
                // The rows and the buttons scroll together (Ernesto, 29-nov-2026).
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    result?.let { read ->
                        if (read.replaced > 0) {
                            Text(
                                pluralStringResource(Res.plurals.reg_import_replaces, read.replaced, read.replaced),
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("registrations-import-replaces"),
                            )
                        }
                        Text(pluralStringResource(Res.plurals.reg_import_ready, read.rows.size, read.rows.size), fontWeight = FontWeight.SemiBold)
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
                                HorizontalDivider()
                            }
                        }
                    }
                    MtsDialogScrollButtons {
                        val chosen = file
                        val ready = result?.rows?.size ?: 0
                        if (ready > 0) {
                            FocusedButton(
                                enabled = !busy,
                                onClick = {
                                    busy = true
                                    scope.launch {
                                        when (val done = apply(chosen.first, chosen.second)) {
                                            is AppResult.Success -> onDone(done.value.imported)
                                            is AppResult.Failure -> error = done.error.toUiText()
                                        }
                                        busy = false
                                    }
                                },
                            ) { ButtonText(stringResource(Res.string.reg_import_apply, ready)) }
                        }
                        FocusedTextButton(enabled = !busy, onClick = { onDone(null) }) { ButtonText(stringResource(Res.string.cancel)) }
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
    else -> code
}
