package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.PublicRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDivider
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDotSeparatedText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NameText
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.PlayerPhoto
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.PullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.money
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.inTextFont
import com.etologic.mahjongtournamentsuite.presentation.theme.photoWithTextScale
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.normalizeSearchText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.preg_account_without_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_closed_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_closes_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_closes_until
import mahjongtournamentsuite.playerapp.generated.resources.preg_contact_organization
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_edit
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_saved
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_empty
import mahjongtournamentsuite.playerapp.generated.resources.preg_fee_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_join_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage
import mahjongtournamentsuite.playerapp.generated.resources.preg_me
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_mine_waiting_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_open_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_places
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value
import mahjongtournamentsuite.playerapp.generated.resources.preg_places_value_no_limit
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.preg_search_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_label
import mahjongtournamentsuite.playerapp.generated.resources.preg_status_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_action
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_confirmed
import mahjongtournamentsuite.playerapp.generated.resources.preg_title_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_waiting_none
import mahjongtournamentsuite.playerapp.generated.resources.preg_waiting_value
import mahjongtournamentsuite.playerapp.generated.resources.preg_without_team
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedIconButton as IconButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** How often the list of registrations is read again while it is on screen. */
private const val REGISTRATIONS_REFRESH_MS = 60_000L

/** How long a request of the card of Info waits for the own registration before it gives up on its dialog. */
private const val OWN_WAIT_MS = 15_000L

