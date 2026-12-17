package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.PlayerSubstitution
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtra
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraAnswer
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationExtraType
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.SubstitutionReason
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** The details of a slot of the players screen: the account, the buttons that change the slot and the registration. */
@OptIn(ExperimentalTestApi::class)
class PlayerDetailContentUiTest {
    private val original = Locale.getDefault()

    // The buttons ignore a second press within 500 ms of real time: the test moves this clock before each press.
    private val clock = TestTimeSource()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private val lunch = RegistrationExtra(id = "lunch", title = "Lunch", type = RegistrationExtraType.YES_NO, options = RegistrationExtra.yesNoOptions())
    private val shirt = RegistrationExtra(id = "shirt", title = "Shirt name", type = RegistrationExtraType.TEXT)

    private fun ComposeUiTest.show(data: PlayerDetailData, actions: PlayerDetailActions, onClose: (() -> Unit)? = null) {
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) { PlayerDetailContent(data = data, actions = actions, enabled = true, onClose = onClose) }
            }
        }
    }

    private fun ComposeUiTest.press(text: String) {
        clock += 1.seconds
        onAllNodes(hasClickAction() and hasText(text)).onFirst().performScrollTo().performClick()
    }

    private fun ComposeUiTest.pressIcon(description: String) {
        clock += 1.seconds
        onAllNodes(hasClickAction() and hasContentDescription(description)).onFirst().performSemanticsAction(SemanticsActions.OnClick)
    }

    @Test
    fun anAssignedSlotWithAPendingEmailOffersItsButtonsAndShowsTheRegistration() = runDesktopComposeUiTest(900, 1400) {
        val calls = mutableListOf<String>()
        val slot = TournamentPlayer(id = 3, name = "Ada Lovelace", team = 1, country = "GBR", assignedEmaId = "00010001", email = "ada@example.test", hasEmail = true)
        val registration = AdminRegistration(
            emaId = "00010001",
            name = "Ada Lovelace",
            country = "GBR",
            status = RegistrationStatus.CONFIRMED,
            position = 1,
            paid = false,
            foodRestrictions = "Vegan",
            extras = mapOf("lunch" to RegistrationExtraAnswer(optionIds = listOf(RegistrationExtra.YES)), "shirt" to RegistrationExtraAnswer(text = "ADA")),
        )
        val actions = PlayerDetailActions(
            onAssign = { calls += "assign" },
            onClear = { calls += "clear" },
            onEditEmail = { calls += "email" },
            onSend = { calls += "send" },
        )
        show(PlayerDetailData(slot = slot, player = null, teamName = null, registration = registration, extras = listOf(lunch, shirt)), actions, onClose = { calls += "close" })

        pressIcon("Close")
        onAllNodesWithText("ada@example.test").onFirst().performScrollTo()
        onAllNodesWithText("Vegan").onFirst().performScrollTo()
        onAllNodesWithText("ADA").onFirst().performScrollTo()
        pressIcon("Edit email")
        press("Invite")
        press("Change player")
        press("Clear")
        assertEquals(listOf("close", "email", "send", "assign", "clear"), calls)
    }

    @Test
    fun thePaidBoxMarksTheRegistrationAsPaid() = runDesktopComposeUiTest(900, 1400) {
        val slot = TournamentPlayer(id = 3, name = "Ada Lovelace", team = 1, country = "GBR", assignedEmaId = "00010001")
        var registration by mutableStateOf(AdminRegistration(emaId = "00010001", name = "Ada Lovelace", country = "GBR", status = RegistrationStatus.CONFIRMED, position = 1))
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    PlayerDetailContent(
                        data = PlayerDetailData(slot = slot, player = null, teamName = null, registration = registration),
                        actions = PlayerDetailActions(onAssign = {}, onPaidChange = { registration = registration.copy(paid = it) }),
                        enabled = true,
                        onClose = null,
                    )
                }
            }
        }
        press("Paid")
        waitUntil(timeoutMillis = 5_000) { registration.paid }
        onAllNodesWithText("Paid").onFirst().performScrollTo()
    }

    @Test
    fun anAssignedSlotWithoutAnEmailSaysSoAndAnEmptySlotIsAssigned() = runDesktopComposeUiTest(900, 1000) {
        val calls = mutableListOf<String>()
        val slot = TournamentPlayer(id = 4, name = "Charles Babbage", team = 0, country = "GBR", assignedEmaId = "00010002")
        show(PlayerDetailData(slot = slot, player = null, teamName = null), PlayerDetailActions(onAssign = { calls += "assign" }))
        onAllNodesWithText("No email yet").onFirst().performScrollTo()
        press("Change player")
        assertEquals(listOf("assign"), calls)
    }

    /** A player with a substitute says so in its own card. */
    @Test
    fun aSubstitutionHasItsCard() = runDesktopComposeUiTest(900, 1000) {
        val substitution = PlayerSubstitution(SubstitutionReason.ILLNESS, fromRound = 3)
        val slot = TournamentPlayer(id = 4, name = "Charles Babbage", team = 0, country = "GBR", assignedEmaId = "00010002", substitution = substitution)
        show(PlayerDetailData(slot = slot, player = null, teamName = null), PlayerDetailActions(onAssign = {}))
        onAllNodesWithText("Substitution").onFirst().performScrollTo()
        onAllNodesWithText("round 3", substring = true).onFirst().assertExists()
    }

    @Test
    fun anEmptySlotOnlyOffersToAssignAPlayer() = runDesktopComposeUiTest(900, 1000) {
        val calls = mutableListOf<String>()
        show(PlayerDetailData(slot = TournamentPlayer(id = 5, name = "", team = 0), player = null, teamName = null), PlayerDetailActions(onAssign = { calls += "assign" }))
        press("Assign")
        assertEquals(listOf("assign"), calls)
    }
}
