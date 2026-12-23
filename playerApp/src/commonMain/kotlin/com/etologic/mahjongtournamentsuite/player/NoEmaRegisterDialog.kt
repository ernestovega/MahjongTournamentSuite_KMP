package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.NoEmaRegistrationRequest
import com.etologic.mahjongtournamentsuite.domain.model.RegisterResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.AlertDialog
import com.etologic.mahjongtournamentsuite.presentation.components.AppErrorDialog
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonText
import com.etologic.mahjongtournamentsuite.presentation.components.ButtonsInContent
import com.etologic.mahjongtournamentsuite.presentation.components.ClosableDialogTitle
import com.etologic.mahjongtournamentsuite.presentation.components.CountrySelectField
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCard
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardDefaults
import com.etologic.mahjongtournamentsuite.presentation.components.MtsCardStyle
import com.etologic.mahjongtournamentsuite.presentation.components.MtsDialogScrollButtons
import com.etologic.mahjongtournamentsuite.presentation.components.MtsSectionDivider
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasEndLine
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationFieldTitle
import com.etologic.mahjongtournamentsuite.presentation.components.dialogVerticalScroll
import com.etologic.mahjongtournamentsuite.presentation.telemetry.TrackedDialog
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.emphasized
import com.etologic.mahjongtournamentsuite.presentation.theme.withTextScale
import com.etologic.mahjongtournamentsuite.presentation.util.UiText
import com.etologic.mahjongtournamentsuite.presentation.util.formatLocalizedDate
import com.etologic.mahjongtournamentsuite.presentation.util.toUiText
import kotlinx.coroutines.launch
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.preg_email
import mahjongtournamentsuite.playerapp.generated.resources.preg_email_account
import mahjongtournamentsuite.playerapp.generated.resources.preg_email_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_name
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_country
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_info
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_deadline
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_deadline_open
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_other_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_no_ema_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_register
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import com.etologic.mahjongtournamentsuite.presentation.components.DebouncedButton as Button

/**
 * A person without an EMA number registers with the number pending (Ernesto, 2026-12-01): the same form as a
 * registration, with the name and the country in place of the EMA number. Only the federation of its country registers
 * it at the EMA: the person reads that it asks for it privately, gives the federation what it asks for, and writes the
 * number in its registration. The app asks for no national ID, address, phone or photo (Ernesto, 2026-12-02). See
 * docs/registrations.md, "Without an EMA number".
 */
