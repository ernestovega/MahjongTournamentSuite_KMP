package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.runtime.Composable
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtras
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasForm
import com.etologic.mahjongtournamentsuite.presentation.components.RegistrationExtrasTotal
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentFormSection
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.preg_fee_title
import mahjongtournamentsuite.playerapp.generated.resources.preg_food
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint
import mahjongtournamentsuite.playerapp.generated.resources.preg_food_hint_profile
import mahjongtournamentsuite.playerapp.generated.resources.preg_section_you
import org.jetbrains.compose.resources.stringResource

/*
 * The registration forms are screens with their fields in sections, an index at the side in a wide window and the
 * main button pink in the top bar, like the forms of a new tournament or organization (Ernesto, 23-dic-2026: the
 * dialog was too tight).
 */

/** The keys of the sections of the registration forms, for the index and the tests. */
internal const val REGISTRATION_SECTION_PERSON = "registration-person"
internal const val REGISTRATION_SECTION_FEE = "registration-fee"
internal const val REGISTRATION_SECTION_FOOD = "registration-food"
internal const val REGISTRATION_SECTION_TEAM = "registration-team"

/** Who registers: the EMA number or the name, and the email. Each item is parted from the next by a line. */
@Composable
internal fun registrationPersonSection(info: String?, content: @Composable () -> Unit) = TournamentFormSection(
    key = REGISTRATION_SECTION_PERSON,
    title = stringResource(Res.string.preg_section_you),
    icon = Icons.Default.Person,
    info = info,
    content = { content() },
)

/**
 * The fee: the extra options with their prices and the total under them. Nothing without options and without a
 * fee.
 */
@Composable
internal fun registrationFeeSection(
    settings: RegistrationSettings?,
    fields: List<RegistrationExtra>,
    extras: Map<String, RegistrationExtraAnswer>,
    onExtras: (Map<String, RegistrationExtraAnswer>) -> Unit,
    enabled: Boolean,
    lockedIds: Set<String> = emptySet(),
): TournamentFormSection? {
    if (fields.isEmpty() && RegistrationExtras.totalCents(settings?.feeCents, fields, extras) == null) return null
    return TournamentFormSection(
        key = REGISTRATION_SECTION_FEE,
        title = stringResource(Res.string.preg_fee_title),
        icon = Icons.Default.Payments,
        content = {
            if (fields.isNotEmpty()) {
                RegistrationExtrasForm(fields, extras, onExtras, settings?.currency.orEmpty(), lockedIds = lockedIds, enabled = enabled, titledDividers = true)
            }
            // A child of its own, so the line of the section parts it from the last question.
            if (settings != null) {
                Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
                    RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras, line = false)
                }
            }
        },
    )
}

/** The private food restrictions and their consent. What they are for is in the info icon of the section. */
@Composable
internal fun registrationFoodSection(
    food: String,
    onFood: (String) -> Unit,
    consent: Boolean,
    onConsent: (Boolean) -> Unit,
    toProfile: Boolean,
) = TournamentFormSection(
    key = REGISTRATION_SECTION_FOOD,
    title = stringResource(Res.string.preg_food),
    icon = Icons.Default.Restaurant,
    info = stringResource(if (toProfile) Res.string.preg_food_hint_profile else Res.string.preg_food_hint),
    content = {
        Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.sm)) {
            FoodFields(food, onFood, consent, onConsent, toProfile = toProfile, showTitle = false)
        }
    },
)
