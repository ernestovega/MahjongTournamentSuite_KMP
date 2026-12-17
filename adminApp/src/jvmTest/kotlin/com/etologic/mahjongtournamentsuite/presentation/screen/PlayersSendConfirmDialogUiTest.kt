package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.round_control_auto
import mahjongtournamentsuite.adminapp.generated.resources.round_control_closed
import mahjongtournamentsuite.adminapp.generated.resources.round_control_open
import kotlin.test.Test
import kotlin.test.assertEquals

/** Before the emails go out, the dialog says how many of each kind go, and how many slots get nothing. */
@OptIn(ExperimentalTestApi::class)
class PlayersSendConfirmDialogUiTest {
    private fun slot(id: Int) = TournamentPlayer(id = id, name = "Player $id", team = 0)

    @Test
    fun everyKindOfSendHasItsLine() = runComposeUiTest {
        val plan = SendPlan(invitations = listOf(slot(1)), reminders = listOf(slot(2), slot(3)), needEmail = listOf(slot(4)), skipped = listOf(slot(5)))
        setContent {
            MtsTheme(useDarkTheme = false) {
                PlayersSendConfirmDialog(plan = plan, busy = false, onConfirm = {}, onDismiss = {})
            }
        }
        onNodeWithText("Invitation to create the account", substring = true).assertExists()
        onNodeWithText("Reminder, they already have an account", substring = true).assertExists()
        onNodeWithText("Invitation, you type the email next", substring = true).assertExists()
        onNodeWithText("Not sent: no player in the slot", substring = true).assertExists()
    }

    @Test
    fun everyModeOfRoundControlHasTheNameOfItsRadioButton() {
        assertEquals(Res.string.round_control_auto, ControlMode.AUTO.label())
        assertEquals(Res.string.round_control_open, ControlMode.OPEN.label())
        assertEquals(Res.string.round_control_closed, ControlMode.CLOSED.label())
    }
}
