package com.etologic.mahjongtournamentsuite.player.screenshots

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import com.etologic.mahjongtournamentsuite.domain.model.AppResult
import com.etologic.mahjongtournamentsuite.domain.model.ControlMode
import com.etologic.mahjongtournamentsuite.domain.model.GlobalUserRole
import com.etologic.mahjongtournamentsuite.domain.model.MyRegistration
import com.etologic.mahjongtournamentsuite.domain.model.MyTournamentSlot
import com.etologic.mahjongtournamentsuite.domain.model.MyTournaments
import com.etologic.mahjongtournamentsuite.domain.model.OwnRegistration
import com.etologic.mahjongtournamentsuite.domain.model.RegistrationStatus
import com.etologic.mahjongtournamentsuite.domain.model.RoundControl
import com.etologic.mahjongtournamentsuite.player.AppPlatform
import com.etologic.mahjongtournamentsuite.player.AppsNoticeDialog
import com.etologic.mahjongtournamentsuite.player.AppsScreen
import com.etologic.mahjongtournamentsuite.player.COMBINATION_DIALOG_TAG
import com.etologic.mahjongtournamentsuite.player.CombinationDialog
import com.etologic.mahjongtournamentsuite.player.Combinations
import com.etologic.mahjongtournamentsuite.player.CombinationsScreen
import com.etologic.mahjongtournamentsuite.player.LocalWebApps
import com.etologic.mahjongtournamentsuite.player.MainTab
import com.etologic.mahjongtournamentsuite.player.MyTableButton
import com.etologic.mahjongtournamentsuite.player.MyTableReminderDialog
import com.etologic.mahjongtournamentsuite.player.MyTournamentMark
import com.etologic.mahjongtournamentsuite.player.PLAYER_ALL_TOURNAMENTS_TAG
import com.etologic.mahjongtournamentsuite.player.PLAYER_ALL_TOURNAMENTS_TITLE_TAG
import com.etologic.mahjongtournamentsuite.player.PenaltiesScreen
import com.etologic.mahjongtournamentsuite.player.RANKING_KIND_CHOICE_TAG
import com.etologic.mahjongtournamentsuite.player.RANKING_NEXT_TAG
import com.etologic.mahjongtournamentsuite.player.REGISTRATION_ACTION_TAG
import com.etologic.mahjongtournamentsuite.player.REGISTRATION_INFO_CARD_TAG
import com.etologic.mahjongtournamentsuite.player.RankingKind
import com.etologic.mahjongtournamentsuite.player.RankingShareDialog
import com.etologic.mahjongtournamentsuite.player.RoundMoment
import com.etologic.mahjongtournamentsuite.player.SEAT_OPTION_TAG
import com.etologic.mahjongtournamentsuite.player.SHARE_RESULTS_FAB_TAG
import com.etologic.mahjongtournamentsuite.player.SharedRankingLine
import com.etologic.mahjongtournamentsuite.player.SignInScreen
import com.etologic.mahjongtournamentsuite.player.StatisticsRoute
import com.etologic.mahjongtournamentsuite.player.StatisticsScreen
import com.etologic.mahjongtournamentsuite.player.TableScreen
import com.etologic.mahjongtournamentsuite.player.TournamentCard
import com.etologic.mahjongtournamentsuite.player.TournamentFilter
import com.etologic.mahjongtournamentsuite.player.TournamentFiltersDialog
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerRoute
import com.etologic.mahjongtournamentsuite.player.TournamentPlayerScreen
import com.etologic.mahjongtournamentsuite.player.TournamentScreen
import com.etologic.mahjongtournamentsuite.player.TournamentStanding
import com.etologic.mahjongtournamentsuite.player.TournamentStatus
import com.etologic.mahjongtournamentsuite.player.TournamentTeamRoute
import com.etologic.mahjongtournamentsuite.player.TournamentTeamScreen
import com.etologic.mahjongtournamentsuite.player.TournamentsScreen
import com.etologic.mahjongtournamentsuite.player.WebApps
import com.etologic.mahjongtournamentsuite.player.publishedVersions
import com.etologic.mahjongtournamentsuite.player.rankingKindTabTag
import com.etologic.mahjongtournamentsuite.presentation.components.AppCreditsDialog
import com.etologic.mahjongtournamentsuite.presentation.components.StatisticsScope
import com.etologic.mahjongtournamentsuite.presentation.components.roundTabTag
import com.etologic.mahjongtournamentsuite.presentation.platform.LocalSuiteAppSwitcher
import com.etologic.mahjongtournamentsuite.screenshots.ScreenSize
import com.etologic.mahjongtournamentsuite.screenshots.Variant
import com.etologic.mahjongtournamentsuite.screenshots.allVariants
import com.etologic.mahjongtournamentsuite.screenshots.componentVariants
import com.etologic.mahjongtournamentsuite.screenshots.dialogVariants
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.COMPLETED
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.INDIVIDUAL
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.ONGOING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotData.UPCOMING
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotRegistrationRepository
import com.etologic.mahjongtournamentsuite.screenshots.fake.ScreenshotTournamentRepository
import com.etologic.mahjongtournamentsuite.screenshots.phoneInEveryLanguage
import com.etologic.mahjongtournamentsuite.screenshots.phoneWithLargeText
import kotlinx.coroutines.runBlocking
import mahjongtournamentsuite.playerapp.generated.resources.Res
import mahjongtournamentsuite.playerapp.generated.resources.combinations_points
import org.jetbrains.compose.resources.getPluralString
import kotlin.test.Test

