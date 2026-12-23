package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MAX_REGISTRATION_TEAM_NAME_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.REGISTRATION_TEAM_SIZE
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationTeam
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
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasSummary
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationFieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.rememberTournamentFormState
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.TeamNames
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
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_confirm
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_message
import mahjongtournamentsuite.playerapp.generated.resources.preg_cancel_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_create_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_edit
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_field
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_have
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_extras_until
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_leave_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_ema_other
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_own_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_save
import mahjongtournamentsuite.playerapp.generated.resources.preg_shared_email_note
import mahjongtournamentsuite.playerapp.generated.resources.preg_team
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_complete
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_count
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_full_warning
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_name
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_suggestions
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
    val team = list?.teams?.firstOrNull { it.id == own.teamId }
    var teamName by remember(own.teamId, team?.name) { mutableStateOf(team?.name.orEmpty()) }
    var busy by remember { mutableStateOf(false) }
    // The button that waits for the server: it shows the spinner, the others wait off (busy-confirm-buttons).
    var pressed by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var confirmCancel by remember { mutableStateOf(false) }
    var cancelling by remember { mutableStateOf(false) }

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
    val foodChanged = food != own.foodRestrictions
    val valid = (food.isBlank() || consent) && RegistrationExtras.firstMissing(fields, extras) == null
    val save = save@{
        if (busy || !valid || !(foodChanged || extrasChanged)) return@save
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
    }
    val teamSection = if (!afterDraw && list?.isTeams == true) {
        TournamentFormSection(
            key = REGISTRATION_SECTION_TEAM,
            title = stringResource(Res.string.preg_team),
            icon = Icons.Default.Groups,
            // How the teams work is in the info icon (Ernesto, 14-dic-2026: no explanatory text on screen).
            info = stringResource(Res.string.preg_team_info, REGISTRATION_TEAM_SIZE),
            content = {
                TeamFields(
                    own = own,
                    team = team,
                    teams = list.teams,
                    names = list.registrations.associate { it.emaId to it.name },
                    teamName = teamName,
                    onTeamName = { teamName = it.take(MAX_REGISTRATION_TEAM_NAME_LENGTH) },
                    busy = busy,
                    pressed = pressed,
                    onSet = { name -> if (!busy) run("team") { presenter.setTeam(tournamentId, name) } },
                    onLeave = { if (!busy) run("leave") { presenter.leaveTeam(tournamentId) } },
                )
            },
        )
    } else {
        null
    }
    TournamentFormDialog(
        trackingName = "ManageRegistration",
        title = stringResource(Res.string.preg_manage_title),
        subtitle = tournament.name,
        onBack = onDismiss,
        isLoading = busy,
        state = rememberTournamentFormState(),
        sections = listOfNotNull(
            registrationRequiredSection(settings, fields, extras, { extras = it }, enabled = !busy, lockedIds = locked),
            registrationFeeSection(settings, fields, extras, { extras = it }, enabled = !busy, lockedIds = locked),
            registrationFoodSection(food, { food = it }, consent, { consent = it }, toProfile = signedIn),
            teamSection,
        ),
        hasChanges = foodChanged || extrasChanged,
        saveLabel = stringResource(Res.string.preg_save),
        onSave = { save() },
        saveEnabled = (foodChanged || extrasChanged) && valid,
        saveTag = "registration-save",
        // Whose registration it is goes over the form: in the top bar a large letter cut the EMA number.
        header = {
            Text(
                "${own.name} · ${if (own.emaPending) stringResource(Res.string.preg_ema_pending) else own.emaId}",
                style = MaterialTheme.typography.titleSmall.emphasized(),
                modifier = Modifier.padding(horizontal = MtsTheme.spacing.xs).testTag("registration-own-name"),
            )
            if (own.sharedEmail) {
                Text(
                    stringResource(Res.string.preg_shared_email_note, own.email),
                    style = MaterialTheme.typography.bodySmall,
                    color = MtsTheme.colors.warning,
                    modifier = Modifier.padding(horizontal = MtsTheme.spacing.xs).testTag("registration-shared-email"),
                )
            }
        },
        // Leaving the tournament is apart, at the end of the form, red and outlined.
        footer = if (!afterDraw) {
            {
                OutlinedButton(
                    enabled = !busy,
                    onClick = { confirmCancel = true },
                    colors = MtsButtons.destructiveOutlinedColors(),
                    border = MtsButtons.destructiveBorder(!busy),
                    modifier = Modifier.testTag("registration-cancel"),
                ) { ButtonText(stringResource(Res.string.preg_cancel)) }
            }
        } else {
            null
        },
    )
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

