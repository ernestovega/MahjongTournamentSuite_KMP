package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MAX_FOOD_RESTRICTIONS_LENGTH
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.RegisterRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.displayName
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryLink
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppLoadingCompact
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CountryFlag
import com.etologic.mahjongtournamentsuite.presentation.components.EmaPlayerSearchField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCheckboxRow
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogText
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.PickedEmaPlayerRow
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasEndLine
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationFieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.components.tabMovesFocus
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.telemetry.rememberOpenLink
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.action_cancel
import mahjongtournamentsuite.playerapp.generated.resources.field_search
import mahjongtournamentsuite.playerapp.generated.resources.preg_confirm
import mahjongtournamentsuite.playerapp.generated.resources.preg_consent
import mahjongtournamentsuite.playerapp.generated.resources.preg_consent_profile
import mahjongtournamentsuite.playerapp.generated.resources.preg_contact_organization
import mahjongtournamentsuite.playerapp.generated.resources.preg_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_email
import mahjongtournamentsuite.playerapp.generated.resources.preg_email_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_food
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint_profile
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account_forgot
import mahjongtournamentsuite.playerapp.generated.resources.preg_has_account_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_matches
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_check
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_register_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_search_ema
import mahjongtournamentsuite.playerapp.generated.resources.preg_search_ema_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_sign_in
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedTextButton as TextButton

/**
 * The registration.
 * - With an account that has an EMA number the person sees its data (name, EMA number, email, and its saved food
 *   restrictions), changes what it needs, and confirms: nothing to fill in.
 * - Without one, the person picks its EMA number and writes an email, which gets a link to confirm. When an account
 *   owns the picked EMA number, the form asks to sign in instead (Ernesto, 1-dic): the data is in the account, and
 *   nobody registers another person. It never shows anything of that account, such as its email.
 */
