package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentOrganizer
import com.etologic.mahjongtournamentsuite.domain.model.websiteLabel
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.BigNumber
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.StatGrid
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsIcon
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.verticalScrollWithIndicators
import com.etologic.mahjongtournamentsuite.presentation.navigation.opensInNewTab
import com.etologic.mahjongtournamentsuite.presentation.navigation.screenRoute
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.bigLetters
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedTime
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.info_co_organizer
import mahjongtournamentsuite.playerapp.generated.resources.info_contact
import mahjongtournamentsuite.playerapp.generated.resources.info_directions
import mahjongtournamentsuite.playerapp.generated.resources.info_google_maps
import mahjongtournamentsuite.playerapp.generated.resources.info_main_organizer
import mahjongtournamentsuite.playerapp.generated.resources.info_no_date
import mahjongtournamentsuite.playerapp.generated.resources.info_none
import mahjongtournamentsuite.playerapp.generated.resources.info_open_directions
import mahjongtournamentsuite.playerapp.generated.resources.info_open_venue
import mahjongtournamentsuite.playerapp.generated.resources.info_organizer_club
import mahjongtournamentsuite.playerapp.generated.resources.info_organizer_federation
import mahjongtournamentsuite.playerapp.generated.resources.info_organizers
import mahjongtournamentsuite.playerapp.generated.resources.info_registration_full
import mahjongtournamentsuite.playerapp.generated.resources.info_registration_last_day
import mahjongtournamentsuite.playerapp.generated.resources.info_registration_see
import mahjongtournamentsuite.playerapp.generated.resources.info_schedule
import mahjongtournamentsuite.playerapp.generated.resources.info_tournament_stats
import mahjongtournamentsuite.playerapp.generated.resources.info_venue
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value_no_limit
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_pending
import mahjongtournamentsuite.playerapp.generated.resources.progress_ongoing_label
import mahjongtournamentsuite.playerapp.generated.resources.progress_rounds_label
import mahjongtournamentsuite.playerapp.generated.resources.progress_tables_label
import mahjongtournamentsuite.playerapp.generated.resources.progress_title
import mahjongtournamentsuite.playerapp.generated.resources.round_n
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The venue, the contact and the schedule of the tournament. The tab scrolls when its content is taller than the screen. */
/** The test tag of the button of Info that opens the statistics of the tournament. */
const val INFO_STATISTICS_BUTTON_TAG = "info-statistics"

/** The test tag of the card on top of Info that sends the person to the registration, before the draw. */
const val INFO_REGISTRATION_CARD_TAG = "info-registration"

/** The test tag of the button of that card. */
const val INFO_REGISTRATION_ACTION_TAG = "info-registration-action"

/** What the Registrations tab opens when the card of Info sends the person there. */
enum class RegistrationRequest {
    /** Only the tab: the list of the registrations and the own state. */
    LIST,

    /** The dialog to register. */
    REGISTER,

    /** The dialog to register without an EMA number, the only way for an account without one. */
    NO_EMA,

    /** The dialog of the own registration. */
    MANAGE,
}

