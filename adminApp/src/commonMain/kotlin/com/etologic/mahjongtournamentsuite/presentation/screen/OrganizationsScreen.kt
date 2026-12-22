package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DEFAULT_ORGANIZATION_COLOR
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationPlace
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.ResolvedVenueLink
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import com.etologic.mahjongtournamentsuite.presentation.RegistrationsRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.UsersRoute
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.EmaCountryDropdown
import com.etologic.mahjongtournamentsuite.presentation.components.FieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.InfoTip
import com.etologic.mahjongtournamentsuite.presentation.components.MtsButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsOutlinedTextField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsRadioRow
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentColorField
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentColorPickerDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSectionStatus
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentLogoCropDialog
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentPlaceFields
import com.etologic.mahjongtournamentsuite.presentation.components.rememberTournamentFormState
import com.etologic.mahjongtournamentsuite.presentation.navigation.openingEach
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.platform.rememberImagePicker
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.country
import mahjongtournamentsuite.adminapp.generated.resources.create
import mahjongtournamentsuite.adminapp.generated.resources.delete
import mahjongtournamentsuite.adminapp.generated.resources.error_star_prefix
import mahjongtournamentsuite.adminapp.generated.resources.field_error_color
import mahjongtournamentsuite.adminapp.generated.resources.form_section_data
import mahjongtournamentsuite.adminapp.generated.resources.form_section_organizers
import mahjongtournamentsuite.adminapp.generated.resources.id
import mahjongtournamentsuite.adminapp.generated.resources.logo_change
import mahjongtournamentsuite.adminapp.generated.resources.logo_choose
import mahjongtournamentsuite.adminapp.generated.resources.logo_must_be_2mb
import mahjongtournamentsuite.adminapp.generated.resources.logo_must_be_jpeg_png
import mahjongtournamentsuite.adminapp.generated.resources.organization_activate
import mahjongtournamentsuite.adminapp.generated.resources.organization_color_info
import mahjongtournamentsuite.adminapp.generated.resources.organization_country_needed
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate_info
import mahjongtournamentsuite.adminapp.generated.resources.organization_deactivate_info_tournaments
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
import mahjongtournamentsuite.adminapp.generated.resources.organization_type
import mahjongtournamentsuite.adminapp.generated.resources.organization_type_club
import mahjongtournamentsuite.adminapp.generated.resources.organization_type_federation
import mahjongtournamentsuite.adminapp.generated.resources.organization_website
import mahjongtournamentsuite.adminapp.generated.resources.organization_website_invalid
import mahjongtournamentsuite.adminapp.generated.resources.remove
import mahjongtournamentsuite.adminapp.generated.resources.save
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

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
        // On the web the wheel or Ctrl+click opens them in a new tab of the browser.
        onOpenUser = navController.openingEach { uid: String -> UsersRoute(openUid = uid) },
        onOpenTournament = navController.openingEach { tournament: Tournament ->
            if (tournament.drawPending) RegistrationsRoute(tournament.id) else TournamentRoute(tournament.id)
        },
    )
}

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
                        // The EMA is Europe and the World Mahjong Organization is World (Ernesto, 2026-12-22).
                        allowRegions = true,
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
