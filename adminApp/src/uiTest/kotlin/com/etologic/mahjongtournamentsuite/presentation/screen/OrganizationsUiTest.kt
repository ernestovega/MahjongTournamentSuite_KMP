package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.AdminStatus
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.Organization
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationDraft
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationPlace
import com.etologic.mahjongtournamentsuite.domain.model.OrganizationType
import com.etologic.mahjongtournamentsuite.domain.model.ResolvedVenueLink
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.VenueLinkPlace
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.components.EditTournamentDialog
import com.etologic.mahjongtournamentsuite.presentation.components.LocalPressTimeSource
import com.etologic.mahjongtournamentsuite.presentation.presenter.IdCardProofPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.scrollToAndClick
import com.etologic.mahjongtournamentsuite.presentation.store.AppMemoryStore
import com.etologic.mahjongtournamentsuite.presentation.theme.LocalThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.MtsTheme
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemeController
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import org.koin.compose.KoinContext
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

/**
 * The organizations: the optional premises of a club, read from a Google Maps link like the venue of a tournament,
 * and who changes the organizers of a tournament.
 */
@OptIn(ExperimentalTestApi::class)
class OrganizationsUiTest {
    private val club = Organization("org-es", "Madrid Club", OrganizationType.CLUB, "ES", canEdit = true)
    private val link = "https://maps.app.goo.gl/abc123"

    /** The clock of the press threshold, moved by hand, so a fast or slow machine never changes a result. */
    private val pressClock = TestTimeSource()

