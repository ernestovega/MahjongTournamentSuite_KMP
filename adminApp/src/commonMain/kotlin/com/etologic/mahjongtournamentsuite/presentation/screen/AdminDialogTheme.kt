package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme

/**
 * The colors of the admin app (the green of the suite) for the dialogs of the screens that the venue projects, the Timer and the standalone
 * ranking. Those screens wear the color of the main organizer ([MtsBrandTheme][com.etologic.mahjongtournamentsuite.presentation.theme.MtsBrandTheme]),
 * but their dialogs are tools of the organizer, like the rest of the admin app, so they keep its colors (Ernesto,
 * 2026-11-29: the buttons of "Stop the round?" came out in the blue of an organizer). It keeps the light or dark theme
 * of the screen.
 */
@Composable
internal fun AdminDialogTheme(content: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    MtsTheme(useDarkTheme = dark, adminApp = true, content = content)
}
