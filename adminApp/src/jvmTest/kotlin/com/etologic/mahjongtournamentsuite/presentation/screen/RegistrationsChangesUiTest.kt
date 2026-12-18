package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistration
import com.etologic.mahjongtournamentsuite.domain.model.AdminRegistrations
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.DrawAssignment
import com.etologic.mahjongtournamentsuite.domain.model.NewRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptions
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationOptionsResult
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationPhase
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationUpdate
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.presentation.TournamentRoute
import com.etologic.mahjongtournamentsuite.presentation.TournamentsRoute
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotRegistrationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** The registrations of the screenshots, where the changes of the organizer work and are written down. */
private open class ChangingRegistrations : ScreenshotRegistrationRepository() {
    val calls = mutableListOf<String>()

    private suspend fun first(): AdminRegistration = (loadAdminList(ScreenshotData.UPCOMING) as AppResult.Success).value.registrations.first()

    override suspend fun adminAdd(tournamentId: String, registration: NewRegistration): AppResult<AdminRegistration> {
        calls += "add:${registration.emaId}"
        return AppResult.Success(first())
    }

    override suspend fun adminUpdate(tournamentId: String, emaId: String, update: RegistrationUpdate): AppResult<AdminRegistration> {
        calls += "update:$emaId:${update.paid}:${update.status}"
        return AppResult.Success(first())
    }

    override suspend fun adminRemove(tournamentId: String, emaId: String, notify: Boolean): AppResult<Unit> {
        calls += "remove:$emaId:$notify"
        return AppResult.Success(Unit)
    }
}

/** What an organizer changes in the list of registrations, and what the server gets. */
@OptIn(ExperimentalTestApi::class)
class RegistrationsChangesUiTest {
    private val people = ScreenshotData.players
    private val original = Locale.getDefault()

