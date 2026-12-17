package com.etologic.mahjongtournamentsuite.player

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.MyTournamentSlot
import com.etologic.mahjongtournamentsuite.domain.usecase.Standing
import com.etologic.mahjongtournamentsuite.player.screenshots.MineTournamentRepository
import com.etologic.mahjongtournamentsuite.player.screenshots.PlayerFrame
import com.etologic.mahjongtournamentsuite.player.screenshots.playerModules
import com.etologic.mahjongtournamentsuite.player.screenshots.waitForText
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotStatisticsRepository
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The list of tournaments of the start screen: an empty list, the logo of the association and the places of the player. */
@OptIn(ExperimentalTestApi::class)
class TournamentsListUiTest {
    private var liveOpenedBefore = false

    /** The start screen opens on Mine once per run of the app: these tests start after that, and leave it as it was. */
    @BeforeTest
    fun afterTheFirstOpening() {
        liveOpenedBefore = StartTab.liveOpened
        StartTab.liveOpened = true
    }

    @AfterTest
    fun restore() {
        StartTab.liveOpened = liveOpenedBefore
    }

    @Test
    fun anEmptyListSaysThatThereAreNoTournamentsYet() = runComposeUiTest {
        val server = ScreenshotTournamentRepository(tournaments = emptyList())
        setContent { PlayerFrame(modules = { playerModules(tournaments = server) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("No tournaments yet")
    }

    @Test
    fun aTournamentWithTheLogoOfItsAssociationShowsIt() = runComposeUiTest {
        val withLogo = ScreenshotData.tournaments.map { it.copy(associationLogoUrl = "https://example.test/logo-${it.id}.png") }
        val server = ScreenshotTournamentRepository(tournaments = withLogo)
        setContent { PlayerFrame(modules = { playerModules(tournaments = server) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitUntil(timeoutMillis = 10_000) {
            onAllNodesWithContentDescription("Logo of Madrid Open 2026").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theOwnTournamentsThatStartedAskForThePlacesOfThePlayer() = runComposeUiTest {
        val asked = mutableListOf<List<String>>()
        val server = object : ScreenshotTournamentRepository() {
            override suspend fun listMyTournamentSlots() = AppResult.Success(
                listOf(MyTournamentSlot(ScreenshotData.ONGOING, 1, 1), MyTournamentSlot(ScreenshotData.COMPLETED, 2, 0)),
            )
        }
        val statistics = object : ScreenshotStatisticsRepository() {
            override suspend fun loadStandings(emaId: String?, tournamentIds: List<String>): AppResult<Map<String, Standing>> {
                asked += tournamentIds
                return AppResult.Success(tournamentIds.take(1).associateWith { Standing(rank = 3, of = 16, points = 5.0, score = 120, teamRank = 2) })
            }
        }
        setContent {
            PlayerFrame(modules = { playerModules(tournaments = server, statistics = statistics) }, dark = false) { nav -> TournamentsScreen(nav) }
        }

        waitForText("Madrid Open 2026", substring = true)
        waitUntil(timeoutMillis = 10_000) { asked.isNotEmpty() }
        waitForIdle()
        assertEquals(setOf(ScreenshotData.ONGOING, ScreenshotData.COMPLETED), asked.flatten().toSet())
    }

    @Test
    fun aSearchThatFindsNothingSaysThatNoneMatches() = runComposeUiTest {
        val server = ScreenshotTournamentRepository()
        setContent { PlayerFrame(modules = { playerModules(tournaments = server) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("Madrid Open 2026", substring = true)
        onNodeWithTag(TOURNAMENT_SEARCH_TAG).performTextInput("zzzz")
        waitForText("No tournament matches the filters.")
    }

    /**
     * The own tournaments have a tab of their own (2026-12-09): My tournaments lists only them, with the ribbon of the
     * mark. Without an own tournament the tab says how to get one.
     */
    @Test
    fun theMyTournamentsTabListsOnlyTheOwnTournaments() = runComposeUiTest {
        val server = object : ScreenshotTournamentRepository() {
            override suspend fun listMyTournamentSlots() = AppResult.Success(listOf(MyTournamentSlot(ScreenshotData.COMPLETED, 2, 0)))
        }
        setContent { PlayerFrame(modules = { playerModules(tournaments = server) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("Paris Classic 2026")
        onNode(hasText("Mine") and hasClickAction()).performClick()
        waitForText("Lisbon Cup 2025")
        waitForIdle()
        onNodeWithText("Paris Classic 2026").assertDoesNotExist()
        onNodeWithTag("tournament-mark").assertExists()
    }

    /** "Playing" only while the tournament is in progress: a drawn tournament that has not started says "Registered" (16-dic-2026). */
    /** An account that plays a tournament now opens on My tournaments, once each time the app starts. */
    @Test
    fun anAccountThatPlaysNowOpensOnMyTournaments() = runComposeUiTest {
        // The first opening of this run of the app.
        PlayerProcessStateForTests.reset()
        setContent { PlayerFrame(modules = { playerModules(tournaments = MineTournamentRepository()) }, dark = false) { nav -> TournamentsScreen(nav) } }
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText("Mine") and isSelected()).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun theRibbonSaysPlayingOnlyWhileTheTournamentIsInProgress() = runComposeUiTest {
        // The dates make the status: the ongoing one ends in 2099, so it is in progress.
        val tournaments = ScreenshotData.tournaments.map { if (it.id == ScreenshotData.ONGOING) it.copy(eventEndDate = "2099-12-31") else it }
        val server = object : ScreenshotTournamentRepository(tournaments = tournaments) {
            override suspend fun listMyTournamentSlots() = AppResult.Success(
                listOf(
                    MyTournamentSlot(ScreenshotData.ONGOING, 1, 1),
                    MyTournamentSlot(ScreenshotData.COMPLETED, 2, 0),
                    MyTournamentSlot(ScreenshotData.UPCOMING, 3, 0),
                ),
            )
        }
        setContent { PlayerFrame(modules = { playerModules(tournaments = server) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("Paris Classic 2026")
        onNode(hasText("Mine") and hasClickAction()).performClick()
        waitForText("Lisbon Cup 2025")
        waitForIdle()
        assertEquals(1, onAllNodesWithContentDescription("Playing").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithContentDescription("Played").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithContentDescription("Registered").fetchSemanticsNodes().size)
    }

    @Test
    fun theMyTournamentsTabWithoutOwnTournamentsSaysSo() = runComposeUiTest {
        setContent { PlayerFrame(modules = { playerModules() }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("Paris Classic 2026")
        onNode(hasText("Mine") and hasClickAction()).performClick()
        waitForText("You have no tournaments yet")
    }

    @Test
    fun aGuestHasNoMyTournamentsTab() = runComposeUiTest {
        setContent { PlayerFrame(modules = { playerModules(account = null) }, dark = false) { nav -> TournamentsScreen(nav) } }

        waitForText("Paris Classic 2026")
        onNodeWithText("Mine").assertDoesNotExist()
    }
}
