package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.BestHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.BestHandScoreRanking
import com.etologic.mahjongtournamentsuite.domain.model.ChickenHandRanking
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.TeamRanking
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.presentation.components.LocalHideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.hideOnScroll
import com.etologic.mahjongtournamentsuite.presentation.components.rememberHideOnScrollState
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.junit.Rule
import kotlin.math.abs
import kotlin.test.Test

/** The ranking tab has the arrows of the rankings on top, and the "Me" button and the search scroll with the list. */
@OptIn(ExperimentalTestApi::class)
class RankingTabsUiTest {
    @get:Rule
    val rule = createComposeRule()

    private val count = 40

    private fun view(teams: Boolean, chicken: Boolean, best: Boolean, started: Boolean = true, handScores: Boolean = false): PlayerTournamentView {
        val tournament = Tournament(
            id = "t",
            name = "T",
            isTeams = teams,
            numPlayers = count,
            numRounds = 1,
            countChickenHands = chicken,
            countBestHands = best,
            countBestHandScores = handScores,
        )
        val slots = (1..count).map { TournamentPlayer(id = it, name = "Player $it", team = (it - 1) % 2 + 1) }
        val rankings = TournamentRankings(
            players = (1..count).map { if (started) PlayerRanking(it, it, (it - 1) % 2 + 1, 100.0 - it, 1000 - it) else PlayerRanking(it, it, (it - 1) % 2 + 1, 0.0, 0) },
            teams = if (teams) listOf(TeamRanking(1, 1, 50.0, 500), TeamRanking(2, 2, 40.0, 400)) else emptyList(),
            chickenHands = if (chicken) listOf(ChickenHandRanking(1, 1, 3, 90.0, 900)) else emptyList(),
            bestHands = if (best) listOf(BestHandRanking(1, 1, 80, 90.0, 900)) else emptyList(),
            bestHandScores = listOf(BestHandScoreRanking(1, 2, 3, 4, 5, 32, 120, true, 89.0, 899)),
        )
        return buildPlayerTournamentView(tournament, slots, emptyList(), emptyList(), rankings, myEmaId = null)
            .copy(mySlotId = 30)
    }

    /** Shows the ranking of [view] as on a phone, with the arrows, or with [phone] false as on a big screen, with tabs. */
    private fun show(view: PlayerTournamentView, hideOnScroll: Boolean = false, phone: Boolean = true) = rule.setContent {
        MtsTheme(useDarkTheme = false) {
            val content = @Composable {
                if (hideOnScroll) {
                    val state = rememberHideOnScrollState()
                    CompositionLocalProvider(LocalHideOnScroll provides state) {
                        Column(Modifier.fillMaxSize().hideOnScroll(state).testTag("screen")) { RankingTab(view) {} }
                    }
                } else {
                    Column(Modifier.fillMaxWidth()) { RankingTab(view) {} }
                }
            }
            if (phone) AsOnAPhone(content) else content()
        }
    }

    /** The arrows around the name of the ranking: each one is named after the ranking it opens. */
    private fun arrow(kind: String) = rule.onAllNodes(hasContentDescription(kind)).onFirst()

    @Test
    fun theArrowsGoOnlyThroughTheRankingsThatTheTournamentHas() {
        show(view(teams = true, chicken = true, best = false))
        rule.onNodeWithText("Players").assertIsDisplayed()
        // Next is Teams and, going round, the one before Players is the last one: Chicken hands.
        rule.onNode(hasContentDescription("Teams")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Chicken hands")).assertIsDisplayed()
        rule.onNode(hasContentDescription("Highest hands")).assertDoesNotExist()
        rule.onNode(hasContentDescription("Teams")).performClick()
        rule.onNodeWithText("Teams").assertIsDisplayed()
    }

    @Test
    fun noTabsShowWhenOnlyThePlayersRankingExists() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithText("Players").assertDoesNotExist()
        rule.onNode(hasContentDescription("Search")).assertIsDisplayed()
    }

    @Test
    fun anArrowChangesTheRanking() {
        show(view(teams = true, chicken = true, best = true))
        rule.onNodeWithText("Player 1").assertIsDisplayed()
        // Players, Teams, Chicken hands, Highest hands: the arrow before Players goes round to the last one.
        arrow("Highest hands").performClick()
        rule.onNodeWithText("80").assertIsDisplayed()
        // A button ignores a second press within 500 ms of real time.
        Thread.sleep(600)
        arrow("Chicken hands").performClick()
        rule.onNodeWithText("3").assertIsDisplayed()
    }