    private fun ComposeUiTest.awaitText(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.showEditor(
        organization: Organization?,
        resolve: suspend (String) -> AppResult<ResolvedVenueLink> = { AppResult.Success(ResolvedVenueLink(it, null)) },
        onDelete: (() -> Unit)? = null,
        isSuperAdmin: Boolean = true,
        onSave: (OrganizationDraft) -> Unit,
    ) {
        setContent {
            CompositionLocalProvider(LocalPressTimeSource provides pressClock) {
                MtsTheme(useDarkTheme = false) {
                    OrganizationEditorDialog(
                        organization = organization,
                        saving = false,
                        onDismiss = {},
                        onSave = onSave,
                        onDelete = onDelete,
                        onError = {},
                        isSuperAdmin = isSuperAdmin,
                        resolvePlaceLink = resolve,
                    )
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.typeInto(label: String, text: String) {
        onNode(hasSetTextAction() and hasText(label)).performScrollTo().performTextInput(text)
    }

    @Test
    fun aGoogleMapsLinkFillsThePremisesOfTheClub() = runComposeUiTest {
        var asked: String? = null
        var saved: OrganizationDraft? = null
        showEditor(
            organization = club,
            resolve = { url ->
                asked = url
                AppResult.Success(ResolvedVenueLink(url, VenueLinkPlace("Club room", "Calle Mayor 1", "Madrid", "ES")))
            },
            onSave = { saved = it },
        )

        onAllNodesWithText("Club premises")[0].performScrollTo().assertExists()
        typeInto("Google Maps link", link)
        awaitText("Calle Mayor 1")
        assertEquals(link, asked)
        onNodeWithText("Save").scrollToAndClick()

        val draft = assertNotNull(saved)
        assertEquals(OrganizationPlace(link, "Club room", "Calle Mayor 1", "Madrid"), draft.place)
        assertEquals("ES", draft.country, "the link never changes the country of the club")
    }

    @Test
    fun thePremisesAreOptionalButANameAloneIsNotEnough() = runComposeUiTest {
        var saved: OrganizationDraft? = null
        showEditor(organization = club, onSave = { saved = it })

        typeInto("Name of the premises", "Club room")
        onNodeWithText("Save").scrollToAndClick()
        awaitText("Add a Google Maps link or an address")
        assertNull(saved)

        typeInto("Address", "Calle Mayor 1")
        // Every button ignores a second press within 500 ms.
        pressClock += 600.milliseconds
        onNodeWithText("Save").scrollToAndClick()
        assertEquals(OrganizationPlace(name = "Club room", address = "Calle Mayor 1"), saved?.place)
    }

    @Test
    fun aClubWithoutPremisesSavesNoPlace() = runComposeUiTest {
        var saved: OrganizationDraft? = null
        showEditor(organization = club, onSave = { saved = it })

        // Save shows once the form changed: a space after the name, which the save trims.
        typeInto("Name", " ")
        onNodeWithText("Save").scrollToAndClick()
        assertTrue(assertNotNull(saved).place.isEmpty)
    }

    @Test
    fun aFederationHasNoPremises() = runComposeUiTest {
        var saved: OrganizationDraft? = null
        val federation = club.copy(type = OrganizationType.FEDERATION, place = OrganizationPlace(address = "Old address"))
        showEditor(organization = federation, onSave = { saved = it })

        assertEquals(0, onAllNodesWithText("Club premises").fetchSemanticsNodes().size)
        typeInto("Name", " ")
        onNodeWithText("Save").scrollToAndClick()
        assertTrue(assertNotNull(saved).place.isEmpty, "a federation saves no place")
    }

    @Test
    fun theSavedPremisesShowWhenTheClubOpens() = runComposeUiTest {
        showEditor(organization = club.copy(place = OrganizationPlace(link, "Club room", "Calle Mayor 1", "Madrid")), onSave = {})

        onNodeWithText("Calle Mayor 1").performScrollTo().assertExists()
        onNodeWithText("Club room").assertExists()
        onNodeWithText(link).assertExists()
    }

    @Test
    fun theLogoGoesAtTheTopCenteredAboveTheFields() = runComposeUiTest {
        showEditor(organization = club, onSave = {})

        val logo = onNodeWithTag("organizationLogo").fetchSemanticsNode().boundsInRoot
        val nameField = onNode(hasSetTextAction() and hasText("Name")).fetchSemanticsNode().boundsInRoot
        assertTrue(logo.bottom <= nameField.top, "the logo is above the name")
        val form = onNodeWithTag("tournamentForm").fetchSemanticsNode().boundsInRoot
        assertTrue(kotlin.math.abs(logo.center.x - form.center.x) < 2f, "the logo is centered in the form")
        onNodeWithText("Choose logo").assertExists()
        assertEquals(0, onAllNodesWithText("Remove").fetchSemanticsNodes().size, "nothing to remove without a logo")
    }

    @Test
    fun aSavedLogoCanBeChangedOrRemoved() = runComposeUiTest {
        var saved: OrganizationDraft? = null
        showEditor(organization = club.copy(logoUrl = "https://example.com/logo.png"), onSave = { saved = it })

        onNodeWithText("Change logo").assertExists()
        onNodeWithText("Remove").scrollToAndClick()
        awaitText("Choose logo")
        pressClock += 600.milliseconds
        onNodeWithText("Save").scrollToAndClick()
        assertTrue(assertNotNull(saved).removeLogo, "the saved logo is removed")
    }

    @Test
    fun aNewOrganizationIsCreatedAndAsksForItsName() = runComposeUiTest {
        var saved: OrganizationDraft? = null
        showEditor(organization = null, onSave = { saved = it })

        assertEquals(0, onAllNodesWithText("Save").fetchSemanticsNodes().size)
        assertEquals(0, onAllNodesWithText("Delete").fetchSemanticsNodes().size, "a new organization has no data section")
        // Create works only once something is typed: until then it is greyed out in the top bar.
        assertEquals(0, onAllNodes(hasText("Create") and isEnabled()).fetchSemanticsNodes().size)
        typeInto("Name", " ")
        onNodeWithText("Create").scrollToAndClick()
        awaitText("Write the name of the organization.")
        awaitText("Choose the country of the organization.")
        assertNull(saved)

        typeInto("Name", "Tokyo Riichi Club")
        assertTrue(onAllNodesWithText("T", substring = false).fetchSemanticsNodes().isNotEmpty(), "the logo shows the first letter of the name")
    }

    @Test
    fun theDataSectionShowsTheIdAndTheDelete() = runComposeUiTest {
        var deleted = false
        showEditor(organization = club, onDelete = { deleted = true }, onSave = {})

        onNodeWithText("org-es").performScrollTo().assertExists()
        onNodeWithText("Delete").scrollToAndClick()
        assertTrue(deleted)
    }

    @Test
    fun withoutPermissionTheDataSectionHasNoDelete() = runComposeUiTest {
        showEditor(organization = club, onSave = {})

        onNodeWithText("org-es").performScrollTo().assertExists()
        assertEquals(0, onAllNodesWithText("Delete").fetchSemanticsNodes().size)
    }

    @Test
    fun onlyASuperAdminSeesTheDataSection() = runComposeUiTest {
        showEditor(organization = club, isSuperAdmin = false, onSave = {})

        awaitText("Name")
        assertEquals(0, onAllNodesWithText("org-es").fetchSemanticsNodes().size, "the id shows only to a super admin")
        assertEquals(0, onAllNodesWithText("ID").fetchSemanticsNodes().size)
    }

    private fun ComposeUiTest.showTournament(status: AdminStatus, organizerIds: List<String>) {
        val tournament = Tournament(
            id = "t1",
            name = "Open",
            isTeams = false,
            numPlayers = 8,
            numRounds = 2,
            eventStartDate = "2026-10-22",
            eventEndDate = "2026-10-24",
            organizerIds = organizerIds,
        )
        val store = AppMemoryStore().apply { adminStatus.value = status }
        setContent {
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { FakeTournamentRepository().apply { tournaments = listOf(tournament) } }
                            single<AdminRepository> { FakeAdminRepository(status.role) }
                            single<AuthRepository> { FakeSignedInAuthRepository() }
                            single { store }
                            factory { TournamentsPresenter(get(), get(), get()) }
                            factory { IdCardProofPresenter(get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {})) {
                    MtsTheme(useDarkTheme = false) { EditTournamentDialog(tournament = tournament, onDismiss = {}) }
                }
            }
        }
        waitForIdle()
        awaitText("Main organizer")
    }

    private val locked = "Only a Super Admin or a Club Admin of the main organizer changes the organizers"

    @Test
    fun aClubAdminOfTheMainOrganizerChangesTheOrganizers() = runComposeUiTest {
        showTournament(AdminStatus("me", GlobalUserRole.CLUB_ADMIN, adminOrganizations = setOf("org-es")), listOf("org-es"))

        awaitText("Add a co-organizer")
        assertEquals(0, onAllNodesWithText(locked, substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun aClubAdminOfACoOrganizerOnlySeesTheOrganizers() = runComposeUiTest {
        showTournament(AdminStatus("me", GlobalUserRole.CLUB_ADMIN, adminOrganizations = setOf("org-es")), listOf("org-fr", "org-es"))

        awaitText("Main organizer")
        assertInfoTip(locked, substring = true)
        assertEquals(0, onAllNodesWithText("Add a co-organizer").fetchSemanticsNodes().size)
    }

    @Test
    fun aSuperAdminChangesTheOrganizersOfAnyTournament() = runComposeUiTest {
        showTournament(AdminStatus("me", GlobalUserRole.SUPER_ADMIN), listOf("org-fr"))

        awaitText("Add a co-organizer")
    }
}
