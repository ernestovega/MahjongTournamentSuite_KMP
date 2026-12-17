package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.components.DIALOG_CLOSE_TAG
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The review of a new number of players: new teams are counted as teams, and the explanation of the draw opens and closes. */
@OptIn(ExperimentalTestApi::class)
class PlayerCountReviewUiTest {
    private fun summary(roundsLeft: IntRange? = null) = PlayerCountSummary(
        from = 16,
        to = 24,
        rounds = 3,
        isTeams = true,
        hasRegistrations = false,
        leaving = emptyList(),
        newSlots = 8,
        fromWaiting = emptyList(),
        roundsLeft = roundsLeft,
    )

    private fun ComposeUiTest.show(summary: PlayerCountSummary) {
        setContent {
            MtsTheme(useDarkTheme = false) {
                Column(Modifier.fillMaxSize()) { ReviewContent(summary, onConfirm = {}, onBack = {}) }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.opensAndClosesTheExplanationOfTheDraw() {
        onNodeWithTag("drawExplanationButton").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(DIALOG_CLOSE_TAG).performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
        assertEquals(0, onAllNodesWithTag(DIALOG_CLOSE_TAG).fetchSemanticsNodes().size)
    }

    @Test
    fun beforeTheFirstHandNewTeamsAreCountedAsTeams() = runDesktopComposeUiTest(800, 1200) {
        show(summary())
        onNodeWithText("2 new teams.").assertExists()
        opensAndClosesTheExplanationOfTheDraw()
    }

    @Test
    fun duringTheTournamentTheExplanationOfTheDrawOpensAndCloses() = runDesktopComposeUiTest(800, 1200) {
        show(summary(roundsLeft = 2..3))
        opensAndClosesTheExplanationOfTheDraw()
    }
}
