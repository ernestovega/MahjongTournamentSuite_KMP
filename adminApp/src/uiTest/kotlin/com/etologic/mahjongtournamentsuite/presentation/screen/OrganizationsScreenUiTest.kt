package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalPickedImageForTests
import com.etologic.mahjongtournamentsuite.presentation.platform.SelectedImage
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** A super admin edits, deletes and searches the organizations, and a failed read or write says so. */
@OptIn(ExperimentalTestApi::class)
class OrganizationsScreenUiTest {
    private val clock = TestTimeSource()
    private var nextImage = SelectedImage("logo.bmp", "image/bmp", ByteArray(16))

    private class Server(
        val failStatus: Boolean = false,
        val failWrites: Boolean = false,
        val failReload: Boolean = false,
        val users: List<ManagedUser> = emptyList(),
        val fedTournaments: Int? = null,
    ) : AdminRepository by FakeAdminRepository(GlobalUserRole.SUPER_ADMIN) {
        val calls = mutableListOf<String>()
        private val base = FakeAdminRepository(GlobalUserRole.SUPER_ADMIN)
        private var reads = 0
        private val failure = AppResult.Failure(AppError.Network)
        private var fedDisabled = false

        override suspend fun listUsers(refreshMode: RefreshMode) = AppResult.Success(users)

        override suspend fun whoAmI(refreshMode: RefreshMode) = if (failStatus) failure else base.whoAmI(refreshMode)

        override suspend fun listOrganizations(): AppResult<List<Organization>> {
            reads += 1
            if (failReload && reads > 1) return failure
            return AppResult.Success(
                listOf(
                    Organization(
                        "fed",
                        "Spanish Federation",
                        OrganizationType.FEDERATION,
                        "ES",
                        logoUrl = "https://logo.test/fed.png",
                        canEdit = true,
                        canDelete = true,
                        disabled = fedDisabled,
                        tournamentCount = fedTournaments,
                    ),
                    Organization("club", "Paris Club", OrganizationType.CLUB, "FR", canEdit = true),
                ),
            )
        }

        override suspend fun updateOrganization(id: String, draft: OrganizationDraft): AppResult<Organization> {
            calls += "update $id ${draft.name} logo removed ${draft.removeLogo}"
            return if (failWrites) failure else AppResult.Success(Organization(id, draft.name))
        }

        override suspend fun deleteOrganization(id: String): AppResult<Unit> {
            calls += "delete $id"
            return if (failWrites) failure else AppResult.Success(Unit)
        }

        override suspend fun setOrganizationDisabled(id: String, disabled: Boolean): AppResult<Unit> {
            calls += "disabled $id $disabled"
            if (failWrites) return failure
            fedDisabled = disabled
            return AppResult.Success(Unit)
        }
    }

