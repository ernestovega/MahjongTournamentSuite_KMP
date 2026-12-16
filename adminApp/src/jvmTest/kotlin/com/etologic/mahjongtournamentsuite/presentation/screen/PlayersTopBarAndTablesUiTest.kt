package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.NavHostController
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

/**
 * The Players screen of a tournament (24-nov): Teams, ID cards and ID list at the left of the top bar (no Invitations since 30-nov),
 * Import and Export at the right. Since 30-nov every row shows the tables of every round, and the list groups by table.
 * The Teams screen opens from here and has no Import or Export of its own.
 */
@OptIn(ExperimentalTestApi::class)
class PlayersTopBarAndTablesUiTest {
    private fun ComposeUiTest.show(content: @Composable (NavHostController) -> Unit) {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules())
            }.koin
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    val navController = rememberNavController()
                    NavHost(navController, startDestination = "screen") {
                        composable("screen") { content(navController) }
                    }
                }
            }
        }
    }

    private fun button(label: String): SemanticsMatcher = hasText(label) or hasContentDescription(label)

    private fun ComposeUiTest.count(label: String) = onAllNodes(button(label)).fetchSemanticsNodes().size

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun aTeamTournamentHasTeamsIdCardsAndIdListInTheTopBar() = runComposeUiTest {
        show { PlayersScreen(it, ScreenshotData.ONGOING) }
        waitForText("04010001")

        for (label in listOf("Teams", "ID cards", "ID list", "Import", "Export")) {
            check(count(label) >= 1) { "No $label button in the top bar of Players." }
        }
        // The invitations go out from the selection of the list, so the top bar has no Invitations any more.
        check(count("Invitations") == 0) { "The top bar of Players still offers Invitations." }
    }

    @Test
    fun anIndividualTournamentHasNoTeamsButton() = runComposeUiTest {
        show { PlayersScreen(it, ScreenshotData.INDIVIDUAL) }
        waitUntil(timeoutMillis = 10_000) { count("ID cards") > 0 }
        waitForIdle()

        check(count("Teams") == 0) { "An individual tournament offers Teams." }
    }

    @Test
    fun everyPlayerShowsTheTablesOfEveryRound() = runComposeUiTest {
        show { PlayersScreen(it, ScreenshotData.ONGOING) }
        waitForText("04010001")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(PlayerRoundTablesTag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

        // No button to open them: every row with tables shows its strip, with one cell per round.
        check(onAllNodesWithContentDescription("Round 1 · Table", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) { "No cell of round 1." }
        onAllNodesWithTag(TablesRoundStepperTag).assertCountEquals(0)
    }

    @Test
    fun theTablesOnASecondLineFoldWhileTheDetailsAreOpenAndTheButtonUnfoldsThem() = runDesktopComposeUiTest(1440, 900) {
        show { PlayersScreen(it, ScreenshotData.ONGOING) }
        waitForText("04010001")
        fun strips() = onAllNodesWithTag(PlayerRoundTablesTag, useUnmergedTree = true).fetchSemanticsNodes().size
        waitUntil(timeoutMillis = 5_000) { strips() > 0 }

        // Opening the details beside the list puts the tables on a second line, folded.
        onAllNodesWithText("Lucía Martín", useUnmergedTree = true).onFirst().performClick()
        waitUntil(timeoutMillis = 5_000) { strips() == 0 }
        onNodeWithTag(PlayersFoldTablesTag).assertExists()

        // The button unfolds them, and folds them again.
        onNodeWithTag(PlayersFoldTablesTag).performClick()
        waitUntil(timeoutMillis = 5_000) { strips() > 0 }
        // Every button ignores a second press within half a second.
        Thread.sleep(600)
        onNodeWithTag(PlayersFoldTablesTag).performClick()
        waitUntil(timeoutMillis = 5_000) { strips() == 0 }

        // Closing the details unfolds them.
        onAllNodesWithContentDescription("Close").onFirst().performClick()
        waitUntil(timeoutMillis = 5_000) { strips() > 0 }
    }

    @Test
    fun theGroupsByTableShowTheTablesOfOneRoundChosenAmongItsItems() = runComposeUiTest {
        show { PlayersScreen(it, ScreenshotData.ONGOING) }
        waitForText("04010001")
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithTag(PlayerRoundTablesTag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

        onAllNodes(hasClickAction() and hasText("Table")).onFirst().performClick()
        waitForIdle()
        waitForText("Table 1")
        onAllNodesWithTag(TablesRoundStepperTag).assertCountEquals(1)
        // One item per round side by side: another round shows its own tables.
        onAllNodesWithContentDescription("Round 1", substring = true).onFirst().performClick()
        waitForIdle()
        waitForText("Table 1")
    }

    @Test
    fun theTeamsScreenHasNoImportOrExport() = runComposeUiTest {
        show { TeamsScreen(it, ScreenshotData.ONGOING) }
        waitForText("Red Dragons")

        check(count("Import") == 0) { "Teams still has Import." }
        check(count("Export") == 0) { "Teams still has Export." }
    }
}
