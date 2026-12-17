package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.ActivityEntry
import com.etologic.mahjongtournamentsuite.domain.model.ActivityFilter
import com.etologic.mahjongtournamentsuite.domain.model.ActivityPage
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPullToRefreshEnabled
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotAdminRepository
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test

/** Pulling the list of the activity down reads it again from the server. */
@OptIn(ExperimentalTestApi::class)
class PulledListsUiTest {
    private class CountingAdmin : ScreenshotAdminRepository() {
        var activityReads = 0

        override suspend fun loadActivity(filter: ActivityFilter, cursor: String?): AppResult<ActivityPage> {
            activityReads++
            val entries = (1..30).map {
                ActivityEntry(
                    id = "a$it", isTableSave = false, at = 1_000L * it, action = "tournament.update", uid = "u1", name = "Ana",
                    source = null, tournamentId = null, tournamentName = null, target = null, details = emptyList(),
                    roundId = null, tableId = null, version = null, changes = emptyList(),
                )
            }
            return AppResult.Success(ActivityPage(entries, nextCursor = null))
        }
    }

    private fun ComposeUiTest.pullsAgain(admin: CountingAdmin, reads: () -> Int, screen: @Composable (NavHostController) -> Unit) {
        setContent {
            val koin = koinApplication {
                modules(module { single { Logger.withTag("ui-test") } })
                modules(adminModules(admin = admin))
            }.koin
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    CompositionLocalProvider(LocalPullToRefreshEnabled provides true) {
                        val navController = rememberNavController()
                        NavHost(navController, startDestination = "screen") {
                            composable("screen") { screen(navController) }
                        }
                    }
                }
            }
        }
        waitUntil(timeoutMillis = 10_000) { reads() > 0 }
        waitForIdle()
        val before = reads()
        onRoot().performTouchInput {
            down(center.copy(y = 300f))
            repeat(20) { moveBy(Offset(0f, 12f), delayMillis = 16) }
            up()
        }
        waitUntil(timeoutMillis = 10_000) { reads() > before }
    }

    @Test
    fun theActivityIsReadAgainWhenPulledDown() = runDesktopComposeUiTest(412, 915) {
        val admin = CountingAdmin()
        pullsAgain(admin, { admin.activityReads }) { ActivityScreen(it) }
    }
}
