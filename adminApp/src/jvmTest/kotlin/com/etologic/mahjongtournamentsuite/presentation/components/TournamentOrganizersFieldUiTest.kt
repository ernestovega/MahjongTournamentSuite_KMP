package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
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
import kotlin.test.assertTrue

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
    fun aDeactivatedOrganizationIsNotOfferedButATournamentThatHasItKeepsIt() = runComposeUiTest {
        val organizations = listOf(
            Organization("org-es", "Madrid Club", country = "ES"),
            Organization("org-off", "Closed Club", country = "ES", disabled = true),
        )
        var selected by mutableStateOf(listOf("org-es"))
        setContent {
            MtsTheme(useDarkTheme = false) {
                TournamentOrganizersField(organizations = organizations, selected = selected, onChange = { selected = it }, enabled = true)
            }
        }
        // The only other organization is deactivated: there is no co-organizer to add.
        onNodeWithTag("addCoOrganizer").assertDoesNotExist()

        // A tournament that already has it keeps it.
        selected = listOf("org-es", "org-off")
        waitForIdle()
        onAllNodes(hasText("Closed Club", substring = true)).fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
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

    @Test
    fun aCoOrganizerChosenInTheFieldIsAddedAfterTheMainOne() = runComposeUiTest {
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
                        organizations = listOf(Organization("org-es", "Madrid Club"), Organization("org-fr", "Paris Club")),
                        selected = listOf("org-es"),
                        onChange = { changed = it },
                        enabled = true,
                    )
                }
            }
        }
        onNodeWithTag("addCoOrganizer").performClick()
        waitForIdle()
        onAllNodes(hasText("Add a co-organizer")).onFirst().performClick()
        waitForIdle()
        onAllNodes(hasClickAction() and hasText("Paris Club")).onLast().performClick()
        waitForIdle()
        assertEquals(listOf("org-es", "org-fr"), changed)
    }
}
