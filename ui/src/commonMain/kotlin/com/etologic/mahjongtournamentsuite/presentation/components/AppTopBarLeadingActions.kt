package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.presentation.theme.icon
import com.etologic.mahjongtournamentsuite.presentation.theme.label
import mahjongtournamentsuite.ui.generated.resources.Res
import mahjongtournamentsuite.ui.generated.resources.top_bar_activity
import mahjongtournamentsuite.ui.generated.resources.top_bar_app_users
import mahjongtournamentsuite.ui.generated.resources.top_bar_ranking
import mahjongtournamentsuite.ui.generated.resources.top_bar_timer
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppTopBarLeadingActions(
    showThemeToggle: Boolean = false,
    onTimer: (() -> Unit)? = null,
    /** The text of the Timer button, when it is not "Timer", such as "Timer Control" (Ernesto, 2026-11-30). */
    timerLabel: String? = null,
    onRanking: (() -> Unit)? = null,
    /** The text of the ranking button, when it is not "Ranking", such as "Ranking Control" (Ernesto, 2026-11-30). */
    rankingLabel: String? = null,
    /** The DEV button with the tools for development ([DevMenuButton]). Only for administrators. */
    devMenu: DevMenuActions? = null,
    /** Who wrote what and when, as its own button. Only for administrators. */
    onActivity: (() -> Unit)? = null,
    onAppUsers: (() -> Unit)? = null,
    timerFocusRequester: FocusRequester? = null,
    rankingFocusRequester: FocusRequester? = null,
    usersFocusRequester: FocusRequester? = null,
    /** The other application of the suite, for admins and editors. Null hides the button. */
    switchTo: SuiteApp? = null,
) {
    TopBarButtonsLayout {
        switchTo?.let { SuiteAppSwitchButton(it) }
        onAppUsers?.let { AppTopBarButton(stringResource(Res.string.top_bar_app_users), Icons.Default.Person, it, usersFocusRequester) }
        if (showThemeToggle) {
            ThemeModeToggleButton()
        }
        onActivity?.let { AppTopBarButton(stringResource(Res.string.top_bar_activity), Icons.Default.History, it) }
        devMenu?.let { DevMenuButton(it) }
        onTimer?.let { AppTopBarButton(timerLabel ?: stringResource(Res.string.top_bar_timer), Icons.Default.AccessTime, it, timerFocusRequester) }
        onRanking?.let { AppTopBarButton(rankingLabel ?: stringResource(Res.string.top_bar_ranking), Icons.Default.Leaderboard, it, rankingFocusRequester) }
    }
}

/**
 * The Timer as the first button at the right of the top bar, before the buttons of the screen, as in the list of
 * tournaments. On a phone it goes first in the three-dots menu.
 */
@Composable
fun AppTopBarTimerAction(label: String? = null, onTimer: () -> Unit) {
    TopBarButtonsLayout {
        AppTopBarButton(label ?: stringResource(Res.string.top_bar_timer), Icons.Default.AccessTime, onTimer)
    }
}

@Composable
private fun ThemeModeToggleButton() {
    val themeController = LocalThemeController.current
    val label = themeController.preference.label

    AppTopBarButton(
        text = label,
        icon = themeController.preference.icon,
        onClick = themeController.onTogglePreference,
    )
}

@Preview(device = Devices.DESKTOP)
@Composable
private fun AppTopBarLeadingActionsPreview() {
    val themeController = ThemeController(
        preference = ThemePreference.Light,
        isDarkTheme = false,
        onTogglePreference = {},
    )

    CompositionLocalProvider(LocalThemeController provides themeController) {
        MtsTheme(useDarkTheme = false) {
            AppTopBarLeadingActions(
                showThemeToggle = true,
                onTimer = {},
                onRanking = {},
            )
        }
    }
}