/** Every screen and tab of the player app with the data of ScreenshotData, signed in as Lucía (player 1). */
@OptIn(ExperimentalTestApi::class)
class PlayerScreensScreenshotTest {
    /**
     * Waits for the Madrid Open, by its name or, with a big text where the top bar has no room for the name, by its short
     * name: the title never gets smaller than the text the user chose (Ernesto, 2026-12-06).
     */
    private fun ComposeUiTest.waitForMadridOpen() {
        waitUntil(timeoutMillis = 10_000) {
            listOf("Madrid Open 2026", "MOM26").any { onAllNodesWithText(it, substring = true).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    /** Opens a main tab of the tournament ([MainTab]) by its title in the language of the screenshot, once the tournament is loaded. */
    private fun ComposeUiTest.openTab(tab: Int) {
        waitForMadridOpen()
        val title = playerText(MainTab.title(tab).key)
        waitForText(title)
        onAllNodesWithText(title).onFirst().performClick()
        waitForIdle()
    }

    /**
     * Opens the ranking, then goes to the ranking with the title [key]: with its tab on a big screen, with the arrows on
     * a phone.
     */
    private fun ComposeUiTest.openRankingKind(key: String) {
        openTab(MainTab.RANKING)
        val title = playerText(key)
        val tab = rankingKindTabTag(RankingKind.entries.first { it.title.key == key })
        waitForIdle()
        if (onAllNodesWithTag(tab).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tab).performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
            return
        }
        repeat(6) {
            if (onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty()) return
            // A button ignores a second press within 500 ms of real time.
            Thread.sleep(600)
            onNodeWithTag(RANKING_NEXT_TAG).performClick()
            waitForIdle()
        }
        waitForText(title)
    }

    @Test
    fun myTableReminder() = playerScreenshots(
        "dialogs/my-table-reminder",
        variants = dialogVariants,
        ready = { waitForText(playerText("my_table_go")) },
    ) {
        MyTableReminderDialog(
            "Madrid Open 2026",
            "MO 2026",
            roundId = 3,
            tableId = 7,
            moment = RoundMoment.StartedAgo(12 * 60_000L),
            onOpen = {},
            onDismiss = {},
            startTime = "16:00",
        )
    }

    @Test
    fun credits() = playerScreenshots(
        "dialogs/credits",
        variants = dialogVariants,
        ready = { waitForText("www.martinpersson.org") },
    ) {
        AppCreditsDialog(onDismiss = {})
    }

    /** The dialog of a combination: its tiles, its detail and the examples of the Green Book. */
    private fun combinationDialog(id: String) = playerScreenshots(
        "dialogs/combination-${id.replace('_', '-')}",
        variants = dialogVariants,
        ready = { waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(COMBINATION_DIALOG_TAG).fetchSemanticsNodes().isNotEmpty() } },
    ) {
        CombinationDialog(Combinations.first { it.id == id }, onDismiss = {})
    }

    @Test
    fun combinationWithExamples() = combinationDialog("big_four_winds")

    @Test
    fun combinationWithoutExamples() = combinationDialog("pure_double_chow")

    @Test
    fun myTableButton() = playerScreenshots("components/my-table-button", variants = componentVariants, ready = { waitForText("Go to my table") }) {
        Box(Modifier.fillMaxSize()) { MyTableButton(onClick = {}, modifier = Modifier.align(Alignment.BottomEnd)) }
    }

    /**
     * The places of the player on the cards of the list of tournaments: gold, silver and bronze for the first three,
     * the color of the text for the others, a tournament without teams and one without the places of the hands.
     */
    @Composable
    private fun StandingCards() {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TournamentCard(
                ScreenshotData.tournament(ONGOING),
                TournamentStanding(
                    position = 1, of = 16, points = 12.0, score = 210, teamRank = 2, teamOf = 4, teamPoints = 18.5,
                    chickenRank = 3, chickenHands = 2, chickenOf = 7, bestHandRank = 1, bestHand = 88, bestHandOf = 64,
                ),
                mark = MyTournamentMark.PLAYS,
            ) {}
            TournamentCard(
                ScreenshotData.tournament(COMPLETED),
                TournamentStanding(
                    position = 7, of = 16, points = 4.5, score = -35, teamRank = 4, teamOf = 4, teamPoints = -6.0,
                    chickenRank = 5, chickenHands = 1, chickenOf = 9, bestHandRank = 12, bestHand = 32, bestHandOf = 64,
                ),
                mark = MyTournamentMark.PLAYS,
            ) {}
            TournamentCard(
                ScreenshotData.tournament(INDIVIDUAL),
                TournamentStanding(position = 3, of = 16, points = 9.0, score = 120, bestHandRank = 2, bestHand = 64, bestHandOf = 64),
                mark = MyTournamentMark.PLAYS,
            ) {}
        }
    }

