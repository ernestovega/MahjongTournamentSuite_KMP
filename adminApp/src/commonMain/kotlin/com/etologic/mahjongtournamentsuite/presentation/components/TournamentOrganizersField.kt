package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.OrganizationEditorDialog
import com.etologic.mahjongtournamentsuite.presentation.screen.OrganizationsContent
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.go_to_organizations
import mahjongtournamentsuite.adminapp.generated.resources.organization_new
import mahjongtournamentsuite.adminapp.generated.resources.remove_organization_n
import mahjongtournamentsuite.adminapp.generated.resources.tournament_add_co_organizer
import mahjongtournamentsuite.adminapp.generated.resources.tournament_co_organizers
import mahjongtournamentsuite.adminapp.generated.resources.tournament_main_organizer
import mahjongtournamentsuite.adminapp.generated.resources.tournament_organizers_branding
import mahjongtournamentsuite.adminapp.generated.resources.tournament_organizers_locked
import mahjongtournamentsuite.adminapp.generated.resources.tournament_organizers_none
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.MtsInputChip as InputChip

/**
 * The organizers of a tournament: the main one first, then the co-organizers. The tournament shows the logo and the
 * color of the main organizer. With [editable] false the list only shows, with the reason.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TournamentOrganizersField(
    organizations: List<Organization>,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    enabled: Boolean,
    editable: Boolean = true,
    /** The organizations that the main organizer can be, for a club admin its own ones. Null: every organization. */
    mainChoices: Set<String>? = null,
    error: String? = null,
    /**
     * Not null when the viewer may create organizations: a NEW ORGANIZATION button opens the editor of Organizations
     * here, so the form keeps what is typed. The new one becomes the main organizer, or a co-organizer when there is
     * one already, and goes to [onOrganizationCreated] to join the list (Ernesto, 30-nov).
     */
    onOrganizationCreated: ((Organization) -> Unit)? = null,
    /**
     * Not null to show GO TO ORGANIZATIONS, which opens the Organizations screen over the form, so the form keeps what
     * is typed. When it closes, the organizations are loaded again and go here, with the changes made there (Ernesto, 30-nov).
     */
    onOrganizationsReloaded: ((List<Organization>) -> Unit)? = null,
) {
    var creatingOrganization by remember { mutableStateOf(false) }
    var showingOrganizations by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (showingOrganizations && onOrganizationsReloaded != null) {
        OrganizationsOverFormDialog(
            onClose = { presenter ->
                showingOrganizations = false
                scope.launch {
                    (presenter.loadOrganizations() as? AppResult.Success)?.let { onOrganizationsReloaded(it.value) }
                }
            },
        )
    }
    if (creatingOrganization && onOrganizationCreated != null) {
        NewOrganizationDialog(
            onDismiss = { creatingOrganization = false },
            onCreated = { organization ->
                creatingOrganization = false
                onOrganizationCreated(organization)
                onChange(if (selected.isEmpty()) listOf(organization.id) else selected + organization.id)
            },
        )
    }
    val newOrganizationButton: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            if (editable && onOrganizationCreated != null) {
                FocusedTextButton(onClick = { creatingOrganization = true }, enabled = enabled, modifier = Modifier.testTag("newOrganizationFromTournament")) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    ButtonText(stringResource(Res.string.organization_new))
                }
            }
            if (onOrganizationsReloaded != null) {
                FocusedTextButton(onClick = { showingOrganizations = true }, enabled = enabled, modifier = Modifier.testTag("goToOrganizationsFromTournament")) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    ButtonText(stringResource(Res.string.go_to_organizations))
                }
            }
        }
    }
    val byId = remember(organizations) { organizations.associateBy { it.id } }
    val main = selected.firstOrNull()
    val coOrganizers = selected.drop(1)
    fun option(organization: Organization) = SelectOption(
        key = organization.id,
        label = organization.name,
        searchText = organization.country,
        leadingIcon = { OrganizationLogo(organization, size = 24.dp) },
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (organizations.isEmpty()) {
            Text(
                stringResource(Res.string.tournament_organizers_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            newOrganizationButton()
            return@Column
        }
        if (editable) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OrganizationLogo(byId[main], size = 56.dp)
                SelectField(
                    label = stringResource(Res.string.tournament_main_organizer),
                    options = organizations.filter { mainChoices == null || it.id in mainChoices || it.id == main }.map(::option),
                    selected = main,
                    onSelect = { id -> onChange(listOf(id) + coOrganizers.filter { it != id }) },
                    enabled = enabled,
                    required = true,
                    isError = error != null,
                    supportingText = error,
                    modifier = Modifier.weight(1f),
                )
            }
            newOrganizationButton()
        } else {
            Text(stringResource(Res.string.tournament_main_organizer), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OrganizationLogo(byId[main], size = 56.dp)
                Text(byId[main]?.name ?: main.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
            newOrganizationButton()
        }
        if (editable || coOrganizers.isNotEmpty()) {
            Text(stringResource(Res.string.tournament_co_organizers), style = MaterialTheme.typography.titleSmall)
        }
        if (coOrganizers.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                coOrganizers.forEach { id ->
                    val name = byId[id]?.name ?: id
                    InputChip(
                        selected = false,
                        onClick = { if (editable && enabled) onChange(selected - id) },
                        enabled = enabled,
                        label = { Text(name) },
                        leadingIcon = { OrganizationLogo(byId[id], size = 20.dp) },
                        trailingIcon = if (editable) {
                            { Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.remove_organization_n, name)) }
                        } else {
                            null
                        },
                    )
                }
            }
        }
        val addable = organizations.filter { it.id !in selected }
        if (editable && main != null && addable.isNotEmpty()) {
            SelectField(
                label = stringResource(Res.string.tournament_add_co_organizer),
                options = addable.map(::option),
                selected = null,
                onSelect = { id -> onChange(selected + id) },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(
            stringResource(if (editable) Res.string.tournament_organizers_branding else Res.string.tournament_organizers_locked),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The Organizations screen over the tournament form, a full-size dialog like the form, so the form keeps its state. */
@Composable
private fun OrganizationsOverFormDialog(onClose: (OrganizationsPresenter) -> Unit) {
    val presenter = koinInject<OrganizationsPresenter>()
    val close = { onClose(presenter) }
    TrackedDialog("Organizations") {
        DialogBackHandler(onDismiss = close)
        Dialog(
            onDismissRequest = close,
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                OrganizationsContent(onBack = close)
            }
        }
    }
}

/** The editor of Organizations, to create one without leaving the tournament form. */
@Composable
private fun NewOrganizationDialog(onDismiss: () -> Unit, onCreated: (Organization) -> Unit) {
    val presenter = koinInject<OrganizationsPresenter>()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    OrganizationEditorDialog(
        organization = null,
        saving = saving,
        onDismiss = { if (!saving) onDismiss() },
        onSave = { draft ->
            scope.launch {
                saving = true
                when (val result = presenter.createOrganization(draft)) {
                    is AppResult.Success -> onCreated(result.value)
                    is AppResult.Failure -> error = result.error.toUiText()
                }
                saving = false
            }
        },
        onDelete = null,
        onError = { error = it },
        resolvePlaceLink = presenter::resolvePlaceLink,
    )
    error?.let { AppErrorDialog(message = it, onDismiss = { error = null }) }
}
