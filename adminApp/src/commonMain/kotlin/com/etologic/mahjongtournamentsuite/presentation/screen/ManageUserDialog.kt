package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.PhotoEditor
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.ProfilePhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ScrollableColumnWithScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.SelectField
import com.etologic.mahjongtournamentsuite.presentation.components.SelectOption
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSectionStatus
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.focusLoop
import com.etologic.mahjongtournamentsuite.presentation.components.label
import com.etologic.mahjongtournamentsuite.presentation.components.rememberTournamentFormState
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.matchesSearch
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account
import mahjongtournamentsuite.adminapp.generated.resources.account_disabled_without_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.account_grants_outside
import mahjongtournamentsuite.adminapp.generated.resources.account_new_reset_info
import mahjongtournamentsuite.adminapp.generated.resources.accounts
import mahjongtournamentsuite.adminapp.generated.resources.add_account
import mahjongtournamentsuite.adminapp.generated.resources.alias
import mahjongtournamentsuite.adminapp.generated.resources.another_account_already_uses_this_email
import mahjongtournamentsuite.adminapp.generated.resources.assign_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.change
import mahjongtournamentsuite.adminapp.generated.resources.clear_all
import mahjongtournamentsuite.adminapp.generated.resources.close
import mahjongtournamentsuite.adminapp.generated.resources.confirm_email
import mahjongtournamentsuite.adminapp.generated.resources.create
import mahjongtournamentsuite.adminapp.generated.resources.delete
import mahjongtournamentsuite.adminapp.generated.resources.delete_account
import mahjongtournamentsuite.adminapp.generated.resources.delete_user_message
import mahjongtournamentsuite.adminapp.generated.resources.disable
import mahjongtournamentsuite.adminapp.generated.resources.disable_account
import mahjongtournamentsuite.adminapp.generated.resources.disable_user_message
import mahjongtournamentsuite.adminapp.generated.resources.edit_account
import mahjongtournamentsuite.adminapp.generated.resources.editor_needs_tournament
import mahjongtournamentsuite.adminapp.generated.resources.ema_id
import mahjongtournamentsuite.adminapp.generated.resources.ema_needed_for_player
import mahjongtournamentsuite.adminapp.generated.resources.ema_owner_other
import mahjongtournamentsuite.adminapp.generated.resources.email
import mahjongtournamentsuite.adminapp.generated.resources.email_hidden
import mahjongtournamentsuite.adminapp.generated.resources.email_hidden_info
import mahjongtournamentsuite.adminapp.generated.resources.global_role
import mahjongtournamentsuite.adminapp.generated.resources.no_player_found
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_are_available
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_assigned
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_match
import mahjongtournamentsuite.adminapp.generated.resources.no_tournaments_selected
import mahjongtournamentsuite.adminapp.generated.resources.optional_display_name
import mahjongtournamentsuite.adminapp.generated.resources.player
import mahjongtournamentsuite.adminapp.generated.resources.plus_more
import mahjongtournamentsuite.adminapp.generated.resources.role
import mahjongtournamentsuite.adminapp.generated.resources.save
import mahjongtournamentsuite.adminapp.generated.resources.search
import mahjongtournamentsuite.adminapp.generated.resources.select_results
import mahjongtournamentsuite.adminapp.generated.resources.selected_count
import mahjongtournamentsuite.adminapp.generated.resources.selected_only
import mahjongtournamentsuite.adminapp.generated.resources.the_email_addresses_do_not_match
import mahjongtournamentsuite.adminapp.generated.resources.tournament
import mahjongtournamentsuite.adminapp.generated.resources.tournament_assignments
import mahjongtournamentsuite.adminapp.generated.resources.tournament_assignments_other_organizations
import mahjongtournamentsuite.adminapp.generated.resources.tournaments_selected
import mahjongtournamentsuite.adminapp.generated.resources.used_by
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.MtsFilterChip as FilterChip

