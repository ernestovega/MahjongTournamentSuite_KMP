package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** The notice that keeps a round from starting while tables of the round before are open. */
@OptIn(ExperimentalTestApi::class)
class StartBlockNoticeUiTest {
    @Test
    fun aFailedCloseOfTheOpenTablesSaysWhy() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                StartBlockNotice(StartBlock.OpenTables(roundId = 2, tables = listOf(3, 5), started = true), closing = false, failure = AppError.Network, onClose = {})
            }
        }
        onNodeWithTag(CLOSE_PREVIOUS_ERROR_TAG).assertTextEquals("Network request failed.")
    }
}
