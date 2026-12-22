package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRegistrations
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppTopBarButton
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.ListItemMotion
import com.etologic.mahjongtournamentsuite.presentation.components.LocalFabClearance
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsScrollbar
import com.etologic.mahjongtournamentsuite.presentation.components.NoDialogButtons
import com.etologic.mahjongtournamentsuite.presentation.components.ProvidePullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.PullToRefresh
import com.etologic.mahjongtournamentsuite.presentation.components.entrance
import com.etologic.mahjongtournamentsuite.presentation.components.scrollIndicators
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.holdingTitle
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.asString
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.delay
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.preg_account_without_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_contact_organization
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_ema_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_pending
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_place
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_done_waiting
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema_number_saved
import mahjongtournamentsuite.playerapp.generated.resources.preg_empty
import mahjongtournamentsuite.playerapp.generated.resources.preg_manage
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_places
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_action
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_detail
import mahjongtournamentsuite.playerapp.generated.resources.preg_team_missing_title
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedExtendedFloatingActionButton as ExtendedFloatingActionButton
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/** How often the list of registrations is read again while it is on screen. */
private const val REGISTRATIONS_REFRESH_MS = 60_000L

/**
 * The main action of the page of a tournament in registration, which the screen puts in its top bar on a wide screen
 * and in a floating button on a phone (Ernesto, 22-dic-2026): Register, I have no EMA number, or My registration. Null
 * [kind] while there is none, or while the own registration has not come yet, so a person with a place never sees
 * Register.
 */
@Stable
class RegistrationActionHolder {
    var kind by mutableStateOf<RegistrationRequest?>(null)
        internal set
    internal var onClick: () -> Unit = {}

    fun click() = onClick()
}

