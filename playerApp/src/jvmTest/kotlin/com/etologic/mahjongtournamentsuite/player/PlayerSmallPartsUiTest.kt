package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.TableHand
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.presentation.components.LocalScreenScroll
import com.etologic.mahjongtournamentsuite.presentation.components.ScreenScroll
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlinx.coroutines.runBlocking
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Small parts of the player screens: the swipe of the ranking, the Me tab before the draw and the stuck header of the hands. */
@OptIn(ExperimentalTestApi::class)
class PlayerSmallPartsUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private fun table(hands: List<TableHand> = emptyList()) = PlayerTable(
        TableState(
            roundId = 1, tableId = 1, playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1", playerSouthId = "2", playerWestId = "3", playerNorthId = "4",
            playerEastScore = "", playerSouthScore = "", playerWestScore = "", playerNorthScore = "",
            isCompleted = false, useTotalsOnly = false,
        ),
        hands,
    )

    private fun hand(id: Int, winner: String = "1", loser: String = "2", score: String = "8") = TableHand(id, winner, loser, score, false, true, "", "", "", "")

    private fun completedTable(roundId: Int, hands: List<TableHand>) = table(hands).let {
        // A completed table counts with its totals.
        it.copy(table = it.table.copy(roundId = roundId, isCompleted = true, playerEastScore = "0", playerSouthScore = "0", playerWestScore = "0", playerNorthScore = "0"))
    }

    /** The change of the level that a table gave: the skill after the round against the skill before it. */
    @Test
    fun theLevelChangeOfATableComparesTheSkillBeforeAndAfterIt() {
        // Eight hands are the least for a skill score. Player 1 wins all of round 1 and only some of round 2.
        val roundOne = completedTable(1, (1..8).map { hand(it) })
        val roundTwo = completedTable(2, (1..8).map { if (it <= 2) hand(it) else hand(it, winner = "3", loser = "1", score = "20") })
        val view = view(tables = listOf(roundOne, roundTwo)).copy(players = (1..4).associateWith { PlayerEntry(it, "P$it", country = "ESP") })
        val change = view.levelChangeAt(1, 2)
        assertTrue(change != null && change < 0, "Losing round 2 lowers the level: $change")
        // Before round 1 there was no score to compare, and no player has none at all.
        assertEquals(null, view.levelChangeAt(1, 1))
        assertEquals(null, view.levelChangeAt(null, 2))
    }

    /** A swipe to the left opens the next ranking, to the right the previous one; a short move opens nothing. */
    @Test
    fun aSidewaysSwipeChangesTheRanking() = runComposeUiTest {
        val swipes = mutableListOf<Int>()
        setContent { Box(Modifier.size(400.dp).testTag("list").rankingSwipe { swipes += it }) }
        onNodeWithTag("list").performTouchInput { swipeLeft() }
        onNodeWithTag("list").performTouchInput { swipeRight() }
        onNodeWithTag("list").performTouchInput { swipeLeft(startX = centerX, endX = centerX - 10f) }
        waitForIdle()
        assertEquals(listOf(1, -1), swipes)
    }

    private fun view(mySlotId: Int? = null, tables: List<PlayerTable> = listOf(table())) = PlayerTournamentView(
        tournament = Tournament(id = "t", name = "T", isTeams = false, numPlayers = 8, numRounds = 1),
        players = mapOf(5 to PlayerEntry(5, "Eva Mar", country = "PRT")),
        tables = tables,
        rankings = TournamentRankings(emptyList(), emptyList(), emptyList(), emptyList()),
        mySlotId = mySlotId,
    )

    /** A list of tables without tables says that there are none yet, with the text of that list. */
    @Test
    fun aListWithoutTablesSaysSo() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { TableList(view(), emptyList(), "Nothing here", {}) } }
        onNodeWithText("No tables yet").assertExists()
        onNodeWithText("Nothing here").assertExists()
    }

    /** Filters that leave no table say so, under the filters, which stay to change them. */
    @Test
    fun filtersThatLeaveNoTableSaySo() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { TableList(view(), listOf(table()), "Nothing here", {}, filterName = "small-parts") } } }
        onNodeWithTag(TABLE_STATUS_FILTER_TAG).performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Finished").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText("Finished").onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("No table matches the filters").fetchSemanticsNodes().isNotEmpty() }
    }

    /** A player of the tournament without a table yet reads that the table shows up after the draw. */
    @Test
    fun meBeforeTheDrawSaysThatTheTableComesLater() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { MeTab(view(mySlotId = 5), {}, {}, {}) } } }
        onNodeWithText("You will see your table here", substring = true).assertExists()
    }

    /** The header of the hands sticks under the top of the screen while the screen scrolls past it. */
    @Test
    fun theHeaderOfTheHandsTellsTheScreenWhereItEnds() = runComposeUiTest {
        lateinit var screen: ScreenScroll
        setContent {
            MtsTheme(useDarkTheme = false) {
                val state = rememberScrollState()
                screen = remember(state) { ScreenScroll(state) }
                CompositionLocalProvider(LocalScreenScroll provides screen) {
                    Column(Modifier.size(400.dp, 300.dp).verticalScroll(state)) {
                        Spacer(Modifier.height(100.dp))
                        HandDetailsTable(table((1..20).map(::hand))) { null }
                        Spacer(Modifier.height(400.dp))
                    }
                }
            }
        }
        waitForIdle()
        assertEquals(0f, screen.pinnedHeaderEnd())
        runBlocking { screen.state.scrollTo(600) }
        waitForIdle()
        assertTrue(screen.pinnedHeaderEnd() > 0f)
    }

    /**
     * Before the first hand Me has nothing to share, so no Share button, but the row of the round still opens its
     * table: the first table of a tournament could not open from Me (17-dic-2026).
     */
    @Test
    fun beforeTheFirstHandTheRowOfMeOpensItsTable() = runComposeUiTest {
        val mine = PlayerTable(table().table.copy(playerIds = listOf(5, 2, 3, 4), playerEastId = "5"), emptyList())
        var opened: PlayerTable? = null
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { MeTab(view(mySlotId = 5, tables = listOf(mine)), { opened = it }, {}, {}) } } }
        onNodeWithTag(SHARE_SUMMARY_TAG).assertDoesNotExist()
        onNodeWithTag("results-row-1").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(mine, opened)
    }
}
