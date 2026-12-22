package com.etologic.mahjongtournamentsuite.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EuroSymbol
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.MatchEndMode
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.PrizeCategory
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.awardedPrizes
import com.etologic.mahjongtournamentsuite.domain.model.websiteLabel
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.OrganizationLogo
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentPosterImage
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentPosterViewer
import com.etologic.mahjongtournamentsuite.presentation.components.countryDisplayName
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.extraOptionLabel
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.components.priceChange
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.info_co_organizer
import mahjongtournamentsuite.playerapp.generated.resources.info_google_maps
import mahjongtournamentsuite.playerapp.generated.resources.info_main_organizer
import mahjongtournamentsuite.playerapp.generated.resources.info_open_venue
import mahjongtournamentsuite.playerapp.generated.resources.info_organizer_club
import mahjongtournamentsuite.playerapp.generated.resources.info_organizer_federation
import mahjongtournamentsuite.playerapp.generated.resources.info_registration_full
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_closes_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_fee_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_format_individual
import mahjongtournamentsuite.playerapp.generated.resources.preg_format_rounds
import mahjongtournamentsuite.playerapp.generated.resources.preg_format_teams
import mahjongtournamentsuite.playerapp.generated.resources.preg_gong
import mahjongtournamentsuite.playerapp.generated.resources.preg_gong_finish
import mahjongtournamentsuite.playerapp.generated.resources.preg_gong_stop
import mahjongtournamentsuite.playerapp.generated.resources.preg_includes
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_minutes
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_word
import mahjongtournamentsuite.playerapp.generated.resources.preg_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_open_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_optional
import mahjongtournamentsuite.playerapp.generated.resources.preg_org_contact
import mahjongtournamentsuite.playerapp.generated.resources.preg_own_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_poster_see
import mahjongtournamentsuite.playerapp.generated.resources.preg_poster_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_prize_first_n
import mahjongtournamentsuite.playerapp.generated.resources.preg_prize_first_only
import mahjongtournamentsuite.playerapp.generated.resources.preg_prize_ranking
import mahjongtournamentsuite.playerapp.generated.resources.preg_prize_teams
import mahjongtournamentsuite.playerapp.generated.resources.preg_prizes
import mahjongtournamentsuite.playerapp.generated.resources.preg_round_length
import mahjongtournamentsuite.playerapp.generated.resources.preg_rules
import mahjongtournamentsuite.playerapp.generated.resources.preg_rules_mcr
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_play
import mahjongtournamentsuite.playerapp.generated.resources.preg_waiting_list
import mahjongtournamentsuite.playerapp.generated.resources.preg_yes
import mahjongtournamentsuite.playerapp.generated.resources.preg_your_total
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_hand_scores
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_hands
import mahjongtournamentsuite.playerapp.generated.resources.ranking_best_table_scores
import mahjongtournamentsuite.playerapp.generated.resources.ranking_chicken_hands
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedOutlinedButton as OutlinedButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** The test tag of the card on top of the page of a tournament in registration. */
const val REGISTRATION_INFO_CARD_TAG = "registration-info"

/** The test tag of the row of the poster, which opens it whole. */
const val REGISTRATION_POSTER_TAG = "registration-poster"

/** The test tag of the header of a folding row of the card: `registration-fold-<key>`. */
fun registrationFoldTag(key: String) = "registration-fold-$key"

/**
 * The card on top of the page of a tournament in registration (Ernesto, 22-dic-2026): the state of the person, the
 * poster, and one row per piece of information, icon + title + arrow. Each row is folded, so the page shows at a
 * glance where, when, the places, the fee, the last day, the format and the organization; the rest is inside.
 * Where and when come first, then places, fee and last day, then the rest (Ernesto).
 *
 * [statusExtra] goes under the line of the state: the buttons that the person still has besides the main one.
 */
