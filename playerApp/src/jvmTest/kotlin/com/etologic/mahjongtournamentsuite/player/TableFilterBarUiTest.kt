package com.etologic.mahjongtournamentsuite.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals

/** The round and the status of the table list are two buttons that open their list (Ernesto, 10-dic-2026). */
class TableFilterBarUiTest {
    @get:Rule
    val rule = createComposeRule()

    private var filter by mutableStateOf(TableFilter())

    private fun show() = rule.setContent {
        MtsTheme(useDarkTheme = false) {
            TableFilterBar(filter, { filter = it }, rounds = listOf(1, 2, 3))
        }
    }

    @Test
    fun eachButtonSaysWhatItChoosesAndChoosesFromItsList() {
        show()
        rule.onNodeWithText("All rounds").assertIsDisplayed()
        rule.onNodeWithText("All statuses").assertIsDisplayed()

        rule.onNodeWithTag(TABLE_ROUND_FILTER_TAG).performClick()
        rule.onNodeWithText("Round 2").performClick()
        rule.waitForIdle()
        assertEquals(2, filter.round)
        rule.onNodeWithText("Round 2").assertIsDisplayed()

        Thread.sleep(600)
        rule.onNodeWithTag(TABLE_STATUS_FILTER_TAG).performClick()
        rule.onNodeWithText("Playing").performClick()
        rule.waitForIdle()
        assertEquals(TableStatus.PLAYING, filter.status)
    }
}