    @Test
    fun tournamentStandings() = playerScreenshots(
        "components/tournament-standings",
        variants = componentVariants,
        ready = { waitForText("Paris Classic 2026") },
    ) { StandingCards() }

    @Test
    fun tournamentStandingsTooltip() = playerScreenshots(
        "components/tournament-standings-tooltip",
        variants = componentVariants,
        ready = {
            waitForText("Paris Classic 2026")
            // The mouse over the ranking line (its number and icon) shows its tooltip.
            onAllNodes(hasContentDescription("Ranking")).onFirst().performMouseInput { moveTo(center) }
            waitForText("Ranking", substring = true)
        },
    ) { StandingCards() }

    @Test
    fun signIn() = playerScreenshots("sign-in", modules = { playerModules(account = null) }) { nav -> SignInScreen(nav, null) }

    @Test
    fun tournaments() = playerScreenshots("tournaments", ready = { waitForMadridOpen() }) { nav ->
        TournamentsScreen(nav)
    }

    /**
     * An account that can manage tournaments: the top bar has the button to the admin app. On a phone it goes into the menu with the profile.
     */
    @Test
    fun tournamentsAdminSwitch() = playerScreenshots(
        "tournaments-admin-switch",
        modules = { playerModules(account = ScreenshotData.playerAccount.copy(roles = setOf(GlobalUserRole.PLAYER, GlobalUserRole.EDITOR))) },
        variants = listOf(ScreenSize.Phone, ScreenSize.Tablet, ScreenSize.Desktop).flatMap { size -> listOf(Variant(size, false), Variant(size, true)) } +
            phoneWithLargeText,
        ready = {
            waitForMadridOpen()
            val label = uiText("app_switch_to_admin")
            // The button shows once the roles of the account load. On a phone it is in the menu, so it may not be there.
            runCatching {
                waitUntil(timeoutMillis = 3_000) {
                    onAllNodes(hasContentDescription(label) or hasText(label)).fetchSemanticsNodes().isNotEmpty()
                }
            }
        },
    ) { nav ->
        CompositionLocalProvider(LocalSuiteAppSwitcher provides {}) { TournamentsScreen(nav) }
    }

    /** The Stats tab of the start screen: the own player is chosen, with the picker to change it on top. */
    @Test
    fun statisticsTab() = playerScreenshots(
        "statistics-tab",
        ready = {
            openStatsTab()
            waitForText(uiText("stats_skills"), substring = true)
        },
    ) { nav -> TournamentsScreen(nav) }

    /** The tournaments of the own player. Every card starts folded: the newest one is tapped open, with its second round chosen. */
    @Test
    fun statisticsTabByTournaments() = playerScreenshots(
        "statistics-tab-by-tournaments",
        ready = {
            openStatsTab()
            waitForText(uiText("stats_skills"), substring = true)
            // The card is the last "Madrid Open 2026" on screen: the panel above may name it too.
            waitForMadridOpen()
            onAllNodesWithText("Madrid Open 2026").onLast().performScrollTo().performClick()
            waitForIdle()
            // Totals or one round, as tabs: Round 2 is chosen.
            onNodeWithTag(roundTabTag(2)).performScrollTo().performClick()
            waitForIdle()
        },
    ) { nav -> TournamentsScreen(nav) }

    /** Without an account the Stats tab shows all tournaments and players. */
    @Test
    fun statisticsTabGuest() = playerScreenshots(
        "statistics-tab-guest",
        modules = { playerModules(account = null) },
        ready = {
            openStatsTab()
            waitForText(uiText("stats_filter_everything"), substring = true)
            waitForText(uiText("stats_totals"), substring = true)
        },
    ) { nav -> TournamentsScreen(nav) }

    private fun ComposeUiTest.openStatsTab() {
        waitForMadridOpen()
        val title = playerText("stats_title")
        waitForText(title)
        onAllNodesWithText(title).onFirst().performClick()
        waitForIdle()
    }

    @Test
    fun tournamentsGuest() = playerScreenshots(
        "tournaments-guest",
        modules = { playerModules(account = null) },
        ready = { waitForMadridOpen() },
    ) { nav -> TournamentsScreen(nav) }

