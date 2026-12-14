package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_ORGANIZATION_COLOR
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationPlace
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.ResolvedVenueLink
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import com.etologic.mahjongtournamentsuite.domain.repository.isCacheFirst
import com.etologic.mahjongtournamentsuite.domain.repository.noteCachedRead
import com.etologic.mahjongtournamentsuite.domain.repository.showCachedThenCheck
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.UsersRoute
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.EmaCountryDropdown
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentColorField
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentColorPickerDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSectionStatus
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentLogoCropDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentPlaceFields
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.rememberTournamentFormState
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.platform.rememberImagePicker
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.cancel
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.create
import mahjongtournamentsuite.adminapp.generated.resources.delete
import mahjongtournamentsuite.adminapp.generated.resources.error_star_prefix
import mahjongtournamentsuite.adminapp.generated.resources.field_error_color
import mahjongtournamentsuite.adminapp.generated.resources.filter_by_code
import mahjongtournamentsuite.adminapp.generated.resources.form_section_data
import mahjongtournamentsuite.adminapp.generated.resources.form_section_organizers
import mahjongtournamentsuite.adminapp.generated.resources.id
import mahjongtournamentsuite.adminapp.generated.resources.logo_change
import mahjongtournamentsuite.adminapp.generated.resources.logo_choose
import mahjongtournamentsuite.adminapp.generated.resources.logo_must_be_2mb
import mahjongtournamentsuite.adminapp.generated.resources.logo_must_be_jpeg_png
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.organization_activate
import mahjongtournamentsuite.adminapp.generated.resources.organization_color_info
import mahjongtournamentsuite.adminapp.generated.resources.organization_country_needed
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate_info
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate_info_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.organization_delete_text
import mahjongtournamentsuite.adminapp.generated.resources.organization_delete_title
import mahjongtournamentsuite.adminapp.generated.resources.organization_edit
import mahjongtournamentsuite.adminapp.generated.resources.organization_logo_hint
import mahjongtournamentsuite.adminapp.generated.resources.organization_name
import mahjongtournamentsuite.adminapp.generated.resources.organization_name_needed
import mahjongtournamentsuite.adminapp.generated.resources.organization_new
import mahjongtournamentsuite.adminapp.generated.resources.organization_place
import mahjongtournamentsuite.adminapp.generated.resources.organization_place_info
import mahjongtournamentsuite.adminapp.generated.resources.organization_place_link_hint
import mahjongtournamentsuite.adminapp.generated.resources.organization_place_name
import mahjongtournamentsuite.adminapp.generated.resources.organization_place_needed
import mahjongtournamentsuite.adminapp.generated.resources.organization_website
import mahjongtournamentsuite.adminapp.generated.resources.organization_website_invalid
import mahjongtournamentsuite.adminapp.generated.resources.organization_type
import mahjongtournamentsuite.adminapp.generated.resources.organization_type_club
import mahjongtournamentsuite.adminapp.generated.resources.organization_type_federation
import mahjongtournamentsuite.adminapp.generated.resources.organizations_empty
import mahjongtournamentsuite.adminapp.generated.resources.organizations_none_match
import mahjongtournamentsuite.adminapp.generated.resources.organizations_title
import mahjongtournamentsuite.adminapp.generated.resources.remove
import mahjongtournamentsuite.adminapp.generated.resources.save
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

/** The longest name of an organization that the server keeps. */
private const val MAX_ORGANIZATION_NAME_LENGTH = 80
private const val MAX_ORGANIZATION_WEBSITE_LENGTH = 300

/**
 * Whether [text] can be the web site of an organization, as the server checks it: empty, or an http(s) link to a host
 * with a dot ("mahjongmadrid.com" is enough; the server adds https).
 */
internal fun isOrganizationWebsite(text: String): Boolean {
    val value = text.trim()
    if (value.isEmpty()) return true
    val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(value)
    if (hasScheme && !Regex("^https?://", RegexOption.IGNORE_CASE).containsMatchIn(value)) return false
    val host = value.replace(Regex("^https?://", RegexOption.IGNORE_CASE), "").substringBefore('/').substringBefore('?').substringBefore('#')
    return !host.contains('@') && !host.contains(' ') && Regex("^[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$").matches(host)
}

/** The largest logo that the server takes. */
private const val MAX_LOGO_BYTES = 2 * 1024 * 1024

/** What the editor dialog of an organization edits. A null [id] is a new organization. */
internal data class OrganizationEditing(val id: String?, val organization: Organization?)