/**
 * The team of the person. Teams have no captain (Ernesto, 2026-12-23): each person writes the name of its team, and
 * the suggestions show the teams of the tournament that look like it, so that the members write the same one. The same
 * name but for capitals, accents, spaces and signs is the same team; a full team cannot be chosen: to get in, the
 * person talks to the organization, the only one that changes the team of another person.
 */
@Composable
private fun TeamFields(
    own: OwnRegistration,
    team: RegistrationTeam?,
    teams: List<RegistrationTeam>,
    names: Map<String, String>,
    teamName: String,
    onTeamName: (String) -> Unit,
    busy: Boolean,
    pressed: String?,
    onSet: (String) -> Unit,
    onLeave: () -> Unit,
) {
    val key = TeamNames.teamNameKey(teamName)
    val same = teams.firstOrNull { key.isNotEmpty() && TeamNames.teamNameKey(it.name) == key }
    val isFull = { it: RegistrationTeam -> it.id != own.teamId && it.members.size >= REGISTRATION_TEAM_SIZE }
    // While the text is not the own team, the teams that look like it, the closest first.
    val suggestions = if (same != null && same.id == own.teamId) {
        emptyList()
    } else {
        TeamNames.teamNameSuggestions(teamName, teams.map { it.name }).mapNotNull { name -> teams.firstOrNull { it.name == name } }
            .filter { it.id != own.teamId }.take(5)
    }
    Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
        team?.members?.forEach { emaId ->
            Text(names[emaId] ?: emaId, modifier = Modifier.fillMaxWidth().testTag("registration-team-member"))
        }
        OutlinedTextField(
            value = teamName,
            onValueChange = onTeamName,
            label = { Text(stringResource(Res.string.preg_team_name)) },
            singleLine = true,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().testTag("registration-team-name"),
        )
        if (suggestions.isNotEmpty()) {
            Text(
                stringResource(Res.string.preg_team_suggestions),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            suggestions.forEach { suggestion ->
                val full = isFull(suggestion)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    modifier = Modifier.fillMaxWidth()
                        .clickable(enabled = !full && !busy) { onTeamName(suggestion.name) }
                        .padding(vertical = MtsTheme.spacing.xs)
                        .testTag("registration-team-suggestion"),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(20.dp.withTextScale()))
                    Text(
                        suggestion.name,
                        modifier = Modifier.weight(1f),
                        color = if (full) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                    )
                    Text(
                        if (full) {
                            stringResource(Res.string.preg_team_complete)
                        } else {
                            stringResource(Res.string.preg_team_count, suggestion.members.size, REGISTRATION_TEAM_SIZE)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (full) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (same != null && isFull(same)) {
            Text(
                stringResource(Res.string.preg_team_full_warning, same.name, REGISTRATION_TEAM_SIZE),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("registration-team-full"),
            )
        } else if (key.isNotEmpty() && (same == null || same.id != own.teamId)) {
            TextButton(
                enabled = !busy || pressed == "team",
                onClick = { onSet(same?.name ?: teamName) },
                modifier = Modifier.testTag("registration-team-set"),
            ) {
                BusyButtonText(
                    if (same != null) stringResource(Res.string.preg_join_team, same.name) else stringResource(Res.string.preg_create_team),
                    busy = busy && pressed == "team",
                )
            }
        }
        if (team != null) {
            TextButton(
                enabled = !busy || pressed == "leave",
                onClick = onLeave,
                modifier = Modifier.testTag("registration-team-leave"),
            ) { BusyButtonText(stringResource(Res.string.preg_leave_team), busy = busy && pressed == "leave") }
        }
    }
}