    /**
     * The More menu of the top bar, open: Support, Privacy and the rules. On a phone they are entries of the three-dots
     * menu of the bar, so the test opens the menus until Privacy shows.
     */
    @Test
    fun tournamentsMoreMenu() = playerScreenshots(
        "tournaments-more-menu",
        variants = listOf(ScreenSize.Desktop, ScreenSize.Phone).flatMap { listOf(Variant(it, false), Variant(it, true)) } + phoneInEveryLanguage +
            phoneWithLargeText,
        ready = {
            waitForMadridOpen()
            val more = playerText("menu_more")
            val privacy = playerText("menu_privacy")
            val menus = onAllNodes((hasText(more) or hasContentDescription(more) or hasContentDescription(uiText("menu"))) and hasClickAction())
            var index = 0
            while (onAllNodesWithText(privacy).fetchSemanticsNodes().isEmpty() && index < menus.fetchSemanticsNodes().size) {
                menus[index++].performClick()
                waitForIdle()
            }
            waitForText(privacy)
        },
    ) { nav -> TournamentsScreen(nav) }

    /** An editor in a tournament: the button to the admin app stays in the top bar, also on a phone (Ernesto, 2026-12-14). */
    @Test
    fun tournamentAdminSwitch() = playerScreenshots(
        "tournament-admin-switch",
        modules = { playerModules(account = ScreenshotData.playerAccount.copy(roles = setOf(GlobalUserRole.PLAYER, GlobalUserRole.EDITOR))) },
        variants = listOf(Variant(ScreenSize.Desktop, false), Variant(ScreenSize.Phone, false), Variant(ScreenSize.Phone, true)) + phoneWithLargeText,
        ready = {
            openTab(MainTab.TABLES)
            val label = uiText("app_switch_to_admin")
            // The button shows once the roles of the account load.
            runCatching {
                waitUntil(timeoutMillis = 3_000) {
                    onAllNodes(hasContentDescription(label) or hasText(label)).fetchSemanticsNodes().isNotEmpty()
                }
            }
        },
    ) { nav ->
        CompositionLocalProvider(LocalSuiteAppSwitcher provides {}) { TournamentScreen(nav, ONGOING) }
    }

    @Test
    fun tournamentTables() = playerScreenshots("tournament-tables", ready = { openTab(MainTab.TABLES) }) { nav -> TournamentScreen(nav, ONGOING) }

    @Test
    fun tournamentRanking() = playerScreenshots("tournament-ranking", ready = { openTab(MainTab.RANKING) }) { nav -> TournamentScreen(nav, ONGOING) }

