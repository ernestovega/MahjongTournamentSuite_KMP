package com.etologic.mahjongtournamentsuite.presentation.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SkikoComposeUiTest
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runSkikoComposeUiTest
import co.touchlab.kermit.Logger
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.PrizeCategory
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentPrize
import com.etologic.mahjongtournamentsuite.domain.model.TournamentRoundSchedule
import com.etologic.mahjongtournamentsuite.domain.model.TournamentVenue
import com.etologic.mahjongtournamentsuite.domain.repository.AdminRepository
import com.etologic.mahjongtournamentsuite.domain.repository.AuthRepository
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.presenter.IdCardProofPresenter
import com.etologic.mahjongtournamentsuite.presentation.presenter.TournamentsPresenter
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeAdminRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeSignedInAuthRepository
import com.etologic.mahjongtournamentsuite.presentation.screen.FakeTournamentRepository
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
import kotlin.test.assertNull

/** The prizes of the settings: which categories give prizes and to how many places (Ernesto, 22-dic-2026). */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
class EditTournamentDialogPrizesUiTest {
    private val server = FakeTournamentRepository().apply { writesSucceed = true }

    private fun SkikoComposeUiTest.open(tournament: Tournament) {
        server.tournaments = listOf(tournament)
        setContent {
            val themeController = ThemeController(ThemePreference.Light, false, {})
            val koin = remember {
                koinApplication {
                    modules(
                        module {
                            single { Logger.withTag("ui-test") }
                            single<TournamentRepository> { server }
                            single<AdminRepository> { FakeAdminRepository(GlobalUserRole.SUPER_ADMIN) }
                            single<AuthRepository> { FakeSignedInAuthRepository() }
                            single { AppMemoryStore() }
                            factory { TournamentsPresenter(get(), get(), get()) }
                            factory { IdCardProofPresenter(get()) }
                        },
                    )
                }.koin
            }
            KoinContext(koin) {
                CompositionLocalProvider(LocalThemeController provides themeController) {
                    MtsTheme(useDarkTheme = false) { EditTournamentDialog(tournament = tournament, onDismiss = {}) }
                }
            }
        }
        waitForIdle()
        waitForIdle()
    }

    private fun tournament(prizes: List<TournamentPrize>? = null, isTeams: Boolean = false) = Tournament(
        id = "t1", name = "Open", isTeams = isTeams, numPlayers = 8, numRounds = 1, prizes = prizes,
        countBestHands = true, countChickenHands = false,
        eventStartDate = "2026-10-22", eventEndDate = "2026-10-24",
        shortName = "OPEN", primaryColor = "#02B16B", hostCountry = "ESP", hostCity = "Madrid", timeZone = "Europe/Madrid",
        venue = TournamentVenue(name = "Club", address = "Calle 1", contactEmail = "club@example.test"),
        roundSchedules = listOf(TournamentRoundSchedule(roundId = 1, date = "2026-10-22", startTime = "10:00")),
    )

    private fun SkikoComposeUiTest.save() {
        onNodeWithTag(TOURNAMENT_FORM_SAVE_TAG).performClick()
        waitForIdle()
    }

    @Test
    fun onlyTheCategoriesThatTheTournamentCountsCanHavePrizes() = runSkikoComposeUiTest(size = Size(380f, 900f)) {
        open(tournament())
        onNodeWithTag(prizeSwitchTag(PrizeCategory.RANKING)).assertExists()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.BEST_HANDS)).assertExists()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.TEAMS)).assertDoesNotExist()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.CHICKEN_HANDS)).assertDoesNotExist()
        onNodeWithTag(prizePlacesTag(PrizeCategory.RANKING)).assertDoesNotExist()
    }

    @Test
    fun aPrizeTurnedOnStartsWithThePodiumAndSavesTheChosenPlaces() = runSkikoComposeUiTest(size = Size(380f, 900f)) {
        open(tournament())
        onNodeWithTag(prizeSwitchTag(PrizeCategory.RANKING)).scrollToAndClick()
        waitForIdle()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.BEST_HANDS)).scrollToAndClick()
        waitForIdle()
        onNodeWithTag(prizePlacesTag(PrizeCategory.RANKING)).performScrollTo().performClick()
        waitForIdle()
        onAllNodesWithText("The first 5").onLast().scrollToAndClick()
        waitForIdle()
        save()
        assertEquals(
            listOf(TournamentPrize(PrizeCategory.RANKING, 5), TournamentPrize(PrizeCategory.BEST_HANDS, 1)),
            server.savedPrizes,
        )
    }

    @Test
    fun theTeamsStartWithOnlyTheWinner() = runSkikoComposeUiTest(size = Size(380f, 900f)) {
        open(tournament(isTeams = true))
        onNodeWithTag(prizeSwitchTag(PrizeCategory.RANKING)).scrollToAndClick()
        waitForIdle()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.TEAMS)).scrollToAndClick()
        waitForIdle()
        save()
        assertEquals(
            listOf(TournamentPrize(PrizeCategory.RANKING, 3), TournamentPrize(PrizeCategory.TEAMS, 1)),
            server.savedPrizes,
        )
    }

    @Test
    fun aTournamentThatDidNotSayKeepsItWhenThePrizesDoNotChange() = runSkikoComposeUiTest(size = Size(380f, 900f)) {
        open(tournament())
        onNodeWithText("Public tournament").performScrollTo()
        onAllNodes(isToggleable())[5].scrollToAndClick()
        waitForIdle()
        save()
        assertNull(server.savedPrizes)
    }

    @Test
    fun turningOffEveryPrizeSavesThatThereAreNone() = runSkikoComposeUiTest(size = Size(380f, 900f)) {
        open(tournament(prizes = listOf(TournamentPrize(PrizeCategory.RANKING, 3))))
        onNodeWithTag(prizePlacesTag(PrizeCategory.RANKING)).assertExists()
        onNodeWithTag(prizeSwitchTag(PrizeCategory.RANKING)).scrollToAndClick()
        waitForIdle()
        save()
        assertEquals(emptyList(), server.savedPrizes)
    }
}
