package com.etologic.mahjongtournamentsuite.presentation.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.RoundClock
import com.etologic.mahjongtournamentsuite.domain.model.RoundClocks
import com.etologic.mahjongtournamentsuite.domain.model.Tournament
import com.etologic.mahjongtournamentsuite.domain.model.TournamentTable
import com.etologic.mahjongtournamentsuite.domain.repository.RefreshMode
import com.etologic.mahjongtournamentsuite.domain.repository.TournamentRepository
import com.etologic.mahjongtournamentsuite.presentation.StatisticsRoute
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalSuiteAppSwitcher
import com.etologic.mahjongtournamentsuite.presentation.screen.ActivityScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.ErrorsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.GlobalUsersScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.OrganizationsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayerBaseScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayerRoundTablesTag
import com.etologic.mahjongtournamentsuite.presentation.screen.PlayersScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingDisplayControl
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingDisplayLink
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingDisplayPage
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingDisplayStatus
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingPodiumMode
import com.etologic.mahjongtournamentsuite.presentation.screen.RankingStandaloneScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RegistrationsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RolesScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.RoundControlContent
import com.etologic.mahjongtournamentsuite.presentation.screen.RoundTimerController
import com.etologic.mahjongtournamentsuite.presentation.screen.ShownTimerAlert
import com.etologic.mahjongtournamentsuite.presentation.screen.SignInScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.StatisticsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TableQrControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TableQrDisplayLink
import com.etologic.mahjongtournamentsuite.presentation.screen.TeamsScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerAlertSettings
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerContent
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerControlContent
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerControlScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerDisplayLink
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerHandAlert
import com.etologic.mahjongtournamentsuite.presentation.screen.TimerStandaloneScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TournamentScreen
import com.etologic.mahjongtournamentsuite.presentation.screen.TournamentsScreen
import com.etologic.mahjongtournamentsuite.presentation.theme.ThemePreference
import com.etologic.mahjongtournamentsuite.screenshots.ScreenSize
import com.etologic.mahjongtournamentsuite.screenshots.Variant
import com.etologic.mahjongtournamentsuite.screenshots.componentVariants
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotAuthRepository
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import com.etologic.mahjongtournamentsuite.screenshots.phoneWithLargeText
import mahjongtournamentsuite.adminapp.generated.resources.Res
import mahjongtournamentsuite.adminapp.generated.resources.best_hand_scores
import mahjongtournamentsuite.adminapp.generated.resources.best_hands
import mahjongtournamentsuite.adminapp.generated.resources.best_table_scores
import mahjongtournamentsuite.adminapp.generated.resources.chicken_hands
import mahjongtournamentsuite.adminapp.generated.resources.players
import mahjongtournamentsuite.adminapp.generated.resources.teams
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import kotlin.test.Test
import kotlin.time.Clock
import kotlin.time.Instant

/** Every screen of the admin app with the data of ScreenshotData. */
@OptIn(ExperimentalTestApi::class)
class AdminScreensScreenshotTest {
    @Test
    fun signIn() = adminScreenshots("sign-in", modules = { adminModules(auth = ScreenshotAuthRepository(profile = null)) }) { nav -> SignInScreen(nav) }

    @Test
    fun tournaments() = adminScreenshots("tournaments", ready = { waitForText("Madrid Open 2026") }) { nav -> TournamentsScreen(nav) }

    /** Where the platform can switch apps: the button to the player app. */
    @Test
    fun tournamentsPlayerSwitch() = adminScreenshots(
        "tournaments-player-switch",
        variants = listOf(ScreenSize.Desktop, ScreenSize.Phone).flatMap { listOf(Variant(it, false), Variant(it, true)) } + phoneWithLargeText,
        ready = { waitForText("Madrid Open 2026") },
    ) { nav ->
        CompositionLocalProvider(LocalSuiteAppSwitcher provides {}) { TournamentsScreen(nav) }
    }

    /** The DEV menu of an administrator, open. On a phone it is an entry of a three-dots menu with its own menu. */
    @Test
    fun tournamentsDevMenu() = adminScreenshots(
        "tournaments-dev-menu",
        variants = listOf(ScreenSize.Desktop, ScreenSize.Phone).flatMap { listOf(Variant(it, false), Variant(it, true)) } + phoneWithLargeText,
        ready = {
            waitForText("Madrid Open 2026")
            val menus = onAllNodes(hasContentDescription("Menu") and hasClickAction())
            var index = 0
            while (onAllNodesWithText("DEV").fetchSemanticsNodes().isEmpty() && index < menus.fetchSemanticsNodes().size) {
                menus[index++].performClick()
                waitForIdle()
            }
            onAllNodesWithText("DEV").onFirst().performClick()
            waitForText("Staging (test site)")
        },
    ) { nav -> TournamentsScreen(nav) }

    @Test
    fun tournament() = adminScreenshots("tournament", ready = { waitForText("Madrid Open 2026") }) { nav -> TournamentScreen(nav, ONGOING) }