    /** The chicken hands of the ranking. */
    @Test
    fun tournamentRankingChicken() = playerScreenshots(
        "tournament-ranking-chicken",
        ready = {
            openRankingKind("ranking_chicken_hands")
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The list of the rankings, open after a tap on the name of the ranking (Ernesto, 2026-12-12). */
    @Test
    fun tournamentRankingKinds() = playerScreenshots(
        "tournament-ranking-kinds",
        // Only a phone has the list: a bigger screen shows every ranking as a tab (Ernesto, 2026-12-18).
        variants = allVariants.filter { it.size == ScreenSize.Phone },
        ready = {
            openRankingKind("ranking_chicken_hands")
            onNodeWithTag(RANKING_KIND_CHOICE_TAG).performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The best table scores of the ranking: the highest scores of a player in one table, with its round and table. */
    @Test
    fun tournamentRankingTableScores() = playerScreenshots(
        "tournament-ranking-table-scores",
        ready = {
            openRankingKind("ranking_best_table_scores")
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The best hand scores of the ranking: what the winner got from the others, a self-draw paid by three. */
    @Test
    fun tournamentRankingHandScores() = playerScreenshots(
        "tournament-ranking-hand-scores",
        ready = {
            openRankingKind("ranking_best_hand_scores")
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The results are hidden from round 3 until the prize giving: the ranking after round 2 with its frozen notice. */
    @Test
    fun tournamentRankingHidden() = playerScreenshots(
        "tournament-ranking-hidden",
        modules = { playerModules(tournaments = HiddenResultsTournamentRepository()) },
        ready = { openTab(MainTab.RANKING) },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The ranking as it was at the end of round 1, chosen in the tabs of the rounds (Ernesto, 2026-12-14). */
    @Test
    fun tournamentRankingAfterRound() = playerScreenshots(
        "tournament-ranking-after-round",
        ready = {
            openTab(MainTab.RANKING)
            onNodeWithTag(roundTabTag(1)).performClick()
            waitForIdle()
        },
    ) { nav -> TournamentScreen(nav, ONGOING) }

    /** The preview of a ranking that is shared as an image. */
    @Test
    fun rankingShare() = playerScreenshots(
        "dialogs/ranking-share",
        variants = dialogVariants,
        ready = { waitForText("LUCÍA MARTÍN") },
    ) {
        val names = listOf("LUCÍA MARTÍN" to "ES", "JONAS BERG" to "SE", "MARIE DUBOIS" to "FR", "LUCA ROSSI" to "IT", "ANNA KOWALSKA" to "PL", "TOM JANSEN" to "NL")
        RankingShareDialog(
            tournament = "Madrid Open 2026",
            subtitle = "Ranking after round 3",
            lines = names.mapIndexed { index, (name, country) ->
                SharedRankingLine(index + 1, name, country, main = "${10 - index}", second = "${120 - index * 45}", mine = index == 0)
            },
            pastRound = true,
            onDismiss = {},
        )
    }

    /** The Me tab of the signed-in player of [ONGOING]: all the own rounds with the table in play marked, and the team. */
    @Test
    fun tournamentMe() = playerScreenshots("tournament-me", ready = {
        openTab(MainTab.ME)
        waitForText(uiText("summary_place_chart").uppercase())
    }) { nav -> TournamentScreen(nav, ONGOING) }

    /** The Stats tab of the signed-in player of [ONGOING]: the own page, between Tables and Info (2026-12-17). */
    @Test
    fun tournamentStats() = playerScreenshots("tournament-stats", ready = {
        openTab(MainTab.STATS)
        waitForText(uiText("stats_totals"))
    }) { nav -> TournamentScreen(nav, ONGOING) }

    /** The page of a player, with no tabs: the place, the rounds, the statistics and the tables. */
    @Test
    fun tournamentPlayer() = playerScreenshots("tournament-player", ready = {
        waitForText("EMA 04010001", substring = true)
        waitForText(uiText("stats_totals"))
    }) { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }

    /** The end of the page of a player: its tables, then the button that shows the statistics of all its tournaments under them. */
    @Test
    fun tournamentPlayerEnd() = playerScreenshots("tournament-player-end", ready = {
        waitForText(uiText("stats_totals"))
        onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TAG).performScrollTo()
        waitForIdle()
    }) { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 2)) }

    /** The preview of all the rounds of the player, from the floating button "Share my results", with its Share button. */
    @Test
    fun tournamentPlayerShareResults() = playerScreenshots("tournament-player-share-results", ready = {
        waitForText(uiText("stats_totals"))
        onNodeWithTag(SHARE_RESULTS_FAB_TAG).performClick()
        waitForText(uiText("summary_place_chart").uppercase())
    }) { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }

    /** The statistics of all the tournaments of the player, under the title "All tournaments", after those of this one. */
    @Test
    fun tournamentPlayerAllTournaments() = playerScreenshots(
        "tournament-player-all-tournaments",
        ready = {
            waitForText(uiText("stats_totals"))
            onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TAG).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            waitForText(uiText("stat_tournaments"))
            onNodeWithTag(PLAYER_ALL_TOURNAMENTS_TITLE_TAG).performScrollTo()
            waitForIdle()
        },
    ) { nav -> TournamentPlayerScreen(nav, TournamentPlayerRoute(ONGOING, slotId = 1)) }

    /** The page of a team, opened from the ranking of the teams. */
    @Test
    fun tournamentTeam() = playerScreenshots("tournament-team", ready = { waitForText(playerText("team_members")) }) { nav ->
        TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 1))
    }

    /** The members of a team, each one with its points, score and win rate in three small cells. */
    @Test
    fun tournamentTeamMembers() = playerScreenshots("tournament-team-members", ready = {
        waitForText(playerText("team_members"))
        onAllNodesWithText(playerText("team_member_win_rate"))[3].performScrollTo()
        waitForIdle()
    }) { nav -> TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 1)) }

    /** The end of the page of a team: its tables, one round at a time. */
    @Test
    fun tournamentTeamTables() = playerScreenshots("tournament-team-tables", ready = {
        waitForText(playerText("team_members"))
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithText(playerText("player_tables_title")).fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(playerText("player_tables_title")).onFirst().performScrollTo()
        waitForIdle()
    }) { nav -> TournamentTeamScreen(nav, TournamentTeamRoute(ONGOING, 1)) }

    /** The statistics of the tournament, opened from the end of Info. */
    @Test
    fun tournamentStatistics() = playerScreenshots("tournament-statistics", ready = { waitForText(uiText("stats_totals")) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = ONGOING))
    }

    @Test
    fun tournamentInfo() = playerScreenshots("tournament-info", ready = { openTab(MainTab.INFO) }) { nav -> TournamentScreen(nav, ONGOING) }

