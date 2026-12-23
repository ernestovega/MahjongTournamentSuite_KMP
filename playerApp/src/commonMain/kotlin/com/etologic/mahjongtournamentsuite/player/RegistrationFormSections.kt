package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import mahjongtournamentsuite.playerapp.generated.resources.preg_section_required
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

/**
 * The first section: all and only the required data (Ernesto, 23-dic-2026), so no field needs a star. Who registers
 * (the EMA number or the name and country, and the email) and then the required questions, if any.
 */
@Composable
internal fun registrationPersonSection(info: String?, content: @Composable () -> Unit) = TournamentFormSection(
    key = REGISTRATION_SECTION_PERSON,
    title = stringResource(Res.string.preg_section_required),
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
    val optional = fields.any { !it.required }
    if (!optional && RegistrationExtras.totalCents(settings?.feeCents, fields, extras) == null) return null
    return TournamentFormSection(
        key = REGISTRATION_SECTION_FEE,
        title = stringResource(Res.string.preg_fee_title),
        icon = Icons.Default.Payments,
        content = {
            // One child, so the section draws no line over the total: a line next to a text field looked wrong; more
            // room instead (Ernesto, 23-dic-2026).
            Column(verticalArrangement = Arrangement.spacedBy(MtsTheme.spacing.xl)) {
                // The optional questions: the required ones are in the first section.
                if (optional) {
                    RegistrationExtrasForm(
                        fields,
                        extras,
                        onExtras,
                        settings?.currency.orEmpty(),
                        lockedIds = lockedIds,
                        enabled = enabled,
                        titledDividers = true,
                        only = { !it.required },
                    )
                }
                if (settings != null) RegistrationExtrasTotal(settings.feeCents, settings.currency, fields, extras, line = false)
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

/** The required questions, under the data of the person in the first section, a gap apart like its fields. */
@Composable
internal fun RequiredQuestions(
    settings: RegistrationSettings?,
    fields: List<RegistrationExtra>,
    extras: Map<String, RegistrationExtraAnswer>,
    onExtras: (Map<String, RegistrationExtraAnswer>) -> Unit,
    enabled: Boolean,
    lockedIds: Set<String> = emptySet(),
    first: Boolean = false,
) {
    if (RegistrationExtras.visible(fields, extras).none { it.required }) return
    RegistrationExtrasForm(
        fields,
        extras,
        onExtras,
        settings?.currency.orEmpty(),
        modifier = if (first) Modifier else Modifier.padding(top = MtsTheme.spacing.lg),
        lockedIds = lockedIds,
        enabled = enabled,
        titledDividers = true,
        only = { it.required },
    )
}

/** In My registration, which has no data of the person to change: the first section with the required questions. */
@Composable
internal fun registrationRequiredSection(
    settings: RegistrationSettings?,
    fields: List<RegistrationExtra>,
    extras: Map<String, RegistrationExtraAnswer>,
    onExtras: (Map<String, RegistrationExtraAnswer>) -> Unit,
    enabled: Boolean,
    lockedIds: Set<String> = emptySet(),
): TournamentFormSection? {
    if (RegistrationExtras.visible(fields, extras).none { it.required }) return null
    return registrationPersonSection(info = null) {
        RequiredQuestions(settings, fields, extras, onExtras, enabled, lockedIds, first = true)
    }
}