@Composable
internal fun RegistrationInfoCard(
    tournament: Tournament,
    settings: RegistrationSettings?,
    own: OwnRegistration?,
    statusExtra: @Composable ColumnScope.() -> Unit = {},
) {
    var posterOpen by rememberSaveable { mutableStateOf(false) }
    MtsCard(Modifier.entrance().fillMaxWidth().testTag(REGISTRATION_INFO_CARD_TAG), style = MtsCardStyle.Raised) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = MtsTheme.spacing.sm)) {
            RegistrationStatusLine(settings, own)
            statusExtra()
            tournament.posterUrl?.let { url ->
                MtsDivider()
                PosterRow(url, onOpen = { posterOpen = true })
                if (posterOpen) TournamentPosterViewer(url, stringResource(Res.string.preg_poster_title), onDismiss = { posterOpen = false })
            }
            CardPlaceRow(tournament)
            datesOf(tournament)?.let { dates ->
                MtsDivider()
                FoldRow(
                    key = "dates",
                    icon = Icons.Default.CalendarMonth,
                    title = { Text(dates, style = MaterialTheme.typography.bodyLarge) },
                    content = if (hasSchedule(tournament)) ({ TournamentSchedule(tournament, Modifier.fillMaxWidth()) }) else null,
                )
            }
            if (settings != null) {
                MtsDivider()
                PlacesRow(settings)
                CardFeeRow(tournament, settings, own)
                settings.closesOn?.let { closesOn ->
                    MtsDivider()
                    FoldRow(
                        key = "closes",
                        icon = Icons.Default.Schedule,
                        title = { RowLabel(stringResource(Res.string.preg_closes_label)) },
                        value = formatLocalizedDate(closesOn),
                    )
                }
            }
            MtsDivider()
            FormatRow(tournament)
            CardOrganizationRow(tournament)
        }
    }
}

/** The state on top: the place of the person, its place on the waiting list, its pending email, or whether anyone can register. */
@Composable
private fun RegistrationStatusLine(settings: RegistrationSettings?, own: OwnRegistration?) {
    val open = settings?.isOpen == true
    val (icon, color, title, detail) = when (own?.status) {
        RegistrationStatus.CONFIRMED -> Status(Icons.Default.CheckCircle, MtsTheme.colors.link, stringResource(Res.string.preg_mine_place, own.position), null)
        RegistrationStatus.WAITING -> Status(
            Icons.Default.HourglassTop,
            MtsTheme.colors.warning,
            stringResource(Res.string.preg_mine_waiting, own.position),
            stringResource(Res.string.preg_mine_waiting_detail),
        )
        RegistrationStatus.PENDING -> Status(Icons.Default.MarkEmailUnread, MtsTheme.colors.link, stringResource(Res.string.preg_mine_pending), stringResource(Res.string.preg_status_pending))
        null -> Status(
            null,
            if (open) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurfaceVariant,
            stringResource(if (open) Res.string.preg_open else Res.string.preg_closed),
            when {
                !open -> stringResource(Res.string.preg_closed_detail)
                settings?.isFull == true -> stringResource(Res.string.info_registration_full)
                else -> null
            },
        )
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.md).testTag("registration-own-title"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp.withTextScale()))
            } else {
                Box(Modifier.size(10.dp.withTextScale()).clip(CircleShape).background(color))
            }
            Text(
                title,
                Modifier.weight(1f, fill = false),
                style = MaterialTheme.typography.titleMedium.emphasized().holdingTitle(),
                color = color,
                textAlign = TextAlign.Center,
            )
        }
        detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center) }
    }
}

private data class Status(val icon: ImageVector?, val color: Color, val title: String, val detail: String?)

/** The poster small, its name and See: a tap opens it whole. */
@Composable
private fun PosterRow(url: String, onOpen: () -> Unit) {
    val title = stringResource(Res.string.preg_poster_title)
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen).padding(vertical = MtsTheme.spacing.md).testTag(REGISTRATION_POSTER_TAG),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
    ) {
        TournamentPosterImage(url, Modifier.width(56.dp.withTextScale()).height(76.dp.withTextScale()), contentScale = ContentScale.Crop)
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Text(stringResource(Res.string.preg_poster_see).uppercase(), style = MaterialTheme.typography.labelLarge.emphasized(), color = MtsTheme.colors.link)
    }
}