/**
 * The Players tab of a tournament before its draw: the people with a place, the waiting list, the button to register
 * and the own registration. Nothing private shows here: no email, no food restrictions and no registration date.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun RegistrationsTab(
    tournament: Tournament,
    onSignIn: () -> Unit = {},
    /** The dialog that the registration card of Info asked for, to open once the tab is there. */
    request: RegistrationRequest? = null,
    onRequestHandled: () -> Unit = {},
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var list by remember(tournament.id) { mutableStateOf<TournamentRegistrations?>(null) }
    var own by remember(tournament.id) { mutableStateOf<OwnRegistration?>(null) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var registering by remember { mutableStateOf(false) }
    var managing by remember { mutableStateOf(false) }
    var noEma by remember { mutableStateOf(false) }
    // A signed-in account with an EMA number has no use for "I have no EMA number" (Ernesto, 2-dic).
    var accountEma by remember { mutableStateOf(AccountEma.GUEST) }
    LaunchedEffect(Unit) { accountEma = presenter.accountEma() }
    var emaNumber by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<UiText?>(null) }
    var query by remember { mutableStateOf("") }

    // Pulling the list down loads it again at once. The indicator stays until the list and the own registration come.
    var pulled by remember { mutableStateOf(false) }
    ProvidePullToRefresh(
        PullToRefresh(pulled) {
            if (!pulled) {
                pulled = true
                reload++
            }
        },
    )
    LaunchedEffect(tournament.id, reload) {
        // A pull starts this again, so the first round of the loop ends the indicator.
        while (true) {
            when (val result = presenter.loadList(tournament.id)) {
                is AppResult.Success -> list = result.value
                is AppResult.Failure -> if (list == null) error = result.error.toUiText()
            }
            (presenter.loadOwn(tournament.id) as? AppResult.Success)?.let { own = it.value }
            pulled = false
            delay(REGISTRATIONS_REFRESH_MS)
        }
    }

    // The card of Info sends the person here with the dialog it needs: one tap from Info to the form.
    LaunchedEffect(request) {
        when (request ?: return@LaunchedEffect) {
            RegistrationRequest.LIST -> Unit
            RegistrationRequest.REGISTER -> registering = true
            RegistrationRequest.NO_EMA -> noEma = true
            // The own registration comes with the first load of the tab.
            RegistrationRequest.MANAGE -> if (withTimeoutOrNull(OWN_WAIT_MS) { snapshotFlow { own }.first { it != null } } != null) managing = true
        }
        onRequestHandled()
    }

    val current = list
    val settings = current?.settings ?: tournament.registration
    val normalized = normalizeSearchText(query.trim())
    val shown = current?.registrations.orEmpty().filter { row ->
        normalized.isEmpty() || normalizeSearchText("${row.name} ${row.emaId} ${row.country} ${current?.teamOf(row)?.name.orEmpty()}").contains(normalized)
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    done?.let { message ->
        TrackedDialog("RegistrationDone") {
            AlertDialog(
                onDismissRequest = { done = null },
                // Only the cross in its corner closes it, with no Close button (Ernesto, 2026-12-15). It has a title, so
                // the cross does not stand alone over an empty gap (Ernesto, 2026-12-19).
                title = { ClosableDialogTitle(stringResource(Res.string.preg_done_title), onClose = { done = null }) },
                text = { MtsDialogText(message.asString()) },
                confirmButton = NoDialogButtons,
            )
        }
    }
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalFabClearance.current),
    ) {
        // One item for the top, so that the list does not keep its place on the summary when the warning shows up.
        item(key = "top") {
            val mine = own
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The team is missing: a big warning on top, with its button, so it cannot be missed.
                if (current?.isTeams == true && mine != null && mine.teamId == null && mine.status != RegistrationStatus.PENDING) {
                    TeamMissingCard(onSetUp = { managing = true })
                }
                RegistrationSummaryCard(settings)
                if (mine != null || settings?.isOpen == true) {
                    OwnRegistrationCard(
                        own = mine,
                        tournament = tournament,
                        settings = settings,
                        onManage = { managing = true },
                        // An account without an EMA number does not pick one: the organization links it.
                        onRegister = if (accountEma == AccountEma.WITHOUT_EMA) null else ({ registering = true }),
                        onNoEma = if (accountEma == AccountEma.WITH_EMA) null else ({ noEma = true }),
                        onEmaNumber = { emaNumber = true },
                    )
                }
            }
        }
        if (current != null && current.registrations.isNotEmpty()) {
            item(key = "search") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.preg_search_ema)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        if (current != null && current.registrations.isEmpty()) {
            item(key = "empty") { Text(stringResource(Res.string.preg_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        } else if (current != null && shown.isEmpty()) {
            item(key = "no-match") { Text(stringResource(Res.string.preg_no_matches), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        }
        listOf(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITING).forEach { status ->
            val rows = shown.filter { it.status == status }
            if (rows.isNotEmpty()) {
                item(key = "title-$status") {
                    RegistrationSectionTitle(
                        stringResource(if (status == RegistrationStatus.CONFIRMED) Res.string.preg_title_confirmed else Res.string.preg_title_waiting, rows.size),
                        color = if (status == RegistrationStatus.CONFIRMED) MtsTheme.colors.link else MtsTheme.colors.warning,
                    )
                }
                items(rows, key = { "$status-${it.emaId}" }) { row ->
                    ListItemMotion {
                        val isMe = row.emaId == own?.emaId
                        RegistrationLine(
                            row,
                            current?.teamOf(row)?.name,
                            isTeams = current?.isTeams == true,
                            isMe = isMe,
                            onEdit = if (isMe && own?.status != RegistrationStatus.PENDING) ({ managing = true }) else null,
                        )
                    }
                }
            }
        }
    }
    if (registering) {
        RegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                registering = false
                done = when (result.status) {
                    RegistrationStatus.PENDING -> UiText.of(Res.string.preg_done_pending, result.emailHint)
                    RegistrationStatus.WAITING -> UiText.of(Res.string.preg_done_waiting, result.position ?: 0)
                    RegistrationStatus.CONFIRMED -> UiText.of(Res.string.preg_done_place, result.position ?: 0)
                }
                reload++
            },
            onSignIn = {
                presenter.signInAsked()
                registering = false
                onSignIn()
            },
            onDismiss = { registering = false },
        )
    }
    if (managing) {
        own?.let { mine ->
            ManageRegistrationDialog(
                tournament = tournament,
                settings = settings,
                own = mine,
                list = current,
                onChanged = { changed ->
                    own = changed
                    reload++
                },
                onCancelled = {
                    managing = false
                    own = null
                    // The own row leaves the list at once; the fresh read that follows brings the places and the waiting list.
                    list = current?.let { shownList -> shownList.copy(registrations = shownList.registrations.filterNot { it.emaId == mine.emaId }) }
                    reload++
                },
                onDismiss = { managing = false },
            )
        }
    }
    if (noEma) {
        NoEmaRegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                noEma = false
                val first = when (result.status) {
                    RegistrationStatus.PENDING -> UiText.of(Res.string.preg_done_pending, result.emailHint)
                    RegistrationStatus.WAITING -> UiText.of(Res.string.preg_done_waiting, result.position ?: 0)
                    RegistrationStatus.CONFIRMED -> UiText.of(Res.string.preg_done_place, result.position ?: 0)
                }
                done = UiText.Joined(listOf(first, UiText.of(Res.string.preg_done_ema_pending)), "\n\n")
                reload++
            },
            onDismiss = { noEma = false },
        )
    }
    if (emaNumber) {
        OwnEmaNumberDialog(
            loadRegistry = { (presenter.loadRegistry() as? AppResult.Success)?.value.orEmpty() },
            onSave = { emaId ->
                when (val result = presenter.setOwnEmaNumber(tournament.id, emaId)) {
                    is AppResult.Success -> {
                        emaNumber = false
                        own = result.value
                        done = UiText.of(Res.string.preg_ema_number_saved)
                        reload++
                        null
                    }
                    is AppResult.Failure -> result.error.toUiText()
                }
            },
            onDismiss = { emaNumber = false },
        )
    }
}