@Composable
internal fun RegisterDialog(
    tournament: Tournament,
    settings: RegistrationSettings?,
    onDone: (RegisterResult) -> Unit,
    onSignIn: () -> Unit,
    onDismiss: () -> Unit,
    /** Opens the registration without an EMA number, for a guest who has none (Ernesto, 22-dic-2026: only in the form). */
    onNoEma: (() -> Unit)? = null,
) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var registry by remember { mutableStateOf<List<Player>>(emptyList()) }
    var me by remember { mutableStateOf<Player?>(null) }
    var myEmail by remember { mutableStateOf<String?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf<Player?>(null) }
    // The EMA numbers that an account owns, as the server told them: the form asks to sign in for them.
    var withAccount by remember { mutableStateOf(emptySet<String>()) }
    var checking by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var food by remember { mutableStateOf("") }
    // What the profile of the signed-in account says: a different text asks where the change goes.
    var profileFood by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    val askFoodScope = rememberFoodScopeAsk(tournament.id)
    val fields = settings?.extras.orEmpty()
    var extras by remember { mutableStateOf(RegistrationExtras.defaults(fields)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<UiText?>(null) }
    LaunchedEffect(Unit) {
        val players = (presenter.loadRegistry() as? AppResult.Success)?.value.orEmpty()
        registry = players
        val signedIn = presenter.loadMe(players)
        if (signedIn != null) {
            myEmail = presenter.loadMyEmail()
            // The food restrictions of the profile of the account: the person consented to them already.
            (presenter.loadAccount(tournament.id, signedIn.emaId) as? AppResult.Success)?.value?.foodRestrictions?.takeIf { it.isNotBlank() }?.let {
                food = it
                profileFood = it
                consent = true
            }
        }
        me = signedIn
        loaded = true
    }
    LaunchedEffect(picked) {
        val chosen = picked ?: return@LaunchedEffect
        if (me != null || chosen.emaId in withAccount) return@LaunchedEffect
        checking = true
        // Without an answer the form goes on: the server refuses the registration all the same.
        (presenter.loadAccount(tournament.id, chosen.emaId) as? AppResult.Success)?.value?.let { if (it.hasAccount) withAccount = withAccount + chosen.emaId }
        checking = false
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    val person = me ?: picked
    val signInNeeded = me == null && picked?.let { it.emaId in withAccount } == true
    askFoodScope.Show()
    TrackedDialog("Register") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            // How to register is in the info icon of the title (Ernesto, 14-dic-2026: no explanatory text on screen).
            title = {
                ClosableDialogTitle(
                    stringResource(Res.string.preg_register_title),
                    onClose = onDismiss,
                    subtitle = tournament.name,
                    info = stringResource(Res.string.preg_register_info),
                    enabled = !busy,
                )
            },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // The first load shows the logo with a progress. A check or a save shows the bar.
                    if (!loaded) {
                        AppLoadingCompact()
                    } else if (busy || checking) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    val signedInPerson = me
                    if (signedInPerson != null) {
                        MtsDialogText(stringResource(Res.string.preg_register_check))
                        OwnDataCard(signedInPerson, myEmail)
                    } else if (loaded) {
                        val chosen = picked
                        if (chosen != null) {
                            PickedEmaPlayerRow(chosen.emaId, chosen) {
                                TextButton(onClick = { picked = null }, enabled = !busy, modifier = Modifier.testTag("registration-unpick")) { ButtonText(stringResource(Res.string.action_cancel)) }
                            }
                        } else {
                            // What the search finds: "Search" alone said nothing (Ernesto, 22-dic-2026).
                            RegistrationFieldTitle(stringResource(Res.string.preg_search_ema), info = stringResource(Res.string.preg_search_ema_info))
                            EmaPlayerSearchField(
                                query = query,
                                onQueryChange = { query = it },
                                players = registry,
                                onPick = { picked = it },
                                noMatchesText = stringResource(Res.string.preg_no_matches),
                                placeholder = stringResource(Res.string.field_search),
                                fieldTag = "registration-ema-search",
                                modifier = Modifier.fillMaxWidth(),
                            )
                            onNoEma?.let {
                                TextButton(onClick = it, enabled = !busy, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("registration-no-ema")) {
                                    ButtonText(stringResource(Res.string.preg_no_ema))
                                }
                            }
                        }
                        if (chosen != null && signInNeeded) {
                            SignInNeededCard(chosen, tournament.venue.contactEmail)
                        } else {
                            RegistrationFieldTitle(stringResource(Res.string.preg_email), info = stringResource(Res.string.preg_email_hint))
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it.trim() },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("registration-email"),
                            )
                        }
                    }
                    if (loaded && !signInNeeded) {
                        if (fields.isNotEmpty()) {
                            // 16 dp on each side with the spacing of the column, like the lines after the questions (Ernesto, 23-dic-2026).
                            MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.sm))
                            RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), enabled = !busy)
                        }
                        // Food restrictions is one more question: a plain line apart from the last one (Ernesto, 14-dic-2026).
                        RegistrationExtrasEndLine(fields, extras)
                        FoodFields(food, { food = it }, consent, { consent = it }, toProfile = me != null)
                        if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    }
                    MtsDialogScrollButtons {
                        if (signInNeeded) {
                            Button(onClick = onSignIn, modifier = Modifier.testTag("registration-sign-in")) { ButtonText(stringResource(Res.string.preg_sign_in)) }
                        } else {
                            Button(
                                enabled = !busy &&
                                    !checking &&
                                    person != null &&
                                    (me != null || email.contains('@')) &&
                                    (food.isBlank() || consent) &&
                                    RegistrationExtras.firstMissing(fields, extras) == null,
                                onClick = {
                                    val chosen = person ?: return@Button
                                    busy = true
                                    askFoodScope.ask(food, changed = me != null && food.trim() != profileFood.trim(), cancel = { busy = false }) { where ->
                                        scope.launch {
                                            val request = RegisterRequest(chosen.emaId, email, food, consent, RegistrationExtras.clean(fields, extras), saveFoodToProfile = where.profile)
                                            when (val result = presenter.register(tournament.id, request)) {
                                                is AppResult.Success -> {
                                                    presenter.copyFood(food, consent, where.tournaments)
                                                    onDone(result.value)
                                                }
                                                is AppResult.Failure -> {
                                                    val refusal = result.error as? AppError.Registration
                                                    // The account showed up after the check: the form asks to sign in, with no error.
                                                    if (refusal?.code == RegistrationErrorCode.SIGN_IN_REQUIRED && me == null) {
                                                        withAccount = withAccount + chosen.emaId
                                                    } else {
                                                        error = result.error.toUiText()
                                                    }
                                                }
                                            }
                                            busy = false
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("registration-submit"),
                            ) { ButtonText(stringResource(if (me != null) Res.string.preg_confirm else Res.string.preg_register)) }
                        }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/** The data of the signed-in person that the registration takes from its account. It changes in the profile. */
@Composable
private fun OwnDataCard(person: Player, email: String?) {
    MtsCard(Modifier.fillMaxWidth().testTag("registration-own-data"), style = MtsCardStyle.Flat) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (person.country.isNotBlank()) CountryFlag(code = person.country, width = 20.dp)
                Text(person.displayName.ifBlank { person.emaId }, style = LocalTextStyle.current.emphasized(), modifier = Modifier.weight(1f))
            }
            Text(stringResource(Res.string.preg_ema, person.emaId), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // The app font has no @ sign, so the email uses the system font.
            if (!email.isNullOrBlank()) Text(email, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Default, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The picked EMA number has an account: the person signs in to register. If it does not remember the account, it
 * changes the password from the sign-in screen, or writes to the organization. Nothing of the account shows here.
 */
@Composable
private fun SignInNeededCard(person: Player, contactEmail: String) {
    val openEmail = rememberOpenLink(TelemetryLink.ORGANIZER_EMAIL)
    MtsCard(
        Modifier.fillMaxWidth().testTag("registration-sign-in-needed"),
        style = MtsCardStyle.Flat,
        border = MtsCardDefaults.accentBorder(MtsTheme.colors.link),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = MtsTheme.colors.link)
                Text(
                    stringResource(Res.string.preg_has_account_title, person.displayName.ifBlank { person.emaId }),
                    style = MaterialTheme.typography.titleSmall.emphasized(),
                    modifier = Modifier.weight(1f),
                )
            }
            Text(stringResource(Res.string.preg_has_account), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(Res.string.preg_has_account_forgot), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (contactEmail.isNotBlank()) {
                TextButton(onClick = { openEmail("mailto:$contactEmail") }, modifier = Modifier.testTag("registration-contact")) {
                    Icon(Icons.Default.Email, contentDescription = null, Modifier.size(18.dp.withTextScale()))
                    ButtonText(stringResource(Res.string.preg_contact_organization), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/**
 * The private field of the food restrictions, with the consent that it needs. Only the organizers see it. With an
 * account ([toProfile]) it says that the profile keeps it for the next registrations, and the consent covers that
 * too (Ernesto, 2026-12-02 and 2026-12-18).
 */
@Composable
internal fun FoodFields(food: String, onFood: (String) -> Unit, consent: Boolean, onConsent: (Boolean) -> Unit, toProfile: Boolean = false) {
    RegistrationFieldTitle(
        stringResource(Res.string.preg_food),
        info = stringResource(if (toProfile) Res.string.preg_food_hint_profile else Res.string.preg_food_hint),
    )
    OutlinedTextField(
        value = food,
        onValueChange = { onFood(it.take(MAX_FOOD_RESTRICTIONS_LENGTH)) },
        modifier = Modifier.fillMaxWidth().testTag("registration-food").tabMovesFocus(),
    )
    if (food.isNotBlank()) {
        MtsCheckboxRow(
            text = stringResource(if (toProfile) Res.string.preg_consent_profile else Res.string.preg_consent),
            checked = consent,
            onCheckedChange = onConsent,
            modifier = Modifier.testTag("registration-consent"),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
