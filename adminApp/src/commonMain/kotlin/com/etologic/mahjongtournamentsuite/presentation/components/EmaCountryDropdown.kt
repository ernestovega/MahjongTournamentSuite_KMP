package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.host_country
import org.jetbrains.compose.resources.stringResource

/** The two-letter code of the flag of a country, from its two-letter or three-letter code. */
fun emaCountryFlagCode(code: String): String? = normalizedFlagCountryCode(code)

/** [CountrySelectField] of the management app, whose label is the host country unless a [label] is given. */
@Composable
fun EmaCountryDropdown(
    selectedCode: String?,
    onCountrySelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    enabled: Boolean = true,
    isError: Boolean = false,
    errorMessage: String? = null,
    label: String = stringResource(Res.string.host_country),
    required: Boolean = false,
    twoLetterCodes: Boolean = false,
    allowNoCountry: Boolean = false,
    allowedCountries: Set<String>? = null,
    allowRegions: Boolean = false,
) = CountrySelectField(
    selectedCode = selectedCode,
    onCountrySelected = onCountrySelected,
    modifier = modifier,
    focusRequester = focusRequester,
    enabled = enabled,
    isError = isError,
    errorMessage = errorMessage,
    label = label,
    required = required,
    twoLetterCodes = twoLetterCodes,
    allowNoCountry = allowNoCountry,
    allowedCountries = allowedCountries,
    allowRegions = allowRegions,
)