/**
 * "12/60 · Waiting list: 3". The waiting list never splits across two lines: on a narrow card the line breaks after the
 * dot, so the label and its number stay together.
 */
@Composable
internal fun registrationPlacesText(confirmed: Int, maxPlayers: Int?, waiting: Int): String = keepWaitingTogether(stringResource(Res.string.preg_places, confirmed, maxPlayers?.toString() ?: "∞", waiting))

/** The spaces after the " · " of [text] turn into no-break spaces. */
internal fun keepWaitingTogether(text: String): String {
    val dot = text.indexOf(" · ")
    if (dot < 0) return text
    val start = dot + 3
    return text.substring(0, start) + text.substring(start).replace(' ', '\u00A0')
}

/** The width under which the rows of the summary put their title over their value, as on a phone. */
private val CompactSummaryWidth = 600.dp

/**
 * What everybody sees of the registrations, as the rows of one card, like the screen of the organizers: status, places
 * and last day. Each row says in words what its value means.
 */
@Composable
private fun RegistrationSummaryCard(settings: RegistrationSettings?) {
    MtsCard(Modifier.entrance().fillMaxWidth().testTag("registration-summary"), style = MtsCardStyle.Inset) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val compact = maxWidth < CompactSummaryWidth
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                val open = settings?.isOpen == true
                SummaryRow(stringResource(Res.string.preg_status_label), compact) {
                    val color = if (open) MtsTheme.colors.link else MaterialTheme.colorScheme.onSurfaceVariant
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        Text(
                            stringResource(if (open) Res.string.preg_open else Res.string.preg_closed),
                            style = MaterialTheme.typography.titleSmall.emphasized(),
                            color = color,
                        )
                    }
                    SummaryDetail(stringResource(if (open) Res.string.preg_open_detail else Res.string.preg_closed_detail))
                }
                if (settings != null) {
                    // A small detail ends the row above and a big text starts the next one, which keeps more room over its
                    // letters: xxs more above keeps the line in the middle (Ernesto, 14-dic-2026), with or without letters
                    // that go under the line of the detail (xs was right in English and 4 dp off in German).
                    MtsDivider(Modifier.padding(top = MtsTheme.spacing.xxs))
                    SummaryRow(stringResource(Res.string.preg_places_label), compact) {
                        val max = settings.maxPlayers
                        Text(
                            if (max == null) {
                                pluralStringResource(Res.plurals.preg_places_value_no_limit, settings.confirmed, settings.confirmed)
                            } else {
                                stringResource(Res.string.preg_places_value, settings.confirmed, max)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        SummaryDetail(
                            if (settings.waiting == 0) stringResource(Res.string.preg_waiting_none) else stringResource(Res.string.preg_waiting_value, settings.waiting),
                        )
                    }
                    settings.closesOn?.let { closesOn ->
                        MtsDivider(Modifier.padding(top = MtsTheme.spacing.xxs))
                        SummaryRow(stringResource(Res.string.preg_closes_label), compact) {
                            Text(stringResource(Res.string.preg_closes_until, formatLocalizedDate(closesOn)), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    // The fee is only information: the person pays it to the organization (Ernesto, 29-nov).
                    settings.feeCents?.let { fee ->
                        MtsDivider()
                        SummaryRow(stringResource(Res.string.preg_fee_label), compact) {
                            Text(money(fee, settings.currency), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.testTag("registration-fee"))
                        }
                    }
                }
            }
        }
    }
}

/** One row of the summary: the title in a column of its own, or over the value on a phone. */
@Composable
private fun SummaryRow(label: String, compact: Boolean, value: @Composable () -> Unit) {
    val title: @Composable (Modifier) -> Unit = { modifier ->
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier)
    }
    if (compact) {
        Column(Modifier.fillMaxWidth().padding(vertical = MtsTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            title(Modifier)
            Column(Modifier.fillMaxWidth()) { value() }
        }
    } else {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = MtsTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
            title(Modifier.width(160.dp))
            Column(Modifier.weight(1f)) { value() }
        }
    }
}

