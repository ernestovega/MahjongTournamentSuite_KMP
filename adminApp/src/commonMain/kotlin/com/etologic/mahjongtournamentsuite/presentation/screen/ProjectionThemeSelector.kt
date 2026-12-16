package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeSelector

/**
 * The theme of a projection (the ranking, the Timer), not of the control screen that shows it: [dark] null follows the
 * system of the projecting computer. The usual theme selector, fed by the setting of the projection.
 */
@Composable
internal fun ProjectionThemeSelector(dark: Boolean?, onDarkChange: (Boolean?) -> Unit) {
    val preference = when (dark) {
        null -> ThemePreference.System
        false -> ThemePreference.Light
        true -> ThemePreference.Dark
    }
    val select: (ThemePreference) -> Unit = { option ->
        onDarkChange(
            when (option) {
                ThemePreference.System -> null
                ThemePreference.Light -> false
                ThemePreference.Dark -> true
            },
        )
    }
    CompositionLocalProvider(
        LocalThemeController provides ThemeController(
            preference = preference,
            isDarkTheme = dark == true,
            onTogglePreference = { select(preference.next()) },
            onSelectPreference = select,
        ),
    ) {
        ThemeSelector()
    }
}
