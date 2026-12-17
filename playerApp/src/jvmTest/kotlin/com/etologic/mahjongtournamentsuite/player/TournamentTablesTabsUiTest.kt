package com.etologic.mahjongtournamentsuite.player

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.player.screenshots.MineTournamentRepository
import com.etologic.mahjongtournamentsuite.player.screenshots.PlayerFrame
import com.etologic.mahjongtournamentsuite.player.screenshots.playerModules
import com.etologic.mahjongtournamentsuite.presentation.components.RESULTS_ROW_TAG
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** The tabs of a tournament, for a guest, an account without a player and a player. */
@OptIn(ExperimentalTestApi::class)
class TournamentTablesTabsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private fun ComposeUiTest.show(
        account: com.etologic.mahjongtournamentsuite.domain.model.UserProfile?,
        myTables: Boolean = false,
        tournaments: TournamentRepository = ScreenshotTournamentRepository(),
    ) {
        setContent { PlayerFrame({ playerModules(account = account, tournaments = tournaments) }, dark = false) { nav -> TournamentScreen(nav, ONGOING, myTables = myTables) } }
        waitForText("Madrid Open 2026", substring = true)
    }

    private fun ComposeUiTest.waitForText(text: String, substring: Boolean = false) = waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.tap(text: String) {
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(text) and hasClickAction()).onFirst().performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.selected(text: String) = waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text) and isSelected()).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.hasNoTab(text: String) = assertTrue(onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isEmpty(), "no $text tab")

    /** Someone who does not play the tournament sees Info, Ranking and Tables, and opens on Info (2026-12-09). */
    @Test
    fun aGuestSeesInfoRankingAndTables() = runComposeUiTest {
        show(account = null)
        selected("Info")
        tap("Ranking")
        tap("Tables")
        hasNoTab("Me")
    }

    @Test
    fun anAccountWithoutAPlayerHasNoMeTab() = runComposeUiTest {
        show(account = ScreenshotData.playerAccount.copy(emaId = null))
        selected("Info")
        hasNoTab("Me")
    }

    /** The QR of the tournament opens Me, with the own table first, and the player moves freely from there. */
    @Test
    fun theQrOfTheTournamentOpensMeAndThePlayerMovesToTheOthers() = runComposeUiTest {
        show(account = ScreenshotData.playerAccount, myTables = true)
        selected("Me")
        tap("Tables")
        selected("Tables")
    }

    /** A player of the tournament has Me as the first tab, one tap from the own table. */
    @Test
    fun aTournamentThatThePlayerPlaysOpensOnMe() = runComposeUiTest {
        // The tournament is in play: it ends in 2099 here.
        show(account = ScreenshotData.playerAccount, tournaments = MineTournamentRepository())
        selected("Me")
    }

    /** A player of the tournament has the own page as the tab Stats, between Tables and Info (2026-12-17). */
    @Test
    fun theOwnStatisticsAreTheTabStats() = runComposeUiTest {
        show(account = ScreenshotData.playerAccount, tournaments = MineTournamentRepository())
        selected("Me")
        tap("Stats")
        // The page opens at its top, with the tabs in view, not scrolled down to the round tabs of its tables.
        selected("Stats")
        // The page of the player, with its tables round by round.
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasTestTag(TABLES_CARD_TAG)).fetchSemanticsNodes().isNotEmpty() }
        // Me no longer has a button to the own page.
        tap("Me")
        assertTrue(onAllNodesWithText("See all your stats").fetchSemanticsNodes().isEmpty())
    }

    /** Me shows all the own rounds in one table, the table of the round in play marked, and the floating Share. */
    @Test
    fun meShowsTheOwnRoundsAndTheFloatingShare() = runComposeUiTest {
        show(account = ScreenshotData.playerAccount, tournaments = MineTournamentRepository())
        selected("Me")
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasTestTag("${RESULTS_ROW_TAG}1")).fetchSemanticsNodes().isNotEmpty() }
        waitForText("Total points")
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasTestTag(SHARE_SUMMARY_FAB_TAG)).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(onAllNodes(hasTestTag(SHARE_RESULTS_FAB_TAG)).fetchSemanticsNodes().isEmpty(), "no preview dialog button")
    }
}