@Composable
private fun SummaryDetail(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * The own registration, or the invitation to register: a big line that says where the person is, what it can do, and
 * its buttons.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun OwnRegistrationCard(
    own: OwnRegistration?,
    tournament: Tournament,
    settings: RegistrationSettings?,
    onManage: () -> Unit,
    /** Null for an account without an EMA number: it only registers through [onNoEma]. */
    onRegister: (() -> Unit)?,
    /** Null hides "I have no EMA number": the signed-in account has one. */
    onNoEma: (() -> Unit)?,
    onEmaNumber: () -> Unit,
) {
    // The color of the state: green with a place, amber on the waiting list.
    val accent = if (own?.status == RegistrationStatus.WAITING) MtsTheme.colors.warning else MtsTheme.colors.link
    MtsCard(
        Modifier.entrance().fillMaxWidth().testTag("registration-own"),
        style = MtsCardStyle.Flat,
        border = if (own == null || own.status == RegistrationStatus.PENDING) null else MtsCardDefaults.accentBorder(accent),
    ) {
        // The icon goes in the line of the title, so the lines under it (the options, the total) take the whole width
        // of the card (Ernesto, 29-nov).
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            val (icon, tint) = when (own?.status) {
                RegistrationStatus.CONFIRMED -> Icons.Default.CheckCircle to accent
                RegistrationStatus.WAITING -> Icons.Default.HourglassTop to MtsTheme.colors.warning
                RegistrationStatus.PENDING -> Icons.Default.MarkEmailUnread to MtsTheme.colors.link
                null -> Icons.Default.HowToReg to MtsTheme.colors.link
            }
            // The title, with Edit at its right when there is a registration to change (Ernesto, 24-nov).
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.md)) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(28.dp.withTextScale()))
                Text(
                    when (own?.status) {
                        RegistrationStatus.CONFIRMED -> stringResource(Res.string.preg_mine_place, own.position)
                        RegistrationStatus.WAITING -> stringResource(Res.string.preg_mine_waiting, own.position)
                        RegistrationStatus.PENDING -> stringResource(Res.string.preg_mine_pending)
                        null -> stringResource(Res.string.preg_join_title)
                    },
                    style = MaterialTheme.typography.titleMedium.emphasized(),
                    color = if (own == null || own.status == RegistrationStatus.PENDING) MaterialTheme.colorScheme.onSurface else accent,
                    modifier = Modifier.weight(1f).testTag("registration-own-title"),
                )
                if (own != null && own.status != RegistrationStatus.PENDING) {
                    Button(onClick = onManage, modifier = Modifier.testTag("registration-manage")) {
                        Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                        ButtonText(stringResource(Res.string.preg_edit), Modifier.padding(start = MtsTheme.spacing.sm))
                    }
                }
            }
            // With a place the title and the button say it all (Ernesto, 24-nov): no text under the title.
            when (own?.status) {
                RegistrationStatus.CONFIRMED -> null
                RegistrationStatus.WAITING -> stringResource(Res.string.preg_mine_waiting_detail)
                RegistrationStatus.PENDING -> stringResource(Res.string.preg_status_pending)
                null -> stringResource(if (onRegister == null) Res.string.preg_account_without_ema else Res.string.preg_join_detail)
            }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (own != null && own.emaPending) OwnEmaPending(own, onEmaNumber)
            if (own != null && own.status != RegistrationStatus.PENDING) OwnExtrasLines(own, tournament, settings)
            if (own == null) {
                FlowRow(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onRegister != null) {
                        Button(onClick = onRegister, modifier = Modifier.testTag("registration-register")) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                            ButtonText(stringResource(Res.string.preg_register), Modifier.padding(start = 8.dp))
                        }
                        if (onNoEma != null) TextButton(onClick = onNoEma, modifier = Modifier.testTag("registration-no-ema")) { ButtonText(stringResource(Res.string.preg_no_ema)) }
                    } else if (onNoEma != null) {
                        // The only way for an account without an EMA number, so it is the main button.
                        Button(onClick = onNoEma, modifier = Modifier.testTag("registration-no-ema")) { ButtonText(stringResource(Res.string.preg_no_ema)) }
                    }
                    if (onRegister == null && tournament.venue.contactEmail.isNotBlank()) {
                        val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
                        TextButton(onClick = { openEmail("mailto:${tournament.venue.contactEmail}") }, modifier = Modifier.testTag("registration-contact")) {
                            ButtonText(stringResource(Res.string.preg_contact_organization))
                        }
                    }
                }
            }
        }
    }
}