    /** Where the platform can switch apps: the button to the player app stays in the top bar, also on a phone (Ernesto, 2026-12-14). */
    @Test
    fun tournamentPlayerSwitch() = adminScreenshots(
        "tournament-player-switch",
        variants = listOf(Variant(ScreenSize.Desktop, false), Variant(ScreenSize.Phone, false), Variant(ScreenSize.Phone, true)) + phoneWithLargeText,
        ready = { waitForText("Madrid Open 2026") },
    ) { nav ->
        CompositionLocalProvider(LocalSuiteAppSwitcher provides {}) { TournamentScreen(nav, ONGOING) }
    }

    /** Round control unfolded between the round picker and the tables (Ernesto, 2026-11-30). */
    @Test
    fun tournamentRoundControl() = adminScreenshots("tournament-round-control", ready = { waitForText("Madrid Open 2026") }) { nav ->
        TournamentScreen(nav, ONGOING, roundControlInitiallyExpanded = true)
    }

    /** The tables of the round, in the dialog that Round control opens: the control never scrolls inside the screen (Ernesto, 2026-12-14). */
    @Test
    fun tournamentRoundControlTablesDialog() = adminScreenshots(
        "tournament-round-control-tables-dialog",
        ready = {
            waitForText("Madrid Open 2026")
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("round_control_open_tables").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag("round_control_open_tables").performScrollTo().performClick()
            waitForIdle()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("table_row_1").fetchSemanticsNodes().isNotEmpty() }
        },
    ) { nav ->
        TournamentScreen(nav, ONGOING, roundControlInitiallyExpanded = true)
    }

    /** A table of the tournament scrolled to its results and hands (UX review 12-dic-2026: names and numbers at big letters). */
    @Test
    fun tournamentTableHands() = adminScreenshots(
        "tournament-table-hands",
        ready = {
            // By tag: at big letters the top bar shows the short name of the tournament.
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("table-results").fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag("table-results").performScrollTo()
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The "More" menu of the top bar of a tournament: Players, Tables IDs, Score sheets, Stats, EMA report and Activity. */
    @Test
    fun tournamentMoreMenu() = adminScreenshots(
        "tournament-more-menu",
        variants = listOf(ScreenSize.Desktop, ScreenSize.Phone).flatMap { listOf(Variant(it, false), Variant(it, true)) } + phoneWithLargeText,
        ready = {
            waitForText("Madrid Open 2026")
            // On a phone the options are in the three-dots menu of the top bar; on a wide screen in "More".
            if (onAllNodesWithText("More").fetchSemanticsNodes().isNotEmpty()) {
                onAllNodesWithText("More").onFirst().performClick()
            } else {
                onAllNodes(hasContentDescription("Menu") and hasClickAction()).onLast().performClick()
            }
            waitForIdle()
            waitForText("EMA report")
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The round control of the round in play: its clock, what the players can do and its tables. */
    @Test
    fun roundControl() = adminScreenshots("round-control", ready = { waitForText("2:00:00") }) {
        RoundControlOnRound3()
    }

    /** Round control scrolled down to its tables: one line per table on a wide screen, a block per table on a phone. */
    @Test
    fun roundControlTables() = adminScreenshots(
        "round-control-tables",
        ready = {
            waitForText("2:00:00")
            onNodeWithTag("table_row_4").performScrollTo()
            waitForIdle()
        },
    ) {
        RoundControlOnRound3()
    }

    /** The results are hidden from round 3 until the prize giving: the notice with REVEAL above the rounds. */
    @Test
    fun roundControlHiddenResults() = adminScreenshots(
        "round-control-hidden-results",
        modules = { adminModules(tournaments = HiddenResultsTournamentRepository()) },
        ready = { waitForText("2:00:00") },
    ) {
        RoundControlOnRound3()
    }

    @Composable
    private fun RoundControlOnRound3() {
        val repository = koinInject<TournamentRepository>()
        val controller = remember { RoundTimerController(repository, ONGOING, initialRound = 3) }
        RoundControlContent(
            controller = controller,
            loadTables = { mode -> repository.listTournamentTables(ONGOING, null, mode) },
            onBack = {},
        )
    }

    /** Round 2 is over (round 3 is in play) but two of its tables stayed open: badge on its chip and the close button. */
    @Test
    fun roundControlOpenTables() = adminScreenshots("round-control-open-tables", ready = { waitForText("2:00:00") }) {
        val repository = koinInject<TournamentRepository>()
        val controller = remember { RoundTimerController(repository, ONGOING, initialRound = 3) }
        val tables = remember {
            ScreenshotData.tables(ONGOING).map { if (it.roundId == 2 && it.tableId in setOf(1, 3)) it.copy(isCompleted = false) else it }
        }
        RoundControlContent(
            controller = controller,
            loadTables = { AppResult.Success(tables) },
            onBack = {},
        )
    }

    /**
     * Timer control without a projection open (Ernesto, 2026-11-30): the notice with "Open projection", the rounds, the
     * clock with the buttons of Round control and how the projections look.
     */
    @Test
    fun timerControl() = adminScreenshots("timer-control", ready = { waitForText("2:00:00") }) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerControlScreen(ONGOING, initialRound = 3, onOpenProjection = {}, onBack = {})
    }

    /** Timer control with a projection open while round 3 runs: "Open another projection", Pause and Stop. */
    @Test
    fun timerControlRunning() = adminScreenshots("timer-control-running", ready = { waitForText("1:30:00") }) {
        val controller = remember {
            TimerDisplayLink.reset()
            TimerAlertSettings.reset()
            TimerDisplayLink.opened(ONGOING, "screenshot")
            RoundTimerController(RunningClockTournamentRepository(), ONGOING, initialRound = 3, deviceNowMs = { RUNNING_NOW_MS })
        }
        TimerControlContent(
            controller = controller,
            tournamentId = ONGOING,
            loadTables = { AppResult.Success(ScreenshotData.tables(ONGOING)) },
            onOpenProjection = {},
            onBack = {},
            deviceNowMs = { RUNNING_NOW_MS },
        )
    }

    /** Timer control of the Timer without a tournament: no logos, no Stop. */
    @Test
    fun timerControlIndependent() = adminScreenshots("timer-control-independent", ready = { waitForText("2:00:00") }) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerControlScreen(null, initialRound = 1, onOpenProjection = {}, onBack = {})
    }

    /** The projected Timer that Timer control runs: no buttons, only the round, the clock and the logos. */
    @Test
    fun timerProjection() = adminScreenshots(
        "timer-projection",
        modules = { adminModules(tournaments = RunningClockTournamentRepository()) },
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerStandaloneScreen(ONGOING, initialRound = 3, deviceNowMs = { RUNNING_NOW_MS }, separateControls = true)
    }

    /**
     * A new best hand of the tournament, big over the projected Timer for a few seconds (Ernesto, 2026-11-30): the
     * player with the photo and the flag, the round and the table, and the points.
     */
    @Test
    fun timerProjectionBestHandAlert() = adminScreenshots(
        "timer-projection-alert-best-hand",
        modules = { adminModules(tournaments = RunningClockTournamentRepository()) },
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerStandaloneScreen(
            ONGOING,
            initialRound = 3,
            deviceNowMs = { RUNNING_NOW_MS },
            separateControls = true,
            initialAlerts = listOf(ShownTimerAlert(TimerHandAlert.BestHand(playerId = 12, roundId = 3, tableId = 4, handId = 7, handScore = 88), name = "Ana María Fernández", country = "ES", photoUrl = null)),
        )
    }

    /** A new best table score over the projected Timer, when its table closes (Ernesto, 2026-12-01). */
    @Test
    fun timerProjectionBestTableScoreAlert() = adminScreenshots(
        "timer-projection-alert-best-table-score",
        modules = { adminModules(tournaments = RunningClockTournamentRepository()) },
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerStandaloneScreen(
            ONGOING,
            initialRound = 3,
            deviceNowMs = { RUNNING_NOW_MS },
            separateControls = true,
            initialAlerts = listOf(ShownTimerAlert(TimerHandAlert.BestTableScore(playerId = 7, roundId = 3, tableId = 2, tableScore = 214), name = "Kenji Watanabe", country = "JP", photoUrl = null)),
        )
    }

    /** A new best hand score over the projected Timer: what the winner got from the others (Ernesto, 2026-12-01). */
    @Test
    fun timerProjectionBestHandScoreAlert() = adminScreenshots(
        "timer-projection-alert-best-hand-score",
        modules = { adminModules(tournaments = RunningClockTournamentRepository()) },
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerStandaloneScreen(
            ONGOING,
            initialRound = 3,
            deviceNowMs = { RUNNING_NOW_MS },
            separateControls = true,
            initialAlerts = listOf(ShownTimerAlert(TimerHandAlert.BestHandScore(playerId = 12, roundId = 3, tableId = 4, handId = 7, handScore = 144), name = "Ana María Fernández", country = "ES", photoUrl = null)),
        )
    }

    /** A chicken hand over the projected Timer. A player without an EMA player shows as "Player N". */
    @Test
    fun timerProjectionChickenHandAlert() = adminScreenshots(
        "timer-projection-alert-chicken-hand",
        modules = { adminModules(tournaments = RunningClockTournamentRepository()) },
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        TimerDisplayLink.reset()
        TimerAlertSettings.reset()
        TimerStandaloneScreen(
            ONGOING,
            initialRound = 3,
            deviceNowMs = { RUNNING_NOW_MS },
            separateControls = true,
            initialAlerts = listOf(ShownTimerAlert(TimerHandAlert.ChickenHand(playerId = 23, roundId = 3, tableId = 6, handId = 2), name = null, country = "", photoUrl = null)),
        )
    }

    @Test
    fun players() = adminScreenshots("players", ready = { waitForText("04010001", substring = true) }) { nav -> PlayersScreen(nav, ONGOING) }

    /** A tournament that had registrations: the panel and the rows show who has not paid. */
    @Test
    fun playersRegistrations() = adminScreenshots(
        "players-registrations",
        modules = { adminModules(tournaments = withRegistrations()) },
        ready = { waitForText("04010001", substring = true) },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** A click on a player opens its details: beside the list on a wide window, over it on a phone. */
    @Test
    fun playersDetail() = adminScreenshots(
        "players-detail",
        modules = { adminModules(tournaments = withRegistrations()) },
        ready = {
            waitForText("04010001", substring = true)
            onAllNodesWithText("Lucía Martín").onFirst().performClick()
            waitForText(adminText("player_detail_tables"))
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** The menu of a player, from its three dots. */
    @Test
    fun playersMenu() = adminScreenshots(
        "players-menu",
        modules = { adminModules(tournaments = withRegistrations()) },
        variants = listOf(Variant(ScreenSize.Desktop, dark = false), Variant(ScreenSize.Phone, dark = false)) + phoneWithLargeText,
        ready = {
            waitForText("04010001", substring = true)
            onAllNodesWithContentDescription(adminText("player_actions")).onFirst().performClick()
            waitForIdle()
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** The pencil of a team group opens the editor of the team. */
    @Test
    fun playersTeamEditor() = adminScreenshots(
        "players-team-editor",
        modules = { adminModules(tournaments = withRegistrations()) },
        variants = listOf(Variant(ScreenSize.Desktop, dark = false), Variant(ScreenSize.Phone, dark = false)) + phoneWithLargeText,
        ready = {
            waitForText("04010001", substring = true)
            onAllNodesWithContentDescription(adminText("edit_team_n", 1)).onFirst().performClick()
            waitForIdle()
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** Every player selected: the bar offers the invitations, the reminders and the payments. */
    @Test
    fun playersSelected() = adminScreenshots(
        "players-selected",
        modules = { adminModules(tournaments = withRegistrations()) },
        ready = {
            waitForText("04010001", substring = true)
            onAllNodesWithContentDescription(adminText("select_all_shown", 0).substringBefore("(").trim(), substring = true).onFirst().performClick()
            waitForIdle()
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** A phone has no room for the panel: FILTERS opens the groups and the filters over the whole screen. */
    @Test
    fun playersFilters() = adminScreenshots(
        "players-filters",
        modules = { adminModules(tournaments = withRegistrations()) },
        variants = listOf(Variant(ScreenSize.Phone, dark = false), Variant(ScreenSize.Phone, dark = true)) + phoneWithLargeText,
        ready = {
            waitForText("04010001", substring = true)
            onAllNodes(hasClickAction() and hasText(adminText("players_filters"), ignoreCase = true)).onFirst().performClick()
            waitForText(adminText("players_group_by"))
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** Grouped by table: the tables of the round in play, each with its four players by seat, and the arrows of the round. */
    @Test
    fun playersByTable() = adminScreenshots(
        "players-by-table",
        // The panel with the groups shows on a wide window only; a phone opens it with Filters. With big letters too.
        variants = listOf(Variant(ScreenSize.Desktop, dark = false), Variant(ScreenSize.Desktop, dark = true), Variant(ScreenSize.Desktop, dark = false, fontScale = 2f)),
        ready = {
            waitForText("04010001", substring = true)
            onAllNodes(hasClickAction() and hasText(adminText("table"), ignoreCase = true)).onFirst().performClick()
            waitForText(adminText("players_table_n", 1))
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** A long tournament: the round and table strip of each player scrolls sideways when the rounds do not fit. */
    @Test
    fun playersManyRounds() = adminScreenshots(
        "players-many-rounds",
        modules = { adminModules(tournaments = ManyRoundsTournamentRepository()) },
        ready = {
            waitForText("04010001", substring = true)
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** The 24 rounds after a swipe: the strips are scrolled to the middle and go past both edges of the row. */
    @Test
    fun playersManyRoundsScrolled() = adminScreenshots(
        "players-many-rounds-scrolled",
        modules = { adminModules(tournaments = ManyRoundsTournamentRepository()) },
        ready = {
            waitForText("04010001", substring = true)
            onAllNodesWithTag(PlayerRoundTablesTag).fetchSemanticsNodes().indices.forEach { index ->
                // A slow swipe, so it does not fling to the end.
                onAllNodesWithTag(PlayerRoundTablesTag)[index].performTouchInput {
                    swipeLeft(startX = right * 0.8f, endX = right * 0.5f, durationMillis = 1_000)
                }
            }
            waitForIdle()
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    /** Seven rounds, the most usual length: the strip fits without scrolling. */
    @Test
    fun playersSevenRounds() = adminScreenshots(
        "players-seven-rounds",
        modules = { adminModules(tournaments = ManyRoundsTournamentRepository(rounds = 7)) },
        ready = {
            waitForText("04010001", substring = true)
        },
    ) { nav -> PlayersScreen(nav, ONGOING) }

    @Test
    fun teams() = adminScreenshots("teams", ready = { waitForText("Red Dragons", substring = true) }) { nav -> TeamsScreen(nav, ONGOING) }

    @Test
    fun playerBase() = adminScreenshots("player-base", ready = { waitForText("FREJA NIELSEN", substring = true) }) { nav -> PlayerBaseScreen(nav) }

    @Test
    fun users() = adminScreenshots("users", ready = { waitForText("ada@example.test", substring = true) }) { nav -> GlobalUsersScreen(nav) }

    /** An admin chose some EMA players: the bar offers to delete their accounts. */
    @Test
    fun playerBaseSelected() = adminScreenshots(
        "player-base-selected",
        ready = {
            waitForText("FREJA NIELSEN", substring = true)
            onAllNodesWithContentDescription(adminText("select_all_shown", 0).substringBefore("(").trim(), substring = true).onFirst().performClick()
            waitForIdle()
        },
    ) { nav -> PlayerBaseScreen(nav) }

    /** An admin chose two accounts: the bar offers to delete them. */
    @Test
    fun usersSelected() = adminScreenshots(
        "users-selected",
        ready = {
            waitForText("ada@example.test", substring = true)
            onAllNodes(hasContentDescription("ada@example.test") and hasClickAction()).onFirst().performClick()
            waitForIdle()
        },
    ) { nav -> GlobalUsersScreen(nav) }

    @Test
    fun statistics() = adminScreenshots("statistics", ready = { waitForText(uiText("stats_leaders")) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = ONGOING))
    }

    /** The statistics of one person: the second tab row is as wide as the first one. */
    @Test
    fun statisticsPerson() = adminScreenshots("statistics-person", ready = { waitForText(uiText("stats_skills"), substring = true) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.PERSON.name, emaId = ScreenshotData.playerAccount.emaId))
    }

    /** One player in one tournament, opened from the tournament statistics: standing, then the cards with By round. */
    @Test
    fun statisticsPlayer() = adminScreenshots("statistics-player", ready = { waitForText(uiText("stats_skills"), substring = true) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.PLAYER.name, tournamentId = ONGOING, slotId = 1))
    }

    @Test
    fun activity() = adminScreenshots("activity") { nav -> ActivityScreen(nav) }

    /**
     * The registrations of a tournament before its draw: the settings, changed on the screen, and the list with
     * places, waiting list, a person to confirm, paid and food. A phone shows the settings first.
     */
    @Test
    fun registrations() = adminScreenshots("registrations", ready = { waitForText("bs99", substring = true) }) { nav ->
        RegistrationsScreen(nav, ScreenshotData.UPCOMING)
    }

    /**
     * The registrations as an editor sees them: the editor manages the people, but only who configures the tournament
     * changes the settings and makes the draw, so the screen has no Change, no Close registrations and no draw.
     */
    @Test
    fun registrationsEditor() = adminScreenshots(
        "registrations-editor",
        modules = { adminModules(role = GlobalUserRole.EDITOR) },
        variants = listOf(Variant(ScreenSize.Desktop, false), Variant(ScreenSize.Phone, false)) + phoneWithLargeText,
        ready = {
            waitForText("bs99", substring = true)
            waitForIdle()
        },
    ) { nav -> RegistrationsScreen(nav, ScreenshotData.UPCOMING) }

    /** The list of the registrations on a phone, scrolled past the settings. */
    @Test
    fun registrationsList() = adminScreenshots(
        "registrations-list",
        variants = componentVariants,
        ready = {
            waitForText("bs99", substring = true)
            // A slow swipe of the height of the settings, so it does not fling to the end.
            onNodeWithTag("registrations-list").performTouchInput {
                swipeUp(startY = bottom - 60f, endY = bottom - 620f, durationMillis = 1_000)
            }
            waitForText("04010001", substring = true)
        },
    ) { nav -> RegistrationsScreen(nav, ScreenshotData.UPCOMING) }

    /** The list of the registrations on a computer, scrolled past the settings: the columns of the extras and the amount. */
    @Test
    fun registrationsListDesktop() = adminScreenshots(
        "registrations-list",
        variants = listOf(Variant(ScreenSize.Desktop, dark = false)),
        ready = {
            waitForText("bs99", substring = true)
            onNodeWithTag("registrations-list").performTouchInput {
                swipeUp(startY = bottom - 40f, endY = top + 40f, durationMillis = 1_500)
            }
            waitForText("04010001", substring = true)
        },
    ) { nav -> RegistrationsScreen(nav, ScreenshotData.UPCOMING) }

    @Test
    fun roles() = adminScreenshots("roles", ready = { waitForText("Head referee") }) { nav -> RolesScreen(nav) }

    @Test
    fun organizations() = adminScreenshots("organizations", ready = { waitForText("Madrid Mahjong Club") }) { nav -> OrganizationsScreen(nav) }

    @Test
    fun errors() = adminScreenshots("errors") { nav -> ErrorsScreen(nav) }

    @Test
    fun timer() = adminScreenshots(
        "timer",
        ready = {
            waitForText("2:00:00")
            // The tournament, and with it the EMA logo, loads in the background.
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) { TimerStandaloneScreen(ONGOING, initialRound = 3, separateControls = false) }

    @Test
    fun timerRunning() = adminScreenshots("timer-running", ready = { waitForText("1:30:00") }) {
        // Round 3 started 30 minutes ago: Pause and Stop stay faint so the clock is what the room sees.
        val repository = remember { RunningClockTournamentRepository() }
        val controller = remember { RoundTimerController(repository, ONGOING, initialRound = 3, deviceNowMs = { RUNNING_NOW_MS }) }
        Surface(modifier = Modifier.fillMaxSize()) {
            TimerContent(controller = controller, themePreference = ThemePreference.System, onToggleTheme = {}, deviceNowMs = { RUNNING_NOW_MS })
        }
    }

    @Test
    fun timerIndependent() = adminScreenshots("timer-independent") { TimerStandaloneScreen(null, separateControls = false) }

    /**
     * The Timer of a tournament, stopped: the logos of its main organizer and of the EMA, each with the switch that keeps
     * it while the round runs, and the color of the organizer, here a yellow that needs dark text.
     */
    @Test
    fun timerBranded() = adminScreenshots(
        "timer-branded",
        modules = { adminModules(tournaments = BrandedTournamentRepository("#F9A825", fakeClubLogo)) },
        variants = brandedVariants,
        ready = {
            waitForText("2:00:00")
            // The logo loads from disk in the background.
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) { TimerStandaloneScreen(ONGOING, initialRound = 3, separateControls = false) }

    /** The same Timer while the round runs: the logos stay and their switches hide. */
    @Test
    fun timerBrandedRunning() = adminScreenshots(
        "timer-branded-running",
        modules = { adminModules(tournaments = BrandedTournamentRepository("#F9A825", fakeClubLogo, runningClock = true)) },
        variants = brandedVariants,
        ready = {
            waitForText("1:30:00")
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) { TimerStandaloneScreen(ONGOING, initialRound = 3, deviceNowMs = { RUNNING_NOW_MS }, separateControls = false) }

    /**
     * The projected ranking on the desktop and the web, paused: the logos in their corners, with no switches, buttons or
     * data line, which are in the Ranking control (Ernesto, 2026-12-01).
     */
    @Test
    fun rankingStandaloneBrandedPaused() = adminScreenshots(
        "ranking-standalone-branded-paused",
        modules = { adminModules(tournaments = BrandedTournamentRepository("#1565C0", fakeClubLogo)) },
        variants = brandedVariants,
        ready = {
            waitForText("LUCÍA MARTÍN", substring = true)
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = false))
        }
        RankingStandaloneScreen(ONGOING, clock = FixedClock, separateControls = true)
    }

    /** The projected ranking on the desktop and the web, playing: the logos stay. */
    @Test
    fun rankingStandaloneBranded() = adminScreenshots(
        "ranking-standalone-branded",
        modules = { adminModules(tournaments = BrandedTournamentRepository("#1565C0", fakeClubLogo)) },
        variants = brandedVariants,
        ready = {
            waitForText("LUCÍA MARTÍN", substring = true)
            // The logo loads from disk in the background.
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = true))
        }
        RankingStandaloneScreen(ONGOING, clock = FixedClock, separateControls = true)
    }

    /** The prize giving: the third place shows, the button reveals the second next (the first one waits). */
    @Test
    fun rankingStandaloneReveal() = adminScreenshots(
        "ranking-standalone-reveal",
        ready = {
            waitForText("LUCÍA MARTÍN", substring = true)
            onAllNodesWithText(adminText("reveal_third_place")).onFirst().performClick()
            waitForIdle()
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        // Before the last round the top three shows: the organizer hid it for the reveal.
        RankingStandaloneScreen(ONGOING, clock = FixedClock, separateControls = false, initialControl = RankingDisplayControl(playing = false, hiddenTopThree = mapOf("players" to true, "teams" to true, "chicken-hands" to true, "best-hands" to true)))
    }

    /** The podium on a screen of its own, bigger, with the third place revealed (Ernesto, 2026-11-30). */
    @Test
    fun rankingStandalonePodiumPage() = adminScreenshots(
        "ranking-standalone-podium-page",
        ready = {
            waitForText(adminText("reveal_third_place"), substring = true)
            onAllNodesWithText(adminText("reveal_third_place")).onFirst().performClick()
            waitForIdle()
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        RankingStandaloneScreen(
            ONGOING,
            clock = FixedClock,
            separateControls = false,
            initialControl = RankingDisplayControl(playing = false, hiddenTopThree = mapOf("players" to true, "teams" to true, "chicken-hands" to true, "best-hands" to true), podiumModes = mapOf("players" to RankingPodiumMode.FULL_SCREEN)),
        )
    }

    /**
     * The projected ranking run from "Ranking control" in another window: no buttons, the third place revealed. The
     * room sees it like this on the desktop and the web.
     */
    @Test
    fun rankingProjected() = adminScreenshots(
        "ranking-projected",
        // With the logo of the main organizer, beside the one of the EMA.
        modules = { adminModules(tournaments = BrandedTournamentRepository("#1565C0", fakeClubLogo)) },
        ready = {
            waitForText("LUCÍA MARTÍN", substring = true)
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = false, hiddenTopThree = mapOf("players" to true, "teams" to true, "chicken-hands" to true, "best-hands" to true)).reveal("players"))
        }
        RankingStandaloneScreen(ONGOING, clock = FixedClock, separateControls = true)
    }

    /** The control of the projected QR before any projection opens: its theme and language, and "Open projection". */
    @Test
    fun tableQrControl() = adminScreenshots("table-qr-control") {
        remember { TableQrDisplayLink.reset() }
        TableQrControlScreen("Madrid Open 2026", "https://mts.mahjongmadrid.com/madridopen/my-table", onOpenProjection = {}, onBack = {})
    }

    /** The control of the projected ranking, while it shows the players with their third place revealed. */
    @Test
    fun rankingControl() = adminScreenshots(
        "ranking-control",
        ready = {
            waitForText(adminText("reveal_place", adminText("podium_place_2")))
            waitForIdle()
        },
    ) {
        val titles = listOf(Res.string.players, Res.string.teams, Res.string.chicken_hands, Res.string.best_hands, Res.string.best_hand_scores, Res.string.best_table_scores).map { stringResource(it) }
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = false).reveal("players"))
            RankingDisplayLink.setStatus(
                ONGOING,
                RankingDisplayStatus(
                    pages = listOf(
                        RankingDisplayPage("players", titles[0], 3),
                        RankingDisplayPage("teams", titles[1], 3),
                        RankingDisplayPage("chicken-hands", titles[2], 3),
                        RankingDisplayPage("best-hands", titles[3], 3),
                        RankingDisplayPage("best-hand-scores", titles[4], 3),
                        RankingDisplayPage("best-table-scores", titles[5], 3),
                    ),
                    pageIndex = 0,
                    remainingSeconds = 7,
                    resultsHidden = true,
                    podiumSecret = true,
                    tournamentName = "Madrid Open 2026",
                    dataStatus = "Results r164 · loaded 10:00:00",
                    // The rounds: 3 of 4 have results, and the ranking of the third shows.
                    numRounds = 4,
                    roundsWithResults = listOf(1, 2, 3),
                    round = 3,
                ),
            )
        }
        RankingControlScreen(
            ONGOING,
            onOpenProjection = {},
            onBack = {},
            // The last round hidden from the players by default (Ernesto, 2026-11-30).
            loadTournament = { controlTournament() },
        )
    }

    /** The control while the projection pages on its own: the time left of the list on screen, the top three shown. */
    @Test
    fun rankingControlPlaying() = adminScreenshots(
        "ranking-control-playing",
        ready = {
            waitForText(adminText("ranking_control_next_in", 5), substring = true)
            waitForIdle()
        },
    ) {
        val titles = listOf(Res.string.players, Res.string.teams, Res.string.chicken_hands, Res.string.best_hands).map { stringResource(it) }
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = true))
            RankingDisplayLink.setStatus(
                ONGOING,
                RankingDisplayStatus(
                    pages = listOf(
                        RankingDisplayPage("players", titles[0], 3),
                        RankingDisplayPage("teams", titles[1], 3),
                        RankingDisplayPage("chicken-hands", titles[2], 3),
                        RankingDisplayPage("best-hands", titles[3], 3),
                    ),
                    pageIndex = 1,
                    remainingSeconds = 5,
                    part = 1,
                    parts = 3,
                    tournamentName = "Madrid Open 2026",
                    dataStatus = "Results r164 · loaded 10:00:00",
                    // The rounds: 3 of 4 have results, and the ranking of the third shows.
                    numRounds = 4,
                    roundsWithResults = listOf(1, 2, 3),
                    round = 3,
                ),
            )
        }
        RankingControlScreen(
            ONGOING,
            onOpenProjection = {},
            onBack = {},
            // The last round hidden from the players by default (Ernesto, 2026-11-30).
            loadTournament = { controlTournament() },
        )
    }

    /** The control while the projection is out of sight: paused, with the warning of why nothing moves. */
    @Test
    fun rankingControlHidden() = adminScreenshots(
        "ranking-control-hidden",
        ready = {
            waitForText(adminText("ranking_control_projection_hidden"))
            waitForIdle()
        },
    ) {
        val titles = listOf(Res.string.players, Res.string.teams, Res.string.chicken_hands, Res.string.best_hands).map { stringResource(it) }
        remember {
            RankingDisplayLink.reset()
            RankingDisplayLink.setControl(ONGOING, RankingDisplayControl(playing = true))
            RankingDisplayLink.setStatus(
                ONGOING,
                RankingDisplayStatus(
                    pages = listOf(
                        RankingDisplayPage("players", titles[0], 3),
                        RankingDisplayPage("teams", titles[1], 3),
                        RankingDisplayPage("chicken-hands", titles[2], 3),
                        RankingDisplayPage("best-hands", titles[3], 3),
                    ),
                    pageIndex = 1,
                    remainingSeconds = 5,
                    hidden = true,
                    part = 1,
                    parts = 3,
                    tournamentName = "Madrid Open 2026",
                    dataStatus = "Results r164 · loaded 10:00:00",
                    // The rounds: 3 of 4 have results, and the ranking of the third shows.
                    numRounds = 4,
                    roundsWithResults = listOf(1, 2, 3),
                    round = 3,
                ),
            )
        }
        RankingControlScreen(
            ONGOING,
            onOpenProjection = {},
            onBack = {},
            // The last round hidden from the players by default (Ernesto, 2026-11-30).
            loadTournament = { controlTournament() },
        )
    }

    @Test
    fun rankingStandalone() = adminScreenshots(
        "ranking-standalone",
        modules = { adminModules(tournaments = BrandedTournamentRepository("#1565C0", fakeClubLogo)) },
        ready = {
            waitForText("LUCÍA MARTÍN", substring = true)
            // The EMA logo loads in the background.
            Thread.sleep(1_500)
            waitForIdle()
        },
    ) {
        RankingStandaloneScreen(ONGOING, clock = FixedClock, separateControls = false)
    }
}

/**
 * The tournaments of the screenshots, with [ONGOING] organized by a club of the color [hex]. With [runningClock], round 3
 * has run for 30 minutes.
 */
private class BrandedTournamentRepository(
    hex: String,
    logoUrl: String? = null,
    private val runningClock: Boolean = false,
) : ScreenshotTournamentRepository(
    ScreenshotData.tournaments.map { tournament ->
        if (tournament.id != ONGOING) return@map tournament
        // The co-organizer with a logo too, so its logo shows beside the one of the EMA (Ernesto, 2026-11-30).
        val organizers = tournament.organizers.mapIndexed { index, organizer -> if (index == 0) organizer.copy(primaryColor = hex, logoUrl = logoUrl) else organizer.copy(logoUrl = logoUrl) }
        tournament.copy(primaryColor = hex, organizers = organizers)
    },
) {
    override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> = if (runningClock) RunningClockTournamentRepository().getRoundClocks(tournamentId) else super.getRoundClocks(tournamentId)
}

/** [ONGOING] hides its results from round 3 until the prize giving, not revealed yet. */
private class HiddenResultsTournamentRepository :
    ScreenshotTournamentRepository(
        ScreenshotData.tournaments.map { if (it.id == ONGOING) it.copy(hideResultsFromRound = 3, resultsHiddenFromRound = 3) else it },
    )

/** The tournament of the ranking control: the last round hidden by default, and an organizer and a co-organizer with logos. */
private fun controlTournament() = Tournament(
    id = ONGOING,
    name = "Madrid Open 2026",
    isTeams = true,
    numPlayers = 16,
    numRounds = 4,
    hideResultsFromRound = 4,
    organizers = ScreenshotData.tournaments.first { it.id == ONGOING }.organizers.map { it.copy(logoUrl = fakeClubLogo) },
)

/** A club logo on disk, so the screenshot needs no network. */
private val fakeClubLogo: String = checkNotNull(BrandedTournamentRepository::class.java.getResource("/fake-club-logo.png")).toString()

/** The device and server time of the running Timer capture. */
private const val RUNNING_NOW_MS = 1_779_000_000_000L

/** Round 3 of [ONGOING] has run for 30 minutes. */
private class RunningClockTournamentRepository : ScreenshotTournamentRepository() {
    override suspend fun getRoundClocks(tournamentId: String): AppResult<RoundClocks> = AppResult.Success(
        RoundClocks(clocks = listOf(RoundClock(roundId = 3, startedAtMs = RUNNING_NOW_MS - 30 * 60_000L)), serverNowMs = RUNNING_NOW_MS),
    )
}

/** Phone and desktop, light and dark: enough to see the color of an organizer. */
private val brandedVariants = listOf(ScreenSize.Phone, ScreenSize.Desktop).flatMap { listOf(Variant(it, false), Variant(it, true)) }

/** A "loaded at" time that does not change between runs. */
private object FixedClock : Clock {
    override fun now(): Instant = Instant.parse("2026-05-16T10:00:00Z")
}

/** The tables of [ONGOING] repeated over [rounds] rounds, with the table numbers shuffled so every round differs. */
private class ManyRoundsTournamentRepository(private val rounds: Int = 24) : ScreenshotTournamentRepository() {
    override suspend fun listTournamentTables(tournamentId: String, roundId: Int?, refreshMode: RefreshMode): AppResult<List<TournamentTable>> {
        val base = ScreenshotData.tables(tournamentId)
        val tables = (1..rounds).flatMap { round ->
            base.filter { it.roundId == (round - 1) % 4 + 1 }.map { table ->
                table.copy(roundId = round, tableId = (table.tableId * 7 + round * 5) % 40 + 1)
            }
        }
        return AppResult.Success(tables.filter { roundId == null || it.roundId == roundId })
    }
}

/** The tournament in play as one that had registrations, with their payments and extra options. */
private fun withRegistrations() = ScreenshotTournamentRepository(
    tournaments = ScreenshotData.tournaments.map { if (it.id == ONGOING) it.copy(registration = ScreenshotData.registrationSettings) else it },
)
