package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AppError
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotAdminRepository
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test

/** The server refuses a read. */
private fun <T> refused(): AppResult<T> = AppResult.Failure(AppError.Unexpected("The server is down"))

/** The Organizations screen says so when the server does not give the organizations or the tournaments of one. */
@OptIn(ExperimentalTestApi::class)
class OrganizationsFailuresUiTest {
    private fun ComposeUiTest.show(
        admin: ScreenshotAdminRepository = ScreenshotAdminRepository(),
        tournaments: ScreenshotTournamentRepository = ScreenshotTournamentRepository(),
    ) {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules(tournaments = tournaments, admin = admin))
            }.koin
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    val navController = rememberNavController()
                    NavHost(navController, startDestination = "screen") {
                        composable("screen") { OrganizationsScreen(navController) }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.waitForText(text: String) = waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun aRefusedListSaysSo() = runDesktopComposeUiTest(1440, 900) {
        show(
            admin = object : ScreenshotAdminRepository() {
                override suspend fun listOrganizations(): AppResult<List<Organization>> = refused()
            },
        )
        waitForText("Something went wrong")
    }

    @Test
    fun theTournamentsOfAnOrganizationThatDoNotComeSaySo() = runDesktopComposeUiTest(1440, 900) {
        show(
            tournaments = object : ScreenshotTournamentRepository() {
                override suspend fun listTournaments(refreshMode: RefreshMode): AppResult<List<Tournament>> = refused()
            },
        )
        waitForText("Madrid Mahjong Club")
        onAllNodes(hasText("Madrid Mahjong Club") and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitForText("Something went wrong")
    }
}