/** What the account dialog saves. */
internal data class AccountEdit(
    val email: String,
    val alias: String,
    val role: GlobalUserRole,
    val assignments: List<TournamentAssignment>,
    val emaId: String?,
    val adminOrganizations: Set<String>,
)

/**
 * The roles that the viewer may give in the account dialog. A super admin gives every role. A club admin gives
 * player, editor and club admin, but never demotes an account below what it has in organizations that are not its own.
 * An editor creates only player accounts.
 */
internal fun roleOptions(access: AdminStatus, original: ManagedUser?): List<GlobalUserRole> {
    if (access.isSuperAdmin) return listOf(GlobalUserRole.EDITOR, GlobalUserRole.CLUB_ADMIN, GlobalUserRole.SUPER_ADMIN, GlobalUserRole.PLAYER)
    if (!access.canManageStaff) return listOf(GlobalUserRole.PLAYER)
    val organizationsOutside = original?.adminOrganizations.orEmpty() - access.adminOrganizations
    return buildList {
        if (organizationsOutside.isEmpty()) add(GlobalUserRole.EDITOR)
        add(GlobalUserRole.CLUB_ADMIN)
        if (original?.hasGrantsOutside != true) add(GlobalUserRole.PLAYER)
    }
}

/** The keys of the sections of the account form. */
internal const val ACCOUNT_SECTION_ACCOUNT = "account"
internal const val ACCOUNT_SECTION_PLAYER = "player"
internal const val ACCOUNT_SECTION_ROLE = "role"

/**
 * The form of an account, as a screen with sections like the organization (Ernesto, 2026-12-02): the photo at the top,
 * then the account, its EMA player and its role. Save floats in the corner while something changed, and leaving with
 * changes asks first. The actions on the account (password reset, permissions, disable, delete) are in its details.
 */