@Composable
fun TournamentInfoTab(
    view: PlayerTournamentView,
    /** Opens the statistics of the tournament. They are at the end of Info since the navigation review (9-dic-2026). */
    onOpenStatistics: () -> Unit = {},
    /** Opens the Registrations tab, and the dialog that the card of the registration asks for. */
    onOpenRegistration: (RegistrationRequest) -> Unit = {},
) {
    val tournament = view.tournament
    val venue = tournament.venue
    val hasPlace = tournament.hostCity.isNotBlank() || tournament.hostCountry.isNotBlank()
    val hasInfo = !venue.isEmpty || hasPlace || hasSchedule(tournament) || tournament.organizers.isNotEmpty()
    Column(
        // The padding is inside the scroll, so the content ends at the tabs.
        Modifier.fillMaxWidth().verticalScrollWithIndicators(rememberScrollState(), MtsScrollbar.Overlay).padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 12.dp + LocalFabClearance.current),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // The progress shows once the first hand is played: before, «0/4 · 0/16 · 0» said nothing and pushed the
        // registration down (UX review, 5-dic-2026).
        // Before the draw the registration comes first, like "Go to my table" during the play (Ernesto, 13-dic-2026).
        if (tournament.inRegistration) RegistrationCallCard(tournament, onOpenRegistration)
        val started = tournament.isCompleted || view.tables.any { it.isComplete || it.doneHands > 0 }
        if (!tournament.inRegistration && started) ProgressCard(view.progress)
        // After the draw the person still sees what it pays and its options, and changes them while they are open.
        if (!tournament.inRegistration && tournament.registration != null) OwnRegistrationInfoCard(tournament)
        if (tournament.organizers.isNotEmpty()) OrganizersCard(tournament.organizers)
        // The venue and the contact come before the schedule (Ernesto, 22-nov).
        // An email alone gives no venue card. It has its own card.
        if (hasPlace || venue.name.isNotBlank() || venue.address.isNotBlank()) VenueCard(tournament)
        if (venue.contactEmail.isNotBlank()) ContactCard(venue.contactEmail)
        if (hasSchedule(tournament)) {
            InfoCard(stringResource(Res.string.info_schedule), Icons.Default.Schedule) { TournamentSchedule(tournament, Modifier.fillMaxWidth()) }
        }
        if (!hasInfo) {
            Text(
                stringResource(Res.string.info_none),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        }
        // The statistics of the tournament, once the draw made its tables.
        if (!tournament.inRegistration && view.tables.isNotEmpty()) {
            OutlinedButton(onClick = onOpenStatistics, modifier = Modifier.fillMaxWidth().testTag(INFO_STATISTICS_BUTTON_TAG).opensInNewTab(onOpenStatistics.screenRoute)) {
                Icon(StatisticsIcon, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                ButtonText(stringResource(Res.string.info_tournament_stats), Modifier.padding(start = 8.dp))
            }
        }
    }
}

/**
 * The card on top of Info before the draw: where the person is in the registration and one big button that takes it
 * there. It registers, opens the own registration, or shows the list when nothing else can be done. It waits for the own
 * registration, so it never shows "Register" to a person who has a place.
 */
@Composable
private fun RegistrationCallCard(tournament: Tournament, onOpen: (RegistrationRequest) -> Unit) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    // The own registration and the kind of account, read again each time Info opens.
    var loaded by remember(tournament.id) { mutableStateOf<Pair<OwnRegistration?, AccountEma>?>(null) }
    LaunchedEffect(tournament.id) {
        val own = (presenter.loadOwn(tournament.id) as? AppResult.Success)?.value
        loaded = own to presenter.accountEma()
    }
    val (own, accountEma) = loaded ?: return
    val settings = tournament.registration
    val open = settings?.isOpen == true
    val call = registrationCall(own, open, accountEma)
    val accent = when (own?.status) {
        RegistrationStatus.CONFIRMED -> MtsTheme.colors.link
        RegistrationStatus.WAITING -> MtsTheme.colors.warning
        else -> null
    }
    val title = when (own?.status) {
        RegistrationStatus.CONFIRMED -> stringResource(Res.string.preg_mine_place, own.position)
        RegistrationStatus.WAITING -> stringResource(Res.string.preg_mine_waiting, own.position)
        RegistrationStatus.PENDING -> stringResource(Res.string.preg_mine_pending)
        null -> stringResource(if (open) Res.string.preg_join_title else Res.string.preg_closed)
    }
    val icon = when (own?.status) {
        RegistrationStatus.CONFIRMED -> Icons.Default.CheckCircle
        RegistrationStatus.WAITING -> Icons.Default.HourglassTop
        RegistrationStatus.PENDING -> Icons.Default.MarkEmailUnread
        null -> Icons.Default.HowToReg
    }
    InfoCard(title, icon, Modifier.testTag(INFO_REGISTRATION_CARD_TAG), accent = accent) {
        val details = buildList {
            when (own?.status) {
                RegistrationStatus.WAITING -> add(stringResource(Res.string.preg_mine_waiting_detail))
                RegistrationStatus.PENDING -> add(stringResource(Res.string.preg_status_pending))
                null -> if (!open) {
                    add(stringResource(Res.string.preg_closed_detail))
                } else if (settings != null) {
                    val max = settings.maxPlayers
                    add(
                        if (max == null) {
                            pluralStringResource(Res.plurals.preg_places_value_no_limit, settings.confirmed, settings.confirmed)
                        } else {
                            stringResource(Res.string.preg_places_value, settings.confirmed, max)
                        },
                    )
                    // A new registration goes to the waiting list: the person knows it before it registers.
                    if (max != null && settings.confirmed >= max) add(stringResource(Res.string.info_registration_full))
                    settings.closesOn?.let { add(stringResource(Res.string.info_registration_last_day, formatLocalizedDate(it))) }
                }
                RegistrationStatus.CONFIRMED -> Unit
            }
        }
        details.forEach { line ->
            Text(line, Modifier.fillMaxWidth(), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        }
        val (label, buttonIcon) = when (call) {
            RegistrationRequest.REGISTER -> stringResource(Res.string.preg_register) to Icons.Default.HowToReg
            RegistrationRequest.NO_EMA -> stringResource(Res.string.preg_no_ema) to Icons.Default.HowToReg
            RegistrationRequest.MANAGE -> stringResource(Res.string.preg_manage) to Icons.Default.Edit
            RegistrationRequest.LIST -> stringResource(Res.string.info_registration_see) to Icons.Default.Groups
        }
        val buttonModifier = Modifier.padding(top = 4.dp).fillMaxWidth().testTag(INFO_REGISTRATION_ACTION_TAG)
        val buttonContent: @Composable () -> Unit = {
            Icon(buttonIcon, contentDescription = null, Modifier.size(18.dp.withTextScale()))
            ButtonText(label, Modifier.padding(start = 8.dp))
        }
        if (call == RegistrationRequest.LIST) {
            OutlinedButton(onClick = { onOpen(call) }, modifier = buttonModifier) { buttonContent() }
        } else {
            // The accent of the brand, like "Go to my table" while the tournament plays.
            Button(
                onClick = { onOpen(call) },
                modifier = buttonModifier,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                ),
            ) { buttonContent() }
        }
    }
}

