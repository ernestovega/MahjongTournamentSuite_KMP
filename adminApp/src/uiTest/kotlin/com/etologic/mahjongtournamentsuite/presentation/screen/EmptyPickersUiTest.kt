package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.components.TournamentOrganizersField
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test

/** Without organizations the organizers field says so. */
@OptIn(ExperimentalTestApi::class)
class EmptyPickersUiTest {
    @Test
    fun withoutOrganizationsTheFieldSaysSo() = runComposeUiTest {
        setContent {
            MtsTheme(useDarkTheme = false) {
                TournamentOrganizersField(organizations = emptyList(), selected = emptyList(), onChange = {}, enabled = true)
            }
        }
        waitForIdle()
        onNodeWithText("There are no organizations yet.", substring = true).assertExists()
    }
}