    /** A tournament before its draw: one page without tabs, the card folded on top and the list of the registrations below. */
    @Test
    fun tournamentRegistrations() = playerScreenshots(
        "tournament-registrations",
        modules = {
            playerModules(
                tournaments = RegistrationTournamentRepository(),
                registrations = ScreenshotRegistrationRepository(
                    own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "t-red", extras = ScreenshotData.registrationAnswers(0)),
                ),
            )
        },
        ready = { waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("registration-line").fetchSemanticsNodes().isNotEmpty() } },
    ) { nav -> TournamentScreen(nav, UPCOMING, registrations = true) }

    /** The own registration being changed: the extra options with their prices, the food restrictions and the total. */
    @Test
    fun tournamentRegistrationsManage() = playerScreenshots(
        "tournament-registrations-manage",
        modules = {
            playerModules(
                tournaments = RegistrationTournamentRepository(),
                registrations = ScreenshotRegistrationRepository(
                    own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "t-red", extras = ScreenshotData.registrationAnswers(0)),
                ),
            )
        },
        ready = {
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(REGISTRATION_ACTION_TAG).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag(REGISTRATION_ACTION_TAG).performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("extra-dinner").fetchSemanticsNodes().isNotEmpty() }
        },
    ) { nav -> TournamentScreen(nav, UPCOMING, registrations = true) }

    /** The form to register, for a guest: a screen with its sections, the index at the side when it fits (2026-12-23). */
    @Test
    fun tournamentRegistrationForm() = playerScreenshots(
        "tournament-registration-form",
        modules = { playerModules(account = null, tournaments = RegistrationTournamentRepository()) },
        ready = {
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(REGISTRATION_ACTION_TAG).fetchSemanticsNodes().isNotEmpty() }
            onNodeWithTag(REGISTRATION_ACTION_TAG).performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("registration-no-ema").fetchSemanticsNodes().isNotEmpty() }
        },
    ) { nav -> TournamentScreen(nav, UPCOMING) }

    /** A tournament before its draw, for a guest: the card says that registrations are open, and the pink button registers. */
    @Test
    fun tournamentInfoRegistrationOpen() = playerScreenshots(
        "tournament-info-registration-open",
        modules = { playerModules(account = null, tournaments = RegistrationTournamentRepository()) },
        ready = { waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(REGISTRATION_INFO_CARD_TAG).fetchSemanticsNodes().isNotEmpty() } },
    ) { nav -> TournamentScreen(nav, UPCOMING) }

    /** The same page for a person with a place: the card says the place and the pink button opens "My registration". */
    @Test
    fun tournamentInfoRegistrationMine() = playerScreenshots(
        "tournament-info-registration-mine",
        modules = {
            playerModules(
                tournaments = RegistrationTournamentRepository(),
                registrations = ScreenshotRegistrationRepository(
                    own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, teamId = "t-red", extras = ScreenshotData.registrationAnswers(0)),
                ),
            )
        },
        ready = { waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(REGISTRATION_ACTION_TAG).fetchSemanticsNodes().isNotEmpty() } },
    ) { nav -> TournamentScreen(nav, UPCOMING) }

    /** After the draw, the Info tab keeps the own registration: what the person pays and its options, with Edit. */
    @Test
    fun tournamentInfoRegistration() = playerScreenshots(
        "tournament-info-registration",
        modules = {
            playerModules(
                tournaments = ScreenshotTournamentRepository(
                    tournaments = ScreenshotData.tournaments.map { if (it.id == UPCOMING) it.copy(registration = ScreenshotData.registrationSettings) else it },
                ),
                registrations = ScreenshotRegistrationRepository(
                    own = OwnRegistration("04010001", "LUCÍA MARTÍN", "ES", RegistrationStatus.CONFIRMED, 1, extras = ScreenshotData.registrationAnswers(0)),
                ),
            )
        },
        ready = {
            waitForText("Berlin Spring 2099", substring = true)
            val info = playerText(MainTab.title(MainTab.INFO).key)
            waitForText(info)
            onAllNodesWithText(info).onFirst().performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("registration-own-info").fetchSemanticsNodes().isNotEmpty() }
        },
    ) { nav -> TournamentScreen(nav, UPCOMING) }

    /** The same list for a person with a place and no team yet: the big warning of the missing team is on top. */
    @Test
    fun tournamentRegistrationsTeamMissing() = playerScreenshots(
        "tournament-registrations-team-missing",
        modules = {
            playerModules(
                tournaments = RegistrationTournamentRepository(),
                registrations = ScreenshotRegistrationRepository(
                    own = OwnRegistration("04010007", "", "ES", RegistrationStatus.CONFIRMED, 7),
                ),
            )
        },
        ready = { waitForText(playerText("preg_team_missing_title")) },
    ) { nav -> TournamentScreen(nav, UPCOMING, registrations = true) }

    /** The card of a tournament that takes registrations, with its button to register, for a guest. */
    @Test
    fun tournamentsRegistrationGuest() = playerScreenshots(
        "tournaments-registration-guest",
        modules = { playerModules(account = null, tournaments = RegistrationTournamentRepository()) },
        ready = { waitForText("Berlin Spring 2099", substring = true) },
    ) { nav -> TournamentsScreen(nav) }

    /** The All tab of the same account: the ribbons of every own tournament (plays, played, has a place). */
    @Test
    fun tournamentsMine() = playerScreenshots(
        "tournaments-mine",
        modules = { playerModules(tournaments = MineTournamentRepository()) },
        ready = { openStartTab("tournaments_tab_all") },
    ) { nav -> TournamentsScreen(nav) }

    /** The My tournaments tab of the same account: only its own tournaments, with the search and FILTERS (2026-12-09). */
    @Test
    fun tournamentsMineTab() = playerScreenshots(
        "tournaments-mine-tab",
        modules = { playerModules(tournaments = MineTournamentRepository()) },
        ready = { openStartTab("tournaments_tab_mine") },
    ) { nav -> TournamentsScreen(nav) }

    private fun ComposeUiTest.openStartTab(key: String) {
        val title = playerText(key)
        waitForText(title)
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag("tournament-mark").fetchSemanticsNodes().isNotEmpty() }
        onAllNodesWithText(title).onFirst().performClick()
        waitForIdle()
    }

    @Test
    fun tableCompleted() = playerScreenshots("table-completed", ready = { waitForText("LUCÍA MARTÍN", substring = true) }) { nav ->
        TableScreen(nav, ONGOING, roundId = 1, tableId = 1)
    }

    @Test
    fun tableInPlay() = playerScreenshots("table-in-play", ready = { waitForText("LUCÍA MARTÍN", substring = true) }) { nav ->
        TableScreen(nav, ONGOING, roundId = 3, tableId = 1)
    }

    // A table of a round that has not started: the start time above the seats, and no Diffs switch until the gong.
    @Test
    fun tableNotStarted() = playerScreenshots(
        "table-not-started",
        modules = { playerModules(tournaments = SeatsOpenTournamentRepository()) },
        ready = { waitForText("PIERRE MOREAU", substring = true) },
    ) { nav ->
        TableScreen(nav, ONGOING, roundId = 4, tableId = 1)
    }

    // The seats dialog with two seats picked: the seated players as quiet cards with their wind under the line, and Cancel
    // under Start again.
    @Test
    fun seatsDialog() = playerScreenshots(
        "seats-dialog",
        modules = { playerModules(tournaments = SeatsOpenTournamentRepository()) },
        ready = {
            waitForText("PIERRE MOREAU", substring = true)
            onAllNodesWithText(playerText("seats_change")).onFirst().performScrollTo().performClick()
            repeat(2) {
                waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(SEAT_OPTION_TAG).fetchSemanticsNodes().isNotEmpty() }
                // The last option, so no other card moves under the tap of the test and shows its press in the capture
                // (Ernesto, 2026-12-06: "why are these two greys different?").
                onAllNodesWithTag(SEAT_OPTION_TAG).onLast().performScrollTo().performClick()
            }
            waitForText(playerText("seats_restart"))
        },
    ) { nav ->
        TableScreen(nav, ONGOING, roundId = 4, tableId = 1)
    }

    @Test
    fun combinations() = playerScreenshots("combinations", ready = { waitForText(playerText("comb_pure_double_chow")) }) { nav -> CombinationsScreen(nav) }

    @Test
    fun combinationsFolded() = playerScreenshots(
        "combinations-folded",
        ready = {
            waitForText(playerText("comb_pure_double_chow"))
            onNode(hasText(playerText("combinations_fold_all")) or hasContentDescription(playerText("combinations_fold_all"))).performClick()
            waitForIdle()
        },
    ) { nav -> CombinationsScreen(nav) }

    @Test
    fun combinationsOneValue() = playerScreenshots(
        "combinations-one-value",
        ready = {
            waitForText(playerText("comb_pure_double_chow"))
            onNode(hasText(playerText("combinations_fold_all")) or hasContentDescription(playerText("combinations_fold_all"))).performClick()
            onNode(hasText(runBlocking { getPluralString(Res.plurals.combinations_points, 24, 24) } + " (9)")).performScrollTo().performClick()
            // The rows of the other values fade out, and the scrollbar of the chips fades after them.
            mainClock.advanceTimeBy(3_000)
            waitForIdle()
        },
    ) { nav -> CombinationsScreen(nav) }

    @Test
    fun penalties() = playerScreenshots("penalties", ready = { waitForText(playerText("penalties_section_dead_hand")) }) { nav -> PenaltiesScreen(nav) }

    /** The page of the apps of the web (`/download`), on a Windows browser: Windows goes first, with the versions. */
    @Test
    fun apps() = playerScreenshots("apps", ready = { waitForText("Linux") }) {
        val web = WebApps(AppPlatform.WINDOWS, { false }, {}, loadVersions = { publishedVersions(SCREENSHOT_ANDROID_TAGS, SCREENSHOT_DESKTOP_TAGS) })
        CompositionLocalProvider(LocalWebApps provides web) { AppsScreen() }
    }

    /** The notice of the apps on the list of tournaments of the web, on an Android phone. */
    @Test
    fun appsNotice() = playerScreenshots(
        "dialogs/apps-notice",
        variants = dialogVariants,
        ready = { waitForText(playerText("apps_notice_never")) },
    ) {
        AppsNoticeDialog(device = AppPlatform.ANDROID, onClose = {})
    }

    /** The filters of the tournament list: the status, the country and the year. */
    @Test
    fun tournamentFilters() = playerScreenshots(
        "dialogs/tournament-filters",
        variants = dialogVariants,
        ready = { waitForText(playerText("filter_dialog_title")) },
    ) {
        TournamentFiltersDialog(
            filter = TournamentFilter(status = TournamentStatus.FINISHED, country = "ES"),
            tournaments = ScreenshotData.tournaments,
            onApply = {},
            onDismiss = {},
        )
    }

    @Test
    fun statisticsTournament() = playerScreenshots("statistics-tournament", ready = { waitForMadridOpen() }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.TOURNAMENT.name, tournamentId = ONGOING))
    }

    @Test
    fun statisticsPlayer() = playerScreenshots("statistics-player", ready = { waitForText(uiText("stats_skills"), substring = true) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.PLAYER.name, tournamentId = ONGOING, slotId = 1))
    }

    @Test
    fun statisticsPerson() = playerScreenshots("statistics-person", ready = { waitForText(uiText("stats_skills"), substring = true) }) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.PERSON.name))
    }

    /** The place history of a person with several tournaments: each tournament has a band of its own color. */
    @Test
    fun statisticsPersonPlaces() = playerScreenshots(
        "statistics-person-places",
        ready = {
            waitForText(uiText("stats_skills"), substring = true)
            onAllNodesWithText(uiText("places_avg_place"), substring = true, ignoreCase = true).onFirst().performScrollTo()
            // The chart is under the place ring. A swipe brings it into view.
            onAllNodes(isRoot()).onFirst().performTouchInput { swipeUp(startY = centerY + 300f, endY = centerY - 300f) }
            waitForIdle()
        },
    ) { nav ->
        StatisticsScreen(nav, StatisticsRoute(StatisticsScope.PERSON.name))
    }
}

