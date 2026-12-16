package com.etologic.mahjongtournamentsuite.player

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.DatePeriod
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.presentation.components.DATE_PERIOD_FROM_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.DATE_PERIOD_TO_TAG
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

    /** The bar at the width of a phone, or at a narrower [width] where the search does not fit beside FILTERS. */
    private fun ComposeUiTest.show(width: Int = 360) = setContent {
        MtsTheme(useDarkTheme = false) {
            Box(Modifier.width(width.dp)) {
                TournamentFilterBar(filter = filter, onChange = { filter = it }, tournaments = tournaments)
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

    /** The own tournaments have their own tab (2026-12-09): the bar has no chip for them. */
    @Test
    fun theBarHasNoMyTournamentsChip() = runComposeUiTest {
        show()
        onNodeWithText("My tournaments").assertDoesNotExist()
        onNodeWithText("Filters").assertExists()
    }

    /**
     * Where the search does not fit beside FILTERS it folds into a magnifier button. A press opens it and FILTERS shows
     * only its icon; the X empties and folds it again.
     */
    @Test
    fun aNarrowBarFoldsTheSearchIntoAButton() = runComposeUiTest {
        show(width = 240)
        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText("Filters").assertExists()
        onNodeWithTag("$TOURNAMENT_SEARCH_TAG-open").performClick()
        waitForIdle()
        onNode(hasSetTextAction()).performTextInput("copa")
        waitForIdle()
        assertEquals("copa", filter.query)
        onNodeWithText("Filters").assertDoesNotExist()
        onNode(hasContentDescription("Filters")).assertExists()
        onNode(hasContentDescription("Clear filters")).performClick()
        waitForIdle()
        assertEquals("", filter.query)
        onNode(hasSetTextAction()).assertDoesNotExist()
        onNodeWithText("Filters").assertExists()
    }

    @Test
    fun theStatusCountryAndYearAreChosenInTheDialogAndShowAsChipsThatRemoveThem() = runComposeUiTest {
        show()
        onNode(clearButton).assertDoesNotExist()
        onNodeWithText("Filters").performClick()
        waitForText("Filter the tournaments")
        pick("Status", "Finished")
        // The country shows by its name, not its code (UX review, 5-dic-2026).
        pick("Country", "Italy")
        // The dates: one year (Ernesto, 16-dic-2026: also a month or two exact dates).
        pick("Date", "A year")
        pick("Year", "2025")
        // Nothing changes until Apply.
        assertEquals(TournamentFilter(), filter)
        onNodeWithText("Apply").performClick()
        waitForIdle()
        assertEquals(TournamentStatus.FINISHED, filter.status)
        assertEquals("ITA", filter.country)
        assertEquals(DatePeriod.Year(2025), filter.period)
        onNodeWithText("Filters 3").assertExists()
        onNodeWithText("Italy").assertExists()
        onNode(hasContentDescription("Remove the filter 2025")).performClick()
        waitForIdle()
        assertEquals(null, filter.period)
        onNode(clearButton).performClick()
        waitForIdle()
        assertEquals(TournamentFilter(), filter)
        onNode(clearButton).assertDoesNotExist()
    }

    /** A month of a year: the months offered are those of the tournaments, by name, and the chip says the month. */
    @Test
    fun aMonthIsChosenInTheDialogAndShowsAsAChip() = runComposeUiTest {
        show()
        onNodeWithText("Filters").performClick()
        waitForText("Filter the tournaments")
        pick("Date", "A month")
        pick("Month", "March 2025")
        onNodeWithText("Apply").performClick()
        waitForIdle()
        assertEquals(DatePeriod.Month(2025, 3), filter.period)
        onNode(hasContentDescription("Remove the filter March 2025")).assertExists()
    }

    /** Between dates offers the two calendars; without a date chosen, Apply keeps every date. */
    @Test
    fun betweenDatesWithoutDatesKeepsEveryDate() = runComposeUiTest {
        show()
        onNodeWithText("Filters").performClick()
        waitForText("Filter the tournaments")
        pick("Date", "Between dates")
        onNodeWithTag(DATE_PERIOD_FROM_TAG).assertExists()
        onNodeWithTag(DATE_PERIOD_TO_TAG).assertExists()
        onNodeWithText("Apply").performClick()
        waitForIdle()
        assertEquals(TournamentFilter(), filter)
    }

    @Test
    fun theSearchFieldSetsTheQueryAndClearEmptiesIt() = runComposeUiTest {
        show()
        onNode(hasSetTextAction()).performTextInput("madrid")
        waitForIdle()
        assertEquals("madrid", filter.query)
        // The X of the field empties it.
        onNode(hasContentDescription("Clear filters")).performClick()
        waitForIdle()
        assertEquals("", filter.query)
    }

    @Test
    fun theFiltersButtonIsOnTheRowOfTheSearchField() = runComposeUiTest {
        show()
        val search = onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot
        val filters = onNodeWithText("Filters").fetchSemanticsNode().boundsInRoot
        assertTrue(search.right <= filters.left, "search, filters")
        assertTrue(filters.top < search.bottom && filters.bottom > search.top, "filters on the search row")
    }

    private fun ComposeUiTest.waitForText(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
}
