package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Permission
import com.etologic.mahjongtournamentsuite.domain.model.PlayerCountOutcome
import com.etologic.mahjongtournamentsuite.domain.model.PlayerWithdrawal
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationErrorCode
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationSettings
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTeam
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerAccountRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerImportRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.usecase.DrawTournamentScheduleUseCase
import com.etologic.mahjongtournamentsuite.presentation.PlayerCountRoute
import com.etologic.mahjongtournamentsuite.presentation.PlayersRoute
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.EditTournamentDialog
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.presenter.IdCardProofPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerCountPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayerImportPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.PlayersPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.lang.reflect.Proxy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/**
 * The change of the number of players (docs/player-count-change.md): the screen from its first step to the result,
 * with a server in memory, and the two places that open it.
 */
@OptIn(ExperimentalTestApi::class)
class PlayerCountUiTest {
    private val allPermissions = Permission.entries.toSet()
    private val individual = Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 20, numRounds = 2, permissions = allPermissions)

    private fun slots(count: Int, isTeams: Boolean = false) = (1..count).map { id ->
        TournamentPlayer(
            id = id,
            name = if (id == 6) "Player 6" else "Name $id",
            team = if (isTeams) (id - 1) / 4 + 1 else 0,
            assignedEmaId = if (id == 6) null else "1000${id.toString().padStart(4, '0')}",
        )
    }

    private class World(tournament: Tournament, players: List<TournamentPlayer>, teams: List<TournamentTeam> = emptyList(), val waiting: List<AdminRegistration> = emptyList()) {
        val server = FakeTournamentRepository().apply {
            tournaments = listOf(tournament)
            this.players = players
            this.teams = teams
            writesSucceed = true
        }
        val store = AppMemoryStore().apply { upsertTournaments(listOf(tournament)) }
        val registrations: RegistrationRepository = Proxy.newProxyInstance(
            RegistrationRepository::class.java.classLoader,
            arrayOf(RegistrationRepository::class.java),
        ) { _, method, _ ->
            if (method.name == "loadAdminList") {
                AppResult.Success(AdminRegistrations(RegistrationSettings(), tournament.isTeams, false, registrations = waiting, teams = emptyList()))
            } else {
                AppResult.Failure(AppError.Network)
            }
        } as RegistrationRepository
    }

    /** The clock of the press threshold, moved by hand before each press: every button ignores a second press within 500 ms. */
    private val pressClock = TestTimeSource()

    private fun press() {
        pressClock += 600.milliseconds
    }

    private fun ComposeUiTest.show(world: World, role: GlobalUserRole = GlobalUserRole.SUPER_ADMIN, content: @androidx.compose.runtime.Composable () -> Unit) {
        setContent {
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { world.server }
                            single<AdminRepository> { FakeAdminRepository(role) }
                            single<AuthRepository> { FakeSignedInAuthRepository() }
                            single<PlayerRepository> { FakePlayerRepository() }
                            single<PlayerAccountRepository> { FakePlayerAccountRepository() }
                            single<RegistrationRepository> { world.registrations }
                            single { world.store }
                            single<PlayerImportRepository> { NoImportRepository() }
                            factory { TournamentsPresenter(get(), get(), get()) }
                            factory { IdCardProofPresenter(get()) }
                            factory { PlayersPresenter(get(), get(), get(), get()) }
                            factory { PlayerImportPresenter(get(), get()) }
                            factory { PlayerCountPresenter(get(), get(), get(), DrawTournamentScheduleUseCase(), get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(
                    LocalThemeController provides ThemeController(ThemePreference.Light, false, {}),
                    LocalPressTimeSource provides pressClock,
                ) {
                    MtsTheme(useDarkTheme = false) { content() }
                }
            }
        }
    }

    private fun ComposeUiTest.showScreen(world: World, started: Boolean = false, onBack: () -> Unit = {}) {
        show(world) { PlayerCountScreen(tournamentId = "t1", started = started, onBack = onBack) }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("playerCountList").fetchSemanticsNodes().isNotEmpty() }
    }

    /** The node of [tag], scrolled into view first when it is a line of the list. */
    private fun ComposeUiTest.see(tag: String): SemanticsNodeInteraction {
        // Only a node that is not there yet is looked for in the list: a node outside it (Continue, the steps of a
        // dialog) made the search of the list scroll for ever (15-dic-2026).
        if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
            runCatching { onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag(tag)) }
        }
        return onNodeWithTag(tag)
    }

    /**
     * Clicks the node of [tag] with the mouse. A node inside a scrolling column (the review, the teams) is scrolled into
     * view first: the stacked buttons of a dialog leave less room, so a choice can be under the edge of its scroll.
     */
    private fun ComposeUiTest.click(tag: String) {
        press()
        val node = see(tag)
        runCatching { node.performScrollTo() }
        waitForIdle()
        node.performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.waitForDone() {
        waitUntil(timeoutMillis = 30_000) { onAllNodesWithTag("playerCountDone").fetchSemanticsNodes().isNotEmpty() }
    }

    /** The red button of the review, then the red button of "cannot be undone". */
    private fun ComposeUiTest.makeTheDraw() {
        click("playerCountConfirmButton")
        onNodeWithText("This cannot be undone.", substring = true).assertIsDisplayed()
        click("playerCountSureButton")
    }

    @Test
    fun removesATableWithTheFourPeopleTheOrganizerMarks() = runComposeUiTest {
        val world = World(individual, slots(20))
        var back = false
        showScreen(world) { back = true }

        onNodeWithText("Now: 20 players, 5 tables per round.").assertExists()
        see("playerCountTarget").assertTextEquals("After the change: 20 players, 5 tables per round.")
        see("playerCountChosen").assertTextEquals("Mark the people who leave, in groups of 4.")
        onNodeWithTag("playerCountContinue").assertIsNotEnabled()

        click("playerCountSlot-5")
        see("playerCountChosen").assertTextEquals("Marked: 1. Mark 3 more or unmark 1.")
        listOf(6, 7).forEach { click("playerCountSlot-$it") }
        see("playerCountChosen").assertTextEquals("Marked: 3. Mark 1 more or unmark 3.")
        onNodeWithTag("playerCountContinue").assertIsNotEnabled()
        click("playerCountSlot-8")
        see("playerCountChosen").assertTextEquals("Marked: 4. Tables that leave: 1.")
        see("playerCountTarget").assertTextEquals("After the change: 16 players, 4 tables per round.")
        // 16 is the minimum: a fifth person cannot be marked, and no table can be added while people leave.
        see("playerCountSlot-9").assertIsNotEnabled()
        see("playerCountMore").assertIsNotEnabled()
        onNodeWithText("To add tables, first unmark the people who leave.").assertIsDisplayed()
        click("playerCountContinue")

        onNodeWithText("Make a new draw?").assertIsDisplayed()
        onNodeWithText("From 20 to 16 players").assertIsDisplayed()
        onNodeWithText("The tables of all 2 rounds. They are drawn again.").assertIsDisplayed()
        onNodeWithText("The people who leave:").assertIsDisplayed()
        listOf("#5 · Name 5", "#6 · Player 6", "#7 · Name 7", "#8 · Name 8").forEachIndexed { index, line ->
            onNodeWithTag("playerCountLeaving-$index").assertTextEquals(line)
        }
        onNodeWithText("How does the draw work?").assertIsDisplayed()
        // Without registrations, nothing is said about them.
        assertTrue(onAllNodesWithText("Their registrations.").fetchSemanticsNodes().isEmpty())
        onNodeWithText("Every person affected gets an email", substring = true).assertIsDisplayed()

        makeTheDraw()
        waitForDone()
        onNodeWithText("The tournament now has 16 players and a new draw.").assertIsDisplayed()
        onNodeWithText("0 people got an email.").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountNoEmail").fetchSemanticsNodes().isEmpty())

        val request = world.server.playerCountRequest!!
        assertEquals(listOf(5, 6, 7, 8), request.removedSlotIds)
        assertEquals(16, request.players.size)
        assertEquals(8, request.tables.size)
        assertEquals(16, world.store.tournaments.value.single().numPlayers)

        click("playerCountClose")
        assertTrue(back)
    }

    @Test
    fun eightMarkedTakeAwayTwoTables() = runComposeUiTest {
        val world = World(individual.copy(numPlayers = 28), slots(28))
        world.store.upsertTournaments(listOf(individual.copy(numPlayers = 28)))
        showScreen(world)
        (1..8).forEach { click("playerCountSlot-$it") }
        see("playerCountChosen").assertTextEquals("Marked: 8. Tables that leave: 2.")
        see("playerCountTarget").assertTextEquals("After the change: 20 players, 5 tables per round.")
        click("playerCountSlot-9")
        // 9 marked: one more would leave 16 players, so both ways are offered.
        see("playerCountChosen").assertTextEquals("Marked: 9. Mark 3 more or unmark 1.")
        onNodeWithTag("playerCountContinue").assertIsNotEnabled()
    }

    @Test
    fun theReviewCanGoBackAndTheChoiceStays() = runComposeUiTest {
        val world = World(individual, slots(20))
        showScreen(world)
        listOf(1, 2, 3, 4).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        click("playerCountBack")
        see("playerCountChosen").assertTextEquals("Marked: 4. Tables that leave: 1.")
        see("playerCountSlot-1").assertIsOn()
        // The cancel of "cannot be undone" changes nothing.
        click("playerCountContinue")
        click("playerCountConfirmButton")
        press()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
        onNodeWithTag("playerCountConfirm").assertIsDisplayed()
        assertNull(world.server.playerCountRequest)
    }

    @Test
    fun addedTablesLockTheListOfWhoLeaves() = runComposeUiTest {
        val world = World(individual, slots(20))
        showScreen(world)
        click("playerCountMore")
        click("playerCountMore")
        see("playerCountAdded").assertTextEquals("Tables added: 2")
        see("playerCountTarget").assertTextEquals("After the change: 28 players, 7 tables per round.")
        onNodeWithText("8 new places, empty until you assign them in Players.").assertIsDisplayed()
        onNodeWithText("To mark who leaves, first take away the tables added.").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountSlot-1").fetchSemanticsNodes().isEmpty())
        onNodeWithTag("playerCountContinue").assertIsEnabled()
        click("playerCountLess")
        click("playerCountLess")
        onNodeWithTag("playerCountContinue").assertIsNotEnabled()
        see("playerCountSlot-1").assertIsDisplayed()
    }

    @Test
    fun theSearchFindsPeopleByNameNumberOrEmaAndKeepsTheChoice() = runComposeUiTest {
        val world = World(individual, slots(20))
        showScreen(world)
        val shown = { (1..20).filter { onAllNodesWithTag("playerCountSlot-$it").fetchSemanticsNodes().isNotEmpty() } }

        onNodeWithTag("playerCountSearch").performTextInput("náme 7")
        waitForIdle()
        assertEquals(listOf(7), shown())
        click("playerCountSlot-7")

        onNodeWithTag("playerCountSearch").performTextReplacement("#12")
        waitForIdle()
        assertEquals(listOf(12), shown())
        onNodeWithTag("playerCountSearch").performTextReplacement("10000015")
        waitForIdle()
        assertEquals(listOf(15), shown())

        onNodeWithTag("playerCountSearch").performTextReplacement("nobody here")
        waitForIdle()
        assertEquals(emptyList(), shown())
        onNodeWithText("Nobody matches the search.").assertIsDisplayed()

        // The choice stays while the search hides it, and the whole list comes back with an empty search.
        see("playerCountChosen").assertTextEquals("Marked: 1. Mark 3 more or unmark 1.")
        onNodeWithTag("playerCountSearch").performTextReplacement("")
        waitForIdle()
        see("playerCountSlot-7").assertIsOn()
        assertTrue(onAllNodesWithText("Nobody matches the search.").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theSearchFindsPeopleByTheNameOfTheirTeam() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams)
        showScreen(world)
        val shown = { (1..20).filter { onAllNodesWithTag("playerCountSlot-$it").fetchSemanticsNodes().isNotEmpty() } }
        onNodeWithTag("playerCountSearch").performTextInput("team 4")
        waitForIdle()
        // The explanation above the list takes room, so the list may show only the first rows of the team in view.
        val found = shown()
        assertEquals(13, found.firstOrNull())
        assertTrue(found.all { it in 13..16 }, "only the people of Team 4: $found")
    }

    @Test
    fun theResultSaysWhoGotNoEmailByName() = runComposeUiTest {
        val world = World(individual, slots(20))
        world.server.playerCountEmails = PlayerCountOutcome(Tournament(id = "", name = "", isTeams = false, numPlayers = 0, numRounds = 0), emailsSent = 14, noEmail = listOf("10000005"), emailFailed = listOf("10000007"))
        showScreen(world)
        listOf(5, 6, 7, 8).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        makeTheDraw()
        waitForDone()
        onNodeWithText("14 people got an email.").assertIsDisplayed()
        onNodeWithText("Without an email, tell them yourself:").assertIsDisplayed()
        onNodeWithText("#5 · Name 5").assertIsDisplayed()
        onNodeWithText("The email failed, tell them yourself:").assertIsDisplayed()
        onNodeWithText("#7 · Name 7").assertIsDisplayed()
    }

    @Test
    fun theSmallestTournamentCanOnlyAddTables() = runComposeUiTest {
        val small = individual.copy(numPlayers = 16)
        showScreen(World(small, slots(16)))
        onNodeWithText("With 16 players nobody can leave: a tournament needs at least 16.").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountSlot-1").fetchSemanticsNodes().isEmpty())
        see("playerCountMore").assertIsEnabled()
    }

    @Test
    fun theMinimumIsACardAndTheTooltipOfTheDisabledLess() = runComposeUiTest {
        showScreen(World(individual.copy(numPlayers = 16), slots(16)))
        see("playerCountMinimum").assertIsDisplayed()
        see("playerCountLess").assertIsNotEnabled()
        onNodeWithTag("playerCountLess").performMouseInput { moveTo(center) }
        waitForIdle()
        assertEquals(2, onAllNodesWithText("With 16 players nobody can leave: a tournament needs at least 16.").fetchSemanticsNodes().size)
    }

    @Test
    fun theDisabledLessExplainsHowToTakeAwayTables() = runComposeUiTest {
        showScreen(World(individual, slots(individual.numPlayers)))
        onNodeWithTag("playerCountLess").performMouseInput { moveTo(center) }
        waitForIdle()
        onNodeWithText(
            "This only takes back the tables added here. To take away tables, mark below the people who leave, in groups of 4.",
        ).assertIsDisplayed()
    }

    @Test
    fun addsATableAndGivesPlacesToPeopleOfTheWaitingList() = runComposeUiTest {
        val withRegistrations = individual.copy(numPlayers = 16, registration = RegistrationSettings())
        val waiting = listOf(
            AdminRegistration("20000001", "Late One", "ES", RegistrationStatus.WAITING, 1),
            AdminRegistration("20000002", "Late Two", "ES", RegistrationStatus.WAITING, 2),
        )
        val world = World(withRegistrations, slots(16), waiting = waiting)
        showScreen(world)

        click("playerCountMore")
        onNodeWithText("Waiting list: up to 4 people (optional)").assertIsDisplayed()
        onNodeWithTag("playerCountContinue").assertIsEnabled()
        click("playerCountWaiting-20000002")
        click("playerCountContinue")

        onNodeWithText("From 16 to 20 players").assertIsDisplayed()
        onNodeWithText("3 empty places, numbered after the highest one, to assign afterwards.").assertIsDisplayed()
        onNodeWithText("From the waiting list, with a place now:").assertIsDisplayed()
        onNodeWithTag("playerCountFromWaiting-0").assertTextEquals("Late Two")
        makeTheDraw()
        waitForDone()
        assertEquals(listOf("20000002"), world.server.playerCountRequest!!.waitingEmaIds)
        assertEquals(emptyList(), world.server.playerCountRequest!!.removedSlotIds)
    }

    @Test
    fun aTeamTournamentRemovesPeopleAndNeverGoesOnWithIncompleteTeams() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams)
        showScreen(world)

        // People, not teams (Ernesto, 24-nov): 3 of team 1 and 1 of team 2.
        onNodeWithText("Who leaves?").assertIsDisplayed()
        onNodeWithText("Mark the people. If a team loses someone, in the next step you complete it again.").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountTeam-1").fetchSemanticsNodes().isEmpty())
        listOf(1, 2, 3, 5).forEach { click("playerCountSlot-$it") }
        see("playerCountChosen").assertTextEquals("Marked: 4. Tables that leave: 1.")
        // 16 is the minimum: nobody else can leave.
        see("playerCountSlot-6").assertIsNotEnabled()
        click("playerCountContinue")
        // The step Teams: no team may stay incomplete (Ernesto, 24-nov).
        onNodeWithText("Reorganize the teams").assertIsDisplayed()
        see("playerCountTeamsStatus").assertTextEquals("Incomplete teams: 2.")
        see("playerCountTeam-1").assertExists()
        see("playerCountTeam-2").assertExists()
        see("playerCountTeamsContinue").assertIsNotEnabled()
        click("playerCountPropose")
        see("playerCountTeamsContinue").assertIsEnabled()
        click("playerCountTeamsContinue")
        listOf("#1 · Name 1", "#2 · Name 2", "#3 · Name 3", "#5 · Name 5").forEachIndexed { index, line ->
            onNodeWithTag("playerCountLeaving-$index").assertTextEquals(line)
        }
        onNodeWithTag("playerCountTeamChanges-0").assertTextEquals("#4 · Name 4 → Team 2")
        makeTheDraw()
        waitForDone()
        val request = world.server.playerCountRequest!!
        assertEquals(listOf(1, 2, 3, 5), request.removedSlotIds)
        // Everyone who stays keeps their number, the 4 goes to team 2, and every team has 4; teammates never share a table.
        assertEquals((4..20).filter { it != 5 }, request.players.map { it.id }.sorted())
        assertEquals(listOf(4, 4, 4, 4), request.players.groupBy { it.team }.values.map { it.size })
        request.players.forEach { assertEquals(if (it.id == 4) 2 else (it.id - 1) / 4 + 1, it.team) }
        val teamOf = request.players.associate { it.id to it.team }
        request.tables.forEach { table -> assertEquals(4, table.playerIds.map { teamOf[it] }.toSet().size, "$table") }
        assertEquals(teamsTournament.numRounds * 4, request.tables.size)
    }

    @Test
    fun theStepTeamsCompletesTheTeamsWithTheProposalOrByHand() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams)
        showScreen(world)
        listOf(1, 2, 3, 5).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        see("playerCountStep-1").assertExists()
        see("playerCountStep-3").assertExists()

        // By hand: the 4 goes to team 2, from its menu.
        click("playerCountMove-4")
        click("playerCountMoveTo-4-2")
        see("playerCountTeamsStatus").assertTextEquals("Every team has 4 players.")
        // Start again, and then the proposal makes the same move.
        click("playerCountTeamsReset")
        see("playerCountTeamsStatus").assertTextEquals("Incomplete teams: 2.")
        click("playerCountPropose")
        see("playerCountTeamsStatus").assertTextEquals("Every team has 4 players.")

        click("playerCountTeamsContinue")
        onNodeWithTag("playerCountTeamChanges-0").assertTextEquals("#4 · Name 4 → Team 2")
        // Back from the review goes to the teams, with the moves kept.
        click("playerCountBack")
        see("playerCountTeamsStatus").assertTextEquals("Every team has 4 players.")
        click("playerCountTeamsContinue")
        makeTheDraw()
        waitForDone()
        val request = world.server.playerCountRequest!!
        assertEquals(2, request.players.first { it.id == 4 }.team)
        assertEquals(listOf(4, 4, 4, 4), request.players.groupBy { it.team }.values.map { it.size })
        val teamOf = request.players.associate { it.id to it.team }
        request.tables.forEach { table -> assertEquals(4, table.playerIds.map { teamOf[it] }.toSet().size, "$table") }
    }

    @Test
    fun aPersonIsDraggedByTheHandleToAnotherTeam() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams)
        showScreen(world)
        listOf(1, 2, 3, 5).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        see("playerCountTeamsStatus").assertTextEquals("Incomplete teams: 2.")

        val handle = onNodeWithTag("playerCountDrag-4").fetchSemanticsNode().boundsInRoot
        val target = onNodeWithTag("playerCountTeam-2").fetchSemanticsNode().boundsInRoot
        onNodeWithTag("playerCountDrag-4").performTouchInput {
            down(center)
            moveBy(Offset(0f, (target.center.y - handle.center.y) / 2), delayMillis = 50)
            moveBy(Offset(0f, (target.center.y - handle.center.y) / 2), delayMillis = 50)
            up()
        }
        waitForIdle()
        see("playerCountTeamsStatus").assertTextEquals("Every team has 4 players.")
        click("playerCountTeamsContinue")
        onNodeWithTag("playerCountTeamChanges-0").assertTextEquals("#4 · Name 4 → Team 2")
    }

    @Test
    fun anotherChoiceOfWhoLeavesForgetsTheMoves() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams)
        showScreen(world)
        listOf(1, 2, 3, 5).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        click("playerCountPropose")
        click("playerCountTeamsBack")
        // A whole team leaves instead: no team is incomplete, so there is no step Teams.
        listOf(5, 4).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        onNodeWithText("Make a new draw?").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountTeamChanges-0").fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithTag("playerCountStep-3").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aRefusalOfTheServerShowsItsReasonAndKeepsTheReview() = runComposeUiTest {
        val world = World(individual, slots(20))
        world.server.playerCountError = AppError.Registration(RegistrationErrorCode.TOURNAMENT_STARTED)
        showScreen(world)
        listOf(1, 2, 3, 4).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        makeTheDraw()
        waitUntil(timeoutMillis = 30_000) {
            onAllNodesWithText("The tournament already has data in its tables. The draw can no longer change.").fetchSemanticsNodes().isNotEmpty()
        }
        press()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
        onNodeWithTag("playerCountConfirm").assertIsDisplayed()
        assertEquals(20, world.store.tournaments.value.single().numPlayers)
    }

    /** Round [roundId] played by groups of 4 in slot order, with a hand on every table. */
    private fun World.played(roundId: Int, players: Int = 20) = (1..players / 4).forEach { table ->
        server.seed(syncTable(roundId = roundId, tableId = table, eastScore = "10").copy(playerIds = (1..4).map { (table - 1) * 4 + it }), syncHands("10"))
    }

    @Test
    fun aTournamentWithDataInEveryRoundExplainsWhyItCannotChange() = runComposeUiTest {
        val world = World(individual, slots(20)).apply {
            played(1)
            played(2)
        }
        show(world) { PlayerCountScreen(tournamentId = "t1", started = true, onBack = {}) }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("playerCountLocked").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("The number of players cannot change").assertIsDisplayed()
        onNodeWithText("Every round already has data in its tables", substring = true).assertIsDisplayed()
    }

    @Test
    fun duringTheTournamentPeopleLeaveAndTheRoundsLeftAreDrawnAgain() = runComposeUiTest {
        val world = World(individual.copy(numRounds = 3, hasTableData = true), slots(20)).apply { played(1) }
        showScreen(world, started = true)

        see("playerCountDuring")
        onNodeWithText("The tournament is in play. The people who leave stay in the rankings, struck through. The tables of rounds 2 to 3 are drawn again without them.").assertExists()
        // People only leave: no place for the waiting list or for more tables.
        assertTrue(onAllNodesWithTag("playerCountMore").fetchSemanticsNodes().isEmpty())
        listOf(5, 6, 7, 8).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        onNodeWithText("The tables of rounds 2 to 3.").assertExists()
        click("playerCountKeepResults-false")
        see("playerCountKeepResults-false").assertIsSelected()
        // Emails are offered, sent by default, and skipped here (Ernesto, 1-dic).
        see("playerCountSendEmails-true").assertIsSelected()
        click("playerCountSendEmails-false")
        see("playerCountSendEmails-false").assertIsSelected()
        click("playerCountConfirmButton")
        onNodeWithText("The tables of rounds 2 to 3 are drawn again.", substring = true).assertIsDisplayed()
        click("playerCountSureButton")
        waitForDone()
        onNodeWithText("Nobody got an email: tell the room. The apps already show the new tables.").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountEmailsSent").fetchSemanticsNodes().isEmpty())

        val request = world.server.playerCountRequest!!
        assertEquals(2, request.fromRound)
        assertEquals(false, request.keepResults)
        assertEquals(false, request.sendEmails)
        assertEquals(listOf(5, 6, 7, 8), request.removedSlotIds)
        // Only rounds 2 and 3, 4 tables each, and nobody meets a rival of round 1 again.
        assertEquals(listOf(2, 3), request.tables.map { it.roundId }.distinct().sorted())
        assertEquals(8, request.tables.size)
        val round1 = (1..5).map { table -> (1..4).map { (table - 1) * 4 + it }.toSet() }
        request.tables.forEach { table -> assertTrue(round1.none { it.intersect(table.playerIds.toSet()).size > 1 }, "$table") }
    }

    @Test
    fun duringTheTournamentTheEmailsGoByDefaultAndTheResultSaysWhoGotNone() = runComposeUiTest {
        val world = World(individual.copy(numRounds = 3, hasTableData = true), slots(20)).apply {
            played(1)
            server.playerCountEmails = server.playerCountEmails.copy(emailsSent = 15, noEmail = listOf("10000005"), emailFailed = listOf("10000007"))
        }
        showScreen(world, started = true)
        listOf(1, 5, 9, 13).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        onNodeWithText("Send an email to the people who stay and the people who leave").assertExists()
        see("playerCountKeepResults-true").assertIsSelected()
        makeTheDraw()
        waitForDone()
        onNodeWithText("The tables of rounds 2 to 3 have a new draw. The people who left stay in the rankings, struck through.").assertIsDisplayed()
        onNodeWithText("15 people got an email.").assertIsDisplayed()
        onNodeWithText("#5 · Name 5").assertIsDisplayed()
        onNodeWithText("#7 · Name 7").assertIsDisplayed()
        assertTrue(onAllNodesWithTag("playerCountTellRoom").fetchSemanticsNodes().isEmpty())

        val request = world.server.playerCountRequest!!
        assertEquals(true, request.sendEmails)
        assertEquals(true, request.keepResults)
        assertEquals(listOf(1, 5, 9, 13), request.removedSlotIds)
        // A whole table of round 1 never sits again: everyone left meets new rivals.
        val round1 = (1..5).map { table -> (1..4).map { (table - 1) * 4 + it }.toSet() }
        request.tables.forEach { table -> assertTrue(round1.none { it.intersect(table.playerIds.toSet()).size > 1 }, "$table") }
    }

    @Test
    fun duringTheTournamentEveryTeamCanBeReorganizedByHand() = runComposeUiTest {
        val teamsTournament = individual.copy(isTeams = true, numRounds = 3, hasTableData = true)
        val teams = (1..5).map { TournamentTeam(it, "Team $it", (1..4).map { slot -> (it - 1) * 4 + slot }) }
        val world = World(teamsTournament, slots(20, isTeams = true), teams).apply {
            // Round 1 with people of 4 different teams at every table: table t has the slots t, t + 5, t + 10 and t + 15.
            (1..5).forEach { table ->
                val ids = (0 until 4).map { seat -> seat * 5 + table }
                server.seed(syncTable(roundId = 1, tableId = table, eastScore = "10").copy(playerIds = ids), syncHands("10"))
            }
        }
        showScreen(world, started = true)
        listOf(1, 2, 3, 5).forEach { click("playerCountSlot-$it") }
        click("playerCountContinue")
        see("playerCountTeamsStatus").assertTextEquals("Incomplete teams: 2.")
        // Only the incomplete teams, until every team is shown.
        if (onAllNodesWithTag("playerCountTeam-3").fetchSemanticsNodes().isNotEmpty()) throw AssertionError("team 3 shown")
        click("playerCountTeamsAll")
        see("playerCountTeamsAll").assertIsOn()
        see("playerCountTeam-3").assertExists()
        see("playerCountTeam-5").assertExists()
        // A person of a complete team goes to team 1, and team 3 is incomplete now too.
        click("playerCountMove-9")
        click("playerCountMoveTo-9-1")
        see("playerCountTeamsStatus").assertTextEquals("Incomplete teams: 3.")
        // The 4 completes team 3, and the 6, 7 and 8 complete team 1: every team has 4.
        click("playerCountMove-4")
        click("playerCountMoveTo-4-3")
        listOf(6, 7, 8).forEach {
            click("playerCountMove-$it")
            click("playerCountMoveTo-$it-1")
        }
        see("playerCountTeamsStatus").assertTextEquals("Every team has 4 players.")
        click("playerCountTeamsContinue")
        // The head referee chooses where the points of a person who changes team go.
        see("playerCountTeamPoints-true").assertIsSelected()
        // The review is long with the team changes: its choices are scrolled into view first.
        listOf("playerCountTeamPoints-false", "playerCountSendEmails-false").forEach {
            press()
            onNodeWithTag(it).performScrollTo().performClick()
            waitForIdle()
            onNodeWithTag(it).assertIsSelected()
        }
        makeTheDraw()
        waitForDone()

        val request = world.server.playerCountRequest!!
        if (request.teamPointsByRound) throw AssertionError("teamPointsByRound")
        if (request.fromRound != 2) throw AssertionError("fromRound ${request.fromRound}")
        val teamOf = request.players.associate { it.id to it.team }
        if (listOf(teamOf[9], teamOf[4], teamOf[6], teamOf[7], teamOf[8]) != listOf(1, 3, 1, 1, 1)) throw AssertionError("teams $teamOf")
        if (request.players.groupBy { it.team }.values.map { it.size } != listOf(4, 4, 4, 4)) throw AssertionError("sizes $teamOf")
        // Teammates never share a table, also in the rounds drawn again.
        request.tables.forEach { table -> if (table.playerIds.map { teamOf[it] }.toSet().size != 4) throw AssertionError("$table $teamOf") }
        if (request.tables.map { it.roundId }.distinct().sorted() != listOf(2, 3)) throw AssertionError("rounds ${request.tables}")
    }

    @Test
    fun thePeopleWhoLeftBeforeAreNotListedAgain() = runComposeUiTest {
        val players = slots(24).map { if (it.id > 20) it.copy(withdrawal = PlayerWithdrawal(fromRound = 2)) else it }
        val world = World(individual.copy(numRounds = 3, hasTableData = true), players).apply { played(1, players = 24) }
        showScreen(world, started = true)
        see("playerCountSlot-20").assertExists()
        (21..24).forEach { assertTrue(onAllNodesWithTag("playerCountSlot-$it").fetchSemanticsNodes().isEmpty(), "slot $it") }
        listOf(17, 18, 19, 20).forEach { click("playerCountSlot-$it") }
        see("playerCountChosen").assertTextEquals("Marked: 4. Tables that leave: 1.")
        click("playerCountContinue")
        click("playerCountSendEmails-false")
        makeTheDraw()
        waitForDone()
        val request = world.server.playerCountRequest!!
        assertEquals((1..16).toList(), request.players.map { it.id }.sorted())
        assertEquals(listOf(17, 18, 19, 20), request.removedSlotIds)
    }

    @Test
    fun duringTheTournamentPeopleOnlyLeaveInWholeTables() = runComposeUiTest {
        val world = World(individual.copy(numRounds = 3, hasTableData = true), slots(20)).apply { played(1) }
        showScreen(world, started = true)
        listOf(1, 2, 3).forEach { click("playerCountSlot-$it") }
        see("playerCountContinue").assertIsNotEnabled()
        click("playerCountSlot-4")
        see("playerCountContinue").assertIsEnabled()
        // 16 is the minimum: nobody else can leave.
        see("playerCountSlot-5").assertIsNotEnabled()
        assertTrue(onAllNodesWithTag("playerCountMore").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theLastRoundLeftIsNamedAlone() = runComposeUiTest {
        val world = World(individual.copy(hasTableData = true), slots(20)).apply { played(1) }
        showScreen(world, started = true)
        see("playerCountDuring")
        onNodeWithText("The tournament is in play. The people who leave stay in the rankings, struck through. The tables of round 2 are drawn again without them.").assertExists()
    }

    @Test
    fun aFinishedTournamentExplainsWhyItCannotChange() = runComposeUiTest {
        val finished = individual.copy(isCompleted = true)
        show(World(finished, slots(20))) { PlayerCountScreen(tournamentId = "t1", onBack = {}) }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("The tournament is finished.").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aTournamentWithoutItsDrawExplainsWhyItCannotChange() = runComposeUiTest {
        show(World(individual.copy(drawPending = true), slots(20))) { PlayerCountScreen(tournamentId = "t1", onBack = {}) }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("The tournament has no draw yet.", substring = true).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aFailedLoadOfThePlayersSaysWhy() = runComposeUiTest {
        val world = World(individual, slots(20)).apply { server.failPlayers = true }
        show(world) { PlayerCountScreen(tournamentId = "t1", onBack = {}) }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun editTournamentOpensItFromTheDataTab() = runComposeUiTest {
        val world = World(individual, slots(20))
        world.store.adminStatus.value = AdminStatus("u1", GlobalUserRole.SUPER_ADMIN)
        var opened: Tournament? = null
        show(world) { EditTournamentDialog(tournament = individual, onDismiss = {}, onPlayerCount = { opened = it }) }
        waitForIdle()
        press()
        waitForIdle()
        // The data are at the end of the form, below the fold.
        onNodeWithTag("changePlayerCount").performScrollTo().performClick()
        waitForIdle()
        assertEquals("t1", opened?.id)
    }

    @Test
    fun playersOpensTheScreenOfAnAdmin() = runComposeUiTest {
        val world = World(individual, slots(20))
        show(world) {
            val navController = rememberNavController()
            NavHost(navController, startDestination = PlayersRoute("t1")) {
                composable<PlayersRoute> { PlayersScreen(navController, "t1") }
                composable<PlayerCountRoute> { entry ->
                    val args = entry.toRoute<PlayerCountRoute>()
                    PlayerCountScreen(args.tournamentId, args.started, onBack = { navController.popBackStack() })
                }
            }
        }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Number of players").fetchSemanticsNodes().isNotEmpty() }
        press()
        onNodeWithText("Number of players").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("playerCountList").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun playersHidesItFromAnAccountWithoutTheRightToConfigure() = runComposeUiTest {
        val editorView = individual.copy(permissions = allPermissions - Permission.TOURNAMENT_CONFIGURE)
        val world = World(editorView, slots(20))
        show(world, GlobalUserRole.EDITOR) { PlayersScreen(rememberNavController(), "t1") }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Open").fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        assertTrue(onAllNodesWithText("Number of players").fetchSemanticsNodes().isEmpty())
    }
}
