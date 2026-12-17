package com.etologic.mahjongtournamentsuite.presentation.screen

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.navigation.compose.rememberNavController
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.ManagedUser
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentAssignment
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.PlayerRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.presenter.UsersPresenter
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

/** On a phone the filters of the accounts open in their own page: a tournament there keeps only its people. */
@OptIn(ExperimentalTestApi::class)
class UsersPhoneFiltersUiTest {
    private val me = ManagedUser("me", "me@example.test", "Me", GlobalUserRole.SUPER_ADMIN, false, emptyList())
    private val ann = ManagedUser("p1", "ann@example.test", "Ann", GlobalUserRole.PLAYER, false, emptyList(), emaId = "11")
    private val ed = ManagedUser("e1", "ed@example.test", "Ed", GlobalUserRole.EDITOR, false, listOf(TournamentAssignment("t1", "Open")), emaId = "44", canManage = true)

    private fun ComposeUiTest.show() {
        setContent {
            val koin = koinApplication {
                modules(
                    module {
                        single { Logger.withTag("ui-test") }
                        single<TournamentRepository> {
                            FakeTournamentRepository().apply { tournaments = listOf(Tournament(id = "t1", name = "Open", isTeams = false, numPlayers = 8, numRounds = 1)) }
                        }
                        single<AdminRepository> { FakeAdminRepository(GlobalUserRole.SUPER_ADMIN, listOf(me, ann, ed)) }
                        single<AuthRepository> { FakeSignedInAuthRepository() }
                        single<PlayerRepository> { FakePlayerRepository() }
                        single { AppMemoryStore() }
                        factory { UsersPresenter(get(), get(), get(), get()) }
                    },
                )
            }.koin
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides ThemeController(ThemePreference.Light, false, {})) {
                    MtsTheme(useDarkTheme = false) { GlobalUsersScreen(rememberNavController()) }
                }
            }
        }
    }

    private fun ComposeUiTest.awaitText(text: String) = waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.tap(text: String) {
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(hasText(text) and hasClickAction()).onLast().performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    @Test
    fun theFiltersPageShowsOnlyThePeopleOfOneTournament() = runDesktopComposeUiTest(412, 915) {
        show()
        awaitText("ed@example.test")
        onNode(hasTestTag(FILTERS_BUTTON_TAG)).performSemanticsAction(SemanticsActions.OnClick)
        tap("All tournaments")
        tap("Open")
        // The photo filters work on the page too.
        tap("EMA photo")
        tap("EMA photo")
        // An editor of the tournament and the super admin stay; a player without the tournament goes.
        assertEquals(0, onAllNodesWithText("ann@example.test", substring = true).fetchSemanticsNodes().size)
    }
}
