package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test

/** The details of a player on the Players screen edit the team of the player, and show a refused change. */
@OptIn(ExperimentalTestApi::class)
class PlayersDetailActionsUiTest {
    private fun ComposeUiTest.show() {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules())
            }.koin
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    val navController = rememberNavController()
                    NavHost(navController, startDestination = "screen") {
                        composable("screen") { PlayersScreen(navController, ScreenshotData.ONGOING) }
                    }
                }
            }
        }
        waitForText("04010001")
        onAllNodesWithText("Lucía Martín", useUnmergedTree = true).onFirst().performClick()
        waitForText("Edit team")
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theTeamOpensFromTheDetailsAndARefusedSaveShowsTheError() = runDesktopComposeUiTest(1440, 900) {
        show()
        onAllNodes(hasText("Edit team") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText("Save team") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Save team") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        // The fake server refuses the change: the error shows over the dialog, which stays to try again.
        waitForText("Something went wrong")
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText("Save team") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
    }
}
