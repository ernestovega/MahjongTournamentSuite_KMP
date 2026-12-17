package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.TableState
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The ranking of the teams, with the players of each team, and the tables of one team. */
@OptIn(ExperimentalTestApi::class)
class TeamRankingAndTablesUiTest {
    private val original = Locale.getDefault()

    @BeforeTest
    fun english() = Locale.setDefault(Locale.ENGLISH)

    @AfterTest
    fun restore() = Locale.setDefault(original)

    private val table = PlayerTable(
        TableState(
            roundId = 1, tableId = 1, playerIds = listOf(1, 2, 3, 4),
            playerEastId = "1", playerSouthId = "2", playerWestId = "3", playerNorthId = "4",
            playerEastScore = "", playerSouthScore = "", playerWestScore = "", playerNorthScore = "",
            isCompleted = false, useTotalsOnly = false,
        ),
        emptyList(),
    )

    private val view = PlayerTournamentView(
        tournament = Tournament(id = "t", name = "T", isTeams = true, numPlayers = 8, numRounds = 1),
        players = mapOf(
            1 to PlayerEntry(1, "Ana Lopez", country = "ESP", team = 1),
            2 to PlayerEntry(2, "Bea Ruiz", country = "ITA", team = 1),
            3 to PlayerEntry(3, "Carla Gil", country = "", team = 2),
            4 to PlayerEntry(4, "Dani Sol", country = "ESP", team = 2),
            5 to PlayerEntry(5, "Eva Mar", country = "PRT", team = 3),
        ),
        tables = listOf(table),
        rankings = TournamentRankings(
            players = listOf(
                PlayerRanking(position = 1, playerId = 3, teamId = 2, points = 3.0, score = 30),
                PlayerRanking(position = 2, playerId = 1, teamId = 1, points = 2.0, score = 20),
                PlayerRanking(position = 3, playerId = 4, teamId = 2, points = 1.0, score = 10),
                PlayerRanking(position = 4, playerId = 2, teamId = 1, points = 0.0, score = 0),
                PlayerRanking(position = 5, playerId = 5, teamId = 3, points = 0.0, score = 0),
            ),
            teams = listOf(TeamRanking(1, 2, 5.0, 40), TeamRanking(2, 1, 3.0, 20), TeamRanking(3, 3, 0.0, 0)),
            chickenHands = emptyList(),
            bestHands = emptyList(),
        ),
        mySlotId = 1,
        teamNames = mapOf(1 to "Dragons", 2 to "Winds"),
    )

    @Test
    fun theArrowsGoToTheTeamRankingAndATapOnATeamOpensIt() = runComposeUiTest {
        val opened = mutableListOf<Int>()
        setContent { MtsTheme(useDarkTheme = false) { AsOnAPhone { Column(Modifier.fillMaxSize()) { RankingTab(view, onTeamClick = { opened += it }) {} } } } }
        // The players first; the arrow names the ranking that it opens.
        onNodeWithTag(RANKING_NEXT_TAG).assertContentDescriptionEquals("Teams")
        onNodeWithTag(RANKING_NEXT_TAG).performClick()
        waitForIdle()
        onNodeWithText("Winds").assertExists()
        // A team without a name has its number.
        onNodeWithText("Team 3").assertExists()
        onNode(hasClickAction() and hasText("Winds", substring = true)).performClick()
        waitForIdle()
        assertEquals(listOf(2), opened)
        // The arrows go round: back from the teams is the players again. Each player shows the name of the team under
        // the own name (Ernesto, 15-dic-2026); a team without a name shows nothing there.
        onNodeWithTag(RANKING_PREVIOUS_TAG).performClick()
        waitForIdle()
        onNodeWithText("Team 3").assertDoesNotExist()
        onAllNodesWithText("Winds", substring = true).assertCountEquals(2)
        onAllNodesWithText("Dragons", substring = true).assertCountEquals(2)
    }

