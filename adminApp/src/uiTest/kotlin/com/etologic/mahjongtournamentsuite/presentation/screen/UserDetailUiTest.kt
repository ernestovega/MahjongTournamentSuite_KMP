package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.presentation.scrollToAndClick
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The details of an account beside the list of accounts: what it shows, and the buttons that act on it. */
@OptIn(ExperimentalTestApi::class)
class UserDetailUiTest {
    private val superAdmin = AdminStatus("me", GlobalUserRole.SUPER_ADMIN)
    private val clubAdmin = AdminStatus("me", GlobalUserRole.CLUB_ADMIN, adminOrganizations = setOf("org-a"))
    private val ana = Player(emaId = "05000005", firstName = "Ana", lastName = "Lopez", country = "ES")
    private val ed = ManagedUser(
        uid = "u-ed",
        email = "ed@example.test",
        alias = "Ed",
        role = GlobalUserRole.EDITOR,
        disabled = false,
        tournamentAssignments = listOf(TournamentAssignment("t1", "Open Madrid")),
        emaId = "05000005",
        canManage = true,
    )

    private fun ComposeUiTest.show(user: ManagedUser, access: AdminStatus = superAdmin, isSelf: Boolean = false): MutableList<String> {
        val calls = mutableListOf<String>()
        setContent {
            MtsTheme(useDarkTheme = false) {
                Column {
                    UserDetailContent(
                        user = user,
                        emaPlayer = ana,
                        organizations = listOf(Organization(id = "org-a", name = "Club A")),
                        access = access,
                        isSelf = isSelf,
                        enabled = true,
                        actions = UserDetailActions(
                            onEdit = { calls += "edit" },
                            onResetPassword = { calls += "reset" },
                            onEditPermissions = { calls += "permissions" },
                            onRemoveFromMyOrganizations = { calls += "remove" },
                            onChangeDisabled = { calls += "disabled" },
                            onDelete = { calls += "delete" },
                        ),
                    )
                }
            }
        }
        waitForIdle()
        return calls
    }

    private fun ComposeUiTest.button(text: String) = onNode(hasClickAction() and hasText(text))
    private fun ComposeUiTest.count(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().size

    @Test
    fun theDetailsShowTheAccountAndItsActionsCallBack() = runComposeUiTest {
        val calls = show(ed)
        onNodeWithText("ed@example.test").assertExists()
        onNodeWithText("Open Madrid").assertExists()
        onNodeWithText("05000005 · Ana Lopez").assertExists()
        listOf("Edit", "Send password-reset email", "Permissions", "Disable account", "Delete account").forEach {
            button(it).scrollToAndClick()
            waitForIdle()
        }
        assertEquals(listOf("edit", "reset", "permissions", "disabled", "delete"), calls)
    }

    @Test
    fun aClubAdminShowsItsOrganizationsByNameOrByIdWhenUnknown() = runComposeUiTest {
        show(ed.copy(role = GlobalUserRole.CLUB_ADMIN, adminOrganizations = setOf("org-a", "org-zz")))
        onNodeWithText("Club A").assertExists()
        onNodeWithText("org-zz").assertExists()
    }

    @Test
    fun aDisabledAccountCanBeEnabledAgain() = runComposeUiTest {
        val calls = show(ed.copy(disabled = true))
        onNodeWithText("Disabled").assertExists()
        button("Enable account").scrollToAndClick()
        waitForIdle()
        assertEquals(listOf("disabled"), calls)
    }

    @Test
    fun theOwnAccountOnlyHasEdit() = runComposeUiTest {
        show(ed, isSelf = true)
        button("Edit").assertExists()
        listOf("Send password-reset email", "Permissions", "Disable account", "Delete account", "Remove from my organizations").forEach {
            assertEquals(0, count(it), it)
        }
    }

    @Test
    fun aClubAdminRemovesAnAccountFromItsOrganizations() = runComposeUiTest {
        val calls = show(ed, access = clubAdmin)
        assertEquals(0, count("Disable account"))
        assertEquals(0, count("Delete account"))
        button("Remove from my organizations").scrollToAndClick()
        waitForIdle()
        assertEquals(listOf("remove"), calls)
    }

    @Test
    fun aHiddenEmailHasNoPasswordReset() = runComposeUiTest {
        show(ed.copy(emailHidden = true))
        onNodeWithText("Hidden").assertExists()
        assertEquals(0, count("Send password-reset email"))
    }
}