    /**
     * On a big screen every ranking is a tab, in a row under the others, so any of them is one tap away (Ernesto,
     * 2026-12-18): no arrows and no list.
     */
    @Test
    fun onABigScreenEveryRankingIsATab() {
        show(view(teams = true, chicken = true, best = true), phone = false)
        rule.onNodeWithTag(RANKING_NEXT_TAG).assertDoesNotExist()
        rule.onNodeWithTag(RANKING_KIND_CHOICE_TAG).assertDoesNotExist()
        listOf(RankingKind.PLAYERS, RankingKind.TEAMS, RankingKind.CHICKEN, RankingKind.BEST).forEach {
            rule.onNodeWithTag(rankingKindTabTag(it)).assertIsDisplayed()
        }
        rule.onNodeWithTag(rankingKindTabTag(RankingKind.PLAYERS)).assertIsSelected()
        rule.onNodeWithTag(rankingKindTabTag(RankingKind.HAND_SCORE)).assertDoesNotExist()
        rule.onNodeWithTag(rankingKindTabTag(RankingKind.BEST)).performClick()
        rule.waitForIdle()
        rule.onNodeWithText("80").assertIsDisplayed()
        rule.onNodeWithTag(rankingKindTabTag(RankingKind.BEST)).assertIsSelected()
        rule.onNodeWithTag(rankingKindTabTag(RankingKind.PLAYERS)).assertIsNotSelected()
    }

    /** A tap on the name of the ranking opens the list of all the rankings (Ernesto, 2026-12-12). */
    @Test
    fun aTapOnTheNameOpensTheListOfTheRankings() {
        show(view(teams = true, chicken = true, best = true))
        rule.onNodeWithTag(RANKING_KIND_CHOICE_TAG).performClick()
        rule.waitForIdle()
        rule.onAllNodesWithText("Highest hands").onLast().performClick()
        rule.waitForIdle()
        rule.onNodeWithText("80").assertIsDisplayed()
    }

    @Test
    fun theBestHandScoresHaveTheirOwnRankingOnlyWhenTheTournamentCountsThem() {
        show(view(teams = false, chicken = false, best = true))
        rule.onNode(hasContentDescription("Biggest payouts")).assertDoesNotExist()
        arrow("Highest hands").assertIsDisplayed()
    }

    @Test
    fun theBestHandScoresShowWhatTheWinnerGotWithItsRoundAndTable() {
        show(view(teams = false, chicken = false, best = true, handScores = true))
        arrow("Biggest payouts").performClick()
        rule.onNodeWithText("120").assertIsDisplayed()
        rule.onNodeWithText("Player 2").assertIsDisplayed()
        rule.onNodeWithText("Round 3 - Table 4").assertIsDisplayed()
    }

    /** The first three players stand on a podium, and only in the ranking of the players (Ernesto, 2026-12-14). */
    @Test
    fun theFirstThreePlayersStandOnAPodium() {
        show(view(teams = true, chicken = false, best = false))
        rule.onNodeWithTag(RANKING_PODIUM_TAG).assertIsDisplayed()
        for (place in 1..3) rule.onNodeWithTag("$RANKING_PODIUM_TAG-$place").assertIsDisplayed()
        rule.onNodeWithText("Player 2").assertIsDisplayed()
        // The places on the podium are not lines again.
        rule.onNodeWithText("#1").assertDoesNotExist()
        rule.onNodeWithText("#4").assertIsDisplayed()
        // The teams have no photos: no podium. With two rankings both arrows open the teams.
        arrow("Teams").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(RANKING_PODIUM_TAG).assertDoesNotExist()
    }