/**
 * What the button of the registration card does: the own registration when there is one to change, the dialog to
 * register while the registration is open, and the list otherwise.
 */
internal fun registrationCall(own: OwnRegistration?, open: Boolean, accountEma: AccountEma): RegistrationRequest = when {
    own != null -> if (own.status == RegistrationStatus.PENDING) RegistrationRequest.LIST else RegistrationRequest.MANAGE
    !open -> RegistrationRequest.LIST
    accountEma == AccountEma.WITHOUT_EMA -> RegistrationRequest.NO_EMA
    else -> RegistrationRequest.REGISTER
}

/** How far the tournament is: finished rounds, finished tables and ongoing tables, as mini cards like the statistics. */
@Composable
private fun ProgressCard(progress: TournamentProgress) {
    InfoCard(stringResource(Res.string.progress_title), Icons.Default.Timeline) {
        // The three cells fit in one row on a phone.
        StatGrid(Modifier.fillMaxWidth(), minCellWidth = 88.dp, gap = 8.dp) {
            BigNumber(stringResource(Res.string.progress_rounds_label), "${progress.completedRounds}/${progress.totalRounds}")
            BigNumber(stringResource(Res.string.progress_tables_label), "${progress.completedTables}/${progress.totalTables}")
            BigNumber(stringResource(Res.string.progress_ongoing_label), "${progress.ongoingTables}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VenueCard(tournament: Tournament) {
    val venue = tournament.venue
    val openMap = rememberOpenLink(TelemetryLink.VENUE_MAP)
    val openDirections = rememberOpenLink(TelemetryLink.VENUE_DIRECTIONS)
    val mapLink = venueMapLink(tournament)
    InfoCard(stringResource(Res.string.info_venue), Icons.Default.Place) {
        if (tournament.hostCity.isNotBlank() || tournament.hostCountry.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tournament.hostCountry.isNotBlank()) {
                    CountryFlag(code = tournament.hostCountry, contentDescription = tournament.hostCountry)
                }
                if (tournament.hostCity.isNotBlank()) {
                    Text(tournament.hostCity, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
        if (venue.name.isNotBlank() || venue.address.isNotBlank()) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (venue.name.isNotBlank()) Text(venue.name, style = MaterialTheme.typography.titleSmall)
                if (venue.address.isNotBlank()) {
                    Text(venue.address, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // The buttons are side by side. The second one moves under the first when the row is full.
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (venue.mapUrl.isNotBlank()) {
                    VenueButton(Icons.Default.Map, stringResource(Res.string.info_google_maps), stringResource(Res.string.info_open_venue)) {
                        openMap(venue.mapUrl)
                    }
                }
                if (mapLink != null) {
                    VenueButton(Icons.Default.Directions, stringResource(Res.string.info_directions), stringResource(Res.string.info_open_directions)) {
                        openDirections(venueDirectionsLink(tournament) ?: mapLink)
                    }
                }
            }
        }
    }
}

@Composable
private fun VenueButton(icon: ImageVector, label: String, description: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.semantics { contentDescription = description },
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = null, Modifier.size(18.dp.withTextScale()))
        Spacer(Modifier.width(6.dp))
        ButtonText(label, style = MaterialTheme.typography.labelLarge)
    }
}

/** The contact email of the organizers. A tap opens the mail app. */
/** The clubs and federations that organize the tournament, with their logo. The main organizer comes first. */
@Composable
private fun OrganizersCard(organizers: List<TournamentOrganizer>) {
    val openWebsite = rememberOpenLink(TelemetryLink.ORGANIZER_WEBSITE)
    val bigLetters = bigLetters()
    InfoCard(stringResource(Res.string.info_organizers), Icons.Default.Groups) {
        organizers.forEachIndexed { index, organizer ->
            // The diamond reads well between the organizers (Ernesto, 2026-12-12). The website above ends in the empty
            // band of its link button, so the line gets as much room below (always symmetric, Ernesto 14-dic-2026).
            // With big letters that band narrows and the name below keeps more room over its letters, so the line gets
            // less room below.
            if (index > 0) MtsSectionDivider(Modifier.padding(bottom = if (bigLetters) MtsTheme.spacing.sm - 2.dp else MtsTheme.spacing.lg))
            Row(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OrganizationLogo(organizer, size = 48.dp)
                Column(Modifier.weight(1f)) {
                    Text(organizer.name, style = MaterialTheme.typography.titleMedium.inTextFont().emphasized())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (organizer.country.isNotBlank()) CountryFlag(code = organizer.country, width = 16.dp)
                        val type = stringResource(
                            if (organizer.type == OrganizationType.FEDERATION) Res.string.info_organizer_federation else Res.string.info_organizer_club,
                        )
                        val role = stringResource(if (index == 0) Res.string.info_main_organizer else Res.string.info_co_organizer)
                        Text("$type · $role", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    // Its web site, as its address without "https://" and "www.", opens in the browser.
                    if (organizer.website.isNotBlank()) {
                        TextButton(
                            onClick = { openWebsite(organizer.website) },
                            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                            modifier = Modifier.testTag("organizerWebsite"),
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, Modifier.size(16.dp.withTextScale()))
                            Spacer(Modifier.width(6.dp))
                            ButtonText(websiteLabel(organizer.website), style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Default)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContactCard(email: String) {
    val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
    InfoCard(stringResource(Res.string.info_contact), Icons.Default.Email) {
        TextButton(onClick = { openEmail("mailto:$email") }) {
            // The app font has no @ sign, so the email uses the system font.
            ButtonText(email, fontFamily = FontFamily.Default)
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    /** The color of the state of the card for its icon, its title and its border. Null keeps the plain card. */
    accent: Color? = null,
    content: @Composable () -> Unit,
) {
    MtsCard(
        modifier.entrance().fillMaxWidth(),
        style = if (accent == null) MtsCardStyle.Raised else MtsCardStyle.Flat,
        border = accent?.let { MtsCardDefaults.accentBorder(it) },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // The icon is on the left of the title. The pair is centered.
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                Icon(icon, contentDescription = null, Modifier.size(28.dp.withTextScale()), tint = accent ?: MtsTheme.colors.link)
                Text(
                    title,
                    // A long title goes to a second line, never smaller: the weight lets it wrap beside the icon.
                    Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle(),
                    color = accent ?: Color.Unspecified,
                    textAlign = TextAlign.Center,
                )
            }
            content()
        }
    }
}

/** One line of the schedule: a round start or an agenda event. */
private data class ScheduleEntry(val date: String?, val time: String?, val title: String?, val roundId: Int? = null)

/** The rounds and the agenda events in one list, sorted by date and then by start time. Entries without a date come last. */
private fun scheduleByDay(tournament: Tournament): List<Pair<String?, List<ScheduleEntry>>> {
    val rounds = tournament.roundSchedules
        .filter { it.date != null || it.startTime != null }
        .map { ScheduleEntry(it.date, it.startTime, null, it.roundId) }
    val events = tournament.agendaItems.map { ScheduleEntry(it.date, it.startTime, it.title) }
    return (rounds + events)
        .sortedWith(compareBy<ScheduleEntry> { it.date == null }.thenBy { it.date.orEmpty() }.thenBy { it.time ?: "99:99" })
        .groupBy { it.date }
        .toList()
}

/** True when the schedule has at least one entry. */
fun hasSchedule(tournament: Tournament): Boolean = tournament.roundSchedules.any { it.date != null || it.startTime != null } || tournament.agendaItems.isNotEmpty()

/** Percent-encodes a text for a query value of a link. */
private fun encodeQueryValue(text: String): String = buildString {
    text.encodeToByteArray().forEach { byte ->
        val c = byte.toInt() and 0xFF
        val safe = c.toChar().let { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' || it in "-_.~" }
        if (safe) append(c.toChar()) else append('%').append(c.toString(16).uppercase().padStart(2, '0'))
    }
}

/** The link that opens Google Maps with the venue. It uses the link of the organizers or, without it, a directions link. */
fun venueMapLink(tournament: Tournament): String? {
    val venue = tournament.venue
    if (venue.mapUrl.isNotBlank()) return venue.mapUrl
    val place = listOf(venue.name, venue.address, tournament.hostCity).filter { it.isNotBlank() }.joinToString(", ")
    if (venue.name.isBlank() && venue.address.isBlank()) return null
    return "https://www.google.com/maps/dir/?api=1&destination=${encodeQueryValue(place)}"
}

/** A link that opens Google Maps with directions to the venue. It is null when the venue has no name and no address. */
fun venueDirectionsLink(tournament: Tournament): String? {
    val venue = tournament.venue
    if (venue.name.isBlank() && venue.address.isBlank()) return null
    val place = listOf(venue.name, venue.address, tournament.hostCity).filter { it.isNotBlank() }.joinToString(", ")
    return "https://www.google.com/maps/dir/?api=1&destination=${encodeQueryValue(place)}"
}

/**
 * The schedule of a tournament: the rounds and the agenda events in chronological order.
 * Each day has a tinted title bar over the full width, with the full weekday and month in the middle. Each row has the name on the left
 * and the time on the right, so the row uses the whole width. Days are separated by a large space.
 */
@Composable
fun TournamentSchedule(tournament: Tournament, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg)) {
        scheduleByDay(tournament).forEach { (date, entries) ->
            Column(Modifier.fillMaxWidth()) {
                Text(
                    date?.let { formatLocalizedDate(it, withWeekday = true, fullNames = true) } ?: stringResource(Res.string.info_no_date),
                    Modifier.fillMaxWidth()
                        .clip(MaterialTheme.shapes.small)
                        .background(colors.secondaryContainer)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium.emphasized(),
                    textAlign = TextAlign.Center,
                )
                entries.forEachIndexed { index, entry ->
                    if (index > 0) MtsDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
                    val start = entry.time?.let(::formatLocalizedTime)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val textStyle = MaterialTheme.typography.bodyMedium
                        Text(
                            entry.title ?: stringResource(Res.string.round_n, entry.roundId ?: 0),
                            Modifier.weight(1f),
                            style = textStyle,
                        )
                        Text(
                            start ?: "-",
                            style = textStyle.emphasized(),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
