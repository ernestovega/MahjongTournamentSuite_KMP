package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.domain.model.websiteLabel
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.FocusHighlightContainer
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedOutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.FocusedTextButton
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.ProfilePhoto
import com.etologic.mahjongtournamentsuite.presentation.components.activateOnEnter
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.account
import mahjongtournamentsuite.adminapp.generated.resources.edit
import mahjongtournamentsuite.adminapp.generated.resources.organization_no_admins
import mahjongtournamentsuite.adminapp.generated.resources.organization_no_editors
import mahjongtournamentsuite.adminapp.generated.resources.organization_no_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.organization_section_admins
import mahjongtournamentsuite.adminapp.generated.resources.organization_section_editors
import mahjongtournamentsuite.adminapp.generated.resources.organization_section_tournaments
import mahjongtournamentsuite.adminapp.generated.resources.organization_website
import org.jetbrains.compose.resources.stringResource

/** The test tag of the EDIT button of the page of an organization. */
internal const val ORGANIZATION_DETAIL_EDIT_TAG = "organizationDetailEdit"

/** The test tag of the web site of the page of an organization. */
internal const val ORGANIZATION_DETAIL_WEBSITE_TAG = "organizationDetailWebsite"

/** An editor of the tournaments of an organization, with those tournaments. */
internal data class OrganizationEditor(val user: ManagedUser, val tournaments: List<TournamentAssignment>)

/** The people of an organization: its club admins and the editors of its tournaments. */
internal data class OrganizationStaff(val admins: List<ManagedUser>, val editors: List<OrganizationEditor>)

/** The name of an account in a list: its alias, else its email, else null (an account whose email is hidden). */
internal fun ManagedUser.listName(): String? = alias.ifBlank { email.takeUnless { emailHidden || it.isBlank() } }

/**
 * The club admins of [organizationId] and the editors of its tournaments, among the [users] that the viewer sees. A club
 * admin of the organization shows only among the admins, also when it is an editor of one of its tournaments. A super
 * admin is no club admin of anything: it manages every organization, so it shows in none.
 */
internal fun organizationStaff(organizationId: String, users: List<ManagedUser>): OrganizationStaff {
    val byName = compareBy<ManagedUser>({ it.listName() == null }, { it.listName()?.lowercase() }, { it.uid })
    val admins = users.filter { organizationId in it.adminOrganizations }.sortedWith(byName)
    val adminUids = admins.map { it.uid }.toSet()
    val editors = users
        .filter { it.uid !in adminUids && GlobalUserRole.SUPER_ADMIN !in it.roles }
        .mapNotNull { user ->
            val tournaments = user.tournamentAssignments.filter { organizationId in it.organizerIds }
            if (tournaments.isEmpty()) null else OrganizationEditor(user, tournaments)
        }
        .sortedWith(compareBy(byName) { it.user })
    return OrganizationStaff(admins, editors)
}

/** The tournaments of [organizationId], as main organizer or as coorganizer: the newest first, the ones without date last. */
internal fun organizationTournaments(organizationId: String, tournaments: List<Tournament>): List<Tournament> = tournaments
    .filter { organizationId in it.organizerIds }
    .sortedWith(compareBy<Tournament> { it.eventStartDate == null }.thenByDescending { it.eventStartDate }.thenBy { it.name.lowercase() })

/**
 * The page of an organization (Ernesto, 2026-12-14): its logo, name, type, country and premises, its club admins, the
 * editors of its tournaments and its tournaments. A person opens its details in the accounts screen and a tournament
 * opens its own screen. EDIT opens the form of the organization, for the accounts that may edit it.
 *
 * [staff] is null when the viewer does not see the people of this organization (a club admin of another club sees only
 * the staff that shares an organization with it): the page then shows only the tournaments. A null [onOpenUser] or
 * [onOpenTournament] shows the rows without a link, as over the tournament form.
 */