    @Test
    fun aSearchShowsTheFirstThreeAsLines() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithTag(RANKING_SEARCH_TAG).performTextInput("player 1")
        rule.waitForIdle()
        rule.onNodeWithTag(RANKING_PODIUM_TAG).assertDoesNotExist()
        rule.onNodeWithText("#1").assertIsDisplayed()
    }

    @Test
    fun aSearchThatMatchesNobodySaysSo() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithTag(RANKING_SEARCH_TAG).performTextInput("zzz")
        rule.waitForIdle()
        rule.onNodeWithText("No player matches the search.").assertIsDisplayed()
    }

    /** While the results are hidden the top three is the secret of the prize giving: no podium. */
    @Test
    fun noPodiumWhileTheResultsAreHidden() {
        val shown = view(teams = false, chicken = false, best = false)
        show(shown.copy(tournament = shown.tournament.copy(resultsHiddenFromRound = 1)))
        rule.onNodeWithTag(RANKING_PODIUM_TAG).assertDoesNotExist()
    }

    /** On a phone with big letters the three columns are too narrow: the first three stay lines. */
    @Test
    fun withBigLettersOnAPhoneTheFirstThreeAreLines() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.width(412.dp)) { RankingTab(view(teams = false, chicken = false, best = false)) {} }
                }
            }
        }
        rule.onNodeWithTag(RANKING_PODIUM_TAG).assertDoesNotExist()
        rule.onNodeWithText("#1").assertIsDisplayed()
    }

    @Test
    fun theSearchFiltersTheLines() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithTag(RANKING_SEARCH_TAG).performTextInput("player 2")
        rule.waitForIdle()
        rule.onNodeWithText("Player 2").assertIsDisplayed()
        rule.onNodeWithText("Player 1").assertDoesNotExist()
    }

    @Test
    fun withBigLettersOnAPhoneTheSearchFoldsIntoAMagnifier() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                MtsTheme(useDarkTheme = false) {
                    Column(Modifier.width(412.dp)) { RankingTab(view(teams = false, chicken = false, best = false)) {} }
                }
            }
        }
        rule.onNodeWithTag("$RANKING_SEARCH_TAG-open").assertIsDisplayed()
        rule.onNodeWithTag(RANKING_SEARCH_TAG).assertDoesNotExist()
    }

    /** With the normal letters the small score goes before the points, on their line (Ernesto, 2026-12-09). */
    @Test
    fun theScoreGoesSmallBesideThePoints() {
        show(view(teams = false, chicken = false, best = false))
        // The fourth, the first line under the podium.
        val points = rule.onNodeWithText("96", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val score = rule.onNodeWithText("996", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assert(score.right <= points.left + 1) { "points $points, score $score" }
        assert(score.top < points.bottom && score.bottom > points.top) { "points $points, score $score" }
        assert(score.height < points.height) { "points $points, score $score" }
    }

    /** With big letters the score goes under the points, at half their size, and the name keeps the rest of the line. */
    @Test
    fun theScoreGoesSmallUnderThePoints() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                MtsTheme(useDarkTheme = false) { Column(Modifier.fillMaxWidth()) { RankingTab(view(teams = false, chicken = false, best = false)) {} } }
            }
        }
        val name = rule.onNodeWithText("Player 4", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val points = rule.onNodeWithText("96", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val score = rule.onNodeWithText("996", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        assert(points.left >= name.right) { "name $name, points $points" }
        assert(score.top >= points.bottom - 1) { "points $points, score $score" }
        assert(score.height < points.height) { "points $points, score $score" }
    }

    /** At 200 % the line under the name goes under the whole row, centered (Ernesto, 2026-12-11). */
    @Test
    fun atTwiceTheLettersTheLineUnderTheNameIsCentered() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                MtsTheme(useDarkTheme = false) {
                    AsOnAPhone { Column(Modifier.width(412.dp)) { RankingTab(view(teams = false, chicken = false, best = true, handScores = true)) {} } }
                }
            }
        }
        arrow("Biggest payouts").performClick()
        val node = rule.onNodeWithText("Round 3 - Table 4", useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        val layout = layouts.single()
        val left = layout.getLineLeft(0)
        val right = layout.size.width - layout.getLineRight(0)
        assert(left > 1f && abs(left - right) <= 2f) { "left $left, right $right" }
    }

    @Test
    fun theMeButtonAndTheSearchAreAboveTheFirstLine() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNode(hasContentDescription("Search")).assertIsDisplayed()
        rule.onNodeWithText("Me").assertIsDisplayed()
        val search = rule.onNode(hasContentDescription("Search")).fetchSemanticsNode().boundsInRoot.top
        val first = rule.onNodeWithText("Player 1").fetchSemanticsNode().boundsInRoot.top
        assert(search < first) { "search $search, first line $first" }
    }

    @Test
    fun theMeButtonScrollsAwayWithTheList() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithText("Me").assertIsDisplayed()
        rule.onNodeWithText("Player 1").performTouchInput { swipeUp() }
        rule.waitForIdle()
        // Since Compose 1.13 the list may keep an item that left the screen composed, so the button can still exist off screen.
        check(runCatching { rule.onNodeWithText("Me").assertIsDisplayed() }.isFailure) { "The Me button is still on screen" }
    }

    @Test
    fun theMeButtonScrollsToTheOwnLine() {
        show(view(teams = false, chicken = false, best = false))
        rule.onNodeWithText("Player 30").assertDoesNotExist()
        rule.onNode(hasContentDescription("Jump to me")).performClick()
        rule.waitUntil(5_000) { runCatching { rule.onNodeWithText("Player 30").assertIsDisplayed() }.isSuccess }
    }

    @Test
    fun theTabsHideWhenTheListScrollsDown() {
        show(view(teams = true, chicken = false, best = false), hideOnScroll = true)
        arrow("Teams").assertIsDisplayed()
        rule.onNodeWithText("Player 1").performTouchInput { swipeUp() }
        rule.waitUntil(5_000) { rule.onAllNodes(hasContentDescription("Teams")).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun beforeTheFirstHandTheTabSaysThatTheRankingComesLater() {
        show(view(teams = true, chicken = true, best = true, started = false))
        // Before the first hand the tab says so and lists the players. Of the rankings only the teams are there, as the
        // teams are known before the first hand (Ernesto, 17-dic-2026).
        rule.onNodeWithText("The ranking starts with the first hand. Meanwhile, these are the players.").assertIsDisplayed()
        rule.onNodeWithText("Player 1").assertIsDisplayed()
        arrow("Teams").assertIsDisplayed()
        rule.onNode(hasContentDescription("Chicken hands")).assertDoesNotExist()
    }

    @Test
    fun beforeTheFirstHandATournamentWithoutTeamsHasNoArrows() {
        show(view(teams = false, chicken = true, best = true, started = false))
        rule.onNodeWithText("Player 1").assertIsDisplayed()
        rule.onNodeWithTag(RANKING_NEXT_TAG).assertDoesNotExist()
    }
}