/** Where: the flag, the city and the country; inside, the venue and its map. */
@Composable
private fun CardPlaceRow(tournament: Tournament) {
    val venue = tournament.venue
    val city = tournament.hostCity.trim()
    val country = tournament.hostCountry.trim()
    if (city.isEmpty() && country.isEmpty() && venue.name.isBlank() && venue.address.isBlank()) return
    MtsDivider()
    val openMap = rememberOpenLink(TelemetryLink.VENUE_MAP)
    val mapLink = venueMapLink(tournament)
    val hasInside = venue.name.isNotBlank() || venue.address.isNotBlank()
    FoldRow(
        key = "place",
        icon = Icons.Default.Place,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                if (country.isNotEmpty()) CountryFlag(code = country, width = 22.dp)
                Text(
                    listOf(city, if (country.isEmpty()) "" else countryDisplayName(country)).filter(String::isNotEmpty).joinToString(", ")
                        .ifEmpty { venue.name },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        },
        content = if (hasInside) {
            {
                if (venue.name.isNotBlank()) Text(venue.name, style = MaterialTheme.typography.titleSmall.emphasized())
                if (venue.address.isNotBlank()) Text(venue.address, color = MaterialTheme.colorScheme.onSurfaceVariant)
                // Only Google Maps: "Directions" opened the same map (Ernesto, 22-dic-2026).
                if (mapLink != null) {
                    val description = stringResource(Res.string.info_open_venue)
                    OutlinedButton(
                        onClick = { openMap(mapLink) },
                        modifier = Modifier.padding(top = MtsTheme.spacing.xs).testTag("registration-map"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = MtsTheme.spacing.sm),
                    ) {
                        Icon(Icons.Default.Map, contentDescription = description, Modifier.size(18.dp.withTextScale()))
                        Spacer(Modifier.width(MtsTheme.spacing.sm))
                        ButtonText(stringResource(Res.string.info_google_maps))
                    }
                }
            }
        } else {
            null
        },
    )
}