internal fun OrganizationType.labelRes(): StringResource = when (this) {
    OrganizationType.CLUB -> Res.string.organization_type_club
    OrganizationType.FEDERATION -> Res.string.organization_type_federation
}

/**
 * The clubs and federations that organize the tournaments. Every staff account sees them. A super admin creates,
 * edits and deletes them; a club admin edits its own ones.
 */
@Composable
fun OrganizationsScreen(navController: NavHostController) {
    OrganizationsContent(
        onBack = { navController.popBackStack() },
        // A person opens its details in the accounts screen; a tournament opens as from the tournament list: before its
        // draw a tournament with registrations opens on its registrations.
        onOpenUser = { uid -> navController.navigate(UsersRoute(openUid = uid)) },
        onOpenTournament = { tournament ->
            navController.navigate(if (tournament.drawPending) RegistrationsRoute(tournament.id) else TournamentRoute(tournament.id))
        },
    )
}

/**
 * The content of [OrganizationsScreen]; [onBack] leaves it. The tournament form also opens it over itself, without
 * [onOpenUser] and [onOpenTournament]: the page of an organization then shows its people and tournaments without links.
 */
@Composable
internal fun OrganizationsContent(
    onBack: () -> Unit,
    onOpenUser: ((uid: String) -> Unit)? = null,
    onOpenTournament: ((Tournament) -> Unit)? = null,
) {
    val presenter = koinInject<OrganizationsPresenter>()
    val store = koinInject<AppMemoryStore>()
    val scope = rememberCoroutineScope()
    var access by remember { mutableStateOf<AdminStatus?>(null) }
    // The organizations are not cached by the repositories. The list of the last visit shows at once.
    var organizations by remember { mutableStateOf(store.organizations.value) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var editing by remember { mutableStateOf<OrganizationEditing?>(null) }
    var deleting by remember { mutableStateOf<Organization?>(null) }
    // The organization whose page is open. It survives a visit to an account or a tournament opened from it.
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    // The accounts and the tournaments, read when the first page opens, for the people and the tournaments of the page.
    var users by remember { mutableStateOf<List<ManagedUser>?>(null) }
    var tournaments by remember { mutableStateOf<List<Tournament>?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCountryCodes by remember { mutableStateOf(emptySet<String>()) }
    val searchFocusRequester = remember { FocusRequester() }

    suspend fun readAll() {
        when (val status = presenter.loadAdminStatus()) {
            is AppResult.Success -> access = status.value
            is AppResult.Failure -> error = status.error.toUiText()
        }
        // The first read of a screen opened again keeps the list of the last visit, and the check right after reads it.
        if (isCacheFirst() && store.organizations.value != null) {
            noteCachedRead()
        } else {
            when (val result = presenter.loadOrganizations()) {
                is AppResult.Success -> organizations = result.value
                is AppResult.Failure -> if (error == null) error = result.error.toUiText()
            }
        }
    }

    fun reload(first: Boolean = false): Job = scope.launch {
        loading = true
        if (first) showCachedThenCheck { readAll() } else readAll()
        loading = false
    }
    LaunchedEffect(presenter) { reload(first = true) }
    LaunchedEffect(openId != null) {
        if (openId == null) return@LaunchedEffect
        coroutineScope {
            launch { (presenter.loadUsers() as? AppResult.Success)?.let { users = it.value } }
            launch {
                when (val result = presenter.loadTournaments()) {
                    is AppResult.Success -> tournaments = result.value
                    is AppResult.Failure -> if (error == null) error = result.error.toUiText()
                }
            }
        }
    }
    // Every change of the list is kept for the next visit, also the ones of a save or a delete.
    LaunchedEffect(organizations) { organizations?.let { store.organizations.value = it } }

    fun save(target: OrganizationEditing, draft: OrganizationDraft) {
        scope.launch {
            saving = true
            val result = if (target.id == null) presenter.createOrganization(draft) else presenter.updateOrganization(target.id, draft)
            when (result) {
                is AppResult.Success -> {
                    editing = null
                    when (val list = presenter.loadOrganizations()) {
                        is AppResult.Success -> organizations = list.value
                        is AppResult.Failure -> error = list.error.toUiText()
                    }
                }
                is AppResult.Failure -> error = result.error.toUiText()
            }
            saving = false
        }
    }

    fun setDisabled(organization: Organization, disabled: Boolean) {
        scope.launch {
            saving = true
            when (val result = presenter.setOrganizationDisabled(organization.id, disabled)) {
                is AppResult.Success -> {
                    editing = null
                    when (val list = presenter.loadOrganizations()) {
                        is AppResult.Success -> organizations = list.value
                        is AppResult.Failure -> error = list.error.toUiText()
                    }
                }
                is AppResult.Failure -> error = result.error.toUiText()
            }
            saving = false
        }
    }

    fun delete(organization: Organization) {
        scope.launch {
            saving = true
            when (val result = presenter.deleteOrganization(organization.id)) {
                is AppResult.Success -> {
                    deleting = null
                    editing = null
                    openId = null
                    organizations = organizations?.filterNot { it.id == organization.id }
                }
                is AppResult.Failure -> {
                    deleting = null
                    error = result.error.toUiText()
                }
            }
            saving = false
        }
    }

    AppScaffold(
        // Pulling the list down loads it again from the server (Android, iOS and the web on a touch screen).
        pullToRefresh = rememberPullToRefresh { reload().join() },
        title = stringResource(Res.string.organizations_title),
        isLoading = loading || saving,
        contentLoading = loading && organizations == null,
        onBack = onBack,
        // The main action of the screen is a floating button, like New tournament in the tournament list.
        floatingActionButton = if (access?.canCreateOrganizations == true) {
            {
                ExtendedFloatingActionButton(onClick = { editing = OrganizationEditing(id = null, organization = null) }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    ButtonText(stringResource(Res.string.organization_new), Modifier.padding(start = 12.dp))
                }
            }
        } else {
            null
        },
    ) {
        // The search and the country filter stay on top and hide when the cards scroll down, and show when they scroll up.
        HideOnScrollArea {
            ScreenColumn(
                maxWidth = 1200.dp,
                contentPadding = PaddingValues(start = MtsTheme.spacing.xl, top = MtsTheme.spacing.xl, end = MtsTheme.spacing.xl, bottom = 0.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val scroll = rememberPersistentScrollState("organizations")
                ShowTabsAtTop(scroll)
                error?.let { AppErrorDialog(message = it, onDismiss = { error = null }) }
                val countryNameOf = rememberCountryNames()
                // The gap under the search hides with it (HideOnScrollTabs), so the section adds none.
                SectionCard(container = false, verticalSpacing = 0.dp) {
                    val all = organizations
                    val countryCodes = all.orEmpty().map { it.country.uppercase() }.filter { it.isNotBlank() }.distinct().sorted()
                    val query = searchQuery.trim()
                    val list = all?.filter { organization ->
                        (selectedCountryCodes.isEmpty() || organization.country.uppercase() in selectedCountryCodes) &&
                            (query.isEmpty() || organization.name.contains(query, ignoreCase = true))
                    }
                    if (!all.isNullOrEmpty()) {
                        HideOnScrollTabs(spaceBelow = MtsTheme.spacing.md) {
                            Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                                AdminSearchField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    onClear = { searchFocusRequester.requestFocus() },
                                    modifier = Modifier.fillMaxWidth(),
                                    fieldModifier = Modifier.focusRequester(searchFocusRequester),
                                )
                                if (countryCodes.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScrollWithIndicators(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        countryCodes.forEach { code ->
                                            val isSelected = code in selectedCountryCodes
                                            val count = all.count { it.country.uppercase() == code }
                                            TextButton(
                                                onClick = { selectedCountryCodes = if (isSelected) selectedCountryCodes - code else selectedCountryCodes + code },
                                                shape = CircleShape,
                                                colors = if (isSelected) {
                                                    ButtonDefaults.textButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                    )
                                                } else {
                                                    ButtonDefaults.textButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            ) {
                                                CountryFlag(code = code, contentDescription = stringResource(Res.string.filter_by_code, code), tooltip = false)
                                                Spacer(Modifier.width(4.dp))
                                                ButtonText("$code ($count)")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // The list reaches the edges of the window, so its shadows take the whole width; the margins go
                    // inside, with room under the last organization so the floating button covers none.
                    val listPadding = screenListPadding(bottom = FabClearance)
                    Column(Modifier.weight(1f).fillMaxWidth().screenFullBleed().verticalScrollWithIndicators(scroll, MtsScrollbar.Overlay).padding(listPadding)) {
                        when {
                            // The same empty states as the player app (UX review, 5-dic-2026).
                            all != null && all.isNotEmpty() && list.isNullOrEmpty() -> AppEmptyState(Icons.Default.Search, stringResource(Res.string.no_matches), stringResource(Res.string.organizations_none_match), compact = true)
                            list == null -> Unit // The logo with a progress covers it while it loads.
                            list.isEmpty() -> AppEmptyState(Icons.Default.Business, stringResource(Res.string.organizations_empty), "", compact = true)
                            // A phone shows a list of rows; a wider window a grid of cards (Ernesto, 2026-12-14).
                            LocalCompactLayout.current -> Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                                list.forEach { organization ->
                                    OrganizationRow(
                                        organization = organization,
                                        // Only the type: the flag says the country (Ernesto, 2026-12-14).
                                        details = organizationDetails(organization),
                                        enabled = !saving,
                                        onClick = { openId = organization.id },
                                    )
                                }
                            }
                            else -> OrganizationsGrid(list) { organization ->
                                OrganizationCard(
                                    organization = organization,
                                    details = organizationDetails(organization),
                                    enabled = !saving,
                                    onClick = { openId = organization.id },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    organizations?.firstOrNull { it.id == openId }?.let { organization ->
        val countryNameOf = rememberCountryNames()
        // The people show only to who sees them all: a super admin, or a member of the organization (its club admins and
        // the editors of its tournaments). The accounts of another club are not sent to the others, so its lists would
        // be empty.
        val me = users?.firstOrNull { it.uid == access?.uid }
        val myOrganizations = me?.let { it.adminOrganizations + it.tournamentAssignments.flatMap(TournamentAssignment::organizerIds) }.orEmpty() +
            access?.adminOrganizations.orEmpty()
        val seesPeople = access?.isSuperAdmin == true || organization.id in myOrganizations
        OrganizationDetailPage(
            organization = organization,
            details = organizationDetails(organization, countryNameOf(organization.country, organization.country)),
            staff = users?.takeIf { seesPeople }?.let { organizationStaff(organization.id, it) },
            tournaments = tournaments?.let { organizationTournaments(organization.id, it) },
            enabled = !saving,
            onEdit = if (organization.canEdit) ({ editing = OrganizationEditing(organization.id, organization) }) else null,
            onOpenUser = onOpenUser?.let { open -> { user -> open(user.uid) } },
            onOpenTournament = onOpenTournament,
            onClose = { openId = null },
        )
    }

    editing?.let { current ->
        OrganizationEditorDialog(
            organization = current.organization,
            saving = saving,
            onDismiss = { editing = null },
            onSave = { draft -> save(current, draft) },
            // One with tournaments is never deleted, only deactivated (Ernesto, 14-dic-2026).
            onDelete = current.organization?.takeIf { it.canDelete && !it.hasTournaments }?.let { organization -> { deleting = organization } },
            onSetDisabled = current.organization?.takeIf { it.canDelete }?.let { organization -> { disabled -> setDisabled(organization, disabled) } },
            onError = { error = it },
            isSuperAdmin = access?.isSuperAdmin == true,
            resolvePlaceLink = presenter::resolvePlaceLink,
        )
    }
    deleting?.let { organization ->
        DeleteOrganizationDialog(organization = organization, saving = saving, onDismiss = { deleting = null }, onConfirm = { delete(organization) })
    }
}

/**
 * The type of an organization, its country when given (the cards and rows show the flag instead), and the deactivated
 * mark (Ernesto, 14-dic-2026).
 */
@Composable
private fun organizationDetails(organization: Organization, country: String? = null): String = listOfNotNull(
    stringResource(organization.type.labelRes()),
    country?.takeIf { it.isNotBlank() },
    stringResource(Res.string.organization_deactivated).takeIf { organization.disabled },
).joinToString(" · ")

/**
 * The organizations in a grid of cards on a window wider than a phone: as many columns as fit [OrganizationCardMinWidth]. With big
 * letters one card per line on a phone: two broke "Federación" and "Federation" in the middle (13-dic-2026).
 */
@Composable
private fun OrganizationsGrid(organizations: List<Organization>, card: @Composable (Organization) -> Unit) {
    val minColumns = if (bigLetters()) 1 else 2
    val cardMinWidth = OrganizationCardMinWidth.withTextScale()
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / cardMinWidth).toInt().coerceAtLeast(minColumns)
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            organizations.chunked(columns).forEach { row ->
                // The cards of a row take the height of the tallest one.
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { organization -> Box(Modifier.weight(1f).fillMaxHeight()) { card(organization) } }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun OrganizationCard(organization: Organization, details: String, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    FocusHighlightContainer(modifier = modifier.entrance(), interactionSource = interactionSource, shape = MtsCardDefaults.shape) {
        // The card is the button, so its hover and its ripple follow its round corners.
        MtsCard(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            modifier = Modifier
                .fillMaxSize()
                .activateOnEnter(enabled, onClick),
        ) {
            Box(Modifier.fillMaxSize()) {
                // A corner in the color of the club. The card clips it to its round corner.
                Box(
                    Modifier.align(Alignment.TopStart)
                        .size(OrganizationCardCornerSize)
                        .background(organizationColor(organization.primaryColor), OrganizationCardCornerShape),
                )
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OrganizationLogo(organization, size = 64.dp)
                    Text(
                        organization.name,
                        style = LocalTextStyle.current.emphasized(),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (organization.country.isNotBlank()) CountryFlag(code = organization.country, width = 16.dp)
                        Text(
                            details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (organization.website.isNotBlank()) OrganizationWebsiteLink(organization.website, small = true)
                }
            }
        }
    }
}

/**
 * One organization on a phone, as a row of a list: its color at the start, its logo, its name in up to two lines, its flag
 * and type, and its web site, which opens in the browser.
 */
@Composable
private fun OrganizationRow(organization: Organization, details: String, enabled: Boolean, onClick: () -> Unit) {
    MtsCard(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.entrance().fillMaxWidth().activateOnEnter(enabled, onClick),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // The color of the organization marks the row, as the color of a tournament marks its card.
            Box(Modifier.width(6.dp).fillMaxHeight().background(organizationColor(organization.primaryColor)))
            // The logo at the top left with the name, the flag, the type and the web site at its right (Ernesto, 2026-12-14).
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    OrganizationLogo(organization, size = 48.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(organization.name, style = LocalTextStyle.current.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        // The flag and the type, and the web site as a small outlined button at their right (Ernesto, 2026-12-14).
                        // With big letters the button goes to the next line, so no word breaks.
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically,
                        ) {
                            // At the top, close to the name; the button stays where it is (Ernesto, 2026-12-14).
                            Row(
                                modifier = Modifier.align(Alignment.Top),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (organization.country.isNotBlank()) CountryFlag(code = organization.country, width = 16.dp)
                                Text(
                                    details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (organization.website.isNotBlank()) OrganizationWebsiteLink(organization.website, outlined = true)
                        }
                    }
                }
            }
        }
    }
}

private val OrganizationCardMinWidth = 220.dp

private val OrganizationCardCornerSize = 40.dp

/** The triangle of the top start corner of a card: its two sides are the edges of the card. */
private val OrganizationCardCornerShape = GenericShape { size, layoutDirection ->
    if (layoutDirection == LayoutDirection.Ltr) {
        moveTo(0f, 0f)
        lineTo(size.width, 0f)
        lineTo(0f, size.height)
    } else {
        moveTo(size.width, 0f)
        lineTo(0f, 0f)
        lineTo(size.width, size.height)
    }
    close()
}

/** The keys of the sections of the organization form, for its index and its tests. */
internal const val ORGANIZATION_SECTION_ORGANIZATION = "organization"
internal const val ORGANIZATION_SECTION_PREMISES = "premises"
internal const val ORGANIZATION_SECTION_DATA = "data"

/** The DEACTIVATE / ACTIVATE button of the organization form. */
internal const val ORGANIZATION_DISABLE_TAG = "organizationDisable"

/** The size of the logo at the top of the organization form, like the photo of a player. */
private val OrganizationFormLogoSize = 120.dp

/**
 * Creates an organization, or edits one: name, type, country, color, logo, and the optional premises of a club. The
 * tournaments of the organization show this logo and this color when it is their main organizer. The premises are read
 * from a Google Maps link with [resolvePlaceLink], like the venue of a tournament.
 *
 * It is a screen over the list, like the form of a tournament (Ernesto, 1-dic-2026): the logo at the top, centered,
 * like the photo of a player, and the fields in sections under it. The back arrow cancels.
 */
@Composable
internal fun OrganizationEditorDialog(
    organization: Organization?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (OrganizationDraft) -> Unit,
    /** Null when the viewer may not delete it, or when it has tournaments. */
    onDelete: (() -> Unit)?,
    onError: (UiText) -> Unit,
    /** Deactivates it (true) or activates it again (false); null when the viewer may not. Only a super admin. */
    onSetDisabled: ((Boolean) -> Unit)? = null,
    /** The data section (the id and the delete) shows only to a super admin (Ernesto, 14-dic-2026). */
    isSuperAdmin: Boolean = false,
    resolvePlaceLink: suspend (String) -> AppResult<ResolvedVenueLink> = { AppResult.Failure(AppError.Unexpected("No place reader")) },
) {
    var name by remember(organization) { mutableStateOf(organization?.name.orEmpty()) }
    val savedPlace = organization?.place ?: OrganizationPlace()
    var placeVenue by remember(organization) {
        mutableStateOf(TournamentVenue(name = savedPlace.name, address = savedPlace.address, mapUrl = savedPlace.mapUrl))
    }
    var placeCity by remember(organization) { mutableStateOf(savedPlace.city) }
    var type by remember(organization) { mutableStateOf(organization?.type ?: OrganizationType.CLUB) }
    var country by remember(organization) { mutableStateOf(organization?.country.orEmpty()) }
    var color by remember(organization) { mutableStateOf(organization?.primaryColor ?: DEFAULT_ORGANIZATION_COLOR) }
    var website by remember(organization) { mutableStateOf(organization?.website.orEmpty()) }
    var newLogo by remember(organization) { mutableStateOf<SelectedImage?>(null) }
    var removeLogo by remember(organization) { mutableStateOf(false) }
    var logoToCrop by remember { mutableStateOf<SelectedImage?>(null) }
    var showColorPicker by remember { mutableStateOf(false) }
    var triedSave by remember(organization) { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val formState = rememberTournamentFormState()
    val scope = rememberCoroutineScope()
    val logoPicker = rememberImagePicker(
        onImageSelected = { image ->
            when {
                image.contentType !in setOf("image/jpeg", "image/png") -> onError(UiText.of(Res.string.error_star_prefix, UiText.of(Res.string.logo_must_be_jpeg_png)))
                image.bytes.size > MAX_LOGO_BYTES -> onError(UiText.of(Res.string.error_star_prefix, UiText.of(Res.string.logo_must_be_2mb)))
                else -> logoToCrop = image
            }
        },
        onError = { message -> onError(UiText.of(Res.string.error_star_prefix, message)) },
    )

    // The form reads its values when it is drawn and when Save is pressed: a click must never use the values of an
    // earlier drawing, so the checks are functions of the current state.
    fun currentTrimmedName() = name.trim()
    fun currentNormalizedColor() = color.trim().uppercase()
    fun currentNameError() = currentTrimmedName().isEmpty()
    fun currentCountryError() = country.isBlank()
    fun currentColorError() = !Regex("^#[0-9A-F]{6}$").matches(currentNormalizedColor())

    // Only a club has premises. A federation saves none.
    fun currentPlace() = if (type == OrganizationType.CLUB) {
        OrganizationPlace(mapUrl = placeVenue.mapUrl.trim(), name = placeVenue.name.trim(), address = placeVenue.address.trim(), city = placeCity.trim())
    } else {
        OrganizationPlace()
    }
    fun currentPlaceError() = !currentPlace().isComplete
    fun currentWebsiteError() = !isOrganizationWebsite(website)
    fun currentOrganizationError() = currentNameError() || currentCountryError() || currentColorError() || currentWebsiteError()

    fun save() {
        triedSave = true
        when {
            currentOrganizationError() -> scope.launch { formState.scrollTo(ORGANIZATION_SECTION_ORGANIZATION) }
            currentPlaceError() -> scope.launch { formState.scrollTo(ORGANIZATION_SECTION_PREMISES) }
            else -> onSave(
                OrganizationDraft(
                    name = currentTrimmedName(),
                    type = type,
                    country = country,
                    primaryColor = currentNormalizedColor(),
                    place = currentPlace(),
                    website = website.trim(),
                    logoContentType = newLogo?.contentType,
                    logoBytes = newLogo?.bytes,
                    removeLogo = removeLogo && newLogo == null,
                ),
            )
        }
    }

    val trimmedName = currentTrimmedName()
    val normalizedColor = currentNormalizedColor()
    val nameError = currentNameError()
    val countryError = currentCountryError()
    val colorError = currentColorError()
    val websiteError = currentWebsiteError()
    val place = currentPlace()
    val placeError = currentPlaceError()
    val organizationError = currentOrganizationError()
    val logoUrl: String? = newLogo?.dataUrl ?: organization?.logoUrl?.takeUnless { removeLogo }

    // What the form shows, to tell whether something changed since it opened.
    fun formSnapshot(): List<Any?> = listOf(name, placeVenue, placeCity, type, country, color, website, newLogo, removeLogo)
    val openedWith = remember(organization) { formSnapshot() }
    val hasChanges = formSnapshot() != openedWith

    TournamentFormDialog(
        trackingName = if (organization == null) "NewOrganization" else "EditOrganization",
        title = stringResource(if (organization == null) Res.string.organization_new else Res.string.organization_edit),
        subtitle = organization?.name,
        onBack = onDismiss,
        isLoading = saving,
        state = formState,
        // The logo goes at the top, centered, like the photo of a player, with its buttons under it (Ernesto, 1-dic).
        header = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = MtsTheme.spacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (logoUrl == null && trimmedName.isEmpty()) {
                    // A new organization without a name yet: an empty circle with a picture icon, like a player without a photo.
                    Box(
                        modifier = Modifier
                            .size(OrganizationFormLogoSize)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .testTag("organizationLogo"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(OrganizationFormLogoSize * 0.5f),
                        )
                    }
                } else {
                    // Without a logo it shows the first letter in the color of the organization, as the lists show it.
                    OrganizationLogo(
                        name = trimmedName,
                        logoUrl = logoUrl,
                        primaryColor = normalizedColor,
                        size = OrganizationFormLogoSize,
                        modifier = Modifier.testTag("organizationLogo"),
                    )
                }
                Spacer(Modifier.height(MtsTheme.spacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    FocusedTextButton(onClick = logoPicker::launch, enabled = !saving) {
                        ButtonText(stringResource(if (logoUrl == null) Res.string.logo_choose else Res.string.logo_change))
                    }
                    // The formats and the size of the logo, in a tooltip (Ernesto, 14-dic-2026: no explanatory text on screen).
                    InfoTip(stringResource(Res.string.organization_logo_hint))
                    if (logoUrl != null) {
                        FocusedTextButton(
                            onClick = {
                                newLogo = null
                                removeLogo = organization?.logoUrl != null
                            },
                            enabled = !saving,
                        ) { ButtonText(stringResource(Res.string.remove)) }
                    }
                }
            }
        },
        sections = buildList {
            add(
                TournamentFormSection(
                    key = ORGANIZATION_SECTION_ORGANIZATION,
                    title = stringResource(Res.string.form_section_organizers),
                    icon = Icons.Default.Groups,
                    status = when {
                        triedSave && organizationError -> TournamentFormSectionStatus.ERROR
                        nameError || countryError -> TournamentFormSectionStatus.MISSING
                        else -> TournamentFormSectionStatus.DONE
                    },
                ) {
                    LaunchedEffect(Unit) { nameFocus.requestFocus() }
                    MtsOutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(MAX_ORGANIZATION_NAME_LENGTH) },
                        title = stringResource(Res.string.organization_name),
                        required = true,
                        isError = triedSave && nameError,
                        supportingText = if (triedSave && nameError) ({ Text(stringResource(Res.string.organization_name_needed)) }) else null,
                        singleLine = true,
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth().focusRequester(nameFocus),
                    )
                    Column {
                        FieldTitle(stringResource(Res.string.organization_type), required = true)
                        // When both do not fit in one line, the whole option (circle and name) goes to the next one,
                        // never a single letter of its name (Ernesto, 14-dic-2026).
                        FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            OrganizationType.entries.forEach { option ->
                                MtsRadioRow(
                                    selected = type == option,
                                    onClick = { type = option },
                                    enabled = !saving,
                                    contentPadding = PaddingValues(end = 8.dp),
                                    controlPadding = 8.dp,
                                ) {
                                    Text(stringResource(option.labelRes()), style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                    EmaCountryDropdown(
                        selectedCode = country.takeIf { it.isNotBlank() },
                        onCountrySelected = { code -> country = code.uppercase() },
                        enabled = !saving,
                        label = stringResource(Res.string.country),
                        required = true,
                        twoLetterCodes = true,
                        isError = triedSave && countryError,
                        errorMessage = if (triedSave && countryError) stringResource(Res.string.organization_country_needed) else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MtsOutlinedTextField(
                        value = website,
                        onValueChange = { website = it.take(MAX_ORGANIZATION_WEBSITE_LENGTH) },
                        title = stringResource(Res.string.organization_website),
                        isError = triedSave && websiteError,
                        supportingText = if (triedSave && websiteError) ({ Text(stringResource(Res.string.organization_website_invalid)) }) else null,
                        singleLine = true,
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth().testTag("organizationWebsite"),
                    )
                    TournamentColorField(
                        value = color,
                        enabled = !saving,
                        isError = triedSave && colorError,
                        errorMessage = if (triedSave && colorError) stringResource(Res.string.field_error_color) else null,
                        onValueChange = { color = it },
                        onPreviewClick = { showColorPicker = true },
                        info = stringResource(Res.string.organization_color_info),
                    )
                },
            )
            if (type == OrganizationType.CLUB) {
                add(
                    TournamentFormSection(
                        key = ORGANIZATION_SECTION_PREMISES,
                        title = stringResource(Res.string.organization_place),
                        icon = Icons.Default.Place,
                        info = stringResource(Res.string.organization_place_info),
                        status = when {
                            triedSave && placeError -> TournamentFormSectionStatus.ERROR
                            !place.isEmpty && !placeError -> TournamentFormSectionStatus.DONE
                            else -> null
                        },
                    ) {
                        TournamentPlaceFields(
                            venue = placeVenue,
                            onVenueChange = { placeVenue = it },
                            hostCountry = country,
                            onHostCountryChange = {},
                            hostCity = placeCity,
                            onHostCityChange = { placeCity = it },
                            countries = emptyList(),
                            resolveLink = resolvePlaceLink,
                            enabled = !saving,
                            venueError = if (triedSave && placeError) stringResource(Res.string.organization_place_needed) else null,
                            // The club keeps its country above, so the link leaves it.
                            countryLocked = true,
                            placeRequired = false,
                            showCountry = false,
                            showContactEmail = false,
                            nameLabel = stringResource(Res.string.organization_place_name),
                            linkHint = stringResource(Res.string.organization_place_link_hint),
                        )
                    },
                )
            }
            // An organization that exists shows its id, and the delete when the viewer may delete it, as a tournament.
            // Only a super admin sees this section (Ernesto, 14-dic-2026).
            if (organization != null && isSuperAdmin) {
                add(
                    TournamentFormSection(
                        key = ORGANIZATION_SECTION_DATA,
                        title = stringResource(Res.string.form_section_data),
                        icon = Icons.Default.Storage,
                    ) {
                        MtsOutlinedTextField(
                            value = organization.id,
                            onValueChange = {},
                            readOnly = true,
                            title = stringResource(Res.string.id),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        // One with tournaments is never deleted, only deactivated (Ernesto, 14-dic-2026).
                        if (onSetDisabled != null) {
                            Row(
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FocusedOutlinedButton(
                                    onClick = { onSetDisabled(!organization.disabled) },
                                    enabled = !saving,
                                    modifier = Modifier.weight(1f, fill = false).testTag(ORGANIZATION_DISABLE_TAG),
                                ) {
                                    ButtonText(stringResource(if (organization.disabled) Res.string.organization_activate else Res.string.organization_deactivate))
                                }
                                InfoTip(
                                    stringResource(
                                        if (organization.hasTournaments) Res.string.organization_deactivate_info_tournaments else Res.string.organization_deactivate_info,
                                    ),
                                )
                            }
                        }
                        if (onDelete != null) {
                            FocusedOutlinedButton(
                                onClick = onDelete,
                                enabled = !saving,
                                colors = MtsButtons.destructiveOutlinedColors(),
                                border = MtsButtons.destructiveBorder(!saving),
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            ) { ButtonText(stringResource(Res.string.delete)) }
                        }
                    },
                )
            }
        },
        // Save (Create in a new one) floats in the corner while the form has changes, and leaving with changes asks
        // first, as in the tournament form (Ernesto, 1-dic-2026).
        hasChanges = hasChanges,
        saveLabel = stringResource(if (organization == null) Res.string.create else Res.string.save),
        onSave = { save() },
    )

    if (showColorPicker) {
        TournamentColorPickerDialog(
            initialColor = color,
            onDismiss = { showColorPicker = false },
            onColorSelected = {
                color = it
                showColorPicker = false
            },
        )
    }
    logoToCrop?.let { image ->
        TournamentLogoCropDialog(
            image = image,
            onDismiss = { logoToCrop = null },
            onCropped = { cropped ->
                newLogo = cropped
                removeLogo = false
                logoToCrop = null
            },
            onError = { message -> onError(UiText.of(Res.string.error_star_prefix, message)) },
        )
    }
}

/** Asks before an organization is deleted for good. The server refuses it while it still organizes tournaments. */
@Composable
internal fun DeleteOrganizationDialog(organization: Organization, saving: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    TrackedDialog("DeleteOrganization") {
        AlertDialog(
            onDismissRequest = { if (!saving) onDismiss() },
            modifier = Modifier.appFocusGroup(),
            // The name goes under the title, smaller: a long name in the title took four lines on a phone.
            title = { MtsDialogTitle(stringResource(Res.string.organization_delete_title), subtitle = organization.name) },
            text = { MtsDialogText(stringResource(Res.string.organization_delete_text)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(onClick = onConfirm, enabled = !saving, colors = MtsButtons.destructiveColors()) {
                        ButtonText(stringResource(Res.string.delete))
                    }
                    FocusedTextButton(onClick = onDismiss, enabled = !saving) { ButtonText(stringResource(Res.string.cancel)) }
                }
            },
        )
    }
}
