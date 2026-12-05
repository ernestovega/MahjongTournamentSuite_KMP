package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The search field and the chips above the tournament list. Every control changes one part of the filter. */
@OptIn(ExperimentalTestApi::class)
class TournamentFilterBarUiTest {
    private var filter by mutableStateOf(TournamentFilter())

    private val clearButton = hasText("Clear filters")

    private val tournaments = listOf(
        Tournament(id = "a", name = "Madrid Open", isTeams = false, numPlayers = 16, numRounds = 4, hostCountry = "ESP", eventStartDate = "2026-05-01"),
        Tournament(id = "b", name = "Copa Equipos", isTeams = true, numPlayers = 16, numRounds = 4, hostCountry = "ITA", eventStartDate = "2025-03-01"),
    )

    private fun ComposeUiTest.show(signedIn: Boolean) = setContent {
        MtsTheme(useDarkTheme = false) {
            // The width of a phone.
            Box(Modifier.width(360.dp)) {
                TournamentFilterBar(filter = filter, onChange = { filter = it }, tournaments = tournaments, signedIn = signedIn)
            }
        }
    }

    /** A menu item, not the field that shows the selected value. */
    private fun ComposeUiTest.pick(field: String, option: String) {
        onNodeWithText(field).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(option) and !hasSetTextAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(option) and !hasSetTextAction()).onLast().performClick()
        waitForIdle()
    }

    @Test
    fun aGuestHasNoMyTournamentsChip() = runComposeUiTest {
        show(signedIn = false)
        onNodeWithText("My tournaments").assertDoesNotExist()
        onNodeWithText("Filters").assertExists()
    }

    @Test
    fun aSignedInPlayerFiltersTheOwnTournaments() = runComposeUiTest {
        show(signedIn = true)
        onNodeWithText("My tournaments").assertIsNotSelected().performClick()
        waitForIdle()
        onNodeWithText("My tournaments").assertIsSelected()
        assertTrue(filter.mineOnly)
    }

    @Test
    fun theStatusCountryAndYearAreChosenInTheDialogAndShowAsChipsThatRemoveThem() = runComposeUiTest {
        show(signedIn = false)
        onNode(clearButton).assertDoesNotExist()
        onNodeWithText("Filters").performClick()
        waitForText("Filter the tournaments")
        pick("Status", "Finished")
        // The country shows by its name, not its code (UX review, 5-dic-2026).
        pick("Country", "Italy")
        pick("Year", "2025")
        // Nothing changes until Apply.
        assertEquals(TournamentFilter(), filter)
        onNodeWithText("Apply").performClick()
        waitForIdle()
        assertEquals(TournamentStatus.FINISHED, filter.status)
        assertEquals("ITA", filter.country)
        assertEquals(2025, filter.year)
        onNodeWithText("Filters 3").assertExists()
        onNodeWithText("Italy").assertExists()
        onNode(hasContentDescription("Remove the filter 2025")).performClick()
        waitForIdle()
        assertEquals(null, filter.year)
        onNode(clearButton).performClick()
        waitForIdle()
        assertEquals(TournamentFilter(), filter)
        onNode(clearButton).assertDoesNotExist()
    }

    @Test
    fun theSearchFieldSetsTheQueryAndClearEmptiesIt() = runComposeUiTest {
        show(signedIn = false)
        onNode(hasSetTextAction()).performTextInput("madrid")
        waitForIdle()
        assertEquals("madrid", filter.query)
        onNode(clearButton).performClick()
        waitForIdle()
        assertEquals("", filter.query)
    }

    @Test
    fun theFiltersButtonIsOnTheRowOfTheSearchField() = runComposeUiTest {
        show(signedIn = true)
        val search = onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot
        val filters = onNodeWithText("Filters").fetchSemanticsNode().boundsInRoot
        val mine = onNodeWithText("My tournaments").fetchSemanticsNode().boundsInRoot
        assertTrue(search.right <= filters.left, "search, filters")
        assertTrue(filters.top < search.bottom && filters.bottom > search.top, "filters on the search row")
        assertTrue(mine.top >= search.bottom, "my tournaments under the search")
    }

    private fun ComposeUiTest.waitForText(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
}
