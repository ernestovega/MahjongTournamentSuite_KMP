package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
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
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryEvent
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryParam
import com.etologic.mahjongtournamentsuite.domain.telemetry.TelemetryRankingControlAction
import com.etologic.mahjongtournamentsuite.domain.usecase.CalculateTournamentRankingsUseCase
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.LocalCompactLayout
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.language.AppLanguage
import com.etologic.mahjongtournamentsuite.presentation.presenter.RankingPresenter
import com.etologic.mahjongtournamentsuite.presentation.telemetry.LocalTelemetry
import com.etologic.mahjongtournamentsuite.presentation.telemetry.RecordingTelemetry
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

/** The tournament that the control screen changes: what it hides from the players and whether it revealed it. */
class PlayersAppWorld(var tournament: Tournament, private val failing: Boolean = false) {
    val calls = mutableListOf<String>()

    fun hide(round: Int): AppResult<Unit> {
        calls += "hide:$round"
        if (failing) return AppResult.Failure(AppError.Network)
        tournament = tournament.copy(hideResultsFromRound = round.takeIf { it > 0 })
        return AppResult.Success(Unit)
    }

    fun reveal(revealed: Boolean): AppResult<Unit> {
        calls += "reveal:$revealed"
        tournament = tournament.copy(resultsRevealed = revealed)
        return AppResult.Success(Unit)
    }
}

