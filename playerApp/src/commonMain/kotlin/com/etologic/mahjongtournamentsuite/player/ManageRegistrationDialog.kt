package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MAX_REGISTRATION_TEAM_NAME_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.REGISTRATION_TEAM_SIZE
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasEndLine
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasSummary
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationFieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.action_cancel
import mahjongtournamentsuite.playerapp.generated.resources.field_search
import mahjongtournamentsuite.playerapp.generated.resources.preg_add_member
import mahjongtournamentsuite.playerapp.generated.resources.preg_add_member_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_confirm
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_message
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_captain
import mahjongtournamentsuite.playerapp.generated.resources.preg_create_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_edit
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_field
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_have
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_extras_until
import mahjongtournamentsuite.playerapp.generated.resources.preg_leave_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_ema_other
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_own_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_remove_member
import mahjongtournamentsuite.playerapp.generated.resources.preg_rename_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_save
import mahjongtournamentsuite.playerapp.generated.resources.preg_shared_email_note
import mahjongtournamentsuite.playerapp.generated.resources.preg_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/**
 * The own registration: the extra options, the food restrictions, the team, and the cancellation. After the draw
 * ([afterDraw]) only the extra options and the food restrictions change: there is no team to set up and no place to
 * leave.
 */
@Composable
internal fun ManageRegistrationDialog(
    tournament: Tournament,
    settings: RegistrationSettings?,
    own: OwnRegistration,
    list: TournamentRegistrations?,
    onChanged: (OwnRegistration) -> Unit,
    onCancelled: () -> Unit,
    onDismiss: () -> Unit,
    afterDraw: Boolean = false,
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    val tournamentId = tournament.id
    var food by remember(own.emaId) { mutableStateOf(own.foodRestrictions) }
    var consent by remember(own.emaId) { mutableStateOf(own.foodRestrictions.isNotBlank()) }
    var signedIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { signedIn = presenter.signedIn() }
    val askFoodScope = rememberFoodScopeAsk(tournamentId)
    val fields = settings?.extras.orEmpty()
    var extras by remember(own.emaId, own.extras) { mutableStateOf(own.extras) }
    val locked = lockedExtras(tournament, settings)
    val extrasChanged = RegistrationExtras.clean(fields, extras) != RegistrationExtras.clean(fields, own.extras)
    var teamName by remember(own.teamId) { mutableStateOf(list?.teams?.firstOrNull { it.id == own.teamId }?.name.orEmpty()) }
    var member by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    // The button that waits for the server: it shows the spinner, the others wait off (busy-confirm-buttons).
    var pressed by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }
    val team = list?.teams?.firstOrNull { it.id == own.teamId }
    val isCaptain = team?.captainEmaId == own.emaId

    fun run(key: String, block: suspend () -> AppResult<OwnRegistration>) = scope.launch {
        busy = true
        pressed = key
        when (val result = block()) {
            is AppResult.Success -> onChanged(result.value)
            is AppResult.Failure -> error = result.error.toUiText()
        }
        busy = false
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    askFoodScope.Show()
    TrackedDialog("ManageRegistration") {
        AlertDialog(
            onDismissRequest = onDismiss,
            // The cross of the title closes it, with no Close button (Ernesto, 2026-12-15).
            title = {
                ClosableDialogTitle(
                    stringResource(Res.string.preg_manage_title),
                    onClose = onDismiss,
                    subtitle = "${own.name} · ${if (own.emaPending) stringResource(Res.string.preg_ema_pending) else own.emaId}",
                )
            },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (own.sharedEmail) {
                        Text(
                            stringResource(Res.string.preg_shared_email_note, own.email),
                            style = MaterialTheme.typography.bodySmall,
                            color = MtsTheme.colors.warning,
                            modifier = Modifier.testTag("registration-shared-email"),
                        )
                        // 16 dp on each side with the spacing of the column, like the lines after the questions (Ernesto, 23-dic-2026).
                        MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.sm))
                    }
                    if (fields.isNotEmpty()) {
                        RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), lockedIds = locked, enabled = !busy)
                    }
                    // Food restrictions is one more question: a plain line apart from the last one (Ernesto, 14-dic-2026).
                    RegistrationExtrasEndLine(fields, extras, lockedIds = locked)
                    FoodFields(food, { food = it }, consent, { consent = it }, toProfile = signedIn)
                    if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    if (!afterDraw && list?.isTeams == true) {
                        // Air on both sides, as the lines above it (Ernesto, 16-dic-2026: "aquí falta aire").
                        MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.xs))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Groups, contentDescription = null)
                            // How the teams work is in the info icon (Ernesto, 14-dic-2026: no explanatory text on screen).
                            TextWithInfo(
                                stringResource(Res.string.preg_team),
                                stringResource(Res.string.preg_team_info, REGISTRATION_TEAM_SIZE),
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Start,
                            )
                        }
                        OutlinedTextField(
                            value = teamName,
                            onValueChange = { teamName = it.take(MAX_REGISTRATION_TEAM_NAME_LENGTH) },
                            label = { Text(stringResource(Res.string.preg_team_name)) },
                            singleLine = true,
                            enabled = team == null || isCaptain,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (team == null) {
                            TextButton(
                                enabled = (!busy || pressed == "create") && teamName.isNotBlank(),
                                onClick = { if (!busy) run("create") { presenter.createTeam(tournamentId, teamName) } },
                            ) {
                                BusyButtonText(stringResource(Res.string.preg_create_team), busy = busy && pressed == "create")
                            }
                        } else {
                            if (isCaptain && teamName.isNotBlank() && teamName != team.name) {
                                TextButton(
                                    enabled = !busy || pressed == "rename",
                                    onClick = { if (!busy) run("rename") { presenter.renameTeam(tournamentId, teamName) } },
                                ) { BusyButtonText(stringResource(Res.string.preg_rename_team), busy = busy && pressed == "rename") }
                            }
                            team.members.forEach { emaId ->
                                val name = list.registrations.firstOrNull { it.emaId == emaId }?.name ?: emaId
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        if (emaId == team.captainEmaId) stringResource(Res.string.preg_captain, name) else name,
                                        Modifier.weight(1f),
                                    )
                                    if (isCaptain && emaId != own.emaId) {
                                        TextButton(
                                            enabled = !busy || pressed == "remove-$emaId",
                                            onClick = { if (!busy) run("remove-$emaId") { presenter.removeMember(tournamentId, emaId) } },
                                        ) {
                                            BusyButtonText(stringResource(Res.string.preg_remove_member), busy = busy && pressed == "remove-$emaId")
                                        }
                                    }
                                }
                            }
                            if (isCaptain && team.members.size < REGISTRATION_TEAM_SIZE) {
                                MtsOutlinedTextField(
                                    value = member,
                                    onValueChange = { member = it.filter(Char::isDigit).take(8) },
                                    label = { Text(stringResource(Res.string.preg_add_member)) },
                                    info = stringResource(Res.string.preg_add_member_hint),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                TextButton(
                                    enabled = (!busy || pressed == "add") && (busy || member.length == 8),
                                    onClick = onClick@{
                                        if (busy) return@onClick
                                        val emaId = member
                                        member = ""
                                        run("add") { presenter.addMember(tournamentId, emaId) }
                                    },
                                ) { BusyButtonText(stringResource(Res.string.preg_add_member), busy = busy && pressed == "add") }
                            }
                            TextButton(
                                enabled = !busy || pressed == "leave",
                                onClick = { if (!busy) run("leave") { presenter.leaveTeam(tournamentId) } },
                            ) { BusyButtonText(stringResource(Res.string.preg_leave_team), busy = busy && pressed == "leave") }
                        }
                    }
                    // The buttons go at the end of the form, inside its scroll (Ernesto, 29-nov).
                    MtsDialogScrollButtons {
                        Button(
                            enabled = (!busy || pressed == "save") &&
                                (food.isBlank() || consent) &&
                                (food != own.foodRestrictions || extrasChanged) &&
                                RegistrationExtras.firstMissing(fields, extras) == null,
                            onClick = onClick@{
                                if (busy) return@onClick
                                // While the question of where the food goes is open, the button waits off, without a spinner.
                                busy = true
                                pressed = null
                                val changed = signedIn && food.trim() != own.foodRestrictions.trim()
                                askFoodScope.ask(food, changed, cancel = { busy = false }) { where ->
                                    run("save") {
                                        presenter.saveOwn(tournamentId, food, consent, if (extrasChanged) RegistrationExtras.clean(fields, extras) else null, where.profile)
                                            .also { if (it is AppResult.Success) presenter.copyFood(food, consent, where.tournaments) }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("registration-save"),
                        ) { BusyButtonText(stringResource(Res.string.preg_save), busy = busy && pressed == "save") }
                        if (!afterDraw) {
                            OutlinedButton(
                                enabled = !busy,
                                onClick = { confirmCancel = true },
                                colors = MtsButtons.destructiveOutlinedColors(),
                                border = MtsButtons.destructiveBorder(!busy),
                                modifier = Modifier.testTag("registration-cancel"),
                            ) { ButtonText(stringResource(Res.string.preg_cancel)) }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
    // The confirmation opens on top of the form, which stays behind it: after CANCEL REGISTRATION the form must not show up
    // again while the server answers (Ernesto, 13-dic: it opened again with its animation and blinked). The confirmation
    // stays, busy, until the answer; a success closes both at once.
    if (confirmCancel) {
        TrackedDialog("CancelRegistration") {
            AlertDialog(
                onDismissRequest = { if (!cancelling) confirmCancel = false },
                title = { ClosableDialogTitle(stringResource(Res.string.preg_cancel_title), onClose = { confirmCancel = false }, enabled = !cancelling) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (cancelling) LinearProgressIndicator(Modifier.fillMaxWidth().testTag("registration-cancelling"))
                        MtsDialogText(stringResource(Res.string.preg_cancel_message))
                    }
                },
                confirmButton = {
                    MtsDialogButtons {
                        Button(
                            colors = MtsButtons.destructiveColors(),
                            onClick = onClick@{
                                if (cancelling) return@onClick
                                cancelling = true
                                scope.launch {
                                    when (val result = presenter.cancel(tournamentId)) {
                                        is AppResult.Success -> onCancelled()
                                        is AppResult.Failure -> {
                                            confirmCancel = false
                                            error = result.error.toUiText()
                                        }
                                    }
                                    cancelling = false
                                }
                            },
                            modifier = Modifier.testTag("registration-cancel-confirm"),
                        ) { BusyButtonText(stringResource(Res.string.preg_cancel_confirm), busy = cancelling) }
                    }
                },
            )
        }
    }
}

/** The local date of the venue today, as yyyy-MM-dd: the day that decides whether an option can still change. */
internal fun venueToday(tournament: Tournament): String = tournament.currentVenueDateTime().date.toString()

/** The extra options that the person can no longer change today. */
internal fun lockedExtras(tournament: Tournament, settings: RegistrationSettings?): Set<String> {
    val today = venueToday(tournament)
    return settings?.extras.orEmpty().filter { RegistrationExtras.isLocked(it, today, tournament.eventStartDate) }.map { it.id }.toSet()
}

/**
 * The last day on which the person can still change one of its options: the latest of their own last days, never
 * past the day before the tournament. Null when everything is closed or there is no day to say.
 */
internal fun lastChangeDay(tournament: Tournament, settings: RegistrationSettings?): String? {
    val dayBefore = tournament.eventStartDate?.let { runCatching { LocalDate.parse(it).minus(1, DateTimeUnit.DAY).toString() }.getOrNull() }
    val locked = lockedExtras(tournament, settings)
    val open = settings?.extras.orEmpty().filter { it.id !in locked }
    if (open.isEmpty()) return null
    val days = open.map { field -> listOfNotNull(field.changeUntil, dayBefore).minOrNull() }
    // An option without any last day keeps the whole sentence out: it has no day to say.
    if (days.any { it == null }) return null
    return days.filterNotNull().maxOrNull()
}

/** The lines of the fee and of the answers, with the total and the last day to change them. Nothing without them. */
@Composable
internal fun OwnExtrasLines(own: OwnRegistration, tournament: Tournament, settings: RegistrationSettings?) {
    if (!RegistrationExtras.hasAny(settings) || settings == null) return
    Column(Modifier.fillMaxWidth().testTag("registration-own-extras"), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        RegistrationExtrasSummary(settings.feeCents, settings.currency, settings.extras, own.extras)
        lastChangeDay(tournament, settings)?.let { day ->
            Text(
                stringResource(Res.string.preg_extras_until, formatLocalizedDate(day)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * After the draw, the own registration in the Info tab: what the person pays and its options, with Edit while an
 * option can still change. Nothing for a tournament without fee and options, or for a person without a registration.
 */
@Composable
internal fun OwnRegistrationInfoCard(tournament: Tournament) {
    val settings = tournament.registration
    if (!RegistrationExtras.hasAny(settings)) return
    val presenter = koinInject<PlayerRegistrationPresenter>()
    var own by remember(tournament.id) { mutableStateOf<OwnRegistration?>(null) }
    var managing by remember { mutableStateOf(false) }
    LaunchedEffect(tournament.id) {
        (presenter.loadOwn(tournament.id) as? AppResult.Success)?.let { own = it.value }
    }
    val mine = own?.takeIf { it.status != RegistrationStatus.PENDING } ?: return
    MtsCard(Modifier.entrance().fillMaxWidth().testTag("registration-own-info"), style = MtsCardStyle.Flat) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            // With big letters Edit goes under the title, so no word of the title breaks in two (17-dic-2026).
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    Icon(Icons.Default.HowToReg, contentDescription = null, tint = MtsTheme.colors.link)
                    Text(stringResource(Res.string.preg_own_title), style = MaterialTheme.typography.titleMedium.emphasized())
                }
                Button(onClick = { managing = true }, modifier = Modifier.testTag("registration-manage")) {
                    Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                    ButtonText(stringResource(Res.string.preg_edit), Modifier.padding(start = MtsTheme.spacing.sm))
                }
            }
            OwnExtrasLines(mine, tournament, settings)
        }
    }
    if (managing) {
        ManageRegistrationDialog(
            tournament = tournament,
            settings = settings,
            own = mine,
            list = null,
            onChanged = { own = it },
            onCancelled = { managing = false },
            onDismiss = { managing = false },
            afterDraw = true,
        )
    }
}

/**
 * The EMA number of the own registration is pending: the person asks its federation for it privately and writes it
 * here ([onEmaNumber]) once the registration is confirmed.
 */
@Composable
internal fun OwnEmaPending(own: OwnRegistration, onEmaNumber: () -> Unit) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), modifier = Modifier.testTag("registration-ema-pending")) {
        Icon(Icons.Default.Badge, contentDescription = null, tint = MtsTheme.colors.warning, modifier = Modifier.size(20.dp.withTextScale()))
        Text(
            stringResource(Res.string.preg_mine_ema_other),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
    }
    if (own.status != RegistrationStatus.PENDING) {
        OutlinedButton(onClick = onEmaNumber, modifier = Modifier.testTag("registration-ema-number")) {
            ButtonText(stringResource(Res.string.preg_ema_number_have))
        }
    }
}

/**
 * The person finds the EMA number that its federation gave it, with the same EMA search as
 * the registration. [onSave] gives an error or null.
 */
@Composable
internal fun OwnEmaNumberDialog(loadRegistry: suspend () -> List<Player>, onSave: suspend (String) -> UiText?, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var registry by remember { mutableStateOf<List<Player>>(emptyList()) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<Player?>(null) }
    val emaId = picked?.emaId.orEmpty()
    LaunchedEffect(Unit) { registry = loadRegistry() }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    TrackedDialog("OwnEmaNumber") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            title = { ClosableDialogTitle(stringResource(Res.string.preg_ema_number_title), onClose = onDismiss, enabled = !busy) },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    RegistrationFieldTitle(stringResource(Res.string.preg_ema_number_field), info = stringResource(Res.string.preg_ema_number_info))
                    val chosen = picked
                    if (chosen == null) {
                        EmaPlayerSearchField(
                            query = query,
                            onQueryChange = { query = it },
                            players = registry,
                            onPick = { picked = it },
                            noMatchesText = stringResource(Res.string.preg_no_matches),
                            placeholder = stringResource(Res.string.field_search),
                            enabled = !busy,
                            fieldTag = "registration-ema-number-field",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        PickedEmaPlayerRow(chosen.emaId, chosen) {
                            TextButton(onClick = { picked = null }, enabled = !busy, modifier = Modifier.testTag("registration-ema-number-change")) {
                                ButtonText(stringResource(Res.string.action_cancel))
                            }
                        }
                    }
                    MtsDialogScrollButtons {
                        Button(
                            enabled = emaId.isNotEmpty(),
                            onClick = onClick@{
                                if (busy) return@onClick
                                busy = true
                                scope.launch {
                                    error = onSave(emaId)
                                    busy = false
                                }
                            },
                            modifier = Modifier.testTag("registration-ema-number-save"),
                        ) { BusyButtonText(stringResource(Res.string.preg_save), busy = busy) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}