@Composable
internal fun OrganizationDetailPage(
    organization: Organization,
    details: String,
    staff: OrganizationStaff?,
    tournaments: List<Tournament>?,
    enabled: Boolean,
    onEdit: (() -> Unit)?,
    onOpenUser: ((ManagedUser) -> Unit)?,
    onOpenTournament: ((Tournament) -> Unit)?,
    onClose: () -> Unit,
) {
    PlayersFullPage(name = "OrganizationDetail", title = organization.name, onBack = onClose) {
        // The page takes the whole width, so its shadows reach the edges; the content keeps a readable width.
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OrganizationHeader(organization, details)
                onEdit?.let {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        FocusedButton(onClick = it, enabled = enabled, buttonModifier = Modifier.testTag(ORGANIZATION_DETAIL_EDIT_TAG)) {
                            ButtonText(stringResource(Res.string.edit))
                        }
                    }
                }
                staff?.let { people ->
                    OrganizationSection(stringResource(Res.string.organization_section_admins), people.admins.size, stringResource(Res.string.organization_no_admins)) {
                        people.admins.forEach { user -> PersonRow(user, lines = emptyList(), enabled = enabled, onClick = onOpenUser?.let { open -> { open(user) } }) }
                    }
                    OrganizationSection(stringResource(Res.string.organization_section_editors), people.editors.size, stringResource(Res.string.organization_no_editors)) {
                        people.editors.forEach { editor ->
                            PersonRow(
                                user = editor.user,
                                lines = editor.tournaments.map { it.tournamentName.ifBlank { it.tournamentId } },
                                enabled = enabled,
                                onClick = onOpenUser?.let { open -> { open(editor.user) } },
                            )
                        }
                    }
                }
                tournaments?.let { list ->
                    OrganizationSection(stringResource(Res.string.organization_section_tournaments), list.size, stringResource(Res.string.organization_no_tournaments)) {
                        list.forEach { tournament ->
                            CompactTournamentCard(
                                tournament = tournament,
                                enabled = enabled && onOpenTournament != null,
                                showEdit = false,
                                onClick = { onOpenTournament?.invoke(tournament) },
                                onEdit = {},
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The logo at the top, centered like the photo of a player, the name, the type and the country, and the premises. */
@Composable
private fun OrganizationHeader(organization: Organization, details: String) {
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OrganizationLogo(organization, size = 120.dp)
        Text(
            organization.name,
            style = MaterialTheme.typography.titleLarge.emphasized(),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (organization.country.isNotBlank()) CountryFlag(code = organization.country, width = 20.dp)
            Text(details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        val place = organization.place
        if (!place.isEmpty) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp.withTextScale()))
                Text(
                    listOf(place.name, place.address, place.city).filter { it.isNotBlank() }.distinct().joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (organization.website.isNotBlank()) OrganizationWebsiteLink(organization.website, Modifier.testTag(ORGANIZATION_DETAIL_WEBSITE_TAG))
    }
}

/**
 * The web site of an organization, as its address without "https://" and "www.": a tap opens it in the browser, as in the
 * Player. The page, the cards and the rows of the organizations show it (Ernesto, 2026-12-14). [small] is the size of the
 * cards and the rows.
 */
@Composable
internal fun OrganizationWebsiteLink(url: String, modifier: Modifier = Modifier, small: Boolean = false, outlined: Boolean = false) {
    val openWebsite = rememberOpenLink(TelemetryLink.ORGANIZER_WEBSITE)
    // A long address breaks after a dot or a slash, not in the middle of a word.
    val label = websiteLabel(url).replace(".", ".\u200B").replace("/", "/\u200B")
    if (outlined) {
        // In the rows of a phone, a small outlined WEBSITE button beside the flag and the type (Ernesto, 2026-12-14).
        FocusedOutlinedButton(onClick = { openWebsite(url) }, modifier = modifier, contentPadding = WebsiteButtonPadding) {
            Icon(Icons.Default.Language, contentDescription = null, Modifier.size(16.dp.withTextScale()))
            Spacer(Modifier.width(6.dp))
            ButtonText(stringResource(Res.string.organization_website), maxLines = 1)
        }
        return
    }
    if (small) {
        // In the cards and the rows it is one line of text, in the color of the links, not a button with its own height,
        // and it says only "Website", the same in every organization (Ernesto, 2026-12-14). The page shows the address.
        val interactionSource = remember { MutableInteractionSource() }
        FocusHighlightContainer(modifier = modifier, interactionSource = interactionSource, lightsUpContent = true) {
            Row(
                Modifier
                    .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = { openWebsite(url) })
                    .activateOnEnter(true) { openWebsite(url) },
                horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp.withTextScale()))
                Text(stringResource(Res.string.organization_website), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        return
    }
    FocusedTextButton(
        onClick = { openWebsite(url) },
        modifier = modifier,
    ) {
        Icon(Icons.Default.Language, contentDescription = null, Modifier.size(18.dp.withTextScale()))
        Spacer(Modifier.width(8.dp))
        ButtonText(
            label,
            fontFamily = FontFamily.Default,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val WebsiteButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)

/** A section of the page: the diamond divider, its title with how many it holds, and its rows or [empty]. */
@Composable
private fun OrganizationSection(title: String, count: Int, empty: String, rows: @Composable ColumnScope.() -> Unit) {
    // The section above ends with a button or a card, the title under the line is plain text: sm on both sides keeps
    // the line in the middle (Ernesto, 14-dic-2026: always symmetric).
    MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.sm))
    Text("$title ($count)", style = MaterialTheme.typography.titleMedium.emphasized())
    if (count == 0) {
        Text(empty, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = rows)
    }
}

/** A club admin or an editor: the photo, the name in up to two lines, its email or its tournaments, and an arrow. */
@Composable
private fun PersonRow(user: ManagedUser, lines: List<String>, enabled: Boolean, onClick: (() -> Unit)?) {
    val name = user.listName() ?: stringResource(Res.string.account)
    MtsCard(
        modifier = Modifier.entrance().fillMaxWidth(),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfilePhoto(photoUrl = user.photoUrl, name = name, size = 44.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(name, style = MaterialTheme.typography.bodyLarge.emphasized(), maxLines = 2, overflow = TextOverflow.Ellipsis)
                val secondary = lines.ifEmpty { listOfNotNull(user.email.takeIf { user.alias.isNotBlank() && !user.emailHidden && it.isNotBlank() }) }
                secondary.forEach { line ->
                    Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (onClick != null) {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp.withTextScale()),
                )
            }
        }
    }
}