/** The ranking screen stays still while it is open. It loads once and asks the server nothing more. */
@OptIn(ExperimentalTestApi::class)
class RankingScreenUiTest {
    private fun server() = FakeTournamentRepository().apply {
        tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 1))
        players = (1..4).map { TournamentPlayer(id = it, name = "Player $it", team = 0) }
        seed(syncTable(version = 1, roundId = 1, tableId = 1))
    }

    /** A tournament played today with one table scored, so the ranking has pages. */
    private fun playedToday() = FakeTournamentRepository().apply {
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()
        tournaments = listOf(
            Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 1, eventStartDate = today, eventEndDate = today),
        )
        players = (1..4).map { TournamentPlayer(id = it, name = "Player $it", team = 0) }
        seed(
            syncTable(version = 1, roundId = 1, tableId = 1, eastScore = "48")
                .copy(playerSouthScore = "-16", playerWestScore = "-16", playerNorthScore = "-16"),
            syncHands(score = "24").mapIndexed { index, hand ->
                if (index == 0) hand.copy(playerWinnerId = "1", playerLooserId = "2", isDone = true, isChickenHand = true) else hand
            },
        )
    }

    /** [playedToday] with a second round scored too, to choose between rounds. */
    private fun twoRoundsPlayedToday() = playedToday().apply {
        tournaments = tournaments.map { it.copy(numRounds = 2) }
        seed(
            syncTable(version = 1, roundId = 2, tableId = 1, eastScore = "-16")
                .copy(playerSouthScore = "48", playerWestScore = "-16", playerNorthScore = "-16"),
            syncHands(score = "24").mapIndexed { index, hand ->
                if (index == 0) hand.copy(playerWinnerId = "2", playerLooserId = "1", isDone = true) else hand
            },
        )
    }

    /** A screen that is on: the check for new hands waits while the screen is hidden. */
    private class ShownScreen : LifecycleOwner {
        private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry

        /** Hides the screen (a tab in the background) or shows it again. */
        fun shown(value: Boolean) {
            registry.currentState = if (value) Lifecycle.State.RESUMED else Lifecycle.State.CREATED
        }
    }

    private var screen = ShownScreen()

    /** The buttons ignore a second press within a short time; the tests move this clock past it. */
    private val pressClock = TestTimeSource()

    /** The analytics events of the screens under test. */
    private val telemetry = RecordingTelemetry()

    private fun androidx.compose.ui.test.ComposeUiTest.show(
        server: FakeTournamentRepository,
        compact: Boolean = false,
        /** The other window: the control screen beside the projected ranking, which then has no buttons. */
        withControl: Boolean = false,
        /** The control screen alone, with no projected ranking open. */
        controlOnly: Boolean = false,
        /** The tournament of the control screen, with its results hidden in the player app or not. */
        playersApp: PlayersAppWorld? = null,
    ) {
        setContent {
            val themeController = ThemeController(ThemePreference.Light, false, {})
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { server }
                            single<PlayerRepository> { NoPlayersRepository() }
                            factory { RankingPresenter(get(), get(), CalculateTournamentRankingsUseCase(), get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(
                    LocalThemeController provides themeController,
                    LocalCompactLayout provides compact,
                    LocalLifecycleOwner provides screen,
                    LocalPressTimeSource provides pressClock,
                    LocalTelemetry provides telemetry,
                ) {
                    if (controlOnly) {
                        if (playersApp == null) {
                            RankingControlScreen(tournamentId = "t1", onOpenProjection = {}, onBack = {})
                        } else {
                            RankingControlScreen(
                                tournamentId = "t1",
                                onOpenProjection = {},
                                onBack = {},
                                loadTournament = { playersApp.tournament },
                                setHideResultsFromRound = playersApp::hide,
                                setResultsRevealed = playersApp::reveal,
                            )
                        }
                    } else if (withControl) {
                        Row {
                            Box(Modifier.weight(1f)) { ProvideProjectionLanguage(Projection.RANKING) { RankingStandaloneScreen(tournamentId = "t1", separateControls = true) } }
                            Box(Modifier.weight(1f)) { RankingControlScreen(tournamentId = "t1", onOpenProjection = {}, onBack = {}) }
                        }
                    } else {
                        RankingStandaloneScreen(tournamentId = "t1", separateControls = false)
                    }
                }
            }
        }
    }

    @Test
    fun theProjectionHasItsOwnLanguageAndTheControlKeepsTheOneOfTheApp() = runComposeUiTest {
        RankingDisplayLink.reset()
        ProjectionLanguages.reset()
        show(playedToday(), withControl = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }

        // English by default; the organizer chooses Spanish for the room (Ernesto, 2026-11-29).
        ProjectionLanguages.set(Projection.RANKING, AppLanguage.Spanish)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Puntos").fetchSemanticsNodes().isNotEmpty() }
        assertTrue(onAllNodesWithText("Hide the top 3").fetchSemanticsNodes().isNotEmpty(), "the control stays in the language of the app")

        // The choice is saved on the device: back to English, so other runs start from the default.
        ProjectionLanguages.set(Projection.RANKING, AppLanguage.English)
        RankingDisplayLink.reset()
    }

    @Test
    fun loadsAllTablesOnceWhenItOpens() = runComposeUiTest {
        val server = server()

        show(server)
        waitForIdle()

        assertEquals(1, server.calls.count { it.startsWith("all") })
        assertEquals("all CACHED", server.calls.first { it.startsWith("all") })
    }

    @Test
    fun theRoomNeverSeesWhichDataItHolds() = runComposeUiTest {
        val server = server()
        show(server)
        waitForIdle()

        // The line of the data is in the Ranking control, never on the projection (Ernesto, 2026-12-01).
        assertTrue(onAllNodesWithText("Results r1 · loaded ", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun makesNoRequestAtAllWhileItStaysOpen() = runComposeUiTest {
        val server = server()
        show(server)
        waitForIdle()
        val callsAfterOpening = server.calls.toList()

        mainClock.advanceTimeBy(60_000)
        waitForIdle()

        assertEquals(callsAfterOpening, server.calls, "no table, manifest or list request after the first load")
        assertTrue(server.calls.none { it == "manifest" })
    }

    @Test
    fun otherUsersSavesDoNotChangeAnOpenRanking() = runComposeUiTest {
        val server = server()
        show(server)
        waitForIdle()
        val callsAfterOpening = server.calls.toList()

        server.otherUserSaves(1, 1, handScore = "24")
        mainClock.advanceTimeBy(30_000)
        waitForIdle()

        assertEquals(callsAfterOpening, server.calls)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.press(description: String) {
        onAllNodesWithContentDescription(description).onFirst().performClick()
        pressClock += 1.seconds
        mainClock.advanceTimeBy(600)
        waitForIdle()
    }

    @Test
    fun theControlsPageTheListAndChangeItsRows() = runComposeUiTest {
        show(server())
        waitForIdle()

        press("Start automatic paging")
        // The countdown runs while the list pages by itself.
        mainClock.advanceTimeBy(31_000)
        waitForIdle()
        press("Pause automatic paging")
        press("Next ranking list")
        press("Previous ranking list")
        // The buttons are a bar at the bottom on every screen; the other settings open in its sheet (Ernesto, 2026-11-29).
        press("Settings")
        press("Show more rows")
        press("Show fewer rows")
        onAllNodesWithText("Show first 3").onFirst().performClick()
        waitForIdle()

        onAllNodesWithText("Show first 3").onFirst().assertExists()
    }

    @Test
    fun aFailedLoadShowsTheError() = runComposeUiTest {
        show(server().apply { failPlayers = true })
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
        waitForIdle()
    }

    @Test
    fun aRankingWithResultsPagesByItself() = runComposeUiTest {
        val server = playedToday()
        show(server)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }

        press("Start automatic paging")
        repeat(4) {
            mainClock.advanceTimeBy(16_000)
            waitForIdle()
        }
        press("Pause automatic paging")
        onNodeWithContentDescription("Start automatic paging").assertExists()
    }

    @Test
    fun thePrizeGivingRevealsTheTopThreeOneByOneFromTheThird() = runComposeUiTest {
        show(playedToday())
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
        fun shown(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()

        // The winner and the next two hide behind "???" until the organizer reveals them.
        assertTrue(!shown("PLAYER 1"))
        // In the last round the podium has the first screen to itself (Ernesto, 2026-11-30).
        assertTrue(!shown("PLAYER 2") && !shown("PLAYER 4"))
        onNodeWithText("Reveal 3rd place").performClick()
        pressClock += 1.seconds
        waitForIdle()
        onNodeWithText("Reveal 2nd place").performClick()
        pressClock += 1.seconds
        waitForIdle()
        assertTrue(!shown("PLAYER 1"), "the winner is the last one")
        onNodeWithText("Reveal 1st place").performClick()
        pressClock += 1.seconds
        waitForIdle()

        assertTrue(shown("PLAYER 1"))
        assertTrue(!shown("Reveal 1st place") && !shown("Reveal 3rd place"))
    }

    @Test
    fun theControlScreenRunsTheProjectedRankingThatHasNoButtons() = runComposeUiTest {
        RankingDisplayLink.reset()
        show(playedToday(), withControl = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
        fun shown(text: String) = onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        fun click(text: String) {
            // The cards stand on the edge of a tile (2026-12-09): a button may be below the window, so it scrolls to it.
            onAllNodesWithText(text).onFirst().performScrollTo().performClick()
            pressClock += 1.seconds
            mainClock.advanceTimeBy(600)
            waitForIdle()
        }

        // The projection has no buttons: the control screen holds them, and it starts playing.
        onNodeWithTag("ranking_control_hide_top_players").assertExists()
        assertTrue(onAllNodesWithContentDescription("Pause automatic paging").fetchSemanticsNodes().size == 1)
        assertTrue(!shown("PLAYER 1"))

        onNodeWithTag("ranking_control_reveal_players").performScrollTo().performClick()
        pressClock += 1.seconds
        mainClock.advanceTimeBy(600)
        waitForIdle()
        // A reveal stops the paging, so the room keeps looking at the podium.
        assertTrue(onAllNodesWithContentDescription("Start automatic paging").fetchSemanticsNodes().size == 1)
        // One button per place (Ernesto, 2026-11-29): the 3rd is revealed, the 2nd is next, the 1st waits.
        assertTrue(onAllNodesWithContentDescription("3rd revealed").fetchSemanticsNodes().isNotEmpty())
        click("Reveal 2nd")
        assertTrue(!shown("PLAYER 1"))
        click("Reveal 1st")
        assertTrue(shown("PLAYER 1"))
        assertTrue(onAllNodesWithContentDescription("1st revealed").fetchSemanticsNodes().isNotEmpty())
        // A revealed place pressed hides it again, for a reveal by mistake (Ernesto, 2026-11-29).
        // The click action and a wait for the change, not a touch and waitForIdle: on the iOS simulator, after that
        // touch on the same button, waitForIdle never ended (the test hung for its minute).
        onAllNodesWithContentDescription("1st revealed").onFirst().performSemanticsAction(SemanticsActions.OnClick)
        pressClock += 1.seconds
        mainClock.advanceTimeBy(600)
        waitUntil(timeoutMillis = 5_000) { !shown("PLAYER 1") }
        click("Reveal 1st")
        assertTrue(shown("PLAYER 1"))

        // The theme of the projection.
        listOf("Dark", "Light", "System").forEach { theme ->
            onAllNodes(hasText(theme) and hasClickAction()).onLast().performScrollTo().performClick()
            mainClock.advanceTimeBy(600)
            waitForIdle()
        }

        // The button of a list puts it on the screen.
        pressClock += 1.seconds
        onNodeWithTag("ranking_control_page_chicken-hands").performScrollTo().performClick()
        mainClock.advanceTimeBy(600)
        waitForIdle()
        onNodeWithTag("ranking_control_on_screen").assertTextEquals("Chicken hands")
        // Back and on, one screen at a time: each list here takes one, so the steps go from list to list.
        fun step(tag: String) {
            pressClock += 1.seconds
            onNodeWithTag(tag).performScrollTo().performClick()
            mainClock.advanceTimeBy(600)
            waitForIdle()
        }
        step("ranking_control_previous")
        onNodeWithTag("ranking_control_on_screen").assertTextEquals("Players")
        step("ranking_control_next")
        onNodeWithTag("ranking_control_on_screen").assertTextEquals("Chicken hands")
        // Each control counts once in the analytics; the theme does not count.
        assertEquals(
            listOf(
                TelemetryRankingControlAction.PLACE_REVEALED,
                TelemetryRankingControlAction.PLACE_REVEALED,
                TelemetryRankingControlAction.PLACE_REVEALED,
                TelemetryRankingControlAction.PLACE_HIDDEN,
                TelemetryRankingControlAction.PLACE_REVEALED,
                TelemetryRankingControlAction.LIST_SHOWN,
                TelemetryRankingControlAction.PAGE_STEPPED,
                TelemetryRankingControlAction.PAGE_STEPPED,
            ),
            telemetry.events.filter { it.first == TelemetryEvent.RANKING_CONTROL }.map { it.second[TelemetryParam.ACTION] },
        )
        RankingDisplayLink.reset()
    }

    @Test
    fun onAPhoneTheSettingsOpenInASheet() = runComposeUiTest {
        show(playedToday(), compact = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }

        press("Settings")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Show first 3").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun FakeTournamentRepository.checks() = calls.count { it == "tournaments IF_CHANGED" }

    private fun androidx.compose.ui.test.ComposeUiTest.pass(seconds: Int) {
        mainClock.advanceTimeBy(seconds * 1_000L)
        waitForIdle()
    }

    @Test
    fun onTheDayOfTheTournamentTheRankingChecksForNewHandsEvery15Seconds() = runComposeUiTest {
        val server = playedToday()
        show(server)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
        assertEquals(0, server.checks())

        pass(14)
        assertEquals(0, server.checks(), "a check before 15 s: ${server.calls}")
        pass(2)
        assertEquals(1, server.checks(), "no check after 15 s: ${server.calls}")
        pass(15)
        assertEquals(2, server.checks())
    }

    @Test
    fun aHiddenRankingDoesNotCheckAndChecksAtOnceWhenItShowsAgain() = runComposeUiTest {
        val server = playedToday()
        show(server)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }

        runOnIdle { screen.shown(false) }
        pass(60)
        assertEquals(0, server.checks(), "a hidden screen checked: ${server.calls}")

        runOnIdle { screen.shown(true) }
        pass(1)
        assertEquals(1, server.checks())
    }

    @Test
    fun anotherDayTheRankingChecksEveryFiveMinutes() = runComposeUiTest {
        val server = server()
        show(server)
        waitForIdle()

        pass(4 * 60 + 50)
        assertEquals(0, server.checks())
        pass(20)
        assertEquals(1, server.checks(), "no check after 5 minutes: ${server.calls}")
    }

    @Test
    fun aRankingHiddenFromThePublicAsksBeforeItShows() = runComposeUiTest {
        val server = playedToday().apply { tournaments = tournaments.map { it.copy(hideResultsFromRound = 1, resultsHiddenFromRound = 1) } }
        show(server)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("The results are hidden from the public").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText("Points").assertCountEquals(0)

        onNodeWithText("Show here anyway").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aProjectionOutOfSightWarnsTheControlAndItsCountdownWaits() = runComposeUiTest {
        RankingDisplayLink.reset()
        show(playedToday(), withControl = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag("ranking_control_projection_hidden").assertCountEquals(0)

        runOnIdle { screen.shown(false) }
        waitForIdle()
        onNodeWithTag("ranking_control_projection_hidden").assertExists()
        // The control shows it paused, and its play button waits for the projection.
        onNodeWithTag("ranking_control_play").assertIsNotEnabled()
        onAllNodesWithText("Paused", substring = true).onFirst().assertExists()
        val left = RankingDisplayLink.status.value.getValue("t1").remainingSeconds
        pass(30)
        assertEquals(left, RankingDisplayLink.status.value.getValue("t1").remainingSeconds, "the countdown went on out of sight")

        runOnIdle { screen.shown(true) }
        waitForIdle()
        onAllNodesWithTag("ranking_control_projection_hidden").assertCountEquals(0)
        onNodeWithTag("ranking_control_play").assertIsEnabled()
        pass(2)
        assertTrue(RankingDisplayLink.status.value.getValue("t1").remainingSeconds < left, "the countdown did not go on")
    }

    @Test
    fun theControlChoosesTheRoundWhoseRankingShows() = runComposeUiTest {
        RankingDisplayLink.reset()
        show(twoRoundsPlayedToday(), withControl = true)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Points").fetchSemanticsNodes().isNotEmpty() }
        val last = RankingDisplayLink.status.value.getValue("t1").roundsWithResults.last()
        assertEquals(last, RankingDisplayLink.status.value.getValue("t1").round)
        onNodeWithTag("round_tabs").assertExists()
        // A round with no results yet cannot be chosen.
        RankingDisplayLink.status.value.getValue("t1").numRounds.takeIf { it > last }?.let { onNodeWithTag("round_tab_${last + 1}").assertIsNotEnabled() }

        onNodeWithTag("round_tab_$last").performClick()
        waitForIdle()
        assertEquals(null, RankingDisplayLink.control("t1").round, "the last round follows the new results")

        // Another round asks first, because the room sees the change (Ernesto, 2026-11-30).
        assertEquals(2, last)
        run {
            onNodeWithTag("round_tab_${last - 1}").performClick()
            onNodeWithText("Show the ranking after round ${last - 1}?").assertExists()
            onAllNodesWithTag(DIALOG_CLOSE_TAG).onLast().performClick()
            waitForIdle()
            assertEquals(null, RankingDisplayLink.control("t1").round, "a cancelled change keeps the round")
            onNodeWithTag("round_tab_${last - 1}").performClick()
            onNodeWithText("Change round", ignoreCase = true).performClick()
            waitForIdle()
            assertEquals(last - 1, RankingDisplayLink.control("t1").round)
        }
        // Back to the last round: it asks too, and then follows the new results again.
        onNodeWithTag("round_tab_$last").performClick()
        onNodeWithText("will follow the new results", substring = true).assertExists()
        onNodeWithText("Change round", ignoreCase = true).performClick()
        waitForIdle()
        assertEquals(null, RankingDisplayLink.control("t1").round)
    }

    @Test
    fun withoutTheProjectionTheControlAsksToOpenIt() = runComposeUiTest {
        RankingDisplayLink.reset()
        show(playedToday(), controlOnly = true)

        onNodeWithTag("ranking_control_not_open").assertExists()
        pressClock += 1.seconds
        onAllNodes(hasText("Open projection") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun anotherRoundHiddenInTheSettingsIsNamedInTheSwitchOfThePlayersApp() = runComposeUiTest {
        RankingDisplayLink.reset()
        val world = PlayersAppWorld(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 2, hideResultsFromRound = 1))
        show(server(), controlOnly = true, playersApp = world)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_hide_last_round").fetchSemanticsNodes().isNotEmpty() }
        assertInfoTip("from round 1 on", substring = true)
    }

    private fun androidx.compose.ui.test.ComposeUiTest.pressTag(tag: String) {
        pressClock += 1.seconds
        onNodeWithTag(tag, useUnmergedTree = true).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun theControlHidesTheLastRoundFromThePlayersAndRevealsItAtThePrizeGiving() = runComposeUiTest {
        RankingDisplayLink.reset()
        val world = PlayersAppWorld(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 2))
        show(server(), controlOnly = true, playersApp = world)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_hide_last_round").fetchSemanticsNodes().isNotEmpty() }
        pressTag("ranking_control_hide_last_round")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_reveal_results", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        pressTag("ranking_control_reveal_results")
        pressClock += 1.seconds
        onAllNodes(hasText("Reveal results") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_hide_again", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        pressTag("ranking_control_hide_again")
        pressClock += 1.seconds
        onAllNodes(hasText("Hide again") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_reveal_results", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf("hide:2", "reveal:true", "reveal:false"), world.calls)
    }

    @Test
    fun aChangeOfThePlayersAppThatFailsSaysSo() = runComposeUiTest {
        RankingDisplayLink.reset()
        val world = PlayersAppWorld(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 4, numRounds = 2), failing = true)
        show(server(), controlOnly = true, playersApp = world)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag("ranking_control_hide_last_round").fetchSemanticsNodes().isNotEmpty() }
        pressTag("ranking_control_hide_last_round")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(listOf("hide:2"), world.calls)
    }
}
