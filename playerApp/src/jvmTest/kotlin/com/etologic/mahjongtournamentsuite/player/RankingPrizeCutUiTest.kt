package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import com.etologic.mahjongtournamentsuite.domain.model.PlayerRanking
import com.etologic.mahjongtournamentsuite.domain.model.PrizeCategory
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPlayer
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPrize
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRankings
import com.etologic.mahjongtournamentsuite.presentation.components.PRIZE_CUT_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.junit.Rule
import kotlin.test.Test

/** The ranking draws a line under the last place with a prize, as the tournament set its prizes (Ernesto, 22-dic-2026). */
@OptIn(ExperimentalTestApi::class)
class RankingPrizeCutUiTest {
    @get:Rule
    val rule = createComposeRule()

    private fun view(prizes: List<TournamentPrize>?): PlayerTournamentView {
        val count = 12
        val tournament = Tournament(id = "t", name = "T", isTeams = false, numPlayers = count, numRounds = 1, countBestHands = false, countChickenHands = false, prizes = prizes)
        val slots = (1..count).map { TournamentPlayer(id = it, name = "Player $it", team = 0) }
        val rankings = TournamentRankings(players = (1..count).map { PlayerRanking(it, it, 0, 100.0 - it, 1000 - it) }, teams = emptyList(), chickenHands = emptyList(), bestHands = emptyList())
        return buildPlayerTournamentView(tournament, slots, emptyList(), emptyList(), rankings, myEmaId = null)
    }

    private fun show(view: PlayerTournamentView) = rule.setContent {
        MtsTheme(useDarkTheme = false) { AsOnAPhone { Column(Modifier.fillMaxWidth()) { RankingTab(view) {} } } }
    }

    @Test
    fun theLineGoesUnderTheLastPlaceWithAPrize() {
        show(view(listOf(TournamentPrize(PrizeCategory.RANKING, 5))))
        rule.onNodeWithTag(PRIZE_CUT_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun withThePodiumAsPrizesTheLineGoesUnderThePodium() {
        show(view(listOf(TournamentPrize(PrizeCategory.RANKING, 3))))
        rule.onNodeWithTag(PRIZE_CUT_TAG, useUnmergedTree = true).assertExists()
    }

    @Test
    fun aTournamentWithoutPrizesHasNoLine() {
        show(view(null))
        rule.onNodeWithTag(PRIZE_CUT_TAG, useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun aSearchHidesTheLine() {
        show(view(listOf(TournamentPrize(PrizeCategory.RANKING, 5))))
        rule.onNodeWithTag(RANKING_SEARCH_TAG).performTextInput("Player 1")
        rule.waitForIdle()
        rule.onNodeWithTag(PRIZE_CUT_TAG, useUnmergedTree = true).assertDoesNotExist()
    }
}