/**
 * A tournament before its draw, on one page without tabs (Ernesto, 22-dic-2026): a card with its information, folded,
 * and the list of the people, in the order in which they registered. Nothing private shows here: no email, no food
 * restrictions and no registration date. The main action goes in [action], for the screen to show.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
internal fun RegistrationPage(
    tournament: Tournament,
    action: RegistrationActionHolder,
    onSignIn: () -> Unit = {},
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    var list by remember(tournament.id) { mutableStateOf<TournamentRegistrations?>(null) }
    var own by remember(tournament.id) { mutableStateOf<OwnRegistration?>(null) }
    var ownLoaded by remember(tournament.id) { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var registering by remember { mutableStateOf(false) }
    var managing by remember { mutableStateOf(false) }
    var noEma by remember { mutableStateOf(false) }
    // A signed-in account with an EMA number has no use for "I have no EMA number" (Ernesto, 2-dic).
    var accountEma by remember { mutableStateOf<AccountEma?>(null) }
    LaunchedEffect(Unit) { accountEma = presenter.accountEma() }
    var emaNumber by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<UiText?>(null) }
    var filter by remember(tournament.id) { mutableStateOf(RegistrationListFilter()) }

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
            when (val result = presenter.loadOwn(tournament.id)) {
                is AppResult.Success -> own = result.value
                is AppResult.Failure -> Unit
            }
            ownLoaded = true
            pulled = false
            delay(REGISTRATIONS_REFRESH_MS)
        }
    }

    val current = list
    val settings = current?.settings ?: tournament.registration
    val open = settings?.isOpen == true
    val kind = accountEma?.takeIf { ownLoaded }?.let { registrationCall(own, open, it) }?.takeIf { it != RegistrationRequest.LIST }
    // The screen draws the button: it learns here what it says and what it does.
    SideEffect {
        action.kind = kind
        action.onClick = {
            when (kind) {
                RegistrationRequest.REGISTER -> registering = true
                RegistrationRequest.NO_EMA -> noEma = true
                RegistrationRequest.MANAGE -> managing = true
                RegistrationRequest.LIST, null -> Unit
            }
        }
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
    val shown = current?.let { filter.apply(it) }.orEmpty()
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().scrollIndicators(listState, scrollbar = MtsScrollbar.Overlay),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp + LocalFabClearance.current),
    ) {
        // One item for the top, so that the list does not keep its place on the card when the warning shows up.
        item(key = "top") {
            val mine = own
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // The team is missing: a big warning on top, with its button, so it cannot be missed.
                if (current?.isTeams == true && mine != null && mine.teamId == null && mine.status != RegistrationStatus.PENDING) {
                    TeamMissingCard(onSetUp = { managing = true })
                }
                RegistrationInfoCard(tournament, settings, mine) {
                    if (mine != null && mine.emaPending) {
                        Column(Modifier.padding(bottom = MtsTheme.spacing.md), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                            OwnEmaPending(mine, onEmaNumber = { emaNumber = true })
                        }
                    }
                    if (mine == null && open && accountEma != null) {
                        SecondaryRegistrationButtons(
                            tournament,
                            // The main button registers: a guest can still register without an EMA number.
                            noEma = if (kind == RegistrationRequest.REGISTER && accountEma == AccountEma.GUEST) ({ noEma = true }) else null,
                            // An account without an EMA number is linked by the organization: it can write to it.
                            withoutEma = kind == RegistrationRequest.NO_EMA,
                        )
                    }
                }
            }
        }
        if (current != null && current.registrations.isNotEmpty()) {
            item(key = "controls") { RegistrationListControls(current, filter, onChange = { filter = it }) }
        }
        if (current != null && current.registrations.isEmpty()) {
            item(key = "empty") { Text(stringResource(Res.string.preg_empty), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp)) }
        } else if (current != null && shown.isEmpty()) {
            item(key = "no-match") { NoRegistrationMatches() }
        }
        listOf(RegistrationStatus.CONFIRMED, RegistrationStatus.WAITING).forEach { status ->
            val rows = shown.filter { it.status == status }
            if (rows.isNotEmpty()) {
                item(key = "title-$status") { RegistrationSectionTitle(status, rows.size) }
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
    RegistrationDialogs(
        tournament = tournament,
        registering = registering,
        managing = managing,
        noEma = noEma,
        emaNumber = emaNumber,
        own = own,
        list = current,
        onSignIn = {
            presenter.signInAsked()
            registering = false
            onSignIn()
        },
        onClose = {
            registering = false
            managing = false
            noEma = false
            emaNumber = false
        },
        onDone = { message ->
            done = message
            reload++
        },
        onOwnChanged = { changed ->
            own = changed
            reload++
        },
        onCancelled = { mine ->
            managing = false
            own = null
            // The own row leaves the list at once; the fresh read that follows brings the places and the waiting list.
            list = current?.let { shownList -> shownList.copy(registrations = shownList.registrations.filterNot { it.emaId == mine.emaId }) }
            reload++
        },
    )
}

/**
 * Under the state, the ways to register besides the main button: "I have no EMA number" for a guest, and for an account
 * without an EMA number a word on why and the email of the organization.
 */
@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun SecondaryRegistrationButtons(tournament: Tournament, noEma: (() -> Unit)?, withoutEma: Boolean) {
    val contact = tournament.venue.contactEmail.takeIf { withoutEma && it.isNotBlank() }
    if (noEma == null && !withoutEma) return
    // No space under the buttons: their own touch area already keeps the separator in the middle (UX audit).
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (withoutEma) Text(stringResource(Res.string.preg_account_without_ema), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            noEma?.let { TextButton(onClick = it, modifier = Modifier.testTag("registration-no-ema")) { ButtonText(stringResource(Res.string.preg_no_ema)) } }
            contact?.let { email ->
                val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
                TextButton(onClick = { openEmail("mailto:$email") }, modifier = Modifier.testTag("registration-contact-organization")) {
                    ButtonText(stringResource(Res.string.preg_contact_organization))
                }
            }
        }
    }
}