/**
 * The team of the person is missing in a tournament with teams: big, with its button, in the amber of a warning. It is
 * a task to do, not an error (UX review, 5-dic-2026).
 */
@Composable
private fun TeamMissingCard(onSetUp: () -> Unit) {
    MtsCard(
        Modifier.entrance().fillMaxWidth().testTag("registration-team-missing"),
        style = MtsCardStyle.Flat,
        containerColor = MtsTheme.colors.warningContainer,
        contentColor = MtsTheme.colors.onWarningContainer,
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = MtsTheme.colors.onWarningContainer, modifier = Modifier.size(32.dp.withTextScale()))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Text(stringResource(Res.string.preg_team_missing_title), style = MaterialTheme.typography.titleLarge.emphasized().holdingTitle())
                Text(stringResource(Res.string.preg_team_missing_detail), style = MaterialTheme.typography.bodyLarge)
                Button(
                    onClick = onSetUp,
                    // The opposite colors of the card, so the button stands out on the amber.
                    colors = ButtonDefaults.buttonColors(containerColor = MtsTheme.colors.onWarningContainer, contentColor = MtsTheme.colors.warningContainer),
                    modifier = Modifier.padding(top = 4.dp).testTag("registration-set-up-team"),
                ) {
                    Icon(Icons.Default.Groups, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                    ButtonText(stringResource(Res.string.preg_team_missing_action), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/** The title of a list, with the bar of its color, as in the screen of the organizers. */
@Composable
private fun RegistrationSectionTitle(text: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.width(4.dp).height(20.dp).clip(MtsTheme.shapes.tag).background(color))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** Registration photo size: the same as the rows of the ranking and of the screen of the organizers. */
private val RegistrationPhotoSize = 36.dp

@Composable
private fun RegistrationLine(row: PublicRegistration, teamName: String?, isTeams: Boolean, isMe: Boolean, onEdit: (() -> Unit)? = null) {
    val content = if (isMe) Color.White else MaterialTheme.colorScheme.onSurface
    MtsCard(
        Modifier.entrance().fillMaxWidth(),
        style = MtsCardStyle.Flat,
        containerColor = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = content,
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = MtsTheme.spacing.md), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(row.position.toString(), style = MaterialTheme.typography.titleMedium.inTextFont(), textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 24.dp))
            PlayerPhoto(photoUrl = row.photoUrl, name = row.name, size = RegistrationPhotoSize.photoWithTextScale())
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountryFlag(code = row.country, width = 20.dp)
                    NameText(
                        if (isMe) stringResource(Res.string.preg_me, row.name) else row.name,
                        style = MaterialTheme.typography.bodyLarge.emphasized(),
                    )
                }
                val ema = if (row.emaPending) stringResource(Res.string.preg_ema_pending) else stringResource(Res.string.preg_ema, row.emaId)
                val details = listOfNotNull(ema, if (isTeams) teamName ?: stringResource(Res.string.preg_without_team) else null)
                MtsDotSeparatedText(
                    details.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isMe) content else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // The own line has the pencil of My registration.
            if (onEdit != null) {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("registration-line-edit")) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(Res.string.preg_manage), tint = content)
                }
            }
        }
    }
}