/** [ONGOING] hides its results from round 3 until the prize giving. */
internal class HiddenResultsTournamentRepository :
    ScreenshotTournamentRepository(
        tournaments = ScreenshotData.tournaments.map { if (it.id == ONGOING) it.copy(hideResultsFromRound = 3, resultsHiddenFromRound = 3) else it },
    )

/** The tournaments of the screenshots, with [UPCOMING] before its draw and taking registrations. */
internal class RegistrationTournamentRepository :
    ScreenshotTournamentRepository(
        tournaments = ScreenshotData.tournaments.map { if (it.id == UPCOMING) ScreenshotData.registrationTournament else it },
    )

/**
 * The tournaments of an account: it plays now in [ONGOING] (in play until 2099), played [COMPLETED] and has a place
 * in [UPCOMING] before its draw.
 */
internal open class MineTournamentRepository :
    ScreenshotTournamentRepository(
        tournaments = ScreenshotData.tournaments.map {
            when (it.id) {
                ONGOING -> it.copy(eventEndDate = "2099-12-31")
                UPCOMING -> ScreenshotData.registrationTournament
                else -> it
            }
        },
    ) {
    override suspend fun listMyTournaments(): AppResult<MyTournaments> = AppResult.Success(
        MyTournaments(
            slots = listOf(MyTournamentSlot(ONGOING, 1, 1), MyTournamentSlot(COMPLETED, 1, 1)),
            registrations = listOf(MyRegistration(UPCOMING, waiting = false)),
        ),
    )
}

/**
 * The dates of the screenshots are in the past, so round 4 of [ONGOING], which never got its gong, is over for the
 * players. An organizer opened its seats by hand, so the table before the gong and its seats dialog still show.
 */
internal class SeatsOpenTournamentRepository :
    ScreenshotTournamentRepository(
        tournaments = ScreenshotData.tournaments.map {
            if (it.id == ONGOING) it.copy(roundControls = listOf(RoundControl(4, seats = ControlMode.OPEN))) else it
        },
    )

private const val SCREENSHOT_ANDROID_TAGS = """[{"ref": "refs/tags/android-v1.0.542"}]"""
private const val SCREENSHOT_DESKTOP_TAGS = """[{"ref": "refs/tags/desktop-v1.0.535"}]"""
