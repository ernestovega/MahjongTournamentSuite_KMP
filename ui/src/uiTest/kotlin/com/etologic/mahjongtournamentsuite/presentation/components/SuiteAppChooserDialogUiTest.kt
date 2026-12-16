package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.etologic.mahjongtournamentsuite.presentation.platform.SuiteApp
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The step after the sign-in of an admin or an editor: the player app or the admin app. */
@OptIn(ExperimentalTestApi::class)
class SuiteAppChooserDialogUiTest {
    private val chosen = mutableListOf<SuiteApp>()

    private fun androidx.compose.ui.test.ComposeUiTest.show() = setContent {
        MtsTheme(useDarkTheme = false) {
            SuiteAppChooserDialog { app -> chosen += app }
        }
    }

    @Test
    fun offersBothAppsAndSaysTheTopBarSwitchesLater() = runComposeUiTest {
        show()
        onNodeWithText("What do you want to open?").assertExists()
        onNodeWithText("Player app").assertExists()
        onNodeWithText("Manager app").assertExists()
        // The explanation is in the tooltip of the info icon of the title (Ernesto, 14-dic-2026).
        onNodeWithText("You can switch between the apps at any time with the button in the top bar.").assertDoesNotExist()
        onNodeWithContentDescription("More information").performTouchInput { down(center) }
        mainClock.advanceTimeBy(2_000)
        waitForIdle()
        onNodeWithText("You can switch between the apps at any time with the button in the top bar.").assertExists()
        onNodeWithContentDescription("More information").performTouchInput { up() }
    }

    @Test
    fun choosingManagementOpensTheAdminApp() = runComposeUiTest {
        show()
        onNodeWithText("Manager app").performClick()
        waitForIdle()
        assertEquals(listOf(SuiteApp.ADMIN), chosen)
    }

    @Test
    fun choosingPlayerViewStaysInThePlayerApp() = runComposeUiTest {
        show()
        onNodeWithText("Player app").performClick()
        waitForIdle()
        assertEquals(listOf(SuiteApp.PLAYER), chosen)
    }
}