    // The buttons ignore a second press within 500 ms of real time: the test moves this clock before each press.
    private val clock = TestTimeSource()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private fun ComposeUiTest.show(registrations: ScreenshotRegistrationRepository, waitForTheList: Boolean = true) {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules())
                modules(module { single<com.etologic.mahjongtournamentsuite.domain.repository.RegistrationRepository> { registrations } })
                allowOverride(true)
            }.koin
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {}), LocalPressTimeSource provides clock) {
                    MtsTheme(useDarkTheme = false) {
                        val navController = rememberNavController()
                        NavHost(navController, startDestination = "screen") {
                            composable("screen") { RegistrationsScreen(navController, ScreenshotData.UPCOMING) }
                            composable<TournamentsRoute> { Text("Tournaments") }
                            composable<TournamentRoute> { Text("The tournament after the draw") }
                        }
                    }
                }
            }
        }
        if (waitForTheList) {
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("With problems", substring = true).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    private fun ComposeUiTest.menuOf(index: Int) {
        clock += 1.seconds
        val person = people[index]
        onNodeWithContentDescription("More actions for ${person.firstName} ${person.lastName}".trim()).performScrollTo().performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.click(text: String, last: Boolean = false) {
        clock += 1.seconds
        val nodes = onAllNodes(hasClickAction() and hasText(text) and !hasSetTextAction())
        val node = if (last) nodes.onLast() else nodes[0]
        runCatching { node.performScrollTo() }
        node.performClick()
        waitForIdle()
    }

    @Test
    fun theOrganizerMarksAPaymentMovesChangesAndRemovesPeople() = runDesktopComposeUiTest(1024, 1300) {
        val registrations = ChangingRegistrations()
        show(registrations)
        val first = people[0].emaId
        onNodeWithTag("registration-paid-$first").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { registrations.calls.size == 1 }
        menuOf(0)
        click("Move to the waiting list", last = true)
        waitUntil(timeoutMillis = 5_000) { registrations.calls.size == 2 }
        menuOf(0)
        click("Change", last = true)
        click("Save", last = true)
        waitUntil(timeoutMillis = 5_000) { registrations.calls.size == 3 }
        menuOf(0)
        click("Remove", last = true)
        click("Remove", last = true)
        waitUntil(timeoutMillis = 5_000) { registrations.calls.size == 4 }
        assertEquals("update:$first:false:null", registrations.calls[0])
        assertEquals("update:$first:null:WAITING", registrations.calls[1])
        assertEquals(true, registrations.calls[2].startsWith("update:$first:"))
        assertEquals(true, registrations.calls[3].startsWith("remove:$first:"))
    }

    @Test
    fun aChangeThatFailsShowsTheErrorAndTheAddDialogCloses() = runDesktopComposeUiTest(1024, 1300) {
        show(ScreenshotRegistrationRepository())
        onNodeWithTag("registration-paid-${people[0].emaId}").performScrollTo().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        click("Add a person")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun aSearchThatFindsNobodySaysSo() = runDesktopComposeUiTest(1024, 1300) {
        show(ScreenshotRegistrationRepository())
        onAllNodes(hasSetTextAction())[0].performTextInput("zzzz nobody")
        waitForText("Nobody matches the search.")
    }

    @Test
    fun theLinkOfTheRegistrationsIsCopied() = runDesktopComposeUiTest(1024, 1300) {
        show(ScreenshotRegistrationRepository())
        clock += 1.seconds
        onNodeWithTag("registrations-copy-link").performScrollTo().performClick()
        waitForText("Link copied")
    }

    @Test
    fun aChangedSettingIsSavedAndTheListLoadsAgain() = runDesktopComposeUiTest(1024, 1300) {
        show(ScreenshotRegistrationRepository())
        clock += 1.seconds
        onNodeWithTag("registrations-edit-places").performScrollTo().performClick()
        waitForIdle()
        onNode(hasTestTag("registrations-places-field") and hasSetTextAction()).performTextReplacement("48")
        clock += 1.seconds
        onNodeWithTag("registrations-save-setting").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("registrations-places-field")).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun withoutRegistrationsTheScreenOffersToAddThePeople() = runDesktopComposeUiTest(1024, 1300) {
        val empty = object : ScreenshotRegistrationRepository() {
            override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> =
                (super.loadAdminList(tournamentId) as AppResult.Success).let { AppResult.Success(it.value.copy(registrations = emptyList())) }
        }
        show(empty, waitForTheList = false)
        waitForText("Nobody has registered yet")
        click("Add a person")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun theDrawDialogShowsItsProgressAndItsExplanation() = runDesktopComposeUiTest(1024, 1300) {
        var tries by mutableStateOf<Long?>(null)
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides clock) {
                MtsTheme(useDarkTheme = false) {
                    MakeDrawDialog(confirmed = 16, rounds = 4, tries = tries, onConfirm = { tries = 5 }, onDismiss = {}, backup = true)
                }
            }
        }
        click("How does the draw work?")
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("drawExplanationDialog")).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("drawExplanationDialog")).fetchSemanticsNodes().isEmpty() }
        click("Make the draw", last = true)
        waitForText("5 tries")
        waitForText("Now the second way is trying, by swaps.")
    }

    @Test
    fun aPersonAddedFromTheRegistryGoesToTheServer() = runDesktopComposeUiTest(1024, 1300) {
        val registrations = ChangingRegistrations()
        show(registrations)
        // The screenshots register the first 17 people of the registry, so the last one is free.
        val newcomer = people.last()
        click("Add a person")
        // The dialog opens with the EMA search, as in the Player app.
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("registration-ema-search")).fetchSemanticsNodes().isNotEmpty() }
        onNode(hasTestTag("registration-ema-search")).performTextInput(newcomer.emaId)
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag("ema-suggestion-${newcomer.emaId}")).fetchSemanticsNodes().isNotEmpty() }
        clock += 1.seconds
        onNode(hasTestTag("ema-suggestion-${newcomer.emaId}")).performClick()
        waitForIdle()
        click("Save", last = true)
        waitUntil(timeoutMillis = 5_000) { registrations.calls.isNotEmpty() }
        assertEquals(listOf("add:${newcomer.emaId}"), registrations.calls)
    }

    @Test
    fun theFoodRestrictionsStayHiddenUntilTheOrganizationAcceptsToUseThemOnlyForTheFood() = runDesktopComposeUiTest(1024, 1300) {
        val hidden = object : ChangingRegistrations() {
            var accepted = false

            override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> {
                val loaded = (super.loadAdminList(tournamentId) as AppResult.Success).value
                return AppResult.Success(loaded.copy(foodTermsAccepted = accepted))
            }

            override suspend fun acceptFoodTerms(tournamentId: String): AppResult<Unit> {
                calls += "food-terms"
                accepted = true
                return AppResult.Success(Unit)
            }
        }
        show(hidden)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(FOOD_TERMS_NOTICE_TAG).fetchSemanticsNodes().isNotEmpty() }
        click("Read and accept")
        waitForText("Food restrictions of the registrations")
        // Accept waits for the box.
        onNodeWithTag(FOOD_TERMS_ACCEPT_TAG).assertIsNotEnabled()
        clock += 1.seconds
        onNodeWithTag(FOOD_TERMS_CHECK_TAG).performClick()
        clock += 1.seconds
        onNodeWithTag(FOOD_TERMS_ACCEPT_TAG).assertIsEnabled().performClick()
        waitUntil(timeoutMillis = 5_000) { hidden.calls == listOf("food-terms") }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(FOOD_TERMS_NOTICE_TAG).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun aDrawThatCannotBeMadeSaysWhy() = runDesktopComposeUiTest(1024, 1300) {
        val closed = object : ScreenshotRegistrationRepository() {
            override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> =
                (super.loadAdminList(tournamentId) as AppResult.Success).let { loaded ->
                    AppResult.Success(loaded.value.copy(settings = loaded.value.settings.copy(status = RegistrationPhase.CLOSED)))
                }
        }
        show(closed)
        click("Make the draw")
        waitForText("Make the draw?")
        click("Make the draw", last = true)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText("Make the draw?").fetchSemanticsNodes().isEmpty() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aDrawThatIsMadeOpensTheTournament() = runDesktopComposeUiTest(1024, 1300) {
        // 16 people with a place and no problems, without teams: the draw can be made.
        val closed = object : ScreenshotRegistrationRepository() {
            override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> =
                (super.loadAdminList(tournamentId) as AppResult.Success).let { loaded ->
                    AppResult.Success(
                        loaded.value.copy(
                            settings = loaded.value.settings.copy(status = RegistrationPhase.CLOSED),
                            isTeams = false,
                            registrations = loaded.value.registrations.take(16).map { it.copy(status = RegistrationStatus.CONFIRMED, problems = emptyList(), teamId = null) },
                            teams = emptyList(),
                        ),
                    )
                }

            override suspend fun makeDraw(
                tournamentId: String,
                numTries: Long,
                players: List<TournamentPlayer>,
                tables: List<TournamentTable>,
                assignments: List<DrawAssignment>,
            ): AppResult<Tournament> = AppResult.Success(ScreenshotData.tournament(ScreenshotData.UPCOMING).copy(drawPending = false))
        }
        // The screen opens the tournament on the main dispatcher, which a test has only when it sets one.
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            makeTheDraw(closed)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private fun ComposeUiTest.makeTheDraw(closed: ScreenshotRegistrationRepository) {
        show(closed, waitForTheList = false)
        waitForText("Make the draw")
        click("Make the draw")
        waitForText("Make the draw?")
        click("Make the draw", last = true)
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithText("The tournament after the draw").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun anExportThatCannotOpenTheSaveDialogShowsTheError() = runDesktopComposeUiTest(1024, 1300) {
        // Without a screen the save dialog cannot open. With one it would wait for a person, so the test runs only headless.
        if (!java.awt.GraphicsEnvironment.isHeadless()) return@runDesktopComposeUiTest
        show(ScreenshotRegistrationRepository())
        click("Export CSV")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
    }

    @Test
    fun aPersonOfTheWaitingListGetsAPlaceAndASharedEmailIsWarned() = runDesktopComposeUiTest(1024, 1300) {
        val registrations = object : ChangingRegistrations() {
            override suspend fun loadAdminList(tournamentId: String): AppResult<AdminRegistrations> =
                (super.loadAdminList(tournamentId) as AppResult.Success).let { loaded ->
                    AppResult.Success(loaded.value.copy(registrations = loaded.value.registrations.mapIndexed { index, it -> if (index == 0) it.copy(sharedEmail = true) else it }))
                }
        }
        show(registrations)
        onNodeWithText("Another person uses this email. One account cannot share it.", substring = true).performScrollTo().assertExists()

        val waiting = people[14]
        val menu = hasContentDescription("More actions for ${waiting.firstName} ${waiting.lastName}".trim())
        onAllNodes(hasScrollToNodeAction()).onFirst().performScrollToNode(menu)
        menuOf(14)
        click("Give a place", last = true)

        waitUntil(timeoutMillis = 5_000) { registrations.calls.isNotEmpty() }
        assertEquals(true, registrations.calls.single().endsWith(":CONFIRMED"), registrations.calls.toString())
    }

    @Test
    fun theExtraOptionsAreMovedChangedAndRemovedAndTheEmailsAreCounted() = runDesktopComposeUiTest(1024, 1300) {
        val saved = mutableListOf<List<String>>()
        val registrations = object : ScreenshotRegistrationRepository() {
            override suspend fun updateOptions(tournamentId: String, options: RegistrationOptions): AppResult<RegistrationOptionsResult> {
                saved += options.extras.map { it.id }
                val settings = (loadAdminList(tournamentId) as AppResult.Success).value.settings
                return AppResult.Success(RegistrationOptionsResult(settings, notified = 2))
            }
        }
        show(registrations)
        fun menuOfLunch() {
            clock += 1.seconds
            onNodeWithTag("registration-extra-menu-lunch").performScrollTo().performClick()
            waitForIdle()
        }
        menuOfLunch()
        click("Move down", last = true)
        waitUntil(timeoutMillis = 5_000) { saved.size == 1 }
        assertEquals(listOf("dinner", "lunch"), saved[0].take(2))
        waitForText("Emails about the new options: 2")

        menuOfLunch()
        click("Change", last = true)
        click("Save", last = true)
        waitUntil(timeoutMillis = 5_000) { saved.size == 2 }

        menuOfLunch()
        clock += 1.seconds
        onNodeWithTag("registration-extra-remove-lunch").performClick()
        waitForIdle()
        clock += 1.seconds
        onNodeWithTag("registration-extra-remove-confirm").performClick()
        waitUntil(timeoutMillis = 5_000) { saved.size == 3 }
        assertEquals(false, "lunch" in saved[2])
    }

    @Test
    fun aNewOptionClosedWithTheCrossSavesNothingAndARefusedSaveSaysWhy() = runDesktopComposeUiTest(1024, 1300) {
        var saves = 0
        val registrations = object : ScreenshotRegistrationRepository() {
            override suspend fun updateOptions(tournamentId: String, options: RegistrationOptions): AppResult<RegistrationOptionsResult> {
                saves++
                return AppResult.Failure(com.etologic.mahjongtournamentsuite.domain.model.AppError.Network)
            }
        }
        show(registrations)
        clock += 1.seconds
        onNodeWithTag("registration-extras-add").performScrollTo().performClick()
        waitForIdle()
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
        assertEquals(0, saves)

        clock += 1.seconds
        onNodeWithTag("registration-extra-menu-lunch").performScrollTo().performClick()
        waitForIdle()
        click("Move down", last = true)
        waitUntil(timeoutMillis = 5_000) { saves == 1 }
        waitForText("Network request failed.")
    }
}