    private fun ComposeUiTest.show(server: Server) {
        setContent {
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<AdminRepository> { server }
                            single { AppMemoryStore() }
                            factory { OrganizationsPresenter(get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {}), LocalPressTimeSource provides clock, LocalPickedImageForTests provides { nextImage }) {
                    MtsTheme(useDarkTheme = false) { OrganizationsScreen(rememberNavController()) }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.shown(text: String) = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.tap(text: String, last: Boolean = true) {
        clock += 1.seconds
        val nodes = onAllNodes(hasText(text) and hasClickAction())
        (if (last) nodes.onLast() else nodes.onFirst()).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    /** The card opens the page of the organization; its EDIT opens the form. */
    private fun ComposeUiTest.openEditor() {
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Edit") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        tap("Edit")
        waitUntil(timeoutMillis = 5_000) { shown("Edit organization") }
    }

    @Test
    fun anOrganizationIsSavedWithoutItsLogoAndThenDeleted() = runComposeUiTest {
        val server = Server()
        show(server)
        waitUntil(timeoutMillis = 5_000) { shown("Spanish Federation") }

        tap("Spanish Federation", last = false)
        openEditor()
        tap("Remove")
        tap("Save")
        waitUntil(timeoutMillis = 5_000) { server.calls.isNotEmpty() }
        assertEquals("update fed Spanish Federation logo removed true", server.calls.single())

        waitUntil(timeoutMillis = 5_000) { !shown("Edit organization") }
        tap("Spanish Federation", last = false)
        openEditor()
        tap("Delete")
        waitUntil(timeoutMillis = 5_000) { shown("Delete the organization?") }
        tap("Delete")
        waitUntil(timeoutMillis = 5_000) { !shown("Spanish Federation") }
        assertEquals("delete fed", server.calls.last())
    }

    @Test
    fun anOrganizationWithTournamentsIsDeactivatedInsteadOfDeleted() = runComposeUiTest {
        val server = Server(fedTournaments = 2)
        show(server)
        waitUntil(timeoutMillis = 5_000) { shown("Spanish Federation") }

        tap("Spanish Federation", last = false)
        openEditor()
        assertTrue(onAllNodes(hasText("Delete") and hasClickAction()).fetchSemanticsNodes().isEmpty(), "no delete with tournaments")
        tap("Deactivate")
        waitUntil(timeoutMillis = 5_000) { server.calls.isNotEmpty() }
        assertEquals("disabled fed true", server.calls.single())
        waitUntil(timeoutMillis = 5_000) { !shown("Edit organization") && shown("Deactivated") }

        openEditor()
        tap("Activate")
        waitUntil(timeoutMillis = 5_000) { server.calls.size == 2 }
        assertEquals("disabled fed false", server.calls.last())
        waitUntil(timeoutMillis = 5_000) { !shown("Edit organization") && !shown("Deactivated") }
    }

    @Test
    fun theSearchAndTheCountryFilterNarrowTheList() = runComposeUiTest {
        show(Server())
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }

        onAllNodes(hasText("Search") and hasSetTextAction()).onFirst().performTextInput("zzz")
        waitUntil(timeoutMillis = 5_000) { !shown("Paris Club") }
        clock += 1.seconds
        onAllNodesWithContentDescription("Clear search").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }

        clock += 1.seconds
        var chip = onAllNodes(hasContentDescription("Filter by FR"), useUnmergedTree = true).onFirst()
        while (SemanticsActions.OnClick !in chip.fetchSemanticsNode().config) chip = chip.onParent()
        chip.performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { !shown("Spanish Federation") }
    }

    @Test
    fun aNewOrganizationNeedsANameAndACountry() = runComposeUiTest {
        show(Server())
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }

        tap("New organization")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasSetTextAction() and hasText("Name")).fetchSemanticsNodes().isNotEmpty() }
        // Create shows once the form changed: a space after the name, which the save trims.
        onAllNodes(hasSetTextAction() and hasText("Name")).onLast().performTextInput(" ")
        waitForIdle()
        tap("Create")
        waitUntil(timeoutMillis = 5_000) { shown("Write the name of the organization.") }
        waitUntil(timeoutMillis = 5_000) { shown("Choose the country of the organization.") }
    }

    @Test
    fun aFailedReadOfTheAccountShowsTheError() = runComposeUiTest {
        show(Server(failStatus = true))
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitUntil(timeoutMillis = 5_000) { shown("Spanish Federation") }
    }

    @Test
    fun failedWritesShowTheError() = runComposeUiTest {
        // The account reads well: only a super admin sees the delete of an organization.
        val server = Server(failWrites = true)
        show(server)
        waitUntil(timeoutMillis = 5_000) { shown("Spanish Federation") }

        tap("Spanish Federation", last = false)
        openEditor()
        // Save shows once the form changed: a space after the name, which the save trims.
        onAllNodes(hasSetTextAction() and hasText("Name")).onLast().performTextInput(" ")
        waitForIdle()
        tap("Save")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        tap("Delete")
        tap("Delete")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(server.calls.any { it.startsWith("delete") })
    }

    @Test
    fun aFailedReloadAfterASaveShowsTheError() = runComposeUiTest {
        val server = Server(failReload = true)
        show(server)
        waitUntil(timeoutMillis = 5_000) { shown("Spanish Federation") }

        tap("Spanish Federation", last = false)
        openEditor()
        // Save shows once the form changed: a space after the name, which the save trims.
        onAllNodes(hasSetTextAction() and hasText("Name")).onLast().performTextInput(" ")
        waitForIdle()
        tap("Save")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aLogoMustBeASmallJpegOrPngAndAGoodOneOpensTheCrop() = runComposeUiTest {
        show(Server())
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }
        tap("Paris Club", last = false)
        openEditor()

        tap("Choose logo")
        waitUntil(timeoutMillis = 5_000) { shown("Logo must be a JPEG or PNG image.") }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()

        nextImage = SelectedImage("logo.png", "image/png", ByteArray(2 * 1024 * 1024 + 1))
        tap("Choose logo")
        waitUntil(timeoutMillis = 5_000) { shown("Logo must be 2 MB or smaller.") }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()

        nextImage = SelectedImage("logo.png", "image/png", ByteArray(16))
        tap("Choose logo")
        waitUntil(timeoutMillis = 5_000) { shown("Crop the logo") }
    }

    @Test
    fun theColorIsChosenInItsDialog() = runComposeUiTest {
        show(Server())
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }
        tap("Paris Club", last = false)
        openEditor()

        clock += 1.seconds
        onAllNodes(hasContentDescription("Choose the color") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("OK") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        tap("OK")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("OK") and hasClickAction()).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun thePageShowsTheClubAdminsTheEditorsAndTheTournamentsWithTheirLinks() = runComposeUiTest {
        val users = listOf(
            ManagedUser("u-ana", "ana@test", "Ana Admin", GlobalUserRole.CLUB_ADMIN, false, emptyList(), adminOrganizations = setOf("club")),
            ManagedUser(
                uid = "u-eva",
                email = "eva@test",
                alias = "Eva Editor",
                role = GlobalUserRole.EDITOR,
                disabled = false,
                tournamentAssignments = listOf(TournamentAssignment("t-open", "Paris Open", listOf("club")), TournamentAssignment("t-other", "Other Cup", listOf("fed"))),
            ),
            ManagedUser("u-fed", "fed@test", "Fede Admin", GlobalUserRole.CLUB_ADMIN, false, emptyList(), adminOrganizations = setOf("fed")),
        )
        val tournaments = FakeTournamentRepository().apply {
            this.tournaments = listOf(
                Tournament("t-open", "Paris Open", false, 16, 4, organizerIds = listOf("club"), eventStartDate = "2026-05-01"),
                Tournament("t-other", "Other Cup", false, 16, 4, organizerIds = listOf("fed")),
            )
        }
        val openedUsers = mutableListOf<String>()
        val openedTournaments = mutableListOf<String>()
        setContent {
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<AdminRepository> { Server(users = users) }
                            single { AppMemoryStore() }
                            factory { OrganizationsPresenter(get(), tournamentRepository = tournaments) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {}), LocalPressTimeSource provides clock) {
                    MtsTheme(useDarkTheme = false) {
                        OrganizationsContent(onBack = {}, onOpenUser = { openedUsers += it }, onOpenTournament = { openedTournaments += it.id })
                    }
                }
            }
        }
        waitUntil(timeoutMillis = 5_000) { shown("Paris Club") }
        tap("Paris Club", last = false)

        waitUntil(timeoutMillis = 5_000) { shown("Club admins (1)") && shown("Editors of its tournaments (1)") && shown("Tournaments (1)") }
        assertTrue(shown("Ana Admin"))
        assertTrue(!shown("Fede Admin"))
        assertTrue(!shown("Other Cup"))

        tap("Ana Admin")
        tap("Eva Editor")
        tap("Paris Open")
        assertEquals(listOf("u-ana", "u-eva"), openedUsers)
        assertEquals(listOf("t-open"), openedTournaments)
    }
}
