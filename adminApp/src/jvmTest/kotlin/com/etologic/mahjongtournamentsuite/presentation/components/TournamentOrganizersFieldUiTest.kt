package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.presentation.presenter.OrganizationsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeAdminRepository
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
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
            modules(
                module {
                    single { OrganizationsPresenter(FakeAdminRepository(GlobalUserRole.SUPER_ADMIN)) }
                    single { AppMemoryStore() }
                },
            )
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

    @Test
    fun aFormWithoutAMainOrganizerTakesTheOneCreatedInOrganizations() = runComposeUiTest {
        val koin = koinApplication {
            modules(
                module {
                    single { OrganizationsPresenter(FakeAdminRepository(GlobalUserRole.SUPER_ADMIN)) }
                    single { AppMemoryStore() }
                },
            )
        }.koin
        var changed: List<String>? = null
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentOrganizersField(
                        organizations = listOf(Organization("org-es", "Madrid Club", country = "ES")),
                        selected = emptyList(),
                        onChange = { changed = it },
                        enabled = true,
                        onOrganizationsReloaded = {},
                    )
                }
            }
        }
        onNodeWithTag("goToOrganizationsFromTournament").performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText("Paris Club")).fetchSemanticsNodes().isNotEmpty() }
        onNode(hasText("Back") or hasContentDescription("Back")).performClick()
        waitUntil(timeoutMillis = 5_000) { changed != null }
        assertEquals(listOf("org-fr"), changed)
    }

    @Test
    fun theCoOrganizerFieldShowsOnlyAfterItsButton() = runComposeUiTest {
        val koin = koinApplication {
            modules(
                module {
                    single { OrganizationsPresenter(FakeAdminRepository(GlobalUserRole.SUPER_ADMIN)) }
                    single { AppMemoryStore() }
                },
            )
        }.koin
        setContent {
            KoinContext(koin) {
                MtsTheme(useDarkTheme = false) {
                    TournamentOrganizersField(
                        organizations = listOf(Organization("org-es", "Madrid Club"), Organization("org-fr", "Paris Club")),
                        selected = listOf("org-es"),
                        onChange = {},
                        enabled = true,
                    )
                }
            }
        }
        onAllNodes(hasText("Co-organizers")).assertCountEquals(0)
        onAllNodes(hasClickAction() and hasText("Add a co-organizer")).assertCountEquals(1)
        onNodeWithTag("addCoOrganizer").performClick()
        onNodeWithTag("addCoOrganizer").assertDoesNotExist()
        onAllNodes(hasText("Add a co-organizer")).assertCountEquals(1)
    }
}
