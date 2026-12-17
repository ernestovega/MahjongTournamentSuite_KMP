package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.presentation.components.roundTabTag
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

/** The rounds of the table list are tabs (Ernesto, 14-dic-2026); the status is a button that opens its list (10-dic-2026). */
class TableFilterBarUiTest {
    @get:Rule
    val rule = createComposeRule()

    private var filter by mutableStateOf(TableFilter())

    private fun show(phone: Boolean = true) = rule.setContent {
        MtsTheme(useDarkTheme = false) {
            if (phone) {
                AsOnAPhone { TableFilterBar(filter, { filter = it }, rounds = listOf(1, 2, 3)) }
            } else {
                TableFilterBar(filter, { filter = it }, rounds = listOf(1, 2, 3))
            }
        }
    }

    @Test
    fun theRoundsAreTabsAndTheStatusChoosesFromItsList() {
        show()
        rule.onNodeWithText("All rounds").assertIsDisplayed()
        rule.onNodeWithText("All statuses").assertIsDisplayed()

        rule.onNodeWithTag(roundTabTag(2)).performClick()
        rule.waitForIdle()
        assertEquals(2, filter.round)
        rule.onNodeWithTag(roundTabTag(2)).assertIsSelected()

        Thread.sleep(600)
        rule.onNodeWithTag(TABLE_STATUS_FILTER_TAG).performClick()
        rule.onNodeWithText("Playing").performClick()
        rule.waitForIdle()
        assertEquals(TableStatus.PLAYING, filter.status)

        Thread.sleep(600)
        rule.onNodeWithTag(roundTabTag(null)).performClick()
        rule.waitForIdle()
        assertEquals(null, filter.round)
        assertEquals(TableStatus.PLAYING, filter.status)
    }

    /**
     * On a big screen every status is a filter button in sight, under the search, and only one is chosen at a time
     * (Ernesto, 2026-12-18): a tap on the chosen one goes back to all of them.
     */
    @Test
    fun onABigScreenTheStatusesAreFilterButtonsAndOnlyOneIsChosen() {
        show(phone = false)
        rule.onNodeWithTag(tableStatusChipTag(null)).assertIsSelected()
        TableStatus.entries.forEach { rule.onNodeWithTag(tableStatusChipTag(it)).assertIsDisplayed().assertIsNotSelected() }

        rule.onNodeWithTag(tableStatusChipTag(TableStatus.PLAYING)).performClick()
        rule.waitForIdle()
        assertEquals(TableStatus.PLAYING, filter.status)
        rule.onNodeWithTag(tableStatusChipTag(TableStatus.PLAYING)).assertIsSelected()
        rule.onNodeWithTag(tableStatusChipTag(null)).assertIsNotSelected()

        rule.onNodeWithTag(tableStatusChipTag(TableStatus.FINISHED)).performClick()
        rule.waitForIdle()
        assertEquals(TableStatus.FINISHED, filter.status)
        rule.onNodeWithTag(tableStatusChipTag(TableStatus.PLAYING)).assertIsNotSelected()

        rule.onNodeWithTag(tableStatusChipTag(TableStatus.FINISHED)).performClick()
        rule.waitForIdle()
        assertEquals(null, filter.status)
        rule.onNodeWithTag(tableStatusChipTag(null)).assertIsSelected()
    }
}
