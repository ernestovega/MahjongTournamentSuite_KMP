package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.domain.repository.isCacheFirst
import com.etologic.mahjongtournamentsuite.domain.repository.noteCachedRead
import com.etologic.mahjongtournamentsuite.domain.repository.showCachedThenCheck
import com.etologic.mahjongtournamentsuite.presentation.components.AdminSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppEmptyState
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppScaffold
import com.etologic.mahjongtournamentsuite.presentation.components.BusyButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollArea
import com.etologic.mahjongtournamentsuite.presentation.components.HideOnScrollTabs
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenColumn
import com.etologic.mahjongtournamentsuite.presentation.components.SectionCard
import com.etologic.mahjongtournamentsuite.presentation.components.ShowTabsAtTop
import com.etologic.mahjongtournamentsuite.presentation.components.TopBarPrimaryButton
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.appFocusGroup
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.horizontalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.components.organizationColor
import com.etologic.mahjongtournamentsuite.presentation.components.isWorldRegionCode
import com.etologic.mahjongtournamentsuite.presentation.components.rememberCountryNames
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPersistentScrollState
import com.etologic.mahjongtournamentsuite.presentation.components.rememberPullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.screenFullBleed
import com.etologic.mahjongtournamentsuite.presentation.components.screenListPadding
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.OpenItemScreen
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRouteFor
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.roomForText
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.delete
import mahjongtournamentsuite.adminapp.generated.resources.filter_by_code
import mahjongtournamentsuite.adminapp.generated.resources.id
import mahjongtournamentsuite.adminapp.generated.resources.no_matches
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivated
import mahjongtournamentsuite.adminapp.generated.resources.organization_delete_text
import mahjongtournamentsuite.adminapp.generated.resources.organization_delete_title
import mahjongtournamentsuite.adminapp.generated.resources.organization_new
import mahjongtournamentsuite.adminapp.generated.resources.organizations_empty
import mahjongtournamentsuite.adminapp.generated.resources.organizations_none_match
import mahjongtournamentsuite.adminapp.generated.resources.organizations_title
import mahjongtournamentsuite.adminapp.generated.resources.save
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton as TextButton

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
        // The main action of the screen: at the right end of the top bar, a floating button on a phone.
        primaryAction = if (access?.canCreateOrganizations == true && !LocalCompactLayout.current) {
            {
                TopBarPrimaryButton(
                    label = stringResource(Res.string.organization_new),
                    icon = Icons.Default.Add,
                    onClick = { editing = OrganizationEditing(id = null, organization = null) },
                )
            }
        } else {
            null
        },
        floatingActionButton = if (access?.canCreateOrganizations == true && LocalCompactLayout.current) {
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
                    // The world and the continents (EMA, WMO) go first, then the countries by their code.
                    val countryCodes = all.orEmpty().map { it.country.uppercase() }.filter { it.isNotBlank() }.distinct()
                        .sortedWith(compareBy<String> { !isWorldRegionCode(it) }.thenBy { it })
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
                                                colors = MtsButtons.toggleColors(isSelected),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                            ) {
                                                // A country shows its code; the world or a continent, its name (Europe, not EUROPE).
                                                val label = if (isWorldRegionCode(code)) countryNameOf(code, code) else code
                                                CountryFlag(code = code, contentDescription = stringResource(Res.string.filter_by_code, label), tooltip = false)
                                                Spacer(Modifier.width(4.dp))
                                                ButtonText("$label ($count)")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    // The list reaches the edges of the window, so its shadows take the whole width; the margins go
                    // inside, with room under the last organization so the floating button covers none.
                    val listPadding = screenListPadding(bottom = if (LocalCompactLayout.current) FabClearance else MtsTheme.spacing.xl)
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
            onOpenUser = onOpenUser?.let { open -> OpenItemScreen({ user: ManagedUser -> open.screenRouteFor(user.uid) }) { user -> open(user.uid) } },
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
    val cardMinWidth = OrganizationCardMinWidth.roomForText()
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
                        MtsDotSeparatedText(
                            details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One organization on a phone, as a row of a list: its color at the start, its logo, its name in up to two lines, its flag
 * and its type.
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
            // The logo at the top left with the name, the flag and the type at its right. The web site shows only on the page of
            // the organization (Ernesto, 2026-12-14).
            Column(
                modifier = Modifier.weight(1f).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    OrganizationLogo(organization, size = 48.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(organization.name, style = LocalTextStyle.current.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (organization.country.isNotBlank()) CountryFlag(code = organization.country, width = 16.dp)
                            MtsDotSeparatedText(
                                details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
internal val OrganizationFormLogoSize = 120.dp

/** Asks before an organization is deleted for good. The server refuses it while it still organizes tournaments. */
@Composable
internal fun DeleteOrganizationDialog(organization: Organization, saving: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    TrackedDialog("DeleteOrganization") {
        AlertDialog(
            onDismissRequest = { if (!saving) onDismiss() },
            modifier = Modifier.appFocusGroup(),
            // The name goes under the title, smaller: a long name in the title took four lines on a phone.
            title = { ClosableDialogTitle(stringResource(Res.string.organization_delete_title), subtitle = organization.name, onClose = onDismiss, enabled = !saving) },
            text = { MtsDialogText(stringResource(Res.string.organization_delete_text)) },
            confirmButton = {
                MtsDialogButtons {
                    FocusedButton(onClick = { if (!saving) onConfirm() }, colors = MtsButtons.destructiveColors()) {
                        BusyButtonText(stringResource(Res.string.delete), busy = saving)
                    }
                }
            },
        )
    }
}
