package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.etologic.mahjongtournamentsuite.domain.model.Tournament

/**
 * The page of a tournament in registration with its main action under it, as the screen shows it in a floating button.
 * The button carries the tag of what it does, so a test can tell "register" from "my registration".
 */
@Composable
internal fun ColumnScope.RegistrationsTab(tournament: Tournament, onSignIn: () -> Unit = {}) {
    val action = remember(tournament.id) { RegistrationActionHolder() }
    Box(Modifier.weight(1f)) { RegistrationPage(tournament, action, onSignIn) }
    val kind = action.kind ?: return
    val tag = when (kind) {
        RegistrationRequest.REGISTER -> "registration-register"
        RegistrationRequest.MANAGE -> "registration-manage"
        RegistrationRequest.NO_EMA -> "registration-no-ema-action"
        RegistrationRequest.LIST -> return
    }
    Box(Modifier.testTag(tag)) { RegistrationActionFab(kind, action::click) }
}
