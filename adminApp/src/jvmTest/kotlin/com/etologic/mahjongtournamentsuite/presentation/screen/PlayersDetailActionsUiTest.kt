package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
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
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test

/** The details of a player on the Players screen edit the team of the player, and show a refused change. */
@OptIn(ExperimentalTestApi::class)
class PlayersDetailActionsUiTest {
    private fun ComposeUiTest.show(tournaments: ScreenshotTournamentRepository = ScreenshotTournamentRepository()) {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules(tournaments = tournaments))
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

    private fun ComposeUiTest.waitForText(text: String) = waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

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

    @Test
    fun theDetailsMarkThePaymentAndARefusedChangeShowsTheError() = runDesktopComposeUiTest(1440, 900) {
        // The tournament takes registrations, so the details show the payment of each person.
        val withRegistrations = ScreenshotData.tournaments.map { if (it.id == ScreenshotData.ONGOING) it.copy(registration = ScreenshotData.registrationSettings) else it }
        show(ScreenshotTournamentRepository(tournaments = withRegistrations))
        val paid = hasText("Paid", substring = true) and isToggleable()
        waitUntil(timeoutMillis = 10_000) { onAllNodes(paid).fetchSemanticsNodes().isNotEmpty() }
        // The last one is the box of the details: the first is the filter of the list.
        onAllNodes(paid).onLast().performSemanticsAction(SemanticsActions.OnClick)
        // The fake server refuses the change and the list of registrations loads again.
        waitForText("Something went wrong")
    }

    @Test
    fun aSavedTeamClosesItsEditor() = runDesktopComposeUiTest(1440, 900) {
        val saves = mutableListOf<String>()
        show(
            object : ScreenshotTournamentRepository() {
                override suspend fun updateTournamentTeam(tournamentId: String, teamId: Int, name: String, emaIds: List<String?>): AppResult<Unit> {
                    saves += name
                    return AppResult.Success(Unit)
                }
            },
        )
        onAllNodes(hasText("Edit team") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText("Save team") and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText("Save team") and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 10_000) { saves.isNotEmpty() && onAllNodes(hasText("Save team") and hasClickAction()).fetchSemanticsNodes().isEmpty() }
    }
}
