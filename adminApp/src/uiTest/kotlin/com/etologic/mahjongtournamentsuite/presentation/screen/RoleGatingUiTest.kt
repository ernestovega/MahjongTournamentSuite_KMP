package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Player
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerAccountRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.components.TOURNAMENT_FORM_SAVE_TAG
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerBasePresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.UsersPresenter
import com.etologic.mahjongtournamentsuite.presentation.scrollToAndClick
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

/** What each role sees and can do on the screens. The server enforces the same rules, see `rolePermissions.integration.test.ts`. */
@OptIn(ExperimentalTestApi::class)
class RoleGatingUiTest {
    private val boss = ManagedUser("a1", "boss@example.test", "Boss", GlobalUserRole.SUPER_ADMIN, false, emptyList())
    private val ed = ManagedUser("e1", "ed@example.test", "Ed", GlobalUserRole.EDITOR, false, emptyList())

    /** The account of the signed-in editor. The fake repository signs in as uid "me". */
    private val me = ManagedUser("me", "me@example.test", "Me", GlobalUserRole.EDITOR, false, emptyList())

    private class World(role: GlobalUserRole, users: List<ManagedUser>) {
        val admin = FakeAdminRepository(role, users)
        val server = FakeTournamentRepository().apply {
            tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = 1))
        }
        val store = AppMemoryStore()
        val accounts = FakePlayerAccountRepository()
    }

    private fun ComposeUiTest.show(
        world: World,
        players: List<Player> = emptyList(),
        registry: FakePlayerRepository = FakePlayerRepository(players),
        content: @Composable () -> Unit,
    ) {
        setContent {
            val themeController = ThemeController(ThemePreference.Light, false, {})
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { world.server }
                            single<AdminRepository> { world.admin }
                            single<AuthRepository> { FakeSignedInAuthRepository() }
                            single<PlayerRepository> { registry }
                            single<PlayerAccountRepository> { world.accounts }
                            single { world.store }
                            factory { TournamentsPresenter(get(), get(), get()) }
                            factory { UsersPresenter(get(), get(), get(), get()) }
                            factory { PlayerBasePresenter(get(), get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides themeController) {
                    MtsTheme(useDarkTheme = false) { content() }
                }
            }
        }
        waitForIdle()
    }

    /** Opens the details of an account, then its form with EDIT. */
    private fun ComposeUiTest.openForm(email: String) {
        onNodeWithText(email).scrollToAndClick()
        waitForIdle()
        onNodeWithTag(USER_DETAIL_EDIT_TAG).scrollToAndClick()
        waitForIdle()
    }

    /** The screens load in the background. Wait until the text is there. */
    private fun ComposeUiTest.awaitText(text: String) {
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    // ---------------------------------------------------------------- tournament list

    @Test
    fun enteringTheTournamentListFocusesTheFirstTournament() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).apply {
            server.tournaments = listOf(
                Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = 1),
                Tournament(id = "t2", name = "Cup", isTeams = false, numPlayers = 8, numRounds = 1),
            )
        }
        show(world) { TournamentsScreen(rememberNavController()) }
        awaitText("Cup")

        waitUntil(timeoutMillis = 5_000) { onAllNodes(isFocused()).fetchSemanticsNodes().isNotEmpty() }
        onNode(isFocused()).assert(hasAnyDescendant(hasText("Open")) or hasText("Open"))
    }

    @Test
    fun adminSeesCreateEditAndUserManagementOnTheTournamentList() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, emptyList())) { TournamentsScreen(rememberNavController()) }

        onNodeWithText("New tournament").assertExists()
        onAllNodesWithContentDescription("Edit Open").assertCountEquals(1)
        onNodeWithText("Users").assertExists()
        onNodeWithText("EMA players").assertExists()
        // The tools for development are in one DEV menu.
        onAllNodesWithText("App errors").assertCountEquals(0)
        onNodeWithText("DEV").scrollToAndClick()
        waitForIdle()
        listOf("Activity", "App errors", "Design system", "Screenshots", "Versions", "Privacy policy", "API (Swagger)", "API health", "Staging (test site)")
            .forEach { onNodeWithText(it).assertExists() }
        onAllNodesWithText("Admin", substring = true).assertCountEquals(1)
    }

    @Test
    fun clubAdminCreatesAndEditsTournamentsButHasNoDevMenu() = runComposeUiTest {
        show(World(GlobalUserRole.CLUB_ADMIN, emptyList())) { TournamentsScreen(rememberNavController()) }

        onNodeWithText("New tournament").assertExists()
        onAllNodesWithContentDescription("Edit Open").assertCountEquals(1)
        onNodeWithText("Users").assertExists()
        onAllNodesWithText("DEV").assertCountEquals(0)
    }

    @Test
    fun editorCannotCreateOrEditTournaments() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, emptyList())) { TournamentsScreen(rememberNavController()) }

        onAllNodesWithText("New tournament").assertCountEquals(0)
        onAllNodesWithContentDescription("Edit Open").assertCountEquals(0)
        onNodeWithText("Users").assertExists()
        onNodeWithText("EMA players").assertExists()
        onAllNodesWithText("DEV").assertCountEquals(0)
        onAllNodesWithText("Editor", substring = true).assertCountEquals(1)
    }

    @Test
    fun theProfileOpensFromTheAliasAndSavesANewAlias() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList())
        show(world) { TournamentsScreen(rememberNavController()) }
        awaitText("Me")

        onNodeWithText("Me").scrollToAndClick()
        waitForIdle()
        onNodeWithText("Profile").assertExists()
        onNodeWithText("me@example.test").assertExists()
        onNodeWithText("Save").assertIsNotEnabled()
        onNodeWithText("Alias").performTextReplacement("Mei")
        onNodeWithText("Save").assertIsEnabled()
        onNodeWithText("Save").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { world.store.profile.value?.alias == "Mei" }

        assertEquals("Mei", world.store.profile.value?.alias)
        onAllNodesWithText("Profile").assertCountEquals(0)
    }

    @Test
    fun theStoreKeepsTheRoleThatTheServerReported() = runComposeUiTest {
        val world = World(GlobalUserRole.EDITOR, emptyList())
        show(world) { TournamentsScreen(rememberNavController()) }

        assertTrue(world.store.adminStatus.value == AdminStatus("me", GlobalUserRole.EDITOR))
    }

    // ---------------------------------------------------------------- shared EMA players

    private val player = Player(emaId = "10001", firstName = "Ada", lastName = "Lovelace", country = "GB")

    @Test
    fun adminCanAddEmaPlayers() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) }
        show(world, listOf(player)) { PlayerBaseScreen(rememberNavController()) }

        onNodeWithText("New player").assertExists()
    }

    @Test
    fun aNewEmaPlayerWithoutCountryShowsInTheListAfterTheDialogCloses() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) }
        val many = (1..80).map { Player(emaId = "${20000 + it}", firstName = "First$it", lastName = "Aaa${it.toString().padStart(2, '0')}", country = "ESP") }
        val registry = FakePlayerRepository(many)
        show(world, registry = registry) { PlayerBaseScreen(rememberNavController()) }

        awaitText("20001")
        onNodeWithText("New player").scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("EMA number") and hasSetTextAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes().isNotEmpty() }
        onNode(hasText("EMA number") and hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("99999")
        onNode(hasText("First name") and hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("Test")
        onNode(hasText("Last name") and hasSetTextAction() and hasAnyAncestor(isDialog())).performTextInput("Zulu")
        onNode(hasText("Country") and hasAnyAncestor(isDialog())).scrollToAndClick()
        awaitText("No country")
        onAllNodesWithText("No country").onFirst().scrollToAndClick()
        waitForIdle()
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).performClick()
        waitUntil(timeoutMillis = 5_000) { registry.saved.isNotEmpty() }
        assertEquals("", registry.saved.single().country)

        // The list scrolls to the new player, the last one by name.
        waitUntil(timeoutMillis = 5_000) {
            onAllNodes(hasText("00099999") and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun aSearchThatHidesTheSelectedEmaPlayerSelectsTheFirstVisibleOne() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) }
        val babbage = Player(emaId = "10002", firstName = "Charles", lastName = "Babbage", country = "GBR")
        show(world, listOf(player.copy(country = "GBR"), babbage)) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10001")
        onAllNodes(hasText("10001", substring = true) and !hasSetTextAction()).onFirst().scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Lovelace", substring = true, ignoreCase = true)).fetchSemanticsNodes().isNotEmpty() }
        // A narrow test window shows the details instead of the list: Close goes back to the list.
        if (onAllNodes(hasText("Search") and hasSetTextAction()).fetchSemanticsNodes().isEmpty()) {
            onNodeWithContentDescription("Close").performClick()
            waitForIdle()
        }

        onAllNodes(hasText("Search") and hasSetTextAction()).onFirst().performTextInput("Babb")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Babbage", substring = true, ignoreCase = true)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Lovelace", substring = true, ignoreCase = true)).assertCountEquals(0)
    }

    @Test
    fun adminDeletesEmaPlayersAndThoseWithTournamentDataAreDeactivatedInstead() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) }
        val babbage = Player(emaId = "10002", firstName = "Charles", lastName = "Babbage", country = "GBR")
        val turing = Player(emaId = "10003", firstName = "Alan", lastName = "Turing", country = "GBR")
        val registry = FakePlayerRepository(listOf(player, babbage, turing)).apply {
            tournamentsOf["10003"] = listOf(com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerTournament("t1", "Open de Madrid"))
            deleteResults["10003"] = com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteResult(
                "10003",
                com.etologic.mahjongtournamentsuite.domain.model.EmaPlayerDeleteOutcome.DISABLED,
            )
        }
        show(world, registry = registry) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10002")
        onNodeWithContentDescription("10002", substring = true).scrollToAndClick()
        // The small test window shows only the top of the third row, under the filters: its click action is run directly.
        onNodeWithContentDescription("10003", substring = true).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        onNodeWithText("Delete players (2)").scrollToAndClick()
        awaitText("Delete the EMA players?")
        // The warning names the player with data and its tournaments: it is deactivated, not deleted.
        onNodeWithText("1 player has results in tournaments", substring = true).assertExists()
        onNodeWithText("1 EMA player will be deleted for good", substring = true).assertExists()
        onNodeWithText("ALAN TURING (10003)").assertExists()
        onNodeWithText("• Open de Madrid").assertExists()
        assertEquals(emptyList(), registry.deleteRequests)
        onAllNodesWithText("Delete players (2)").onLast().scrollToAndClick()
        awaitText("Deleted")
        awaitText("Deactivated")

        assertEquals(listOf(listOf("10002", "10003")), registry.deleteRequests)
        onNodeWithText("OK").scrollToAndClick()
        waitForIdle()
        // The deleted player leaves the list at once. The deactivated one stays, and its details say so.
        onAllNodesWithText("10002", substring = true).assertCountEquals(0)
        onNodeWithText("0 selected").assertExists()
        onAllNodesWithText("10003", substring = true).onFirst().scrollToAndClick()
        awaitText("Deactivated")
    }

    @Test
    fun editorCannotSelectOrDeleteEmaPlayers() = runComposeUiTest {
        val world = World(GlobalUserRole.EDITOR, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.EDITOR) }
        show(world, listOf(player)) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10001")
        onAllNodesWithText("Delete players (0)").assertCountEquals(0)
        onAllNodesWithContentDescription("10001", substring = true).assertCountEquals(0)
    }

    @Test
    fun editorCanReadButNotAddEmaPlayers() = runComposeUiTest {
        val world = World(GlobalUserRole.EDITOR, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.EDITOR) }
        show(world, listOf(player)) { PlayerBaseScreen(rememberNavController()) }

        onAllNodesWithText("New player").assertCountEquals(0)
        awaitText("10001")
        onAllNodesWithText("10001", substring = true).onFirst().assertExists()
    }

    @Test
    fun editorSeesNoSaveButtonForASelectedEmaPlayer() = runComposeUiTest {
        val world = World(GlobalUserRole.EDITOR, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.EDITOR) }
        show(world, listOf(player)) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10001")
        onAllNodesWithText("10001", substring = true).onFirst().scrollToAndClick()
        waitForIdle()

        onAllNodesWithText("Save").assertCountEquals(0)
    }

    @Test
    fun adminHidesAnEmaPlayerFromThePublic() = runComposeUiTest {
        val world = World(GlobalUserRole.SUPER_ADMIN, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.SUPER_ADMIN) }
        // The save checks the three-letter EMA country code.
        val registry = FakePlayerRepository(listOf(player.copy(country = "GBR")))
        show(world, registry = registry) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10001")
        onAllNodesWithText("10001", substring = true).onFirst().scrollToAndClick()
        waitForIdle()
        // The details are only to read. Hide saves at once.
        onNode(hasText("Hide") and hasClickAction()).scrollToAndClick()
        waitUntil(timeoutMillis = 5_000) { registry.saved.isNotEmpty() }

        assertTrue(registry.saved.single().hiddenFromPublic)
    }

    @Test
    fun editorCannotHideAnEmaPlayer() = runComposeUiTest {
        val world = World(GlobalUserRole.EDITOR, emptyList()).also { it.store.adminStatus.value = AdminStatus("me", GlobalUserRole.EDITOR) }
        show(world, listOf(player.copy(hiddenFromPublic = true))) { PlayerBaseScreen(rememberNavController()) }

        awaitText("10001")
        onAllNodesWithText("10001", substring = true).onFirst().scrollToAndClick()
        waitForIdle()

        // The details say that the player is hidden, and an editor has neither Hide, Show nor Edit.
        awaitText("Hidden")
        onAllNodes(hasText("Show") and hasClickAction()).assertCountEquals(0)
        onAllNodes(hasText("Edit") and hasClickAction()).assertCountEquals(0)
    }

    // ---------------------------------------------------------------- accounts

    @Test
    fun theUsersScreenOpensTheEditDialogOfTheAccountThatTheCallerNames() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController(), editUid = "e1") }

        awaitText("Edit account")

        onNodeWithText("Edit account").assertExists()
        onNodeWithTag("tournamentForm").assertExists()
    }

    @Test
    fun theUsersScreenOpensNoDialogForAnUnknownAccount() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController(), editUid = "nobody") }

        awaitText("boss@example.test")

        onAllNodesWithText("Edit account").assertCountEquals(0)
    }

    @Test
    fun adminCanOpenAdminAndEditorAccounts() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        onNodeWithText("New user").assertExists()
        awaitText("boss@example.test")
        onNodeWithText("boss@example.test").scrollToAndClick()
        waitForIdle()
        onNodeWithTag(USER_DETAIL_EDIT_TAG).assertExists()
    }

    @Test
    fun theAccountListShowsTheCountryOfAPlayerAccount() = runComposeUiTest {
        val playerAccount = ManagedUser(
            "p1",
            "ada@example.test",
            "Ada",
            GlobalUserRole.PLAYER,
            false,
            emptyList(),
            emaId = "10001",
        )
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, playerAccount)), listOf(player)) {
            GlobalUsersScreen(rememberNavController())
        }

        awaitText("ada@example.test")
        waitUntil(timeoutMillis = 5_000) {
            onAllNodesWithContentDescription("Country GB").fetchSemanticsNodes().isNotEmpty()
        }
        onAllNodesWithContentDescription("Country GB").assertCountEquals(1)
    }

    @Test
    fun adminCanDisableAnAccountFromItsDialog() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("ed@example.test").scrollToAndClick()
        waitForIdle()

        onNodeWithText("Disable account").assertExists()
    }

    @Test
    fun theButtonsOfTheDetailsGoFromEditToDelete() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("ed@example.test").scrollToAndClick()
        waitForIdle()

        // Edit comes first and Delete last, one under the other.
        val order = listOf("Edit", "Send password-reset email", "Disable account", "Delete account")
            .map { onNodeWithText(it).getUnclippedBoundsInRoot() }
        order.zipWithNext().forEach { (before, after) ->
            assertTrue(after.top >= before.bottom || (after.top == before.top && after.right <= before.left))
        }
    }

    @Test
    fun anAdminCanChooseThePlayerRoleForAnEditorAccount() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        openForm("ed@example.test")
        onNodeWithText("Global role").scrollToAndClick()
        waitForIdle()

        onAllNodesWithText("Player").onFirst().assertExists()
    }

    @Test
    fun editorCanOpenTheOwnAccountButNotDisableIt() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(boss, ed, me))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("me@example.test")
        onNodeWithText("me@example.test").scrollToAndClick()
        waitForIdle()

        onNodeWithTag(USER_DETAIL_EDIT_TAG).assertExists()
        onAllNodesWithText("Disable account").assertCountEquals(0)
    }

    @Test
    fun editorCannotOpenAnotherEditorAccount() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(boss, ed, me))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("ed@example.test").scrollToAndClick()
        waitForIdle()

        onAllNodesWithTag(USER_DETAIL_EDIT_TAG).assertCountEquals(0)
    }

    @Test
    fun editorCannotOpenAnAdminAccount() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("boss@example.test")
        onNodeWithText("boss@example.test").scrollToAndClick()
        waitForIdle()

        onAllNodesWithTag(USER_DETAIL_EDIT_TAG).assertCountEquals(0)
    }

    @Test
    fun editorCreatesOnlyPlayerAccounts() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("New user").scrollToAndClick()
        waitForIdle()

        // The role is Player and cannot change: the field opens no menu, so no new Editor shows.
        onNodeWithText("Confirm email").assertExists()
        val editors = onAllNodesWithText("Editor").fetchSemanticsNodes().size
        onNodeWithText("Global role").scrollToAndClick()
        waitForIdle()
        onAllNodesWithText("Editor").assertCountEquals(editors)
    }

    @Test
    fun clubAdminGivesTheClubAdminRoleWithItsOrganizations() = runComposeUiTest {
        show(World(GlobalUserRole.CLUB_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("New user").scrollToAndClick()
        waitForIdle()
        val superAdmins = onAllNodesWithText("Super Admin").fetchSemanticsNodes().size
        onNodeWithText("Global role").scrollToAndClick()
        waitForIdle()

        // A club admin never creates a super admin: the menu of the role adds none.
        onAllNodesWithText("Super Admin").assertCountEquals(superAdmins)
        onAllNodesWithText("Club Admin").onLast().scrollToAndClick()
        waitForIdle()
        onNodeWithText("Add an organization").assertExists()
        onNodeWithText("A Club Admin needs at least one organization.").assertExists()
    }

    @Test
    fun clubAdminRemovesAnAccountFromItsOrganizationsAndAsksTheSuperAdmins() = runComposeUiTest {
        val world = World(GlobalUserRole.CLUB_ADMIN, listOf(boss, ed.copy(canManage = true)))
        show(world) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("ed@example.test").scrollToAndClick()
        waitForIdle()
        onAllNodesWithText("Disable account").assertCountEquals(0)
        onAllNodesWithText("Delete account").assertCountEquals(0)
        onNodeWithText("Remove from my organizations").scrollToAndClick()
        waitForIdle()
        onNodeWithText("And ask a Super Admin to disable the account").scrollToAndClick()
        waitForIdle()
        onNodeWithText("Reason for the Super Admins").performTextInput("Left the club")
        onNodeWithText("Remove").scrollToAndClick()
        waitForIdle()

        assertEquals(listOf("removal e1 DISABLE Left the club"), world.admin.calls)
    }

    @Test
    fun clubAdminOpensAnEditorDisabledWithoutTournamentsToGiveItOneAgain() = runComposeUiTest {
        val former = ed.copy(
            uid = "e2",
            email = "former@example.test",
            role = GlobalUserRole.PLAYER,
            roles = emptySet(),
            disabled = true,
            tournamentAssignments = emptyList(),
            canManage = true,
            disabledWithoutRole = true,
        )
        show(World(GlobalUserRole.CLUB_ADMIN, listOf(boss, former))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("former@example.test")
        openForm("former@example.test")
        onNodeWithText("This account was disabled when it lost its last tournament.", substring = true).assertExists()
        onNodeWithText("Global role").assertIsEnabled()
    }

    @Test
    fun adminCanStartCreatingAnAccount() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("New user").scrollToAndClick()
        waitForIdle()

        onNodeWithText("Confirm email").assertExists()
    }

    @Test
    fun theRoleChoiceOfAnEditorIsLockedWhileAdminsCanChangeIt() = runComposeUiTest {
        show(World(GlobalUserRole.SUPER_ADMIN, listOf(boss, ed))) { GlobalUsersScreen(rememberNavController()) }
        awaitText("ed@example.test")
        openForm("ed@example.test")
        onNodeWithText("Global role").assertIsEnabled()
    }

    @Test
    fun anEditorCannotChangeTheRoleOfAnAccount() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(boss, ed, me))) { GlobalUsersScreen(rememberNavController()) }
        awaitText("me@example.test")
        openForm("me@example.test")
        onNodeWithText("Global role").assertIsNotEnabled()
    }

    @Test
    fun theAccountsScreenHasNoListOfInvitedPeople() = runComposeUiTest {
        show(World(GlobalUserRole.EDITOR, listOf(ed))) { GlobalUsersScreen(rememberNavController()) }
        awaitText("ed@example.test")

        // Invited people are accounts without a password now. The accounts list shows them.
        onAllNodesWithText("Invited", substring = true).assertCountEquals(0)
    }

    @Test
    fun aRemovalTheServerRefusesShowsTheError() = runComposeUiTest {
        val world = World(GlobalUserRole.CLUB_ADMIN, listOf(boss, ed.copy(canManage = true)))
        world.admin.failWrites = true
        show(world) { GlobalUsersScreen(rememberNavController()) }

        awaitText("ed@example.test")
        onNodeWithText("ed@example.test").scrollToAndClick()
        waitForIdle()
        onNodeWithText("Remove from my organizations").scrollToAndClick()
        waitForIdle()
        onNodeWithText("Remove").scrollToAndClick()
        awaitText("Network request failed.")
    }
}