@Composable
internal fun NoEmaRegisterDialog(tournament: Tournament, settings: RegistrationSettings?, onDone: (RegisterResult) -> Unit, onDismiss: () -> Unit) {
    val presenter = koinInject<PlayerRegistrationPresenter>()
    val scope = rememberCoroutineScope()
    var accountEmail by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var country by remember { mutableStateOf<String?>(null) }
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
        accountEmail = presenter.accountEmail()
        // A signed-in account starts with the food restrictions of its profile: the person consented to them already.
        if (accountEmail != null) {
            presenter.profileFood()?.takeIf { it.isNotBlank() && food.isBlank() }?.let {
                food = it
                profileFood = it
                consent = true
            }
        }
    }
    error?.let { AppErrorDialog(it, onDismiss = { error = null }) }
    val chosen = country
    askFoodScope.Show()
    TrackedDialog("NoEmaRegister") {
        AlertDialog(
            onDismissRequest = { if (!busy) onDismiss() },
            // How the registration without an EMA number works is in the info icon of the title (Ernesto, 14-dic-2026).
            title = {
                ClosableDialogTitle(
                    stringResource(Res.string.preg_no_ema_title),
                    onClose = onDismiss,
                    subtitle = tournament.name,
                    info = stringResource(Res.string.preg_no_ema_info),
                    enabled = !busy,
                )
            },
            text = {
                Column(Modifier.dialogVerticalScroll(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    RegistrationFieldTitle(stringResource(Res.string.preg_name))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(80) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-name"),
                    )
                    RegistrationFieldTitle(stringResource(Res.string.preg_no_ema_country))
                    CountrySelectField(
                        selectedCode = country,
                        onCountrySelected = { country = it },
                        label = stringResource(Res.string.preg_no_ema_country),
                        required = true,
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-country"),
                    )
                    // With a session the email is the one of the account, already filled in: the server uses it.
                    val ownEmail = accountEmail
                    RegistrationFieldTitle(
                        stringResource(Res.string.preg_email),
                        info = stringResource(if (ownEmail != null) Res.string.preg_email_account else Res.string.preg_email_hint),
                    )
                    OutlinedTextField(
                        value = ownEmail ?: email,
                        onValueChange = { if (ownEmail == null) email = it.trim() },
                        readOnly = ownEmail != null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("no-ema-email"),
                    )
                    FederationNotice(settings?.closesOn)
                    if (fields.isNotEmpty()) {
                        // 16 dp on each side with the spacing of the column, like the lines after the questions (Ernesto, 23-dic-2026).
                        MtsSectionDivider(Modifier.padding(vertical = MtsTheme.spacing.sm))
                        RegistrationExtrasForm(fields, extras, { extras = it }, settings?.currency.orEmpty(), enabled = !busy)
                    }
                    // Food restrictions is one more question: a plain line apart from the last one (Ernesto, 14-dic-2026).
                    RegistrationExtrasEndLine(fields, extras)
                    FoodFields(food, { food = it }, consent, { consent = it }, toProfile = accountEmail != null)
                    if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras)
                    MtsDialogScrollButtons {
                        Button(
                            enabled = !busy &&
                                name.trim().length >= 2 &&
                                chosen != null &&
                                (accountEmail != null || email.contains('@')) &&
                                (food.isBlank() || consent) &&
                                RegistrationExtras.firstMissing(fields, extras) == null,
                            onClick = {
                                val code = chosen ?: return@Button
                                busy = true
                                val changed = accountEmail != null && food.trim() != profileFood.trim()
                                askFoodScope.ask(food, changed, cancel = { busy = false }) { where ->
                                    scope.launch {
                                        val request = NoEmaRegistrationRequest(
                                            name = name,
                                            country = code,
                                            email = accountEmail ?: email,
                                            foodRestrictions = food,
                                            consent = consent,
                                            extras = RegistrationExtras.clean(fields, extras),
                                            saveFoodToProfile = where.profile,
                                        )
                                        when (val result = presenter.registerWithoutEma(tournament.id, request)) {
                                            is AppResult.Success -> {
                                                presenter.copyFood(food, consent, where.tournaments)
                                                onDone(result.value)
                                            }
                                            is AppResult.Failure -> error = result.error.toUiText()
                                        }
                                        busy = false
                                    }
                                }
                            },
                            modifier = Modifier.testTag("no-ema-submit"),
                        ) { ButtonText(stringResource(Res.string.preg_register)) }
                    }
                }
            },
            confirmButton = ButtonsInContent,
        )
    }
}

/**
 * Only the federation of the country of the person registers it at the EMA: the person asks for it privately and
 * writes the number in its registration. At the close the organization decides whether it keeps the place.
 */
@Composable
private fun FederationNotice(closesOn: String?) {
    val deadline = if (closesOn != null) {
        stringResource(Res.string.preg_no_ema_other_deadline, formatLocalizedDate(closesOn))
    } else {
        stringResource(Res.string.preg_no_ema_other_deadline_open)
    }
    NoEmaNotice(
        title = stringResource(Res.string.preg_no_ema_other_title),
        text = "${stringResource(Res.string.preg_no_ema_other)}\n$deadline",
        color = MtsTheme.colors.warning,
        modifier = Modifier.testTag("no-ema-federation"),
    )
}

/** A notice of the dialog: a title with an icon in [color], and its text, on a card with a border of that color. */
@Composable
private fun NoEmaNotice(title: String, text: String, color: Color, modifier: Modifier = Modifier) {
    MtsCard(
        modifier.fillMaxWidth(),
        style = MtsCardStyle.Flat,
        border = MtsCardDefaults.accentBorder(color),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xs)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = color, modifier = Modifier.size(20.dp.withTextScale()))
                Text(title, style = MaterialTheme.typography.titleSmall.emphasized(), color = color)
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