@Composable
internal fun ManageUserDialog(
    organizations: List<Organization>,
    original: ManagedUser?,
    tournaments: List<Tournament>,
    accounts: List<ManagedUser>,
    emaPlayers: List<Player>,
    isSelf: Boolean,
    access: AdminStatus,
    saving: Boolean,
    onDismiss: () -> Unit,
    onUploadPhoto: suspend (ManagedUser, String, ByteArray) -> AppResult<ManagedUser>,
    onRemovePhoto: suspend (ManagedUser) -> AppResult<ManagedUser>,
    onSave: (AccountEdit) -> Unit,
) {
    val canEditPhoto = access.canEditUserPhotos && original != null
    val emailHidden = original?.emailHidden == true
    // A new email plus a password reset takes over the account, so only a super admin changes it.
    val canChangeEmail = original == null || access.canChangeEmails
    // The EMA ID links the account to a player. It is set when the account is created; later only a super admin changes it.
    val canChangeEmaId = original == null || access.canChangeEmaIds
    val options = remember(access, original) { roleOptions(access, original) }
    // The tournaments where the viewer assigns editors: the ones of its organizations, or every one for a super admin.
    val assignableTournaments = tournaments.filter { access.can(Permission.TOURNAMENT_MEMBERS, it.permissions) }
    var email by remember(original) { mutableStateOf(original?.email.orEmpty()) }
    var alias by remember(original) { mutableStateOf(original?.alias.orEmpty()) }
    var confirmEmail by remember(original) { mutableStateOf(original?.email.orEmpty()) }
    var emaId by remember(original) { mutableStateOf(original?.emaId.orEmpty()) }
    var role by remember(original) { mutableStateOf(original?.role ?: options.first()) }
    var adminOrganizations by remember(original) { mutableStateOf(original?.adminOrganizations.orEmpty()) }
    val assignments = remember(original) {
        mutableStateMapOf<String, Boolean>().apply {
            tournaments.forEach { tournament ->
                put(tournament.id, original?.tournamentAssignments?.any { it.tournamentId == tournament.id } == true)
            }
        }
    }
    // A club admin manages the tournaments of its organizations without an assignment. It is an editor elsewhere only.
    val editorTournaments = when (role) {
        GlobalUserRole.EDITOR -> assignableTournaments
        GlobalUserRole.CLUB_ADMIN -> assignableTournaments.filter { tournament -> tournament.organizerIds.none { it in adminOrganizations } }
        else -> emptyList()
    }
    // The photo saves at once, apart from the other fields. This state shows the saved photo.
    var photoUser by remember(original) { mutableStateOf(original) }
    var showTournamentSelector by remember { mutableStateOf(false) }
    var restoreTournamentSelectorFocus by remember { mutableStateOf(false) }
    var triedSave by remember(original) { mutableStateOf(false) }
    val formState = rememberTournamentFormState()
    val scope = rememberCoroutineScope()
    val emailFocus = remember { FocusRequester() }
    val tournamentSelectorFocus = remember { FocusRequester() }
    val normalizedEmail = email.trim()
    val emailsMatch = original != null || normalizedEmail.equals(confirmEmail.trim(), ignoreCase = true)
    // One account per email and one account per EMA ID. The server checks again when it saves.
    val emailOwner = accounts.firstOrNull { it.uid != original?.uid && it.email.equals(normalizedEmail, ignoreCase = true) && normalizedEmail.isNotEmpty() }
    val emaOwner = emaId.trim().takeIf { it.isNotEmpty() }
        ?.let { id -> accounts.firstOrNull { it.uid != original?.uid && it.emaId == id } }
    val isPlayerRole = role == GlobalUserRole.PLAYER
    val selectedEditorTournaments = editorTournaments.filter { assignments[it.id] == true }
    // An editor needs a tournament. Tournaments that the viewer does not see count too, and they stay as they are.
    val editorWithoutTournament = role == GlobalUserRole.EDITOR && selectedEditorTournaments.isEmpty() && original?.hasGrantsOutside != true
    val clubAdminWithoutOrganization = role == GlobalUserRole.CLUB_ADMIN && adminOrganizations.isEmpty()
    val accountValid = (emailHidden || normalizedEmail.contains("@")) && emailsMatch && emailOwner == null
    val playerValid = emaOwner == null && (!isPlayerRole || emaId.isNotBlank())
    val roleValid = !editorWithoutTournament && !clubAdminWithoutOrganization
    var emaQuery by remember(original) { mutableStateOf("") }
    // The email of the account that already has each EMA ID: those players can't be picked again.
    val emaOwners = remember(accounts, original) {
        accounts.filter { it.uid != original?.uid && it.emaId != null }.associate { it.emaId!! to it.email }
    }
    LaunchedEffect(showTournamentSelector, restoreTournamentSelectorFocus) {
        if (!showTournamentSelector && restoreTournamentSelectorFocus) {
            tournamentSelectorFocus.requestFocus()
            restoreTournamentSelectorFocus = false
        }
    }

    // What the form shows, to tell whether something changed since it opened.
    fun formSnapshot(): List<Any?> = listOf(email, alias, confirmEmail, emaId, role, adminOrganizations, assignments.filterValues { it }.keys.toSet())
    val openedWith = remember(original) { formSnapshot() }
    // A new account is a change as soon as the form opens with anything typed; a blank one has nothing to save yet.
    val hasChanges = formSnapshot() != openedWith

    fun save() {
        triedSave = true
        when {
            !accountValid -> scope.launch { formState.scrollTo(ACCOUNT_SECTION_ACCOUNT) }
            !playerValid -> scope.launch { formState.scrollTo(ACCOUNT_SECTION_PLAYER) }
            !roleValid -> scope.launch { formState.scrollTo(ACCOUNT_SECTION_ROLE) }
            else -> onSave(
                AccountEdit(
                    // A hidden email goes as empty: the account keeps it.
                    email = if (emailHidden) "" else normalizedEmail,
                    alias = alias.trim(),
                    role = role,
                    assignments = selectedEditorTournaments.map { TournamentAssignment(it.id, it.name, it.organizerIds) },
                    emaId = emaId.trim().ifBlank { null },
                    adminOrganizations = if (role == GlobalUserRole.CLUB_ADMIN) adminOrganizations else emptySet(),
                ),
            )
        }
    }

    fun statusOf(valid: Boolean): TournamentFormSectionStatus = when {
        valid -> TournamentFormSectionStatus.DONE
        triedSave -> TournamentFormSectionStatus.ERROR
        else -> TournamentFormSectionStatus.MISSING
    }

    TournamentFormDialog(
        trackingName = "AddAccount",
        title = stringResource(if (original == null) Res.string.add_account else Res.string.edit_account),
        subtitle = original?.let { it.alias.ifBlank { if (emailHidden) null else it.email } },
        onBack = onDismiss,
        isLoading = saving,
        state = formState,
        // The photo at the top, centered, as the logo of an organization (Ernesto, 2026-12-02). Only super admins
        // change the photo of another account; the others see it only.
        header = photoUser?.let { target ->
            {
                Column(Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (canEditPhoto) {
                        PhotoEditor(
                            photoUrl = target.photoUrl,
                            hasOwnPhoto = target.hasOwnPhoto,
                            name = target.alias.ifBlank { target.email },
                            onUpload = { contentType, bytes ->
                                when (val result = onUploadPhoto(target, contentType, bytes)) {
                                    is AppResult.Success -> {
                                        photoUser = result.value
                                        null
                                    }
                                    is AppResult.Failure -> result.error.toUiText()
                                }
                            },
                            onRemove = {
                                when (val result = onRemovePhoto(target)) {
                                    is AppResult.Success -> {
                                        photoUser = result.value
                                        null
                                    }
                                    is AppResult.Failure -> result.error.toUiText()
                                }
                            },
                        )
                    } else {
                        ProfilePhoto(photoUrl = target.photoUrl, name = target.alias.ifBlank { target.email }, size = 120.dp)
                    }
                }
            }
        },
        sections = listOfNotNull(
            TournamentFormSection(
                key = ACCOUNT_SECTION_ACCOUNT,
                title = stringResource(Res.string.account),
                icon = Icons.Default.Person,
                status = statusOf(accountValid),
            ) {
                LaunchedEffect(Unit) { emailFocus.requestFocus() }
                MtsOutlinedTextField(
                    value = if (emailHidden) stringResource(Res.string.email_hidden) else email,
                    onValueChange = { email = it },
                    title = stringResource(Res.string.email),
                    required = original == null,
                    supportingText = if (emailOwner != null) {
                        { Text(stringResource(Res.string.another_account_already_uses_this_email)) }
                    } else {
                        null
                    },
                    // Why the email is hidden, or that a new account gets an email to choose its password, in the info
                    // icon of the title (Ernesto, 14-dic-2026: no explanatory text on screen).
                    info = when {
                        emailHidden -> stringResource(Res.string.email_hidden_info)
                        original == null -> stringResource(Res.string.account_new_reset_info)
                        else -> null
                    },
                    isError = emailOwner != null || (triedSave && !emailHidden && !normalizedEmail.contains("@")),
                    singleLine = true,
                    enabled = !saving && canChangeEmail && !emailHidden,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    fieldModifier = Modifier.focusRequester(emailFocus),
                )
                if (original == null) {
                    MtsOutlinedTextField(
                        value = confirmEmail,
                        onValueChange = { confirmEmail = it },
                        title = stringResource(Res.string.confirm_email),
                        required = true,
                        supportingText = {
                            if (confirmEmail.isNotEmpty() && !emailsMatch) Text(stringResource(Res.string.the_email_addresses_do_not_match))
                        },
                        isError = (confirmEmail.isNotEmpty() || triedSave) && !emailsMatch,
                        singleLine = true,
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                MtsOutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it },
                    title = stringResource(Res.string.alias),
                    info = stringResource(Res.string.optional_display_name),
                    singleLine = true,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            // Without an EMA ID and without the right to set it, there is nothing to show.
            if (!canChangeEmaId && emaId.isBlank()) {
                null
            } else {
                TournamentFormSection(
                    key = ACCOUNT_SECTION_PLAYER,
                    title = stringResource(Res.string.player),
                    icon = Icons.Default.Badge,
                    status = if (emaId.isBlank() && !isPlayerRole) null else statusOf(playerValid),
                ) {
                    // A new account gets its EMA ID here. Later only a super admin changes it, so the others see it only.
                    val emaHint = when {
                        emaOwner != null -> stringResource(Res.string.ema_owner_other, emaOwner.email)
                        isPlayerRole && emaId.isBlank() -> stringResource(Res.string.ema_needed_for_player)
                        else -> null
                    }
                    if (emaId.isBlank()) {
                        // The same search as the registration: typing a name or a number suggests EMA players.
                        EmaPlayerSearchField(
                            query = emaQuery,
                            onQueryChange = { emaQuery = it },
                            players = emaPlayers,
                            onPick = {
                                emaId = it.emaId
                                emaQuery = ""
                            },
                            noMatchesText = stringResource(Res.string.no_player_found),
                            label = stringResource(Res.string.ema_id),
                            placeholder = stringResource(Res.string.search),
                            supportingText = emaHint,
                            enabled = !saving,
                            fieldTag = "user-ema-search",
                            unavailableReason = { player -> emaOwners[player.emaId]?.let { stringResource(Res.string.used_by, it) } },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FieldTitle(stringResource(Res.string.ema_id))
                            PickedEmaPlayerRow(emaId.trim(), emaPlayers.firstOrNull { it.emaId == emaId.trim() }) {
                                if (canChangeEmaId) {
                                    FocusedTextButton(
                                        onClick = { emaId = "" },
                                        enabled = !saving,
                                        buttonModifier = Modifier.testTag("user-ema-change"),
                                    ) { ButtonText(stringResource(Res.string.change)) }
                                }
                            }
                            if (emaHint != null) {
                                Text(
                                    emaHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (emaOwner != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            TournamentFormSection(
                key = ACCOUNT_SECTION_ROLE,
                title = stringResource(Res.string.role),
                icon = Icons.Default.AdminPanelSettings,
                status = statusOf(roleValid),
            ) {
                GlobalRoleDropdown(
                    role = role,
                    // The own role never changes here. A club admin changes the staff of its organizations only.
                    options = if (role in options) options else listOf(role) + options,
                    enabled = options.size > 1 && !isSelf && !saving && (original == null || original.canManage || access.isSuperAdmin),
                    onSelect = { role = it },
                    // Why the role is as it is, in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
                    info = listOfNotNull(
                        stringResource(Res.string.account_disabled_without_tournaments).takeIf { original?.disabledWithoutRole == true },
                        stringResource(Res.string.account_grants_outside).takeIf { original?.hasGrantsOutside == true && !isSelf },
                    ).joinToString("\n\n").ifEmpty { null },
                )
                if (role == GlobalUserRole.CLUB_ADMIN) {
                    AdminOrganizationsField(
                        organizations = organizations,
                        selected = adminOrganizations,
                        editable = if (access.isSuperAdmin) null else access.adminOrganizations,
                        enabled = !saving && !isSelf,
                        onChange = { adminOrganizations = it },
                    )
                }
                if (role == GlobalUserRole.EDITOR || (role == GlobalUserRole.CLUB_ADMIN && editorTournaments.isNotEmpty())) {
                    Text(
                        stringResource(
                            if (role == GlobalUserRole.CLUB_ADMIN) Res.string.tournament_assignments_other_organizations else Res.string.tournament_assignments,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (editorTournaments.isEmpty()) {
                        Text(stringResource(Res.string.no_tournaments_are_available), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        val assignmentSummary = when (selectedEditorTournaments.size) {
                            0 -> stringResource(Res.string.no_tournaments_assigned)
                            1 -> selectedEditorTournaments.single().name
                            else -> pluralStringResource(Res.plurals.tournaments_selected, selectedEditorTournaments.size, selectedEditorTournaments.size)
                        }
                        FocusedOutlinedButton(
                            onClick = {
                                restoreTournamentSelectorFocus = true
                                showTournamentSelector = true
                            },
                            enabled = !saving && !isSelf,
                            modifier = Modifier.fillMaxWidth(),
                            buttonModifier = Modifier.fillMaxWidth(),
                            focusRequester = tournamentSelectorFocus,
                        ) {
                            ButtonText(
                                text = assignmentSummary,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Start,
                                // Two lines, so "No tournaments assigned" is never cut beside CHANGE.
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            ButtonText(stringResource(Res.string.change))
                        }
                        if (selectedEditorTournaments.size > 1) {
                            Text(
                                text = selectedEditorTournaments.take(2).joinToString { it.name } +
                                    if (selectedEditorTournaments.size > 2) " · " + stringResource(Res.string.plus_more, selectedEditorTournaments.size - 2) else "",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (editorWithoutTournament) {
                        Text(
                            stringResource(Res.string.editor_needs_tournament),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        ),
        hasChanges = hasChanges,
        saveLabel = stringResource(if (original == null) Res.string.create else Res.string.save),
        onSave = { save() },
    )

    if (showTournamentSelector) {
        TournamentAssignmentsDialog(
            tournaments = editorTournaments,
            assignments = assignments,
            enabled = !saving,
            onAssignmentChange = { tournamentId, assigned -> assignments[tournamentId] = assigned },
            onDismiss = { showTournamentSelector = false },
        )
    }
}

@Composable
private fun GlobalRoleDropdown(
    role: GlobalUserRole,
    options: List<GlobalUserRole>,
    enabled: Boolean,
    onSelect: (GlobalUserRole) -> Unit,
    info: String? = null,
) {
    SelectField(
        label = stringResource(Res.string.global_role),
        options = options.map { SelectOption(it, it.label()) },
        selected = role,
        onSelect = onSelect,
        enabled = enabled,
        info = info,
    )
}

@Composable
private fun TournamentAssignmentsDialog(
    tournaments: List<Tournament>,
    assignments: Map<String, Boolean>,
    enabled: Boolean,
    onAssignmentChange: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var searchText by remember { mutableStateOf("") }
    var showSelectedOnly by remember { mutableStateOf(false) }
    val listState = rememberScrollState()
    val searchFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    val filteredTournaments = tournaments.filter { tournament ->
        (!showSelectedOnly || assignments[tournament.id] == true) &&
            tournament.name.matchesSearch(searchText)
    }
    val selectedCount = tournaments.count { assignments[it.id] == true }

    LaunchedEffect(Unit) { searchFocus.requestFocus() }
    LaunchedEffect(searchText, showSelectedOnly) {
        if (filteredTournaments.isNotEmpty()) listState.scrollTo(0)
    }

    TrackedDialog("AssignTournaments") {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.assign_tournaments)) },
            text = {
                // The buttons go at the end of the list, inside its scroll (Ernesto, 29-nov-2026).
                val buttons: @Composable () -> Unit = {
                    MtsDialogScrollButtons {
                        FocusedButton(
                            onClick = onDismiss,
                            enabled = enabled,
                            focusRequester = closeFocus,
                            buttonModifier = Modifier.focusProperties { next = searchFocus },
                        ) { ButtonText(stringResource(Res.string.close)) }
                        FocusedTextButton(
                            onClick = {
                                filteredTournaments.forEach { onAssignmentChange(it.id, true) }
                            },
                            enabled = enabled && filteredTournaments.isNotEmpty(),
                        ) { ButtonText(stringResource(Res.string.select_results)) }
                        FocusedTextButton(
                            onClick = {
                                tournaments.forEach { onAssignmentChange(it.id, false) }
                            },
                            enabled = enabled && selectedCount > 0,
                        ) { ButtonText(stringResource(Res.string.clear_all)) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AdminSearchField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        modifier = Modifier
                            .fillMaxWidth(),
                        fieldModifier = Modifier.focusRequester(searchFocus).focusProperties { previous = closeFocus },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = showSelectedOnly,
                            onClick = { showSelectedOnly = !showSelectedOnly },
                            label = { Text(stringResource(Res.string.selected_only)) },
                        )
                        Text(
                            text = stringResource(Res.string.selected_count, selectedCount),
                            modifier = Modifier.weight(1f).padding(top = 8.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.End,
                        )
                    }
                    if (filteredTournaments.isEmpty()) {
                        Text(
                            text = if (showSelectedOnly && selectedCount == 0) {
                                stringResource(Res.string.no_tournaments_selected)
                            } else {
                                stringResource(Res.string.no_tournaments_match)
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.height(240.dp).padding(top = 16.dp),
                        )
                        buttons()
                    } else {
                        // Not a lazy list: the buttons at its end are always composed, so the focus loop finds them.
                        ScrollableColumnWithScrollbar(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                            inDialog = true,
                        ) {
                            filteredTournaments.forEach { tournament ->
                                key(tournament.id) {
                                    TournamentSelectionRow(
                                        tournament = tournament,
                                        selected = assignments[tournament.id] == true,
                                        enabled = enabled,
                                        onToggle = {
                                            onAssignmentChange(tournament.id, assignments[tournament.id] != true)
                                        },
                                    )
                                }
                            }
                            buttons()
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

@Composable
private fun TournamentSelectionRow(
    tournament: Tournament,
    selected: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    FocusHighlightContainer(
        modifier = Modifier.fillMaxWidth(),
        interactionSource = interactionSource,
        lightsUpContent = true,
    ) {
        MtsCheckboxRow(
            checked = selected,
            onCheckedChange = { onToggle() },
            modifier = Modifier.fillMaxWidth().activateOnEnter(enabled, onToggle),
            enabled = enabled,
            gap = 8.dp,
            interactionSource = interactionSource,
            indication = null,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            controlPadding = 0.dp,
        ) {
            Text(
                text = tournament.name,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun DeleteUserDialog(
    user: ManagedUser,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val deleteFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    TrackedDialog("DeleteAccount") {
        AlertDialog(
            onDismissRequest = { if (!saving) onDismiss() },
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.delete_account)) },
            text = { MtsDialogText(stringResource(Res.string.delete_user_message, user.email)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        onClick = onConfirm,
                        enabled = !saving,
                        focusRequester = deleteFocus,
                        buttonModifier = Modifier.focusLoop(cancelFocus, cancelFocus),
                        colors = MtsButtons.destructiveColors(),
                    ) { ButtonText(stringResource(Res.string.delete)) }

                    FocusedTextButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        focusRequester = cancelFocus,
                        buttonModifier = Modifier.focusLoop(deleteFocus, deleteFocus),
                    ) { ButtonText(stringResource(Res.string.cancel)) }
                }
            },
        )
    }
}

@Composable
internal fun DisableUserDialog(
    user: ManagedUser,
    saving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val disableFocus = remember { FocusRequester() }
    val cancelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { cancelFocus.requestFocus() }
    TrackedDialog("DisableAccount") {
        AlertDialog(
            onDismissRequest = { if (!saving) onDismiss() },
            modifier = Modifier.appFocusGroup(),
            title = { MtsDialogTitle(stringResource(Res.string.disable_account)) },
            text = { MtsDialogText(stringResource(Res.string.disable_user_message, user.email)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(
                        onClick = onConfirm,
                        enabled = !saving,
                        focusRequester = disableFocus,
                        buttonModifier = Modifier.focusLoop(cancelFocus, cancelFocus),
                    ) { ButtonText(stringResource(Res.string.disable)) }

                    FocusedTextButton(
                        onClick = onDismiss,
                        enabled = !saving,
                        focusRequester = cancelFocus,
                        buttonModifier = Modifier.focusLoop(disableFocus, disableFocus),
                    ) { ButtonText(stringResource(Res.string.cancel)) }
                }
            },
        )
    }
}
