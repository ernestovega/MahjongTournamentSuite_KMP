package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeAdminRepository
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals

/** GO TO ORGANIZATIONS of the tournament form: Organizations opens over the form, and on return the list is loaded again. */
@OptIn(ExperimentalTestApi::class)
class TournamentOrganizersFieldUiTest {
    @Test
    fun organizationsOpenOverTheFormAndTheListIsLoadedAgainOnReturn() = runComposeUiTest {
        val koin = koinApplication {
            modules(module { single { OrganizationsPresenter(FakeAdminRepository(GlobalUserRole.SUPER_ADMIN)) } })
        }.koin
        var reloaded: List<Organization>? = null
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentOrganizersField(
                        organizations = listOf(Organization("org-es", "Madrid Club", country = "ES")),
                        selected = listOf("org-es"),
                        onChange = {},
                        enabled = true,
                        onOrganizationsReloaded = { reloaded = it },
                    )
                }
            }
        }
        onNodeWithTag("goToOrganizationsFromTournament").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Paris Club")).fetchSemanticsNodes().isNotEmpty() }

        onNode(hasText("Back") or hasContentDescription("Back")).performClick()
        waitUntil(timeoutMillis = 5_000) { reloaded != null }
        assertEquals(listOf("org-es", "org-fr"), reloaded?.map { it.id })
        onNode(hasText("Paris Club")).assertDoesNotExist()
    }
}