/** The dialogs of the page: register, register without an EMA number, the own registration and the own EMA number. */
@Composable
private fun RegistrationDialogs(
    tournament: Tournament,
    registering: Boolean,
    managing: Boolean,
    noEma: Boolean,
    emaNumber: Boolean,
    own: OwnRegistration?,
    list: TournamentRegistrations?,
    onSignIn: () -> Unit,
    onClose: () -> Unit,
    onDone: (UiText) -> Unit,
    onOwnChanged: (OwnRegistration) -> Unit,
    onCancelled: (OwnRegistration) -> Unit,
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val settings = list?.settings ?: tournament.registration
    fun placeText(status: RegistrationStatus, position: Int?, emailHint: String) = when (status) {
        RegistrationStatus.PENDING -> UiText.of(Res.string.preg_done_pending, emailHint)
        RegistrationStatus.WAITING -> UiText.of(Res.string.preg_done_waiting, position ?: 0)
        RegistrationStatus.CONFIRMED -> UiText.of(Res.string.preg_done_place, position ?: 0)
    }
    if (registering) {
        RegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                onClose()
                onDone(placeText(result.status, result.position, result.emailHint))
            },
            onSignIn = onSignIn,
            onDismiss = onClose,
        )
    }
    if (managing) {
        own?.let { mine ->
            ManageRegistrationDialog(
                tournament = tournament,
                settings = settings,
                own = mine,
                list = list,
                onChanged = onOwnChanged,
                onCancelled = { onCancelled(mine) },
                onDismiss = onClose,
            )
        }
    }
    if (noEma) {
        NoEmaRegisterDialog(
            tournament = tournament,
            settings = settings,
            onDone = { result ->
                onClose()
                onDone(UiText.Joined(listOf(placeText(result.status, result.position, result.emailHint), UiText.of(Res.string.preg_done_ema_pending)), "\n\n"))
            },
            onDismiss = onClose,
        )
    }
    if (emaNumber) {
        OwnEmaNumberDialog(
            loadRegistry = { (presenter.loadRegistry() as? AppResult.Success)?.value.orEmpty() },
            onSave = { emaId ->
                when (val result = presenter.setOwnEmaNumber(tournament.id, emaId)) {
                    is AppResult.Success -> {
                        onClose()
                        onOwnChanged(result.value)
                        onDone(UiText.of(Res.string.preg_ema_number_saved))
                        null
                    }
                    is AppResult.Failure -> result.error.toUiText()
                }
            },
            onDismiss = onClose,
        )
    }
}

/** The words and the icon of the main action of the page. */
@Composable
private fun registrationActionLabel(kind: RegistrationRequest): Pair<String, ImageVector> = when (kind) {
    RegistrationRequest.MANAGE -> stringResource(Res.string.preg_manage) to Icons.Default.Edit
    RegistrationRequest.NO_EMA -> stringResource(Res.string.preg_no_ema) to Icons.Default.HowToReg
    RegistrationRequest.REGISTER, RegistrationRequest.LIST -> stringResource(Res.string.preg_register) to Icons.Default.HowToReg
}

/** The test tag of the main action of the page, in the top bar or in the floating button. */
const val REGISTRATION_ACTION_TAG = "registration-action"

/** The main action in the top bar of a wide screen: pink, as Save (Ernesto, 22-dic-2026). */
@Composable
internal fun RegistrationActionTopBarButton(kind: RegistrationRequest, onClick: () -> Unit) {
    val (label, icon) = registrationActionLabel(kind)
    AppTopBarButton(
        text = label,
        icon = icon,
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.tertiary,
        textColor = MaterialTheme.colorScheme.onTertiary,
        modifier = Modifier.testTag(REGISTRATION_ACTION_TAG),
    )
}

/** The main action in a pink floating button on a phone. */
@Composable
internal fun RegistrationActionFab(kind: RegistrationRequest, onClick: () -> Unit) {
    val (label, icon) = registrationActionLabel(kind)
    ExtendedFloatingActionButton(
        onClick = onClick,
        modifier = Modifier.testTag(REGISTRATION_ACTION_TAG),
        containerColor = MaterialTheme.colorScheme.tertiary,
        contentColor = MaterialTheme.colorScheme.onTertiary,
    ) {
        Icon(icon, contentDescription = null)
        Spacer(Modifier.width(MtsTheme.spacing.sm))
        ButtonText(label)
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