    @Test
    fun theTeamOfAPlayerHasItsName() {
        assertEquals("Winds", view.teamNameOf(2))
        assertEquals(null, view.teamNameOf(null))
        assertEquals(listOf(table), view.tablesOfTeam(1))
        assertEquals(emptyList(), view.tablesOfTeam(3))
    }

    /** Before the first hand: nobody has points yet, but the teams are known. */
    private val notStarted = view.copy(
        tables = emptyList(),
        rankings = TournamentRankings(
            players = (1..5).map { PlayerRanking(position = 1, playerId = it, teamId = view.players.getValue(it).team, points = 0.0, score = 0) },
            teams = emptyList(),
            chickenHands = emptyList(),
            bestHands = emptyList(),
        ),
    )

    @Test
    fun beforeTheFirstHandTheTeamsShowWithTheirPlayersAndATapOpensATeam() = runComposeUiTest {
        val opened = mutableListOf<Int>()
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RankingTab(notStarted, onTeamClick = { opened += it }) {} } } }
        // On a big screen, every ranking is a tab (Ernesto, 2026-12-18).
        onNodeWithTag(rankingKindTabTag(RankingKind.TEAMS)).assertTextEquals("Teams").performClick()
        onNodeWithText("The ranking starts with the first hand. Meanwhile, these are the teams.").assertExists()
        // Each team with its players; a team without a name gets its number.
        listOf("Dragons", "Winds", "Team 3", "Ana Lopez", "Bea Ruiz", "Carla Gil", "Dani Sol", "Eva Mar").forEach { onNodeWithText(it).assertExists() }
        onNodeWithTag("team-2").performClick()
        assertEquals(listOf(2), opened)
    }

    @Test
    fun beforeTheFirstHandThePlayersHaveNoPlace() {
        // Everyone is first with 0 points: the list of the players shows no "#1" (Ernesto, 17-dic-2026).
        assertEquals(List(5) { null }, notStarted.playerRows().map { it.position })
        assertEquals(listOf(2, 4, 1, 3, 5), view.playerRows().map { it.position })
    }

    @Test
    fun theSearchOfTheTeamsKeepsTheTeamsOfAPlayerAndSaysWhenNoneMatches() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RankingTab(notStarted) {} } } }
        onNodeWithTag(RANKING_NEXT_TAG).performClick()
        onNodeWithTag(TEAM_SEARCH_TAG).performTextInput("dani")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Dragons").fetchSemanticsNodes().isEmpty() }
        onNodeWithText("Winds").assertExists()
        onNodeWithText("Dani Sol").assertExists()
        onNodeWithText("Team 3").assertDoesNotExist()
        onNodeWithTag(TEAM_SEARCH_TAG).performTextReplacement("zzz")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("No player matches the search.").fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Winds").assertDoesNotExist()
        // The search is kept through a page refresh: empty again for the other tests.
        onNodeWithTag(TEAM_SEARCH_TAG).performTextReplacement("")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Dragons").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun theListOfTheTeamsFindsATeamByAPlayer() {
        val rows = notStarted.teamRows()
        assertEquals(listOf(1, 2, 3), rows.map { it.teamId })
        assertEquals(listOf(true, false, false), rows.map { it.mine })
        assertEquals(listOf(2), rows.filter { it.matches("dani", it.name ?: "") }.map { it.teamId })
        assertEquals(listOf(1, 2, 3), rows.filter { it.matches(" ", it.name ?: "") }.map { it.teamId })
        assertEquals(listOf(1), rows.filter { it.matches("drag", it.name ?: "") }.map { it.teamId })
    }

    @Test
    fun aSwipeOnTheListGoesFromThePlayersToTheTeams() = runComposeUiTest {
        setContent { MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxSize()) { RankingTab(notStarted) {} } } }
        onNodeWithText("Ana Lopez").performTouchInput { swipeLeft() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Dragons").fetchSemanticsNodes().isNotEmpty() && onAllNodesWithText("Team 3").fetchSemanticsNodes().isNotEmpty() }
    }
}