/** The places taken out of all, with the waiting list inside. */
@Composable
private fun PlacesRow(settings: RegistrationSettings) {
    val max = settings.maxPlayers
    FoldRow(
        key = "places",
        icon = Icons.Default.HowToReg,
        title = { RowLabel(stringResource(Res.string.preg_places_label)) },
        value = if (max == null) settings.confirmed.toString() else "${settings.confirmed} / $max",
        content = {
            InsideLine(stringResource(Res.string.preg_waiting_list), settings.waiting.toString())
            Text(stringResource(Res.string.preg_open_detail), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
    )
}

/**
 * The fee, or the total of the person once it registered; inside, what the fee includes, the options that change it and
 * the own options with their total. Nothing without a fee, options or lines.
 */
@Composable
private fun CardFeeRow(tournament: Tournament, settings: RegistrationSettings, own: OwnRegistration?) {
    if (!RegistrationExtras.hasAny(settings) && settings.includes.isEmpty()) return
    val mine = own?.takeIf { it.status != RegistrationStatus.PENDING }
    val total = mine?.let { RegistrationExtras.totalCents(settings.feeCents, settings.extras, it.extras) }
    val fee = settings.feeCents
    val optional = settings.extras.filter { it.type != RegistrationExtraType.TEXT }
    MtsDivider()
    FoldRow(
        key = "fee",
        icon = Icons.Default.EuroSymbol,
        title = { RowLabel(stringResource(if (total != null) Res.string.preg_your_total else Res.string.preg_fee_title)) },
        value = (total ?: fee)?.let { money(it, settings.currency) },
        valueTag = "registration-fee",
        content = {
            if (settings.includes.isNotEmpty()) {
                InsideTitle(stringResource(Res.string.preg_includes))
                settings.includes.forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp.withTextScale()), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(line, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            if (mine == null && optional.isNotEmpty()) {
                InsideTitle(stringResource(Res.string.preg_optional))
                optional.forEach { field -> OptionalLine(field, settings.currency) }
            }
            if (mine != null && RegistrationExtras.hasAny(settings)) {
                InsideTitle(stringResource(Res.string.preg_own_title))
                OwnExtrasLines(mine, tournament, settings)
            }
        },
    )
}

/** One option of the form with what it changes: "Dinner + 35 €", or "Lunch, No − 15 €". */
@Composable
private fun OptionalLine(field: RegistrationExtra, currency: String) {
    val priced = field.options.filter { it.priceCents != 0L }
    val labels = priced.map { extraOptionLabel(field, it.id) }
    val price = when {
        priced.isEmpty() -> ""
        field.type == RegistrationExtraType.YES_NO && priced.size == 1 && priced.single().id == RegistrationExtra.YES -> priceChange(priced.single().priceCents, currency)
        else -> priced.zip(labels).joinToString(", ") { (option, label) -> "$label ${priceChange(option.priceCents, currency)}" }
    }
    InsideLine(field.title, price)
}

/** "MCR · Individual · 4 rounds"; inside, the rules, the team play, the length of a round, what the gong does and the prizes. */
@Composable
private fun FormatRow(tournament: Tournament) {
    val kind = stringResource(if (tournament.isTeams) Res.string.preg_format_teams else Res.string.preg_format_individual)
    val rounds = pluralStringResource(Res.plurals.preg_format_rounds, tournament.numRounds, tournament.numRounds)
    FoldRow(
        key = "format",
        icon = Icons.AutoMirrored.Filled.Article,
        title = { Text(listOf("MCR", kind, rounds).joinToString(" · "), style = MaterialTheme.typography.bodyLarge) },
        content = {
            InsideLine(stringResource(Res.string.preg_rules), stringResource(Res.string.preg_rules_mcr))
            InsideLine(stringResource(Res.string.preg_team_play), stringResource(if (tournament.isTeams) Res.string.preg_yes else Res.string.preg_no_word))
            InsideLine(stringResource(Res.string.preg_round_length), stringResource(Res.string.preg_minutes, tournament.matchDurationMinutes))
            // Whether the hand in play ends after the gong; no extra time here (Ernesto, 22-dic-2026).
            InsideLine(
                stringResource(Res.string.preg_gong),
                stringResource(if (tournament.matchEndMode == MatchEndMode.FINISH_HAND) Res.string.preg_gong_finish else Res.string.preg_gong_stop),
            )
            // Only the prizes that the organizer chose: a ranking that counts does not always give one (Ernesto, 22-dic-2026).
            val prizes = tournament.awardedPrizes
            if (prizes.isNotEmpty()) {
                InsideTitle(stringResource(Res.string.preg_prizes))
                prizes.forEach { prize ->
                    InsideLine(
                        prizeCategoryLabel(prize.category),
                        if (prize.places == 1) stringResource(Res.string.preg_prize_first_only) else stringResource(Res.string.preg_prize_first_n, prize.places),
                    )
                }
            }
        },
    )
}

/** The name of a category with prizes, as the rankings of the tournament call it. */
@Composable
private fun prizeCategoryLabel(category: PrizeCategory): String = stringResource(
    when (category) {
        PrizeCategory.RANKING -> Res.string.preg_prize_ranking
        PrizeCategory.TEAMS -> Res.string.preg_prize_teams
        PrizeCategory.CHICKEN_HANDS -> Res.string.ranking_chicken_hands
        PrizeCategory.BEST_HANDS -> Res.string.ranking_best_hands
        PrizeCategory.BEST_HAND_SCORES -> Res.string.ranking_best_hand_scores
        PrizeCategory.BEST_TABLE_SCORES -> Res.string.ranking_best_table_scores
    },
)

/** The logo and the name of the main organizer; inside, every organizer and the contact of the organization. */
@Composable
private fun CardOrganizationRow(tournament: Tournament) {
    val organizers = tournament.organizers
    val email = tournament.venue.contactEmail
    if (organizers.isEmpty() && email.isBlank()) return
    MtsDivider()
    val openWebsite = rememberOpenLink(TelemetryLink.ORGANIZER_WEBSITE)
    val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
    val main = organizers.firstOrNull()
    FoldRow(
        key = "organization",
        icon = Icons.Default.Groups,
        title = {
            if (main == null) {
                Text(stringResource(Res.string.preg_org_contact), style = MaterialTheme.typography.bodyLarge)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                    OrganizationLogo(main, size = 32.dp.withTextScale())
                    Text(organizers.joinToString(" · ") { it.name }, style = MaterialTheme.typography.bodyLarge)
                }
            }
        },
        content = {
            organizers.forEachIndexed { index, organizer ->
                Column {
                    Text(organizer.name, style = MaterialTheme.typography.titleSmall.inTextFont().emphasized())
                    val type = stringResource(if (organizer.type == OrganizationType.FEDERATION) Res.string.info_organizer_federation else Res.string.info_organizer_club)
                    val role = stringResource(if (index == 0) Res.string.info_main_organizer else Res.string.info_co_organizer)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                        if (organizer.country.isNotBlank()) CountryFlag(code = organizer.country, width = 16.dp)
                        Text("$type · $role", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (organizer.website.isNotBlank()) {
                        LinkButton(Icons.Default.Language, websiteLabel(organizer.website)) { openWebsite(organizer.website) }
                    }
                }
            }
            if (email.isNotBlank()) {
                InsideTitle(stringResource(Res.string.preg_org_contact))
                LinkButton(Icons.Default.Email, email, Modifier.testTag("registration-contact")) { openEmail("mailto:$email") }
            }
        },
    )
}

@Composable
private fun LinkButton(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp), modifier = modifier) {
        Icon(icon, contentDescription = null, Modifier.size(16.dp.withTextScale()))
        Spacer(Modifier.width(MtsTheme.spacing.sm))
        // The app font has no @ sign, so addresses use the system font.
        ButtonText(label, style = MaterialTheme.typography.labelLarge, fontFamily = FontFamily.Default)
    }
}

@Composable
private fun RowLabel(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun InsideTitle(text: String) {
    Text(text, Modifier.padding(top = MtsTheme.spacing.xs), style = MaterialTheme.typography.labelLarge.emphasized(), color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** A line inside a row: its name at the left and its value at the right. */
@Composable
private fun InsideLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        if (value.isNotEmpty()) Text(value, style = MaterialTheme.typography.bodyMedium.emphasized(), textAlign = TextAlign.End)
    }
}

/**
 * One row of the card: the icon, the title, the value at the right and the arrow that opens what is inside. A row
 * without [content] has no arrow and does not open. Every row starts folded.
 */
@Composable
private fun FoldRow(
    key: String,
    icon: ImageVector,
    title: @Composable () -> Unit,
    value: String? = null,
    valueTag: String? = null,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    var open by rememberSaveable(key) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .then(if (content != null) Modifier.clickable(role = Role.Button) { open = !open } else Modifier)
                // No minimum height: the 24 dp of the icon and the padding make 48 dp, and every row keeps the same
                // space above and below its separators (UX audit).
                .padding(vertical = MtsTheme.spacing.md)
                .testTag(registrationFoldTag(key)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.lg),
        ) {
            Icon(icon, contentDescription = null, Modifier.size(24.dp.withTextScale()), tint = MtsTheme.colors.link)
            Box(Modifier.weight(1f)) { title() }
            value?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.titleMedium.inTextFont().emphasized(),
                    textAlign = TextAlign.End,
                    // With big letters the value wraps before a word of the title breaks ("Last day" at 200 %).
                    modifier = Modifier.weight(1f, fill = false).then(if (valueTag != null) Modifier.testTag(valueTag) else Modifier),
                )
            }
            if (content != null) {
                Icon(if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null, Modifier.size(24.dp.withTextScale()))
            } else if (value != null) {
                // The values stand in one column with the values of the rows that open.
                Spacer(Modifier.width(24.dp.withTextScale()))
            }
        }
        if (content != null) {
            AnimatedVisibility(open, enter = expandVertically(), exit = shrinkVertically()) {
                Column(
                    // Under the title, past the icon.
                    Modifier.fillMaxWidth().padding(start = 24.dp.withTextScale() + MtsTheme.spacing.lg, bottom = MtsTheme.spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm),
                    content = content,
                )
            }
        }
    }
}
