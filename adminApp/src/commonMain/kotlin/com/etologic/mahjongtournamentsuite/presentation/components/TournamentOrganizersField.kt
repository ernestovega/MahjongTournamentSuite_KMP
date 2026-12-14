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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.presentation.components.TextWithInfo
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.OrganizationsContent
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.go_to_organizations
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
     * Not null to show GO TO ORGANIZATIONS, which opens the Organizations screen over the form, so the form keeps what
     * is typed. When it closes, the organizations are loaded again and go here, with the changes made there. A form
     * without a main organizer takes the one organization created there (Ernesto, 30-nov: no NEW ORGANIZATION here).
     */
    onOrganizationsReloaded: ((List<Organization>) -> Unit)? = null,
) {
    var showingOrganizations by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (showingOrganizations && onOrganizationsReloaded != null) {
        OrganizationsOverFormDialog(
            onClose = { presenter ->
                showingOrganizations = false
                scope.launch {
                    val reloaded = (presenter.loadOrganizations() as? AppResult.Success)?.value ?: return@launch
                    onOrganizationsReloaded(reloaded)
                    val created = reloaded.filter { organization -> organizations.none { it.id == organization.id } }
                    if (selected.isEmpty() && created.size == 1) onChange(listOf(created.single().id))
                }
            },
        )
    }
    var addingCoOrganizer by remember { mutableStateOf(false) }
    // A deactivated organization is never offered; a tournament that already has it keeps it (Ernesto, 14-dic-2026).
    val offered = organizations.filter { !it.disabled || it.id in selected }
    val addable = offered.filter { it.id !in selected }
    val canAddCoOrganizer = editable && selected.isNotEmpty() && addable.isNotEmpty()
    // The co-organizers are rare: a button shows the field to add one, instead of a field always there (Ernesto, 30-nov).
    val organizationsButton: @Composable () -> Unit = {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            if (canAddCoOrganizer && !addingCoOrganizer) {
                FocusedTextButton(onClick = { addingCoOrganizer = true }, enabled = enabled, modifier = Modifier.testTag("addCoOrganizer")) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    ButtonText(stringResource(Res.string.tournament_add_co_organizer))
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
    // Where the branding comes from, or who changes the organizers, in an info icon (Ernesto, 14-dic-2026).
    val info = stringResource(if (editable) Res.string.tournament_organizers_branding else Res.string.tournament_organizers_locked)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (organizations.isEmpty()) {
            Text(
                stringResource(Res.string.tournament_organizers_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
            organizationsButton()
            return@Column
        }
        if (editable) {
            // The logo is as tall as the title and the field of the main organizer together (Ernesto, 30-nov).
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                OrganizationLogo(byId[main], size = MainOrganizerLogoSize)
                SelectField(
                    label = stringResource(Res.string.tournament_main_organizer),
                    options = offered.filter { mainChoices == null || it.id in mainChoices || it.id == main }.map(::option),
                    selected = main,
                    onSelect = { id -> onChange(listOf(id) + coOrganizers.filter { it != id }) },
                    enabled = enabled,
                    required = true,
                    isError = error != null,
                    supportingText = error,
                    info = info,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            TextWithInfo(stringResource(Res.string.tournament_main_organizer), info, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Start)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OrganizationLogo(byId[main], size = 56.dp)
                Text(byId[main]?.name ?: main.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
        }
        if (coOrganizers.isNotEmpty()) {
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
        if (canAddCoOrganizer && addingCoOrganizer) {
            SelectField(
                label = stringResource(Res.string.tournament_add_co_organizer),
                options = addable.map(::option),
                selected = null,
                onSelect = { id ->
                    addingCoOrganizer = false
                    onChange(selected + id)
                },
                enabled = enabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        organizationsButton()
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

/** The title above the field of the main organizer (32 dp) and the field (56 dp). */
private val MainOrganizerLogoSize = 88.dp
