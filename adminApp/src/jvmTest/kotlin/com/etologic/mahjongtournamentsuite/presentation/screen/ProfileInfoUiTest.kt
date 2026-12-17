package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.UserProfile
import com.etologic.mahjongtournamentsuite.presentation.components.PROFILE_EMA_CHANGE_TAG
import com.etologic.mahjongtournamentsuite.presentation.components.PROFILE_EMA_SEARCH_TAG
import com.etologic.mahjongtournamentsuite.presentation.screenshots.adminModules
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test

/** The profile of the admin app: the super admin changes the own EMA number from it (Ernesto, 2026-12-14). */
@OptIn(ExperimentalTestApi::class)
class ProfileInfoUiTest {
    private fun ComposeUiTest.show(profile: UserProfile) = setContent {
        val koin = koinApplication {
            modules(module { single { Logger.withTag("ui-test") } })
            modules(adminModules())
        }.koin
        KoinContext(koin) {
            MtsTheme(useDarkTheme = false) {
                val navController = rememberNavController()
                NavHost(navController, startDestination = "screen") {
                    composable("screen") {
                        CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {})) {
                            ProfileInfo(profile, "Super admin", navController)
                        }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theSuperAdminOpensTheChangeOfTheOwnEmaNumber() = runDesktopComposeUiTest(1280, 900) {
        show(UserProfile(uid = "u1", email = "ana@x.es", alias = "Ana", emaId = "04010001", roles = setOf(GlobalUserRole.SUPER_ADMIN)))
        waitForText("Ana")
        onAllNodes(hasText("Ana", substring = true) and hasClickAction()).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(PROFILE_EMA_CHANGE_TAG, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(PROFILE_EMA_CHANGE_TAG, useUnmergedTree = true).onFirst().performSemanticsAction(SemanticsActions.OnClick)
        // The change searches the EMA players, once they and the numbers that other accounts hold have loaded.
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(PROFILE_EMA_SEARCH_TAG, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithTag(PROFILE_EMA_SEARCH_TAG, useUnmergedTree = true).onFirst().performTextInput("Martín")
        waitForText("Martín")
    }
}
